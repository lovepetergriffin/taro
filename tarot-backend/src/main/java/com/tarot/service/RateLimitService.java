package com.tarot.service;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.ZoneId;

@Service
public class RateLimitService {
    static final int LIMIT = 5;
    private final JdbcTemplate db;

    public RateLimitService(JdbcTemplate db) {
        this.db = db;
    }

    static LocalDate today() {
        return LocalDate.now(ZoneId.of("Asia/Shanghai"));
    }

    // 与创建任务共用事务。并发请求时由数据库对同一计数行做条件更新。
    @Transactional
    public boolean tryUse(String clientId) {
        LocalDate day = today();
        db.update("INSERT INTO daily_usage(client_id,usage_day,used) VALUES(?,?,0) ON CONFLICT DO NOTHING",
                clientId, day);
        return db.update("UPDATE daily_usage SET used=used+1 WHERE client_id=? AND usage_day=? AND used<?",
                clientId, day, LIMIT) == 1;
    }

    public int getRemaining(String clientId) {
        return LIMIT - db.queryForObject("SELECT COALESCE(MAX(used),0) FROM daily_usage WHERE client_id=? AND usage_day=?",
                Integer.class, clientId, today());
    }
}
