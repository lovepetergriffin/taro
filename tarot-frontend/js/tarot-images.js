// 塔罗牌图片映射表 - 完整版
const TAROT_IMAGES = {
    // ==================== 大阿卡那 (22张) ====================
    // 正位
    'fool_upright': 'images/major/upright/fool_upright.png',
    'magician_upright': 'images/major/upright/magician_upright.jpg',
    'high_priestess_upright': 'images/major/upright/high_priestess_upright.png',
    'empress_upright': 'images/major/upright/empress_upright.png',
    'emperor_upright': 'images/major/upright/emperor_upright.png',
    'hierophant_upright': 'images/major/upright/hierophant_upright.jpg',
    'lovers_upright': 'images/major/upright/lovers_upright.jpg',
    'chariot_upright': 'images/major/upright/chariot_upright.jpg',
    'strength_upright': 'images/major/upright/strength_upright.jpg',
    'hermit_upright': 'images/major/upright/hermit_upright.jpg',
    'wheel_of_fortune_upright': 'images/major/upright/wheel_of_fortune_upright.jpg',
    'justice_upright': 'images/major/upright/justice_upright.jpg',
    'hanged_man_upright': 'images/major/upright/hanged_man_upright.png',
    'death_upright': 'images/major/upright/death_upright.png',
    'temperance_upright': 'images/major/upright/temperance_upright.png',
    'devil_upright': 'images/major/upright/devil_upright.jpg',
    'tower_upright': 'images/major/upright/tower_upright.png',
    'star_upright': 'images/major/upright/star_upright.jpg',
    'moon_upright': 'images/major/upright/moon_upright.png',
    'sun_upright': 'images/major/upright/sun_upright.png',
    'judgement_upright': 'images/major/upright/judgement_upright.png',
    'world_upright': 'images/major/upright/world_upright.jpg',
    
    // 逆位
    'fool_reversed': 'images/major/reversed/fool_reversed.png',
    'magician_reversed': 'images/major/reversed/magician_reversed.jpg',
    'high_priestess_reversed': 'images/major/reversed/high_priestess_reversed.png',
    'empress_reversed': 'images/major/reversed/empress_reversed.png',
    'emperor_reversed': 'images/major/reversed/emperor_reversed.png',
    'hierophant_reversed': 'images/major/reversed/hierophant_reversed.jpg',
    'lovers_reversed': 'images/major/reversed/lovers_reversed.jpg',
    'chariot_reversed': 'images/major/reversed/chariot_reversed.jpg',
    'strength_reversed': 'images/major/reversed/strength_reversed.jpg',
    'hermit_reversed': 'images/major/reversed/hermit_reversed.jpg',
    'wheel_of_fortune_reversed': 'images/major/reversed/wheel_of_fortune_reversed.jpg',
    'justice_reversed': 'images/major/reversed/justice_reversed.jpg',
    'hanged_man_reversed': 'images/major/reversed/hanged_man_reversed.png',
    'death_reversed': 'images/major/reversed/death_reversed.png',
    'temperance_reversed': 'images/major/reversed/temperance_reversed.png',
    'devil_reversed': 'images/major/reversed/devil_reversed.jpg',
    'tower_reversed': 'images/major/reversed/tower_reversed.png',
    'star_reversed': 'images/major/reversed/star_reversed.jpg',
    'moon_reversed': 'images/major/reversed/moon_reversed.png',
    'sun_reversed': 'images/major/reversed/sun_reversed.png',
    'judgement_reversed': 'images/major/reversed/judgement_reversed.png',
    'world_reversed': 'images/major/reversed/world_reversed.jpg',

    // ==================== 权杖组 ====================
    // 正位
    'wand_01_upright': 'images/minor/wands/upright/wand_01_upright.png',
    'wand_02_upright': 'images/minor/wands/upright/wand_02_upright.png',
    'wand_03_upright': 'images/minor/wands/upright/wand_03_upright.png',
    'wand_04_upright': 'images/minor/wands/upright/wand_04_upright.png',
    'wand_05_upright': 'images/minor/wands/upright/wand_05_upright.png',
    'wand_06_upright': 'images/minor/wands/upright/wand_06_upright.png',
    'wand_07_upright': 'images/minor/wands/upright/wand_07_upright.png',
    'wand_08_upright': 'images/minor/wands/upright/wand_08_upright.png',
    'wand_09_upright': 'images/minor/wands/upright/wand_09_upright.png',
    'wand_10_upright': 'images/minor/wands/upright/wand_10_upright.png',
    'wand_page_upright': 'images/minor/wands/upright/wand_page_upright.png',
    'wand_knight_upright': 'images/minor/wands/upright/wand_knight_upright.png',
    'wand_queen_upright': 'images/minor/wands/upright/wand_queen_upright.png',
    'wand_king_upright': 'images/minor/wands/upright/wand_king_upright.png',
    
    // 逆位
    'wand_01_reversed': 'images/minor/wands/reversed/wand_01_reversed.png',
    'wand_02_reversed': 'images/minor/wands/reversed/wand_02_reversed.png',
    'wand_03_reversed': 'images/minor/wands/reversed/wand_03_reversed.png',
    'wand_04_reversed': 'images/minor/wands/reversed/wand_04_reversed.png',
    'wand_05_reversed': 'images/minor/wands/reversed/wand_05_reversed.png',
    'wand_06_reversed': 'images/minor/wands/reversed/wand_06_reversed.png',
    'wand_07_reversed': 'images/minor/wands/reversed/wand_07_reversed.png',
    'wand_08_reversed': 'images/minor/wands/reversed/wand_08_reversed.png',
    'wand_09_reversed': 'images/minor/wands/reversed/wand_09_reversed.png',
    'wand_10_reversed': 'images/minor/wands/reversed/wand_10_reversed.png',
    'wand_page_reversed': 'images/minor/wands/reversed/wand_page_reversed.png',
    'wand_knight_reversed': 'images/minor/wands/reversed/wand_knight_reversed.png',
    'wand_queen_reversed': 'images/minor/wands/reversed/wand_queen_reversed.png',
    'wand_king_reversed': 'images/minor/wands/reversed/wand_king_reversed.png',

    // ==================== 圣杯组 ====================
    // 正位
    'cup_01_upright': 'images/minor/cups/upright/cup_01_upright.png',
    'cup_02_upright': 'images/minor/cups/upright/cup_02_upright.png',
    'cup_03_upright': 'images/minor/cups/upright/cup_03_upright.png',
    'cup_04_upright': 'images/minor/cups/upright/cup_04_upright.png',
    'cup_05_upright': 'images/minor/cups/upright/cup_05_upright.png',
    'cup_06_upright': 'images/minor/cups/upright/cup_06_upright.png',
    'cup_07_upright': 'images/minor/cups/upright/cup_07_upright.png',
    'cup_08_upright': 'images/minor/cups/upright/cup_08_upright.png',
    'cup_09_upright': 'images/minor/cups/upright/cup_09_upright.png',
    'cup_10_upright': 'images/minor/cups/upright/cup_10_upright.png',
    'cup_page_upright': 'images/minor/cups/upright/cup_page_upright.png',
    'cup_knight_upright': 'images/minor/cups/upright/cup_knight_upright.png',
    'cup_queen_upright': 'images/minor/cups/upright/cup_queen_upright.png',
    'cup_king_upright': 'images/minor/cups/upright/cup_king_upright.png',
    
    // 逆位
    'cup_01_reversed': 'images/minor/cups/reversed/cup_01_reversed.png',
    'cup_02_reversed': 'images/minor/cups/reversed/cup_02_reversed.png',
    'cup_03_reversed': 'images/minor/cups/reversed/cup_03_reversed.png',
    'cup_04_reversed': 'images/minor/cups/reversed/cup_04_reversed.png',
    'cup_05_reversed': 'images/minor/cups/reversed/cup_05_reversed.png',
    'cup_06_reversed': 'images/minor/cups/reversed/cup_06_reversed.png',
    'cup_07_reversed': 'images/minor/cups/reversed/cup_07_reversed.png',
    'cup_08_reversed': 'images/minor/cups/reversed/cup_08_reversed.png',
    'cup_09_reversed': 'images/minor/cups/reversed/cup_09_reversed.png',
    'cup_10_reversed': 'images/minor/cups/reversed/cup_10_reversed.png',
    'cup_page_reversed': 'images/minor/cups/reversed/cup_page_reversed.png',
    'cup_knight_reversed': 'images/minor/cups/reversed/cup_knight_reversed.png',
    'cup_queen_reversed': 'images/minor/cups/reversed/cup_queen_reversed.png',
    'cup_king_reversed': 'images/minor/cups/reversed/cup_king_reversed.png',

    // ==================== 宝剑组 ====================
    // 正位
    'sword_01_upright': 'images/minor/swords/upright/sword_01_upright.png',
    'sword_02_upright': 'images/minor/swords/upright/sword_02_upright.png',
    'sword_03_upright': 'images/minor/swords/upright/sword_03_upright.png',
    'sword_04_upright': 'images/minor/swords/upright/sword_04_upright.png',
    'sword_05_upright': 'images/minor/swords/upright/sword_05_upright.png',
    'sword_06_upright': 'images/minor/swords/upright/sword_06_upright.png',
    'sword_07_upright': 'images/minor/swords/upright/sword_07_upright.png',
    'sword_08_upright': 'images/minor/swords/upright/sword_08_upright.png',
    'sword_09_upright': 'images/minor/swords/upright/sword_09_upright.png',
    'sword_10_upright': 'images/minor/swords/upright/sword_10_upright.png',
    'sword_page_upright': 'images/minor/swords/upright/sword_page_upright.png',
    'sword_knight_upright': 'images/minor/swords/upright/sword_knight_upright.png',
    'sword_queen_upright': 'images/minor/swords/upright/sword_queen_upright.png',
    'sword_king_upright': 'images/minor/swords/upright/sword_king_upright.png',
    
    // 逆位
    'sword_01_reversed': 'images/minor/swords/reversed/sword_01_reversed.png',
    'sword_02_reversed': 'images/minor/swords/reversed/sword_02_reversed.png',
    'sword_03_reversed': 'images/minor/swords/reversed/sword_03_reversed.png',
    'sword_04_reversed': 'images/minor/swords/reversed/sword_04_reversed.png',
    'sword_05_reversed': 'images/minor/swords/reversed/sword_05_reversed.png',
    'sword_06_reversed': 'images/minor/swords/reversed/sword_06_reversed.png',
    'sword_07_reversed': 'images/minor/swords/reversed/sword_07_reversed.png',
    'sword_08_reversed': 'images/minor/swords/reversed/sword_08_reversed.png',
    'sword_09_reversed': 'images/minor/swords/reversed/sword_09_reversed.png',
    'sword_10_reversed': 'images/minor/swords/reversed/sword_10_reversed.png',
    'sword_page_reversed': 'images/minor/swords/reversed/sword_page_reversed.png',
    'sword_knight_reversed': 'images/minor/swords/reversed/sword_knight_reversed.png',
    'sword_queen_reversed': 'images/minor/swords/reversed/sword_queen_reversed.png',
    'sword_king_reversed': 'images/minor/swords/reversed/sword_king_reversed.png',

    // ==================== 星币组 ====================
    // 正位
    'pentacle_01_upright': 'images/minor/pentacles/upright/pentacle_01_upright.png',
    'pentacle_02_upright': 'images/minor/pentacles/upright/pentacle_02_upright.png',
    'pentacle_03_upright': 'images/minor/pentacles/upright/pentacle_03_upright.png',
    'pentacle_04_upright': 'images/minor/pentacles/upright/pentacle_04_upright.png',
    'pentacle_05_upright': 'images/minor/pentacles/upright/pentacle_05_upright.png',
    'pentacle_06_upright': 'images/minor/pentacles/upright/pentacle_06_upright.png',
    'pentacle_07_upright': 'images/minor/pentacles/upright/pentacle_07_upright.png',
    'pentacle_08_upright': 'images/minor/pentacles/upright/pentacle_08_upright.png',
    'pentacle_09_upright': 'images/minor/pentacles/upright/pentacle_09_upright.png',
    'pentacle_10_upright': 'images/minor/pentacles/upright/pentacle_10_upright.png',
    'pentacle_page_upright': 'images/minor/pentacles/upright/pentacle_page_upright.png',
    'pentacle_knight_upright': 'images/minor/pentacles/upright/pentacle_knight_upright.png',
    'pentacle_queen_upright': 'images/minor/pentacles/upright/pentacle_queen_upright.png',
    'pentacle_king_upright': 'images/minor/pentacles/upright/pentacle_king_upright.png',
    
    // 逆位
    'pentacle_01_reversed': 'images/minor/pentacles/reversed/pentacle_01_reversed.png',
    'pentacle_02_reversed': 'images/minor/pentacles/reversed/pentacle_02_reversed.png',
    'pentacle_03_reversed': 'images/minor/pentacles/reversed/pentacle_03_reversed.png',
    'pentacle_04_reversed': 'images/minor/pentacles/reversed/pentacle_04_reversed.png',
    'pentacle_05_reversed': 'images/minor/pentacles/reversed/pentacle_05_reversed.png',
    'pentacle_06_reversed': 'images/minor/pentacles/reversed/pentacle_06_reversed.png',
    'pentacle_07_reversed': 'images/minor/pentacles/reversed/pentacle_07_reversed.png',
    'pentacle_08_reversed': 'images/minor/pentacles/reversed/pentacle_08_reversed.png',
    'pentacle_09_reversed': 'images/minor/pentacles/reversed/pentacle_09_reversed.png',
    'pentacle_10_reversed': 'images/minor/pentacles/reversed/pentacle_10_reversed.png',
    'pentacle_page_reversed': 'images/minor/pentacles/reversed/pentacle_page_reversed.png',
    'pentacle_knight_reversed': 'images/minor/pentacles/reversed/pentacle_knight_reversed.png',
    'pentacle_queen_reversed': 'images/minor/pentacles/reversed/pentacle_queen_reversed.png',
    'pentacle_king_reversed': 'images/minor/pentacles/reversed/pentacle_king_reversed.png',
};

// 获取图片路径
function getCardImagePath(imageKey) {
    const path = TAROT_IMAGES[imageKey];
    if (path) {
        return path;
    }
    // 没有图片时返回空字符串，触发文字降级显示
    console.warn('未找到图片:', imageKey);
    return '';
}

// 预加载单张图片
function preloadImage(imageKey) {
    return new Promise((resolve) => {
        const path = getCardImagePath(imageKey);
        if (!path) {
            resolve(false);
            return;
        }
        const img = new Image();
        img.onload = () => resolve(true);
        img.onerror = () => resolve(false);
        img.src = path;
    });
}

// 批量预加载
async function preloadImages(imageKeys) {
    const promises = imageKeys.map(key => preloadImage(key));
    const results = await Promise.all(promises);
    return results.filter(r => r === true).length;
}