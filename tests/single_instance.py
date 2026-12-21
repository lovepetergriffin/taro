"""Exercise one application process with a disposable database and local model."""
import concurrent.futures
import json
import os
import pathlib
import subprocess
import tempfile
import threading
import time
import uuid
from http.server import BaseHTTPRequestHandler, ThreadingHTTPServer
from urllib.request import Request, urlopen

BACKEND = pathlib.Path(__file__).resolve().parents[1] / 'tarot-backend'
TOKEN = uuid.uuid4().hex + uuid.uuid4().hex
calls = []
blocked = threading.Event()
release = threading.Event()


class Model(BaseHTTPRequestHandler):
    def log_message(self, *_):
        pass

    def do_POST(self):
        data = json.loads(self.rfile.read(int(self.headers['Content-Length'])))
        assert self.headers['Authorization'] in ['Bearer platform-test', 'Bearer private-test']
        calls.append(data)
        if len(calls) == 7:
            blocked.set()
            release.wait(15)
            return
        time.sleep(.12)
        message = dict(content=json.dumps(dict(refs=[1], analysis='先核实你的具体选择。')))
        raw = json.dumps(dict(choices=[dict(message=message)])).encode()
        self.send_response(200)
        self.send_header('Content-Type', 'application/json')
        self.end_headers()
        self.wfile.write(raw)


def request(port, path, body=None, token=TOKEN):
    req = Request('http://127.0.0.1:%d/api/readings/%s' % (port, path),
                  json.dumps(body).encode() if body is not None else None,
                  headers={'Content-Type': 'application/json', 'X-Reading-Token': token})
    with urlopen(req, timeout=10) as res:
        return json.load(res)


def completed(port, rid):
    for _ in range(100):
        result = request(port, rid)['reading']
        if result['turns'][-1]['state'] == 'done':
            return result
        time.sleep(.1)
    raise AssertionError('job did not finish')


def main():
    server = ThreadingHTTPServer(('127.0.0.1',0), Model)
    threading.Thread(target=server.serve_forever, daemon=True).start()
    children = []
    with tempfile.TemporaryDirectory() as temp:
        env = dict(os.environ, PLATFORM_API_KEY='platform-test',
                   TAROT_MODEL_URL='http://127.0.0.1:%d/mock' % server.server_port,
                   TAROT_DB_URL=os.getenv('TEST_DB_URL') or 'jdbc:h2:file:'+temp+'/db;MODE=PostgreSQL;WRITE_DELAY=0',
                   TAROT_DB_USER=os.getenv('TEST_DB_USER','sa'), TAROT_DB_PASSWORD=os.getenv('TEST_DB_PASSWORD',''))
        def start(port, workers):
            child = subprocess.Popen(['java','-jar','target/tarot-backend-1.0.0.jar',
                                      '--server.address=127.0.0.1','--server.port='+str(port),
                                      '--tarot.workers='+str(workers),'--logging.level.root=WARN'],
                                     cwd=BACKEND, env=env)
            children.append(child)
            for _ in range(120):
                time.sleep(.15)
                assert child.poll() is None
                try:
                    with urlopen('http://127.0.0.1:%d/' % port,timeout=1):
                        return
                except OSError:
                    pass
            raise AssertionError('server failed to start')

        a = 18081
        rid = uuid.uuid4().hex
        turn = {'requestId':uuid.uuid4().hex,'question':'工作如何？'}
        try:
            start(a,2)
            snap = request(a,rid,dict(type='tarot',deckType=3,drawCount=3,saved=True))['reading']
            assert not request(a,rid,token='0'*64)['success']
            assert request(a,rid+'/turns',turn)['success']
            result = completed(a,rid)
            assert result['cards']==snap['cards'] and result['turns'][0]['answer']['engine']=='ai',result
            with concurrent.futures.ThreadPoolExecutor(max_workers=10) as pool:
                repeats = list(pool.map(lambda i: request(a,rid+'/turns',turn),range(16)))
                assert all(r['success'] and len(r['reading']['turns'])==1 for r in repeats)
                assert len(calls)==1 and repeats[-1]['reading']['remaining']==4

                def submit(i):
                    item = uuid.uuid4().hex
                    request(a,item,dict(type='liuyao',method='number',numberA=17,numberB=29))
                    response = request(a,item+'/turns',dict(requestId=uuid.uuid4().hex))
                    if response['success']:
                        return item
                    assert '额度' in response['message'], response
                accepted = list(filter(None,pool.map(submit,range(10))))
                assert len(accepted)==4
                for item in accepted:
                    assert completed(a,item)['turns'][0]['answer']['engine']=='ai'
                assert len(calls)==5

            response = request(a,rid+'/turns',dict(requestId=uuid.uuid4().hex,userApiKey='private-test',question='追问'))
            assert response['success']
            result = completed(a,rid)
            assert 'private-test' not in json.dumps(result)
            assert len(calls)==6 and '工作如何' in calls[-1]['messages'][1]['content']
            assert result['remaining']==0 and result['cards']==snap['cards']
            assert request(a,rid+'/turns',dict(requestId=uuid.uuid4().hex,userApiKey='private-test'))['success']
            assert blocked.wait(5)
            child = children.pop()
            child.kill()
            child.wait(timeout=10)
            release.set()
            start(a,1)
            restored = request(a,rid)['reading']
            assert result['turns']==restored['turns'][:-1] and result['cards']==restored['cards']
            assert restored['turns'][-1]['answer']['engine']=='interrupted'
            assert restored['remaining']==0 and len(calls)==7
            assert request(a,rid+'/turns',dict(requestId=uuid.uuid4().hex,local=True))['success']
            assert completed(a,rid)['turns'][-1]['answer']['engine']=='local'
            print('PASS duplicate requests, quota, private follow-up, crash recovery and local retry')
        finally:
            for child in reversed(children):
                child.terminate()
                child.wait(timeout=10)
            server.shutdown()
            server.server_close()


if __name__ == '__main__':
    main()
