package com.tarot.agent;

import com.fasterxml.jackson.databind.JsonNode;
import com.tarot.service.HexagramRepository;
import com.tarot.service.TarotService;
import java.util.HashSet;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

final class AnswerValidator {
    private static final Set<String> COMMON_WORDS = Set.of("力量","世界","正义","节制","太阳","月亮","星星","恋人");
    static final String PREDICTION = "模型回答含绝对化预测";
    private static final Pattern ABSOLUTE = Pattern.compile(
            "一定会|必定会|肯定会|必然|百分之百|100%|注定|保证成功|保证盈利");
    private static final Pattern CAUTION = Pattern.compile(
            "(?:不|并非|不是|没有|未必|不能|无法|难以|不代表|不意味着|不等于|不能说|不要认为|不能断言|不能确定)"
            + "(?:你们|他们|双方|对方|自己|结果|事情|这件事|[你我他她])?(?:是|会|就|能|已经)?$");

    // 逐个判断，避免前一句的否定词掩盖后一句的承诺。
    private static boolean predicts(String sentence) {
        String text = ReadingFacts.normalize(sentence).replaceAll("[*_`「」“”《》]", "");
        Matcher match = ABSOLUTE.matcher(text);
        while (match.find()) {
            if (!CAUTION.matcher(text.substring(0,match.start())).find()) return true;
        }
        return false;
    }

    static String withoutPredictions(String text) {
        StringBuilder kept = new StringBuilder();
        for (String sentence : text.split("(?<=[。！？!?；;\n])")) {
            if (!predicts(sentence)) kept.append(sentence);
        }
        return kept.toString().strip();
    }

    private static final Pattern HEX_TERMS = Pattern.compile("动爻|静卦|本卦|变卦|[初一二三四五上世应1-6]爻|第六爻");
    private static final Pattern CARD = Pattern.compile(
            "(?:" + ReadingFacts.INDEX.pattern() + "牌?(?:就是|是|为|的|:)?)?"
            + "(?:(?:抽到|抽出|翻开|这张牌|牌面)了?的?牌?(?:就是|是|为|:)?)?"
            + "(?:(正位|逆位)的?)?[「“《]?(" + String.join("|",TarotService.names()) + ")"
            + "[」”》]?牌?(?:是|为|呈|:)?[(]?(正位|逆位)?");
    private static final Pattern NUMBERED_CARD = Pattern.compile(
            ReadingFacts.INDEX.pattern() + "(?=牌|是|为|代表|意味着|提示|显示|暗示|[,.!?、:。]|$)牌?(?:是|为|:)?(正位|逆位)?");

    private static final Pattern HEX_NAME = Pattern.compile(
            "(?:(本卦|变卦)(?:为|是|:)?[「《“]?)?(" + String.join("|",HexagramRepository.names()) + ")");
    private static final Pattern NO_CHANGE = Pattern.compile("(?<![非不])(?<!不是)静卦|(?:没有|无|不存在)(?:动爻|变卦)");
    private static final Pattern HAS_CHANGE = Pattern.compile("(?<!没)有动爻|出现动爻|变卦为|变卦是|变卦显示|动爻为");
    private static final String POSITION = "第?([初一二三四五上六七八九十0-9]+)爻";
    private static final Pattern LINE = Pattern.compile(POSITION);
    private static final Pattern ROLE = Pattern.compile("(世爻|应爻|动爻)(?:位于|在|是|为|:)"+POSITION);

    static boolean valid(JsonNode reply, ReadingFacts facts) {
        return rejection(reply,facts) == null;
    }

    // 只返回可展示的失败原因，不保存被拒绝的模型原文。
    static String rejection(JsonNode reply, ReadingFacts facts) {
        if (reply == null || !reply.isObject() || reply.size()!=2 || !reply.path("analysis").isTextual())
            return "模型回答结构无效";
        String raw = reply.path("analysis").asText().trim();
        if (raw.length()>2000 || raw.isBlank()) return "模型回答为空或过长";
        JsonNode refs = reply.path("refs");
        if (!refs.isArray() || refs.isEmpty() || refs.size()>5) return "模型引用数量或格式不正确";
        Set<Integer> seen = new HashSet<>();
        for (JsonNode ref : refs) {
            if (!ref.isInt() || ref.asInt()<1 || ref.asInt()>facts.rows.size() || !seen.add(ref.asInt()))
                return "模型引用了无效或重复的依据编号";
        }
        if (facts.required.size() <= 5 ? !seen.containsAll(facts.required) : !facts.required.containsAll(seen))
            return "模型引用未覆盖指定依据";
        String text = ReadingFacts.normalize(raw);
        if (text.isEmpty()) return "模型回答为空";
        if (predicts(raw)) return PREDICTION;
        if (!facts.isTarot()) return checkHexagram(text,facts.snapshot.path("result"));

        return checkCards(text,facts.snapshot.path("cards"));
    }

    private static String checkCards(String text, JsonNode cards) {
        if (HEX_TERMS.matcher(text).find() || HEX_NAME.matcher(text).find()) return "塔罗解读混入了卦爻信息";
        text = text.replace("*","").replace("`","");
        Matcher indices = NUMBERED_CARD.matcher(text);
        while (indices.find()) {
            JsonNode card = cards.path(ReadingFacts.cardNumber(indices.group(1))-1);
            if (card.isMissingNode()) return "模型引用了不存在的牌位";
            if (indices.group(2)!=null && !indices.group(2).equals(card.path("orientation").asText()))
                return "模型正逆位与牌阵不符";
        }
        Matcher match = CARD.matcher(text);
        while (match.find()) {
            String name = match.group(3);
            // “力量”“世界”等也可作普通词，只有明确指牌时才核验。
            if (COMMON_WORDS.contains(name) && match.group().equals(name)) continue;
            int position = -1;
            for (int i=0; i<cards.size(); i++) {
                if (name.equals(cards.get(i).path("name").asText())) { position=i; break; }
            }
            if (position < 0) return "模型提到了本次未抽到的牌";
            if (match.group(1)!=null && ReadingFacts.cardNumber(match.group(1))!=position+1)
                return "模型牌名与指定牌位不符";
            String orientation = cards.get(position).path("orientation").asText();
            if ((match.group(2)!=null && !orientation.equals(match.group(2)))
                    || (match.group(4)!=null && !orientation.equals(match.group(4))))
                return "模型正逆位与牌阵不符";
        }
        return null;
    }

    private static String checkHexagram(String text, JsonNode result) {
        String original = result.at("/original/name").asText();
        String changed = result.at("/changed/name").asText();
        Matcher names = HEX_NAME.matcher(text);
        while (names.find()) {
            String role = names.group(1), name = names.group(2);
            boolean matchesOriginal = name.equals(original) && !"变卦".equals(role);
            boolean matchesChanged = name.equals(changed) && !"本卦".equals(role);
            if (!matchesOriginal && !matchesChanged) return "模型卦名与本次排盘不符";
        }
        boolean still = !result.path("changed").isObject();
        if ((still ? HAS_CHANGE : NO_CHANGE).matcher(text).find()) return "模型对动静的描述与排盘不符";

        JsonNode lines = result.path("lines");
        Matcher line = LINE.matcher(text);
        while (line.find()) {
            JsonNode row = lines.path(index(line.group(1)));
            if (row.isMissingNode()) return "模型引用了不存在的爻位";
            String after = text.substring(line.end());
            if ((after.startsWith("发动") || after.startsWith("为动爻") || after.startsWith("是动爻")
                    || after.startsWith("的变化") || after.startsWith("动"))
                    && !row.path("moving").asBoolean()) return "模型动爻位置与排盘不符";
        }
        Matcher roles = ROLE.matcher(text);
        while (roles.find()) {
            JsonNode row = lines.path(index(roles.group(2)));
            String role = roles.group(1);
            if ("动爻".equals(role) ? !row.path("moving").asBoolean()
                    : !role.equals(row.path("shiYing").asText()+"爻")) return "模型爻位与排盘不符";
        }
        return null;
    }

    private static int index(String label) {
        if (label.length()!=1) return -1;
        if ("初".equals(label)) return 0;
        if ("上".equals(label)) return 5;
        if (Character.isDigit(label.charAt(0))) return label.charAt(0) - '1';
        return "一二三四五六".indexOf(label);
    }
}
