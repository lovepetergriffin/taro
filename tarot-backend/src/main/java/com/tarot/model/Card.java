package com.tarot.model;

import java.util.HashMap;
import java.util.Map;

public class Card {
    private String name;
    private String type;
    private boolean upright;
    private String meaning;
    private String imageKey;
    
    public Card() {}
    
    public Card(String name, String type, boolean upright, String meaning) {
        this.name = name;
        this.type = type;
        this.upright = upright;
        this.meaning = meaning;
        this.imageKey = generateImageKey(name, upright);
    }
    
    /** 中文牌名 -> 英文图片键。只构建一次，避免每构造一张牌就重建 78 条映射。 */
    private static final Map<String, String> NAME_TO_KEY = new HashMap<>();

    static {
    NAME_TO_KEY.put("愚者", "fool");
    NAME_TO_KEY.put("魔术师", "magician");
    NAME_TO_KEY.put("女祭司", "high_priestess");
    NAME_TO_KEY.put("女皇", "empress");
    NAME_TO_KEY.put("皇帝", "emperor");
    NAME_TO_KEY.put("教皇", "hierophant");
    NAME_TO_KEY.put("恋人", "lovers");
    NAME_TO_KEY.put("战车", "chariot");
    NAME_TO_KEY.put("力量", "strength");
    NAME_TO_KEY.put("隐士", "hermit");
    NAME_TO_KEY.put("命运之轮", "wheel_of_fortune");
    NAME_TO_KEY.put("正义", "justice");
    NAME_TO_KEY.put("倒吊人", "hanged_man");
    NAME_TO_KEY.put("死神", "death");
    NAME_TO_KEY.put("节制", "temperance");
    NAME_TO_KEY.put("恶魔", "devil");
    NAME_TO_KEY.put("高塔", "tower");
    NAME_TO_KEY.put("星星", "star");
    NAME_TO_KEY.put("月亮", "moon");
    NAME_TO_KEY.put("太阳", "sun");
    NAME_TO_KEY.put("审判", "judgement");
    NAME_TO_KEY.put("世界", "world");
    NAME_TO_KEY.put("权杖一", "wand_01");
    NAME_TO_KEY.put("权杖二", "wand_02");
    NAME_TO_KEY.put("权杖三", "wand_03");
    NAME_TO_KEY.put("权杖四", "wand_04");
    NAME_TO_KEY.put("权杖五", "wand_05");
    NAME_TO_KEY.put("权杖六", "wand_06");
    NAME_TO_KEY.put("权杖七", "wand_07");
    NAME_TO_KEY.put("权杖八", "wand_08");
    NAME_TO_KEY.put("权杖九", "wand_09");
    NAME_TO_KEY.put("权杖十", "wand_10");
    NAME_TO_KEY.put("权杖侍从", "wand_page");
    NAME_TO_KEY.put("权杖骑士", "wand_knight");
    NAME_TO_KEY.put("权杖王后", "wand_queen");
    NAME_TO_KEY.put("权杖国王", "wand_king");
    NAME_TO_KEY.put("圣杯一", "cup_01");
    NAME_TO_KEY.put("圣杯二", "cup_02");
    NAME_TO_KEY.put("圣杯三", "cup_03");
    NAME_TO_KEY.put("圣杯四", "cup_04");
    NAME_TO_KEY.put("圣杯五", "cup_05");
    NAME_TO_KEY.put("圣杯六", "cup_06");
    NAME_TO_KEY.put("圣杯七", "cup_07");
    NAME_TO_KEY.put("圣杯八", "cup_08");
    NAME_TO_KEY.put("圣杯九", "cup_09");
    NAME_TO_KEY.put("圣杯十", "cup_10");
    NAME_TO_KEY.put("圣杯侍从", "cup_page");
    NAME_TO_KEY.put("圣杯骑士", "cup_knight");
    NAME_TO_KEY.put("圣杯王后", "cup_queen");
    NAME_TO_KEY.put("圣杯国王", "cup_king");
    NAME_TO_KEY.put("宝剑一", "sword_01");
    NAME_TO_KEY.put("宝剑二", "sword_02");
    NAME_TO_KEY.put("宝剑三", "sword_03");
    NAME_TO_KEY.put("宝剑四", "sword_04");
    NAME_TO_KEY.put("宝剑五", "sword_05");
    NAME_TO_KEY.put("宝剑六", "sword_06");
    NAME_TO_KEY.put("宝剑七", "sword_07");
    NAME_TO_KEY.put("宝剑八", "sword_08");
    NAME_TO_KEY.put("宝剑九", "sword_09");
    NAME_TO_KEY.put("宝剑十", "sword_10");
    NAME_TO_KEY.put("宝剑侍从", "sword_page");
    NAME_TO_KEY.put("宝剑骑士", "sword_knight");
    NAME_TO_KEY.put("宝剑王后", "sword_queen");
    NAME_TO_KEY.put("宝剑国王", "sword_king");
    NAME_TO_KEY.put("星币一", "pentacle_01");
    NAME_TO_KEY.put("星币二", "pentacle_02");
    NAME_TO_KEY.put("星币三", "pentacle_03");
    NAME_TO_KEY.put("星币四", "pentacle_04");
    NAME_TO_KEY.put("星币五", "pentacle_05");
    NAME_TO_KEY.put("星币六", "pentacle_06");
    NAME_TO_KEY.put("星币七", "pentacle_07");
    NAME_TO_KEY.put("星币八", "pentacle_08");
    NAME_TO_KEY.put("星币九", "pentacle_09");
    NAME_TO_KEY.put("星币十", "pentacle_10");
    NAME_TO_KEY.put("星币侍从", "pentacle_page");
    NAME_TO_KEY.put("星币骑士", "pentacle_knight");
    NAME_TO_KEY.put("星币王后", "pentacle_queen");
    NAME_TO_KEY.put("星币国王", "pentacle_king");
    }

    private String generateImageKey(String name, boolean upright) {
        String englishName = NAME_TO_KEY.getOrDefault(name, name.replaceAll("[^a-zA-Z]", "_"));
        return englishName + "_" + (upright ? "upright" : "reversed");
    }
    
    public String getName() { return name; }
    public void setName(String name) { this.name = name; }
    public String getType() { return type; }
    public void setType(String type) { this.type = type; }
    public boolean isUpright() { return upright; }
    public void setUpright(boolean upright) { this.upright = upright; }
    public String getMeaning() { return meaning; }
    public void setMeaning(String meaning) { this.meaning = meaning; }
    public String getImageKey() { return imageKey; }
    public void setImageKey(String imageKey) { this.imageKey = imageKey; }
    public String getOrientation() { return upright ? "正位" : "逆位"; }
}
