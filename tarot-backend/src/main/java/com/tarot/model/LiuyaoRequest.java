package com.tarot.model;

import java.util.List;

/**
 * 六爻起卦请求。
 */
public class LiuyaoRequest {

    /** 起卦方式：coin（铜钱摇卦）/ number（数字起卦）/ manual（手动指定） */
    private String method = "coin";

    /** 所问之事 */
    private String question = "";

    /** 手动起卦时的六爻数据，索引 0 = 初爻 */
    private List<ManualLine> lines;

    /** 数字起卦：第一个数（定上卦） */
    private Integer numberA;
    /** 数字起卦：第二个数（定下卦与动爻） */
    private Integer numberB;

    public String getMethod() {
        return method;
    }

    public void setMethod(String method) {
        this.method = method;
    }

    public String getQuestion() {
        return question;
    }

    public void setQuestion(String question) {
        this.question = question;
    }

    public List<ManualLine> getLines() {
        return lines;
    }

    public void setLines(List<ManualLine> lines) {
        this.lines = lines;
    }

    public Integer getNumberA() {
        return numberA;
    }

    public void setNumberA(Integer numberA) {
        this.numberA = numberA;
    }

    public Integer getNumberB() {
        return numberB;
    }

    public void setNumberB(Integer numberB) {
        this.numberB = numberB;
    }

    /**
     * 手动指定的一爻。
     */
    public static class ManualLine {
        /** true 为阳爻 */
        private boolean yang;
        /** 是否为动爻 */
        private boolean moving;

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
    }
}
