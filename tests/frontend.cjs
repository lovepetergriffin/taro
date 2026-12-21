// Start the Spring application first. No external AI requests are made.
const { chromium } = require('playwright');
const assert = require('node:assert/strict');
const base = process.argv[2] || 'http://127.0.0.1:8081/';

async function check(browser, width, height) {
    const page = await browser.newPage({viewport: {width, height}, reducedMotion: 'reduce'});
    page.setDefaultTimeout(6000);
    const errors = [];
    page.on('pageerror', error => errors.push(error.message));
    page.on('response', res => { if (res.status() >= 400) errors.push(res.url()); });
    const click = selector => page.click(selector);
    const visible = selector => page.waitForSelector(selector);
    const fits = async () => assert.equal(await page.evaluate(() => document.body.scrollWidth), width);
    const reset = async () => {
        await click('#resetBtn');
        await visible('#setup');
        assert.equal(await page.inputValue('#question'), '');
    };
    const openSettings = async () => {
        await click('header [data-open=settings]');
        await visible('#settings');
        assert(await page.locator('#settings').evaluate(el => el.scrollWidth <= el.clientWidth));
    };

    // Real asynchronous jobs run locally. Intercept the personal-key submission before it can leave the browser.
    let submission;
    await page.route('**/api/readings/*/turns', async route => {
        const body = route.request().postDataJSON();
        if (body.local) return route.continue();
        submission = body;
        return route.fulfill({json:{success:false,message:'模拟通道错误'}});
    });

    await page.goto(base);
    await fits();
    await click('[data-open=guide]');
    await visible('#guide[open]');
    await page.keyboard.press('Escape');
    await click('[data-open=support]');
    await visible('#support a');
    await page.keyboard.press('Escape');
    await openSettings();
    await page.fill('#userApiKey', 'test-value');
    await click('#settings .primary');
    await click('.entry[href="tarot.html"]');
    await openSettings();
    assert.equal(await page.inputValue('#userApiKey'), 'test-value');
    await page.keyboard.press('Escape');
    await page.fill('#question', '想了解 <今天> 的情况');
    await click('#drawBtn');
    await visible('.cards');
    await fits();
    assert.equal(await page.textContent('#result h1'), '想了解 <今天> 的情况');
    assert.deepEqual(await page.locator('.position').allTextContents(), ['过去','现在','未来']);
    await click('.card');
    await visible('#zoom svg');
    await page.keyboard.press('Escape');
    await click('#analyze');
    await visible('text=模拟通道错误');
    assert.equal(submission.userApiKey, 'test-value');
    assert(!('cards' in submission));
    await click('#save');
    await visible('#save:disabled');
    const cards = await page.locator('.cards strong').allTextContents();
    await click('#local');
    await visible('.turn');
    await page.fill('#followup','请解释第二张牌 <img src=x onerror=alert(1)>');
    await click('#local');
    await page.reload();
    await visible('.turn:nth-child(2)');
    assert.equal(await page.locator('#response img').count(),0);
    assert.deepEqual(await page.locator('.cards strong').allTextContents(), cards);
    await click('[data-link=history]');
    await visible('#items .row');
    await fits();
    await click('#items .row a');
    await visible('.turn:nth-child(2)');
    assert.deepEqual(await page.locator('.cards strong').allTextContents(), cards);
    await click('#delete');
    await click('#confirm');
    await visible('#setup');
    await click('[data-link=history]');
    await visible('#items .empty');
    await click('[data-link=tarot]');
    await page.fill('#question','今天要关注什么');
    await click('#suggestion button');
    assert.equal(await page.inputValue('#drawCountSelect'),'1');
    await click('#drawBtn');
    await visible('.cards');
    await reset();

    for (const [deck, count] of [[1,22],[2,56],[3,78]]) {
        await click('.options label:has(input[value="' + deck + '"])');
        await page.selectOption('#drawCountSelect', 'custom');
        assert.equal(await page.getAttribute('#customDrawCount','max'), String(count));
        await page.fill('#customDrawCount', String(count + 1));
        assert.equal(await page.locator('#setup').evaluate(el => el.checkValidity()), false);
        await page.fill('#customDrawCount', String(count));
        await click('#drawBtn');
        await visible('.cards');
        assert.equal(await page.locator('.cards .figure svg').count(), count);
        assert.equal(new Set(await page.locator('.cards .figure svg text:nth-child(2)').allTextContents()).size, count);
        await fits();
        await reset();
    }

    for (const n of [1,5,7,10]) {
        await page.selectOption('#drawCountSelect', String(n));
        await click('#drawBtn');
        await visible('.cards');
        assert.equal(await page.locator('.card').count(), n);
        await reset();
    }

    await click('[data-link=liuyao]');
    await openSettings();
    await click('#clearKey');
    await click('#settings .primary');
    await click('#divinateBtn');
    await visible('.chart');
    assert.equal(await page.locator('tbody tr').count(), 6);
    await click('#local');
    await visible('.turn');
    await click('.turn summary');
    assert((await page.innerText('.turn details')).includes('本卦'));
    await reset();
    await click('.options label:has(input[value=number])');
    await page.fill('#numberA', '0');
    assert.equal(await page.locator('#setup').evaluate(el => el.checkValidity()), false);
    await page.fill('#numberA', '17');
    await click('#divinateBtn');
    await visible('.chart');
    assert.equal(await page.locator('tr.moving th').textContent(), '四爻');
    await reset();
    for (const moving of [false, true]) {
        await click('.options label:has(input[value=manual])');
        await click('label:has([name=line-0][value=yin])');
        if (moving) await click('label:has(#moving-0)');
        await fits();
        await click('#divinateBtn');
        await visible('.chart');
        assert.equal(await page.locator('tbody tr:last-child .yin').count(), 1);
        if (moving) assert.equal(await page.locator('tr.moving th').textContent(), '初爻');
        else assert((await page.innerText('.pair')).includes('静卦'));
        await fits();
        await reset();
    }
    await page.route('**/api/readings/*', route => route.abort());
    await click('#divinateBtn');
    await visible('[role=alert]');
    assert(await page.isEnabled('#divinateBtn'));
    assert.deepEqual(errors, []);
    await page.close();
    console.log('PASS', width, height);
}

(async () => {
    const browser = await chromium.launch();
    try {
        for (const [w,h] of [[1440,900],[390,844],[320,620]]) await check(browser,w,h);
    } finally {
        await browser.close();
    }
})().catch(error => {console.error(error); process.exitCode = 1;});
