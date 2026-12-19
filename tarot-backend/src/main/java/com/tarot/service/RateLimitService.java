package com.tarot.service;

import org.springframework.stereotype.Service;
import javax.annotation.PostConstruct;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;

@Service
public class RateLimitService {
    
    // 存储 IP -> 当日调用次数
    private final ConcurrentHashMap<String, Integer> callCount = new ConcurrentHashMap<>();
    
    @PostConstruct
    public void init() {
        // 每天凌晨 0 点重置计数
        ScheduledExecutorService scheduler = Executors.newScheduledThreadPool(1);
        
        long now = System.currentTimeMillis();
        long midnight = getNextMidnight(now);
        long initialDelay = midnight - now;
        
        scheduler.scheduleAtFixedRate(() -> {
            callCount.clear();
            System.out.println("⏰ 每日免费次数已重置");
        }, initialDelay, 24 * 60 * 60 * 1000, TimeUnit.MILLISECONDS);
    }
    
    private long getNextMidnight(long now) {
        java.util.Calendar cal = java.util.Calendar.getInstance();
        cal.setTimeInMillis(now);
        cal.set(java.util.Calendar.HOUR_OF_DAY, 0);
        cal.set(java.util.Calendar.MINUTE, 0);
        cal.set(java.util.Calendar.SECOND, 0);
        cal.set(java.util.Calendar.MILLISECOND, 0);
        cal.add(java.util.Calendar.DAY_OF_MONTH, 1);
        return cal.getTimeInMillis();
    }
    
    public synchronized boolean tryUse(String clientId) {
        int count = callCount.getOrDefault(clientId, 0);
        if (count >= 5) {
            return false;
        }
        callCount.put(clientId, count + 1);
        return true;
    }
    
    public int getRemaining(String clientId) {
        int used = callCount.getOrDefault(clientId, 0);
        return Math.max(0, 5 - used);
    }
}