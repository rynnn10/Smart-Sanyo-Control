// Status lama tak boleh membalik tombol pompa: node tools/uji_pompa.mjs
import assert from 'node:assert';
import { readFileSync } from 'node:fs';
const html = readFileSync(new URL('../app/src/main/assets/index.html', import.meta.url), 'utf8');
const kode = html.match(/let pompaDiminta = null;\s*function pompaDariAlat[\s\S]*?\n        }/)[0];
const u = new Function(kode + '; return { f: pompaDariAlat, minta: (nilai, ms) => { pompaDiminta = { nilai, sampai: Date.now() + ms }; } };')();
assert.equal(u.f(true), true);                                  // tanpa permintaan: ikut alat
u.minta(false, 5000); assert.equal(u.f(true), false);           // status lama diabaikan
assert.equal(u.f(false), false); assert.equal(u.f(true), true); // sudah dikonfirmasi: ikut alat lagi
u.minta(false, -1); assert.equal(u.f(true), true);              // alat tak menurut: keadaan alat menang
console.log('LULUS');
