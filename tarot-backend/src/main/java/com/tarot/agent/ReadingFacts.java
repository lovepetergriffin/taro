package com.tarot.agent;

import com.fasterxml.jackson.databind.JsonNode;
import java.text.Normalizer;
import java.util.*;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** 只有快照能产生可引用的事实。对外编号从 1 开始。 */
public final class ReadingFacts {
    private static final Map<Integer,List<String>> POSITIONS = Map.of(
            1,List.of("此刻的启示"), 3,List.of("过去","现在","未来"),
            5,List.of("现状","阻碍","助力","建议","发展方向"),
            7,List.of("海底轮","脐轮","太阳轮","心轮","喉轮","眉心轮","顶轮"),
            10,List.of("现状","挑战","根源","过去","目标","近期发展","自身态度","外部影响","希望与担忧","结果倾向"));


    public static boolean supportsSpread(int size) {
        return POSITIONS.containsKey(size);
    }

    static final Pattern INDEX = Pattern.compile("第([一二三四五六七八九]?十[一二三四五六七八九]?|[一二三四五六七八九]|[0-9]+)张");
    private static final Pattern LINE_NUMBER = Pattern.compile("第([一二三四五六])爻|(?<![0-9])([1-6])爻");
    final JsonNode snapshot;
    final List<String> rows;
    final Set<Integer> required = new LinkedHashSet<>();
    private final Set<Integer> hints = new LinkedHashSet<>();
    final Set<Integer> preferred = new LinkedHashSet<>();
    boolean missingPosition;

    ReadingFacts(JsonNode snapshot, String question) {
        this.snapshot = snapshot;
        rows = build(snapshot);
        question = normalize(question);
        if (isTarot()) selectCards(question);
        else selectLines(question);
        preferred.addAll(required);
        preferred.addAll(hints);
        if (preferred.isEmpty()) preferred.add(isTarot() && rows.size()==3 ? 2 : 1);
    }

    static String normalize(String text) {
        return Normalizer.normalize(text, Normalizer.Form.NFKC).replaceAll("\\s+","");
    }

    boolean isTarot() { return snapshot.has("cards"); }

    String row(int ref) { return rows.get(ref - 1); }

    // 支持自定义大牌阵的中文和阿拉伯数字序号。
    static int cardNumber(String num) {
        if (Character.isDigit(num.charAt(0))) return num.length() > 3 ? -1 : Integer.parseInt(num);
        String digits = "一二三四五六七八九";
        int ten = num.indexOf('十');
        if (ten < 0) return digits.indexOf(num)+1;
        int tens = ten == 0 ? 1 : digits.indexOf(num.charAt(0))+1;
        int units = ten+1 == num.length() ? 0 : digits.indexOf(num.charAt(ten+1))+1;
        return tens*10 + units;
    }

    private void selectCards(String question) {
        Matcher index = INDEX.matcher(question);
        while (index.find()) {
            int ref = cardNumber(index.group(1));
            if (ref < 1 || ref > rows.size()) missingPosition = true;
            else required.add(ref);
        }
        for (int i=0; i<rows.size(); i++) {
            String name = snapshot.path("cards").get(i).path("name").asText();
            if (question.contains(name+"牌") || question.contains("「"+name+"」")) required.add(i+1);
            if (question.contains(name) || question.contains(rows.get(i).split(" · ")[0])) hints.add(i+1);
        }
        // “三张牌”是数量。仅在没有具体指向时，整体问题才需要覆盖整组牌。
        if (required.isEmpty() && hints.isEmpty() && question.matches(".*(整体|全部牌|所有牌|整组牌).*")) {
            for (int i=1; i<=rows.size(); i++) required.add(i);
        }
    }

    private void selectLines(String question) {
        JsonNode result = snapshot.path("result");
        if (question.contains("本卦")) required.add(1);
        if (question.contains("变卦") || question.contains("静卦")) required.add(2);
        if (question.contains("用神")) required.add(3);
        if (question.contains("动爻") && !result.path("changed").isObject()) required.add(2);
        Matcher number = LINE_NUMBER.matcher(question);
        while (number.find()) {
            int position = number.group(1) == null ? Integer.parseInt(number.group(2))
                    : "一二三四五六".indexOf(number.group(1)) + 1;
            if (position <= result.path("lines").size()) required.add(3 + position);
        }
        int ref = 4;
        for (JsonNode line : result.path("lines")) {
            String role = line.path("shiYing").asText("");
            if (question.contains(line.path("positionName").asText())
                    || (!role.isEmpty() && (question.contains(role+"爻") || question.contains("世应")))) {
                required.add(ref);
            }
            if (question.contains("动爻") && line.path("moving").asBoolean()) required.add(ref);
            ref++;
        }
        if (question.matches(".*(月建|日辰|旬空).*")) required.add(rows.size());
    }

    private static List<String> build(JsonNode snapshot) {
        List<String> rows = new ArrayList<>();
        if (snapshot.has("cards")) {
            int n = snapshot.path("cards").size();
            List<String> labels = snapshot.path("custom").asBoolean() && n != 3 ? null : POSITIONS.get(n);
            for (JsonNode card : snapshot.path("cards")) {
                String label = labels == null ? "第"+(rows.size()+1)+"张" : labels.get(rows.size());
                rows.add(label+" · "+card.path("name").asText()+" "+card.path("orientation").asText()+" · "+card.path("meaning").asText());
            }
        } else {
            JsonNode hex = snapshot.path("result");
            rows.add("本卦 · "+hex.at("/original/name").asText()+" · "+hex.at("/original/brief").asText());
            rows.add(hex.path("changed").isObject()
                    ? "变卦 · "+hex.at("/changed/name").asText()+" · "+hex.at("/changed/brief").asText()
                    : "静卦 · 无动爻，以本卦为参考");
            rows.add("参考用神 · "+hex.path("yongShen").asText()+" · "+hex.path("yongShenReason").asText());
            for (JsonNode l : hex.path("lines")) {
                String change = l.path("moving").asBoolean() ? "，动变"+l.path("changedRelative").asText()+
                        l.path("changedNajia").asText()+l.path("changedElement").asText() : "";
                rows.add(l.path("positionName").asText()+" · "+l.path("yaoXiang").asText()+" "+
                        l.path("shiYing").asText("")+" "+l.path("god").asText()+" "+l.path("relative").asText()+
                        l.path("najia").asText()+l.path("element").asText()+change);
            }
            rows.add("月建 "+hex.path("monthBranch").asText()+" · 日辰 "+hex.path("dayBranch").asText()+
                    " · 旬空 "+hex.path("xunKong").asText());
        }
        return rows;
    }

}
