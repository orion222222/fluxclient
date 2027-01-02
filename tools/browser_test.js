// Plays the finished 26.2 page in Chrome: creates a world, opens the menu and the HUD editor, runs every module.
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
  // the game's own test switch: it creates a world by itself instead of waiting for clicks
  await ctx.addInitScript(() => { window.__eaglerAutoTest = 'sp'; });
  const page = await ctx.newPage(), game = page;
  page.setDefaultTimeout(120000);
  const requests = [], seen = {};
  page.on('request', (r) => { const u = r.url(); if (!/^(data|blob|file):/.test(u)) requests.push(u); });
  page.on('websocket', (w) => requests.push(w.url()));
  page.on('pageerror', (e) => problem('page error: ' + String(e && e.stack || e).slice(0, 600)));
  page.on('crash', () => problem('the page crashed'));
  page.on('console', (m) => {
    const t = m.text();
    lines.push(m.type() + ' ' + t);
    const f = /FLUXUSTEST (.*)/.exec(t);
    if (f) { report(f[1].trim()); return; }
    if (/\[FluxusXP\]/.test(t)) { problem(t.slice(0, 500)); return; }
    if (m.type() === 'error') {
      const id = t.replace(/\d+/g, '#').slice(0, 120);
      seen[id] = (seen[id] || 0) + 1;
      if (seen[id] === 1 && Object.keys(seen).length < 25) note('console error: ' + t.slice(0, 260));
    }
  });
  // what the client itself reports, see src/net/fluxus/util/SelfTest.java
  let screen = '', finished = false, pictures = [], passed = [], lastLine = Date.now();
  const report = (l) => {
    lastLine = Date.now();
    if (l.startsWith('screen ')) { screen = l.slice(7); return; }
    if (l.startsWith('picture ')) { pictures.push(l.slice(8)); return; }
    if (l.startsWith('pass ')) { passed.push(l.slice(5)); return; }
    if (l.startsWith('done ')) { finished = true; note('passed: ' + passed.join(', ').replace(/run /g, '')); }
    if (/^(FAIL|ERROR) /.test(l)) problem(l.slice(0, 400)); else note(l);
  };
  const shot = async (name, page = game) => {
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
  await wait(5000);
  await shot('01-start');
  if ((await journal()).state !== 'running') { problem('the game did not reach its running state'); return browser.close(); }

  const key = async (k, ms) => { await page.keyboard.down(k); await wait(ms || 150); await page.keyboard.up(k); await wait(400); };
  const say = async (text) => {
    await key('t'); await wait(700);
    await page.keyboard.type(text, { delay: 30 }); await wait(300);
    await key('Enter'); await wait(700);
  };
  // FluxusXP writes its settings on every change, that shows which modules are on
  const config = () => page.evaluate(() => {
    for (let i = 0; i < localStorage.length; i++) { const k = localStorage.key(i); if (/fluxusxp26_config$/.test(k)) { const v = localStorage.getItem(k); try { return atob(v); } catch (e) { return v; } } }
    return '';
  }).catch((e) => 'unreadable ' + e);
  const enabled = async () => new Set([...(await config()).matchAll(/^(.+)\.enabled=1$/gm)].map((m) => m[1]));
  let ready = false;
  for (let i = 0; i < 24 && !ready; i++) {
    await wait(10000);
    if (i % 6 === 0) await shot('02-wait-' + i);
    if (screen !== 'none') { if (i > 6) await key('Escape'); continue; }
    // in a world this opens the chat and the command answers by writing the settings
    await say('.toggle fullbright');
    ready = (await config()).includes('Fullbright.enabled=');
  }
  if (!ready) { problem('no world, or commands do not work'); await shot('03-no-world'); return browser.close(); }
  note('the world runs and commands work');
  await say('/gamemode creative');                     // slimes live in flat worlds
  if (!(await enabled()).has('Fullbright')) await say('.toggle fullbright');
  await wait(3000);
  const w = await shot('03-world');
  if (w.lit < 10) problem('the world is almost black');

  await key('ShiftRight'); await wait(2500);
  await shot('04-menu');
  await key('ShiftRight'); await wait(1500);
  await say('.hud'); await wait(2500);
  await shot('05-hud-editor');
  await key('Escape'); await wait(1500);
  await say('.help'); await wait(1000);
  await shot('06-commands');

  if (screen !== 'none') { note('screen is still ' + screen); await key('Escape'); await wait(1500); }
  await say('.selftest');
  const end = Date.now() + 40 * 60000;
  while (!finished && Date.now() < end && Date.now() - lastLine < 180000) {
    if (pictures.length) await shot('p-' + pictures.shift()); else await wait(500);
    const k = await journal();
    if (k.state !== 'running') { problem('the game stopped: ' + JSON.stringify(k).slice(0, 800)); break; }
  }
  if (!finished) { problem('the self test did not finish'); await shot('07-stuck'); }
  for (const n of ['fullbright', 'killaura', 'flight', 'playeresp']) await say('.toggle ' + n);
  await say('.panic'); await wait(2000);
  note('on after .panic: ' + [...(await enabled())].join(', '));
  await shot('08-end');
  const j = await journal();
  note('end: ' + JSON.stringify(j).slice(0, 400));
  if (j.state !== 'running') problem('the game stopped');
  await page.close();
  // a normal start: the profile screen, then the title screen
  const plain = await (await browser.newContext({ viewport: { width: W, height: H } })).newPage();
  plain.on('pageerror', (e) => problem('page error: ' + String(e && e.stack || e).slice(0, 600)));
  await plain.goto('file://' + html);
  for (let i = 0; i < 120 && await plain.evaluate(() => window.__eaglerCrashJournal.snapshot().state).catch(() => '') !== 'running'; i++) await wait(1000);
  await wait(8000);
  await shot('09-profile', plain);
  await plain.mouse.move(640, 617); await wait(500); await plain.mouse.down(); await wait(200); await plain.mouse.up(); await wait(6000);
  await shot('10-title', plain);
  if (requests.length) note('outside requests: ' + [...new Set(requests)].join(' ').slice(0, 500));
  await browser.close();
})().catch((e) => problem('test stopped: ' + (e.stack || e))).finally(() => { save(true); process.exit(problems.length ? 1 : 0); });
