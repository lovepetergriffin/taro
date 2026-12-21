package com.tarot.service;

import com.tarot.agent.ReadingAgent;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.scheduling.annotation.EnableScheduling;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;

import javax.annotation.PostConstruct;
import javax.annotation.PreDestroy;
import java.util.List;
import java.util.concurrent.*;

@Component
@EnableScheduling
public class ReadingWorker {
    private static final Logger log = LoggerFactory.getLogger(ReadingWorker.class);
    private final JdbcTemplate db;
    private final ObjectMapper mapper;
    private final ReadingAgent agent;
    private final ExecutorService executor;
    private final Semaphore slots;
    private final String interrupted;

    ReadingWorker(JdbcTemplate db, ObjectMapper mapper, ReadingAgent agent,
                  @Value("${tarot.workers}") int count) {
        this.db = db;
        this.mapper = mapper;
        this.agent = agent;
        this.executor = Executors.newFixedThreadPool(count);
        this.slots = new Semaphore(count + 100);
        this.interrupted = mapper.createObjectNode().put("engine","interrupted")
                .put("text","任务超时或服务中断。已保留原始结果，可以继续追问。若模型已收到请求，重新提交可能再次计费。").toString();
    }

    @PostConstruct
    void recover() {
        // A previous process may already have sent a paid request.
        db.update("UPDATE turns SET state='done',answer=? WHERE state<>'done'",interrupted);
    }

    @PreDestroy
    void stop() {
        executor.shutdownNow();
    }

    @Scheduled(fixedDelay=5000)
    public void expire() {
        db.update("UPDATE turns SET state='done',answer=? WHERE state<>'done' AND deadline<=?",
                interrupted,System.currentTimeMillis());
    }

    void submit(String id, String reading, String question, String channel, String key) {
        // Reserve capacity inside the transaction so overload rolls back quota and turn together.
        ReadingStore.require(slots.tryAcquire(),"解读任务已满，请稍后重试");
        TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
            @Override public void afterCompletion(int status) {
                if (status != STATUS_COMMITTED) {
                    slots.release();
                    return;
                }
                try {
                    executor.execute(() -> {
                        try {
                            process(id,reading,question,channel,key);
                        } catch (RuntimeException e) {
                            log.warn("解读中断 ({})",e.getClass().getSimpleName());
                            interrupt(id);
                        } finally {
                            slots.release();
                        }
                    });
                } catch (RejectedExecutionException e) {
                    slots.release();
                    interrupt(id);
                }
            }
        });
    }

    private void interrupt(String id) {
        db.update("UPDATE turns SET state='done',answer=? WHERE id=? AND state<>'done'",interrupted,id);
    }

    private void process(String id, String reading, String question, String channel, String key) {
        long now = System.currentTimeMillis();
        if (db.update("UPDATE turns SET state='calling',deadline=? WHERE id=? AND state='queued' AND deadline>?",
                now+225000,id,now)==0) return;

        JsonNode snapshot = ReadingStore.parse(mapper,db.queryForObject("SELECT snapshot FROM readings WHERE id=?",String.class,reading));
        List<JsonNode> history = db.query("SELECT seq,question,answer FROM turns WHERE reading_id=? AND state='done' ORDER BY seq",
                (rs,i) -> mapper.createObjectNode().put("seq",rs.getInt("seq")).put("question",rs.getString("question"))
                        .put("answer",ReadingStore.parse(mapper,rs.getString("answer")).path("text").asText()),reading);
        JsonNode answer = agent.answer(snapshot,question,history,key,channel);
        db.update("UPDATE turns SET state='done',answer=? WHERE id=? AND state='calling' AND deadline>?",
                answer.toString(),id,System.currentTimeMillis());
    }
}
