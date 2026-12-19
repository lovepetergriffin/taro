package com.tarot.service;

import com.tarot.model.GanZhi;
import org.springframework.stereotype.Service;

import java.time.LocalDate;
import java.time.LocalDateTime;

/**
 * 干支历（四柱）推算。
 *
 * <p>推算口径：</p>
 * <ul>
 *   <li><b>日柱</b>：以儒略日推算，精度为绝对准确；日界按传统以 23:00 换日
 *       （可通过 {@link #DAY_BOUNDARY_HOUR} 调整）。</li>
 *   <li><b>年柱</b>：以立春为界换年。</li>
 *   <li><b>月柱</b>：以十二「节」（立春、惊蛰……）为界，月支固定，月干用五虎遁。</li>
 *   <li><b>时柱</b>：时支按两小时一辰，时干用五鼠遁。</li>
 * </ul>
 *
 * <p>节气采用通用的「寿星公式」近似推算，适用 2000—2099 年，
 * 个别年份可能与官方历书相差一天；六爻重在象理，此误差一般不影响判断，
 * 但如需严谨排盘可接入专业万年历。</p>
 */
@Service
public class GanZhiService {

    /** 日界小时：传统以 23:00 起算次日子时 */
    public static final int DAY_BOUNDARY_HOUR = 23;

    /** 儒略日修正量：1970-01-01 的儒略日数 */
    private static final long JDN_EPOCH = 2440588L;
    /** 甲子日相对儒略日的偏移，经 1949-10-01（甲子日）校准 */
    private static final long JIAZI_OFFSET = 11L;

    private static final double TROPICAL_YEAR = 0.2422;

    /** 21 世纪（2000—2099）十二「节」的寿星公式常数，按公历 1~12 月排列 */
    private static final double[] JIE_C = {
            5.4055, // 小寒
            3.87,   // 立春
            5.63,   // 惊蛰
            4.81,   // 清明
            5.52,   // 立夏
            5.678,  // 芒种
            7.108,  // 小暑
            7.5,    // 立秋
            7.646,  // 白露
            8.318,  // 寒露
            7.438,  // 立冬
            7.18    // 大雪
    };

    /** 十二「节」对应的月支序号：1 月小寒起丑，依次至 12 月大雪起子 */
    private static final int[] JIE_ZHI = {1, 2, 3, 4, 5, 6, 7, 8, 9, 10, 11, 0};

    /**
     * 四柱。
     */
    public static class SiZhu {
        private final GanZhi year;
        private final GanZhi month;
        private final GanZhi day;
        private final GanZhi hour;

        SiZhu(GanZhi year, GanZhi month, GanZhi day, GanZhi hour) {
            this.year = year;
            this.month = month;
            this.day = day;
            this.hour = hour;
        }

        public GanZhi getYear() {
            return year;
        }

        public GanZhi getMonth() {
            return month;
        }

        public GanZhi getDay() {
            return day;
        }

        public GanZhi getHour() {
            return hour;
        }
    }

    /**
     * 推算给定时刻的四柱。
     */
    public SiZhu compute(LocalDateTime dateTime) {
        LocalDate dayDate = dayDateOf(dateTime);
        GanZhi day = dayGanZhi(dayDate);
        GanZhi year = yearGanZhi(dayDate);
        GanZhi month = monthGanZhi(dayDate, year.getGanIndex());
        GanZhi hour = hourGanZhi(dateTime, day.getGanIndex());
        return new SiZhu(year, month, day, hour);
    }

    /**
     * 日柱：由儒略日推算，任意公历日期均准确。
     */
    public GanZhi dayGanZhi(LocalDate date) {
        long jdn = date.toEpochDay() + JDN_EPOCH;
        int index = (int) (((jdn - JIAZI_OFFSET) % 60 + 60) % 60);
        return GanZhi.ofIndex(index);
    }

    /**
     * 年柱：以立春为界，立春之前仍属上一年。
     */
    public GanZhi yearGanZhi(LocalDate date) {
        int year = date.getYear();
        if (date.isBefore(jieDate(year, 2))) {
            year -= 1;
        }
        return GanZhi.ofIndex(year - 4);
    }

    /**
     * 月柱：月支由节气决定，月干用五虎遁（甲己之年丙作首）。
     *
     * @param yearGanIndex 年干序号，必须是立春换年之后的年干
     */
    public GanZhi monthGanZhi(LocalDate date, int yearGanIndex) {
        int zhiIndex = monthBranchIndex(date);
        // 月支序：寅为 1，卯为 2 …… 丑为 12
        int monthOrder = ((zhiIndex + 10) % 12) + 1;
        int ganIndex = ((yearGanIndex % 5) * 2 + 1 + monthOrder) % 10;
        return GanZhi.of(ganIndex, zhiIndex);
    }

    /**
     * 月建（月支序号）：取当前日期之前最近的一个「节」所主的月份。
     */
    public int monthBranchIndex(LocalDate date) {
        int year = date.getYear();
        for (int month = 12; month >= 1; month--) {
            if (!date.isBefore(jieDate(year, month))) {
                return JIE_ZHI[month - 1];
            }
        }
        // 早于当年小寒：仍属上一年十二月（子月）
        return JIE_ZHI[11];
    }

    /**
     * 时柱：时支两小时一辰，时干用五鼠遁（甲己还加甲）。
     */
    public GanZhi hourGanZhi(LocalDateTime dateTime, int dayGanIndex) {
        int zhiIndex = hourBranchIndex(dateTime.getHour());
        int ganIndex = ((dayGanIndex % 5) * 2 + zhiIndex) % 10;
        return GanZhi.of(ganIndex, zhiIndex);
    }

    /** 时支序号：23:00—00:59 为子时 */
    public int hourBranchIndex(int hour) {
        return ((hour + 1) / 2) % 12;
    }

    /** 传统日界：23:00 之后算作次日 */
    private LocalDate dayDateOf(LocalDateTime dateTime) {
        LocalDate date = dateTime.toLocalDate();
        if (dateTime.getHour() >= DAY_BOUNDARY_HOUR) {
            return date.plusDays(1);
        }
        return date;
    }

    /**
     * 求某年第 month 个「节」的公历日期（1 = 小寒，2 = 立春 …… 12 = 大雪）。
     *
     * <p>寿星公式：日 = [Y × 0.2422 + C] − L，其中 Y 为年份后两位；
     * 1、2 月的节气用 L = [(Y−1) / 4]，其余用 L = [Y / 4]。</p>
     */
    private LocalDate jieDate(int year, int month) {
        int y = year % 100;
        double c = JIE_C[month - 1];
        long l = (month <= 2) ? Math.floorDiv(y - 1, 4) : Math.floorDiv(y, 4);
        int day = (int) Math.floor(y * TROPICAL_YEAR + c) - (int) l;
        if (day < 1) {
            day = 1;
        }
        return LocalDate.of(year, month, day);
    }

    /** 计算口径说明，会随排盘结果一起返回前端 */
    public String note() {
        return "月建、年柱按近似节气推算（21 世纪寿星公式，个别年份可能相差一天）；日界以 "
                + DAY_BOUNDARY_HOUR + ":00 换日。";
    }
}
