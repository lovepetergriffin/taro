package com.tarot.service;

import com.tarot.agent.ReadingFacts;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ObjectNode;
import com.tarot.model.LiuyaoRequest;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Duration;
import java.util.*;
import org.springframework.scheduling.annotation.Scheduled;

@Service
public class ReadingStore {
    public static class Input extends LiuyaoRequest {
        public String type;
        public int deckType, drawCount;
        public boolean custom, saved;
    }

    private final TarotService tarot;
    private final LiuyaoService liuyao;
    private final JdbcTemplate db;
    private final ObjectMapper mapper;
    private final RateLimitService quota;
    private final String platformKey;
    private final ReadingWorker worker;
    private static final long DAY = Duration.ofDays(1).toMillis();

    public ReadingStore(TarotService tarot, LiuyaoService liuyao, JdbcTemplate db, ObjectMapper mapper,
                        RateLimitService quota, @Value("${platform.api-key:}") String configured,
                        ReadingWorker worker) {
        this.tarot = tarot;
        this.liuyao = liuyao;
        this.db = db;
        this.mapper = mapper;
        this.quota = quota;
        String env = System.getenv("PLATFORM_API_KEY");
        this.platformKey = env == null || env.isBlank() ? configured.trim() : env.trim();
        this.worker = worker;
    }

    static void require(boolean valid, String message) {
        if (!valid) throw new IllegalArgumentException(message);
    }

    static JsonNode parse(ObjectMapper mapper, String s) {
        try {
            return mapper.readTree(s);
        } catch (JsonProcessingException ex) {
            throw new IllegalStateException("记录格式异常", ex);
        }
    }

    @Transactional
    public void create(String owner, String id, Input input) {
        require(id.matches("[a-f0-9]{32}"), "请求标识无效");
        String question = Objects.toString(input.getQuestion(), "").trim();
        require(question.length() <= 100, "问题最多 100 字");
        input.setQuestion(question);
        ObjectNode snapshot = mapper.createObjectNode().put("type", input.type).put("question", question);
        if ("tarot".equals(input.type)) {
            int capacity = Map.of(1,22, 2,56, 3,78).getOrDefault(input.deckType, 0);
            require(input.drawCount >= 1 && input.drawCount <= capacity, "抽牌数量超出牌库范围");
            require(input.custom || ReadingFacts.supportsSpread(input.drawCount), "未知牌阵");
            snapshot.put("custom", input.custom).put("drawCount", input.drawCount).put("deckType", input.deckType);
            snapshot.set("cards", mapper.valueToTree(tarot.drawCards(input.deckType,input.drawCount)));
        } else {
            require("liuyao".equals(input.type), "未知占卜类型");
            require(Set.of("coin","number","manual").contains(Objects.toString(input.getMethod(),"")), "请选择起卦方式");
            if ("manual".equals(input.getMethod())) {
                require(input.getLines()!=null && input.getLines().size()==6 && input.getLines().stream().noneMatch(Objects::isNull), "请填写六爻");
            }
            snapshot.set("result", mapper.valueToTree(liuyao.divinate(input)));
        }
        long now = System.currentTimeMillis();
        String payload = mapper.valueToTree(input).toString();
        int added = db.update("INSERT INTO readings(id,owner_id,created,expires,saved,request_body,snapshot) " +
                "VALUES(?,?,?,?,?,?,?) ON CONFLICT DO NOTHING", id,owner,now,now+(input.saved?30:1)*DAY,
                input.saved,payload,snapshot.toString());
        if (added == 0) {
            require(db.queryForObject("SELECT COUNT(*) FROM readings WHERE id=? AND owner_id=? AND request_body=?",
                    Integer.class,id,owner,payload)==1, "请求已被使用，请重新提交");
        }
    }

    public List<ObjectNode> history(String owner) {
        return db.query("SELECT id,created,snapshot,(SELECT state FROM turns WHERE reading_id=r.id ORDER BY seq DESC LIMIT 1) AS last_state " +
                "FROM readings r WHERE owner_id=? AND saved=true AND expires>? ORDER BY created DESC LIMIT 100",
                (rs,i) -> {
                    JsonNode snap = parse(mapper,rs.getString("snapshot"));
                    String description = snap.has("cards") ? snap.path("drawCount").asInt()+" 张牌" :
                            snap.at("/result/original/name").asText();
                    return mapper.createObjectNode().put("id",rs.getString("id")).put("created",rs.getLong("created"))
                            .put("type",snap.path("type").asText()).put("question",snap.path("question").asText())
                            .put("description",description).put("state",rs.getString("last_state"));
                },owner,System.currentTimeMillis());
    }

    private ObjectNode owned(String owner, String id, boolean lock) {
        List<ObjectNode> rows = db.query("SELECT snapshot,saved,created,expires FROM readings WHERE id=? AND owner_id=? AND expires>?" +
                (lock ? " FOR UPDATE" : ""), (rs,i) -> {
            ObjectNode data = (ObjectNode)parse(mapper,rs.getString("snapshot"));
            return data.put("id",id).put("saved",rs.getBoolean("saved")).put("created",rs.getLong("created"))
                    .put("expires",rs.getLong("expires"));
        },id,owner,System.currentTimeMillis());
        require(!rows.isEmpty(),"记录已过期、已删除或不属于当前浏览器");
        return rows.get(0);
    }

    public ObjectNode detail(String owner, String id, String client) {
        ObjectNode data = owned(owner,id,false);
        List<ObjectNode> turns = db.query("SELECT id,seq,question,state,channel,answer FROM turns WHERE reading_id=? ORDER BY seq",
                (rs,i) -> {
                    ObjectNode turn = mapper.createObjectNode().put("id",rs.getString("id")).put("seq",rs.getInt("seq"))
                            .put("question",rs.getString("question")).put("state",rs.getString("state"))
                            .put("channel",rs.getString("channel"));
                    if (rs.getString("answer") != null) turn.set("answer",parse(mapper,rs.getString("answer")));
                    return turn;
                },id);
        data.set("turns",mapper.valueToTree(turns));
        data.put("platform", !platformKey.isEmpty()).put("remaining",quota.getRemaining(client));
        return data;
    }

    public void save(String owner, String id) {
        long now = System.currentTimeMillis();
        require(db.update("UPDATE readings SET saved=true,expires=? WHERE owner_id=? AND id=? AND expires>?",
                now+30*DAY,owner,id,now)==1,"记录不存在");
    }

    public void delete(String owner, String id) {
        require(db.update("DELETE FROM readings WHERE id=? AND owner_id=?",id,owner)==1,"记录不存在");
    }

    @Transactional
    public void enqueue(String owner, String id, String client, String requestId, String question,
                        String key, boolean local) {
        require(requestId.matches("[a-f0-9]{32}") && question.length()<=300 && key.length()<=4096,"请检查问题或密钥长度");
        owned(owner,id,true);
        String mode = local ? "local" : !key.isEmpty() ? "personal" : "platform";
        List<Map<String,Object>> rows = db.queryForList("SELECT id,question,channel,state FROM turns WHERE reading_id=? ORDER BY seq",id);
        for (Map<String,Object> row : rows) {
            if (row.get("id").equals(requestId)) {
                require(row.get("question").equals(question) && row.get("channel").equals(mode),"同一请求不能更换问题或通道");
                return;
            }
        }
        require(rows.isEmpty() || "done".equals(rows.get(rows.size()-1).get("state")),"上一轮解读尚未结束，请稍候");
        require(rows.size()<50,"该记录已达到 50 轮上限");
        if ("platform".equals(mode)) {
            require(!platformKey.isEmpty(),"免费通道未开启，可用本地解读或填写个人密钥");
            require(quota.tryUse(client),"今日免费额度已用完，可用本地解读或填写个人密钥");
        }
        long now = System.currentTimeMillis();
        db.update("INSERT INTO turns(id,reading_id,seq,question,state,channel,created,deadline) " +
                        "VALUES(?,?,?,?,'queued',?,?,?)",requestId,id,rows.size()+1,question,mode,now,now+180000);
        worker.submit(requestId,id,question,mode,"personal".equals(mode) ? key : platformKey);
    }

    @Scheduled(fixedDelay=60000)
    public void cleanup() {
        db.update("DELETE FROM readings WHERE expires<=?",System.currentTimeMillis());
        db.update("DELETE FROM daily_usage WHERE usage_day<?",RateLimitService.today().minusDays(1));
    }
}
