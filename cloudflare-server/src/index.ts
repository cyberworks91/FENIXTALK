export interface Env {
  DB: D1Database;
  ROOM_HUB: DurableObjectNamespace;
  MAX_VIDEO_BYTES: string;
  MAX_FILE_BYTES: string;
  PENDING_TTL_MS: string;
  ALLOWED_ORIGIN?: string;
}

interface AuthUser {
  phoneNormalized: string;
  phoneRaw: string;
  username: string;
  displayName: string;
  description: string;
  avatarKey: string;
  sessionVersion: number;
  isAppAdmin?: boolean;
  isBlocked?: boolean;
}

const DEFAULT_MAX_VIDEO_BYTES = 5 * 1024 * 1024; // 5 MB
const DEFAULT_MAX_FILE_BYTES = 15 * 1024 * 1024; // 15 MB
const DEFAULT_PENDING_TTL_MS = 3 * 24 * 60 * 60 * 1000; // 3 days
const MEDIA_CHUNK_RAW_BYTES = 700_000; // ~933 KB base64, safely under D1 row limits
const MEDIA_READ_PAGE_SIZE = 4;

function getMaxVideoBytes(env: Env): number {
  const n = Number(env.MAX_VIDEO_BYTES);
  return Number.isFinite(n) && n > 0 ? n : DEFAULT_MAX_VIDEO_BYTES;
}

function getMaxFileBytes(env: Env): number {
  const n = Number(env.MAX_FILE_BYTES);
  return Number.isFinite(n) && n > 0 ? n : DEFAULT_MAX_FILE_BYTES;
}

function getPendingTtlMs(env: Env): number {
  const n = Number(env.PENDING_TTL_MS);
  return Number.isFinite(n) && n > 0 ? n : DEFAULT_PENDING_TTL_MS;
}

function normalizePhone(raw: string): string {
  const cleaned = raw.trim().replace(/[^+0-9]/g, "");
  return cleaned.length > 0 ? cleaned : raw.trim();
}

function json(data: unknown, status = 200, request?: Request, env?: Env): Response {
  const headers: Record<string, string> = {
    "Content-Type": "application/json; charset=utf-8",
    "Cache-Control": "no-store",
    "X-Content-Type-Options": "nosniff",
  };
  const allowedOrigin = env?.ALLOWED_ORIGIN?.trim();
  const reqOrigin = request?.headers.get("Origin");
  if (allowedOrigin && reqOrigin === allowedOrigin) {
    headers["Access-Control-Allow-Origin"] = allowedOrigin;
    headers["Access-Control-Allow-Headers"] = "Authorization, Content-Type, X-Device-Id, X-Media-Name, X-Media-Mime, X-Tone-Name";
    headers["Access-Control-Allow-Methods"] = "GET, POST, PUT, DELETE, OPTIONS";
    headers["Vary"] = "Origin";
  }
  return new Response(JSON.stringify(data), { status, headers });
}

async function sha256Hex(value: string): Promise<string> {
  const bytes = new TextEncoder().encode(value);
  const digest = await crypto.subtle.digest("SHA-256", bytes);
  return Array.from(new Uint8Array(digest))
    .map((b) => b.toString(16).padStart(2, "0"))
    .join("");
}

function timingSafeEqualHex(a: string, b: string): boolean {
  if (a.length !== b.length) return false;
  let diff = 0;
  for (let i = 0; i < a.length; i++) {
    diff |= a.charCodeAt(i) ^ b.charCodeAt(i);
  }
  return diff === 0;
}

function generateOpaqueToken(): string {
  const bytes = new Uint8Array(32);
  crypto.getRandomValues(bytes);
  return Array.from(bytes)
    .map((b) => b.toString(16).padStart(2, "0"))
    .join("");
}

const PBKDF2_ITERATIONS = 100_000;
const REVOKED_TOKEN_TTL_MS = 30 * 24 * 60 * 60 * 1000; // 30 days
const USERNAME_REGEX = /^[a-z0-9._-]{3,32}$/;

function bytesToHex(bytes: Uint8Array): string {
  return Array.from(bytes)
    .map((b) => b.toString(16).padStart(2, "0"))
    .join("");
}

function hexToBytes(hex: string): Uint8Array | null {
  if (hex.length === 0 || hex.length % 2 !== 0) return null;
  const out = new Uint8Array(hex.length / 2);
  for (let i = 0; i < out.length; i++) {
    const byte = Number.parseInt(hex.slice(i * 2, i * 2 + 2), 16);
    if (Number.isNaN(byte)) return null;
    out[i] = byte;
  }
  return out;
}

function normalizeUsername(raw: string): string {
  return raw.trim().toLowerCase();
}

async function hashDeviceId(rawAndroidId: string): Promise<string> {
  return sha256Hex(`fenixtalk-device:${rawAndroidId.trim()}`);
}

async function hashPassword(password: string): Promise<string> {
  const salt = new Uint8Array(16);
  crypto.getRandomValues(salt);
  const keyMaterial = await crypto.subtle.importKey(
    "raw",
    new TextEncoder().encode(password),
    "PBKDF2",
    false,
    ["deriveBits"]
  );
  const derived = await crypto.subtle.deriveBits(
    {
      name: "PBKDF2",
      salt,
      iterations: PBKDF2_ITERATIONS,
      hash: "SHA-256",
    },
    keyMaterial,
    256
  );
  return `pbkdf2$${PBKDF2_ITERATIONS}$${bytesToHex(salt)}$${bytesToHex(new Uint8Array(derived))}`;
}

async function verifyPassword(password: string, stored: string): Promise<boolean> {
  const parts = stored.split("$");
  if (parts.length !== 4 || parts[0] !== "pbkdf2") return false;
  const iterations = Number(parts[1]);
  const salt = hexToBytes(parts[2]);
  const expectedHex = parts[3];
  if (!Number.isFinite(iterations) || iterations < 10_000 || !salt || expectedHex.length !== 64) {
    return false;
  }
  const keyMaterial = await crypto.subtle.importKey(
    "raw",
    new TextEncoder().encode(password),
    "PBKDF2",
    false,
    ["deriveBits"]
  );
  const derived = await crypto.subtle.deriveBits(
    {
      name: "PBKDF2",
      salt,
      iterations,
      hash: "SHA-256",
    },
    keyMaterial,
    256
  );
  return timingSafeEqualHex(bytesToHex(new Uint8Array(derived)), expectedHex);
}

interface AuthResult {
  user: AuthUser | null;
  code?: "SESSION_REPLACED" | "DEVICE_MISMATCH" | "UNAUTHORIZED";
  error?: string;
}

async function authenticateRequest(request: Request, env: Env): Promise<AuthResult> {
  const authHeader = request.headers.get("Authorization") ?? "";
  let token = "";
  let rawDeviceId = request.headers.get("X-Device-Id")?.trim() ?? "";
  if (authHeader.startsWith("Bearer ")) {
    token = authHeader.slice(7).trim();
  } else {
    // WebSocket fallback via query param
    const url = new URL(request.url);
    token = url.searchParams.get("token")?.trim() ?? "";
    if (!rawDeviceId) {
      rawDeviceId = url.searchParams.get("deviceId")?.trim() ?? "";
    }
  }
  if (token.length < 32) {
    return { user: null, code: "UNAUTHORIZED", error: "No autorizado. Inicia sesión." };
  }

  const tokenHash = await sha256Hex(token);
  await ensureFeatureSchema(env);
  const row = await env.DB.prepare(
    `SELECT phone_normalized, phone_raw, username, display_name, description, avatar_key,
            device_id_hash, token_hash, session_version, is_app_admin, is_blocked
     FROM users WHERE token_hash = ? LIMIT 1`
  )
    .bind(tokenHash)
    .first<{
      phone_normalized: string;
      phone_raw: string;
      username: string;
      display_name: string;
      description: string;
      avatar_key: string;
      device_id_hash: string | null;
      token_hash: string;
      session_version: number;
      is_app_admin: number;
      is_blocked: number;
    }>();

  if (!row || !timingSafeEqualHex(row.token_hash, tokenHash)) {
    const revoked = await env.DB.prepare(
      `SELECT reason FROM revoked_tokens WHERE token_hash = ? LIMIT 1`
    )
      .bind(tokenHash)
      .first<{ reason: string }>();

    if (revoked?.reason === "NEW_DEVICE") {
      return {
        user: null,
        code: "SESSION_REPLACED",
        error: "Se inició sesión en otro dispositivo. Se cerró tu sesión aquí.",
      };
    }
    return { user: null, code: "UNAUTHORIZED", error: "Sesión no válida. Inicia sesión de nuevo." };
  }

  if (row.is_blocked === 1) {
    return {
      user: null,
      code: "UNAUTHORIZED",
      error: "Tu cuenta ha sido bloqueada por un administrador.",
    };
  }

  if (row.device_id_hash && rawDeviceId.length >= 4) {
    const incomingDeviceHash = await hashDeviceId(rawDeviceId);
    if (!timingSafeEqualHex(row.device_id_hash, incomingDeviceHash)) {
      return {
        user: null,
        code: "SESSION_REPLACED",
        error: "Se inició sesión en otro dispositivo. Se cerró tu sesión aquí.",
      };
    }
  }

  return {
    user: {
      phoneNormalized: row.phone_normalized,
      phoneRaw: row.phone_raw,
      username: row.username,
      displayName: row.display_name,
      description: row.description,
      avatarKey: row.avatar_key,
      sessionVersion: row.session_version,
      isAppAdmin: row.is_app_admin === 1,
      isBlocked: row.is_blocked === 1,
    },
  };
}

async function notifyUserSessionReplaced(env: Env, phoneNormalized: string): Promise<void> {
  const channels = await env.DB.prepare(
    `SELECT channel_id FROM channel_members WHERE phone_normalized = ?`
  )
    .bind(phoneNormalized)
    .all<{ channel_id: string }>();

  for (const ch of channels.results ?? []) {
    await broadcastToRoom(env, ch.channel_id, {
      event: "session_replaced",
      phone: phoneNormalized,
    });
  }
}

async function isMemberOfChannel(
  env: Env,
  channelId: string,
  phoneNormalized: string
): Promise<{ isMember: boolean; isAdmin: boolean }> {
  const row = await env.DB.prepare(
    `SELECT is_admin FROM channel_members WHERE channel_id = ? AND phone_normalized = ? LIMIT 1`
  )
    .bind(channelId, phoneNormalized)
    .first<{ is_admin: number }>();
  if (!row) return { isMember: false, isAdmin: false };
  return { isMember: true, isAdmin: row.is_admin === 1 };
}

let mediaTablesReady = false;
let adminColumnReady = false;
let featureSchemaReady = false;

const MAX_TONE_BYTES = 3 * 1024 * 1024; // 3 MB limit for notification tones
const D1_STORAGE_QUOTA_BYTES = 5 * 1024 * 1024 * 1024; // 5 GB D1 limit reference

const DEFAULT_STICKER_PACKS = [
  {
    id: "pack-radio-tactico",
    name: "Radio Táctica",
    description: "Expresiones rápidas para canales y operativos de voz.",
    category: "Radio",
    previewEmoji: "📻",
    items: [
      { id: "rt-roger", emoji: "🫡", label: "Roger!" },
      { id: "rt-copy", emoji: "📡", label: "Copiado" },
      { id: "rt-over", emoji: "🎙️", label: "Cambio" },
      { id: "rt-alert", emoji: "🚨", label: "Alerta" },
      { id: "rt-route", emoji: "🛣️", label: "En ruta" },
      { id: "rt-base", emoji: "🏠", label: "En base" },
      { id: "rt-standby", emoji: "⏳", label: "Espera" },
      { id: "rt-ok", emoji: "✅", label: "Confirmado" },
    ],
  },
  {
    id: "pack-fenix-animo",
    name: "Fenix Ánimo",
    description: "Reacciones con energía para tus chats diarios.",
    category: "Reacciones",
    previewEmoji: "🔥",
    items: [
      { id: "fa-fire", emoji: "🔥", label: "Fuego" },
      { id: "fa-coffee", emoji: "☕", label: "Café" },
      { id: "fa-party", emoji: "🎉", label: "Genial" },
      { id: "fa-laugh", emoji: "😂", label: "Jajaja" },
      { id: "fa-heart", emoji: "❤️", label: "Gracias" },
      { id: "fa-clap", emoji: "👏", label: "Bravo" },
      { id: "fa-cool", emoji: "😎", label: "Listo" },
      { id: "fa-rocket", emoji: "🚀", label: "Vamos" },
    ],
  },
  {
    id: "pack-equipo-campo",
    name: "Equipo en Campo",
    description: "Íconos útiles para trabajo, clima y transporte.",
    category: "Trabajo",
    previewEmoji: "🚚",
    items: [
      { id: "ec-truck", emoji: "🚚", label: "Unidad" },
      { id: "ec-rain", emoji: "🌧️", label: "Lluvia" },
      { id: "ec-wrench", emoji: "🔧", label: "Soporte" },
      { id: "ec-pin", emoji: "📍", label: "Ubicación" },
      { id: "ec-battery", emoji: "🔋", label: "Batería" },
      { id: "ec-shield", emoji: "🛡️", label: "Seguro" },
      { id: "ec-clock", emoji: "⏰", label: "Puntual" },
      { id: "ec-night", emoji: "🌙", label: "Turno noche" },
    ],
  },
];

async function ensureAppAdminColumn(env: Env): Promise<void> {
  if (adminColumnReady) return;
  const info = await env.DB.prepare(`PRAGMA table_info(users)`).all<{ name: string }>();
  const hasCol = (info.results ?? []).some((col) => col.name === "is_app_admin");
  if (!hasCol) {
    await env.DB.prepare(
      `ALTER TABLE users ADD COLUMN is_app_admin INTEGER NOT NULL DEFAULT 0`
    ).run();
  }
  adminColumnReady = true;
}

async function ensureFeatureSchema(env: Env): Promise<void> {
  if (featureSchemaReady) return;
  await ensureAppAdminColumn(env);
  await ensureMediaTables(env);

  const userCols = await env.DB.prepare(`PRAGMA table_info(users)`).all<{ name: string }>();
  if (!(userCols.results ?? []).some((c) => c.name === "is_blocked")) {
    await env.DB.prepare(`ALTER TABLE users ADD COLUMN is_blocked INTEGER NOT NULL DEFAULT 0`).run();
  }

  const channelCols = await env.DB.prepare(`PRAGMA table_info(channels)`).all<{ name: string }>();
  const chNames = new Set((channelCols.results ?? []).map((c) => c.name));
  if (!chNames.has("is_blocked")) {
    await env.DB.prepare(`ALTER TABLE channels ADD COLUMN is_blocked INTEGER NOT NULL DEFAULT 0`).run();
  }
  if (!chNames.has("pin_hash")) {
    await env.DB.prepare(`ALTER TABLE channels ADD COLUMN pin_hash TEXT`).run();
  }

  await env.DB.batch([
    env.DB.prepare(
      `CREATE TABLE IF NOT EXISTS custom_tones (
         id TEXT PRIMARY KEY,
         name TEXT NOT NULL,
         file_name TEXT NOT NULL,
         mime_type TEXT NOT NULL,
         size_bytes INTEGER NOT NULL,
         total_chunks INTEGER NOT NULL,
         uploaded_by TEXT NOT NULL,
         created_at INTEGER NOT NULL
       )`
    ),
    env.DB.prepare(
      `CREATE TABLE IF NOT EXISTS custom_tone_chunks (
         tone_id TEXT NOT NULL,
         chunk_index INTEGER NOT NULL,
         chunk_data TEXT NOT NULL,
         PRIMARY KEY (tone_id, chunk_index),
         FOREIGN KEY (tone_id) REFERENCES custom_tones(id) ON DELETE CASCADE
       )`
    ),
    env.DB.prepare(
      `CREATE TABLE IF NOT EXISTS sticker_packs (
         id TEXT PRIMARY KEY,
         name TEXT NOT NULL,
         description TEXT NOT NULL,
         category TEXT NOT NULL,
         preview_emoji TEXT NOT NULL,
         items_json TEXT NOT NULL,
         created_at INTEGER NOT NULL
       )`
    ),
  ]);

  const now = Date.now();
  for (const pack of DEFAULT_STICKER_PACKS) {
    await env.DB.prepare(
      `INSERT OR IGNORE INTO sticker_packs (id, name, description, category, preview_emoji, items_json, created_at)
       VALUES (?, ?, ?, ?, ?, ?, ?)`
    )
      .bind(
        pack.id,
        pack.name,
        pack.description,
        pack.category,
        pack.previewEmoji,
        JSON.stringify(pack.items),
        now
      )
      .run();
  }

  featureSchemaReady = true;
}

async function requireAppAdmin(request: Request, env: Env): Promise<{ user: AuthUser | null; errorResponse?: Response }> {
  const caller = await authenticateRequest(request, env);
  if (!caller.user) {
    return { user: null, errorResponse: json({ error: caller.error ?? "No autorizado." }, 401, request, env) };
  }
  if (!caller.user.isAppAdmin) {
    return { user: null, errorResponse: json({ error: "Solo los administradores pueden realizar esta acción." }, 403, request, env) };
  }
  return { user: caller.user };
}

async function ensureMediaTables(env: Env): Promise<void> {
  if (mediaTablesReady) return;
  await env.DB.batch([
    env.DB.prepare(
      `CREATE TABLE IF NOT EXISTS ephemeral_media (
         media_key TEXT PRIMARY KEY,
         owner_phone TEXT NOT NULL,
         original_name TEXT NOT NULL,
         mime_type TEXT NOT NULL,
         size_bytes INTEGER NOT NULL,
         total_chunks INTEGER NOT NULL,
         created_at INTEGER NOT NULL,
         expires_at INTEGER NOT NULL
       )`
    ),
    env.DB.prepare(
      `CREATE INDEX IF NOT EXISTS idx_ephemeral_media_expires
         ON ephemeral_media(expires_at)`
    ),
    env.DB.prepare(
      `CREATE TABLE IF NOT EXISTS ephemeral_media_chunks (
         media_key TEXT NOT NULL,
         chunk_index INTEGER NOT NULL,
         chunk_data TEXT NOT NULL,
         PRIMARY KEY (media_key, chunk_index),
         FOREIGN KEY (media_key) REFERENCES ephemeral_media(media_key) ON DELETE CASCADE
       )`
    ),
  ]);
  mediaTablesReady = true;
}

function bytesToBase64(bytes: Uint8Array): string {
  const sliceSize = 0x8000;
  let binary = "";
  for (let i = 0; i < bytes.length; i += sliceSize) {
    const sub = bytes.subarray(i, Math.min(i + sliceSize, bytes.length));
    binary += String.fromCharCode(...sub);
  }
  return btoa(binary);
}

function base64ToBytes(base64: string): Uint8Array {
  const binary = atob(base64);
  const out = new Uint8Array(binary.length);
  for (let i = 0; i < binary.length; i++) {
    out[i] = binary.charCodeAt(i);
  }
  return out;
}

async function deleteEphemeralMedia(env: Env, mediaKey: string): Promise<void> {
  await ensureMediaTables(env);
  await env.DB.batch([
    env.DB.prepare(`DELETE FROM ephemeral_media_chunks WHERE media_key = ?`).bind(mediaKey),
    env.DB.prepare(`DELETE FROM ephemeral_media WHERE media_key = ?`).bind(mediaKey),
  ]);
}

async function purgeExpiredPending(env: Env): Promise<number> {
  await ensureMediaTables(env);
  const now = Date.now();
  const expired = await env.DB.prepare(
    `SELECT id, media_key FROM pending_messages WHERE expires_at <= ? LIMIT 200`
  )
    .bind(now)
    .all<{ id: string; media_key: string | null }>();

  let deletedCount = 0;
  for (const row of expired.results ?? []) {
    if (row.media_key) {
      await deleteEphemeralMedia(env, row.media_key);
    }
    await env.DB.prepare(`DELETE FROM pending_messages WHERE id = ?`).bind(row.id).run();
    deletedCount++;
  }

  // Also purge orphaned uploaded media whose TTL elapsed without being attached to a message
  const expiredMedia = await env.DB.prepare(
    `SELECT media_key FROM ephemeral_media WHERE expires_at <= ? LIMIT 200`
  )
    .bind(now)
    .all<{ media_key: string }>();

  for (const row of expiredMedia.results ?? []) {
    await deleteEphemeralMedia(env, row.media_key);
  }

  await env.DB.prepare(`DELETE FROM revoked_tokens WHERE expires_at <= ?`).bind(now).run();
  return deletedCount;
}

async function broadcastToRoom(env: Env, channelId: string, payload: unknown): Promise<void> {
  const stubId = env.ROOM_HUB.idFromName(channelId);
  const stub = env.ROOM_HUB.get(stubId);
  await stub.fetch("https://room-hub/broadcast", {
    method: "POST",
    headers: { "Content-Type": "application/json" },
    body: JSON.stringify(payload),
  });
}

export default {
  async fetch(request: Request, env: Env): Promise<Response> {
    const url = new URL(request.url);
    const path = url.pathname;
    const method = request.method.toUpperCase();

    if (method === "OPTIONS") {
      return json({ ok: true }, 204, request, env);
    }

    // Public health check
    if (path === "/health" && method === "GET") {
      return json(
        {
          ok: true,
          service: "fenixtalk-server",
          schemaVersion: 4,
          mediaStorage: "d1",
          maxVideoBytes: getMaxVideoBytes(env),
          maxFileBytes: getMaxFileBytes(env),
          pendingTtlDays: Math.round(getPendingTtlMs(env) / (24 * 60 * 60 * 1000)),
        },
        200,
        request,
        env
      );
    }

    // User registration bound to Android ID (prevents multi-accounts on the same device)
    if (path === "/api/auth/register" && method === "POST") {
      const body = (await request.json().catch(() => null)) as Record<string, unknown> | null;
      const username = normalizeUsername(String(body?.username ?? ""));
      const password = String(body?.password ?? "");
      const confirmPassword = String(body?.confirmPassword ?? "");
      const androidId = String(body?.androidId ?? "").trim();
      const phoneRaw = String(body?.phoneNumber ?? "").trim();
      const displayName = String(body?.displayName ?? "").trim().slice(0, 60) || username;
      const description = String(body?.description ?? "").trim().slice(0, 200);
      const avatarKey = String(body?.avatarKey ?? "person").trim().slice(0, 24);

      if (!USERNAME_REGEX.test(username)) {
        return json(
          { error: "El usuario debe tener entre 3 y 32 caracteres (letras, números, . _ -)." },
          400,
          request,
          env
        );
      }
      if (password.length < 6 || password.length > 128) {
        return json({ error: "La contraseña debe tener entre 6 y 128 caracteres." }, 400, request, env);
      }
      if (password !== confirmPassword) {
        return json({ error: "Las contraseñas no coinciden." }, 400, request, env);
      }
      const phoneDigits = phoneRaw.replace(/\D/g, "");
      if (phoneRaw.length > 0 && phoneDigits.length < 6) {
        return json({ error: "Número de teléfono inválido. Déjalo vacío o ingresa al menos 6 dígitos." }, 400, request, env);
      }
      const phoneNormalized = phoneRaw.length > 0 ? normalizePhone(phoneRaw) : `user:${username}`;
      if (androidId.length < 4 || androidId.length > 128) {
        return json({ error: "No se pudo verificar el identificador del dispositivo." }, 400, request, env);
      }

      const deviceIdHash = await hashDeviceId(androidId);

      const existingDevice = await env.DB.prepare(
        `SELECT username FROM users WHERE device_id_hash = ? LIMIT 1`
      )
        .bind(deviceIdHash)
        .first<{ username: string }>();
      if (existingDevice) {
        return json(
          {
            error: "Este dispositivo ya tiene una cuenta registrada. Inicia sesión con tu usuario y contraseña.",
            code: "DEVICE_ALREADY_REGISTERED",
          },
          409,
          request,
          env
        );
      }

      const existingUser = await env.DB.prepare(
        `SELECT username, phone_normalized FROM users WHERE username = ? OR phone_normalized = ? LIMIT 1`
      )
        .bind(username, phoneNormalized)
        .first<{ username: string; phone_normalized: string }>();
      if (existingUser) {
        const msg =
          existingUser.username === username
            ? "Ese nombre de usuario ya está en uso."
            : "Ese número de teléfono ya está registrado.";
        return json({ error: msg, code: "ACCOUNT_EXISTS" }, 409, request, env);
      }

      const passwordHash = await hashPassword(password);
      const rawToken = generateOpaqueToken();
      const tokenHash = await sha256Hex(rawToken);
      const now = Date.now();

      await env.DB.prepare(
        `INSERT INTO users (
           phone_normalized, phone_raw, username, password_hash, device_id_hash,
           display_name, description, avatar_key, token_hash, session_version, created_at, updated_at
         ) VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, 1, ?, ?)`
      )
        .bind(
          phoneNormalized,
          phoneRaw,
          username,
          passwordHash,
          deviceIdHash,
          displayName,
          description,
          avatarKey,
          tokenHash,
          now,
          now
        )
        .run();

      return json(
        {
          token: rawToken,
          user: { phoneNormalized, phoneRaw, username, displayName, description, avatarKey, sessionVersion: 1 },
          maxVideoBytes: getMaxVideoBytes(env),
          pendingTtlDays: Math.round(getPendingTtlMs(env) / (24 * 60 * 60 * 1000)),
        },
        201,
        request,
        env
      );
    }

    // Login: updates bound Android ID and invalidates previous device's active session immediately
    if (path === "/api/auth/login" && method === "POST") {
      const body = (await request.json().catch(() => null)) as Record<string, unknown> | null;
      const username = normalizeUsername(String(body?.username ?? ""));
      const password = String(body?.password ?? "");
      const androidId = String(body?.androidId ?? "").trim();

      if (!username || !password || androidId.length < 4 || androidId.length > 128) {
        return json({ error: "Completa usuario y contraseña." }, 400, request, env);
      }

      await ensureFeatureSchema(env);
      const row = await env.DB.prepare(
        `SELECT phone_normalized, phone_raw, username, password_hash, device_id_hash,
                display_name, description, avatar_key, token_hash, session_version, is_blocked
         FROM users WHERE username = ? LIMIT 1`
      )
        .bind(username)
        .first<{
          phone_normalized: string;
          phone_raw: string;
          username: string;
          password_hash: string;
          device_id_hash: string | null;
          display_name: string;
          description: string;
          avatar_key: string;
          token_hash: string;
          session_version: number;
          is_blocked: number;
        }>();

      if (!row || !(await verifyPassword(password, row.password_hash))) {
        return json({ error: "Usuario o contraseña incorrectos." }, 401, request, env);
      }
      if (row.is_blocked === 1) {
        return json({ error: "Tu cuenta está bloqueada por un administrador." }, 403, request, env);
      }

      const newDeviceHash = await hashDeviceId(androidId);
      const replacedOtherDevice =
        Boolean(row.device_id_hash) && !timingSafeEqualHex(row.device_id_hash ?? "", newDeviceHash);

      const rawToken = generateOpaqueToken();
      const newTokenHash = await sha256Hex(rawToken);
      const now = Date.now();
      const nextSessionVersion = (row.session_version ?? 1) + 1;

      if (replacedOtherDevice && row.token_hash) {
        await env.DB.prepare(
          `INSERT OR REPLACE INTO revoked_tokens (token_hash, reason, revoked_at, expires_at)
           VALUES (?, 'NEW_DEVICE', ?, ?)`
        )
          .bind(row.token_hash, now, now + REVOKED_TOKEN_TTL_MS)
          .run();
      }

      await env.DB.prepare(
        `UPDATE users
         SET device_id_hash = ?, token_hash = ?, session_version = ?, updated_at = ?
         WHERE phone_normalized = ?`
      )
        .bind(newDeviceHash, newTokenHash, nextSessionVersion, now, row.phone_normalized)
        .run();

      if (replacedOtherDevice) {
        await notifyUserSessionReplaced(env, row.phone_normalized);
      }

      return json(
        {
          token: rawToken,
          replacedOtherDevice,
          user: {
            phoneNormalized: row.phone_normalized,
            phoneRaw: row.phone_raw,
            username: row.username,
            displayName: row.display_name,
            description: row.description,
            avatarKey: row.avatar_key,
            sessionVersion: nextSessionVersion,
          },
          maxVideoBytes: getMaxVideoBytes(env),
          pendingTtlDays: Math.round(getPendingTtlMs(env) / (24 * 60 * 60 * 1000)),
        },
        200,
        request,
        env
      );
    }

    // Public admin bootstrap status (reveals only whether at least 1 server admin exists)
    if (path === "/api/admin/status" && method === "GET") {
      await ensureAppAdminColumn(env);
      const countRow = await env.DB.prepare(
        `SELECT COUNT(*) AS total FROM users WHERE is_app_admin = 1`
      ).first<{ total: number }>();
      return json(
        { ok: true, hasServerAdmins: (countRow?.total ?? 0) > 0 },
        200,
        request,
        env
      );
    }

    // Dedicated Administrator login (only users with is_app_admin = 1)
    if (path === "/api/admin/login" && method === "POST") {
      await ensureAppAdminColumn(env);
      const body = (await request.json().catch(() => null)) as Record<string, unknown> | null;
      const username = normalizeUsername(String(body?.username ?? ""));
      const password = String(body?.password ?? "");

      if (!username || !password) {
        return json({ error: "Completa usuario y contraseña de administrador." }, 400, request, env);
      }

      await ensureFeatureSchema(env);
      const row = await env.DB.prepare(
        `SELECT phone_normalized, phone_raw, username, password_hash,
                display_name, description, avatar_key, session_version, is_app_admin, is_blocked
         FROM users WHERE username = ? LIMIT 1`
      )
        .bind(username)
        .first<{
          phone_normalized: string;
          phone_raw: string;
          username: string;
          password_hash: string;
          display_name: string;
          description: string;
          avatar_key: string;
          session_version: number;
          is_app_admin: number;
          is_blocked: number;
        }>();

      if (!row || !(await verifyPassword(password, row.password_hash))) {
        return json({ error: "Credenciales de administrador incorrectas." }, 401, request, env);
      }
      if (row.is_blocked === 1) {
        return json({ error: "Esta cuenta de administrador está bloqueada." }, 403, request, env);
      }
      if (row.is_app_admin !== 1) {
        return json(
          { error: "Esta cuenta no tiene permisos de administrador." },
          403,
          request,
          env
        );
      }

      const rawToken = generateOpaqueToken();
      const newTokenHash = await sha256Hex(rawToken);
      const now = Date.now();
      const nextSessionVersion = (row.session_version ?? 1) + 1;

      await env.DB.prepare(
        `UPDATE users SET token_hash = ?, session_version = ?, updated_at = ?
         WHERE phone_normalized = ?`
      )
        .bind(newTokenHash, nextSessionVersion, now, row.phone_normalized)
        .run();

      return json(
        {
          token: rawToken,
          admin: {
            username: row.username,
            displayName: row.display_name,
            phoneRaw: row.phone_raw,
          },
          hasServerAdmins: true,
        },
        200,
        request,
        env
      );
    }

    // Register a new server-side Admin:
    // - Allowed once without Bearer token ONLY when 0 admins exist in D1 (initial bootstrap).
    // - Strictly requires an authenticated server admin token once >= 1 admin exists.
    if (path === "/api/admin/register-admin" && method === "POST") {
      await ensureAppAdminColumn(env);
      const countRow = await env.DB.prepare(
        `SELECT COUNT(*) AS total FROM users WHERE is_app_admin = 1`
      ).first<{ total: number }>();
      const existingAdminCount = countRow?.total ?? 0;

      if (existingAdminCount > 0) {
        const caller = await authenticateRequest(request, env);
        if (!caller.user) {
          return json(
            { error: "Se requiere sesión de administrador para crear otro administrador." },
            401,
            request,
            env
          );
        }
        if (!caller.user.isAppAdmin) {
          return json(
            { error: "Solo los administradores registrados pueden crear nuevos administradores." },
            403,
            request,
            env
          );
        }
      }

      const body = (await request.json().catch(() => null)) as Record<string, unknown> | null;
      const username = normalizeUsername(String(body?.username ?? ""));
      const password = String(body?.password ?? "");
      const confirmPassword = String(body?.confirmPassword ?? "");
      const displayName = String(body?.displayName ?? "").trim().slice(0, 60) || username;
      const phoneRaw = String(body?.phoneNumber ?? "").trim();
      const phoneDigits = phoneRaw.replace(/\D/g, "");

      if (!USERNAME_REGEX.test(username)) {
        return json(
          { error: "El usuario debe tener entre 3 y 32 caracteres (letras, números, . _ -)." },
          400,
          request,
          env
        );
      }
      if (password.length < 6 || password.length > 128) {
        return json({ error: "La contraseña debe tener entre 6 y 128 caracteres." }, 400, request, env);
      }
      if (password !== confirmPassword) {
        return json({ error: "Las contraseñas no coinciden." }, 400, request, env);
      }
      if (phoneRaw.length > 0 && phoneDigits.length < 6) {
        return json({ error: "Número de teléfono inválido." }, 400, request, env);
      }

      const phoneNormalized = phoneRaw.length > 0 ? normalizePhone(phoneRaw) : `admin:${username}`;
      const existing = await env.DB.prepare(
        `SELECT username FROM users WHERE username = ? OR phone_normalized = ? LIMIT 1`
      )
        .bind(username, phoneNormalized)
        .first<{ username: string }>();

      if (existing) {
        return json(
          { error: "Ese usuario o número ya está registrado en el servidor." },
          409,
          request,
          env
        );
      }

      const passwordHash = await hashPassword(password);
      const rawToken = generateOpaqueToken();
      const tokenHash = await sha256Hex(rawToken);
      const now = Date.now();

      await env.DB.prepare(
        `INSERT INTO users (
           phone_normalized, phone_raw, username, password_hash, device_id_hash,
           display_name, description, avatar_key, token_hash, session_version, is_app_admin, created_at, updated_at
         ) VALUES (?, ?, ?, ?, NULL, ?, 'Administrador FenixTalk', 'shield', ?, 1, 1, ?, ?)`
      )
        .bind(
          phoneNormalized,
          phoneRaw,
          username,
          passwordHash,
          displayName,
          tokenHash,
          now,
          now
        )
        .run();

      return json(
        {
          ok: true,
          bootstrappedFirstAdmin: existingAdminCount === 0,
          token: existingAdminCount === 0 ? rawToken : undefined,
          admin: { username, displayName, phoneRaw, createdAt: now },
        },
        201,
        request,
        env
      );
    }

    // List registered server admins (strictly requires authenticated is_app_admin = 1)
    if (path === "/api/admin/list" && method === "GET") {
      const caller = await authenticateRequest(request, env);
      if (!caller.user) {
        return json({ error: "No autorizado." }, 401, request, env);
      }
      if (!caller.user.isAppAdmin) {
        return json({ error: "Solo los administradores pueden consultar esta lista." }, 403, request, env);
      }
      const rows = await env.DB.prepare(
        `SELECT username, display_name AS displayName, phone_raw AS phoneRaw, created_at AS createdAt
         FROM users WHERE is_app_admin = 1 ORDER BY created_at ASC`
      ).all();
      return json({ ok: true, admins: rows.results ?? [] }, 200, request, env);
    }

    // Public catalog endpoints for client apps (server tones & downloadable sticker packs)
    if (path === "/api/tones" && method === "GET") {
      await ensureFeatureSchema(env);
      const rows = await env.DB.prepare(
        `SELECT id, name, file_name AS fileName, mime_type AS mimeType, size_bytes AS sizeBytes,
                uploaded_by AS uploadedBy, created_at AS createdAt
         FROM custom_tones ORDER BY created_at DESC`
      ).all();
      return json({ ok: true, tones: rows.results ?? [] }, 200, request, env);
    }

    const toneAudioMatch = path.match(/^\/api\/tones\/([^/]+)\/audio$/);
    if (toneAudioMatch && method === "GET") {
      await ensureFeatureSchema(env);
      const toneId = decodeURIComponent(toneAudioMatch[1]);
      const meta = await env.DB.prepare(
        `SELECT file_name, mime_type, size_bytes, total_chunks FROM custom_tones WHERE id = ? LIMIT 1`
      )
        .bind(toneId)
        .first<{ file_name: string; mime_type: string; size_bytes: number; total_chunks: number }>();
      if (!meta) return json({ error: "Tono no encontrado." }, 404, request, env);

      const parts: Uint8Array[] = [];
      let totalLen = 0;
      for (let start = 0; start < meta.total_chunks; start += MEDIA_READ_PAGE_SIZE) {
        const end = start + MEDIA_READ_PAGE_SIZE;
        const page = await env.DB.prepare(
          `SELECT chunk_data FROM custom_tone_chunks
           WHERE tone_id = ? AND chunk_index >= ? AND chunk_index < ?
           ORDER BY chunk_index ASC`
        )
          .bind(toneId, start, end)
          .all<{ chunk_data: string }>();
        for (const r of page.results ?? []) {
          const decoded = base64ToBytes(r.chunk_data);
          parts.push(decoded);
          totalLen += decoded.length;
        }
      }
      const merged = new Uint8Array(totalLen);
      let offset = 0;
      for (const p of parts) {
        merged.set(p, offset);
        offset += p.length;
      }
      return new Response(merged, {
        status: 200,
        headers: {
          "Content-Type": meta.mime_type || "audio/mpeg",
          "Content-Length": String(merged.length),
          "Content-Disposition": `attachment; filename="${meta.file_name.replace(/"/g, "")}"`,
          "Cache-Control": "public, max-age=86400",
          "X-Content-Type-Options": "nosniff",
        },
      });
    }

    if (path === "/api/sticker-packs" && method === "GET") {
      await ensureFeatureSchema(env);
      const rows = await env.DB.prepare(
        `SELECT id, name, description, category, preview_emoji AS previewEmoji, items_json AS itemsJson, created_at AS createdAt
         FROM sticker_packs ORDER BY created_at ASC`
      ).all<{
        id: string;
        name: string;
        description: string;
        category: string;
        previewEmoji: string;
        itemsJson: string;
        createdAt: number;
      }>();
      const packs = (rows.results ?? []).map((r) => ({
        id: r.id,
        name: r.name,
        description: r.description,
        category: r.category,
        previewEmoji: r.previewEmoji,
        items: (() => {
          try {
            return JSON.parse(r.itemsJson);
          } catch {
            return [];
          }
        })(),
        createdAt: r.createdAt,
      }));
      return json({ ok: true, packs }, 200, request, env);
    }

    // Admin overview: storage metrics & DB status
    if (path === "/api/admin/overview" && method === "GET") {
      const check = await requireAppAdmin(request, env);
      if (check.errorResponse) return check.errorResponse;
      await ensureFeatureSchema(env);

      const [
        usersCount,
        blockedUsersCount,
        adminsCount,
        channelsCount,
        blockedChannelsCount,
        pendingCount,
        mediaAgg,
        tonesAgg,
        packsCount,
      ] = await Promise.all([
        env.DB.prepare(`SELECT COUNT(*) AS c FROM users`).first<{ c: number }>(),
        env.DB.prepare(`SELECT COUNT(*) AS c FROM users WHERE is_blocked = 1`).first<{ c: number }>(),
        env.DB.prepare(`SELECT COUNT(*) AS c FROM users WHERE is_app_admin = 1`).first<{ c: number }>(),
        env.DB.prepare(`SELECT COUNT(*) AS c FROM channels`).first<{ c: number }>(),
        env.DB.prepare(`SELECT COUNT(*) AS c FROM channels WHERE is_blocked = 1`).first<{ c: number }>(),
        env.DB.prepare(`SELECT COUNT(*) AS c FROM pending_messages`).first<{ c: number }>(),
        env.DB.prepare(`SELECT COUNT(*) AS c, COALESCE(SUM(size_bytes), 0) AS bytes, COALESCE(SUM(total_chunks), 0) AS chunks FROM ephemeral_media`).first<{ c: number; bytes: number; chunks: number }>(),
        env.DB.prepare(`SELECT COUNT(*) AS c, COALESCE(SUM(size_bytes), 0) AS bytes, COALESCE(SUM(total_chunks), 0) AS chunks FROM custom_tones`).first<{ c: number; bytes: number; chunks: number }>(),
        env.DB.prepare(`SELECT COUNT(*) AS c FROM sticker_packs`).first<{ c: number }>(),
      ]);

      const mediaBytes = Number(mediaAgg?.bytes ?? 0);
      const toneBytes = Number(tonesAgg?.bytes ?? 0);
      const estimatedUsedBytes = mediaBytes + toneBytes + ((usersCount?.c ?? 0) * 1024) + ((channelsCount?.c ?? 0) * 512) + ((pendingCount?.c ?? 0) * 512);

      return json(
        {
          ok: true,
          dbStatus: "online",
          schemaVersion: 4,
          mediaStorage: "d1",
          serverTime: Date.now(),
          storage: {
            quotaBytes: D1_STORAGE_QUOTA_BYTES,
            usedBytes: estimatedUsedBytes,
            mediaBytes,
            mediaCount: Number(mediaAgg?.c ?? 0),
            mediaChunks: Number(mediaAgg?.chunks ?? 0),
            toneBytes,
            toneCount: Number(tonesAgg?.c ?? 0),
            toneChunks: Number(tonesAgg?.chunks ?? 0),
          },
          counts: {
            users: Number(usersCount?.c ?? 0),
            blockedUsers: Number(blockedUsersCount?.c ?? 0),
            admins: Number(adminsCount?.c ?? 0),
            channels: Number(channelsCount?.c ?? 0),
            blockedChannels: Number(blockedChannelsCount?.c ?? 0),
            pendingMessages: Number(pendingCount?.c ?? 0),
            tones: Number(tonesAgg?.c ?? 0),
            stickerPacks: Number(packsCount?.c ?? 0),
          },
        },
        200,
        request,
        env
      );
    }

    // Admin Users CRUD
    if (path === "/api/admin/users" && method === "GET") {
      const check = await requireAppAdmin(request, env);
      if (check.errorResponse) return check.errorResponse;
      await ensureFeatureSchema(env);
      const rows = await env.DB.prepare(
        `SELECT phone_normalized AS phoneNormalized, phone_raw AS phoneRaw, username,
                display_name AS displayName, description, avatar_key AS avatarKey,
                is_app_admin AS isAppAdmin, is_blocked AS isBlocked,
                created_at AS createdAt, updated_at AS updatedAt
         FROM users ORDER BY created_at DESC`
      ).all();
      const users = (rows.results ?? []).map((u: Record<string, unknown>) => ({
        phoneNormalized: String(u.phoneNormalized ?? ""),
        phoneRaw: String(u.phoneRaw ?? ""),
        username: String(u.username ?? ""),
        displayName: String(u.displayName ?? ""),
        description: String(u.description ?? ""),
        avatarKey: String(u.avatarKey ?? "person"),
        isAppAdmin: Number(u.isAppAdmin ?? 0) === 1,
        isBlocked: Number(u.isBlocked ?? 0) === 1,
        createdAt: Number(u.createdAt ?? 0),
        updatedAt: Number(u.updatedAt ?? 0),
      }));
      return json({ ok: true, users }, 200, request, env);
    }

    if (path === "/api/admin/users" && method === "POST") {
      const check = await requireAppAdmin(request, env);
      if (check.errorResponse) return check.errorResponse;
      await ensureFeatureSchema(env);

      const body = (await request.json().catch(() => null)) as Record<string, unknown> | null;
      const username = normalizeUsername(String(body?.username ?? ""));
      const password = String(body?.password ?? "");
      const displayName = String(body?.displayName ?? "").trim().slice(0, 60) || username;
      const description = String(body?.description ?? "").trim().slice(0, 200);
      const phoneRaw = String(body?.phoneNumber ?? "").trim();
      const isAppAdmin = body?.isAppAdmin ? 1 : 0;

      if (!USERNAME_REGEX.test(username)) {
        return json({ error: "Usuario inválido (3-32 caracteres: a-z, 0-9, . _ -)." }, 400, request, env);
      }
      if (password.length < 6 || password.length > 128) {
        return json({ error: "La contraseña debe tener entre 6 y 128 caracteres." }, 400, request, env);
      }
      const phoneDigits = phoneRaw.replace(/\D/g, "");
      if (phoneRaw.length > 0 && phoneDigits.length < 6) {
        return json({ error: "Número de teléfono inválido." }, 400, request, env);
      }

      const phoneNormalized = phoneRaw.length > 0 ? normalizePhone(phoneRaw) : `user:${username}`;
      const existing = await env.DB.prepare(
        `SELECT username FROM users WHERE username = ? OR phone_normalized = ? LIMIT 1`
      )
        .bind(username, phoneNormalized)
        .first();
      if (existing) {
        return json({ error: "Ese usuario o teléfono ya está registrado." }, 409, request, env);
      }

      const passwordHash = await hashPassword(password);
      const tokenHash = await sha256Hex(generateOpaqueToken());
      const now = Date.now();
      await env.DB.prepare(
        `INSERT INTO users (
           phone_normalized, phone_raw, username, password_hash, device_id_hash,
           display_name, description, avatar_key, token_hash, session_version,
           is_app_admin, is_blocked, created_at, updated_at
         ) VALUES (?, ?, ?, ?, NULL, ?, ?, ?, ?, 1, ?, 0, ?, ?)`
      )
        .bind(
          phoneNormalized,
          phoneRaw,
          username,
          passwordHash,
          displayName,
          description,
          isAppAdmin === 1 ? "shield" : "person",
          tokenHash,
          isAppAdmin,
          now,
          now
        )
        .run();

      return json({ ok: true, username }, 201, request, env);
    }

    const adminUserMatch = path.match(/^\/api\/admin\/users\/([^/]+)$/);
    if (adminUserMatch && method === "PUT") {
      const check = await requireAppAdmin(request, env);
      if (check.errorResponse || !check.user) return check.errorResponse!;
      await ensureFeatureSchema(env);

      const targetUsername = normalizeUsername(decodeURIComponent(adminUserMatch[1]));
      const existing = await env.DB.prepare(
        `SELECT phone_normalized, phone_raw, username, display_name, description,
                is_app_admin, is_blocked, token_hash
         FROM users WHERE username = ? LIMIT 1`
      )
        .bind(targetUsername)
        .first<{
          phone_normalized: string;
          phone_raw: string;
          username: string;
          display_name: string;
          description: string;
          is_app_admin: number;
          is_blocked: number;
          token_hash: string;
        }>();
      if (!existing) return json({ error: "Usuario no encontrado." }, 404, request, env);

      const body = (await request.json().catch(() => null)) as Record<string, unknown> | null;
      const displayName = body?.displayName !== undefined
        ? String(body.displayName).trim().slice(0, 60) || existing.display_name
        : existing.display_name;
      const description = body?.description !== undefined
        ? String(body.description).trim().slice(0, 200)
        : existing.description;
      const phoneRaw = body?.phoneNumber !== undefined
        ? String(body.phoneNumber).trim()
        : existing.phone_raw;
      const isAppAdmin = body?.isAppAdmin !== undefined
        ? (body.isAppAdmin ? 1 : 0)
        : existing.is_app_admin;
      const isBlocked = body?.isBlocked !== undefined
        ? (body.isBlocked ? 1 : 0)
        : existing.is_blocked;
      const newPassword = body?.password !== undefined ? String(body.password) : "";

      if (targetUsername === check.user.username && isBlocked === 1) {
        return json({ error: "No puedes bloquear tu propia cuenta de administrador." }, 400, request, env);
      }
      if (newPassword.length > 0 && (newPassword.length < 6 || newPassword.length > 128)) {
        return json({ error: "La nueva contraseña debe tener entre 6 y 128 caracteres." }, 400, request, env);
      }
      const now = Date.now();
      let nextTokenHash = existing.token_hash;
      const shouldRevoke = newPassword.length > 0 || (isBlocked === 1 && existing.is_blocked === 0);
      if (shouldRevoke) {
        nextTokenHash = await sha256Hex(generateOpaqueToken());
      }

      if (newPassword.length > 0) {
        const passwordHash = await hashPassword(newPassword);
        await env.DB.prepare(
          `UPDATE users
           SET display_name = ?, description = ?, phone_raw = ?, password_hash = ?,
               is_app_admin = ?, is_blocked = ?, token_hash = ?, updated_at = ?
           WHERE username = ?`
        )
          .bind(displayName, description, phoneRaw, passwordHash, isAppAdmin, isBlocked, nextTokenHash, now, targetUsername)
          .run();
      } else {
        await env.DB.prepare(
          `UPDATE users
           SET display_name = ?, description = ?, phone_raw = ?,
               is_app_admin = ?, is_blocked = ?, token_hash = ?, updated_at = ?
           WHERE username = ?`
        )
          .bind(displayName, description, phoneRaw, isAppAdmin, isBlocked, nextTokenHash, now, targetUsername)
          .run();
      }

      return json({ ok: true, username: targetUsername }, 200, request, env);
    }

    if (adminUserMatch && method === "DELETE") {
      const check = await requireAppAdmin(request, env);
      if (check.errorResponse || !check.user) return check.errorResponse!;
      await ensureFeatureSchema(env);

      const targetUsername = normalizeUsername(decodeURIComponent(adminUserMatch[1]));
      if (targetUsername === check.user.username) {
        return json({ error: "No puedes eliminar tu propia cuenta mientras estás conectado." }, 400, request, env);
      }
      const existing = await env.DB.prepare(
        `SELECT phone_normalized, is_app_admin FROM users WHERE username = ? LIMIT 1`
      )
        .bind(targetUsername)
        .first<{ phone_normalized: string; is_app_admin: number }>();
      if (!existing) return json({ error: "Usuario no encontrado." }, 404, request, env);

      await env.DB.batch([
        env.DB.prepare(`DELETE FROM channel_members WHERE phone_normalized = ?`).bind(existing.phone_normalized),
        env.DB.prepare(`DELETE FROM pending_deliveries WHERE recipient_phone = ?`).bind(existing.phone_normalized),
        env.DB.prepare(`DELETE FROM users WHERE username = ?`).bind(targetUsername),
      ]);
      return json({ ok: true, deleted: targetUsername }, 200, request, env);
    }

    // Admin Channels CRUD
    if (path === "/api/admin/channels" && method === "GET") {
      const check = await requireAppAdmin(request, env);
      if (check.errorResponse) return check.errorResponse;
      await ensureFeatureSchema(env);

      const rows = await env.DB.prepare(
        `SELECT c.id, c.code, c.name, c.description, c.icon_key AS iconKey,
                c.is_private AS isPrivate, c.is_direct AS isDirect,
                c.is_blocked AS isBlocked,
                CASE WHEN c.pin_hash IS NOT NULL AND c.pin_hash != '' THEN 1 ELSE 0 END AS hasPin,
                c.created_by AS createdBy, c.created_at AS createdAt,
                (SELECT COUNT(*) FROM channel_members cm WHERE cm.channel_id = c.id) AS memberCount
         FROM channels c
         ORDER BY c.created_at DESC`
      ).all();
      const channels = (rows.results ?? []).map((c: Record<string, unknown>) => ({
        id: String(c.id ?? ""),
        code: String(c.code ?? ""),
        name: String(c.name ?? ""),
        description: String(c.description ?? ""),
        iconKey: String(c.iconKey ?? "public"),
        isPrivate: Number(c.isPrivate ?? 0) === 1,
        isDirect: Number(c.isDirect ?? 0) === 1,
        isBlocked: Number(c.isBlocked ?? 0) === 1,
        hasPin: Number(c.hasPin ?? 0) === 1,
        createdBy: String(c.createdBy ?? ""),
        createdAt: Number(c.createdAt ?? 0),
        memberCount: Number(c.memberCount ?? 0),
      }));
      return json({ ok: true, channels }, 200, request, env);
    }

    const adminChannelMatch = path.match(/^\/api\/admin\/channels\/([^/]+)$/);
    if (adminChannelMatch && method === "PUT") {
      const check = await requireAppAdmin(request, env);
      if (check.errorResponse) return check.errorResponse;
      await ensureFeatureSchema(env);

      const channelId = decodeURIComponent(adminChannelMatch[1]);
      const existing = await env.DB.prepare(
        `SELECT id, name, description, is_private, is_blocked, pin_hash FROM channels WHERE id = ? LIMIT 1`
      )
        .bind(channelId)
        .first<{
          id: string;
          name: string;
          description: string;
          is_private: number;
          is_blocked: number;
          pin_hash: string | null;
        }>();
      if (!existing) return json({ error: "Canal no encontrado." }, 404, request, env);

      const body = (await request.json().catch(() => null)) as Record<string, unknown> | null;
      const name = body?.name !== undefined ? String(body.name).trim().slice(0, 80) || existing.name : existing.name;
      const description = body?.description !== undefined ? String(body.description).trim().slice(0, 240) : existing.description;
      const isPrivate = body?.isPrivate !== undefined ? (body.isPrivate ? 1 : 0) : existing.is_private;
      const isBlocked = body?.isBlocked !== undefined ? (body.isBlocked ? 1 : 0) : existing.is_blocked;

      let nextPinHash = existing.pin_hash;
      if (isPrivate === 0) {
        nextPinHash = null;
      } else if (body?.pinCode !== undefined) {
        const rawPin = String(body.pinCode).trim();
        if (rawPin.length === 0) {
          nextPinHash = null;
        } else if (rawPin.length < 4 || rawPin.length > 64) {
          return json({ error: "La contraseña/PIN del canal debe tener entre 4 y 64 caracteres." }, 400, request, env);
        } else {
          nextPinHash = await hashPassword(rawPin);
        }
      }

      await env.DB.prepare(
        `UPDATE channels
         SET name = ?, description = ?, is_private = ?, is_blocked = ?, pin_hash = ?
         WHERE id = ?`
      )
        .bind(name, description, isPrivate, isBlocked, nextPinHash, channelId)
        .run();

      return json({ ok: true, id: channelId }, 200, request, env);
    }

    if (adminChannelMatch && method === "DELETE") {
      const check = await requireAppAdmin(request, env);
      if (check.errorResponse) return check.errorResponse;
      await ensureFeatureSchema(env);

      const channelId = decodeURIComponent(adminChannelMatch[1]);
      await env.DB.batch([
        env.DB.prepare(`DELETE FROM channel_members WHERE channel_id = ?`).bind(channelId),
        env.DB.prepare(`DELETE FROM pending_messages WHERE channel_id = ?`).bind(channelId),
        env.DB.prepare(`DELETE FROM channels WHERE id = ?`).bind(channelId),
      ]);
      return json({ ok: true, deleted: channelId }, 200, request, env);
    }

    // Admin Tones upload & delete (chunked in D1, zero R2)
    if (path === "/api/admin/tones" && method === "POST") {
      const check = await requireAppAdmin(request, env);
      if (check.errorResponse || !check.user) return check.errorResponse!;
      await ensureFeatureSchema(env);

      const toneName = (request.headers.get("X-Tone-Name") || "").trim().slice(0, 60);
      const rawFileName = (request.headers.get("X-Media-Name") || "tono.mp3").replace(/[^A-Za-z0-9._ -]/g, "_").slice(0, 100);
      const mimeType = (request.headers.get("X-Media-Mime") || request.headers.get("Content-Type") || "audio/mpeg").toLowerCase();
      if (!toneName) {
        return json({ error: "Escribe un nombre para el tono." }, 400, request, env);
      }
      if (!mimeType.startsWith("audio/")) {
        return json({ error: "Solo se permiten archivos de audio para tonos." }, 400, request, env);
      }

      const declaredLength = Number(request.headers.get("Content-Length") || "0");
      if (declaredLength > MAX_TONE_BYTES) {
        return json({ error: "El tono supera el límite de 3 MB." }, 413, request, env);
      }

      const rawBytes = new Uint8Array(await request.arrayBuffer());
      if (rawBytes.length === 0) {
        return json({ error: "El archivo de audio está vacío." }, 400, request, env);
      }
      if (rawBytes.length > MAX_TONE_BYTES) {
        return json({ error: "El tono supera el límite de 3 MB." }, 413, request, env);
      }

      const toneId = `tone_${crypto.randomUUID()}`;
      const totalChunks = Math.ceil(rawBytes.length / MEDIA_CHUNK_RAW_BYTES);
      const now = Date.now();

      await env.DB.prepare(
        `INSERT INTO custom_tones (id, name, file_name, mime_type, size_bytes, total_chunks, uploaded_by, created_at)
         VALUES (?, ?, ?, ?, ?, ?, ?, ?)`
      )
        .bind(toneId, toneName, rawFileName, mimeType, rawBytes.length, totalChunks, check.user.username, now)
        .run();

      for (let i = 0; i < totalChunks; i++) {
        const start = i * MEDIA_CHUNK_RAW_BYTES;
        const end = Math.min(start + MEDIA_CHUNK_RAW_BYTES, rawBytes.length);
        const chunkBase64 = bytesToBase64(rawBytes.subarray(start, end));
        await env.DB.prepare(
          `INSERT INTO custom_tone_chunks (tone_id, chunk_index, chunk_data) VALUES (?, ?, ?)`
        )
          .bind(toneId, i, chunkBase64)
          .run();
      }

      return json(
        {
          ok: true,
          tone: { id: toneId, name: toneName, fileName: rawFileName, mimeType, sizeBytes: rawBytes.length, uploadedBy: check.user.username, createdAt: now },
        },
        201,
        request,
        env
      );
    }

    const adminToneDeleteMatch = path.match(/^\/api\/admin\/tones\/([^/]+)$/);
    if (adminToneDeleteMatch && method === "DELETE") {
      const check = await requireAppAdmin(request, env);
      if (check.errorResponse) return check.errorResponse;
      await ensureFeatureSchema(env);

      const toneId = decodeURIComponent(adminToneDeleteMatch[1]);
      await env.DB.batch([
        env.DB.prepare(`DELETE FROM custom_tone_chunks WHERE tone_id = ?`).bind(toneId),
        env.DB.prepare(`DELETE FROM custom_tones WHERE id = ?`).bind(toneId),
      ]);
      return json({ ok: true, deleted: toneId }, 200, request, env);
    }

    // All routes below require valid Bearer token matching this device's Android ID
    const authResult = await authenticateRequest(request, env);
    if (!authResult.user) {
      return json(
        { error: authResult.error ?? "No autorizado.", code: authResult.code ?? "UNAUTHORIZED" },
        401,
        request,
        env
      );
    }
    const authUser = authResult.user;

    if (path === "/api/auth/session" && method === "GET") {
      return json({ ok: true, user: authUser }, 200, request, env);
    }

    if (path === "/api/auth/logout" && method === "POST") {
      const authHeader = request.headers.get("Authorization") ?? "";
      const token = authHeader.startsWith("Bearer ") ? authHeader.slice(7).trim() : "";
      if (token.length >= 32) {
        const tokenHash = await sha256Hex(token);
        const now = Date.now();
        await env.DB.prepare(
          `INSERT OR REPLACE INTO revoked_tokens (token_hash, reason, revoked_at, expires_at)
           VALUES (?, 'LOGOUT', ?, ?)`
        )
          .bind(tokenHash, now, now + REVOKED_TOKEN_TTL_MS)
          .run();
      }
      const nextTokenHash = await sha256Hex(generateOpaqueToken());
      await env.DB.prepare(
        `UPDATE users SET token_hash = ?, updated_at = ? WHERE phone_normalized = ?`
      )
        .bind(nextTokenHash, Date.now(), authUser.phoneNormalized)
        .run();
      return json({ ok: true }, 200, request, env);
    }

    // WebSocket upgrade for live voice & instant notifications (works identically in Chat and Radio)
    const wsMatch = path.match(/^\/ws\/channel\/([^/]+)$/);
    if (wsMatch && method === "GET") {
      const channelId = decodeURIComponent(wsMatch[1]);
      const membership = await isMemberOfChannel(env, channelId, authUser.phoneNormalized);
      if (!membership.isMember) {
        return json({ error: "No perteneces a este canal." }, 403, request, env);
      }
      const stubId = env.ROOM_HUB.idFromName(channelId);
      const stub = env.ROOM_HUB.get(stubId);
      const hubUrl = new URL("https://room-hub/connect");
      hubUrl.searchParams.set("phone", authUser.phoneNormalized);
      hubUrl.searchParams.set("name", authUser.displayName);
      return stub.fetch(hubUrl.toString(), request);
    }

    // Profile endpoints
    if (path === "/api/users/me" && method === "GET") {
      return json({ user: authUser }, 200, request, env);
    }

    if (path === "/api/users/me" && method === "PUT") {
      const body = (await request.json().catch(() => null)) as Record<string, unknown> | null;
      const displayName = String(body?.displayName ?? authUser.displayName).trim().slice(0, 60);
      const description = String(body?.description ?? authUser.description).trim().slice(0, 200);
      const avatarKey = String(body?.avatarKey ?? authUser.avatarKey).trim().slice(0, 24);
      await env.DB.prepare(
        `UPDATE users SET display_name = ?, description = ?, avatar_key = ?, updated_at = ?
         WHERE phone_normalized = ?`
      )
        .bind(displayName, description, avatarKey, Date.now(), authUser.phoneNormalized)
        .run();
      return json(
        { user: { ...authUser, displayName, description, avatarKey } },
        200,
        request,
        env
      );
    }

    const userLookupMatch = path.match(/^\/api\/users\/([^/]+)$/);
    if (userLookupMatch && method === "GET") {
      const rawParam = decodeURIComponent(userLookupMatch[1]).trim();
      const lookupPhone = normalizePhone(rawParam);
      if (lookupPhone.startsWith("user:") || lookupPhone.replace(/\D/g, "").length < 6) {
        return json({ error: "Usuario no encontrado." }, 404, request, env);
      }
      const row = await env.DB.prepare(
        `SELECT phone_normalized, phone_raw, username, display_name, description, avatar_key
         FROM users WHERE phone_normalized = ? LIMIT 1`
      )
        .bind(lookupPhone)
        .first<{
          phone_normalized: string;
          phone_raw: string;
          username: string;
          display_name: string;
          description: string;
          avatar_key: string;
        }>();
      if (!row) return json({ error: "Usuario no encontrado." }, 404, request, env);
      return json(
        {
          user: {
            phoneNormalized: row.phone_normalized,
            phoneRaw: row.phone_raw,
            username: row.username,
            displayName: row.display_name,
            description: row.description,
            avatarKey: row.avatar_key,
          },
        },
        200,
        request,
        env
      );
    }

    // Channel creation & sync
    if (path === "/api/channels" && method === "POST") {
      const body = (await request.json().catch(() => null)) as Record<string, unknown> | null;
      const channelId = String(body?.id ?? crypto.randomUUID()).trim().slice(0, 80);
      const code = String(body?.code ?? "CH-01").trim().slice(0, 24);
      const name = String(body?.name ?? "").trim().slice(0, 80);
      const description = String(body?.description ?? "").trim().slice(0, 240);
      const iconKey = String(body?.iconKey ?? "public").trim().slice(0, 24);
      const isPrivate = body?.isPrivate ? 1 : 0;
      const isDirect = body?.isDirect ? 1 : 0;
      const memberPhones = Array.isArray(body?.memberPhones)
        ? body.memberPhones.map((p) => normalizePhone(String(p))).filter((p) => p.length >= 6)
        : [];

      if (!name) return json({ error: "El nombre del canal es obligatorio." }, 400, request, env);

      const now = Date.now();
      await env.DB.prepare(
        `INSERT INTO channels (id, code, name, description, icon_key, is_private, is_direct, created_by, created_at)
         VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?)
         ON CONFLICT(id) DO UPDATE SET
           name = excluded.name,
           description = excluded.description,
           icon_key = excluded.icon_key`
      )
        .bind(channelId, code, name, description, iconKey, isPrivate, isDirect, authUser.phoneNormalized, now)
        .run();

      await env.DB.prepare(
        `INSERT OR IGNORE INTO channel_members (channel_id, phone_normalized, is_admin, joined_at)
         VALUES (?, ?, 1, ?)`
      )
        .bind(channelId, authUser.phoneNormalized, now)
        .run();

      for (const memberPhone of memberPhones) {
        if (memberPhone === authUser.phoneNormalized) continue;
        await env.DB.prepare(
          `INSERT OR IGNORE INTO channel_members (channel_id, phone_normalized, is_admin, joined_at)
           VALUES (?, ?, 0, ?)`
        )
          .bind(channelId, memberPhone, now)
          .run();
      }

      return json({ channelId, ok: true }, 201, request, env);
    }

    if (path === "/api/channels/mine" && method === "GET") {
      const channels = await env.DB.prepare(
        `SELECT c.id, c.code, c.name, c.description, c.icon_key, c.is_private, c.is_direct, cm.is_admin
         FROM channels c
         INNER JOIN channel_members cm ON cm.channel_id = c.id
         WHERE cm.phone_normalized = ?
         ORDER BY c.created_at DESC`
      )
        .bind(authUser.phoneNormalized)
        .all();
      return json({ channels: channels.results ?? [] }, 200, request, env);
    }

    const addMemberMatch = path.match(/^\/api\/channels\/([^/]+)\/members$/);
    if (addMemberMatch && method === "POST") {
      const channelId = decodeURIComponent(addMemberMatch[1]);
      const membership = await isMemberOfChannel(env, channelId, authUser.phoneNormalized);
      if (!membership.isAdmin) {
        return json({ error: "Solo administradores pueden añadir miembros." }, 403, request, env);
      }
      const body = (await request.json().catch(() => null)) as Record<string, unknown> | null;
      const memberPhone = normalizePhone(String(body?.phoneNumber ?? ""));
      const isAdmin = body?.isAdmin ? 1 : 0;
      if (memberPhone.replace(/\D/g, "").length < 6) {
        return json({ error: "Número inválido." }, 400, request, env);
      }
      await env.DB.prepare(
        `INSERT INTO channel_members (channel_id, phone_normalized, is_admin, joined_at)
         VALUES (?, ?, ?, ?)
         ON CONFLICT(channel_id, phone_normalized) DO UPDATE SET is_admin = excluded.is_admin`
      )
        .bind(channelId, memberPhone, isAdmin, Date.now())
        .run();
      return json({ ok: true }, 200, request, env);
    }

    const removeMemberMatch = path.match(/^\/api\/channels\/([^/]+)\/members\/([^/]+)$/);
    if (removeMemberMatch && method === "DELETE") {
      const channelId = decodeURIComponent(removeMemberMatch[1]);
      const targetPhone = normalizePhone(decodeURIComponent(removeMemberMatch[2]));
      const membership = await isMemberOfChannel(env, channelId, authUser.phoneNormalized);
      if (!membership.isAdmin && targetPhone !== authUser.phoneNormalized) {
        return json({ error: "No tienes permiso para eliminar este usuario." }, 403, request, env);
      }
      await env.DB.prepare(
        `DELETE FROM channel_members WHERE channel_id = ? AND phone_normalized = ?`
      )
        .bind(channelId, targetPhone)
        .run();
      return json({ ok: true }, 200, request, env);
    }

    // Ephemeral media upload to D1 in safe base64 chunks (videos strictly <= 5 MB, no R2 needed)
    if (path === "/api/media/upload" && method === "POST") {
      const mimeType = (request.headers.get("X-Media-Mime") || request.headers.get("Content-Type") || "application/octet-stream").toLowerCase();
      const rawFileName = (request.headers.get("X-Media-Name") || "archivo").slice(0, 120);
      const declaredLength = Number(request.headers.get("Content-Length") || "0");
      const maxVideo = getMaxVideoBytes(env);
      const maxFile = getMaxFileBytes(env);

      if (mimeType.startsWith("video/") && declaredLength > maxVideo) {
        return json({ error: "Los videos no pueden superar los 5 MB." }, 413, request, env);
      }
      if (declaredLength > maxFile) {
        return json({ error: "El archivo supera el tamaño máximo permitido." }, 413, request, env);
      }

      const buffer = await request.arrayBuffer();
      if (buffer.byteLength === 0) {
        return json({ error: "Archivo vacío." }, 400, request, env);
      }
      if (mimeType.startsWith("video/") && buffer.byteLength > maxVideo) {
        return json({ error: "Los videos no pueden superar los 5 MB." }, 413, request, env);
      }
      if (buffer.byteLength > maxFile) {
        return json({ error: "El archivo supera el tamaño máximo permitido." }, 413, request, env);
      }

      await ensureMediaTables(env);
      const bytes = new Uint8Array(buffer);
      const totalChunks = Math.ceil(bytes.byteLength / MEDIA_CHUNK_RAW_BYTES);
      const mediaKey = `ephemeral/${crypto.randomUUID()}`;
      const now = Date.now();
      const expiresAt = now + getPendingTtlMs(env);

      const statements: D1PreparedStatement[] = [
        env.DB.prepare(
          `INSERT INTO ephemeral_media (
             media_key, owner_phone, original_name, mime_type, size_bytes, total_chunks, created_at, expires_at
           ) VALUES (?, ?, ?, ?, ?, ?, ?, ?)`
        ).bind(
          mediaKey,
          authUser.phoneNormalized,
          rawFileName,
          mimeType,
          bytes.byteLength,
          totalChunks,
          now,
          expiresAt
        ),
      ];

      for (let idx = 0; idx < totalChunks; idx++) {
        const start = idx * MEDIA_CHUNK_RAW_BYTES;
        const end = Math.min(start + MEDIA_CHUNK_RAW_BYTES, bytes.byteLength);
        const chunkBase64 = bytesToBase64(bytes.subarray(start, end));
        statements.push(
          env.DB.prepare(
            `INSERT INTO ephemeral_media_chunks (media_key, chunk_index, chunk_data)
             VALUES (?, ?, ?)`
          ).bind(mediaKey, idx, chunkBase64)
        );
      }

      await env.DB.batch(statements);

      return json(
        { mediaKey, sizeBytes: bytes.byteLength, mimeType, fileName: rawFileName, expiresAt },
        201,
        request,
        env
      );
    }

    // Authenticated streaming download for ephemeral media referenced by a pending message
    const mediaMatch = path.match(/^\/api\/media\/(ephemeral\/[A-Za-z0-9-]+)$/);
    if (mediaMatch && method === "GET") {
      await ensureMediaTables(env);
      const mediaKey = mediaMatch[1];
      const allowed = await env.DB.prepare(
        `SELECT pm.id FROM pending_messages pm
         INNER JOIN channel_members cm ON cm.channel_id = pm.channel_id
         WHERE pm.media_key = ? AND cm.phone_normalized = ?
         LIMIT 1`
      )
        .bind(mediaKey, authUser.phoneNormalized)
        .first<{ id: string }>();

      if (!allowed) {
        return json({ error: "Archivo no disponible o ya entregado." }, 404, request, env);
      }
      const meta = await env.DB.prepare(
        `SELECT mime_type, size_bytes, total_chunks FROM ephemeral_media
         WHERE media_key = ? AND expires_at > ? LIMIT 1`
      )
        .bind(mediaKey, Date.now())
        .first<{ mime_type: string; size_bytes: number; total_chunks: number }>();

      if (!meta || meta.total_chunks <= 0) {
        return json({ error: "Archivo eliminado o expirado." }, 404, request, env);
      }

      const stream = new ReadableStream<Uint8Array>({
        async start(controller) {
          try {
            for (let startIdx = 0; startIdx < meta.total_chunks; startIdx += MEDIA_READ_PAGE_SIZE) {
              const page = await env.DB.prepare(
                `SELECT chunk_data FROM ephemeral_media_chunks
                 WHERE media_key = ? AND chunk_index >= ? AND chunk_index < ?
                 ORDER BY chunk_index ASC`
              )
                .bind(mediaKey, startIdx, startIdx + MEDIA_READ_PAGE_SIZE)
                .all<{ chunk_data: string }>();

              const rows = page.results ?? [];
              if (rows.length === 0) {
                throw new Error("Fragmento de archivo no encontrado");
              }
              for (const row of rows) {
                controller.enqueue(base64ToBytes(row.chunk_data));
              }
            }
            controller.close();
          } catch (err) {
            controller.error(err);
          }
        },
      });

      const headers = new Headers();
      headers.set("Content-Type", meta.mime_type || "application/octet-stream");
      headers.set("Content-Length", String(meta.size_bytes));
      headers.set("Cache-Control", "no-store");
      headers.set("X-Content-Type-Options", "nosniff");
      return new Response(stream, { status: 200, headers });
    }

    // Send ephemeral message (stored ONLY until every recipient acknowledges delivery or 3 days elapse)
    if (path === "/api/messages" && method === "POST") {
      const body = (await request.json().catch(() => null)) as Record<string, unknown> | null;
      const channelId = String(body?.channelId ?? "").trim();
      const msgType = String(body?.type ?? "TEXT").trim().toUpperCase();
      const textContent = String(body?.textContent ?? "").slice(0, 4000);
      const mediaKey = body?.mediaKey ? String(body.mediaKey).trim() : null;
      const mediaName = body?.mediaName ? String(body.mediaName).trim().slice(0, 120) : null;
      const mediaMime = body?.mediaMime ? String(body.mediaMime).trim().slice(0, 100) : null;
      const mediaSize = Number(body?.mediaSize ?? 0);
      const audioDurationMs = Number(body?.audioDurationMs ?? 0);

      if (!channelId) return json({ error: "channelId obligatorio." }, 400, request, env);
      const membership = await isMemberOfChannel(env, channelId, authUser.phoneNormalized);
      if (!membership.isMember) {
        return json({ error: "No perteneces a este canal." }, 403, request, env);
      }
      if (mediaMime?.toLowerCase().startsWith("video/") && mediaSize > getMaxVideoBytes(env)) {
        return json({ error: "Los videos no pueden superar los 5 MB." }, 413, request, env);
      }

      const recipients = await env.DB.prepare(
        `SELECT phone_normalized FROM channel_members
         WHERE channel_id = ? AND phone_normalized != ?`
      )
        .bind(channelId, authUser.phoneNormalized)
        .all<{ phone_normalized: string }>();

      const recipientPhones = (recipients.results ?? []).map((r) => r.phone_normalized);
      const now = Date.now();
      const expiresAt = now + getPendingTtlMs(env);
      const messageId = crypto.randomUUID();

      // If no other recipients exist yet, delete any uploaded temp media immediately
      if (recipientPhones.length === 0) {
        if (mediaKey) {
          await deleteEphemeralMedia(env, mediaKey);
        }
        return json({ id: messageId, deliveredImmediately: true, pendingRecipients: 0 }, 200, request, env);
      }

      await env.DB.prepare(
        `INSERT INTO pending_messages (
          id, channel_id, sender_phone, sender_name, msg_type, text_content,
          media_key, media_name, media_mime, media_size, audio_duration_ms, created_at, expires_at
        ) VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)`
      )
        .bind(
          messageId,
          channelId,
          authUser.phoneNormalized,
          authUser.displayName,
          msgType,
          textContent,
          mediaKey,
          mediaName,
          mediaMime,
          mediaSize,
          audioDurationMs,
          now,
          expiresAt
        )
        .run();

      const deliveryBatch = recipientPhones.map((phone) =>
        env.DB.prepare(
          `INSERT OR IGNORE INTO pending_deliveries (message_id, recipient_phone, created_at)
           VALUES (?, ?, ?)`
        ).bind(messageId, phone, now)
      );
      await env.DB.batch(deliveryBatch);

      // Push real-time notification to all online peers in this channel (Chat AND Radio modes)
      await broadcastToRoom(env, channelId, {
        event: "new_message",
        message: {
          id: messageId,
          channelId,
          senderPhone: authUser.phoneNormalized,
          senderName: authUser.displayName,
          type: msgType,
          textContent,
          mediaKey,
          mediaName,
          mediaMime,
          mediaSize,
          audioDurationMs,
          createdAt: now,
          expiresAt,
        },
      });

      if (msgType === "TOQUE") {
        await broadcastToRoom(env, channelId, {
          event: "toque",
          id: messageId,
          channelId,
          senderPhone: authUser.phoneNormalized,
          senderName: authUser.displayName,
          durationMs: 10000,
          createdAt: now,
        });
      }

      return json(
        { id: messageId, pendingRecipients: recipientPhones.length, expiresAt },
        201,
        request,
        env
      );
    }

    // Fetch pending undelivered messages for the current user
    if (path === "/api/messages/pending" && method === "GET") {
      await purgeExpiredPending(env);
      const pending = await env.DB.prepare(
        `SELECT pm.id, pm.channel_id AS channelId, pm.sender_phone AS senderPhone,
                pm.sender_name AS senderName, pm.msg_type AS type, pm.text_content AS textContent,
                pm.media_key AS mediaKey, pm.media_name AS mediaName, pm.media_mime AS mediaMime,
                pm.media_size AS mediaSize, pm.audio_duration_ms AS audioDurationMs,
                pm.created_at AS createdAt, pm.expires_at AS expiresAt
         FROM pending_deliveries pd
         INNER JOIN pending_messages pm ON pm.id = pd.message_id
         WHERE pd.recipient_phone = ? AND pm.expires_at > ?
         ORDER BY pm.created_at ASC`
      )
        .bind(authUser.phoneNormalized, Date.now())
        .all();

      return json({ messages: pending.results ?? [] }, 200, request, env);
    }

    // Delivery acknowledgement: delete message & D1 media IMMEDIATELY when all recipients have received it
    const ackMatch = path.match(/^\/api\/messages\/([^/]+)\/ack$/);
    if (ackMatch && method === "POST") {
      const messageId = decodeURIComponent(ackMatch[1]);
      await env.DB.prepare(
        `DELETE FROM pending_deliveries WHERE message_id = ? AND recipient_phone = ?`
      )
        .bind(messageId, authUser.phoneNormalized)
        .run();

      const remainingRow = await env.DB.prepare(
        `SELECT COUNT(*) AS remaining FROM pending_deliveries WHERE message_id = ?`
      )
        .bind(messageId)
        .first<{ remaining: number }>();

      const remaining = remainingRow?.remaining ?? 0;
      let purgedFromServer = false;

      if (remaining === 0) {
        const msgRow = await env.DB.prepare(
          `SELECT media_key FROM pending_messages WHERE id = ? LIMIT 1`
        )
          .bind(messageId)
          .first<{ media_key: string | null }>();

        if (msgRow?.media_key) {
          await deleteEphemeralMedia(env, msgRow.media_key);
        }
        await env.DB.prepare(`DELETE FROM pending_messages WHERE id = ?`).bind(messageId).run();
        purgedFromServer = true;
      }

      return json({ ok: true, remaining, purgedFromServer }, 200, request, env);
    }

    // Real-time ephemeral toque control signal: supports ONLY "toque_accepted" and "toque_cancel".
    // Declining ("No me interesa") is intentionally silent and never transmitted.
    if (path === "/api/toque/signal" && method === "POST") {
      const body = (await request.json().catch(() => null)) as Record<string, unknown> | null;
      const channelId = String(body?.channelId ?? "").trim();
      const toqueId = String(body?.id ?? "").trim().slice(0, 120);
      const event = String(body?.event ?? "").trim();

      if (!channelId || (event !== "toque_accepted" && event !== "toque_cancel")) {
        return json({ error: "Señal de toque inválida." }, 400, request, env);
      }
      const membership = await isMemberOfChannel(env, channelId, authUser.phoneNormalized);
      if (!membership.isMember) {
        return json({ error: "No perteneces a este canal." }, 403, request, env);
      }

      await broadcastToRoom(env, channelId, {
        event,
        id: toqueId,
        channelId,
        responderPhone: authUser.phoneNormalized,
        responderName: authUser.displayName,
        createdAt: Date.now(),
      });

      return json({ ok: true }, 200, request, env);
    }

    return json({ error: "Ruta no encontrada." }, 404, request, env);
  },

  // Hourly cron: remove any pending message & D1 media older than 3 days
  async scheduled(_controller: ScheduledController, env: Env, ctx: ExecutionContext): Promise<void> {
    ctx.waitUntil(purgeExpiredPending(env));
  },
};

/**
 * Durable Object holding live WebSockets for one channel.
 * Live voice audio and speaking events are relayed purely in memory
 * so nothing is written to disk and both Chat and Radio views stay in sync.
 */
export class RoomHub implements DurableObject {
  private sessions = new Map<WebSocket, { phone: string; name: string }>();

  constructor(private readonly state: DurableObjectState) {}

  async fetch(request: Request): Promise<Response> {
    const url = new URL(request.url);

    if (url.pathname === "/broadcast" && request.method === "POST") {
      const payload = await request.text();
      this.broadcast(payload);
      return new Response("ok", { status: 200 });
    }

    if (url.pathname === "/connect") {
      const upgradeHeader = request.headers.get("Upgrade");
      if (upgradeHeader !== "websocket") {
        return new Response("Se esperaba WebSocket", { status: 426 });
      }
      const phone = url.searchParams.get("phone") ?? "";
      const name = url.searchParams.get("name") ?? "";

      const pair = new WebSocketPair();
      const [client, server] = Object.values(pair);
      server.accept();

      this.sessions.set(server, { phone, name });

      server.addEventListener("message", (evt) => {
        // Relay live audio frames / speaking indicators in memory to all OTHER peers
        if (typeof evt.data === "string") {
          this.broadcast(evt.data, server);
        } else if (evt.data instanceof ArrayBuffer) {
          this.broadcastBinary(evt.data, server);
        }
      });

      const cleanup = () => {
        this.sessions.delete(server);
      };
      server.addEventListener("close", cleanup);
      server.addEventListener("error", cleanup);

      return new Response(null, { status: 101, webSocket: client });
    }

    return new Response("Not found", { status: 404 });
  }

  private broadcast(message: string, exclude?: WebSocket): void {
    for (const socket of this.sessions.keys()) {
      if (socket === exclude) continue;
      try {
        socket.send(message);
      } catch {
        this.sessions.delete(socket);
      }
    }
  }

  private broadcastBinary(frame: ArrayBuffer, exclude?: WebSocket): void {
    for (const socket of this.sessions.keys()) {
      if (socket === exclude) continue;
      try {
        socket.send(frame);
      } catch {
        this.sessions.delete(socket);
      }
    }
  }
}
