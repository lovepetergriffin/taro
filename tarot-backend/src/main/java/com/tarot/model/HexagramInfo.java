package com.tarot.model;

/**
 * 一个六爻卦（重卦）的基本信息，本卦与变卦共用。
 */
public class HexagramInfo {

    /** 卦名，如「水雷屯」 */
    private String name;
    /** 上卦（外卦）名，如「坎」 */
    private String upper;
    /** 下卦（内卦）名，如「震」 */
    private String lower;
    private String upperSymbol;
    private String lowerSymbol;
    /** 所属宫，如「坎宫」 */
    private String palace;
    /** 宫的五行，如「水」 */
    private String palaceElement;
    /** 世爻位置 1-6（1 为初爻） */
    private int shiYao;
    /** 应爻位置 1-6 */
    private int yingYao;
    /** 简要卦义 */
    private String brief;

    public HexagramInfo() {
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public String getUpper() {
        return upper;
    }

    public void setUpper(String upper) {
        this.upper = upper;
    }

    public String getLower() {
        return lower;
    }

    public void setLower(String lower) {
        this.lower = lower;
    }

    public String getUpperSymbol() {
        return upperSymbol;
    }

    public void setUpperSymbol(String upperSymbol) {
        this.upperSymbol = upperSymbol;
    }

    public String getLowerSymbol() {
        return lowerSymbol;
    }

    public void setLowerSymbol(String lowerSymbol) {
        this.lowerSymbol = lowerSymbol;
    }

    public String getPalace() {
        return palace;
    }

    public void setPalace(String palace) {
        this.palace = palace;
    }

    public String getPalaceElement() {
        return palaceElement;
    }

    public void setPalaceElement(String palaceElement) {
        this.palaceElement = palaceElement;
    }

    public int getShiYao() {
        return shiYao;
    }

    public void setShiYao(int shiYao) {
        this.shiYao = shiYao;
    }

    public int getYingYao() {
        return yingYao;
    }

    public void setYingYao(int yingYao) {
        this.yingYao = yingYao;
    }

    public String getBrief() {
        return brief;
    }

    public void setBrief(String brief) {
        this.brief = brief;
    }

    /** 形如「坎☵ / 震☳」的上下卦展示文本 */
    public String getTrigramText() {
        return "上" + upper + upperSymbol + " 下" + lower + lowerSymbol;
    }
}
