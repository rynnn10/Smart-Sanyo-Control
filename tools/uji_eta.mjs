// Perkiraan penuh: node tools/uji_eta.mjs
import assert from 'node:assert';
import { readFileSync } from 'node:fs';
const html = readFileSync(new URL('../app/src/main/assets/index.html', import.meta.url), 'utf8');
const etaMenit = new Function(html.match(/function etaMenit[\s\S]*?\n        }/)[0] + '; return etaMenit;')();
assert.equal(etaMenit(40, 50, 100, 60000), 5);   // naik 10% per menit, sisa 50%
assert.equal(etaMenit(40, 42, 100, 60000), 0);   // naik terlalu kecil
assert.equal(etaMenit(40, 96, 95, 60000), 0);    // sudah melewati batas
console.log('LULUS');
