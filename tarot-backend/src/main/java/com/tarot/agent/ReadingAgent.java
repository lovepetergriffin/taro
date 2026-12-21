package com.tarot.agent;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ArrayNode;
import com.fasterxml.jackson.databind.node.ObjectNode;
import org.springframework.stereotype.Service;
import java.util.List;
import java.util.stream.Collectors;

/** 选择场景、执行有界模型请求，失败时保持本地解读可用。 */
@Service
public class ReadingAgent {
    private final ObjectMapper mapper;
    private final ModelSession model;
    private final KnowledgeBase knowledge;

    ReadingAgent(ObjectMapper mapper, ModelSession model, KnowledgeBase knowledge) {
        this.knowledge = knowledge;
        this.mapper = mapper;
        this.model = model;
    }

    public ObjectNode answer(JsonNode snapshot, String follow, List<JsonNode> history, String key, String channel) {
        String original = snapshot.path("question").asText();
        String question = follow.isEmpty() ? original : follow;
        Topic topic = Topic.match(question);
        if (!follow.isEmpty()) {
            for (int i=history.size()-1; i>=0 && topic==Topic.GENERAL; i--) {
                topic = Topic.match(history.get(i).path("question").asText());
            }
            if (topic == Topic.GENERAL) topic = Topic.match(original);
        }
        ReadingFacts facts = new ReadingFacts(snapshot,question);
        ObjectNode result = mapper.createObjectNode().put("topic", topic.label).put("engine","local");
        ArrayNode sources = result.putArray("sources");
        if (facts.missingPosition) {
            return result.put("text","本次只有 "+facts.rows.size()+" 张牌，请确认要查看的牌位。");
        }
        if (!"local".equals(channel) && key != null && !key.isEmpty()) {
            try {
                JsonNode response = model.consult(original,question,history,facts,topic,key);
                String reason = AnswerValidator.rejection(response,facts);
                if (AnswerValidator.PREDICTION.equals(reason)) {
                    String kept = AnswerValidator.withoutPredictions(response.path("analysis").asText());
                    if (!kept.isBlank()) {
                        ObjectNode filtered = response.deepCopy();
                        filtered.put("analysis",kept);
                        reason = AnswerValidator.rejection(filtered,facts);
                        if (reason == null) {
                            response = filtered;
                            result.put("note","已省略含绝对化预测的句子，其余内容来自 AI 解读。");
                        }
                    }
                }
                if (reason == null) {
                    for (JsonNode id : response.path("refs")) sources.add(facts.row(id.asInt()));
                    return result.put("engine","ai").put("text",response.path("analysis").asText());
                }
                result.put("note","未通过检查（"+reason+"），已改用本地参考。");
            } catch (IllegalArgumentException | com.fasterxml.jackson.core.JsonProcessingException ex) {
                result.put("note","模型返回的工具参数或回答格式无效，已改用本地参考。");
            } catch (Exception ex) {
                result.put("note","模型暂时不可用，请检查密钥或稍后重试。");
            }
        } else if (!"local".equals(channel)) {
            result.put("note","密钥已失效，请重新提交。");
        }
        return localAnswer(facts,topic,question,result,sources);
    }

    private ObjectNode localAnswer(ReadingFacts facts, Topic topic, String question, ObjectNode result, ArrayNode sources) {
        List<Integer> refs = facts.preferred.stream().limit(5).collect(Collectors.toList());
        StringBuilder text = new StringBuilder();
        for (int ref : refs) {
            String row = facts.row(ref);
            sources.add(row);
            if (facts.isTarot()) {
                String[] parts = row.split(" · ",3);
                text.append("「").append(parts[0]).append("」的").append(parts[1])
                        .append("，可以关注「").append(parts[2].split("、",2)[0]).append("」。");
            } else {
                text.append(row.replace(" · ","、")).append("。");
            }
        }
        if (facts.preferred.size() > refs.size()) {
            text.append("相关依据共 ").append(facts.preferred.size()).append(" 条，这里列出前 5 条。");
        }
        if (facts.isTarot() && refs.size()>1) {
            text.append("对照各位置的关键词，看看它们在哪些地方相互支持，哪些地方存在冲突。");
        } else {
            knowledge.lookup(facts,question,refs.get(0))
                    .stream().findFirst().ifPresent(text::append);
        }
        return result.put("text",text.append(topic.advice).toString());
    }
}
