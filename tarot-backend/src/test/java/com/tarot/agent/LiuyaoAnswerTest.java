package com.tarot.agent;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ObjectNode;
import com.tarot.service.AIService;
import org.junit.jupiter.api.Test;
import java.util.List;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class LiuyaoAnswerTest {
    private final ObjectMapper mapper = new ObjectMapper();
    private final ObjectNode snapshot = mapper.createObjectNode();
    private final ObjectNode result = snapshot.putObject("result");

    LiuyaoAnswerTest() {
        result.putObject("original").put("name","乾为天");
        result.putObject("changed").put("name","天风姤");
        var lines = result.putArray("lines");
        for (String name : List.of("初爻","二爻","三爻","四爻","五爻","上爻")) {
            lines.addObject().put("positionName",name).put("moving",name.equals("初爻"))
                    .put("shiYing",name.equals("上爻")?"世":name.equals("三爻")?"应":"");
        }
    }

    private ObjectNode reply(String text, int... refs) {
        ObjectNode node = mapper.createObjectNode().put("analysis",text);
        var ids = node.putArray("refs");
        for (int ref : refs) ids.add(ref);
        return node;
    }

    @Test void naturalResponseSurvivesModelSession() throws Exception {
        AIService ai = mock(AIService.class);
        KnowledgeBase kb = new KnowledgeBase(mapper);
        ReadingAgent agent = new ReadingAgent(mapper,new ModelSession(mapper,ai,kb),kb);
        String text = "本卦为乾为天，初爻发动，变卦为天风姤。世爻在上爻，应爻在三爻。先确认双方预期。";
        when(ai.chat(anyMap(),anyString())).thenReturn(mapper.createObjectNode()
                .put("content",reply(text,1,2,4,6,9).toString()));
        var answer = agent.answer(snapshot,"世应关系和动爻",List.of(),"test","personal");
        assertEquals("ai",answer.path("engine").asText());
        assertEquals(text,answer.path("text").asText());
        assertEquals(5,answer.path("sources").size());
    }

    @Test void rejectConflictsButAllowGeneralDiscussion() {
        var facts = new ReadingFacts(snapshot,"本卦");
        assertTrue(AnswerValidator.valid(reply("本卦的提示是先确认目标，世界很大，仍有选择。",1),facts));
        for (String text : List.of("本卦是坤为地","变卦为乾为天","本卦天风姤","本次为静卦",
                "没有动爻","第二爻发动","动爻在第四爻","世爻在初爻","第七爻","一定会成功"))
            assertFalse(AnswerValidator.valid(reply(text,1),facts),text);
        assertFalse(AnswerValidator.valid(reply("本卦为乾为天",99),facts));
        assertFalse(AnswerValidator.valid(reply("本卦为乾为天",2),facts));
    }

    @Test void staticReadingMayExplainAbsenceOfChanges() {
        result.remove("changed");
        ((ObjectNode)result.at("/lines/0")).put("moving",false);
        var facts = new ReadingFacts(snapshot,"有动爻吗");
        assertTrue(AnswerValidator.valid(reply("本卦乾为天是静卦，没有动爻，也没有变卦。",2),facts));
        for (String text : List.of("本卦有动爻","初爻发动","变卦是天风姤","变卦为乾为天"))
            assertFalse(AnswerValidator.valid(reply(text,2),facts),text);
    }

    @Test void distinguishCautionFromPromises() {
        var facts = new ReadingFacts(snapshot,"本卦");
        for (String text : List.of("本卦并非必然成功。","这并不意味着你一定会失败。","结果并不是注定的。",
                "没有百分之百的把握。","不要认为自己肯定会失败。","这不代表一定会成功。",
                "不能保证成功。","这并不意味着你**一定会**成功。","这并非“注定”的结果。"))
            assertTrue(AnswerValidator.valid(reply(text,1),facts),text);
        for (String text : List.of("一定会成功。","你肯定会失败。","结果已经注定。","你１００％会成功。",
                "不是说你会失败，但你一定会成功。","并非必然失败，你肯定会成功。"))
            assertFalse(AnswerValidator.valid(reply(text,1),facts),text);
    }

    @Test void preserveUsefulSentencesWithoutRetryingOrBypassingEvidence() throws Exception {
        AIService ai = mock(AIService.class);
        KnowledgeBase kb = new KnowledgeBase(mapper);
        ReadingAgent agent = new ReadingAgent(mapper,new ModelSession(mapper,ai,kb),kb);
        String safe = "建议先确认双方的时间安排。";
        String mixed = "你一定会成功。"+safe;
        when(ai.chat(anyMap(),anyString())).thenReturn(
                mapper.createObjectNode().put("content",reply(mixed,1).toString()),
                mapper.createObjectNode().put("content",reply(mixed,99).toString()),
                mapper.createObjectNode().put("content",reply("你一定会成功。",1).toString()));
        var answer = agent.answer(snapshot,"本卦",List.of(),"test","personal");
        assertEquals("ai",answer.path("engine").asText());
        assertEquals(safe,answer.path("text").asText());
        assertTrue(answer.path("note").asText().contains("省略"));
        assertEquals("local",agent.answer(snapshot,"本卦",List.of(),"test","personal").path("engine").asText());
        assertEquals("local",agent.answer(snapshot,"本卦",List.of(),"test","personal").path("engine").asText());
        verify(ai,times(3)).chat(anyMap(),anyString());
    }
}
