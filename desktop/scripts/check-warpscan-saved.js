'use strict';
// node scripts/check-warpscan-saved.js : ordering and "next address" of the saved WARP scan
const assert = require('assert');
const path = require('path');
const { sortHits, nextHit } = require('../src/main/warpScan');

const real = require(path.join(__dirname, '..', '..', '..', 'tools', 'warpscout-results', 'scan-20261207-093912-awg.json'));
const sorted = sortHits(real.working);
assert.strictEqual(sorted.length, 57);
assert.strictEqual(sorted[0].endpoint, '8.34.70.250:1701');
for (let i = 1; i < sorted.length; i++) assert.ok((sorted[i - 1].loss_pct ?? 100) <= (sorted[i].loss_pct ?? 100), 'loss order');
assert.deepStrictEqual(sortHits(null), []);

const h = [{ endpoint: 'a:1' }, { endpoint: 'b:2' }, { endpoint: 'c:3' }];
assert.strictEqual(nextHit(h, null).endpoint, 'a:1');
assert.strictEqual(nextHit(h, 'x:9').endpoint, 'a:1');
assert.strictEqual(nextHit(h, 'a:1').endpoint, 'b:2');
assert.strictEqual(nextHit(h, 'c:3').endpoint, 'a:1');
assert.strictEqual(nextHit(h.slice(0, 1), 'a:1'), null);
assert.strictEqual(nextHit([], null), null);
console.log('warpscan saved: ok');
