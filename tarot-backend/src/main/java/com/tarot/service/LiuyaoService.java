package com.tarot.service;

import com.tarot.model.DivinationLine;
import com.tarot.model.HexagramInfo;
import com.tarot.model.HexagramResult;
import com.tarot.model.LiuyaoRequest;
import com.tarot.model.Trigram;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.ThreadLocalRandom;

/**
 * 六爻起卦与装卦。
 *
 * <p>起卦方式：</p>
 * <ul>
 *   <li>{@link #METHOD_COIN} 铜钱摇卦——三枚铜钱掷六次，背为阳(3)、字为阴(2)，
 *       得 6 老阴(动) / 7 少阳 / 8 少阴 / 9 老阳(动)。</li>
 *   <li>{@link #METHOD_NUMBER} 数字起卦——先天八卦数取上下卦，两数之和取动爻。</li>
 *   <li>{@link #METHOD_MANUAL} 手动指定——由调用方给出六爻的阴阳与动静。</li>
 * </ul>
 *
 * <p>装卦内容：纳甲、六亲、六神、世应、动爻与变卦。</p>
 */
@Service
public class LiuyaoService {

    public static final String METHOD_COIN = "coin";
    public static final String METHOD_NUMBER = "number";
    public static final String METHOD_MANUAL = "manual";

    /**
     * 变爻六亲的取法：true = 以本卦之宫为我（主流排盘口径）。
     * 若按「变卦之宫」论变爻六亲，把此常量改为 false 即可。
     */
    private static final boolean CHANGED_RELATIVE_BY_ORIGINAL_PALACE = true;

    private static final String[] POSITION_NAMES = {"初爻", "二爻", "三爻", "四爻", "五爻", "上爻"};

    private static final DateTimeFormatter TIME_FORMAT = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm");

    private final HexagramRepository repository;
    private final GanZhiService ganZhiService;

    public LiuyaoService(HexagramRepository repository, GanZhiService ganZhiService) {
        this.repository = repository;
        this.ganZhiService = ganZhiService;
    }

    /** 以当前时间起卦 */
    public HexagramResult divinate(LiuyaoRequest request) {
        return divinate(request, LocalDateTime.now());
    }

    /** 以指定时间起卦（便于测试与复现） */
    public HexagramResult divinate(LiuyaoRequest request, LocalDateTime now) {
        if (request == null) {
            request = new LiuyaoRequest();
        }
        String method = normalizeMethod(request.getMethod());

        boolean[] yang = new boolean[6];
        boolean[] moving = new boolean[6];
        if (METHOD_COIN.equals(method)) {
            tossCoins(yang, moving);
        } else if (METHOD_NUMBER.equals(method)) {
            fromNumbers(request, yang, moving);
        } else {
            fromManual(request, yang, moving);
        }

        String question = request.getQuestion() == null ? "" : request.getQuestion().trim();
        return build(question, method, yang, moving, now);
    }

    // ==================== 起卦 ====================

    /**
     * 铜钱摇卦：三枚铜钱掷六次，自初爻至上爻。
     * 每枚背面为阳记 3、字面为阴记 2，三枚之和即 6、7、8、9。
     */
    private void tossCoins(boolean[] yang, boolean[] moving) {
        for (int i = 0; i < 6; i++) {
            int backs = 0;
            for (int coin = 0; coin < 3; coin++) {
                if (ThreadLocalRandom.current().nextBoolean()) {
                    backs++;
                }
            }
            int value = 6 + backs;
            yang[i] = (value == 7 || value == 9);
            moving[i] = (value == 6 || value == 9);
        }
    }

    /**
     * 数字起卦：第一个数定上卦，第二个数定下卦，两数之和除以 6 定动爻。
     */
    private void fromNumbers(LiuyaoRequest request, boolean[] yang, boolean[] moving) {
        Integer numberA = request.getNumberA();
        Integer numberB = request.getNumberB();
        if (numberA == null || numberB == null) {
            throw new IllegalArgumentException("数字起卦需要提供 numberA 与 numberB");
        }
        if (numberA < 1 || numberB < 1) {
            throw new IllegalArgumentException("起卦数字需为正整数");
        }

        Trigram upper = xianTianTrigram(numberA);
        Trigram lower = xianTianTrigram(numberB);

        boolean[] lowerLines = lower.lines();
        boolean[] upperLines = upper.lines();
        for (int i = 0; i < 3; i++) {
            yang[i] = lowerLines[i];
            yang[i + 3] = upperLines[i];
        }

        // 余数 0 作上爻（第六爻）论
        int remainder = (int) (((long) numberA + numberB) % 6);
        moving[(remainder + 5) % 6] = true;
    }

    /** 先天八卦数：乾一、兑二、离三、震四、巽五、坎六、艮七、坤八（余数 0 作 8 论） */
    private Trigram xianTianTrigram(int number) {
        int n = ((number % 8) + 7) % 8 + 1;
        switch (n) {
            case 1:
                return Trigram.QIAN;
            case 2:
                return Trigram.DUI;
            case 3:
                return Trigram.LI;
            case 4:
                return Trigram.ZHEN;
            case 5:
                return Trigram.XUN;
            case 6:
                return Trigram.KAN;
            case 7:
                return Trigram.GEN;
            default:
                return Trigram.KUN;
        }
    }

    private void fromManual(LiuyaoRequest request, boolean[] yang, boolean[] moving) {
        List<LiuyaoRequest.ManualLine> lines = request.getLines();
        if (lines == null || lines.size() != 6) {
            throw new IllegalArgumentException("手动起卦需要按初爻到上爻的顺序提供 6 个爻");
        }
        for (int i = 0; i < 6; i++) {
            LiuyaoRequest.ManualLine line = lines.get(i);
            yang[i] = line.isYang();
            moving[i] = line.isMoving();
        }
    }

    // ==================== 装卦 ====================

    private HexagramResult build(String question, String method, boolean[] yang, boolean[] moving, LocalDateTime now) {
        HexagramResult result = new HexagramResult();
        result.setMethod(method);
        result.setMethodName(methodName(method));
        result.setDivinedAt(now.format(TIME_FORMAT));

        GanZhiService.SiZhu siZhu = ganZhiService.compute(now);
        result.setYearGanZhi(siZhu.getYear().getText());
        result.setMonthGanZhi(siZhu.getMonth().getText());
        result.setDayGanZhi(siZhu.getDay().getText());
        result.setHourGanZhi(siZhu.getHour().getText());
        result.setMonthBranch(siZhu.getMonth().getZhi());
        result.setDayBranch(siZhu.getDay().getZhi());
        result.setDayGan(siZhu.getDay().getGan());
        result.setXunKong(siZhu.getDay().getXunKong());

        HexagramInfo original = repository.ofLines(yang);
        result.setOriginal(original);

        boolean hasMoving = false;
        boolean[] changedYang = new boolean[6];
        for (int i = 0; i < 6; i++) {
            changedYang[i] = moving[i] != yang[i];
            hasMoving = hasMoving || moving[i];
        }
        HexagramInfo changed = hasMoving ? repository.ofLines(changedYang) : null;
        result.setChanged(changed);

        String[] gods = repository.sixGodsOf(siZhu.getDay().getGan());
        List<Integer> movingPositions = new ArrayList<>();
        List<DivinationLine> lineResults = new ArrayList<>();

        for (int i = 0; i < 6; i++) {
            boolean inner = i < 3;
            String trigramName = inner ? original.getLower() : original.getUpper();
            String najia = repository.najiaOf(trigramName, i % 3, inner);
            String branch = HexagramRepository.branchOf(najia);
            String element = repository.elementOfBranch(branch);

            DivinationLine line = new DivinationLine();
            line.setPosition(i + 1);
            line.setPositionName(POSITION_NAMES[i]);
            line.setYang(yang[i]);
            line.setMoving(moving[i]);
            line.setNajia(najia);
            line.setBranch(branch);
            line.setElement(element);
            line.setRelative(repository.relativeOf(original.getPalaceElement(), element));
            line.setGod(gods[i]);
            line.setShiYing(shiYingOf(original, i + 1));
            line.setChangedYang(changedYang[i]);

            if (moving[i]) {
                movingPositions.add(i + 1);
                String changedTrigramName = inner ? changed.getLower() : changed.getUpper();
                String changedNajia = repository.najiaOf(changedTrigramName, i % 3, inner);
                String changedBranch = HexagramRepository.branchOf(changedNajia);
                String changedElement = repository.elementOfBranch(changedBranch);
                String relativeBase = CHANGED_RELATIVE_BY_ORIGINAL_PALACE
                        ? original.getPalaceElement()
                        : changed.getPalaceElement();
                line.setChangedNajia(changedNajia);
                line.setChangedBranch(changedBranch);
                line.setChangedElement(changedElement);
                line.setChangedRelative(repository.relativeOf(relativeBase, changedElement));
            }

            lineResults.add(line);
        }

        result.setLines(lineResults);
        result.setMovingLines(movingPositions);

        String[] yongShen = pickYongShen(question,hasMoving);
        result.setYongShen(yongShen[0]);
        result.setYongShenReason(yongShen[1]);
        result.setNote(ganZhiService.note()
                + " 变爻六亲以本卦之宫为准。"
                + " 用神按所问之事的常用取法给出参考，请结合卦象自行取舍。");
        return result;
    }

    private String shiYingOf(HexagramInfo hexagram, int position) {
        if (position == hexagram.getShiYao()) {
            return "世";
        }
        if (position == hexagram.getYingYao()) {
            return "应";
        }
        return "";
    }

    /**
     * 依据所问之事的常用取用习惯给出参考用神。
     */
    private String[] pickYongShen(String question, boolean hasMoving) {
        String context = hasMoving ? "兼看动爻与卦象整体" : "结合本卦整体理解";
        if (question == null || question.trim().isEmpty()) {
            return new String[]{"世爻", "未填所问之事，以世爻为我，" + context};
        }
        if (containsAny(question, "财", "钱", "工资", "收入", "生意", "投资", "股票", "回款", "利润", "奖金", "订单", "收益")) {
            return new String[]{"妻财", "所问涉及钱财、生意、收益，以妻财为用神"};
        }
        if (containsAny(question, "工作", "事业", "求职", "面试", "应聘", "升职", "考试", "官司", "诉讼", "疾病", "病", "健康", "领导", "官运", "调动")) {
            return new String[]{"官鬼", "所问涉及事业功名、疾病、官司，以官鬼为用神"};
        }
        if (containsAny(question, "婚", "感情", "恋爱", "对象", "配偶", "复合", "喜欢", "追求", "桃花")) {
            return new String[]{"妻财", "所问涉及感情婚恋，男以妻财、女以官鬼为用神；此处按妻财给出，请按自身情况取舍"};
        }
        if (containsAny(question, "父母", "长辈", "房子", "房产", "车", "文书", "合同", "证件", "学业", "学校", "消息", "证书")) {
            return new String[]{"父母", "所问涉及长辈、房产、文书合同、学业消息，以父母为用神"};
        }
        if (containsAny(question, "孩子", "子女", "怀孕", "晚辈", "宠物", "下属", "学生")) {
            return new String[]{"子孙", "所问涉及子女晚辈、宠物下属，以子孙为用神"};
        }
        if (containsAny(question, "朋友", "兄弟", "同事", "合作", "合伙", "竞争", "对手")) {
            return new String[]{"兄弟", "所问涉及朋友同事、合作竞争，以兄弟为用神"};
        }
        if (containsAny(question, "自己", "本人", "身体", "出行", "运气", "运势", "平安")) {
            return new String[]{"世爻", "所问关乎自身，以世爻为用神"};
        }
        return new String[]{"世爻", "未能明确归类，以世爻为用神，" + context};
    }

    private boolean containsAny(String text, String... keywords) {
        for (String keyword : keywords) {
            if (text.contains(keyword)) {
                return true;
            }
        }
        return false;
    }

    private String normalizeMethod(String method) {
        if (method == null || method.trim().isEmpty()) {
            return METHOD_COIN;
        }
        String value = method.trim().toLowerCase();
        if (METHOD_COIN.equals(value) || METHOD_NUMBER.equals(value) || METHOD_MANUAL.equals(value)) {
            return value;
        }
        throw new IllegalArgumentException("不支持的起卦方式：" + method);
    }

    private String methodName(String method) {
        if (METHOD_NUMBER.equals(method)) {
            return "数字起卦";
        }
        if (METHOD_MANUAL.equals(method)) {
            return "手动指定六爻";
        }
        return "铜钱摇卦";
    }
}
