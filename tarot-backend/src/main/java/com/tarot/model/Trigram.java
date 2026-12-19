package com.tarot.model;

/**
 * 八卦（三爻卦）
 *
 * <p>code 编码方式：初爻 x1 + 中爻 x2 + 上爻 x4（阳爻 = 1，阴爻 = 0），
 * 因此 code 取值 0~7，且恰好按「坤震坎兑艮离巽乾」排列。</p>
 */
public enum Trigram {

    KUN("坤", "地", "土", 0, "☷"),
    ZHEN("震", "雷", "木", 1, "☳"),
    KAN("坎", "水", "水", 2, "☵"),
    DUI("兑", "泽", "金", 3, "☱"),
    GEN("艮", "山", "土", 4, "☶"),
    LI("离", "火", "火", 5, "☲"),
    XUN("巽", "风", "木", 6, "☴"),
    QIAN("乾", "天", "金", 7, "☰");

    private final String name;
    /** 卦象取象：天泽火雷风水山地 */
    private final String nature;
    /** 五行 */
    private final String element;
    private final int code;
    /** 卦符 */
    private final String symbol;

    Trigram(String name, String nature, String element, int code, String symbol) {
        this.name = name;
        this.nature = nature;
        this.element = element;
        this.code = code;
        this.symbol = symbol;
    }

    public String getName() {
        return name;
    }

    public String getNature() {
        return nature;
    }

    public String getElement() {
        return element;
    }

    public int getCode() {
        return code;
    }

    public String getSymbol() {
        return symbol;
    }

    public static Trigram ofCode(int code) {
        for (Trigram t : values()) {
            if (t.code == code) {
                return t;
            }
        }
        throw new IllegalArgumentException("非法的八卦编码: " + code);
    }

    public static Trigram ofName(String name) {
        for (Trigram t : values()) {
            if (t.name.equals(name)) {
                return t;
            }
        }
        throw new IllegalArgumentException("未知的卦名: " + name);
    }

    /**
     * 由三爻的阴阳（自下而上）取得八卦。
     */
    public static Trigram ofLines(boolean lower, boolean middle, boolean upper) {
        int code = (lower ? 1 : 0) + (middle ? 2 : 0) + (upper ? 4 : 0);
        return ofCode(code);
    }

    /**
     * 返回本卦三爻的阴阳，顺序为自下而上（初、中、上）。
     */
    public boolean[] lines() {
        return new boolean[] {
                (code & 1) != 0,
                (code & 2) != 0,
                (code & 4) != 0
        };
    }
}
