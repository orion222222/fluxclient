// Starts the finished FluxusXP.html in Chromium and plays through the basics: title screen, new world,
// every module switched on, saving, reloading the page and joining the saved world again.
// Usage: node tools/browser_test.js FluxusXP.html [picture folder]
// Needs playwright-core and Chrome (CHROME=path if it is not found). Exit code 1 if something failed.
const path = require('path');
const fs = require('fs');
let pw;
try { pw = require('playwright-core'); } catch (e) { pw = require('playwright'); }

const html = path.resolve(process.argv[2]);
const out = path.resolve(process.argv[3] || 'browser-test');
fs.mkdirSync(out, { recursive: true });
const SLOW = Number(process.env.SLOW || 1);
const [W, H] = (process.env.SIZE || '1280x720').split('x').map(Number);

const notes = [];
const problems = [];
const lines = [];
const t0 = Date.now();
const note = (s) => { const l = '[' + ((Date.now() - t0) / 1000).toFixed(0) + 's] ' + s; notes.push(l); console.log(l); save(); };
// written along the way, so a run that is cut off still tells how far it got
const save = (end) => {
  fs.writeFileSync(path.join(out, 'console.txt'), lines.join('\n'));
  fs.writeFileSync(path.join(out, 'result.txt'), notes.join('\n') + '\n\n' + (problems.length ? problems.length + ' problem(s)' : 'no problems') + (end ? '' : ' so far') + '\n');
};
const problem = (s) => { problems.push(s); note('PROBLEM ' + s); };
const wait = (ms) => new Promise((r) => setTimeout(r, ms * SLOW));

// module names straight from the source, so a new module is tested without changing this file
function moduleNames() {
  const dir = path.join(__dirname, '../src/game/java/net/fluxus/hacks');
  const names = new Set();
  for (const f of fs.readdirSync(dir)) {
    const src = fs.readFileSync(path.join(dir, f), 'utf8');
    for (const m of src.matchAll(/super\("([^"]+)",\s*"/g)) names.add(m[1]);
  }
  const main = fs.readFileSync(path.join(dir, '../FluxusClient.java'), 'utf8');
  for (const m of main.matchAll(/new RenderHacks\.Switch\("([^"]+)"/g)) names.add(m[1]);
  return [...names];
}

(async () => {
  const browser = await pw.chromium.launch({
    headless: !process.env.HEADED,
    executablePath: process.env.CHROME || undefined,
    args: ['--use-gl=angle', '--use-angle=swiftshader', '--enable-unsafe-swiftshader', '--ignore-gpu-blocklist',
      '--autoplay-policy=no-user-gesture-required'],
  });
  const ctx = await browser.newContext({ viewport: { width: W, height: H } });
  const requests = [];
  await ctx.addInitScript(() => {
    window.__screens = [];
    let opts;
    Object.defineProperty(window, 'eaglercraftXOpts', {
      configurable: true,
      get: () => opts,
      set: (v) => {
        v.hooks = {
          screenChanged: (name, sw, sh, rw, rh, f) => {
            window.__screens.push({ name: String(name), sw, sh, rw, rh, f });
          },
          crashReportShow: (r) => console.error('CRASH REPORT ' + r),
          localStorageLoaded: (key) => {
            const c = sessionStorage.getItem('__cfg');
            return /fluxusxp_config_v1$/.test(key) && c ? c : null;
          },
          localStorageSaved: (key, b64) => {
            if (/fluxusxp_config_v1$/.test(key)) window.__saved = atob(b64);
          },
        };
        opts = v;
      },
    });
  });
  const page = await ctx.newPage();
  page.on('request', (r) => { const u = r.url(); if (!/^(data|blob|file):/.test(u)) requests.push(u); });
  page.on('websocket', (w) => requests.push(w.url()));
  page.on('pageerror', (e) => problem('page error: ' + String(e && e.stack || e).slice(0, 600)));
  const seen = {};
  let details = 0;
  const watch = (where) => (m) => {
    const t = m.text();
    lines.push(where + ' ' + m.type() + ' ' + t);
    if (/CRASH REPORT|hit an error|FAILED|Exception|StackOverflow|is not a function|Cannot read prop/.test(t)) {
      // the same message again is only counted; the lines after the first one usually hold the cause
      const id = t.replace(/^\[[^\]]*\]/, '').replace(/\d+/g, '#').slice(0, 200);
      seen[id] = (seen[id] || 0) + 1;
      if (seen[id] === 1) {
        problem(where + ': ' + t.slice(0, 900));
        details = 14;
      }
    } else if (details > 0 && m.type() === 'error') {
      --details;
      note('    ' + t.slice(0, 300));
    }
  };
  page.on('console', watch('game'));
  page.on('worker', (w) => w.on && w.on('console', watch('worker')));

  const screen = () => page.evaluate(() => window.__screens[window.__screens.length - 1] || null);
  // what the picture looks like: how many pixels are not black, and how many are really coloured
  const small = [];
  const shot = async (name) => {
    const png = await page.screenshot({ path: path.join(out, name + '.png'), timeout: 90000 });
    const s = await page.evaluate(async (b64) => {
      const i = new Image(); i.src = 'data:image/png;base64,' + b64; await i.decode();
      const c = document.createElement('canvas'); c.width = 320; c.height = 180;
      const g = c.getContext('2d'); g.drawImage(i, 0, 0, 320, 180);
      const d = g.getImageData(0, 0, 320, 180).data; let lit = 0, col = 0;
      for (let k = 0; k < d.length; k += 4) {
        const hi = Math.max(d[k], d[k + 1], d[k + 2]), lo = Math.min(d[k], d[k + 1], d[k + 2]);
        if (hi > 24) lit++; if (hi - lo > 24) col++;
      }
      return { jpg: c.toDataURL('image/jpeg', 0.45).slice(23), lit: Math.round(lit / 576), colored: Math.round(col / 576) };
    }, png.toString('base64'));
    small.push(name + ':' + s.jpg);
    fs.writeFileSync(path.join(out, 'small.txt'), small.join('\n'));
    const sc = await screen();
    note('picture ' + name + ': ' + s.lit + '% lit, ' + s.colored + '% coloured, screen ' + (sc ? sc.name : '?'));
    return s;
  };
  // gui coordinates as the game uses them, x measured from the middle
  const click = async (dx, y, fromBottom) => {
    const s = await screen();
    const f = W / s.sw;
    const px = (s.sw / 2 + dx) * f, py = (fromBottom ? s.sh - y : y) * f;
    await page.mouse.move(px, py); await wait(250);
    await page.mouse.down(); await wait(120); await page.mouse.up(); await wait(1500);
  };
  const count = () => page.evaluate(() => window.__screens.length);
  const until = async (what, test, ms) => {
    const end = Date.now() + ms * SLOW;
    while (Date.now() < end) { const s = await screen(); if (s && test(s)) { note(what + ' after ' + ((Date.now() - t0) / 1000).toFixed(0) + 's'); return true; } await wait(500); }
    const s = await screen();
    problem('no ' + what + ' (last screen: ' + (s ? s.name : 'none') + ')');
    return false;
  };
  const boot = async () => {
    await page.goto('file://' + html);
    await page.waitForSelector('#skipCountdown'); await wait(500);
    await page.click('#skipCountdown');
    await until('first screen', () => true, 120000);
    await wait(6000);
  };
  await run({ page, browser, screen, shot, click, until, boot, wait, count, requests });
  if (requests.length) problem('the page asked for outside files: ' + [...new Set(requests)].join(' '));
  await browser.close();
})().catch((e) => problem('test stopped: ' + (e.stack || e))).finally(() => {
  save(true);
  console.log(problems.length ? problems.length + ' problem(s)' : 'no problems');
  process.exit(problems.length ? 1 : 0);
});

async function run(t) { return probe(t); }
async function full(t) {
  const { page, wait, click, shot, until, screen } = t;
  const key = async (k, ms) => { await page.keyboard.down(k); await wait(ms || 120); await page.keyboard.up(k); await wait(300); };
  // F and 5 together are F5 in Eaglercraft, the real F5 reloads the page
  const view = async () => { await page.keyboard.down('f'); await wait(200); await key('5'); await page.keyboard.up('f'); await wait(300); };
  const say = async (text) => {
    await key('t'); await wait(500);
    await page.keyboard.type(text, { delay: 25 }); await wait(200);
    await key('Enter'); await wait(500);
  };
  // the client writes its settings on every change, that shows which modules are on
  const enabled = async () => {
    const c = await page.evaluate(() => window.__saved || '');
    return new Set([...c.matchAll(/^(.+)\.enabled=1$/gm)].map((m) => m[1]));
  };
  const world = () => until('world loaded', (s) => s.name === 'null', 180000);
  const title = async () => {
    // the notes shown on a first start
    for (let i = 0; i < 6; i++) {
      const s = await screen();
      if (/MainMenu/.test(s.name)) break;
      if (/EditProfile/.test(s.name)) await click(0, 31, true);
      else if (/DefaultUsername/.test(s.name)) await click(0, s.sh / 6 + 152);
      else if (/FirstLoad/.test(s.name)) await click(0, s.sh / 2 + 40);
      else await wait(1000);
    }
    await until('title screen', (x) => /MainMenu/.test(x.name), 30000);
    await wait(2000);
  };
  const worlds = async () => {
    const s = await screen();
    await click(0, s.sh / 4 + 58);
    await until('world list', (x) => /GuiWorldSelection/.test(x.name), 60000);
    await wait(2000);
  };
  const fluxus = !process.env.PLAIN;

  note('--- first start');
  await t.boot();
  await shot('01-start');
  await title();
  await shot('02-title');
  await worlds();
  await click(79, 42, true);
  await shot('03-new-world');
  let s = await screen();
  if (/CreateWorldSelection/.test(s.name)) { await click(0, s.sh / 4 + 50); s = await screen(); }
  if (!/GuiCreateWorld$/.test(s.name)) problem('no create world screen, got ' + s.name);
  await click(0, 125); await click(0, 125);          // survival, hardcore, creative: that one allows commands
  await shot('04-create');
  await click(-80, 18, true);
  if (!await world()) return;
  await wait(15000);
  if (fluxus) await say('/tp @p ~ ~ ~ 0 10');          // the clicks in the menus turned the view
  const first = await shot('05-world');
  if (first.lit < 10) problem('the world is almost black');
  if (fluxus) {
  note('--- menu and commands');
  await key('ShiftRight'); await wait(1500);
  if (!/ClickGui/.test((await screen()).name)) problem('Right Shift did not open the menu, screen ' + (await screen()).name);
  await shot('06-menu');
  await key('ShiftRight'); await wait(800);
  if ((await screen()).name !== 'null') problem('Right Shift did not close the menu');
  await say('/gamerule doDaylightCycle false');
  await say('.friend add Steve');
  await say('.set killaura range 4.5');
  await say('.toggle fullbright');
  if (!(await enabled()).has('Fullbright')) problem('.toggle did not switch Fullbright on');
  await shot('07-commands');
  await view(); await wait(2500); await shot('07b-behind'); await view(); await wait(2500); await shot('07c-front'); await view();
  } else {
  await view(); await wait(3000); await shot('07b-behind'); await view(); await view();
  }
  await key('Escape'); await wait(1500);
  await shot('08-pause');
  s = await screen();
  if (!/IngameMenu/.test(s.name)) problem('Escape did not open the pause menu, screen ' + s.name);
  await click(0, (await screen()).sh / 4 + 114);
  await until('back at the title', (x) => /MainMenu/.test(x.name), 60000);
  await wait(4000);

  note('--- page reloaded, every module on, saved world');
  const all = moduleNames().filter((n) => n !== 'Panic');
  note(all.length + ' modules');
  await page.evaluate((c) => sessionStorage.setItem('__cfg', c), Buffer.from(all.map((n) => n + '.enabled=1').join('\n')).toString('base64'));
  await t.boot();
  await title();
  await worlds();
  await shot('09-world-list');
  await click(0, 50);
  await click(-80, 42, true);
  if (!await world()) return;
  await page.evaluate(() => sessionStorage.removeItem('__cfg'));
  await wait(20000);
  if (fluxus) await say('/tp @p ~ ~ ~ 0 10');
  await shot('10-everything');
  if (!fluxus) return;
  await key('w', 1500); await key('Space', 300);
  await page.mouse.down(); await wait(800); await page.mouse.up();
  await key('t'); await key('Escape');                // leaves whatever a module opened
  await say('/summon zombie ~2 ~ ~2 {NoAI:1b}');
  await say('/give @p end_crystal 16');
  await wait(8000);
  await say('.toggle hud'); await say('.toggle hud');
  let on = await enabled();
  const off = all.filter((n) => !on.has(n));
  note('on after 30 s: ' + on.size + ', off: ' + off.join(', '));
  await say('.panic');
  on = await enabled();
  if ([...on].some((n) => !['Teams', 'HUD', 'Skybox', 'Cape'].includes(n))) problem('.panic left on: ' + [...on].join(', '));

  if (off.length > 40) { problem('most modules are off, the prepared settings were not read'); return; }

  note('--- one by one, those that switch each other off or only last for the session');
  for (const n of off.filter((x) => !['Teams', 'HUD', 'Skybox', 'Cape'].includes(x))) {
    const before = problems.length;
    await say('.toggle ' + n); await wait(1500);
    await say('.toggle all off');
    if (problems.length > before) note('  ^ while testing ' + n);
  }
  await shot('11-end');
  await key('Escape'); await wait(1000);
  await click(0, (await screen()).sh / 4 + 114);
  await until('back at the title', (x) => /MainMenu/.test(x.name), 60000);
}
async function probe(t) {
  const { page, wait, click, shot, until, screen } = t;
  const cdp = await page.context().newCDPSession(page);
  await cdp.send('Debugger.enable'); await cdp.send('Runtime.enable');
  const where = async (n) => {
    const got = new Promise((f) => cdp.once('Debugger.paused', f));
    await cdp.send('Debugger.pause');
    const p = await Promise.race([got, new Promise((f) => setTimeout(() => f(null), 15000))]);
    if (!p) { note('could not pause'); return; }
    note('STACK ' + p.callFrames.slice(0, n).map((c) => c.functionName || '?').join(' < '));
    await cdp.send('Debugger.resume');
  };
  const alive = async (w) => { const a = Date.now(); const r = await Promise.race([page.evaluate(() => new Promise((f) => requestAnimationFrame(() => requestAnimationFrame(() => f('ok'))))), new Promise((f) => setTimeout(() => f('HUNG'), 15000))]); note(w + ': ' + r + ' ' + (Date.now() - a) + 'ms'); return r === 'ok'; };
  const press = async (k) => { await page.keyboard.down(k); await wait(150); await page.keyboard.up(k); await wait(400); };
  const say = async (x) => { await press('t'); await wait(500); await page.keyboard.type(x, { delay: 25 }); await wait(200); await press('Enter'); await wait(700); };
  const f5 = async () => { await page.keyboard.down('f'); await wait(300); await press('5'); await page.keyboard.up('f'); await wait(2000); };
  const go = async (first) => {
    await t.boot();
    for (let i = 0; i < 6; i++) { const s = await screen(); if (/MainMenu/.test(s.name)) break;
      if (/EditProfile/.test(s.name)) await click(0, 31, true); else if (/FirstLoad/.test(s.name)) await click(0, s.sh / 2 + 40); else await wait(1000); }
    await click(0, (await screen()).sh / 4 + 58); await wait(2500);
    await click(79, 42, true);
    if (/CreateWorldSelection/.test((await screen()).name)) await click(0, 110);
    await click(0, 125); await click(0, 125); await click(-80, 18, true);
    await until('world loaded', (s) => s.name === 'null', 180000); await wait(8000);
  };
  const cfg = (c) => page.evaluate((x) => sessionStorage.setItem('__cfg', x), Buffer.from(c).toString('base64'));
  await go(true);
  await alive('first person');
  note('--- Freecam, cape on'); await say('.toggle freecam'); if (!await alive('freecam')) for (let i = 0; i < 4; i++) await where(18); else await shot('freecam');
  await page.goto('about:blank').catch(() => {}); await page.goto('file://' + html);
  await cfg('Cape.enabled=0');
  note('--- cape off'); await go(); await alive('first person');
  await f5(); if (!await alive('third person')) for (let i = 0; i < 4; i++) await where(18); else await shot('nocape');
  await page.goto('about:blank').catch(() => {}); await page.goto('file://' + html);
  await cfg('Cape.enabled=1');
  note('--- cape on'); await go(); await alive('first person');
  await f5(); if (!await alive('third person')) for (let i = 0; i < 4; i++) await where(18); else await shot('cape');
}
