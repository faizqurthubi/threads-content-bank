// Audit v0.4.3 — regression checks for the 2026-12-05 UX/security fixes.
// Run from repository root with Playwright installed:
//   node tests/audit-v0.4.3.js                      (expects server on port 8765, like audit-v0.4.1.js)
// Sandbox variant:
//   CHROMIUM_PATH=/opt/hatch/bin/hatch-chromium-sandbox BASE_URL="file://$PWD/index.html" node tests/audit-v0.4.3.js
const { chromium } = require('playwright'), fs = require('fs'), assert = require('assert');
const BASE = process.env.BASE_URL || 'http://localhost:8765/';
const ID_RE = /^th-[0-9a-z]+-[0-9a-z]{6}$/;
const EVIL_ID = 'x" onclick="window.__xssBtn=1" data-x="';

function mkThread(over) {
  return Object.assign({
    status: 'bank', readyChecked: false, archived: false, source: 'manual',
    createdAt: '2026-12-01T00:00:00.000Z', updatedAt: '2026-12-01T00:00:00.000Z',
    kode: 'D01#08#P1', hari: 1, produk: 'Popok Renang', jamPost1: '08.00', jamPost2: '08.05',
    postinganPertama: 'Isi postingan pertama yang cukup panjang untuk pratinjau dua baris di kartu bank konten ini.',
    balasan: 'Balasan dengan tautan https://yukcation.com/essentials. Selesai.',
    id: 'th-abc123-x1y2z3'
  }, over || {});
}

(async () => {
  const launchOpts = { args: ['--no-sandbox'] };
  if (process.env.CHROMIUM_PATH) launchOpts.executablePath = process.env.CHROMIUM_PATH;
  if (BASE.startsWith('file:')) launchOpts.args.push('--allow-file-access-from-files');
  const b = await chromium.launch(launchOpts);

  const state = {
    version: 1,
    settings: { startDate: null, showArchived: false },
    threads: [
      mkThread({ id: EVIL_ID, kode: 'EVIL1' }),
      mkThread({ id: 'th-def456-a1b2c3', kode: 'D02#08#P1', hari: 2, status: 'dijadwalkan' }),
      mkThread({ id: 'th-ghi789-d4e5f6', kode: 'D03#08#P1', hari: 3, status: 'selesai', archived: true })
    ]
  };

  const c = await b.newContext({ viewport: { width: 360, height: 780 }, locale: 'id-ID', timezoneId: 'Asia/Jakarta', serviceWorkers: 'block' });
  const p = await c.newPage(), errs = [];
  p.on('pageerror', e => errs.push(e.message));
  p.on('console', m => { if (m.type() === 'error') errs.push(m.text()); });
  await p.addInitScript(s => {
    localStorage.setItem('ycThreadsDashboard.v1', JSON.stringify(s));
    Object.defineProperty(navigator, 'clipboard', { value: { writeText: async t => { window.lastCopied = t; } } });
  }, state);
  await p.goto(BASE);
  await p.waitForTimeout(600);

  // --- P0: malicious id from stored state is sanitized on load ---
  const storedIds = await p.evaluate(() => JSON.parse(localStorage.getItem('ycThreadsDashboard.v1')).threads.map(t => t.id));
  assert(storedIds.every(id => ID_RE.test(id)), 'stored ids must match app pattern, got: ' + storedIds.join(','));
  const handlerAttrs = await p.evaluate(() => {
    let n = 0;
    document.querySelectorAll('.card *').forEach(el => { for (const a of el.attributes) if (/^on/i.test(a.name)) n++; });
    return n;
  });
  assert.equal(handlerAttrs, 0, 'no on* attributes may exist on card elements');

  // Click every button of the (formerly evil) card; nothing may execute.
  const evilCard = p.locator('#gridBank .card').first();
  await evilCard.locator('[data-action="copy1"]').click();
  await evilCard.locator('[data-action="copy2"]').click();
  await evilCard.locator('[data-action="edit"]').click();
  assert(await p.locator('.modal').isVisible());
  await p.keyboard.press('Escape');
  await evilCard.locator('[data-action="delete"]').click();
  assert(await p.locator('.modal').isVisible());
  await p.locator('[data-close-modal]').first().click();
  assert.equal(await p.evaluate(() => window.__xssBtn), undefined, 'stored XSS must not execute');

  // --- P0: malicious id arriving via backup-JSON import is sanitized too ---
  // produk Sunscreen so repairSwimDiaperLinks() leaves this card's URL untouched.
  const evilBackup = { version: 1, settings: { startDate: null, showArchived: false }, threads: [mkThread({ id: EVIL_ID, kode: 'EVIL2', produk: 'Sunscreen' })] };
  await p.setInputFiles('#fileJson', { name: 'evil.json', mimeType: 'application/json', buffer: Buffer.from(JSON.stringify(evilBackup)) });
  await p.waitForTimeout(400);
  await p.locator('#btnDoJsonImport').click();
  await p.waitForTimeout(400);
  const afterImport = await p.evaluate(() => JSON.parse(localStorage.getItem('ycThreadsDashboard.v1')).threads.map(t => t.id));
  assert(afterImport.every(id => ID_RE.test(id)), 'imported ids must be sanitized, got: ' + afterImport.join(','));
  assert.equal(await p.evaluate(() => window.__xssBtn), undefined);

  // --- P1: copy preview + retitled accordion ---
  const preview = p.locator('#gridBank .card .post-preview').first();
  assert(await preview.isVisible(), 'post preview visible');
  assert((await preview.innerText()).length > 10, 'preview shows text');
  assert.equal(await p.locator('#gridBank .card summary span').first().innerText(), 'Lihat isi lengkap');

  // --- P1/P2: linkify keeps trailing punctuation out of the href ---
  await p.locator('#gridBank .card').nth(1).locator('summary').click();
  const href = await p.locator('#gridBank .card').nth(1).locator('.post-block-text a').first().getAttribute('href');
  assert.equal(href, 'https://yukcation.com/essentials', 'href must not swallow trailing period, got: ' + href);

  // --- P2: countdown label when startDate is empty ---
  await p.locator('[data-tab="scheduled"]').click();
  assert.equal(await p.locator('#gridScheduled .countdown').first().innerText(), 'Tanggal belum diatur');

  // --- P2: tabs carry aria-selected in sync ---
  assert.equal(await p.locator('[data-tab="scheduled"]').getAttribute('role'), 'tab');
  assert.equal(await p.locator('[data-tab="scheduled"]').getAttribute('aria-selected'), 'true');
  assert.equal(await p.locator('[data-tab="bank"]').getAttribute('aria-selected'), 'false');

  // --- P3: done count excludes archived cards; empty state explains why ---
  assert.equal(await p.locator('#countDone').innerText(), '0');
  await p.locator('[data-tab="done"]').click();
  assert((await p.locator('#gridDone .empty-state').innerText()).includes('Semua yang selesai sedang terarsip'));

  // --- P2: brand subtitle computed from data (4 threads after import, 2 posts each) ---
  assert.match(await p.locator('#brandSub').innerText(), /4 utas · 8 post/);

  // --- P1: active filter badge + toolbar reset ---
  await p.locator('[data-tab="bank"]').click();
  await p.locator('#btnFilter').click();
  await p.locator('.chip[data-filter="produk"][data-value="Popok Renang"]').click();
  await p.locator('[data-close-modal]').last().click(); // "Selesai" (footer) also has data-close-modal; close button works too
  await p.waitForTimeout(300);
  if (await p.locator('.modal').count()) await p.keyboard.press('Escape');
  assert((await p.locator('#btnFilter').innerText()).includes('Popok Renang'), 'filter button shows active product');
  assert(await p.locator('#btnResetFilter').isVisible(), 'toolbar Reset visible while filter active');
  await p.locator('#btnResetFilter').click();
  assert.equal((await p.locator('#btnFilter').innerText()).trim(), 'Filter');
  assert.equal(await p.locator('#btnResetFilter').isVisible(), false);

  // --- P2: modal initial focus lands on the first field, not the close button ---
  await p.locator('#btnAddManual').click();
  await p.waitForTimeout(300);
  const focusId = await p.evaluate(() => document.activeElement && document.activeElement.id);
  assert.equal(focusId, 'fHari', 'manual form should focus first field, got: ' + focusId);
  await p.keyboard.press('Escape');

  assert.equal(await p.evaluate(() => document.documentElement.scrollWidth - window.innerWidth), 0, 'no horizontal overflow');
  assert.equal(errs.length, 0, errs.join('\n'));
  console.log('v0.4.3: XSS sanitize (load+import), preview, linkify, countdown label, tab ARIA, done/archive count, brand subtitle, filter indicator, modal focus — all OK');
  await c.close(); await b.close();
})().catch(e => { console.error(e); process.exit(1); });
