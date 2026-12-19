package com.tarot.model;

/**
 * 装卦之后的一爻：含阴阳、动静、纳甲、六亲、六神、世应，以及动爻变化后的信息。
 */
public class DivinationLine {

    /** 爻位：1 = 初爻，6 = 上爻 */
    private int position;
    /** 爻位名称：初爻 / 二爻 / 三爻 / 四爻 / 五爻 / 上爻 */
    private String positionName;
    /** true 为阳爻 */
    private boolean yang;
    /** 是否为动爻 */
    private boolean moving;
    /** 纳甲干支，如「庚子」 */
    private String najia;
    /** 地支，如「子」 */
    private String branch;
    /** 地支五行 */
    private String element;
    /** 六亲：父母 / 兄弟 / 子孙 / 妻财 / 官鬼 */
    private String relative;
    /** 六神：青龙 / 朱雀 / 勾陈 / 螣蛇 / 白虎 / 玄武 */
    private String god;
    /** 「世」「应」或空串 */
    private String shiYing;

    /** 变爻的阴阳（无动爻时该爻不变） */
    private boolean changedYang;
    private String changedNajia;
    private String changedBranch;
    private String changedElement;
    private String changedRelative;

    public DivinationLine() {
    }

    public int getPosition() {
        return position;
    }

    public void setPosition(int position) {
        this.position = position;
    }

    public String getPositionName() {
        return positionName;
    }

    public void setPositionName(String positionName) {
        this.positionName = positionName;
    }

    public boolean isYang() {
        return yang;
    }

    public void setYang(boolean yang) {
        this.yang = yang;
    }

    public boolean isMoving() {
        return moving;
    }

    public void setMoving(boolean moving) {
        this.moving = moving;
    }

    public String getNajia() {
        return najia;
    }

    public void setNajia(String najia) {
        this.najia = najia;
    }

    public String getBranch() {
        return branch;
    }

    public void setBranch(String branch) {
        this.branch = branch;
    }

    public String getElement() {
        return element;
    }

    public void setElement(String element) {
        this.element = element;
    }

    public String getRelative() {
        return relative;
    }

    public void setRelative(String relative) {
        this.relative = relative;
    }

    public String getGod() {
        return god;
    }

    public void setGod(String god) {
        this.god = god;
    }

    public String getShiYing() {
        return shiYing;
    }

    public void setShiYing(String shiYing) {
        this.shiYing = shiYing;
    }

    public boolean isChangedYang() {
        return changedYang;
    }

    public void setChangedYang(boolean changedYang) {
        this.changedYang = changedYang;
    }

    public String getChangedNajia() {
        return changedNajia;
    }

    public void setChangedNajia(String changedNajia) {
        this.changedNajia = changedNajia;
    }

    public String getChangedBranch() {
        return changedBranch;
    }

    public void setChangedBranch(String changedBranch) {
        this.changedBranch = changedBranch;
    }

    public String getChangedElement() {
        return changedElement;
    }

    public void setChangedElement(String changedElement) {
        this.changedElement = changedElement;
    }

    public String getChangedRelative() {
        return changedRelative;
    }

    public void setChangedRelative(String changedRelative) {
        this.changedRelative = changedRelative;
    }

    /** 「阳」或「阴」，便于前端直接展示 */
    public String getYinYang() {
        return yang ? "阳" : "阴";
    }

    /** 「老阳」「老阴」「少阳」「少阴」 */
    public String getYaoXiang() {
        if (moving) {
            return yang ? "老阳" : "老阴";
        }
        return yang ? "少阳" : "少阴";
    }
}
