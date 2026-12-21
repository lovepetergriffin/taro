package com.tarot.agent;

import com.fasterxml.jackson.databind.JsonNode;
import java.util.*;
import java.util.stream.Collectors;

/** 每次请求独立创建，仅持有当前记录的已完成轮次。 */
final class ConversationMemory {
    private final List<JsonNode> turns;
    private final int recentStart;

    ConversationMemory(List<JsonNode> turns) {
        this.turns = turns;
        recentStart = Math.max(0,turns.size()-3);
    }

    List<JsonNode> recent() { return turns.subList(recentStart,turns.size()); }

    JsonNode read(int seq) {
        return turns.stream().filter(turn -> turn.path("seq").asInt()==seq)
                .findFirst().orElseThrow(IllegalArgumentException::new);
    }

    // 只摘要用户谈过的主题。旧回答不作为新事实。
    Map<String,List<Integer>> topics() {
        Map<String,List<Integer>> result = new LinkedHashMap<>();
        for (JsonNode turn : turns.subList(0,recentStart)) {
            String topic = Topic.match(turn.path("question").asText()).label;
            result.computeIfAbsent(topic,k -> new ArrayList<>()).add(turn.path("seq").asInt());
        }
        return result;
    }

    List<JsonNode> related(String question) {
        return rank(question,recentStart);
    }

    List<JsonNode> search(String query) {
        return rank(query,turns.size());
    }

    // 中文相邻双字匹配，提问命中优先于回答，同分优先最近轮次。
    private List<JsonNode> rank(String query, int end) {
        if (query.isBlank()) return List.of();
        Set<String> terms = new HashSet<>();
        for (int i=1; i<query.length(); i++) {
            String pair = query.substring(i-1,i+1);
            if (pair.matches("[\\p{L}0-9]{2}") && !Set.of("问题","之前","怎么","什么","那个").contains(pair)) {
                terms.add(pair);
            }
        }
        Map<JsonNode,Integer> scores = new HashMap<>();
        for (JsonNode turn : turns.subList(0,end)) {
            String question = turn.path("question").asText();
            String answer = turn.path("answer").asText();
            int score = question.contains(query) ? 10 : 0;
            for (String term : terms) {
                if (question.contains(term)) score += 3;
                if (answer.contains(term)) score++;
            }
            if (score>0) scores.put(turn,score);
        }
        return scores.keySet().stream()
                .sorted(Comparator.<JsonNode>comparingInt(scores::get)
                        .thenComparingInt(t -> t.path("seq").asInt()).reversed())
                .limit(2).collect(Collectors.toList());
    }
}
