'use strict';
// node --test scripts/test-access.js : a file locked against this account moves the core to "<dir>-user"
// (a deny ACE stands in for the owner-only ACL an administrator run leaves behind).
const test = require('node:test');
const assert = require('node:assert');
const fs = require('fs');
const os = require('os');
const path = require('path');
const { execFileSync } = require('child_process');
const { blockedPaths, usableDir } = require('../src/main/coreManager');

const user = `${process.env.USERDOMAIN}\\${process.env.USERNAME}`;

test('locked file anywhere in the data dir -> fresh per-user dir', { skip: process.platform !== 'win32' }, () => {
  const dir = fs.mkdtempSync(path.join(os.tmpdir(), 'gozar-acl-'));
  try {
    fs.writeFileSync(path.join(dir, 'aether.toml'), 'a');
    fs.writeFileSync(path.join(dir, 'aether-masque.toml'), 'm');
    fs.mkdirSync(path.join(dir, 'handshake'));
    fs.writeFileSync(path.join(dir, 'handshake', 'aether-psiphon.json'), '{}');
    assert.deepStrictEqual(usableDir(dir), { dir, blocked: [] });

    const locked = path.join(dir, 'aether-masque.toml');
    execFileSync('icacls', [locked, '/deny', `${user}:F`]);
    try {
      assert.deepStrictEqual(blockedPaths(dir), [locked]);
      const r = usableDir(dir);
      assert.strictEqual(r.dir, `${dir}-user`);
      assert.ok(fs.existsSync(path.join(r.dir, 'aether.toml')), 'readable identity carried over');
      assert.ok(!fs.existsSync(path.join(r.dir, 'aether-masque.toml')), 'locked one is made anew');
      assert.deepStrictEqual(r.altBlocked, []);
    } finally {
      execFileSync('icacls', [locked, '/remove:d', user]);
    }
  } finally {
    fs.rmSync(dir, { recursive: true, force: true });
    fs.rmSync(`${dir}-user`, { recursive: true, force: true });
  }
});
