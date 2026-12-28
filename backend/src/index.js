// Nenko Client API: logowanie kontem Minecraft (potwierdzane przez Mojang) + obecnosc graczy online.
// Tabele: challenges, sessions, users (patrz schema.sql).

// konta z peleryna Nenko (UUID bez myslnikow)
const CAPE_OWNERS = new Set(['5629489e3a0843069dfd71d272f360d2', '59ffd0310973449c972a703529f19d46']);
const ONLINE_WINDOW_MS = 330 * 1000; // gracz jest "online", jesli odezwal sie w ostatnich 330 s (klient wola /presence co 240 s)
const SESSION_MS = 24 * 3600 * 1000;
const CHALLENGE_MS = 120 * 1000;


// ---------- weryfikacja tozsamosci kluczem profilu Minecraft ----------
// Klucze Mojanga (playerCertificateKeys), ktorymi podpisane sa certyfikaty kluczy graczy.
const MOJANG_KEYS = [
  'MIICIjANBgkqhkiG9w0BAQEFAAOCAg8AMIICCgKCAgEAylB4B6m5lz7jwrcFz6Fd/fnfUhcvlxsTSn5kIK/2aGG1C3kMy4VjhwlxF6BFUSnfxhNswPjh3ZitkBxEAFY25uzkJFRwHwVA9mdwjashXILtR6OqdLXXFVyUPIURLOSWqGNBtb08EN5fMnG8iFLgEJIBMxs9BvF3s3/FhuHyPKiVTZmXY0WY4ZyYqvoKR+XjaTRPPvBsDa4WI2u1zxXMeHlodT3lnCzVvyOYBLXL6CJgByuOxccJ8hnXfF9yY4F0aeL080Jz/3+EBNG8RO4ByhtBf4Ny8NQ6stWsjfeUIvH7bU/4zCYcYOq4WrInXHqS8qruDmIl7P5XXGcabuzQstPf/h2CRAUpP/PlHXcMlvewjmGU6MfDK+lifScNYwjPxRo4nKTGFZf/0aqHCh/EAsQyLKrOIYRE0lDG3bzBh8ogIMLAugsAfBb6M3mqCqKaTMAf/VAjh5FFJnjS+7bE+bZEV0qwax1CEoPPJL1fIQjOS8zj086gjpGRCtSy9+bTPTfTR/SJ+VUB5G2IeCItkNHpJX2ygojFZ9n5Fnj7R9ZnOM+L8nyIjPu3aePvtcrXlyLhH/hvOfIOjPxOlqW+O5QwSFP4OEcyLAUgDdUgyW36Z5mB285uKW/ighzZsOTevVUG2QwDItObIV6i8RCxFbN2oDHyPaO5j1tTaBNyVt8CAwEAAQ==',
  'MIICIjANBgkqhkiG9w0BAQEFAAOCAg8AMIICCgKCAgEAt4t9NPuu7cktclnaH7eZj0omkLcJHeLz5MKsyJEntHZ0INtuBjSSul3Pp3pBeJN8k3ADdcdBLUN90bcAi7WsQqTx3Ft363q3W7TbM8j2iTEdp/0uVspoRt/DP1tkaWFs/w2WwUv9jbVoBUzfUc4pSTIxRwdjmqjZQfvjwKNDbOx3IhP2H0WXodbISejPi1wBZqNW4m1rnZAXp/EpUguxA8mobCa4vUCBkyFDyXdl69/wUSJHyCPmgcMJ364OlAhIqtwVPShBZObvrK/f0BYk6ShJD3N7TFDatSYsIIdcTKRknaIm91s+EsMrdB9U4Yw+ZJ/pyCB4S3vk8zfDCnb0DWIxYH3/EMzaxl77djmTmMzi/JDITup5z3jfWtRZmrAhU2/+W5IO5hEpo3/bCS9PXIY5xb41Lmp2ZO8dXKtyD66Chchy0W129n8vPl2GIruOdrxsjZAHnneyAb9jm0uaGaphwnEnuecX/qgHY6ZMtayvLLsPst8PO6R1vufMy8WqjK+j7LnC1krL7CPDg0NEhyQTmw5l+NCNjSlvB1juM9V4PARg0bYCOkGXm7ydRCjSSH8CJXZpwnd5cBB5WKAX3KPzutRgMi/LFwNSMZzFuUyXaYOZPpD259yqph1LmGqegEdDriACVU+dVEONFMm8eIuBofe7ljmsAFKW9BINwK0CAwEAAQ=='
];
const CERT_GRACE_MS = 8 * 3600 * 1000;

function b64(str) {
  const bin = atob(str);
  const out = new Uint8Array(bin.length);
  for (let i = 0; i < bin.length; i++) out[i] = bin.charCodeAt(i);
  return out;
}

async function rsaVerify(spki, hash, signature, data) {
  const key = await crypto.subtle.importKey('spki', spki, { name: 'RSASSA-PKCS1-v1_5', hash }, false, ['verify']);
  return await crypto.subtle.verify('RSASSA-PKCS1-v1_5', key, signature, data);
}

async function verifyIdentity(body, serverId, now) {
  try {
    const uuid = String(body.uuid || '').replace(/-/g, '').toLowerCase();
    if (!/^[0-9a-f]{32}$/.test(uuid)) return { ok: false, reason: 'bad uuid' };
    const expiresAt = Number(body.expiresAt);
    if (!Number.isFinite(expiresAt)) return { ok: false, reason: 'bad expiry' };
    if (expiresAt + CERT_GRACE_MS < now) return { ok: false, reason: 'key expired' };
    const pub = b64(String(body.publicKey || ''));
    const certSig = b64(String(body.keySignature || ''));
    const sig = b64(String(body.signature || ''));

    // tresc podpisana przez Mojanga: UUID (16 B) + wygasniecie (8 B, ms) + klucz publiczny (X.509)
    const payload = new Uint8Array(24 + pub.length);
    const view = new DataView(payload.buffer);
    for (let i = 0; i < 16; i++) payload[i] = parseInt(uuid.substr(i * 2, 2), 16);
    view.setBigInt64(16, BigInt(Math.trunc(expiresAt)), false);
    payload.set(pub, 24);

    let certOk = false;
    for (const k of MOJANG_KEYS) {
      if (await rsaVerify(b64(k), 'SHA-1', certSig, payload)) { certOk = true; break; }
    }
    if (!certOk) return { ok: false, reason: 'bad certificate' };

    // dowod posiadania klucza prywatnego: podpis naszego losowego serverId
    const okSig = await rsaVerify(pub, 'SHA-256', sig, new TextEncoder().encode(serverId));
    if (!okSig) return { ok: false, reason: 'bad signature' };
    return { ok: true, uuid };
  } catch (e) {
    return { ok: false, reason: 'error: ' + e };
  }
}

function json(data, status = 200) {
  return new Response(JSON.stringify(data), { status, headers: { 'content-type': 'application/json' } });
}

function randomHex(bytes) {
  const a = new Uint8Array(bytes);
  crypto.getRandomValues(a);
  return [...a].map((b) => b.toString(16).padStart(2, '0')).join('');
}

async function authed(req, env) {
  const h = req.headers.get('authorization') || '';
  const token = h.startsWith('Bearer ') ? h.slice(7) : '';
  if (!token) return null;
  return await env.DB.prepare('SELECT uuid, name FROM sessions WHERE token = ? AND exp > ?')
    .bind(token, Date.now()).first();
}

/**
 * Rozmowy (VC / FaceTime): jeden Durable Object "CallHub" trzyma WebSockety wszystkich zalogowanych klientow.
 * Tekst (JSON) to sygnalizacja: invite / accept / decline / end. Dane binarne (dzwiek, obraz) hub przekazuje tylko do
 * rozmowcy, z ktorym gracz jest polaczony. Dzwonic mozna tylko do znajomych.
 */
const CALL_BUDGET = 60000;

export class CallHub {
  constructor(state, env) {
    this.ctx = state;
    this.env = env;
    this.day = 0;
    this.msgs = 0;
    this.invites = 0;
    this.unsaved = 0;
    this.level = 0;
    this.lastInvite = new Map();
    this.lastEmote = new Map();
    // budzet dzienny rozmow zapisany, zeby przezyl hibernacje obiektu
    state.blockConcurrencyWhile(async () => {
      const b = await state.storage.get('budget');
      const today = Math.floor(Date.now() / 86400000);
      this.day = today;
      if (b && b.day === today) {
        this.msgs = b.msgs || 0;
        this.invites = b.invites || 0;
      }
      this.level = this.computeLevel();
    });
  }

  // Cloudflare (darmowy plan): 100k zadan/dzien na konto, wiadomosci WebSocket licza sie 20:1.
  // Rozmowom przyznajemy 60k "zadan" z tego (reszta zostaje dla znajomych i czatu).
  computeLevel() {
    const used = this.msgs / 20 + this.invites;
    if (used >= CALL_BUDGET * 0.95) return 2;
    if (used >= CALL_BUDGET * 0.8) return 1;
    return 0;
  }

  persist() {
    this.unsaved = 0;
    this.ctx.storage.put('budget', { day: this.day, msgs: this.msgs, invites: this.invites }).catch(() => {});
  }

  count(extraInvite) {
    const today = Math.floor(Date.now() / 86400000);
    if (today !== this.day) {
      this.day = today;
      this.msgs = 0;
      this.invites = 0;
      this.unsaved = 0;
    }
    if (extraInvite) this.invites += 1; else this.msgs += 1;
    if (++this.unsaved >= 500) this.persist();
    const lvl = this.computeLevel();
    if (lvl !== this.level) {
      this.level = lvl;
      this.persist();
      for (const w of this.ctx.getWebSockets()) this.send(w, { t: 'budget', level: lvl });
    }
  }

  async fetch(req) {
    if (req.headers.get('upgrade') !== 'websocket') return new Response('expected websocket', { status: 426 });
    const uuid = req.headers.get('x-uuid');
    const name = req.headers.get('x-name');
    // jedno aktywne polaczenie na gracza: stare zamykamy
    for (const old of this.ctx.getWebSockets(uuid)) {
      try { old.close(1000, 'replaced'); } catch (e) { /* ignore */ }
    }
    const pair = new WebSocketPair();
    this.ctx.acceptWebSocket(pair[1], [uuid]);
    pair[1].serializeAttachment({ uuid, name, peer: null, pending: null });
    this.count(true);
    this.send(pair[1], { t: 'budget', level: this.level });
    return new Response(null, { status: 101, webSocket: pair[0] });
  }

  find(uuid) {
    const list = this.ctx.getWebSockets(uuid);
    return list.length ? list[0] : null;
  }

  send(ws, obj) {
    try { ws.send(JSON.stringify(obj)); } catch (e) { /* ignore */ }
  }

  setAtt(ws, patch) {
    ws.serializeAttachment(Object.assign({}, ws.deserializeAttachment(), patch));
  }

  async areFriends(x, y) {
    const [a, b] = x < y ? [x, y] : [y, x];
    const row = await this.env.DB.prepare('SELECT 1 AS x FROM friendships WHERE a = ? AND b = ?').bind(a, b).first();
    return !!row;
  }

  hangup(ws, notify) {
    const me = ws.deserializeAttachment() || {};
    for (const other of [me.peer, me.pending]) {
      if (!other) continue;
      const o = this.find(other);
      if (o) {
        const oa = o.deserializeAttachment() || {};
        if (oa.peer === me.uuid || oa.pending === me.uuid) {
          this.setAtt(o, { peer: null, pending: null });
          if (notify) this.send(o, { t: 'ended', from: me.uuid });
        }
      }
    }
    this.setAtt(ws, { peer: null, pending: null });
  }

  async webSocketMessage(ws, msg) {
    const me = ws.deserializeAttachment();
    if (!me) return;
    this.count(false);
    if (typeof msg !== 'string') {
      // przy 80% budzetu wideo wylaczone (dzwiek i male wiadomosci stanu dalej ida)
      if (this.level >= 1 && msg.byteLength > 0 && new Uint8Array(msg)[0] === 2) return;
      // rozmowa "tylko obraz": dzwiek (1) i wideo (2) nie sa przekazywane
      if (me.pictureOnly && msg.byteLength > 0 && new Uint8Array(msg)[0] <= 2) return;
      if (me.peer && msg.byteLength <= 65536) {
        const o = this.find(me.peer);
        if (o) { try { o.send(msg); } catch (e) { /* ignore */ } }
      }
      return;
    }
    let m;
    try { m = JSON.parse(msg); } catch (e) { return; }
    if (m.t === 'emote') {
      // emotki wysylaja tylko wlasciciele kosmetykow; hub przekazuje je podanym graczom (ci z tego samego serwera gry)
      if (!CAPE_OWNERS.has(me.uuid)) return;
      const e = typeof m.e === 'string' && /^[A-Z_]{1,24}$/.test(m.e) ? m.e : ''; // nieznane nazwy klient ignoruje
      if (e) {
        const nowE = Date.now();
        if (nowE - (this.lastEmote.get(me.uuid) || 0) < 1000) return;
        this.lastEmote.set(me.uuid, nowE);
      }
      const targets = new Set(Array.isArray(m.to) ? m.to.slice(0, 200).map((u) => String(u).toLowerCase()) : []);
      targets.delete(me.uuid);
      for (const u of targets) {
        const o = /^[0-9a-f]{32}$/.test(u) ? this.find(u) : null;
        if (o) this.send(o, { t: 'emote', from: me.uuid, e });
      }
    } else if (m.t === 'invite') {
      const to = String(m.to || '').toLowerCase();
      // po przekroczeniu limitu zostaje FaceTime na tym samym serwerze: obraz rysuje sie u gracza, glosu nie przesylamy
      const pictureOnly = this.level >= 2;
      if (pictureOnly && !(m.video && m.local)) return this.send(ws, { t: 'limit' });
      const nowT = Date.now();
      const last = this.lastInvite.get(me.uuid) || 0;
      if (nowT - last < 10000) return this.send(ws, { t: 'cooldown', wait: 10000 - (nowT - last) });
      if (this.lastInvite.size > 2000) this.lastInvite.clear();
      this.lastInvite.set(me.uuid, nowT);
      if (me.peer || me.pending) return this.send(ws, { t: 'busy', to });
      const target = this.find(to);
      if (!target || !(await this.areFriends(me.uuid, to))) return this.send(ws, { t: 'unavailable', to });
      const ta = target.deserializeAttachment() || {};
      if (ta.peer || ta.pending) return this.send(ws, { t: 'busy', to });
      this.setAtt(ws, { pending: to, pictureOnly });
      this.setAtt(target, { pending: me.uuid, pictureOnly });
      this.send(target, { t: 'invite', from: me.uuid, name: me.name, video: !!m.video, pictureOnly });
    } else if (m.t === 'accept') {
      const caller = me.pending ? this.find(me.pending) : null;
      if (!caller) return this.send(ws, { t: 'ended' });
      this.setAtt(ws, { peer: me.pending, pending: null });
      this.setAtt(caller, { peer: me.uuid, pending: null });
      this.send(caller, { t: 'accepted', from: me.uuid, name: me.name, pictureOnly: !!me.pictureOnly });
    } else if (m.t === 'decline') {
      const caller = me.pending ? this.find(me.pending) : null;
      this.setAtt(ws, { pending: null });
      if (caller) {
        this.setAtt(caller, { pending: null });
        this.send(caller, { t: 'declined', from: me.uuid });
      }
    } else if (m.t === 'end') {
      this.hangup(ws, true);
    }
  }

  async webSocketClose(ws) {
    this.hangup(ws, true);
  }

  async webSocketError(ws) {
    this.hangup(ws, true);
  }
}

export default {
  async fetch(req, env) {
    if (req.headers.get('upgrade') === 'websocket') {
      const url = new URL(req.url);
      if (url.pathname !== '/call/ws') return new Response('not found', { status: 404 });
      const token = url.searchParams.get('token') || '';
      const me = token ? await env.DB.prepare('SELECT uuid, name FROM sessions WHERE token = ? AND exp > ?')
        .bind(token, Date.now()).first() : null;
      if (!me) return new Response('unauthorized', { status: 401 });
      const headers = new Headers(req.headers);
      headers.set('x-uuid', me.uuid);
      headers.set('x-name', me.name);
      return env.HUB.get(env.HUB.idFromName('main')).fetch(new Request(req.url, { headers }));
    }
    if (req.method !== 'POST') return json({ ok: true, service: 'nenko-api' });
    const path = new URL(req.url).pathname;
    const body = await req.json().catch(() => ({}));
    const now = Date.now();

    // 1) klient podaje nick, dostaje losowe serverId
    if (path === '/auth/challenge') {
      const name = String(body.name || '');
      if (!/^\w{1,16}$/.test(name)) return json({ error: 'bad name' }, 400);
      await env.DB.batch([
        env.DB.prepare('DELETE FROM challenges WHERE exp < ?').bind(now),
        env.DB.prepare('DELETE FROM sessions WHERE exp < ?').bind(now),
      ]);
      const serverId = randomHex(16);
      await env.DB.prepare('INSERT INTO challenges (server_id, name, exp) VALUES (?, ?, ?)')
        .bind(serverId, name, now + CHALLENGE_MS).run();
      return json({ serverId });
    }

    // 2) klient przysyla certyfikat klucza profilu (podpisany przez Mojanga) + podpis naszego losowego serverId.
    //    To dowodzi, ze trzyma klucz prywatny konta o tym UUID, i nie wymaga zadnego zapytania do Mojanga.
    if (path === '/auth/verify') {
      const name = String(body.name || '');
      const serverId = String(body.serverId || '');
      const ch = await env.DB.prepare('SELECT name FROM challenges WHERE server_id = ? AND exp > ?')
        .bind(serverId, now).first();
      if (!ch || ch.name !== name) return json({ error: 'no challenge' }, 400);
      await env.DB.prepare('DELETE FROM challenges WHERE server_id = ?').bind(serverId).run();

      const check = await verifyIdentity(body, serverId, now);
      if (!check.ok) return json({ error: 'not verified', reason: check.reason }, 401);
      const uuid = check.uuid;

      const token = randomHex(24);
      await env.DB.batch([
        env.DB.prepare('INSERT INTO sessions (token, uuid, name, exp) VALUES (?, ?, ?, ?)')
          .bind(token, uuid, name, now + SESSION_MS),
        env.DB.prepare('INSERT INTO users (uuid, name, last_seen) VALUES (?, ?, ?) '
          + 'ON CONFLICT(uuid) DO UPDATE SET name = excluded.name, last_seen = excluded.last_seen')
          .bind(uuid, name, now),
      ]);
      return json({ token, uuid });
    }

    const me = await authed(req, env);
    if (!me) return json({ error: 'unauthorized' }, 401);

    // 3) "jestem online" (klient wola co ok. minute)
    if (path === '/presence') {
      await env.DB.prepare('UPDATE users SET last_seen = ? WHERE uuid = ?').bind(now, me.uuid).run();
      return json({ ok: true });
    }

    // 4) kto z podanych graczy uzywa clienta (np. ci z listy graczy na serwerze)
    if (path === '/lookup') {
      const list = Array.isArray(body.uuids) ? body.uuids : [];
      const uuids = list.slice(0, 100).map((u) => String(u).replace(/-/g, '').toLowerCase())
        .filter((u) => /^[0-9a-f]{32}$/.test(u));
      if (uuids.length === 0) return json({ online: [], capes: [] });
      const marks = uuids.map(() => '?').join(',');
      const rows = await env.DB.prepare(
        'SELECT uuid FROM users WHERE last_seen > ? AND uuid IN (' + marks + ')')
        .bind(now - ONLINE_WINDOW_MS, ...uuids).all();
      let capes = [];
      try {
        const c = await env.DB.prepare(
          'SELECT uuid FROM cosmetics WHERE cape = 1 AND uuid IN (' + marks + ')').bind(...uuids).all();
        capes = c.results.map((r) => r.uuid);
      } catch (e) { /* tabela cosmetics jeszcze nie istnieje */ }
      return json({ online: rows.results.map((r) => r.uuid), capes });
    }

    // 4b) kosmetyki: zalozona peleryna (tylko dla wlascicieli)
    if (path === '/cosmetics/set') {
      if (!CAPE_OWNERS.has(me.uuid)) return json({ error: 'forbidden' }, 403);
      await env.DB.prepare(
        'INSERT INTO cosmetics (uuid, cape) VALUES (?, ?) ON CONFLICT(uuid) DO UPDATE SET cape = excluded.cape')
        .bind(me.uuid, body.cape ? 1 : 0).run();
      return json({ ok: true });
    }

    // ---------- znajomi ----------
    const pair = (x, y) => (x < y ? [x, y] : [y, x]);

    // globalna wiadomosc od wlasciciela do wszystkich online (dostarczana razem z lista znajomych, bez dodatkowych zapytan klienta)
    if (path === '/admin/broadcast') {
      if (!CAPE_OWNERS.has(me.uuid)) return json({ error: 'forbidden' }, 403);
      const text = String(body.text || '').trim().slice(0, 300);
      if (!text) return json({ error: 'empty' }, 400);
      await env.DB.prepare('INSERT INTO broadcasts (text, ts) VALUES (?, ?)').bind(text, now).run();
      if (Math.random() < 0.1) {
        await env.DB.prepare('DELETE FROM broadcasts WHERE ts < ?').bind(now - 7 * 24 * 3600 * 1000).run();
      }
      return json({ result: 'sent' });
    }

    // lista: znajomi (z informacja online), przychodzace i wyslane zaproszenia
    if (path === '/friends/list') {
      const friends = await env.DB.prepare(
        'SELECT u.uuid, u.name, u.last_seen FROM friendships f '
        + 'JOIN users u ON u.uuid = CASE WHEN f.a = ? THEN f.b ELSE f.a END '
        + 'WHERE f.a = ? OR f.b = ?').bind(me.uuid, me.uuid, me.uuid).all();
      const incoming = await env.DB.prepare(
        'SELECT u.uuid, u.name FROM friend_requests r JOIN users u ON u.uuid = r.from_uuid WHERE r.to_uuid = ?')
        .bind(me.uuid).all();
      const outgoing = await env.DB.prepare(
        'SELECT u.uuid, u.name FROM friend_requests r JOIN users u ON u.uuid = r.to_uuid WHERE r.from_uuid = ?')
        .bind(me.uuid).all();
      const unreadRows = await env.DB.prepare(
        'SELECT m.from_uuid AS f, COUNT(*) AS c FROM messages m WHERE m.to_uuid = ? AND m.id > '
        + 'COALESCE((SELECT last_id FROM chat_read WHERE uuid = ? AND friend = m.from_uuid), 0) GROUP BY m.from_uuid')
        .bind(me.uuid, me.uuid).all();
      const unread = {};
      for (const r of unreadRows.results) unread[r.f] = r.c;
      const lastRows = await env.DB.prepare(
        'SELECT m.from_uuid, m.to_uuid, m.text, m.image FROM messages m WHERE m.id IN ('
        + 'SELECT MAX(id) FROM messages WHERE from_uuid = ? OR to_uuid = ? '
        + 'GROUP BY CASE WHEN from_uuid = ? THEN to_uuid ELSE from_uuid END)')
        .bind(me.uuid, me.uuid, me.uuid).all();
      const last = {};
      for (const r of lastRows.results) {
        last[r.from_uuid === me.uuid ? r.to_uuid : r.from_uuid] = { text: r.text, image: r.image > 0, mine: r.from_uuid === me.uuid };
      }
      // gseen = id ostatniej widzianej globalnej wiadomosci; 0 = pierwsze zapytanie (tylko ustawia punkt odniesienia)
      const gseen = Number(body.gseen) > 0 ? Number(body.gseen) : 0;
      let gmax = gseen;
      let globalMsgs = [];
      try {
        if (gseen === 0) {
          const m = await env.DB.prepare('SELECT COALESCE(MAX(id), 0) AS m FROM broadcasts').first();
          gmax = Math.max(1, m ? m.m : 0);
        } else {
          const g = await env.DB.prepare('SELECT id, text FROM broadcasts WHERE id > ? AND ts > ? ORDER BY id LIMIT 3')
            .bind(gseen, now - 3600 * 1000).all();
          globalMsgs = g.results;
          for (const r of globalMsgs) gmax = Math.max(gmax, r.id);
          if (globalMsgs.length === 0) {
            const m = await env.DB.prepare('SELECT COALESCE(MAX(id), 0) AS m FROM broadcasts').first();
            gmax = Math.max(gmax, m ? m.m : 0);
          }
        }
      } catch (e) { /* tabela broadcasts jeszcze nie istnieje */ }
      return json({
        gmax,
        global: globalMsgs,
        friends: friends.results.map((r) => ({
          uuid: r.uuid, name: r.name, online: r.last_seen > now - ONLINE_WINDOW_MS, unread: unread[r.uuid] || 0,
          last: last[r.uuid] ? last[r.uuid].text : '', lastImage: last[r.uuid] ? last[r.uuid].image : false,
          lastMine: last[r.uuid] ? last[r.uuid].mine : false })),
        incoming: incoming.results,
        outgoing: outgoing.results,
      });
    }

    // dodaj po nicku + uuid (klient sam sprawdza uuid u Mojanga); osoba nie musi miec Nenko Client
    if (path === '/friends/add') {
      const name = String(body.name || '').trim();
      const uuid = String(body.uuid || '').replace(/-/g, '').toLowerCase();
      if (!/^\w{1,16}$/.test(name) || !/^[0-9a-f]{32}$/.test(uuid)) return json({ error: 'bad_name' }, 400);
      if (uuid === me.uuid) return json({ error: 'self' }, 400);
      // zapis w users (last_seen = 0 = jeszcze nie uzywal clienta); istniejacego wpisu nie ruszamy
      await env.DB.prepare('INSERT OR IGNORE INTO users (uuid, name, last_seen) VALUES (?, ?, 0)')
        .bind(uuid, name).run();
      const target = { uuid };
      const [a, b] = pair(me.uuid, target.uuid);
      const already = await env.DB.prepare('SELECT 1 AS x FROM friendships WHERE a = ? AND b = ?').bind(a, b).first();
      if (already) return json({ result: 'already' });
      const incoming = await env.DB.prepare('SELECT 1 AS x FROM friend_requests WHERE from_uuid = ? AND to_uuid = ?')
        .bind(target.uuid, me.uuid).first();
      if (incoming) {
        await env.DB.batch([
          env.DB.prepare('DELETE FROM friend_requests WHERE from_uuid = ? AND to_uuid = ?').bind(target.uuid, me.uuid),
          env.DB.prepare('INSERT OR IGNORE INTO friendships (a, b) VALUES (?, ?)').bind(a, b),
        ]);
        return json({ result: 'accepted' });
      }
      const count = await env.DB.prepare('SELECT COUNT(*) AS c FROM friend_requests WHERE from_uuid = ?')
        .bind(me.uuid).first();
      if (count.c >= 50) return json({ error: 'too_many' }, 400);
      await env.DB.prepare('INSERT OR IGNORE INTO friend_requests (from_uuid, to_uuid) VALUES (?, ?)')
        .bind(me.uuid, target.uuid).run();
      return json({ result: 'sent' });
    }

    // przyjmij zaproszenie od gracza uuid
    if (path === '/friends/accept') {
      const uuid = String(body.uuid || '').toLowerCase();
      const req2 = await env.DB.prepare('SELECT 1 AS x FROM friend_requests WHERE from_uuid = ? AND to_uuid = ?')
        .bind(uuid, me.uuid).first();
      if (!req2) return json({ error: 'no_request' }, 404);
      const [a, b] = pair(me.uuid, uuid);
      await env.DB.batch([
        env.DB.prepare('DELETE FROM friend_requests WHERE from_uuid = ? AND to_uuid = ?').bind(uuid, me.uuid),
        env.DB.prepare('INSERT OR IGNORE INTO friendships (a, b) VALUES (?, ?)').bind(a, b),
      ]);
      return json({ result: 'accepted' });
    }

    // usun znajomego / odrzuc zaproszenie / anuluj wyslane (wszystko to samo: zrywa relacje z uuid)
    if (path === '/friends/remove') {
      const uuid = String(body.uuid || '').toLowerCase();
      const [a, b] = pair(me.uuid, uuid);
      await env.DB.batch([
        env.DB.prepare('DELETE FROM friendships WHERE a = ? AND b = ?').bind(a, b),
        env.DB.prepare('DELETE FROM friend_requests WHERE (from_uuid = ? AND to_uuid = ?) OR (from_uuid = ? AND to_uuid = ?)')
          .bind(me.uuid, uuid, uuid, me.uuid),
      ]);
      return json({ result: 'removed' });
    }

    // ---------- czat ----------
    async function areFriends(other) {
      const [x, y] = pair(me.uuid, other);
      return !!(await env.DB.prepare('SELECT 1 AS x FROM friendships WHERE a = ? AND b = ?').bind(x, y).first());
    }

    if (path === '/chat/send') {
      const other = String(body.uuid || '').toLowerCase();
      const text = String(body.text || '').trim().slice(0, 500);
      if (!text) return json({ error: 'empty' }, 400);
      if (!(await areFriends(other))) return json({ error: 'not_friends' }, 403);
      const lastMsg = await env.DB.prepare('SELECT MAX(ts) AS t FROM messages WHERE from_uuid = ? AND ts > ?')
        .bind(me.uuid, now - 3000).first();
      if (lastMsg && lastMsg.t) return json({ error: 'slow_down', wait: 3000 - (now - lastMsg.t) }, 429);
      const res = await env.DB.prepare('INSERT INTO messages (from_uuid, to_uuid, text, ts) VALUES (?, ?, ?, ?)')
        .bind(me.uuid, other, text, now).run();
      if (Math.random() < 0.02) {
        await env.DB.prepare('DELETE FROM messages WHERE ts < ?').bind(now - 30 * 24 * 3600 * 1000).run();
      }
      return json({ result: 'sent', id: res.meta.last_row_id });
    }

    // wyslij zrzut ekranu (PNG w base64) znajomemu
    if (path === '/chat/send_image') {
      const other = String(body.uuid || '').toLowerCase();
      const data = String(body.data || '');
      if (data.length < 100 || data.length > 1400000 || !/^[A-Za-z0-9+/=]+$/.test(data)) return json({ error: 'bad_image' }, 400);
      if (!(await areFriends(other))) return json({ error: 'not_friends' }, 403);
      const recent = await env.DB.prepare('SELECT COUNT(*) AS c FROM images WHERE owner = ? AND ts > ?')
        .bind(me.uuid, now - 60000).first();
      if (recent.c >= 5) return json({ error: 'slow_down' }, 429);
      const img = await env.DB.prepare('INSERT INTO images (owner, data, ts) VALUES (?, ?, ?)').bind(me.uuid, data, now).run();
      const imageId = img.meta.last_row_id;
      const res = await env.DB.prepare('INSERT INTO messages (from_uuid, to_uuid, text, image, ts) VALUES (?, ?, ?, ?, ?)')
        .bind(me.uuid, other, '', imageId, now).run();
      if (Math.random() < 0.05) {
        await env.DB.prepare('DELETE FROM images WHERE ts < ?').bind(now - 7 * 24 * 3600 * 1000).run();
      }
      return json({ result: 'sent', id: res.meta.last_row_id });
    }

    // pobierz zrzut (tylko nadawca i odbiorca wiadomosci z tym obrazem)
    if (path === '/chat/image') {
      const id = Number(body.id) || 0;
      const row = await env.DB.prepare(
        'SELECT i.data FROM images i JOIN messages m ON m.image = i.id WHERE i.id = ? AND (m.from_uuid = ? OR m.to_uuid = ?)')
        .bind(id, me.uuid, me.uuid).first();
      if (!row) return json({ error: 'not_found' }, 404);
      return json({ data: row.data });
    }

    // historia z jednym znajomym (ostatnie 100) albo tylko nowe (after = id ostatniej znanej); oznacza jako przeczytane
    if (path === '/chat/history') {
      const other = String(body.uuid || '').toLowerCase();
      if (!(await areFriends(other))) return json({ error: 'not_friends' }, 403);
      const after = Number(body.after) > 0 ? Number(body.after) : 0;
      const rows = await env.DB.prepare(
        'SELECT id, from_uuid, text, image, ts FROM messages WHERE ((from_uuid = ? AND to_uuid = ?) OR (from_uuid = ? AND to_uuid = ?)) '
        + 'AND id > ? ORDER BY id DESC LIMIT 100').bind(me.uuid, other, other, me.uuid, after).all();
      await env.DB.prepare(
        'INSERT INTO chat_read (uuid, friend, last_id) VALUES (?, ?, COALESCE((SELECT MAX(id) FROM messages WHERE from_uuid = ? AND to_uuid = ?), 0)) '
        + 'ON CONFLICT(uuid, friend) DO UPDATE SET last_id = excluded.last_id')
        .bind(me.uuid, other, other, me.uuid).run();
      const messages = rows.results.reverse().map((r) => ({ id: r.id, mine: r.from_uuid === me.uuid, text: r.text, image: r.image, ts: r.ts }));
      return json({ messages });
    }

    return json({ error: 'not found' }, 404);
  },
};
