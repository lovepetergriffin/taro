package com.tarot.service;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.tarot.model.Card;
import org.springframework.stereotype.Service;

import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.util.Collections;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Supplier;

/**
 * DeepSeek 解读服务。
 *
 * <p>塔罗与六爻共用同一套 HTTP 调用与降级逻辑，只是提示词不同：
 * {@link #analyzeTarot} 依据牌面与牌阵，{@link #analyzeLiuyao} 依据装卦后的六爻信息。</p>
 */
@Service
public class AIService {

    private static final String DEEPSEEK_API_URL = "https://api.deepseek.com/v1/chat/completions";
    private static final String DEEPSEEK_MODEL = "deepseek-chat";
    private static final int CONNECT_TIMEOUT_MS = 15000;
    private static final int READ_TIMEOUT_MS = 90000;

    private static final ObjectMapper MAPPER = new ObjectMapper();

    // ==================== 对外入口 ====================

    /** 兼容旧调用：等价于 {@link #analyzeTarot} */
    public String analyzeReading(String question, List<Card> cards, String spreadType, String apiKey) {
        return analyzeTarot(question, cards, spreadType, apiKey);
    }

    /** 塔罗牌解读 */
    public String analyzeTarot(String question, List<Card> cards, String spreadType, String apiKey) {
        String prompt = buildTarotPrompt(question, cards, spreadType);
        return complete(prompt, apiKey, () -> getMockTarotAnalysis(question, cards, spreadType));
    }

    /**
     * 六爻解读。
     *
     * @param hexagram 前端回传的排盘结果（{@code HexagramResult} 的 JSON 结构）
     */
    public String analyzeLiuyao(String question, Map<String, Object> hexagram, String apiKey) {
        String prompt = buildLiuyaoPrompt(question, hexagram);
        return complete(prompt, apiKey, () -> getMockLiuyaoAnalysis(question, hexagram));
    }

    /**
     * 统一调用与降级：没有 Key 或调用失败时退回本地模拟解读，保证前端始终有内容可展示。
     */
    private String complete(String prompt, String apiKey, Supplier<String> fallback) {
        if (apiKey == null || apiKey.trim().isEmpty()) {
            System.out.println("未提供 API Key，使用本地模拟解读");
            return fallback.get();
        }
        try {
            return callDeepSeekAPI(prompt, apiKey.trim());
        } catch (Exception e) {
            System.err.println("DeepSeek 调用失败，降级为本地模拟解读：" + e.getMessage());
            return fallback.get();
        }
    }

    // ==================== 塔罗提示词 ====================

    private String buildTarotPrompt(String question, List<Card> cards, String spreadType) {
        StringBuilder prompt = new StringBuilder();
        prompt.append("你是一位专业的塔罗牌占卜师，请根据以下信息进行占卜解读：\n\n");

        if (question != null && !question.isEmpty()) {
            prompt.append("用户问题：").append(question).append("\n\n");
        }

        prompt.append("抽到的牌：\n");
        String[] positions = {"（过去）", "（现在）", "（未来）"};
        for (int i = 0; i < cards.size(); i++) {
            Card card = cards.get(i);
            String position;
            if ("three".equals(spreadType) && i < positions.length) {
                position = positions[i];
            } else {
                position = "（第" + (i + 1) + "张）";
            }
            prompt.append(i + 1).append(". ").append(card.getName())
                    .append(card.isUpright() ? "（正位）" : "（逆位）")
                    .append(position).append("\n");
            prompt.append("   牌意：").append(card.getMeaning()).append("\n");
        }

        prompt.append("\n请给出专业、温暖、有洞察力的占卜解读，");
        prompt.append("结合牌面含义和用户问题（如果有），");
        prompt.append("给出具体建议。解读要详细、有逻辑、富有启发性。\n");
        prompt.append("请用中文回答，保持亲切自然的语气，字数在200-300字之间。");

        return prompt.toString();
    }

    // ==================== 六爻提示词 ====================

    private String buildLiuyaoPrompt(String question, Map<String, Object> hexagram) {
        Map<String, Object> original = asMap(hexagram.get("original"));
        Map<String, Object> changed = asMap(hexagram.get("changed"));

        StringBuilder prompt = new StringBuilder();
        prompt.append("你是一位精研《增删卜易》《卜筮正宗》的六爻卦师，请为下面这一卦做专业解读。\n\n");

        prompt.append("【所问之事】")
                .append(question == null || question.isEmpty() ? "（未填写，请就卦象整体吉凶论述）" : question)
                .append("\n");
        prompt.append("【起卦方式】").append(str(hexagram, "methodName")).append("\n");
        prompt.append("【起卦时间】")
                .append(str(hexagram, "divinedAt")).append("（")
                .append(str(hexagram, "yearGanZhi")).append("年 ")
                .append(str(hexagram, "monthGanZhi")).append("月 ")
                .append(str(hexagram, "dayGanZhi")).append("日 ")
                .append(str(hexagram, "hourGanZhi")).append("时）\n");
        prompt.append("【月建日辰】月建 ").append(str(hexagram, "monthBranch"))
                .append("，日辰 ").append(str(hexagram, "dayBranch"))
                .append("，旬空 ").append(str(hexagram, "xunKong")).append("\n");

        prompt.append("【本卦】").append(str(original, "name"))
                .append("（").append(str(original, "trigramText")).append("，")
                .append(str(original, "palace")).append("，属").append(str(original, "palaceElement")).append("）")
                .append("，世爻在 ").append(str(original, "shiYao")).append(" 爻，应爻在 ")
                .append(str(original, "yingYao")).append(" 爻。卦义：").append(str(original, "brief")).append("\n");

        if (!changed.isEmpty()) {
            prompt.append("【变卦】").append(str(changed, "name"))
                    .append("（").append(str(changed, "trigramText")).append("，")
                    .append(str(changed, "palace")).append("，属").append(str(changed, "palaceElement")).append("）")
                    .append("，卦义：").append(str(changed, "brief")).append("\n");
        } else {
            prompt.append("【变卦】无动爻，静卦。\n");
        }
        prompt.append("【动爻】").append(describeMovingLines(hexagram)).append("\n");

        prompt.append("\n【装卦明细】（自初爻至上爻）\n");
        List<?> lines = hexagram.get("lines") instanceof List
                ? (List<?>) hexagram.get("lines") : Collections.emptyList();
        for (Object item : lines) {
            Map<String, Object> line = asMap(item);
            prompt.append(str(line, "positionName")).append("  ")
                    .append(str(line, "yinYang")).append("  ")
                    .append(str(line, "god")).append("  ")
                    .append(str(line, "najia")).append(str(line, "element")).append("  ")
                    .append(str(line, "relative"));
            String shiYing = str(line, "shiYing");
            if (!shiYing.isEmpty()) {
                prompt.append("  ").append(shiYing).append("爻");
            }
            if (Boolean.TRUE.equals(line.get("moving"))) {
                prompt.append("  ○动 → 变出 ").append(str(line, "changedNajia"))
                        .append(str(line, "changedElement")).append(" ").append(str(line, "changedRelative"));
            }
            prompt.append("\n");
        }

        prompt.append("\n【参考用神】").append(str(hexagram, "yongShen"))
                .append("（依据：").append(str(hexagram, "yongShenReason")).append("）\n");

        prompt.append("\n请依六爻法度依次解读：\n");
        prompt.append("1. 用神：是否上卦、在何爻、旺衰如何（月建日辰是生扶还是克制）、有无受动爻生克、有无旬空月破；\n");
        prompt.append("2. 世应：世爻强弱与应爻关系，世应之间的生克冲合；\n");
        prompt.append("3. 动变：动爻与变爻的回头生、回头克、化进化退、化空等，判断事情的走向；\n");
        prompt.append("4. 卦象：结合本卦、变卦的卦义与卦宫旺衰补充判断；\n");
        prompt.append("5. 结论：给出明确的吉凶倾向（成/不成、吉/凶、宜进/宜守），以及 2—3 条具体可操作的建议。\n");
        prompt.append("要求：用中文，语气亲切而专业，先给结论再展开依据，字数 300—450 字。");

        return prompt.toString();
    }

    private String describeMovingLines(Map<String, Object> hexagram) {
        Object raw = hexagram.get("movingLines");
        if (!(raw instanceof List) || ((List<?>) raw).isEmpty()) {
            return "无（静卦）";
        }
        StringBuilder sb = new StringBuilder();
        List<?> list = (List<?>) raw;
        for (int i = 0; i < list.size(); i++) {
            if (i > 0) {
                sb.append("、");
            }
            sb.append("第 ").append(String.valueOf(list.get(i))).append(" 爻");
        }
        return sb.toString();
    }

    // ==================== DeepSeek 调用 ====================

    private String callDeepSeekAPI(String prompt, String apiKey) throws Exception {
        Map<String, Object> message = new HashMap<>();
        message.put("role", "user");
        message.put("content", prompt);

        Map<String, Object> body = new LinkedHashMap<>();
        body.put("model", DEEPSEEK_MODEL);
        body.put("messages", Collections.singletonList(message));
        body.put("temperature", 0.7);
        body.put("max_tokens", 1200);

        String jsonBody = MAPPER.writeValueAsString(body);

        HttpURLConnection conn = (HttpURLConnection) new URL(DEEPSEEK_API_URL).openConnection();
        conn.setRequestMethod("POST");
        conn.setRequestProperty("Content-Type", "application/json; charset=UTF-8");
        conn.setRequestProperty("Authorization", "Bearer " + apiKey);
        conn.setDoOutput(true);
        conn.setConnectTimeout(CONNECT_TIMEOUT_MS);
        conn.setReadTimeout(READ_TIMEOUT_MS);

        System.out.println("请求 DeepSeek API，提示词长度 " + prompt.length());

        try (OutputStream os = conn.getOutputStream()) {
            os.write(jsonBody.getBytes(StandardCharsets.UTF_8));
            os.flush();
        }

        int responseCode = conn.getResponseCode();
        System.out.println("DeepSeek 响应码: " + responseCode);

        if (responseCode != 200) {
            StringBuilder errorResponse = new StringBuilder();
            try (BufferedReader errorReader = new BufferedReader(
                    new InputStreamReader(conn.getErrorStream(), StandardCharsets.UTF_8))) {
                String line;
                while ((line = errorReader.readLine()) != null) {
                    errorResponse.append(line);
                }
            }
            throw new Exception("DeepSeek API 调用失败: " + responseCode + " - " + errorResponse);
        }

        StringBuilder response = new StringBuilder();
        try (BufferedReader br = new BufferedReader(
                new InputStreamReader(conn.getInputStream(), StandardCharsets.UTF_8))) {
            String line;
            while ((line = br.readLine()) != null) {
                response.append(line);
            }
        }

        return extractContentFromDeepSeek(response.toString());
    }

    private String extractContentFromDeepSeek(String response) {
        try {
            JsonNode node = MAPPER.readTree(response);
            String content = node.path("choices").path(0).path("message").path("content").asText();

            if (content == null || content.isEmpty()) {
                System.err.println("AI 返回内容为空");
                return "AI 返回内容为空，请稍后重试";
            }

            System.out.println("解析成功，内容长度: " + content.length());
            return content;

        } catch (Exception e) {
            System.err.println("解析响应失败: " + response);
            e.printStackTrace();
            return "AI 服务响应解析异常: " + e.getMessage();
        }
    }

    // ==================== 本地模拟解读（降级用） ====================

    private String getMockTarotAnalysis(String question, List<Card> cards, String spreadType) {
        StringBuilder analysis = new StringBuilder();

        if (cards.size() == 1) {
            Card card = cards.get(0);
            analysis.append("✨ 单牌解读 ✨\n\n");
            analysis.append("您抽到了 ").append(card.getName())
                    .append(card.isUpright() ? "（正位）" : "（逆位）").append("。\n");
            analysis.append("这张牌代表：").append(card.getMeaning()).append("。\n\n");
            if (card.isUpright()) {
                analysis.append("正位的").append(card.getName()).append("预示着积极的发展方向。");
                analysis.append("建议您保持开放的心态，勇敢地迎接即将到来的机会。");
            } else {
                analysis.append("逆位的").append(card.getName()).append("提醒您需要重新审视当前的情况。");
                analysis.append("也许有一些被忽视的问题需要您的关注。");
            }
        } else if (cards.size() == 3) {
            analysis.append("🔮 三牌阵解读（过去-现在-未来）🔮\n\n");
            analysis.append("【过去】").append(cards.get(0).getName())
                    .append(cards.get(0).isUpright() ? "（正位）" : "（逆位）");
            analysis.append("：").append(cards.get(0).getMeaning()).append("\n\n");
            analysis.append("【现在】").append(cards.get(1).getName())
                    .append(cards.get(1).isUpright() ? "（正位）" : "（逆位）");
            analysis.append("：").append(cards.get(1).getMeaning()).append("\n\n");
            analysis.append("【未来】").append(cards.get(2).getName())
                    .append(cards.get(2).isUpright() ? "（正位）" : "（逆位）");
            analysis.append("：").append(cards.get(2).getMeaning()).append("\n\n");

            int uprightCount = 0;
            for (Card c : cards) {
                if (c.isUpright()) {
                    uprightCount++;
                }
            }
            if (uprightCount >= 2) {
                analysis.append("📈 整体趋势：牌面显示积极能量较强，");
                analysis.append(question != null && !question.isEmpty()
                        ? "您所问之事有较好的发展前景。" : "您当前的生活状态整体向好。");
            } else if (uprightCount <= 1) {
                analysis.append("⚠️ 整体趋势：牌面显示当前存在一些挑战，");
                analysis.append("但逆位牌往往蕴含着成长的机会。建议您冷静分析，找出问题的根源。");
            } else {
                analysis.append("⚖️ 整体趋势：吉凶参半，结果取决于您的选择和行动。");
            }
        } else {
            int uprightCount = 0;
            for (Card c : cards) {
                if (c.isUpright()) {
                    uprightCount++;
                }
            }
            analysis.append("🎴 ").append(cards.size()).append("张牌阵解读 🎴\n\n");
            analysis.append("抽牌统计：正位 ").append(uprightCount)
                    .append(" 张，逆位 ").append(cards.size() - uprightCount).append(" 张。\n\n");
            if (uprightCount > cards.size() / 2) {
                analysis.append("整体能量偏向积极，多个正面牌的出现预示着好的发展趋势。");
            } else {
                analysis.append("当前能量较为复杂，需要您静心思考，梳理当前的处境。");
            }
            analysis.append("建议您结合每张牌的具体含义，思考它们与您生活的关联。");
        }

        if (question != null && !question.isEmpty()) {
            analysis.append("\n\n💭 针对您的问题「").append(question).append("」：\n");
            analysis.append("塔罗牌为您提供了一个思考的框架，真正的答案往往在您的内心深处。");
        }

        analysis.append("\n\n---\n✨ 温馨提示：占卜结果仅供参考，命运掌握在自己手中 ✨");
        return analysis.toString();
    }

    private String getMockLiuyaoAnalysis(String question, Map<String, Object> hexagram) {
        Map<String, Object> original = asMap(hexagram.get("original"));
        Map<String, Object> changed = asMap(hexagram.get("changed"));

        StringBuilder analysis = new StringBuilder();
        analysis.append("☯ 六爻排盘 ☯\n\n");
        analysis.append("【时间】").append(str(hexagram, "yearGanZhi")).append("年 ")
                .append(str(hexagram, "monthGanZhi")).append("月 ")
                .append(str(hexagram, "dayGanZhi")).append("日 ")
                .append(str(hexagram, "hourGanZhi")).append("时")
                .append("（月建 ").append(str(hexagram, "monthBranch"))
                .append("，日辰 ").append(str(hexagram, "dayBranch"))
                .append("，旬空 ").append(str(hexagram, "xunKong")).append("）\n\n");

        analysis.append("【本卦】").append(str(original, "name"))
                .append("（").append(str(original, "palace"))
                .append("，属").append(str(original, "palaceElement")).append("）")
                .append(str(original, "brief")).append("\n");
        analysis.append("世爻在 ").append(str(original, "shiYao"))
                .append(" 爻，应爻在 ").append(str(original, "yingYao")).append(" 爻\n");
        if (!changed.isEmpty()) {
            analysis.append("【变卦】").append(str(changed, "name"))
                    .append(str(changed, "brief")).append("\n");
        }
        analysis.append("【动爻】").append(describeMovingLines(hexagram)).append("\n\n");

        analysis.append("【装卦明细】（自初爻至上爻）\n");
        List<?> lines = hexagram.get("lines") instanceof List
                ? (List<?>) hexagram.get("lines") : Collections.emptyList();
        for (Object item : lines) {
            Map<String, Object> line = asMap(item);
            analysis.append(str(line, "positionName")).append("  ")
                    .append(str(line, "yinYang")).append("  ")
                    .append(str(line, "god")).append("  ")
                    .append(str(line, "najia")).append(str(line, "element")).append("  ")
                    .append(str(line, "relative"));
            String shiYing = str(line, "shiYing");
            if (!shiYing.isEmpty()) {
                analysis.append("  ").append(shiYing).append("爻");
            }
            if (Boolean.TRUE.equals(line.get("moving"))) {
                analysis.append("  ○动 → 变出 ").append(str(line, "changedNajia"))
                        .append(str(line, "changedElement")).append(" ").append(str(line, "changedRelative"));
            }
            analysis.append("\n");
        }

        analysis.append("\n【参考用神】").append(str(hexagram, "yongShen"))
                .append("（依据：").append(str(hexagram, "yongShenReason")).append("）\n");

        if (question != null && !question.isEmpty()) {
            analysis.append("\n💭 针对「").append(question).append("」：\n");
        }
        analysis.append("\n---\n✨ 以上为本地排盘结果。填写 DeepSeek API Key 后可获得结合用神旺衰、动变生克的完整吉凶解读。");

        return analysis.toString();
    }

    // ==================== 工具 ====================

    @SuppressWarnings("unchecked")
    private static Map<String, Object> asMap(Object value) {
        if (value instanceof Map) {
            return (Map<String, Object>) value;
        }
        return Collections.emptyMap();
    }

    private static String str(Map<String, Object> map, String key) {
        Object value = map.get(key);
        return value == null ? "" : String.valueOf(value);
    }
}
