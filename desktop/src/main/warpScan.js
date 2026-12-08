'use strict';

const { spawn, execFile } = require('child_process');
const fs = require('fs');
const os = require('os');
const path = require('path');

/**
 * Finds WARP endpoints that work on this network with WARPSCOUT (MIT, resources/warpscout).
 * It scans with the keys of the app's own WARP config, so nothing is registered; the account
 * file (holding the private key) lives in a private temp folder only while the scan runs.
 * The scan probes Cloudflare's WARP addresses directly; only a GitHub version check goes elsewhere.
 */
function bundledExe() {
  const packaged = path.join(process.resourcesPath || '', 'resources', 'warpscout', 'warpscout.exe');
  if (process.resourcesPath && fs.existsSync(packaged)) return packaged;
  return path.join(__dirname, '..', '..', 'resources', 'warpscout', 'warpscout.exe');
}

/** warpscout's account file from a stored sing-box WireGuard WARP endpoint. */
function accountFrom(endpoint) {
  const peer = (endpoint.peers || [])[0] || {};
  const addrs = endpoint.address || [];
  const bare = (a) => (a ? a.replace(/\/\d+$/, '') : undefined);
  return {
    id: '',
    token: '',
    private_key: endpoint.private_key,
    peer_public_key: peer.public_key,
    ipv4: bare(addrs.find((a) => !a.includes(':'))),
    ipv6: bare(addrs.find((a) => a.includes(':')))
  };
}

/** The AmneziaWG config of the scan, pointed at [endpoint] ("ip:port"). */
function confFor(template, endpoint) {
  return template.replace(/^(\s*Endpoint\s*=\s*).*$/m, `$1${endpoint}`);
}

/** Working endpoints, lowest loss first, then lowest in-tunnel ping. */
function sortHits(working) {
  return [...(working || [])].sort((a, b) => ((a.loss_pct ?? 100) - (b.loss_pct ?? 100)) || ((a.tun_ping_ms ?? a.ping_ms ?? 1e9) - (b.tun_ping_ms ?? b.ping_ms ?? 1e9)));
}

/** The saved endpoint after [current] (wrapping round); the best one when [current] is not in the list; null if none other. */
function nextHit(hits, current) {
  const i = hits.findIndex((h) => h.endpoint === current);
  if (i < 0) return hits[0] || null;
  const n = hits[(i + 1) % hits.length];
  return n.endpoint === current ? null : n;
}

class WarpScan {
  constructor() {
    this.proc = null;
    this.cancelled = false;
  }

  get running() { return !!this.proc; }

  /**
   * Runs one AmneziaWG scan (with in-tunnel ping/loss). [onEvent] gets warpscout's stream events
   * (progress, endpoint, error). Resolves with { result, conf } — conf is the AmneziaWG config
   * for the best endpoint (null if none worked).
   */
  run(account, onEvent) {
    if (this.proc) return Promise.reject(new Error('اسکن WARP در حال اجراست.'));
    const exe = bundledExe();
    if (!fs.existsSync(exe)) return Promise.reject(new Error('اسکنر WARP (warpscout.exe) در برنامه پیدا نشد.'));
    const dir = fs.mkdtempSync(path.join(os.tmpdir(), 'gozar-warpscan-'));
    const acct = path.join(dir, 'account.json');
    const confFile = path.join(dir, 'best.conf');
    fs.writeFileSync(acct, JSON.stringify(account), { mode: 0o600 });
    const args = ['scan', '-a', acct, '-p', 'awg', '-P', '-stream-json', '-no-report', '-conf', confFile];
    this.cancelled = false;
    return new Promise((resolve, reject) => {
      const proc = spawn(exe, args, { cwd: dir, windowsHide: true, stdio: ['ignore', 'pipe', 'pipe'], env: { ...process.env, NO_COLOR: '1' } });
      this.proc = proc;
      let buf = '';
      let result = null;
      let lastError = '';
      let stderr = '';
      proc.stdout.on('data', (d) => {
        buf += d.toString();
        let i;
        while ((i = buf.indexOf('\n')) >= 0) {
          const line = buf.slice(0, i).trim();
          buf = buf.slice(i + 1);
          if (!line) continue;
          let ev;
          try { ev = JSON.parse(line); } catch { continue; }
          if (ev.event === 'done') result = ev.result;
          else {
            if (ev.event === 'error') lastError = ev.error;
            onEvent(ev);
          }
        }
      });
      proc.stderr.on('data', (d) => { stderr = (stderr + d.toString()).slice(-2000); });
      let finished = false;
      const finish = (err) => {
        if (finished) return; // 'error' and 'exit' can both fire
        finished = true;
        this.proc = null;
        let conf = null;
        try { conf = fs.readFileSync(confFile, 'utf8'); } catch { /* no working endpoint */ }
        try { fs.rmSync(dir, { recursive: true, force: true }); } catch { /* best effort */ } // holds the private key
        if (this.cancelled) return reject(new Error('اسکن لغو شد.'));
        if (err) return reject(err);
        if (!result) return reject(new Error(lastError || stderr.trim().split(/\r?\n/).pop() || 'اسکنر WARP نتیجه‌ای برنگرداند.'));
        resolve({ result, conf });
      };
      proc.on('error', finish);
      proc.on('exit', () => finish(null));
    });
  }

  cancel() {
    if (!this.proc) return false;
    this.cancelled = true;
    execFile('taskkill', ['/PID', String(this.proc.pid), '/T', '/F'], () => {});
    return true;
  }
}

module.exports = { WarpScan, accountFrom, confFor, bundledExe, sortHits, nextHit };
