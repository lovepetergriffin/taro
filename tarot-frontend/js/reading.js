function randomHex(length) {
    return Array.from(crypto.getRandomValues(new Uint8Array(length)),
        byte => byte.toString(16).padStart(2, '0')).join('');
}

function browserToken() {
    for (const scope of ['localStorage','sessionStorage']) {
        try {
            const storage = window[scope];
            let token = storage.getItem('tarot.reader');
            if (!token) {
                token = randomHex(32);
                storage.setItem('tarot.reader', token);
            }
            return token;
        } catch { /* Try tab storage when persistent storage is disabled. */ }
    }
    return randomHex(32);
}

const reader = browserToken();
async function records(path, body, method = body ? 'POST' : 'GET') {
    let data;
    try {
        const res = await fetch(API_BASE_URL + '/readings' + path, {
            method, headers: {'X-Reading-Token':reader,'Content-Type':'application/json'},
            body: body && JSON.stringify(body), signal: AbortSignal.timeout(15000)
        });
        data = await res.json();
    } catch {
        throw Error('连接暂时中断，请检查网络后重试。');
    }
    if (!data.success) throw Error(data.message || '请求失败，请重试。');
    return data;
}

const deletion = makeDialog('confirm-delete', '删除记录？', `
    <p>删除后无法恢复本次占卜和所有追问。已发送的模型请求仍可能计费。</p>
    <div class="row"><button id="cancel">取消</button><button class="primary" id="confirm">确认删除</button></div>
    <p role="alert"></p>`);
$('#cancel').onclick = () => deletion.close();

function removeRecord(id, onDelete) {
    const warning = deletion.querySelector('[role=alert]');
    warning.textContent = '';
    $('#confirm').onclick = async () => {
        $('#confirm').disabled = true;
        try {
            await records('/' + id, null, 'DELETE');
            deletion.close();
            onDelete();
        } catch (err) {
            warning.textContent = err.message;
        } finally {
            $('#confirm').disabled = false;
        }
    };
    deletion.showModal();
}

async function archive() {
    const container = $('#items');
    try {
        const {items} = await records('');
        container.innerHTML = items.length ? '' : `<div class="panel empty">
            <h2>还没有保存的记录</h2><p>在结果页点「保存记录」，下次就能沿用原来的牌面或卦象继续追问。</p>
            <a class="primary" href="index.html">开始占卜 ${icon('arrow')}</a></div>`;
        for (const item of items) {
            const row = document.createElement('div');
            row.className = 'panel row';
            const status = !item.state ? '' : item.state === 'done' ? ' · 已解读' : ' · 解读中';
            const kind = item.type === 'tarot' ? '塔罗' : '六爻';
            const time = new Date(item.created).toLocaleString('zh-CN',{hour12:false});
            row.innerHTML = `<a href="${item.type}.html?reading=${item.id}">
                <small>${kind} · ${escapeHtml(item.description)}${status}</small>
                <h2>${escapeHtml(item.question || '未填写问题')}</h2>
                <time>${time}</time></a><button>删除</button>`;
            row.querySelector('button').onclick = () => removeRecord(item.id,archive);
            container.append(row);
        }
    } catch (err) {
        container.textContent = err.message;
    }
}
if ($('#items')) {
    window.addEventListener('pageshow',archive);
}

function suggest(text) {
    const box = $('#suggestion');
    box.hidden = true;
    if (!text) return;
    let prompt = '';
    let count;
    if (/感情|恋爱|关系/.test(text) && text.length < 13) {
        prompt = '可以补充你关心的是目前的相处，还是下一步如何沟通。';
    } else if (/工作|事业/.test(text) && text.length < 12) {
        prompt = '可以补充你想了解的岗位、时间范围或具体选择。';
    }
    if (/今天|今日|一句话/.test(text)) count = 1;
    else if (/阻力|阻碍|资源|助力/.test(text)) count = 5;
    else if (/未来|过去|发展|趋势/.test(text)) count = 3;

    box.textContent = prompt;
    const menu = $('#drawCountSelect');
    if (count && menu && +menu.value !== count) {
        const apply = document.createElement('button');
        apply.type = 'button';
        apply.textContent = '推荐使用' + menu.querySelector(`[value="${count}"]`).textContent;
        apply.onclick = () => {
            menu.value = String(count);
            menu.dispatchEvent(new Event('change'));
            suggest(text);
        };
        box.append(apply);
    }
    box.hidden = !box.textContent;
}

function setupReading(request, render) {
    const form = $('#setup');
    const submit = form.querySelector('[type=submit]');
    const question = $('#question');
    const result = $('#result');
    const follow = $('#follow');
    const input = $('#followup');
    const status = $('#job');
    const guide = $('#channel');
    const type = document.body.dataset.page;
    let reading, timer, drawId, turnId;
    const current = new URLSearchParams(location.search).get('reading');

    function updateChannel() {
        if (!reading) return;
        const available = apiKey || (reading.platform && reading.remaining > 0);
        guide.textContent = apiKey ? 'AI 解读将使用个人密钥，费用由你的账户承担。'
            : reading.platform ? `今日免费 AI 解读剩余 ${reading.remaining} / 5 次。${available ? '' : '可在 AI 设置中填写个人密钥。'}`
            : '免费 AI 通道未开启。可直接使用本地解读，或在 AI 设置中填写个人密钥。';
        if (available) guide.textContent += ' 选择 AI 时会发送本次问题、结果和相关对话。';
        $('#analyze').hidden = !available;
        $('#local').classList.toggle('primary', !available);
    }
    document.addEventListener('channelchange', () => {
        turnId = null;
        updateChannel();
    });
    function showTurns(data) {
        reading = data;
        $('#save').disabled = data.saved;
        $('#save').textContent = data.saved ? '已保存 · ' + new Date(data.expires).toLocaleDateString('zh-CN') + ' 到期' : '保存记录';
        const last = data.turns.at(-1);
        const busy = last && last.state !== 'done';
        $('#response').innerHTML = data.turns.filter(t => t.answer).map(turn => {
            const a = turn.answer;
            const label = {local:'本地参考',ai:'AI 解读',interrupted:'任务中断'}[a.engine];
            return `<section class="turn">
                <small>第 ${turn.seq} 轮 · ${label}${a.topic ? ' · '+escapeHtml(a.topic) : ''}</small>
                <h3>${escapeHtml(turn.question || data.question || '本次解读')}</h3>
                ${a.note ? '<p class="notice">'+escapeHtml(a.note)+'</p>' : ''}
                <div>${formatMarkdown(a.text)}</div>
                ${a.sources?.length ? `<details><summary>查看依据 · ${data.type==='tarot'?'牌阵与牌义':'六爻排盘'}</summary>
                    ${a.sources.map(s => `<p>${escapeHtml(s)}</p>`).join('')}</details>` : ''}
            </section>`;
        }).join('');
        follow.hidden = !!busy;
        updateChannel();
        status.textContent = busy ? (last.state === 'queued' ? '解读已排队' : '正在解读') + '，刷新后仍可继续查看。' : '';
        clearTimeout(timer);
        if (busy) timer = setTimeout(() => poll(data.id),900);
    }
    async function poll(id) {
        try {
            const data = await records('/' + id);
            if (reading?.id === id) showTurns(data.reading);
        } catch (err) {
            if (reading?.id !== id) return;
            status.textContent = err.message;
            const retry = document.createElement('button');
            retry.textContent = '重新查询';
            retry.onclick = () => { retry.disabled = true; poll(id); };
            status.append(retry);
        }
    }
    function show(data) {
        if (data.type !== type) throw Error('该记录属于其他占卜方式，请从占卜记录打开。');
        render(data);
        $('#result h1').textContent = data.question || (type==='tarot'?'你的牌阵':'六爻排盘');
        form.hidden = true;
        result.hidden = false;
        history.replaceState(null,'','?reading='+data.id);
        $('#result h1').focus({preventScroll:true});
        window.scrollTo(0,0);
        showTurns(data);
    }
    question.oninput = () => {
        $('output').textContent = question.value.length + ' / 100';
        suggest(question.value.trim());
    };
    form.oninput = () => { drawId = null; };
    form.onchange = event => {
        drawId = null;
        if (event.target.id === 'drawCountSelect') suggest(question.value.trim());
    };
    form.onsubmit = async event => {
        event.preventDefault();
        if (submit.disabled) return;
        const error = form.querySelector('[role=alert]');
        error.textContent = '';
        form.inert = true;
        submit.disabled = true;
        try {
            const text = question.value.trim();
            const body = {...request(text),type,question:text};
            drawId ||= randomHex(16);
            const data = await records('/'+drawId,body);
            show(data.reading);
        } catch (err) {
            error.textContent = err.message;
        } finally {
            form.inert = false;
            submit.disabled = false;
        }
    };
    input.oninput = () => { turnId = null; };
    follow.onsubmit = async event => {
        event.preventDefault();
        if (follow.inert) return;
        const local = event.submitter?.value !== 'ai';
        const id = reading.id;
        if (!turnId || turnId.local !== local) turnId = {requestId:randomHex(16),local};
        const body = {...turnId,question:input.value.trim()};
        if (!local && apiKey) body.userApiKey = apiKey;
        follow.inert = true;
        status.textContent = '正在提交…';
        try {
            const data = await records('/'+id+'/turns',body);
            if (reading?.id !== id) return;
            turnId = null;
            input.value = '';
            showTurns(data.reading);
        } catch (err) {
            if (reading?.id === id) status.textContent = err.message;
        } finally { follow.inert = false; }
    };
    $('#save').onclick = async () => {
        const id = reading.id;
        $('#save').disabled = true;
        try {
            await records('/'+id+'/save',{});
            if (reading?.id === id) {
                $('#save').textContent = '已保存 · 30 天';
                reading.saved = true;
            }
        } catch (err) {
            status.textContent = err.message;
            $('#save').disabled = false;
        }
    };
    function reset() {
        clearTimeout(timer);
        reading = drawId = turnId = null;
        history.replaceState(null,'',location.pathname);
        result.hidden = true;
        form.hidden = false;
        form.reset();
        follow.reset();
        question.oninput();
        question.focus({preventScroll:true});
        window.scrollTo(0,0);
    }
    $('#resetBtn').onclick = reset;
    $('#delete').onclick = () => removeRecord(reading.id,reset);
    if (current && /^[a-f0-9]{32}$/.test(current)) {
        form.inert = true;
        records('/'+current).then(data => show(data.reading)).catch(err => {
            form.querySelector('[role=alert]').textContent = err.message;
        }).finally(() => { form.inert = false; });
    }
    window.addEventListener('pageshow', event => {
        if (event.persisted && reading) location.reload();
    });
}
