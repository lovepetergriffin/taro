package com.tarot.agent;

import com.fasterxml.jackson.databind.JsonNode;
import java.util.*;

/** 工具没有数据库连接、密钥或记录 ID 参数。所有编号均指向本次请求的只读数据。 */
final class ReadingTools {
    private final ReadingFacts facts;
    private final ConversationMemory memory;
    private final KnowledgeBase knowledge;
    private final Map<String,Object> definitions = new LinkedHashMap<>();

    ReadingTools(ReadingFacts facts, ConversationMemory memory, KnowledgeBase knowledge) {
        this.facts = facts;
        this.memory = memory;
        this.knowledge = knowledge;
        if (!memory.recent().isEmpty()) {
            register("read_turn","按轮次读取本记录问答",Map.of("seq",number(50)));
            register("search_history","按关键词查找本记录最相关的两条问答",
                    Map.of("query",Map.of("type","string","minLength",2,"maxLength",40)));
        }
        Map<String,Object> ref = number(facts.rows.size());
        if (facts.isTarot()) {
            register("get_card_detail","按依据编号查询牌位、牌义和解读资料",Map.of("ref",ref));
            if (facts.rows.size()>1) {
                register("compare_cards","并列查看两个不同牌位的资料",Map.of("left",ref,"right",ref));
            }
        } else {
            register("get_hexagram_detail","查询指定卦爻依据、卦宫与解读资料",Map.of("ref",ref));
        }
    }

    private Map<String,Object> number(int max) {
        return Map.of("type","integer","minimum",1,"maximum",max);
    }

    private void register(String name, String description, Map<String,Object> properties) {
        Map<String,Object> schema = Map.of("type","object","properties",properties,
                "required",properties.keySet(),"additionalProperties",false);
        definitions.put(name,Map.of("type","function","function",
                Map.of("name",name,"description",description,"parameters",schema)));
    }

    Collection<Object> definitions() { return definitions.values(); }

    Object execute(String name, JsonNode args) {
        if (!definitions.containsKey(name) || !args.isObject() ||
                args.size()!=("compare_cards".equals(name) ? 2 : 1)) throw new IllegalArgumentException();
        switch (name) {
            case "read_turn":
                return memory.read(integer(args,"seq",50));
            case "search_history":
                String query = args.path("query").asText("").strip();
                if (!args.path("query").isTextual() || query.length()<2 || query.length()>40)
                    throw new IllegalArgumentException();
                return memory.search(query);
            case "compare_cards":
                int left = integer(args,"left",facts.rows.size());
                int right = integer(args,"right",facts.rows.size());
                if (left==right) throw new IllegalArgumentException();
                return List.of(detail(left),detail(right));
            case "get_card_detail":
            case "get_hexagram_detail":
                return detail(integer(args,"ref",facts.rows.size()));
            default:
                throw new IllegalArgumentException();
        }
    }

    private int integer(JsonNode args, String field, int max) {
        JsonNode value = args.path(field);
        if (!value.isInt() || value.asInt()<1 || value.asInt()>max) throw new IllegalArgumentException();
        return value.asInt();
    }

    private Map<String,Object> detail(int ref) {
        Map<String,Object> result = new LinkedHashMap<>();
        result.put("ref",ref);
        result.put("依据",facts.row(ref));
        result.put("解读资料",knowledge.lookup(facts,"",ref));
        if (!facts.isTarot()) {
            JsonNode hex = facts.snapshot.path("result");
            result.put("卦象",ref==2 && hex.path("changed").isObject() ? hex.get("changed") : hex.get("original"));
        }
        return result;
    }
}
