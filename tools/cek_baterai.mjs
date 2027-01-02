// Cek rumus estimasi baterai di index.html. Jalankan: node tools/cek_baterai.mjs
import { readFileSync } from 'node:fs';
import assert from 'node:assert';
const html = readFileSync(new URL('../app/src/main/assets/index.html', import.meta.url), 'utf8');
const kode = html.slice(html.indexOf('// <baterai>'), html.indexOf('// </baterai>'));
const f = new Function(kode + '; return estimasiBaterai;')();
assert.strictEqual(f(0, 1), null);                          // A0 belum disambung
assert.strictEqual(f(247, 1).persen, 100);                  // 8,4 V = penuh
assert.ok(Math.abs(f(247, 1).volt - 8.4) < 0.05);
assert.strictEqual(f(188, 1).persen, 0);                    // 6,4 V = habis
assert.ok(f(224, 1).persen > 30 && f(224, 1).persen < 60);  // 7,6 V = kira-kira setengah
assert.strictEqual(f(353, 1).persen, null);                 // 12 V = sedang kena adaptor
assert.ok(Math.abs(f(247, 1.05).volt - 8.82) < 0.05);       // kalibrasi mengalikan
console.log('OK baterai');
