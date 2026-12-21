package com.tarot.agent;

import java.util.regex.Pattern;

/** 先匹配具体场景，最后回退到通用提示。 */
enum Topic {
    HEXAGRAM("卦爻", "世应|世爻|应爻|动爻|静卦|本卦|变卦|用神|月建|日辰|旬空|[初一二三四五上1-6]爻|第六爻",
            "先核对所问的爻位和动静，再结合实际情况判断。"),
    CHOICE("选择", "[^我你他她们,。]还是(?!很|有点|担心|觉得|想|喜欢)|二选一|取舍|选哪个|哪个更|两份",
            "把两个选项放在一起，分别写下最看重的收益和无法承受的代价。哪一项可以先小范围尝试？"),
    COMMUNICATION("沟通", "沟通|联系|开口|说清|表达|聊天",
            "选一个具体场景，用「我注意到……我希望……」开头。先听对方怎么理解，再讨论下一步。"),
    RELATIONSHIP("关系", "感情|恋爱|复合|对象|喜欢[你我他她]|婚姻|伴侣",
            "写下对方最近的一个实际行动，再写下你对它的解释。找一个合适的时机向对方确认你的猜测。"),
    INTERVIEW("面试", "面试|应聘|简历",
            "挑一个最符合岗位要求的经历，练习用一分钟讲清你做了什么、结果怎样。"),
    INTERNSHIP("实习", "实习|兼职",
            "先确认每周投入、带教安排和能完成的项目。两周后复盘，这段经历能否帮助你判断长期方向？"),
    CAREER("职业", "工作|跳槽|职业|事业|离职|岗位|转行|升职",
            "列出希望下一份工作改善的两个条件，分别找一位从业者核实，看看实际工作与预期差多少。"),
    STUDY("学习", "学习|考研|备考|学校|考试|读研|专业",
            "先用一次限时练习确认最薄弱的部分，安排一周针对性练习，再用同类题检查变化。"),
    ACTION("行动", "下一步|怎么办|怎么做|行动|计划",
            "把想做的事缩小到明天能完成的一步，提前写下什么反馈会让你继续或调整。"),
    GENERAL("自我探索", "",
            "把最有共鸣的关键词和最近的一件事联系起来。你能改变其中的哪个细节？");

    final String label;
    final String advice;
    private final Pattern keywords;

    Topic(String label, String keywords, String advice) {
        this.label = label;
        this.keywords = Pattern.compile(keywords);
        this.advice = advice;
    }

    static Topic match(String question) {
        question = ReadingFacts.normalize(question);
        for (Topic topic : values()) {
            if (topic == GENERAL) break;
            if (topic.keywords.matcher(question).find()) return topic;
        }
        return question.contains("关系") || question.contains("喜欢") ? RELATIONSHIP : GENERAL;
    }
}
