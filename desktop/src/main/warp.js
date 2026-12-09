'use strict';

const https = require('https');
const crypto = require('crypto');
const { SocksProxyAgent } = require('socks-proxy-agent');
const { fragmentedTlsConnect } = require('./fragTls');

/**
 * Free Cloudflare WARP: registers a throw-away device with Cloudflare's
 * consumer API (the same call the official app and `wgcf` make), then
 * returns a WireGuard endpoint sing-box can run directly. No account or
 * licence key is involved, so this is the free WARP tier.
 */
const API = 'https://api.cloudflareclient.com/v0a2158/reg';
// Fixed Cloudflare edge address; the hostname engage.cloudflareclient.com
// is often poisoned on filtered networks, the IP is not.
const DEFAULT_ENDPOINT = { host: '162.159.192.1', port: 2408 };

function generateKeyPair() {
  const { publicKey, privateKey } = crypto.generateKeyPairSync('x25519');
  const priv = privateKey.export({ type: 'pkcs8', format: 'der' }).subarray(-32);
  const pub = publicKey.export({ type: 'spki', format: 'der' }).subarray(-32);
  return { privateKey: priv.toString('base64'), publicKey: pub.toString('base64') };
}

/**
 * via: 'frag' = direct with a fragmented TLS ClientHello (gets past SNI filtering),
 * 'plain' = direct, otherwise a local SOCKS address ("127.0.0.1:port") of a running engine.
 */
async function request(method, url, body, headers, via) {
  const payload = body ? JSON.stringify(body) : null;
  const u = new URL(url);
  const pre = via === 'frag' ? await fragmentedTlsConnect(u.hostname, 443) : null;
  return new Promise((resolve, reject) => {
    const req = https.request(url, {
      method,
      timeout: 15000,
      ...(pre ? { createConnection: () => pre } : {}),
      agent: pre ? false : (via && via !== 'plain' ? new SocksProxyAgent(`socks5h://${via}`, { timeout: 15000 }) : undefined),
      headers: {
        'User-Agent': 'okhttp/3.12.1',
        'CF-Client-Version': 'a-6.3-1922',
        'Content-Type': 'application/json; charset=UTF-8',
        Connection: 'close',
        ...(payload ? { 'Content-Length': Buffer.byteLength(payload) } : {}),
        ...headers
      }
    }, (res) => {
      let data = '';
      res.on('data', (c) => { data += c; });
      res.on('end', () => {
        if (res.statusCode >= 400) { const e = new Error(`Cloudflare API ${res.statusCode}: ${data.slice(0, 200)}`); e.httpStatus = res.statusCode; return reject(e); }
        try { resolve(JSON.parse(data)); } catch (e) { reject(e); }
      });
    });
    req.on('timeout', () => req.destroy(new Error('request timed out')));
    req.on('error', (err) => reject(new Error(`${err.code || err.message}`)));
    if (payload) req.write(payload);
    req.end();
  });
}

/** @returns {Promise<{endpoint: object, remark: string, protocol: string, warning: null}>} */
async function registerWarp(socksAddr, log = () => {}) {
  const keys = generateKeyPair();
  const regBody = {
    key: keys.publicKey,
    install_id: '',
    fcm_token: '',
    tos: new Date().toISOString(),
    type: 'Android',
    model: 'PC',
    locale: 'en_US'
  };
  // Direct: fragmented TLS first (Iranian lines drop plain TLS to the sign-up server), then plain.
  const paths = socksAddr ? [socksAddr] : ['frag', 'plain'];
  let reg; let via; const errors = [];
  for (const p of paths) {
    try { reg = await request('POST', API, regBody, {}, p); via = p; break; } catch (e) {
      const name = p === 'frag' ? 'TLS fragments' : p === 'plain' ? 'direct' : `engine ${p}`;
      log(`[warp] registration (${name}) failed: ${e.message}`);
      errors.push(`${name}: ${e.message}`);
      if (e.httpStatus) break; // Cloudflare answered: another path gives the same answer
    }
  }
  if (!reg) {
    throw new Error(socksAddr
      ? `ثبت WARP از طریق اتصال فعلی هم نشد (${errors.join(' | ')}).`
      : `اتصال به سرور ثبت WARP کلودفلر برقرار نشد (${errors.join(' | ')}). یک اتصال فعال داشته باشید و دوباره امتحان کنید.`);
  }
  log(`[warp] registered via ${via}`);

  const cfg = reg.config || {};
  const peer = (cfg.peers || [])[0];
  if (!peer || !peer.public_key) throw new Error('پاسخ Cloudflare ناقص بود (peer پیدا نشد).');
  const addrs = (cfg.interface && cfg.interface.addresses) || {};
  const address = [addrs.v4 && `${addrs.v4}/32`, addrs.v6 && `${addrs.v6}/128`].filter(Boolean);
  if (!address.length) address.push('172.16.0.2/32');
  // client_id is 3 base64 bytes — the "reserved" field WARP checks.
  const reserved = cfg.client_id ? [...Buffer.from(cfg.client_id, 'base64')].slice(0, 3) : null;

  // Best effort: make sure the registration is switched on.
  try { await request('PATCH', `${API}/${reg.id}/account`, { warp_enabled: true }, { Authorization: `Bearer ${reg.token}` }, via); } catch { /* optional */ }

  const wgPeer = {
    address: DEFAULT_ENDPOINT.host,
    port: DEFAULT_ENDPOINT.port,
    public_key: peer.public_key,
    allowed_ips: ['0.0.0.0/0', '::/0']
  };
  if (reserved && reserved.length === 3) wgPeer.reserved = reserved;

  return {
    endpoint: {
      type: 'wireguard', tag: 'wg-ep', system: false, mtu: 1280,
      address, private_key: keys.privateKey, peers: [wgPeer]
    },
    remark: 'Cloudflare WARP (رایگان)',
    protocol: 'wireguard',
    warning: null
  };
}

module.exports = { registerWarp, generateKeyPair };
