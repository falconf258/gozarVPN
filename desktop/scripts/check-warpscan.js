'use strict';
// Self-check for src/main/warpScan.js helpers: node scripts/check-warpscan.js
const assert = require('assert');
const { accountFrom, confFor } = require('../src/main/warpScan');

const acct = accountFrom({
  private_key: 'PRIV=', address: ['172.16.0.2/32', '2606:4700:110::1/128'],
  peers: [{ address: '162.159.192.1', port: 2408, public_key: 'PEER=' }]
});
assert.deepStrictEqual(acct, { id: '', token: '', private_key: 'PRIV=', peer_public_key: 'PEER=', ipv4: '172.16.0.2', ipv6: '2606:4700:110::1' });

const conf = '[Interface]\nPrivateKey = PRIV=\nJc = 6\n\n[Peer]\nPublicKey = PEER=\nEndpoint = 8.34.70.250:1701\n';
const moved = confFor(conf, '188.114.97.3:500');
assert.ok(moved.includes('Endpoint = 188.114.97.3:500'));
assert.ok(!moved.includes('8.34.70.250'));
assert.ok(moved.includes('Jc = 6'));
console.log('warpScan helpers ok');
