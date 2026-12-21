/**
 * 公共脚本：接口地址解析、通用工具函数、AI 解读调用、API Key 本地记忆。
 * 首页、塔罗页、六爻页共用，必须在各页面自己的脚本之前引入。
 */

// ==================== 接口地址 ====================

/**
 * 部署到云服务器时，如果你的前端和接口不同源（比如前端在 Nginx，接口在别的域名），
 * 直接把下面的地址改成你的接口地址，例如 'https://api.example.com/api'。
 * 留空则按下述规则自动判断。
 */
const API_BASE_URL_OVERRIDE = '';
// 部署赞赏码后可开启。
const USE_SPONSOR_IMAGES = false;

const API_BASE_URL = (function resolveApiBaseUrl() {
    if (API_BASE_URL_OVERRIDE) {
        return API_BASE_URL_OVERRIDE.replace(/\/+$/, '');
    }

    // 直接双击 html 打开（file://）只能连本机后端
    if (location.protocol === 'file:') {
        return 'http://127.0.0.1:8081/api';
    }

    const protocol = location.protocol;
    const hostname = location.hostname || '127.0.0.1';

    // 后端把前端一起托管：页面与接口同源
    if (/^80[89]\d$/.test(location.port)) {
        return `${protocol}//${location.host}/api`;
    }

    // 本机 / 局域网用静态服务器（VSCode Live Server 等）打开：接口在后端 8081
    const isLocal = hostname === 'localhost' || hostname === '127.0.0.1' || hostname === '[::1]'
        || /^192\.168\./.test(hostname) || /^10\./.test(hostname)
        || /^172\.(1[6-9]|2\d|3[01])\./.test(hostname);
    if (isLocal) {
        return `${protocol}//${hostname}:8081/api`;
    }

    // 线上：默认走同源反向代理，由 Nginx 把 /api 转发到后端
    return `${protocol}//${location.host}/api`;
})();

// ==================== 通用工具 ====================

function escapeHtml(text) {
    if (text == null) return '';
    const div = document.createElement('div');
    div.textContent = String(text);
    return div.innerHTML;
}

/** 行内标记：加粗、斜体、行内代码 */
function formatInlineMarkdown(text) {
    return text
        .replace(/\*\*(.+?)\*\*/g, '<strong>$1</strong>')
        .replace(/(^|[^*])\*([^*\n]+)\*/g, '$1<em>$2</em>')
        .replace(/`([^`]+)`/g, '<code>$1</code>');
}

/**
 * 把 AI 返回的文本做轻量 Markdown 渲染：标题、列表、分隔线、加粗斜体、代码块。
 * 输入会先做 HTML 转义，避免 AI 输出里的标签被当成页面元素执行。
 */
function formatMarkdown(text) {
    if (!text) return '';

    const lines = escapeHtml(text).split(/\r?\n/);
    const out = [];
    let inList = false;
    let inCode = false;

    const closeList = () => {
        if (inList) {
            out.push('</ul>');
            inList = false;
        }
    };

    for (const line of lines) {
        if (/^\s*```/.test(line)) {
            closeList();
            out.push(inCode ? '</code></pre>' : '<pre><code>');
            inCode = !inCode;
            continue;
        }
        if (inCode) {
            out.push(line);
            continue;
        }

        const listMatch = line.match(/^\s*(?:[-*•]|\d+[.、)])\s+(.*)$/);
        if (listMatch) {
            if (!inList) {
                out.push('<ul>');
                inList = true;
            }
            out.push('<li>' + formatInlineMarkdown(listMatch[1]) + '</li>');
            continue;
        }
        closeList();

        const headingMatch = line.match(/^(#{1,6})\s+(.*)$/);
        if (headingMatch) {
            const level = Math.min(headingMatch[1].length + 2, 6);
            out.push(`<h${level}>${formatInlineMarkdown(headingMatch[2])}</h${level}>`);
            continue;
        }
        if (/^\s*(?:-{3,}|\*{3,})\s*$/.test(line)) {
            out.push('<hr>');
            continue;
        }
        if (!line.trim()) {
            out.push('');
            continue;
        }
        out.push(formatInlineMarkdown(line) + '<br>');
    }

    closeList();
    if (inCode) out.push('</code></pre>');
    return out.join('\n');
}


const $ = selector => document.querySelector(selector);
const icons = {
    arrow: 'M2 12h19m-7-6 7 6-7 6',
    guide: 'M12 6Q8 3 2 5v14q6-2 10 1 4-3 10-1V5q-6-2-10 1v14',
    settings: 'M3 7h4m5 0h9M3 17h9m5 0h4M7 7a2.5 2.5 0 1 0 5 0 2.5 2.5 0 1 0-5 0M12 17a2.5 2.5 0 1 0 5 0 2.5 2.5 0 1 0-5 0',
    spark: 'M10 4Q10 12 2 13Q10 14 10 22Q11 14 18 13Q11 12 10 4ZM19 2v6m-3-3h6',
    info: 'M2 12a10 10 0 1 0 20 0 10 10 0 1 0-20 0M12 11v6m0-10v.5',
    reset: 'M3 10a9 9 0 1 1 2 8M3 4v6h6',
    close: 'M5 5l14 14M19 5 5 19'
};

function icon(name) {
    return `<svg aria-hidden="true" viewBox="0 0 24 24" width="20" height="20" fill="none"
        stroke="currentColor" stroke-width="1.6" stroke-linecap="round" stroke-linejoin="round">
        <path d="${icons[name]}"/></svg>`;
}

function makeDialog(id, title, body) {
    const dialog = document.createElement('dialog');
    dialog.id = id;
    dialog.setAttribute('aria-labelledby', id + '-title');
    dialog.innerHTML = `<div class="row"><h2 id="${id}-title">${title}</h2>
        <button class="close" aria-label="关闭">${icon('close')}</button></div>${body}`;
    dialog.querySelector('.close').onclick = () => dialog.close();
    dialog.onclick = event => {
        const rect = dialog.getBoundingClientRect();
        if (event.target === dialog && (event.clientX < rect.left || event.clientX > rect.right ||
            event.clientY < rect.top || event.clientY > rect.bottom)) dialog.close();
    };
    document.body.append(dialog);
    return dialog;
}

$('header').innerHTML = `
    <a class="brand" href="index.html"><img src="art/mark.svg" alt="" width="42">玄学占卜</a>
    <nav aria-label="主导航">
        <a href="index.html" data-link="home">首页</a>
        <a href="tarot.html" data-link="tarot">塔罗牌占卜</a>
        <a href="liuyao.html" data-link="liuyao">六爻占卜</a>
        <a href="history.html" data-link="history">占卜记录</a>
    </nav>
    <div class="tools">
        <button data-open="guide">${icon('guide')}使用指南</button>
        <button data-open="settings">${icon('settings')}AI 设置</button>
    </div>`;
$(`[data-link="${document.body.dataset.page}"]`).setAttribute('aria-current', 'page');
$('footer').innerHTML = `<span>占卜结果仅供娱乐与自我探索</span><button data-open="support">支持作者</button>`;
document.querySelectorAll('[data-icon]').forEach(el => el.outerHTML = icon(el.dataset.icon));

makeDialog('guide', '使用指南', `
    <h3>如何提问</h3>
    <p>一次只想一件事。可以写下「换工作前，我需要做好哪些准备？」，也可以留空。请勿填写敏感信息。</p>
    <h3>塔罗牌占卜</h3>
    <p>第一次可以用全部牌和三牌阵，从左到右看过去、现在和未来。正位和逆位对应不同的关键词，逆位也可以提示你留意阻力。点击牌面可放大。</p>
    <h3>六爻占卜 · Beta</h3>
    <p>选择铜钱摇卦、输入两个正整数，或手动录入六爻。问题会帮助系统选取参考用神。排盘从下往上读，初爻在最下方，动爻的阴阳翻转后得到变卦。</p>
    <h3>解读方式</h3>
    <p>抽牌和排盘由本站后端完成，基础解读无需密钥。本地解读引用本次牌义或排盘。选择 AI 解读后，本站会将本次结果、问题和相关追问发给 DeepSeek。模型不可用时会显示本地参考。</p>
    <h3>记录和隐私</h3>
    <p>问题和结果在本站保留 24 小时，刷新页面可继续。点击「保存记录」后可在当前浏览器回看 30 天。清除浏览器数据会失去访问权限，可提前在记录页删除。</p>`);

const support = makeDialog('support', '支持作者', `
    <p>喜欢这个项目，可以在 GitHub 上点亮星标，或向作者反馈使用建议。</p>
    <p id="donate" hidden>也可以自愿请作者喝杯咖啡（0.5 元）。</p>
    <div class="codes"></div>
    <p><a href="https://github.com/lovepetergriffin/taro" target="_blank" rel="noopener">在 GitHub 上查看项目 ↗</a></p>`);
function loadCodes() {
    for (const [file, name] of [['sponservx', '微信'], ['sponserzfb', '支付宝']]) {
        const img = new Image();
        img.alt = name + '赞赏码';
        img.onload = () => {
            $('#donate').hidden = false;
            support.querySelector('.codes').append(img);
        };
        img.src = 'images/' + file + '.png';
    }
}

const storageKey = 'divination_user_api_key';
let apiKey = '';
try { apiKey = localStorage.getItem(storageKey) || ''; } catch { /* 隐私模式 */ }
function updateChannel() {
    document.dispatchEvent(new Event('channelchange'));
}

const settings = makeDialog('settings', 'AI 设置', `
    <p>免费通道开启时，每个 IP 每天可用 5 次，塔罗和六爻共用额度。使用个人密钥时，费用由你的 DeepSeek 账户承担。</p>
    <form>
        <label for="userApiKey">DeepSeek API Key <span>选填</span></label>
        <input id="userApiKey" type="password" autocomplete="off" placeholder="留空使用免费通道">
        <p>保存后，密钥会记在此浏览器。仅在请求 AI 解读时，密钥会随问题与结果发送到本站后端，用于调用 DeepSeek。</p>
        <p><a href="https://platform.deepseek.com/api_keys" target="_blank" rel="noopener">获取 API Key ↗</a></p>
        <div class="row"><button type="button" id="clearKey">清空密钥</button><button class="primary">保存设置</button></div>
    </form>`);
$('#clearKey').onclick = () => { $('#userApiKey').value = ''; };
$('#settings form').onsubmit = event => {
    event.preventDefault();
    apiKey = $('#userApiKey').value.trim();
    settings.close();
    updateChannel();
    let message = apiKey ? '已保存个人密钥' : '已切换至免费通道';
    try {
        if (apiKey) localStorage.setItem(storageKey, apiKey);
        else localStorage.removeItem(storageKey);
    } catch { message = '浏览器存储不可用，本次修改仅在当前页面生效'; }
    const toast = document.createElement('div');
    toast.className = 'toast';
    toast.setAttribute('role', 'status');
    toast.textContent = message;
    document.body.append(toast);
    setTimeout(() => toast.remove(), 2500);
};
settings.onclose = () => { $('#userApiKey').value = ''; };
for (const button of document.querySelectorAll('[data-open]')) {
    button.setAttribute('aria-haspopup', 'dialog');
    button.onclick = () => {
        const dialog = $('#' + button.dataset.open);
        if (dialog === settings) $('#userApiKey').value = apiKey;
        if (dialog === support && USE_SPONSOR_IMAGES && !support.dataset.loaded) {
            support.dataset.loaded = 'true';
            loadCodes();
        }
        dialog.showModal();
    };
}
