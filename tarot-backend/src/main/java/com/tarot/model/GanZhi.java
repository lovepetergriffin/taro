package com.tarot.model;

/**
 * 干支，即「天干 + 地支」的组合，如「甲子」。
 *
 * <p>六十甲子中天干与地支同时循环，故序号 i 满足 i ≡ 干序 (mod 10)、i ≡ 支序 (mod 12)。</p>
 */
public class GanZhi {

    public static final String[] GAN = {"甲", "乙", "丙", "丁", "戊", "己", "庚", "辛", "壬", "癸"};
    public static final String[] ZHI = {"子", "丑", "寅", "卯", "辰", "巳", "午", "未", "申", "酉", "戌", "亥"};

    private final int ganIndex;
    private final int zhiIndex;

    private GanZhi(int ganIndex, int zhiIndex) {
        this.ganIndex = ganIndex;
        this.zhiIndex = zhiIndex;
    }

    /** 由六十甲子序号构建（0 = 甲子，59 = 癸亥） */
    public static GanZhi ofIndex(int index) {
        int i = ((index % 60) + 60) % 60;
        return new GanZhi(i % 10, i % 12);
    }

    /** 由天干的序号与地支的序号构建 */
    public static GanZhi of(int ganIndex, int zhiIndex) {
        return new GanZhi(((ganIndex % 10) + 10) % 10, ((zhiIndex % 12) + 12) % 12);
    }

    public int getGanIndex() {
        return ganIndex;
    }

    public int getZhiIndex() {
        return zhiIndex;
    }

    public String getGan() {
        return GAN[ganIndex];
    }

    public String getZhi() {
        return ZHI[zhiIndex];
    }

    /** 形如「甲子」 */
    public String getText() {
        return getGan() + getZhi();
    }

    /** 在六十甲子中的序号，0 = 甲子 */
    public int getIndex() {
        for (int i = 0; i < 60; i++) {
            if (i % 10 == ganIndex && i % 12 == zhiIndex) {
                return i;
            }
        }
        // 干支奇偶性不一致时不存在对应组合
        return -1;
    }

    /**
     * 本日所在旬的旬空（空亡）两支，如「戌亥」。
     */
    public String getXunKong() {
        int index = getIndex();
        if (index < 0) {
            return "";
        }
        int xunStartZhi = (index - index % 10) % 12;
        return ZHI[(xunStartZhi + 10) % 12] + ZHI[(xunStartZhi + 11) % 12];
    }

    @Override
    public String toString() {
        return getText();
    }
}
