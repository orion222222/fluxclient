// Opens the finished 26.2 page in Chrome and records how far it gets.
// Usage: node tools/browser_test.js page.html [picture folder]   (needs playwright-core, CHROME=path)
const path = require('path');
const fs = require('fs');
const pw = require('playwright-core');

const html = path.resolve(process.argv[2]);
const out = path.resolve(process.argv[3] || 'browser-test');
fs.mkdirSync(out, { recursive: true });
const W = 1280, H = 720;
const t0 = Date.now();
const notes = [], problems = [], lines = [], small = [];
const save = (end) => {
  fs.writeFileSync(path.join(out, 'console.txt'), lines.join('\n'));
  fs.writeFileSync(path.join(out, 'small.txt'), small.join('\n'));
  fs.writeFileSync(path.join(out, 'result.txt'), notes.join('\n') + '\n\n' + (problems.length ? problems.length + ' problem(s)' : 'no problems') + (end ? '' : ' so far') + '\n');
};
const note = (s) => { const l = '[' + ((Date.now() - t0) / 1000).toFixed(0) + 's] ' + s; notes.push(l); console.log(l); save(); };
const problem = (s) => { problems.push(s); note('PROBLEM ' + s); };
const wait = (ms) => new Promise((r) => setTimeout(r, ms));

(async () => {
  const browser = await pw.chromium.launch({
    executablePath: process.env.CHROME || undefined,
    args: ['--use-gl=angle', '--use-angle=swiftshader', '--enable-unsafe-swiftshader', '--ignore-gpu-blocklist',
      '--autoplay-policy=no-user-gesture-required', '--js-flags=--max-old-space-size=8192'],
  });
  const ctx = await browser.newContext({ viewport: { width: W, height: H } });
  const page = await ctx.newPage();
  page.setDefaultTimeout(120000);
  const requests = [], seen = {};
  page.on('request', (r) => { const u = r.url(); if (!/^(data|blob|file):/.test(u)) requests.push(u); });
  page.on('websocket', (w) => requests.push(w.url()));
  page.on('pageerror', (e) => problem('page error: ' + String(e && e.stack || e).slice(0, 600)));
  page.on('crash', () => problem('the page crashed'));
  page.on('console', (m) => {
    const t = m.text();
    lines.push(m.type() + ' ' + t);
    if (m.type() === 'error') {
      const id = t.replace(/\d+/g, '#').slice(0, 120);
      seen[id] = (seen[id] || 0) + 1;
      if (seen[id] === 1 && Object.keys(seen).length < 25) note('console error: ' + t.slice(0, 260));
    }
  });
  const shot = async (name) => {
    const png = await page.screenshot({ path: path.join(out, name + '.png'), timeout: 120000 });
    const s = await page.evaluate(async (b64) => {
      const i = new Image(); i.src = 'data:image/png;base64,' + b64; await i.decode();
      const c = document.createElement('canvas'); c.width = 320; c.height = 180;
      const g = c.getContext('2d'); g.drawImage(i, 0, 0, 320, 180);
      const d = g.getImageData(0, 0, 320, 180).data; let lit = 0;
      for (let k = 0; k < d.length; k += 4) if (Math.max(d[k], d[k + 1], d[k + 2]) > 24) lit++;
      return { jpg: c.toDataURL('image/jpeg', 0.45).slice(23), lit: Math.round(lit / 576) };
    }, png.toString('base64'));
    small.push(name + ':' + s.jpg);
    note('picture ' + name + ': ' + s.lit + '% lit');
    return s;
  };
  const journal = () => page.evaluate(() => { const j = window.__eaglerCrashJournal.snapshot(); return { stage: j.stage, state: j.state, error: j.error || '' }; });

  await page.goto('file://' + html);
  note('page opened');
  let last = '';
  for (let i = 0; i < 300; i++) {
    const j = await journal().catch((e) => ({ stage: 'no answer ' + String(e).slice(0, 80) }));
    if (j.stage !== last) { note('stage ' + j.stage + ' ' + j.state + ' ' + String(j.error || '').slice(0, 300)); last = j.stage; }
    if (j.state === 'running' || j.state === 'fatal') break;
    await wait(1000);
  }
  await wait(15000);
  await shot('01-start');
  await wait(20000);
  await shot('02-later');
  const j = await journal();
  note('end: ' + JSON.stringify(j));
  if (j.state !== 'running') problem('the game did not reach its running state');
  if (requests.length) note('outside requests: ' + [...new Set(requests)].join(' ').slice(0, 500));
  await browser.close();
})().catch((e) => problem('test stopped: ' + (e.stack || e))).finally(() => { save(true); process.exit(problems.length ? 1 : 0); });
