package com.tarot.agent;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.core.io.ClassPathResource;
import org.springframework.stereotype.Component;

import java.io.IOException;
import java.io.InputStream;
import java.util.*;

/** 只检索当前领域。资料是解释提示，不能成为新的牌面或排盘事实。 */
@Component
final class KnowledgeBase {
    private final JsonNode library;

    KnowledgeBase(ObjectMapper mapper) throws IOException {
        try (InputStream input = new ClassPathResource("reading-knowledge.json").getInputStream()) {
            library = mapper.readTree(input);
        }
    }

    List<String> lookup(ReadingFacts facts, String question, int ref) {
        JsonNode domain = library.path(facts.isTarot() ? "tarot" : "liuyao");
        Set<String> hits = new LinkedHashSet<>();
        String row = facts.row(ref);
        if (facts.isTarot()) {
            String name = facts.snapshot.path("cards").get(ref-1).path("name").asText();
            JsonNode cards = library.path("cards");
            String key = cards.has(name) ? name : name.substring(0,2);
            if (cards.has(key)) hits.add(cards.get(key).asText());
        }
        boolean still = !facts.isTarot() && !facts.snapshot.at("/result/changed").isObject();
        // “静卦 · 无动爻”中的否定描述不能触发动爻资料。
        String context = row.startsWith("静卦") ? "静卦" : row;
        domain.fields().forEachRemaining(entry -> {
            String key = entry.getKey();
            if (still && (key.startsWith("动爻") || key.equals("变卦"))) return;
            if (!still && key.equals("静卦")) return;
            for (String term : key.split("\\|")) {
                boolean inQuestion = !term.equals("逆位") && question.contains(term);
                if (context.contains(term) || inQuestion) hits.add(entry.getValue().asText());
            }
        });
        return new ArrayList<>(hits);
    }

    Map<Integer,List<String>> retrieve(ReadingFacts facts, String question) {
        Map<Integer,List<String>> result = new LinkedHashMap<>();
        facts.preferred.stream().limit(3).forEach(ref -> result.put(ref,lookup(facts,question,ref)));
        return result;
    }
}
