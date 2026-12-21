package com.tarot.agent;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ObjectNode;
import com.tarot.model.LiuyaoRequest;
import com.tarot.service.*;
import org.junit.jupiter.api.Test;
import java.util.List;
import static org.junit.jupiter.api.Assertions.*;

class TarotSnapshotTest {
    private final ObjectMapper mapper = new ObjectMapper();
    private final ObjectNode snapshot = mapper.createObjectNode();

    TarotSnapshotTest() {
        var cards = snapshot.putArray("cards");
        cards.addObject().put("name","宝剑国王").put("orientation","逆位");
        cards.addObject().put("name","恋人").put("orientation","逆位");
        cards.addObject().put("name","圣杯九").put("orientation","正位");
    }

    private boolean valid(String text) {
        var reply = mapper.createObjectNode().put("analysis",text);
        reply.putArray("refs").add(1).add(3);
        return AnswerValidator.valid(reply,new ReadingFacts(snapshot,"对比第一张和第 3 张"));
    }

    @Test void realSpreadAllowsCorrectNamesAndDirections() {
        assertTrue(valid("第一张宝剑国王逆位提示你调整计划，第三张是圣杯九（正位），建议记录进度。"));
        assertTrue(valid("对比逆位的宝剑国王与正位的圣杯九，先把复习目标拆小。"));
        assertTrue(valid("保持力量，拓宽自己的世界观。"));
    }

    @Test void conflictsStillFail() {
        for (String text : List.of("第一张是圣杯九","第三张是宝剑国王","宝剑国王正位","逆位的圣杯九",
                "第一张牌是正位","第四张","你抽到的是太阳","宝剑三","你一定会成功"))
            assertFalse(valid(text),text);
    }

    @Test void staticReadingNeverAsksToConsultMovingLines() {
        var service = new LiuyaoService(new HexagramRepository(),new GanZhiService());
        LiuyaoRequest req = new LiuyaoRequest();
        req.setMethod("manual");
        req.setLines(java.util.Collections.nCopies(6,new LiuyaoRequest.ManualLine()));
        for (String question : List.of("","首次参加读书会，我该如何准备分享？")) {
            req.setQuestion(question);
            assertFalse(service.divinate(req).getYongShenReason().contains("动爻"));
        }
    }
}
