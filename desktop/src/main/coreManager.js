'use strict';

const { spawn, execFile, execFileSync } = require('child_process');
const { EventEmitter } = require('events');
const fs = require('fs');
const path = require('path');
const { ENV_SCHEMA, DEFAULT_SOCKS, DEFAULT_HTTP_PROXY } = require('./constants');

// Maps a settings object (as saved by the renderer) to the exact env vars
// the Rust core reads (see aether/src/cli.rs::parse_args). Using env vars
// directly means we never have to reproduce the CLI's flag parser.
function buildEnv(settings) {
  const env = {};
  for (const field of ENV_SCHEMA) {
    const envKey = field.envKey || field.key;
    const value = settings[field.key];
    if (value === undefined || value === null || value === '') continue;
    if (field.type === 'bool') {
      if (value) env[envKey] = '1';
      continue;
    }
    if (field.type === 'textarea') {
      // Newline-or-comma separated lists are accepted as-is by the core.
      env[envKey] = String(value).trim();
      continue;
    }
    env[envKey] = String(value);
  }
  // The HTTP proxy is force-enabled even if the user never turned it on:
  // Windows' system-wide proxy setting needs an "http="/"https=" mapping
  // as well as "socks=", or many apps (notably Chromium-based browsers)
  // fail to route ANY traffic — not just unproxied traffic — once a
  // SOCKS-only proxy string is set system-wide. See systemProxy.js.
  if (!env.AETHER_HTTP_PROXY) env.AETHER_HTTP_PROXY = DEFAULT_HTTP_PROXY;
  // "stealth" was never an engine scan mode (the engine scanned as balanced); older settings may hold it
  if (env.AETHER_SCAN === 'stealth') env.AETHER_SCAN = 'balanced';
  // the engine refuses --handshake-via with HTTP/2 or IPv6 only, so leave it out there
  if (env.AETHER_HANDSHAKE_VIA && (env.AETHER_MASQUE_HTTP2 === '1' || env.AETHER_IP === 'v6')) delete env.AETHER_HANDSHAKE_VIA;
  // only gool (WARP×2) goes through a NAT64; on masque/wg the engine just warns that it ignores it
  if (env.AETHER_NAT64 && (env.AETHER_PROTOCOL || 'masque') !== 'gool') delete env.AETHER_NAT64;
  // Force predictable, colorless, line-based logs so we can parse them.
  env.RUST_LOG_STYLE = 'never';
  env.NO_COLOR = '1';
  return env;
}

// Aether 2.5.0 saves what it writes (identities, the Psiphon config, ...) with an owner-only ACL:
// D:PAI(A;;FA;;;OW)(A;;FA;;;SY)(A;;FA;;;BA). Anything it wrote while the app ran as administrator
// is owned by the Administrators group, so a later run without administrator rights cannot open it
// and the core quits at once with "io: Access is denied. (os error 5)".

const denied = (err) => err.code === 'EPERM' || err.code === 'EACCES';

/** Paths under [dir] this process cannot open (files: read+write, folders: list). A busy file is fine. */
function blockedPaths(dir, depth = 4) {
  const out = [];
  let names;
  try { names = fs.readdirSync(dir); } catch (err) { if (denied(err)) out.push(dir); return out; }
  for (const name of names) {
    const p = path.join(dir, name);
    let st;
    try { st = fs.statSync(p); } catch (err) { if (denied(err)) out.push(p); continue; }
    if (st.isDirectory()) { if (depth > 0) out.push(...blockedPaths(p, depth - 1)); continue; }
    if (/\.exe$/i.test(name)) continue; // only run, never opened for writing
    try { fs.closeSync(fs.openSync(p, 'r+')); } catch (err) { if (denied(err)) out.push(p); }
  }
  return out;
}

/**
 * A folder the core can use without administrator rights: [dir] itself, or "<dir>-user" when
 * something in [dir] is locked to Administrators. Readable identities are copied over (never
 * overwriting), so the account usually carries on; a locked one is made anew there.
 */
function usableDir(dir) {
  const blocked = blockedPaths(dir);
  if (!blocked.length) return { dir, blocked };
  const alt = `${dir}-user`;
  fs.mkdirSync(alt, { recursive: true });
  for (const name of fs.readdirSync(dir)) {
    const src = path.join(dir, name);
    if (!/\.toml$/i.test(name) || blocked.includes(src) || fs.existsSync(path.join(alt, name))) continue;
    try { fs.copyFileSync(src, path.join(alt, name)); } catch { /* not needed to start */ }
  }
  return { dir: alt, blocked, altBlocked: blockedPaths(alt) };
}

function currentUser() {
  if (!process.env.USERNAME) return null;
  return process.env.USERDOMAIN ? `${process.env.USERDOMAIN}\\${process.env.USERNAME}` : process.env.USERNAME;
}

/**
 * Gives the signed-in user full access to everything under [dirs], so a run without administrator
 * rights can open what an administrator run wrote. Changing the owner instead does not work: Windows
 * then turns the OWNER RIGHTS entry inherit-only and the file is locked even for its new owner.
 * Without administrator rights a locked file is skipped (/C goes on).
 */
function giveToUser(dirs) {
  const user = currentUser();
  if (process.platform !== 'win32' || !user) return;
  for (const dir of new Set(dirs.filter(Boolean))) {
    if (fs.existsSync(dir)) execFile('icacls', [dir, '/grant', `${user}:(OI)(CI)F`, '/T', '/C', '/Q'], { windowsHide: true }, () => {});
  }
}

/** aether.exe / psiphon-tunnel-core.exe processes this account cannot see into: they run as administrator. */
function elevatedCores() {
  if (process.platform !== 'win32') return [];
  const ps = `Get-CimInstance Win32_Process -Filter "Name='aether.exe' or Name='psiphon-tunnel-core.exe'" | ForEach-Object { "$($_.ProcessId)|$($_.Name)|$($_.ExecutablePath)" }`;
  let out = '';
  try { out = execFileSync('powershell.exe', ['-NoProfile', '-NonInteractive', '-Command', ps], { windowsHide: true, timeout: 10000, encoding: 'utf8' }); } catch { return []; }
  return out.split(/\r?\n/).map((l) => l.trim().split('|')).filter(([pid, , exe]) => pid && !exe).map(([pid, name]) => ({ pid: Number(pid), name }));
}

// Recognizes the handful of log lines that matter for GUI state, based on
// the literal strings the core prints (see aether/src/lib.rs / socks.rs).
// SOCKS and HTTP listener lines are told apart (not merged into one
// "address") because the system proxy needs both separately.
function classifyLine(line) {
  const stripped = line.replace(/^\[[^\]]*\]\s*/, '');

  const socksMatch = stripped.match(/socks5 server listening on\s+([^\s]+)/i);
  if (socksMatch) return { state: 'connected', kind: 'socks', address: socksMatch[1] };

  const httpMatch = stripped.match(/http proxy listening on\s+([^\s]+)/i);
  if (httpMatch) return { state: 'connected', kind: 'http', address: httpMatch[1] };

  if (/hunting for a working|verifying (the )?endpoint|verifying cached gateway|retrying last known-good/i.test(stripped)) {
    return { state: 'scanning' };
  }
  if (/using cloudflare edge|selected MASQUE gateway|using forced peer/i.test(stripped)) {
    return { state: 'gateway-selected' };
  }
  if (/tunnel closed|tunnel ended|no usable .*(endpoint|gateway) found|rescanning/i.test(stripped)) {
    return { state: 'reconnecting' };
  }
  if (/ERROR/.test(line)) {
    return { state: 'error' };
  }
  return null;
}

class CoreManager extends EventEmitter {
  constructor() {
    super();
    this.proc = null;
    this.status = 'stopped'; // stopped | starting | scanning | connected | reconnecting | error
    this.address = null; // kept for backward compat = socksAddress
    this.socksAddress = null;
    this.httpAddress = null;
    this.startedAt = null;
    this.logBuffer = [];
    this.maxLogLines = 4000;
  }

  isRunning() {
    return this.proc !== null;
  }

  getState() {
    return {
      status: this.status,
      address: this.socksAddress,
      socksAddress: this.socksAddress,
      httpAddress: this.httpAddress,
      startedAt: this.startedAt,
      running: this.isRunning()
    };
  }

  _setStatus(status, extra) {
    this.status = status;
    if (extra && extra.kind === 'http') this.httpAddress = extra.address;
    else if (extra && extra.address) this.socksAddress = extra.address;
    this.emit('status', this.getState());
  }

  _pushLog(level, text) {
    const entry = { t: Date.now(), level, text };
    this.logBuffer.push(entry);
    if (this.logBuffer.length > this.maxLogLines) this.logBuffer.shift();
    this.emit('log', entry);
  }

  /**
   * @param {object} [opts] extra launch options, used by the Psiphon engine (which runs this same core):
   *   args: extra CLI flags; env: extra env vars (null removes one); readyPorts: {socks, http} that
   *   become "connected" when the core logs "psiphon is ready" (its own listener lines describe its
   *   own ports, not Psiphon's; poking the port instead made Psiphon log an EOF error every second).
   */
  start(exePath, settings, opts = {}) {
    if (this.proc) {
      throw new Error('core is already running');
    }
    if (!fs.existsSync(exePath)) {
      throw new Error(`aether.exe not found at ${exePath}`);
    }

    const env = { ...process.env, ...buildEnv(settings), ...(opts.env || {}) };
    for (const k of Object.keys(env)) if (env[k] == null) delete env[k];
    const homeDir = path.dirname(exePath);
    const homePsiphon = env.AETHER_PSIPHON_DIR;
    let cwd = homeDir;
    const accessNotes = [];
    if (process.platform === 'win32') {
      const swap = (dir) => {
        const r = usableDir(dir);
        if (r.dir !== dir) {
          accessNotes.push(`[gui] ${r.blocked.length} file(s) here were saved by a run as administrator and cannot be opened without it (${r.blocked.slice(0, 3).map((p) => path.relative(dir, p) || p).join(', ')}); using ${r.dir} for this run. Run GozarVpn as administrator once to open them to this account again.`);
          if (r.altBlocked.length) accessNotes.push(`[gui] still locked: ${r.altBlocked.join(', ')}`);
        }
        return r.dir;
      };
      cwd = swap(homeDir);
      if (homePsiphon && fs.existsSync(homePsiphon)) env.AETHER_PSIPHON_DIR = swap(homePsiphon);
    }
    let sawDenied = false;
    let reachedConnected = false;

    this.address = null;
    this.socksAddress = null;
    this.httpAddress = null;
    this.startedAt = Date.now();

    const proc = spawn(exePath, opts.args || [], {
      cwd,
      env,
      windowsHide: true,
      stdio: ['ignore', 'pipe', 'pipe']
    });
    this.proc = proc;
    // Only mark "starting" once this.proc is actually set, so getState()
    // (and therefore the Connect/Disconnect button) reports running:true
    // from the very first status event instead of momentarily reporting
    // running:false and leaving the UI stuck on "Connect".
    this._setStatus('starting');
    for (const note of accessNotes) this._pushLog('warn', note);
    // an administrator run opens what it wrote to the user (Aether rewrites some files at every start)
    const fixOwners = () => { if (!reachedConnected) { reachedConnected = true; giveToUser([homeDir, homePsiphon]); } };

    const handleChunk = (raw) => {
      const text = raw.toString('utf8');
      for (const rawLine of text.split(/\r?\n/)) {
        const line = rawLine.trim();
        if (!line) continue;

        let level = 'info';
        const lm = line.match(/\b(ERROR|WARN|INFO|DEBUG|TRACE)\b/);
        if (lm) level = lm[1].toLowerCase();

        this._pushLog(level, line);
        if (/os error 5\)/.test(line)) sawDenied = true;

        if (opts.readyPorts && this.status !== 'connected' && /psiphon is ready/i.test(line)) {
          fixOwners();
          this._setStatus('connected', { kind: 'socks', address: opts.readyPorts.socks });
          this._setStatus('connected', { kind: 'http', address: opts.readyPorts.http });
          continue;
        }
        const classification = classifyLine(line);
        if (classification) {
          if (classification.state === 'connected' && opts.readyPorts) {
            // the core's own listener; Psiphon readiness comes from its "is ready" line below
          } else if (classification.state === 'connected') {
            fixOwners();
            this._setStatus('connected', classification.kind === 'http'
              ? { kind: 'http', address: classification.address }
              : { kind: 'socks', address: classification.address || DEFAULT_SOCKS });
          } else if (classification.state === 'error') {
            // Don't downgrade an already-connected tunnel just because one
            // line logged at ERROR (e.g. a single probe failing during
            // background rescanning); only reflect it if we're not already up.
            if (this.status !== 'connected') this._setStatus('error');
          } else if (this.status !== 'connected' || classification.state === 'reconnecting') {
            this._setStatus(classification.state);
          }
        }
      }
    };

    proc.stdout.on('data', handleChunk);
    proc.stderr.on('data', handleChunk);

    proc.on('error', (err) => {
      this._pushLog('error', `[gui] failed to launch aether.exe: ${err.message}`);
      this.proc = null;
      this._setStatus('error');
    });

    proc.on('exit', (code, signal) => {
      this._pushLog('info', `[gui] core process exited (code=${code}, signal=${signal})`);
      giveToUser([homeDir, homePsiphon]);
      if (sawDenied && !reachedConnected) this._explainDenied([cwd, env.AETHER_PSIPHON_DIR]);
      this.proc = null;
      this.address = null;
      this.socksAddress = null;
      this.httpAddress = null;
      this._setStatus('stopped');
    });

    return true;
  }

  stop() {
    if (!this.proc) return false;
    const pid = this.proc.pid;
    this._pushLog('info', `[gui] stopping core (pid ${pid})…`);
    // On Windows kill() ends aether.exe alone and its Psiphon/Tor children kept running
    // (found orphaned psiphon-tunnel-core.exe processes). The tree kill must come first:
    // once aether.exe is gone, taskkill /T can no longer find its children.
    const proc = this.proc;
    const killSelf = () => {
      try { proc.kill(); } catch (err) { this._pushLog('error', `[gui] error stopping core: ${err.message}`); }
    };
    if (process.platform === 'win32') execFile('taskkill', ['/PID', String(pid), '/T', '/F'], (err) => { if (err) killSelf(); });
    else killSelf();

    // Belt-and-suspenders: on Windows, child.kill() is normally an
    // immediate forceful terminate, but if for any reason the process is
    // still alive a couple seconds later (e.g. it spawned its own
    // detached helper, or the handle was already stale), fall back to
    // `taskkill /T /F` which kills the whole process tree by PID. This is
    // what fixes "Disconnect does nothing" if it ever happens.
    setTimeout(() => {
      if (this.proc && this.proc.pid === pid) {
        this._pushLog('warn', '[gui] core did not exit in time, forcing termination…');
        if (process.platform === 'win32') {
          execFile('taskkill', ['/PID', String(pid), '/T', '/F'], () => {});
        } else {
          try { process.kill(pid, 'SIGKILL'); } catch { /* already gone */ }
        }
      }
    }, 3000);

    return true;
  }

  /**
   * Like stop(), but resolves only once the process has actually exited
   * (or after a hard timeout) — needed before overwriting aether.exe on
   * disk, since Windows generally won't let a running executable be
   * renamed/replaced out from under itself.
   */
  stopAndWait(timeoutMs = 6000) {
    if (!this.proc) return Promise.resolve(true);
    return new Promise((resolve) => {
      const timer = setTimeout(() => resolve(false), timeoutMs);
      this.once('status', function onStatus(state) {
        if (!state.running) {
          clearTimeout(timer);
          resolve(true);
        } else {
          this.once('status', onStatus);
        }
      });
      this.stop();
    });
  }

  /** After "Access is denied" names what is in the way, so the log says more than "os error 5". */
  _explainDenied(dirs) {
    const blocked = dirs.filter((d) => d && fs.existsSync(d)).flatMap((d) => blockedPaths(d));
    for (const p of blocked) this._pushLog('error', `[gui] locked: ${p}`);
    const stray = elevatedCores();
    for (const s of stray) this._pushLog('error', `[gui] ${s.name} (pid ${s.pid}) is running as administrator`);
    const why = stray.length
      ? `یک ${stray.map((s) => s.name).join(' و ')} از اجرای قبلی «با دسترسی مدیر» هنوز باز است و برنامه بدون دسترسی مدیر نمی‌تواند آن را ببندد. ویندوز را ری‌استارت کنید یا یک بار GozarVpn را با دسترسی مدیر باز و قطع کنید.`
      : 'فایل‌هایی که اجرای قبلی «با دسترسی مدیر» ساخته، بدون دسترسی مدیر باز نمی‌شوند. یک بار GozarVpn را با دسترسی مدیر باز کنید و وصل شوید تا دسترسی‌ها درست شوند.';
    this._pushLog('error', `[gui] Aether: دسترسی رد شد (Access is denied). ${why}`);
  }

  clearLogs() {
    this.logBuffer = [];
  }

  /** Lets other main-process modules (e.g. systemProxy) surface messages
   * in the same live log console the core's own output goes to. */
  log(level, text) {
    this._pushLog(level, text);
  }
}

module.exports = { CoreManager, buildEnv, blockedPaths, usableDir };
