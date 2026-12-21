const labels = ['初爻', '二爻', '三爻', '四爻', '五爻', '上爻'];
const guidance = {
    coin: '三枚铜钱连掷六次，从初爻到上爻依次成卦。',
    number: '第一个数定上卦，第二个数定下卦，两数之和除以 6 的余数定动爻，余数为 0 时取上爻。',
    manual: '从下往上录入。少阳选阳，少阴选阴，老阳和老阴还需勾选动爻。'
};
const method = () => $('[name=method]:checked').value;
function line(yang) {
    return `<i class="bar ${yang ? 'yang' : 'yin'}" role="img" aria-label="${yang ? '阳爻' : '阴爻'}"></i>`;
}

$('#manualPanel').innerHTML = labels.map((label, i) =>
    `<div class="manual-row" role="group" aria-label="${label}">
        <span>${label}</span>
        <label><input type="radio" name="line-${i}" value="yang" checked>阳 ${line(true)}</label>
        <label><input type="radio" name="line-${i}" value="yin">阴 ${line(false)}</label>
        <label><input type="checkbox" id="moving-${i}">动爻</label>
    </div>`).reverse().join('');

function updateMethod() {
    const value = method();
    $('#numberPanel').disabled = $('#numberPanel').hidden = value !== 'number';
    $('#manualPanel').hidden = value !== 'manual';
    $('#coinPanel').hidden = value !== 'coin';
    $('.hint').textContent = guidance[value];
}
$('#setup').addEventListener('change', updateMethod);
$('#setup').addEventListener('reset', () => queueMicrotask(updateMethod));
updateMethod();

function cast(question) {
    const body = {method: method(), question};
    if (body.method === 'number') {
        body.numberA = $('#numberA').valueAsNumber;
        body.numberB = $('#numberB').valueAsNumber;
    }
    if (body.method === 'manual') {
        body.lines = labels.map((_, i) => ({
            yang: $(`[name=line-${i}]:checked`).value === 'yang',
            moving: $('#moving-' + i).checked
        }));
    }
    return body;
}

function hexagram(title, hex) {
    if (!hex) return '<div><h2>静卦</h2><p>无动爻，以本卦为准</p></div>';
    const e = escapeHtml;
    return `<div>
        <span>${title}</span><h2>${e(hex.name)}</h2>
        <p>${e(hex.trigramText)} · ${e(hex.palace)}属${e(hex.palaceElement)}</p>
        <p>${e(hex.brief)}</p>
    </div>`;
}

function row(item) {
    const e = escapeHtml;
    const change = item.moving ? `${e(item.changedRelative)}<span>${e(item.changedNajia)}${e(item.changedElement)}</span>` : '';
    return `<tr class="${item.moving ? 'moving' : ''}">
        <th scope="row">${e(item.positionName)}</th>
        <td>${e(item.god)}</td>
        <td>${e(item.relative)}<span>${e(item.najia)}${e(item.element)}</span></td>
        <td>${e(item.shiYing)}</td>
        <td>${line(item.yang)}</td>
        <td>${item.moving ? item.yang ? '○' : '×' : ''}</td>
        <td>${item.moving ? line(item.changedYang) : ''}</td><td>${change}</td>
    </tr>`;
}

function renderHexagram({result: r}) {
    const e = escapeHtml;
    const {original, changed, lines} = r;
    $('#meta').textContent = r.methodName + ' · ' + r.divinedAt;
    $('#details').innerHTML = `<div class="panel chart">
        <p>${e(r.yearGanZhi)}年　${e(r.monthGanZhi)}月　${e(r.dayGanZhi)}日　${e(r.hourGanZhi)}时</p>
        <p>月建 ${e(r.monthBranch)}　日辰 ${e(r.dayBranch)}　旬空 ${e(r.xunKong)}</p>
        <div class="pair">${hexagram('本卦', original)}${icon('arrow')}${hexagram('变卦', changed)}</div>
        <table aria-label="六爻排盘">
          <thead><tr><th>爻位</th><th>六神</th><th>六亲<wbr>纳甲</th><th>世应</th>
            <th>本卦</th><th>动</th><th>变爻</th><th>变爻<wbr>六亲</th></tr></thead>
          <tbody>${[...lines].reverse().map(row).join('')}</tbody>
        </table>
        <p class="legend">实线为阳，断线为阴。○ 老阳变阴，× 老阴变阳。</p>
        <details><summary>排盘说明</summary>${e(r.note)}</details>
    </div>`;

    const describe = pos => {
        const item = lines[pos - 1];
        return `${e(item.positionName)}（${e(item.relative)}${e(item.najia)}${e(item.element)}）`;
    };
    const moves = lines.filter(item => item.moving).map(item =>
        `${describe(item.position)}变为${e(item.changedRelative)}${e(item.changedNajia)}${e(item.changedElement)}`);
    $('#reading').innerHTML = `
        <p><b>参考用神</b>　${e(r.yongShen)} · ${e(r.yongShenReason)}</p>
        <p><b>世应</b>　世爻在${describe(original.shiYao)}，应爻在${describe(original.yingYao)}。</p>
        <p><b>动变</b>　${changed ? moves.join('，') + '。变卦为' + e(changed.name) + '。' : '本卦无动爻，为静卦。'}</p>`;
}

setupReading(cast, renderHexagram);
