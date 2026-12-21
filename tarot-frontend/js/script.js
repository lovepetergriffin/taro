const spreadNames = {1: '单牌阵', 3: '三牌阵', 5: '十字阵', 7: '七脉轮阵', 10: '凯尔特十字'};
const positions = {
    1: ['此刻的启示'],
    3: ['过去', '现在', '未来'],
    5: ['现状', '阻碍', '助力', '建议', '发展方向'],
    7: ['海底轮', '脐轮', '太阳轮', '心轮', '喉轮', '眉心轮', '顶轮'],
    10: ['现状', '挑战', '根源', '过去', '目标', '近期发展', '自身态度', '外部影响', '希望与担忧', '结果倾向']
};
const spread = $('#drawCountSelect');
const custom = $('#customDrawCount');
const zoom = makeDialog('zoom', '牌面详情', '<div id="cardDetail"></div>');

function updateDeck() {
    const limit = {1: 22, 2: 56, 3: 78}[$('[name=deckType]:checked').value];
    custom.disabled = custom.hidden = spread.value !== 'custom';
    custom.max = limit;
    if (+custom.value > limit) custom.value = limit;
    $('.hint').textContent = custom.hidden
        ? positions[spread.value].join(' · ')
        : `当前牌库可抽 1 到 ${limit} 张牌。`;
}
$('[name=deckType]').closest('fieldset').addEventListener('change', updateDeck);
spread.onchange = updateDeck;
$('#setup').addEventListener('reset', () => queueMicrotask(updateDeck));
updateDeck();

// 每张牌用独立的图案或花色与点数组合，离线也能查看。
const symbols = {
    fool: 'M4 31 19 10 29 25 36 16 46 31M25 39h19M33 6v6m-3-3h6M4 38h9',
    magician: 'M24 24C4-6-4 52 24 24S52 54 24 24ZM24 4v8M24 36v8',
    high_priestess: 'M10 6v36M38 6v36M15 18a10 10 0 1 0 18 0q-9 9-18 0M6 6h8M34 6h8',
    empress: 'M24 31C-9 10 21 1 24 17 27 1 57 10 24 31ZM24 31v13M17 38h14',
    emperor: 'M5 11 15 24 24 6 33 24 43 11 38 35H10ZM11 40h26M24 22v7',
    hierophant: 'M24 4v40M15 10h18M11 19h26M7 28h34M15 44h18',
    lovers: 'M24 41C-18 13 19-4 24 18 29-4 66 13 24 41Z',
    chariot: 'M5 8h38L33 22H15ZM24 8v14M8 29h32M15 36a5 5 0 1 0 0 .1M43 36a5 5 0 1 0 0 .1',
    strength: 'M8 30a7 7 0 1 1 7 7C43-13-4 12 24 8c25-5 4 39 18 29',
    hermit: 'M11 17h26v21H11zM8 17l16-9 16 9M24 4v4M9 42h30M24 21v12M18 27h12',
    wheel_of_fortune: 'M24 5a19 19 0 1 0 .1 0M24 5v38M5 24h38M11 11l26 26M11 37l26-26M24 16a8 8 0 1 0 .1 0',
    justice: 'M24 5v36M15 41h18M5 12h38M10 12 3 28h14ZM38 12l-7 16h14ZM3 28q7 11 14 0M31 28q7 11 14 0',
    hanged_man: 'M5 6h38M24 6v23M24 6 12 20h20M15 32l9-8 9 8M24 32a5 5 0 1 0 .1 0',
    death: 'M15 39v-7a15 15 0 1 1 18 0v7zM20 34v5M28 34v5M18 20a3 3 0 1 0 .1 0M30 20a3 3 0 1 0 .1 0',
    temperance: 'M7 6h13v10q-6 7-13 0ZM13 20v9m-5 0h10M28 19h13v11q-6 7-13 0ZM35 34v9m-5 0h10M20 10q5 2 4 11t9 4',
    devil: 'M24 43 12 7l30 22H6L36 7Z',
    tower: 'M10 43h28L34 19H14ZM31 3 17 25h10l-6 12 14-17h-9Z',
    star: 'M24 2 28 18 39 9 31 21 46 24 31 27 39 39 28 30 24 46 20 30 9 39 17 27 2 24 17 21 9 9 20 18Z',
    moon: 'M32 5a19 19 0 1 0 9 31A20 20 0 0 1 32 5ZM36 12v12m-6-6h12',
    sun: 'M24 12a12 12 0 1 0 .1 0M24 2v6m0 32v6M2 24h6m32 0h6M8 8l5 5m22 22 5 5M8 40l5-5m22-22 5-5',
    judgement: 'M6 16h14L40 5v34L20 27H6ZM14 27v13h6V16',
    world: 'M24 4a20 20 0 1 0 .1 0M24 4c-13 9-13 31 0 40 13-9 13-31 0-40M4 24h40M8 12q16 8 32 0M8 36q16-8 32 0',
    sword: 'M24 2 19 12v20h10V12ZM12 32h24M24 32v13M20 44h8',
    wand: 'M9 42 34 5l4 3L13 45ZM21 23Q7 21 11 9q12 4 10 14M24 29q6-11 18-7-4 11-18 7',
    cup: 'M9 6h30q0 22-15 22T9 6ZM24 28v12m-11 2h22M14 12h20M24 15v8m-4-4h8',
    pentacle: 'M24 3a21 21 0 1 0 .1 0M24 5 13 39 42 17H6L35 39Z'
};
const suits = {wand: '#71303a', cup: '#116061', sword: '#234477', pentacle: '#475729'};
const roman = '0 I II III IV V VI VII VIII IX X XI XII XIII XIV XV XVI XVII XVIII XIX XX XXI'.split(' ');
const rays = Array.from({length: 60}, (_, i) =>
    `<path d="M90 91v-${i % 3 ? 6 : 15}" transform="rotate(${i * 6} 90 140)"/>`).join('');

function illustration(card) {
    const key = card.imageKey.replace(/_(upright|reversed)$/, '');
    const [suit, rank] = key.split('_');
    const minor = Object.hasOwn(suits, suit);
    const number = minor ? (Number(rank) || {page:11, knight:12, queen:13, king:14}[rank])
        : Object.keys(symbols).indexOf(key);
    return `<svg viewBox="0 0 180 294" aria-hidden="true">
      <rect width="180" height="294" rx="9" fill="${minor ? suits[suit] : '#3c345c'}"/>
      <g fill="none" stroke="#f6ce87">
        <rect x="5" y="5" width="170" height="284" rx="6"/>
        <path d="M12 42Q40 38 42 12H138Q140 38 168 42V252Q140 256 138 282H42Q40 256 12 252Z"/>
        <path d="M12 140Q15 58 90 52Q165 58 168 140Q165 222 90 228Q15 222 12 140Z"/>
        <path d="M12 42 90 94 168 42M12 252 90 186 168 252M90 52 168 140 90 228 12 140Z" opacity=".55"/>
        <circle cx="90" cy="140" r="68" stroke-dasharray="1 4" stroke-width="2"/>
        <circle cx="90" cy="140" r="45" fill="#07162c"/>
        ${rays}
        <path transform="translate(54 104) scale(1.5)" stroke-width="1.4" stroke-linejoin="round"
          stroke-linecap="round" d="${symbols[minor ? suit : key] || symbols.star}"/>
      </g>
      <g fill="#ffe3ab" text-anchor="middle" font-size="20" font-family="Georgia,serif">
        <text x="90" y="39">${roman[number] || '✦'}</text>
        <text x="90" y="265" font-size="18">${escapeHtml(card.name)}</text>
        <text x="19" y="26">✧</text><text x="161" y="26">✧</text>
        <text x="19" y="281">✧</text><text x="161" y="281">✧</text>
      </g></svg>`;
}

function summarize(cards) {
    const n = cards.length;
    const upright = cards.filter(card => card.upright).length;
    $('#balance').innerHTML = `<span>正位 ${upright}</span><span>逆位 ${n - upright}</span>`;
    const keyword = i => escapeHtml(cards[i].meaning.split('、')[0]);
    if (n === 1) {
        return cards[0].upright
            ? `今天可以从「${keyword(0)}」入手。想一想，哪件小事能让你把它付诸行动？`
            : `这张逆位牌提示你留意「${keyword(0)}」。最近有没有让你感到卡住的事？试着换一个角度看它。`;
    }
    const trend = upright > n / 2 ? '正位较多，可以先找出能支持你的条件。'
        : upright === n / 2 ? '正逆位各半，可以对照机会与阻力做取舍。'
        : '逆位较多，可以先梳理眼下的阻碍，再决定下一步。';
    const timeline = n === 3 ? `回顾过去的「${keyword(0)}」，看看它如何影响现在的「${keyword(1)}」。面对未来，想想你会如何应对「${keyword(2)}」。` : '';
    return `<p>${trend}</p>${timeline ? `<p>${timeline}</p>` : ""}`;
}

function renderCards({cards, drawCount, custom}) {
    const n = cards.length;
    const preset = !custom;
    const labels = preset || n === 3 ? positions[drawCount] : null;
    $('#meta').textContent = `${preset ? spreadNames[n] : '自定义牌阵'} · ${n} 张牌 · 点击牌面放大`;
    $('#details').innerHTML = (n > 5 ? '<a class="skip" href="#reading">跳到解读 ↓</a>' : '') +
        `<div class="cards ${n === 1 ? 'single' : n === 3 ? 'three' : ''}"></div>`;
    cards.forEach((card, i) => {
        const button = document.createElement('button');
        button.className = 'card';
        button.dataset.direction = card.upright ? 'up' : 'down';
        button.setAttribute('aria-haspopup', 'dialog');
        button.innerHTML = `<span class="position">${labels?.[i] || '第 ' + (i + 1) + ' 张'}</span>
            <span class="frame"><span class="figure ${card.upright ? '' : 'inverted'}">${illustration(card)}</span></span>
            <strong>${escapeHtml(card.name)}<small class="orientation">${card.upright ? '正位' : '逆位'}</small></strong>
            <span class="kind">${escapeHtml(card.type)}</span><span class="meaning">${escapeHtml(card.meaning)}</span>`;
        if (USE_PRIVATE_IMAGES) {
            const path = getCardImagePath(card.imageKey);
            if (path) {
                const img = new Image();
                img.alt = card.name;
                img.onload = () => button.querySelector('.figure').replaceChildren(img);
                img.src = path;
            }
        }
        button.onclick = () => {
            $('#cardDetail').replaceChildren(...Array.from(button.children, el => el.cloneNode(true)));
            zoom.dataset.direction = button.dataset.direction;
            zoom.showModal();
            if (motionEnabled()) gsap.fromTo('#cardDetail', {scale: .92, opacity: 0},
                {scale: 1, opacity: 1, duration: .3, overwrite: true, clearProps: 'transform,opacity'});
        };
        $('.cards').append(button);
    });
    $('#reading').innerHTML = summarize(cards);
    requestAnimationFrame(revealSpread);
    const skip = $('.skip');
    if (skip) skip.onclick = event => {
        event.preventDefault();
        $('.summary').scrollIntoView();
    };
}

const motionEnabled = () => window.gsap && !matchMedia('(prefers-reduced-motion: reduce)').matches;
let deal;
function revealSpread() {
    deal?.progress(1).kill();
    if (!motionEnabled() || $('#result').hidden) return;
    // Only deal the first visible cards, even for a full 78-card deck.
    const cards = [...document.querySelectorAll('.card')].slice(0, 5)
        .filter(el => el.getBoundingClientRect().top < innerHeight);
    if (!cards.length) return;
    deal = gsap.timeline({defaults: {ease: 'power3.out', clearProps: 'transform,opacity'}});
    cards.forEach((el, i) => {
        const frame = el.querySelector('.frame');
        const rect = frame.getBoundingClientRect();
        const start = i * .11;
        deal.from(frame, {x: innerWidth / 2 - rect.left - rect.width / 2,
            y: 34, rotation: (i - (cards.length - 1) / 2) * 12, scale: .78,
            opacity: 0, duration: .64}, start)
            .from(el.querySelector('.figure'), {rotationY: 180, duration: .75,
                ease: 'power2.inOut'}, start + .19)
            .from(el.querySelectorAll('strong,.meaning'), {
                opacity: 0, y: 10, stagger: .06, duration: .4}, start + .55);
    });
    deal.from('.summary', {opacity: 0, y: 16, duration: .45}, .66);
}

setupReading(() => ({
    custom: !custom.hidden,
    deckType: Number($('[name=deckType]:checked').value),
    drawCount: +(custom.hidden ? spread : custom).value
}), renderCards);
