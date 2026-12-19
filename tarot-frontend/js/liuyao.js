// 六爻占卜 - liuyao.js

let currentResult = null;
let currentQuestion = '';

const divinateBtn = document.getElementById('divinateBtn');
const resetBtn = document.getElementById('resetBtn');
const loading = document.getElementById('loading');
const result = document.getElementById('result');
const hexTable = document.getElementById('hexTable');
const readingContent = document.getElementById('readingContent');
const questionDisplay = document.getElementById('questionDisplay');
const aiAnalysisToggle = document.getElementById('aiAnalysisToggle');
const numberPanel = document.getElementById('numberPanel');
const manualPanel = document.getElementById('manualPanel');
const methodDesc = document.getElementById('methodDesc');
const manualRows = document.getElementById('manualRows');
const liuyaoMeta = document.getElementById('liuyaoMeta');

const POSITION_LABELS = ['初爻', '二爻', '三爻', '四爻', '五爻', '上爻'];

const METHOD_DESC = {
    coin: '三枚铜钱掷六次：三背为老阳(动)、三字为老阴(动)、两背一字为少阴、一背两字为少阳。',
    number: '心里默念所问之事，随口报两个数：第一个数定上卦，第二个数定下卦，两数之和除以 6 定动爻。',
    manual: '按你摇出的结果逐爻填写（显示顺序为上爻到初爻）。老阳、老阴为动爻。'
};

// ========== 起卦方式切换 ==========

function currentMethod() {
    const checked = document.querySelector('input[name="method"]:checked');
    return checked ? checked.value : 'coin';
}

function updateMethodPanels() {
    const method = currentMethod();
    numberPanel.classList.toggle('hidden', method !== 'number');
    manualPanel.classList.toggle('hidden', method !== 'manual');
    methodDesc.textContent = METHOD_DESC[method] || '';
}

function buildManualRows() {
    const rows = [];
    for (let i = 5; i >= 0; i--) {
        rows.push(`
            <div class="manual-row">
                <span class="manual-pos">${POSITION_LABELS[i]}</span>
                <label class="manual-choice"><input type="radio" name="manual-yang-${i}" value="1" checked> 阳 ▬▬▬</label>
                <label class="manual-choice"><input type="radio" name="manual-yang-${i}" value="0"> 阴 ▬ ▬</label>
                <label class="manual-choice manual-moving"><input type="checkbox" id="manual-moving-${i}"> 动爻</label>
            </div>
        `);
    }
    manualRows.innerHTML = rows.join('');
}

function collectManualLines() {
    const lines = [];
    for (let i = 0; i < 6; i++) {
        const checked = document.querySelector(`input[name="manual-yang-${i}"]:checked`);
        lines.push({
            yang: checked ? checked.value === '1' : true,
            moving: document.getElementById(`manual-moving-${i}`).checked
        });
    }
    return lines;
}

// ========== 起卦 ==========

async function divinate() {
    const method = currentMethod();
    const question = document.getElementById('question').value.trim();

    const payload = { method: method, question: question };

    if (method === 'number') {
        payload.numberA = parseInt(document.getElementById('numberA').value, 10);
        payload.numberB = parseInt(document.getElementById('numberB').value, 10);
        if (!payload.numberA || payload.numberA < 1 || !payload.numberB || payload.numberB < 1) {
            showToast('请填写两个正整数');
            return;
        }
    } else if (method === 'manual') {
        payload.lines = collectManualLines();
    }

    currentQuestion = question;
    divinateBtn.disabled = true;
    loading.classList.remove('hidden');
    result.classList.add('hidden');
    const existingAi = document.getElementById('aiReadingSection');
    if (existingAi) existingAi.remove();

    try {
        const data = await postJson('/liuyao/divinate', payload);
        if (data.success) {
            currentResult = data.result;
            renderResult(currentResult, question);
        } else {
            showToast('起卦失败：' + (data.message || '未知错误'));
        }
    } catch (error) {
        console.error('起卦错误:', error);
        showToast('连接失败，请确认后端服务已启动');
    } finally {
        divinateBtn.disabled = false;
        loading.classList.add('hidden');
    }
}

// ========== 渲染 ==========

function renderResult(r, question) {
    if (question) {
        questionDisplay.textContent = `📌 问题：${question}`;
        questionDisplay.classList.remove('hidden');
    } else {
        questionDisplay.classList.add('hidden');
    }

    liuyaoMeta.innerHTML = `
        <div class="meta-line">
            <span class="meta-tag">${escapeHtml(r.methodName)}</span>
            <span class="meta-time">${escapeHtml(r.divinedAt)}</span>
        </div>
        <div class="meta-line meta-ganzhi">
            ${escapeHtml(r.yearGanZhi)}年 ${escapeHtml(r.monthGanZhi)}月 ${escapeHtml(r.dayGanZhi)}日 ${escapeHtml(r.hourGanZhi)}时
            <span class="meta-sep">·</span> 月建 <b>${escapeHtml(r.monthBranch)}</b>
            <span class="meta-sep">·</span> 日辰 <b>${escapeHtml(r.dayBranch)}</b>
            <span class="meta-sep">·</span> 旬空 <b>${escapeHtml(r.xunKong)}</b>
        </div>
    `;

    const o = r.original;
    document.getElementById('originalName').textContent = o.name;
    document.getElementById('originalSub').innerHTML =
        `${escapeHtml(o.trigramText)} · ${escapeHtml(o.palace)}属${escapeHtml(o.palaceElement)} · 世${o.shiYao}应${o.yingYao}<br>` +
        `<span class="hex-brief">${escapeHtml(o.brief)}</span>`;

    const c = r.changed;
    if (c) {
        document.getElementById('changedName').textContent = c.name;
        document.getElementById('changedSub').innerHTML =
            `${escapeHtml(c.trigramText)} · ${escapeHtml(c.palace)}属${escapeHtml(c.palaceElement)}<br>` +
            `<span class="hex-brief">${escapeHtml(c.brief)}</span>`;
    } else {
        document.getElementById('changedName').textContent = '静卦';
        document.getElementById('changedSub').innerHTML = '<span class="hex-brief">无动爻，以本卦断之</span>';
    }

    renderHexTable(r);

    document.getElementById('yongShenValue').textContent = r.yongShen || '—';
    document.getElementById('yongShenReason').textContent = r.yongShenReason || '';

    document.getElementById('calcNote').innerHTML = `ℹ️ ${escapeHtml(r.note || '')}`;

    readingContent.innerHTML = formatMarkdown(buildSummary(r));

    aiAnalysisToggle.checked = false;
    result.classList.remove('hidden');
    result.scrollIntoView({ behavior: 'smooth' });
}

function renderHexTable(r) {
    const lines = r.lines || [];

    const header = `
        <div class="hex-row hex-header">
            <span class="hex-cell hex-god">六神</span>
            <span class="hex-cell hex-relative">六亲</span>
            <span class="hex-cell hex-najia">纳甲</span>
            <span class="hex-cell hex-shiying">世应</span>
            <span class="hex-cell hex-yao">本卦</span>
            <span class="hex-cell hex-mark">动</span>
            <span class="hex-cell hex-changed-yao">变卦</span>
            <span class="hex-cell hex-changed-info">变爻六亲</span>
        </div>`;

    const rows = [];
    for (let i = lines.length - 1; i >= 0; i--) {
        const line = lines[i];
        const yaoClass = line.yang ? 'yang' : 'yin';
        const changedYao = line.moving ? `<i class="yao ${line.changedYang ? 'yang' : 'yin'}"></i>` : '';
        const changedInfo = line.moving
            ? `${escapeHtml(line.changedRelative)} ${escapeHtml(line.changedNajia)}${escapeHtml(line.changedElement)}`
            : '';
        const mark = line.moving ? (line.yang ? '○' : '×') : '';

        rows.push(`
            <div class="hex-row${line.moving ? ' is-moving' : ''}">
                <span class="hex-cell hex-god">${escapeHtml(line.god)}</span>
                <span class="hex-cell hex-relative">${escapeHtml(line.relative)}</span>
                <span class="hex-cell hex-najia">${escapeHtml(line.najia)}${escapeHtml(line.element)}</span>
                <span class="hex-cell hex-shiying">${line.shiYing ? `<b class="shijing">${escapeHtml(line.shiYing)}</b>` : ''}</span>
                <span class="hex-cell hex-yao"><i class="yao ${yaoClass}"></i></span>
                <span class="hex-cell hex-mark">${mark}</span>
                <span class="hex-cell hex-changed-yao">${changedYao}</span>
                <span class="hex-cell hex-changed-info">${changedInfo}</span>
            </div>
        `);
    }

    hexTable.innerHTML = header + rows.join('');
}

/** 生成文字版基础信息 */
function buildSummary(r) {
    const o = r.original;
    const c = r.changed;
    const lines = r.lines || [];

    let text = `【本卦】${o.name}（${o.palace}，属${o.palaceElement}）——${o.brief}\n`;

    const shi = lines[o.shiYao - 1];
    const ying = lines[o.yingYao - 1];
    const shiText = shi ? `${shi.positionName}（${shi.relative}${shi.najia}${shi.element}）` : `${o.shiYao}爻`;
    const yingText = ying ? `${ying.positionName}（${ying.relative}${ying.najia}${ying.element}）` : `${o.yingYao}爻`;
    text += `【世应】世爻在${shiText}，应爻在${yingText}\n`;

    if (c) {
        const movingText = (r.movingLines || [])
            .map(p => POSITION_LABELS[p - 1] || ('第' + p + '爻'))
            .join('、');
        text += `【动爻】${movingText} 发动，变卦为 ${c.name}（${c.palace}，属${c.palaceElement}）——${c.brief}\n`;
        (r.movingLines || []).forEach(p => {
            const line = lines[p - 1];
            text += `　　${line.positionName} ${line.relative}${line.najia}${line.element} → 变出 ${line.changedRelative}${line.changedNajia}${line.changedElement}\n`;
        });
    } else {
        text += '【动爻】无动爻，为静卦，以本卦卦象与用神旺衰断之\n';
    }

    text += `\n【参考用神】${r.yongShen}——${r.yongShenReason}`;
    return text;
}

// ========== AI 解读 ==========

async function analyzeWithAI() {
    if (!currentResult) return;

    const userApiKey = getApiKeyValue();
    const isFreeMode = !userApiKey;

    const existing = document.getElementById('aiReadingSection');
    if (existing) existing.remove();

    const aiReadingDiv = document.createElement('div');
    aiReadingDiv.id = 'aiReadingSection';
    aiReadingDiv.className = 'ai-reading-section';
    aiReadingDiv.innerHTML = `
        <div class="ai-reading-header">
            <h3>🤖 AI智能解读</h3>
            <span class="ai-badge">${isFreeMode ? '免费模式（每日5次）' : '自有Key（不限次）'}</span>
        </div>
        <div style="display:flex; align-items:center; gap:10px; color:#999;">
            <span class="ai-loading"></span>
            AI 正在结合用神旺衰与动变生克分析，请稍候...
        </div>
    `;

    const readingDiv = document.getElementById('reading');
    readingDiv.parentNode.insertBefore(aiReadingDiv, readingDiv.nextSibling);

    try {
        const requestBody = {
            type: 'liuyao',
            question: currentQuestion,
            hexagram: currentResult
        };
        if (userApiKey) {
            requestBody.userApiKey = userApiKey;
        }

        const data = await postJson('/ai/analyze', requestBody);

        if (data.success) {
            let remainingHtml = '';
            if (isFreeMode && data.remaining !== undefined) {
                const remaining = data.remaining;
                const color = remaining > 2 ? '#00b894' : remaining > 0 ? '#f39c12' : '#e74c3c';
                remainingHtml = `
                    <div style="font-size: 12px; color: ${color}; margin-top: 10px; padding: 8px 12px;
                         background: rgba(0,0,0,0.03); border-radius: 10px;">
                        ✨ 今日剩余免费次数：<strong>${remaining}</strong> / 5 次
                        ${remaining === 0 ? '&nbsp;&nbsp;👉 填写自己的 API Key 可继续使用，不限次数' : ''}
                    </div>
                `;
            }

            aiReadingDiv.innerHTML = `
                <div class="ai-reading-header">
                    <h3>🤖 AI智能解读</h3>
                    <span class="ai-badge">${isFreeMode ? '免费模式' : '自有Key'}</span>
                </div>
                <div class="ai-reading-content">${formatMarkdown(data.analysis)}</div>
                ${remainingHtml}
                <button class="retry-ai-btn" onclick="analyzeWithAI()">🔄 重新生成AI解读</button>
            `;
        } else if (data.message) {
            let extraHint = '';
            if (isFreeMode) {
                const noPlatformKey = data.message.includes('平台 Key') || data.message.includes('免费通道');
                extraHint = `
                    <div style="margin-top:10px; padding:12px; background:#fff3cd; border-radius:10px; font-size:0.85rem; color:#856404;">
                        💡 ${noPlatformKey ? '服务器未配置平台 Key，免费通道没开。' : '今日免费次数已用完。'}
                        在上方「🔑 DeepSeek API Key」里填写<strong>你自己的 Key</strong>即可不限次数使用 AI 解读（Key 只存在你浏览器本地）。
                        <br><a href="https://platform.deepseek.com/api_keys" target="_blank" style="color:#764ba2;">获取 API Key →</a>
                    </div>
                `;
            }
            aiReadingDiv.innerHTML = `
                <div class="ai-reading-header">
                    <h3>🤖 AI智能解读</h3>
                    <span class="ai-badge">不可用</span>
                </div>
                <p>⚠️ ${escapeHtml(data.message)}</p>
                ${extraHint}
                <button class="retry-ai-btn" onclick="analyzeWithAI()">🔄 重试AI分析</button>
            `;
        }
    } catch (error) {
        console.error('AI分析错误:', error);
        aiReadingDiv.innerHTML = `
            <div class="ai-reading-header">
                <h3>🤖 AI智能解读</h3>
                <span class="ai-badge">错误</span>
            </div>
            <p>⚠️ 网络错误，请检查网络连接后重试</p>
            <button class="retry-ai-btn" onclick="analyzeWithAI()">🔄 重试AI分析</button>
        `;
    }
}

// ========== 重置 ==========

function reset() {
    result.classList.add('hidden');
    document.getElementById('question').value = '';
    aiAnalysisToggle.checked = false;
    const existingAi = document.getElementById('aiReadingSection');
    if (existingAi) existingAi.remove();
    currentResult = null;
    currentQuestion = '';
    document.getElementById('question').focus();
}

// ========== 事件绑定 ==========

divinateBtn.addEventListener('click', divinate);
resetBtn.addEventListener('click', reset);

document.querySelectorAll('input[name="method"]').forEach(radio => {
    radio.addEventListener('change', updateMethodPanels);
});

aiAnalysisToggle.addEventListener('change', function () {
    if (this.checked) {
        analyzeWithAI();
    } else {
        const aiSection = document.getElementById('aiReadingSection');
        if (aiSection) aiSection.remove();
    }
});

document.addEventListener('DOMContentLoaded', () => {
    console.log('☯ 六爻应用已加载');
    buildManualRows();
    updateMethodPanels();
});
