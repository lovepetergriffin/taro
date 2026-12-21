package com.tarot.service;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.*;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.core.io.ClassPathResource;
import org.springframework.jdbc.datasource.init.ResourceDatabasePopulator;
import org.springframework.transaction.support.TransactionTemplate;

import java.util.*;
import java.util.concurrent.*;
import java.util.concurrent.atomic.AtomicInteger;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@SpringBootTest(properties={"spring.datasource.url=jdbc:h2:mem:readings;MODE=PostgreSQL;DB_CLOSE_DELAY=-1",
        "tarot.workers=2", "platform.api-key=test-only", "logging.level.root=WARN"})
class ReadingTest {
    @Autowired TransactionTemplate transactions;
    @Autowired ReadingStore store;
    @Autowired ReadingWorker worker;
    @Autowired RateLimitService quota;
    @Autowired JdbcTemplate db;
    @Autowired ObjectMapper mapper;
    @MockBean AIService ai;

    static String id() { return UUID.randomUUID().toString().replace("-",""); }
    final String rid = id();
    final ReadingStore.Input input = new ReadingStore.Input();

    @BeforeEach void init() {
        db.update("DELETE FROM readings");
        db.update("DELETE FROM daily_usage");
        input.type="tarot";
        input.deckType=3;
        input.drawCount=3;
        input.setQuestion("我的工作怎么样");
        store.create("a",rid,input);
    }

    JsonNode data() { return store.detail("a",rid,"ip"); }

    @Test void upgradeExistingHistory() {
        store.enqueue("a",rid,"ip",id(),"原问题","",true);
        awaitDone();
        JsonNode first = data();
        db.execute("ALTER TABLE turns ADD node_id VARCHAR(36) DEFAULT '' NOT NULL");
        db.execute("ALTER TABLE turns ADD attempts INTEGER DEFAULT 0 NOT NULL");
        db.execute("CREATE INDEX job_queue ON turns(state,created)");
        new ResourceDatabasePopulator(new ClassPathResource("schema.sql")).execute(db.getDataSource());
        assertEquals(first,data());
        store.enqueue("a",rid,"ip",id(),"追问","",true);
        awaitDone();
        assertEquals(2,data().path("turns").size());
    }

    @Test void rollbackDoesNotDispatchOrCharge() {
        transactions.executeWithoutResult(status -> {
            store.enqueue("a",rid,"ip",id(),"","",false);
            status.setRollbackOnly();
        });
        assertTrue(data().path("turns").isEmpty());
        assertEquals(5,quota.getRemaining("ip"));
        verifyNoInteractions(ai);
    }

    @Test void snapshotAndPrivacy() {
        JsonNode first = data();
        store.create("a",rid,input);
        assertEquals(first,data());
        assertTrue(store.history("a").isEmpty());
        store.save("a",rid);
        assertEquals(1,store.history("a").size());
        assertThrows(IllegalArgumentException.class,()-> store.detail("b",rid,"ip"));
        assertThrows(IllegalArgumentException.class,()-> store.delete("b",rid));
        input.drawCount=1;
        assertThrows(IllegalArgumentException.class,()-> store.create("a",rid,input));
        store.enqueue("a",rid,"ip",id(),"第二张代表什么？","",true);
        awaitDone();
        assertTrue(data().at("/turns/0/answer/sources/0").asText().contains(first.at("/cards/1/name").asText()));
        assertEquals(first.get("cards"),data().get("cards"));
        store.delete("a",rid);
        assertEquals(0,db.queryForObject("SELECT COUNT(*) FROM turns",Integer.class));
    }

    @Test void duplicatesAndLimits() throws Exception {
        String key = id();
        ExecutorService pool = Executors.newFixedThreadPool(8);
        try {
            List<Callable<Boolean>> duplicate = Collections.nCopies(12,() -> {
                store.enqueue("a",rid,"ip",key,"","",false);
                return true;
            });
            for (Future<Boolean> future : pool.invokeAll(duplicate)) assertTrue(future.get());
            awaitDone();
            assertEquals(1,data().path("turns").size());
            assertEquals(4,quota.getRemaining("ip"));
            assertThrows(IllegalArgumentException.class,()->store.enqueue("a",rid,"ip",key,"换一个问题","",false));
            int used=0;
            List<Callable<Boolean>> requests = Collections.nCopies(16,() -> quota.tryUse("ip"));
            for (Future<Boolean> f : pool.invokeAll(requests)) if (f.get()) used++;
            assertEquals(4,used);
        } finally { pool.shutdownNow(); }
    }

    void awaitDone() {
        long end = System.nanoTime() + TimeUnit.SECONDS.toNanos(5);
        while (db.queryForObject("SELECT COUNT(*) FROM turns WHERE state<>'done'",Integer.class)>0) {
            assertTrue(System.nanoTime()<end,"Timed out waiting for answer");
            java.util.concurrent.locks.LockSupport.parkNanos(TimeUnit.MILLISECONDS.toNanos(10));
        }
    }

    @Test void timeoutAndSerialFollowup() throws Exception {
        CountDownLatch started = new CountDownLatch(1), release = new CountDownLatch(1);
        when(ai.chat(anyMap(),anyString())).thenAnswer(invocation -> {
            started.countDown();
            release.await(5,TimeUnit.SECONDS);
            return mapper.createObjectNode().put("content","{\"refs\":[1],\"analysis\":\"回答\"}");
        });
        store.enqueue("a",rid,"ip",id(),"","",false);
        try {
            assertTrue(started.await(5,TimeUnit.SECONDS));
            assertThrows(IllegalArgumentException.class,()->store.enqueue("a",rid,"ip",id(),"追问","",false));
            assertEquals(4,quota.getRemaining("ip"));
            db.update("UPDATE turns SET deadline=0");
            worker.expire();
        } finally {
            release.countDown();
        }
        store.enqueue("a",rid,"ip",id(),"追问","",true);
        awaitDone();
        assertEquals("interrupted",data().at("/turns/0/answer/engine").asText());
        assertEquals("local",data().at("/turns/1/answer/engine").asText());
    }

    @Test void rejectsFakeFacts() throws Exception {
        when(ai.chat(anyMap(),anyString())).thenReturn(mapper.createObjectNode().put("content","{\"refs\":[78],\"analysis\":\"错误\"}"));
        store.enqueue("a",rid,"ip",id(),"","",false);
        awaitDone();
        assertEquals("local",data().at("/turns/0/answer/engine").asText());
        assertTrue(data().at("/turns/0/answer/note").asText().contains("未通过"));
    }

    @Test void recallOnlyWithinReading() throws Exception {
        for (int i=1;i<=4;i++) {
            store.enqueue("a",rid,"ip",id(),"问题"+i,"",true);
            awaitDone();
        }
        AtomicInteger calls = new AtomicInteger();
        when(ai.chat(anyMap(),anyString())).thenAnswer(invocation -> {
            Map<?,?> body = invocation.getArgument(0);
            if (calls.incrementAndGet()==1) {
                assertTrue(body.containsKey("tools"));
                assertFalse(body.toString().contains("问题1"));
                return mapper.readTree("{\"tool_calls\":[{\"id\":\"t\",\"function\":{\"name\":\"read_turn\",\"arguments\":\"{\\\"seq\\\":1}\"}}]}");
            }
            assertTrue(body.toString().contains("问题1"));
            assertFalse(body.containsKey("tools"));
            return mapper.createObjectNode().put("content","{\"refs\":[2],\"analysis\":\"可以先沟通。\"}");
        });
        store.enqueue("a",rid,"ip",id(),"第一轮问了什么","",false);
        awaitDone();
        assertEquals(2,calls.get());
        assertEquals("ai",data().at("/turns/4/answer/engine").asText());
    }
}
