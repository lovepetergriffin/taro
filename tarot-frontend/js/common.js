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
    if (location.port === '8081') {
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

function showToast(message, type = 'error') {
    const existing = document.querySelector('.toast-msg');
    if (existing) existing.remove();

    const toast = document.createElement('div');
    toast.className = 'toast-msg';
    toast.style.cssText = `
        position: fixed; top: 20px; left: 50%; transform: translateX(-50%);
        padding: 12px 24px; border-radius: 25px; font-size: 14px; z-index: 9999;
        animation: fadeIn 0.3s ease-out; max-width: 90%; text-align: center;
        box-shadow: 0 4px 15px rgba(0,0,0,0.2);
    `;
    if (type === 'error') {
        toast.style.background = 'linear-gradient(135deg, #e74c3c, #c0392b)';
    } else if (type === 'info') {
        toast.style.background = 'linear-gradient(135deg, #f39c12, #e67e22)';
    } else if (type === 'success') {
        toast.style.background = 'linear-gradient(135deg, #00b894, #00cec9)';
    } else {
        toast.style.background = 'linear-gradient(135deg, #667eea, #764ba2)';
    }
    toast.style.color = 'white';
    toast.textContent = message;
    document.body.appendChild(toast);
    setTimeout(() => toast.remove(), 3500);
}

/** 统一的 POST JSON 封装，失败时抛出带可读信息的错误 */
async function postJson(path, body) {
    const response = await fetch(`${API_BASE_URL}${path}`, {
        method: 'POST',
        headers: { 'Content-Type': 'application/json' },
        body: JSON.stringify(body)
    });
    return response.json();
}

// ==================== API Key 本地记忆 ====================

const API_KEY_STORAGE = 'divination_user_api_key';

function getApiKeyValue() {
    const input = document.getElementById('userApiKey');
    return input ? input.value.trim() : '';
}

/** 回填已保存的 Key，并在变更时写入 localStorage（只存在浏览器本地） */
function bindApiKeyInput() {
    const input = document.getElementById('userApiKey');
    if (!input) return;

    try {
        const saved = localStorage.getItem(API_KEY_STORAGE);
        if (saved && !input.value) input.value = saved;
    } catch (e) {
        /* 隐私模式下 localStorage 不可用，忽略即可 */
    }

    const persist = () => {
        try {
            const value = input.value.trim();
            if (value) {
                localStorage.setItem(API_KEY_STORAGE, value);
            } else {
                localStorage.removeItem(API_KEY_STORAGE);
            }
        } catch (e) {
            /* 忽略 */
        }
    };
    input.addEventListener('change', persist);
    input.addEventListener('blur', persist);
}

// ==================== 赞助区域（统一注入，避免多页重复维护） ====================

const SPONSOR_HTML = `
    <div style="display: flex; align-items: center; justify-content: center; gap: 8px; margin-bottom: 10px;">
        <span style="font-size: 18px;">☕</span>
        <span style="font-weight: bold; color: #b85c00;">如果这个项目对你有帮助</span>
        <span style="font-size: 18px;">✨</span>
    </div>
    <div style="font-size: 14px; color: #a05a00; margin-bottom: 12px;">
        欢迎<span style="font-weight: bold; background: #ffecd6; padding: 2px 8px; border-radius: 20px;">请作者喝杯咖啡（0.5元）</span>，支持项目持续优化
    </div>
    <div style="display: flex; justify-content: center; gap: 20px; flex-wrap: wrap;">
        <div style="text-align: center;">
            <img src="images/sponservx.png" alt="微信赞赏" style="width: 100px; border-radius: 12px; box-shadow: 0 2px 8px rgba(0,0,0,0.1);">
            <div style="font-size: 11px; color: #888; margin-top: 5px;">微信</div>
        </div>
        <div style="text-align: center;">
            <img src="images/sponserzfb.png" alt="支付宝赞赏" style="width: 100px; border-radius: 12px; box-shadow: 0 2px 8px rgba(0,0,0,0.1);">
            <div style="font-size: 11px; color: #888; margin-top: 5px;">支付宝</div>
        </div>
    </div>
    <div style="font-size: 10px; color: #bbb; margin-top: 12px;">
        🤝 自愿支持 · 占卜体验不受影响 · 您的支持是作者的动力
    </div>
`;

function injectSponsor() {
    document.querySelectorAll('[data-sponsor]').forEach(el => {
        el.innerHTML = SPONSOR_HTML;
    });
}

document.addEventListener('DOMContentLoaded', () => {
    bindApiKeyInput();
    injectSponsor();
});
