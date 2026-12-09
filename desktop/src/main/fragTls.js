'use strict';

const net = require('net');
const tls = require('tls');
const dns = require('dns');
const { Duplex } = require('stream');

/**
 * TLS with a fragmented ClientHello. Iranian lines drop the TLS handshake to
 * api.cloudflareclient.com by its SNI; when the ClientHello is split into many
 * small TLS records the filter does not see the name and the handshake goes
 * through (tested on a real Iranian line on 2026-12-08: plain TLS timed out,
 * record fragments answered in ~0.4 s). The server certificate is still fully
 * verified against the real host name.
 */

// Known addresses of api.cloudflareclient.com, used when DNS gives nothing.
const FALLBACK_IPS = { 'api.cloudflareclient.com': ['162.159.143.174', '172.66.3.170'] };

/** Wraps a connected raw socket; the first write (the ClientHello record) is re-cut into small TLS records. */
function fragmentingSocket(raw) {
  let first = true;
  const d = new Duplex({
    read() {},
    write(chunk, enc, cb) {
      if (!first) { raw.write(chunk, cb); return; }
      first = false;
      const len = chunk.length >= 5 ? chunk.readUInt16BE(3) : -1;
      if (chunk[0] !== 0x16 || len < 0 || chunk.length < 5 + len) { raw.write(chunk, cb); return; }
      const body = chunk.subarray(5, 5 + len);
      const rest = chunk.subarray(5 + len);
      const parts = [];
      let i = 0;
      // 1..7-byte records over the first 100 bytes (where the SNI sits), then 200-byte records
      while (i < body.length) {
        const n = Math.min(body.length - i, i < 100 ? 1 + (i % 7) : 200);
        parts.push(Buffer.from([0x16, chunk[1], chunk[2], n >> 8, n & 255]), body.subarray(i, i + n));
        i += n;
      }
      const all = Buffer.concat([...parts, rest]);
      raw.write(all.subarray(0, 60));
      setTimeout(() => { if (!raw.destroyed) raw.write(all.subarray(60), cb); else cb(); }, 20);
    },
    final(cb) { raw.end(); cb(); },
  });
  raw.on('data', (c) => d.push(c));
  raw.on('end', () => d.push(null));
  raw.on('error', (e) => d.destroy(e));
  raw.on('close', () => d.destroy());
  d.on('close', () => raw.destroy());
  return d;
}

async function addressesOf(host) {
  let ips = [];
  try { ips = (await dns.promises.lookup(host, { all: true, family: 4 })).map((a) => a.address); } catch { /* DNS blocked or poisoned */ }
  for (const ip of FALLBACK_IPS[host] || []) if (!ips.includes(ip)) ips.push(ip);
  return ips;
}

function connectOne(ip, host, port, timeoutMs) {
  return new Promise((resolve, reject) => {
    const raw = net.connect({ host: ip, port });
    raw.setNoDelay(true);
    const timer = setTimeout(() => { raw.destroy(); reject(new Error(`${ip}: timeout`)); }, timeoutMs);
    raw.once('error', (e) => { clearTimeout(timer); reject(new Error(`${ip}: ${e.code || e.message}`)); });
    raw.once('connect', () => {
      const s = tls.connect({ socket: fragmentingSocket(raw), servername: host, ALPNProtocols: ['http/1.1'] });
      s.once('secureConnect', () => { clearTimeout(timer); resolve(s); });
      s.once('error', (e) => { clearTimeout(timer); raw.destroy(); reject(new Error(`${ip}: ${e.code || e.message}`)); });
    });
  });
}

/** @returns {Promise<tls.TLSSocket>} a verified TLS socket to host:port */
async function fragmentedTlsConnect(host, port = 443, timeoutMs = 8000) {
  const errors = [];
  for (const ip of await addressesOf(host)) {
    try { return await connectOne(ip, host, port, timeoutMs); } catch (e) { errors.push(e.message); }
  }
  throw new Error(`fragmented TLS failed (${errors.join('; ') || 'no address'})`);
}

module.exports = { fragmentedTlsConnect, fragmentingSocket };
