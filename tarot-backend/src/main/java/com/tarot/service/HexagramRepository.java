package com.tarot.service;

import com.tarot.model.GanZhi;
import com.tarot.model.HexagramInfo;
import com.tarot.model.Trigram;
import org.springframework.stereotype.Service;

import java.util.HashMap;
import java.util.Map;

/**
 * 六爻基础数据与推演规则。
 *
 * <p>包含：六十四卦卦名与卦义、京房八宫卦序（据以定卦宫与世应）、
 * 八卦纳甲表、地支五行、五行生克推六亲、日干起六神。</p>
 *
 * <p>数据均为传统固定表，与起卦方式无关，故在类加载时一次性构建索引。</p>
 */
@Service
public class HexagramRepository {

    /** 十二地支对应五行，顺序与 {@link GanZhi#ZHI} 一致 */
    private static final String[] ZHI_ELEMENT = {
            "水", "土", "木", "木", "土", "火", "火", "土", "金", "金", "土", "水"
    };

    /** 五行按相生顺序排列：生我者为前一位，我生者为后一位，克我者 +3，我克者 +2 */
    public static final String[] ELEMENTS = {"金", "水", "木", "火", "土"};

    /**
     * 六十四卦表：上卦、下卦、卦名、简要卦义。
     * 与 {@link #PALACE_TABLE} 互为校验，两边必须覆盖同样的 64 个卦名。
     */
    private static final String[][] HEXAGRAM_TABLE = {
            // ========== 上卦 乾 ==========
            {"乾", "乾", "乾为天", "刚健中正，自强不息"},
            {"乾", "兑", "天泽履", "如履薄冰，谨慎前行"},
            {"乾", "离", "天火同人", "同心协力，和同于人"},
            {"乾", "震", "天雷无妄", "无妄而行，守正避灾"},
            {"乾", "巽", "天风姤", "不期而遇，防阴渐长"},
            {"乾", "坎", "天水讼", "争讼不和，宜退让和解"},
            {"乾", "艮", "天山遁", "及时退避，全身而退"},
            {"乾", "坤", "天地否", "闭塞不通，上下不交"},
            // ========== 上卦 兑 ==========
            {"兑", "乾", "泽天夬", "决断去邪，果决行事"},
            {"兑", "兑", "兑为泽", "和悦相说，以悦待人"},
            {"兑", "离", "泽火革", "顺天应人，变革求新"},
            {"兑", "震", "泽雷随", "随顺时势，择善而从"},
            {"兑", "巽", "泽风大过", "负荷过重，非常之举"},
            {"兑", "坎", "泽水困", "困顿受阻，守正待时"},
            {"兑", "艮", "泽山咸", "感应相通，虚心相感"},
            {"兑", "坤", "泽地萃", "聚集相聚，聚而有整"},
            // ========== 上卦 离 ==========
            {"离", "乾", "火天大有", "大有收获，顺天休命"},
            {"离", "兑", "火泽睽", "乖离相背，求同存异"},
            {"离", "离", "离为火", "光明附丽，柔顺守正"},
            {"离", "震", "火雷噬嗑", "咬合去梗，明罚敕法"},
            {"离", "巽", "火风鼎", "鼎新取新，稳重图变"},
            {"离", "坎", "火水未济", "事未完成，慎终如始"},
            {"离", "艮", "火山旅", "旅居在外，小心谨慎"},
            {"离", "坤", "火地晋", "光明上进，柔进上行"},
            // ========== 上卦 震 ==========
            {"震", "乾", "雷天大壮", "阳刚壮盛，非礼勿履"},
            {"震", "兑", "雷泽归妹", "婚嫁失序，慎守其正"},
            {"震", "离", "雷火丰", "丰大盛极，宜守中道"},
            {"震", "震", "震为雷", "震动惊惧，临危不乱"},
            {"震", "巽", "雷风恒", "恒久不易，守常持久"},
            {"震", "坎", "雷水解", "险难消解，宜速图之"},
            {"震", "艮", "雷山小过", "小有过越，宜下不宜上"},
            {"震", "坤", "雷地豫", "顺动和乐，居安思危"},
            // ========== 上卦 巽 ==========
            {"巽", "乾", "风天小畜", "小有积蓄，密云不雨"},
            {"巽", "兑", "风泽中孚", "诚信中实，以诚待人"},
            {"巽", "离", "风火家人", "家道正内，内外有别"},
            {"巽", "震", "风雷益", "损上益下，受益增上"},
            {"巽", "巽", "巽为风", "谦逊顺入，随风而行"},
            {"巽", "坎", "风水涣", "涣散离析，聚而不散"},
            {"巽", "艮", "风山渐", "循序渐进，稳步前行"},
            {"巽", "坤", "风地观", "观望审视，观下有德"},
            // ========== 上卦 坎 ==========
            {"坎", "乾", "水天需", "需待时机，等待有信"},
            {"坎", "兑", "水泽节", "节制有度，节以制度"},
            {"坎", "离", "水火既济", "事已成就，防盛转衰"},
            {"坎", "震", "水雷屯", "起始艰难，守正待援"},
            {"坎", "巽", "水风井", "井养不穷，修己养人"},
            {"坎", "坎", "坎为水", "重重险陷，行险守信"},
            {"坎", "艮", "水山蹇", "行路艰难，宜止待时"},
            {"坎", "坤", "水地比", "亲比相辅，择善而从"},
            // ========== 上卦 艮 ==========
            {"艮", "乾", "山天大畜", "大有蓄积，厚积待发"},
            {"艮", "兑", "山泽损", "损下益上，损而有孚"},
            {"艮", "离", "山火贲", "文饰相杂，质本文末"},
            {"艮", "震", "山雷颐", "颐养自求，慎言节食"},
            {"艮", "巽", "山风蛊", "积弊待治，整饬革除"},
            {"艮", "坎", "山水蒙", "蒙昧待启，启蒙求教"},
            {"艮", "艮", "艮为山", "止而不行，动静得宜"},
            {"艮", "坤", "山地剥", "剥落侵蚀，顺止防危"},
            // ========== 上卦 坤 ==========
            {"坤", "乾", "地天泰", "天地交泰，上下通畅"},
            {"坤", "兑", "地泽临", "居高临下，临事以德"},
            {"坤", "离", "地火明夷", "光明受伤，韬光养晦"},
            {"坤", "震", "地雷复", "一阳来复，复归正道"},
            {"坤", "巽", "地风升", "上升渐进，积小成高"},
            {"坤", "坎", "地水师", "兴师用众，师出有名"},
            {"坤", "艮", "地山谦", "谦逊低调，卑不可逾"},
            {"坤", "坤", "坤为地", "厚德载物，柔顺承天"}
    };

    /**
     * 京房八宫卦序：宫名、宫五行、本宫卦、一世、二世、三世、四世、五世、游魂、归魂。
     * 宫序中的第 1~8 位决定了世爻位置（见 {@link #SHI_POSITION}）。
     */
    private static final String[][] PALACE_TABLE = {
            {"乾宫", "金", "乾为天", "天风姤", "天山遁", "天地否", "风地观", "山地剥", "火地晋", "火天大有"},
            {"坎宫", "水", "坎为水", "水泽节", "水雷屯", "水火既济", "泽火革", "雷火丰", "地火明夷", "地水师"},
            {"艮宫", "土", "艮为山", "山火贲", "山天大畜", "山泽损", "火泽睽", "天泽履", "风泽中孚", "风山渐"},
            {"震宫", "木", "震为雷", "雷地豫", "雷水解", "雷风恒", "地风升", "水风井", "泽风大过", "泽雷随"},
            {"巽宫", "木", "巽为风", "风天小畜", "风火家人", "风雷益", "天雷无妄", "火雷噬嗑", "山雷颐", "山风蛊"},
            {"离宫", "火", "离为火", "火山旅", "火风鼎", "火水未济", "山水蒙", "风水涣", "天水讼", "天火同人"},
            {"坤宫", "土", "坤为地", "地雷复", "地泽临", "地天泰", "雷天大壮", "泽天夬", "水天需", "水地比"},
            {"兑宫", "金", "兑为泽", "泽水困", "泽地萃", "泽山咸", "水山蹇", "地山谦", "雷山小过", "雷泽归妹"}
    };

    /** 世爻位置：本宫卦(六世)、一世、二世、三世、四世、五世、游魂、归魂 */
    private static final int[] SHI_POSITION = {6, 1, 2, 3, 4, 5, 4, 3};

    /**
     * 八卦纳甲表：卦名 -> { 内卦三爻干支, 外卦三爻干支 }（均自下而上）。
     * 乾纳甲壬、坤纳乙癸，其余六卦各纳本干。
     */
    private static final Map<String, String[][]> NAJIA = new HashMap<>();

    static {
        NAJIA.put("乾", new String[][]{{"甲子", "甲寅", "甲辰"}, {"壬午", "壬申", "壬戌"}});
        NAJIA.put("坤", new String[][]{{"乙未", "乙巳", "乙卯"}, {"癸丑", "癸亥", "癸酉"}});
        NAJIA.put("震", new String[][]{{"庚子", "庚寅", "庚辰"}, {"庚午", "庚申", "庚戌"}});
        NAJIA.put("巽", new String[][]{{"辛丑", "辛亥", "辛酉"}, {"辛未", "辛巳", "辛卯"}});
        NAJIA.put("坎", new String[][]{{"戊寅", "戊辰", "戊午"}, {"戊申", "戊戌", "戊子"}});
        NAJIA.put("离", new String[][]{{"己卯", "己丑", "己亥"}, {"己酉", "己未", "己巳"}});
        NAJIA.put("艮", new String[][]{{"丙辰", "丙午", "丙申"}, {"丙戌", "丙子", "丙寅"}});
        NAJIA.put("兑", new String[][]{{"丁巳", "丁卯", "丁丑"}, {"丁亥", "丁酉", "丁未"}});
    }

    /** code(upper*8 + lower) -> 卦 */
    private static final Map<Integer, HexagramInfo> BY_CODE = new HashMap<>();
    /** 卦名 -> 卦 */
    private static final Map<String, HexagramInfo> BY_NAME = new HashMap<>();

    static {
        // 1) 先由八宫表得到每个卦的宫位、五行与世应
        Map<String, String[]> palaceOf = new HashMap<>();
        for (String[] palace : PALACE_TABLE) {
            String palaceName = palace[0];
            String palaceElement = palace[1];
            for (int i = 2; i < palace.length; i++) {
                int shi = SHI_POSITION[i - 2];
                int ying = shi > 3 ? shi - 3 : shi + 3;
                palaceOf.put(palace[i], new String[]{palaceName, palaceElement, String.valueOf(shi), String.valueOf(ying)});
            }
        }

        // 2) 再由六十四卦表构建卦对象
        for (String[] row : HEXAGRAM_TABLE) {
            String upperName = row[0];
            String lowerName = row[1];
            String name = row[2];
            String brief = row[3];

            String[] palace = palaceOf.get(name);
            if (palace == null) {
                throw new IllegalStateException("八宫表缺少卦：" + name);
            }
            if (BY_NAME.containsKey(name)) {
                throw new IllegalStateException("六十四卦表存在重复卦名：" + name);
            }

            Trigram upper = Trigram.ofName(upperName);
            Trigram lower = Trigram.ofName(lowerName);

            HexagramInfo info = new HexagramInfo();
            info.setName(name);
            info.setUpper(upperName);
            info.setLower(lowerName);
            info.setUpperSymbol(upper.getSymbol());
            info.setLowerSymbol(lower.getSymbol());
            info.setPalace(palace[0]);
            info.setPalaceElement(palace[1]);
            info.setShiYao(Integer.parseInt(palace[2]));
            info.setYingYao(Integer.parseInt(palace[3]));
            info.setBrief(brief);

            BY_CODE.put(upper.getCode() * 8 + lower.getCode(), info);
            BY_NAME.put(name, info);
        }

        if (BY_CODE.size() != 64) {
            throw new IllegalStateException("六十四卦表数据不完整，当前只有 " + BY_CODE.size() + " 卦");
        }
    }

    // ==================== 对外查询 ====================

    /** 由上卦、下卦的八卦编码取得六爻卦 */
    public HexagramInfo of(int upperCode, int lowerCode) {
        HexagramInfo info = BY_CODE.get(upperCode * 8 + lowerCode);
        if (info == null) {
            throw new IllegalArgumentException("未知的卦象组合: upper=" + upperCode + ", lower=" + lowerCode);
        }
        return info;
    }

    public static java.util.Set<String> names() { return java.util.Collections.unmodifiableSet(BY_NAME.keySet()); }

    public HexagramInfo ofName(String name) {
        return BY_NAME.get(name);
    }

    /**
     * 由六爻阴阳取得卦。
     *
     * @param lines 长度 6 的数组，索引 0 = 初爻，true = 阳爻
     */
    public HexagramInfo ofLines(boolean[] lines) {
        if (lines == null || lines.length != 6) {
            throw new IllegalArgumentException("六爻数据必须是长度为 6 的数组");
        }
        Trigram lower = Trigram.ofLines(lines[0], lines[1], lines[2]);
        Trigram upper = Trigram.ofLines(lines[3], lines[4], lines[5]);
        return of(upper.getCode(), lower.getCode());
    }

    /** 取第 index 爻（从初爻数起，0 基）的纳甲干支 */
    public String najiaOf(String trigramName, int indexInTrigram, boolean inner) {
        String[][] table = NAJIA.get(trigramName);
        if (table == null) {
            throw new IllegalArgumentException("未知的八卦：" + trigramName);
        }
        return table[inner ? 0 : 1][indexInTrigram];
    }

    /** 取干支中的地支（干支均为两字，地支在后） */
    public static String branchOf(String ganZhi) {
        if (ganZhi == null || ganZhi.length() < 2) {
            return "";
        }
        return ganZhi.substring(1, 2);
    }

    /** 地支五行 */
    public String elementOfBranch(String branch) {
        int index = indexOf(GanZhi.ZHI, branch);
        if (index < 0) {
            throw new IllegalArgumentException("未知的地支：" + branch);
        }
        return ZHI_ELEMENT[index];
    }

    /**
     * 由卦宫五行与爻的五行推六亲：同我者兄弟，我生者子孙，生我者父母，我克者妻财，克我者官鬼。
     */
    public String relativeOf(String palaceElement, String lineElement) {
        int palace = indexOf(ELEMENTS, palaceElement);
        int line = indexOf(ELEMENTS, lineElement);
        if (palace < 0 || line < 0) {
            throw new IllegalArgumentException("未知的五行：" + palaceElement + " / " + lineElement);
        }
        if (line == palace) {
            return "兄弟";
        }
        if (line == (palace + 1) % 5) {
            return "子孙";
        }
        if (line == (palace + 4) % 5) {
            return "父母";
        }
        if (line == (palace + 2) % 5) {
            return "妻财";
        }
        return "官鬼";
    }

    /**
     * 由日干推六神，返回自初爻至上爻的六个六神。
     * 甲乙起青龙、丙丁起朱雀、戊起勾陈、己起螣蛇、庚辛起白虎、壬癸起玄武。
     */
    public String[] sixGodsOf(String dayGan) {
        String[] gods = {"青龙", "朱雀", "勾陈", "螣蛇", "白虎", "玄武"};
        int ganIndex = indexOf(GanZhi.GAN, dayGan);
        if (ganIndex < 0) {
            throw new IllegalArgumentException("未知的天干：" + dayGan);
        }
        int start;
        if (ganIndex <= 1) {
            start = 0;
        } else if (ganIndex <= 3) {
            start = 1;
        } else if (ganIndex == 4) {
            start = 2;
        } else if (ganIndex == 5) {
            start = 3;
        } else if (ganIndex <= 7) {
            start = 4;
        } else {
            start = 5;
        }

        String[] result = new String[6];
        for (int i = 0; i < 6; i++) {
            result[i] = gods[(start + i) % gods.length];
        }
        return result;
    }

    private static int indexOf(String[] array, String value) {
        for (int i = 0; i < array.length; i++) {
            if (array[i].equals(value)) {
                return i;
            }
        }
        return -1;
    }
}
