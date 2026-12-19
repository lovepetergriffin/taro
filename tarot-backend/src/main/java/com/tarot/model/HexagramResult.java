package com.tarot.model;

import java.util.List;

/**
 * 六爻起卦的完整结果：干支时间 + 本卦 + 变卦 + 装卦明细。
 */
public class HexagramResult {

    /** 起卦方式：coin（铜钱摇卦）/ time（时间起卦）/ manual（手动指定） */
    private String method;
    private String methodName;
    /** 起卦时间，格式 yyyy-MM-dd HH:mm */
    private String divinedAt;

    private String yearGanZhi;
    private String monthGanZhi;
    private String dayGanZhi;
    private String hourGanZhi;
    /** 月建（月支） */
    private String monthBranch;
    /** 日辰（日支） */
    private String dayBranch;
    /** 日干 */
    private String dayGan;
    /** 旬空，如「戌亥」 */
    private String xunKong;

    /** 本卦 */
    private HexagramInfo original;
    /** 变卦（无动爻时为 null） */
    private HexagramInfo changed;
    /** 动爻位置列表（1 = 初爻） */
    private List<Integer> movingLines;
    /** 六爻明细，索引 0 = 初爻 */
    private List<DivinationLine> lines;

    /** 参考用神（按所问之事的取用习惯给出） */
    private String yongShen;
    private String yongShenReason;

    /** 计算说明（例如节气为近似推算） */
    private String note;

    public String getMethod() {
        return method;
    }

    public void setMethod(String method) {
        this.method = method;
    }

    public String getMethodName() {
        return methodName;
    }

    public void setMethodName(String methodName) {
        this.methodName = methodName;
    }

    public String getDivinedAt() {
        return divinedAt;
    }

    public void setDivinedAt(String divinedAt) {
        this.divinedAt = divinedAt;
    }

    public String getYearGanZhi() {
        return yearGanZhi;
    }

    public void setYearGanZhi(String yearGanZhi) {
        this.yearGanZhi = yearGanZhi;
    }

    public String getMonthGanZhi() {
        return monthGanZhi;
    }

    public void setMonthGanZhi(String monthGanZhi) {
        this.monthGanZhi = monthGanZhi;
    }

    public String getDayGanZhi() {
        return dayGanZhi;
    }

    public void setDayGanZhi(String dayGanZhi) {
        this.dayGanZhi = dayGanZhi;
    }

    public String getHourGanZhi() {
        return hourGanZhi;
    }

    public void setHourGanZhi(String hourGanZhi) {
        this.hourGanZhi = hourGanZhi;
    }

    public String getMonthBranch() {
        return monthBranch;
    }

    public void setMonthBranch(String monthBranch) {
        this.monthBranch = monthBranch;
    }

    public String getDayBranch() {
        return dayBranch;
    }

    public void setDayBranch(String dayBranch) {
        this.dayBranch = dayBranch;
    }

    public String getDayGan() {
        return dayGan;
    }

    public void setDayGan(String dayGan) {
        this.dayGan = dayGan;
    }

    public String getXunKong() {
        return xunKong;
    }

    public void setXunKong(String xunKong) {
        this.xunKong = xunKong;
    }

    public HexagramInfo getOriginal() {
        return original;
    }

    public void setOriginal(HexagramInfo original) {
        this.original = original;
    }

    public HexagramInfo getChanged() {
        return changed;
    }

    public void setChanged(HexagramInfo changed) {
        this.changed = changed;
    }

    public List<Integer> getMovingLines() {
        return movingLines;
    }

    public void setMovingLines(List<Integer> movingLines) {
        this.movingLines = movingLines;
    }

    public List<DivinationLine> getLines() {
        return lines;
    }

    public void setLines(List<DivinationLine> lines) {
        this.lines = lines;
    }

    public String getYongShen() {
        return yongShen;
    }

    public void setYongShen(String yongShen) {
        this.yongShen = yongShen;
    }

    public String getYongShenReason() {
        return yongShenReason;
    }

    public void setYongShenReason(String yongShenReason) {
        this.yongShenReason = yongShenReason;
    }

    public String getNote() {
        return note;
    }

    public void setNote(String note) {
        this.note = note;
    }
}
