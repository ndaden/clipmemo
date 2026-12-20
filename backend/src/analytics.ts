import fs from "node:fs";
import path from "node:path";
import { DatabaseSync } from "node:sqlite";

export type AnalysisMode = "text" | "multimodal";
export type AnalysisStatus = "success" | "error";

export interface RecordAnalysisInput {
  clientId?: string | null;
  mode: AnalysisMode;
  language?: string | null;
  category?: string | null;
  status: AnalysisStatus;
  appVersion?: string | null;
}

export interface CategoryStat {
  category: string;
  count: number;
}

export interface DailyStat {
  day: string;
  total: number;
  success: number;
  errors: number;
}

export interface UserStat {
  clientId: string;
  firstSeenAt: string;
  lastSeenAt: string;
  appVersion: string | null;
  lastLanguage: string | null;
  totalRequests: number;
  totalSuccess: number;
  totalErrors: number;
  topCategory: string | null;
}

export interface RecentEvent {
  id: number;
  clientId: string;
  createdAt: string;
  mode: string;
  language: string | null;
  category: string | null;
  status: string;
  appVersion: string | null;
}

export interface AdminStatsResponse {
  generatedAt: string;
  windowDays: number;
  overview: {
    totalUsers: number;
    activeUsers7d: number;
    activeUsers30d: number;
    totalAnalyses: number;
    totalSuccess: number;
    totalErrors: number;
    successRate: number;
    legacyRequests: number;
  };
  categories: CategoryStat[];
  modes: { mode: string; count: number }[];
  languages: { language: string; count: number }[];
  daily: DailyStat[];
  users: UserStat[];
  recentEvents: RecentEvent[];
}

export const LEGACY_CLIENT_ID = "legacy-anonymous";

const ALLOWED_CATEGORIES = new Set([
  "RECIPE",
  "TUTORIAL",
  "WORKOUT",
  "TIPS_INFO",
  "TRAVEL",
  "PRODUCT",
  "GENERAL",
]);

const CLIENT_ID_REGEX = /^[a-zA-Z0-9_-]{4,64}$/;
const VERSION_REGEX = /^[a-zA-Z0-9._+-]{1,32}$/;

let db: DatabaseSync | null = null;

export function sanitizeClientId(raw: unknown): string {
  if (typeof raw !== "string") return LEGACY_CLIENT_ID;
  const trimmed = raw.trim();
  if (!CLIENT_ID_REGEX.test(trimmed)) return LEGACY_CLIENT_ID;
  return trimmed;
}

export function sanitizeAppVersion(raw: unknown): string | null {
  if (typeof raw !== "string") return null;
  const trimmed = raw.trim();
  if (!VERSION_REGEX.test(trimmed)) return null;
  return trimmed;
}

export function sanitizeLanguage(raw: unknown): string | null {
  if (typeof raw !== "string") return null;
  const trimmed = raw.trim().toLowerCase().slice(0, 10);
  if (!trimmed) return null;
  if (trimmed.startsWith("fr")) return "fr";
  if (trimmed.startsWith("en")) return "en";
  return trimmed.replace(/[^a-z-]/g, "") || null;
}

export function sanitizeCategory(raw: unknown): string | null {
  if (typeof raw !== "string") return null;
  const upper = raw.trim().toUpperCase();
  return ALLOWED_CATEGORIES.has(upper) ? upper : "GENERAL";
}

export const FREE_RECIPE_QUOTA = 5;

const DEVICE_HASH_REGEX = /^[a-f0-9]{16,128}$/i;

export function sanitizeDeviceHash(raw: unknown): string | null {
  if (typeof raw !== "string") return null;
  const trimmed = raw.trim().toLowerCase();
  return DEVICE_HASH_REGEX.test(trimmed) ? trimmed : null;
}

export function getDeviceQuotaUsed(rawHash: unknown): number {
  if (!db) return 0;
  const deviceHash = sanitizeDeviceHash(rawHash);
  if (!deviceHash) return 0;
  const row = db
    .prepare("SELECT used_count AS count FROM device_quotas WHERE device_hash = ?")
    .get(deviceHash) as { count: number } | undefined;
  return Number(row?.count ?? 0);
}

export function incrementDeviceQuota(rawHash: unknown): number {
  if (!db) return 0;
  const deviceHash = sanitizeDeviceHash(rawHash);
  if (!deviceHash) return 0;
  const now = new Date().toISOString();
  db.prepare(`
    INSERT INTO device_quotas (device_hash, used_count, updated_at)
    VALUES (?, 1, ?)
    ON CONFLICT(device_hash) DO UPDATE SET
      used_count = used_count + 1,
      updated_at = excluded.updated_at
  `).run(deviceHash, now);
  return getDeviceQuotaUsed(deviceHash);
}

export function initAnalyticsDb(dbPath: string): DatabaseSync {
  const dir = path.dirname(dbPath);
  fs.mkdirSync(dir, { recursive: true });

  const database = new DatabaseSync(dbPath);
  database.exec("PRAGMA journal_mode = WAL;");
  database.exec("PRAGMA synchronous = NORMAL;");
  database.exec("PRAGMA busy_timeout = 5000;");

  database.exec(`
    CREATE TABLE IF NOT EXISTS users (
      client_id TEXT PRIMARY KEY,
      first_seen_at TEXT NOT NULL,
      last_seen_at TEXT NOT NULL,
      app_version TEXT,
      last_language TEXT,
      total_requests INTEGER NOT NULL DEFAULT 0,
      total_success INTEGER NOT NULL DEFAULT 0,
      total_errors INTEGER NOT NULL DEFAULT 0
    );

    CREATE TABLE IF NOT EXISTS analysis_events (
      id INTEGER PRIMARY KEY AUTOINCREMENT,
      client_id TEXT NOT NULL,
      created_at TEXT NOT NULL,
      mode TEXT NOT NULL,
      language TEXT,
      category TEXT,
      status TEXT NOT NULL,
      app_version TEXT
    );

    CREATE TABLE IF NOT EXISTS device_quotas (
      device_hash TEXT PRIMARY KEY,
      used_count INTEGER NOT NULL DEFAULT 0,
      updated_at TEXT NOT NULL
    );

    CREATE INDEX IF NOT EXISTS idx_events_created_at ON analysis_events(created_at DESC);
    CREATE INDEX IF NOT EXISTS idx_events_client_id ON analysis_events(client_id);
    CREATE INDEX IF NOT EXISTS idx_events_category ON analysis_events(category);
  `);

  db = database;
  return database;
}

export function recordAnalysisEvent(input: RecordAnalysisInput): void {
  if (!db) return;

  const clientId = sanitizeClientId(input.clientId);
  const language = sanitizeLanguage(input.language);
  const category = input.status === "success" ? sanitizeCategory(input.category) : null;
  const appVersion = sanitizeAppVersion(input.appVersion);
  const now = new Date().toISOString();
  const isSuccess = input.status === "success" ? 1 : 0;
  const isError = input.status === "error" ? 1 : 0;

  try {
    db.prepare(`
      INSERT INTO users (
        client_id, first_seen_at, last_seen_at, app_version, last_language,
        total_requests, total_success, total_errors
      ) VALUES (?, ?, ?, ?, ?, 1, ?, ?)
      ON CONFLICT(client_id) DO UPDATE SET
        last_seen_at = excluded.last_seen_at,
        app_version = COALESCE(excluded.app_version, users.app_version),
        last_language = COALESCE(excluded.last_language, users.last_language),
        total_requests = users.total_requests + 1,
        total_success = users.total_success + excluded.total_success,
        total_errors = users.total_errors + excluded.total_errors
    `).run(clientId, now, now, appVersion, language, isSuccess, isError);

    db.prepare(`
      INSERT INTO analysis_events (
        client_id, created_at, mode, language, category, status, app_version
      ) VALUES (?, ?, ?, ?, ?, ?, ?)
    `).run(clientId, now, input.mode, language, category, input.status, appVersion);
  } catch (err) {
    // Analytics must never break user requests
    console.error("Failed to record analytics event:", err);
  }
}

export function getAdminStats(rawDays: number = 30): AdminStatsResponse {
  if (!db) {
    throw new Error("Analytics database is not initialized");
  }

  const windowDays = Math.min(Math.max(Math.floor(rawDays) || 30, 1), 365);
  const nowMs = Date.now();
  const sinceWindow = new Date(nowMs - windowDays * 24 * 60 * 60 * 1000).toISOString();
  const since7d = new Date(nowMs - 7 * 24 * 60 * 60 * 1000).toISOString();
  const since30d = new Date(nowMs - 30 * 24 * 60 * 60 * 1000).toISOString();

  const totalUsersRow = db
    .prepare("SELECT COUNT(*) AS count FROM users WHERE client_id != ?")
    .get(LEGACY_CLIENT_ID) as { count: number };

  const activeUsers7dRow = db
    .prepare("SELECT COUNT(*) AS count FROM users WHERE client_id != ? AND last_seen_at >= ?")
    .get(LEGACY_CLIENT_ID, since7d) as { count: number };

  const activeUsers30dRow = db
    .prepare("SELECT COUNT(*) AS count FROM users WHERE client_id != ? AND last_seen_at >= ?")
    .get(LEGACY_CLIENT_ID, since30d) as { count: number };

  const totalsRow = db
    .prepare(`
      SELECT
        COUNT(*) AS totalAnalyses,
        SUM(CASE WHEN status = 'success' THEN 1 ELSE 0 END) AS totalSuccess,
        SUM(CASE WHEN status = 'error' THEN 1 ELSE 0 END) AS totalErrors,
        SUM(CASE WHEN client_id = ? THEN 1 ELSE 0 END) AS legacyRequests
      FROM analysis_events
    `)
    .get(LEGACY_CLIENT_ID) as {
    totalAnalyses: number;
    totalSuccess: number | null;
    totalErrors: number | null;
    legacyRequests: number | null;
  };

  const totalAnalyses = Number(totalsRow?.totalAnalyses ?? 0);
  const totalSuccess = Number(totalsRow?.totalSuccess ?? 0);
  const totalErrors = Number(totalsRow?.totalErrors ?? 0);
  const legacyRequests = Number(totalsRow?.legacyRequests ?? 0);
  const successRate = totalAnalyses > 0 ? Math.round((totalSuccess / totalAnalyses) * 1000) / 10 : 0;

  const categories = db
    .prepare(`
      SELECT COALESCE(category, 'UNKNOWN') AS category, COUNT(*) AS count
      FROM analysis_events
      WHERE status = 'success' AND created_at >= ?
      GROUP BY COALESCE(category, 'UNKNOWN')
      ORDER BY count DESC
    `)
    .all(sinceWindow) as unknown as CategoryStat[];

  const modes = db
    .prepare(`
      SELECT mode, COUNT(*) AS count
      FROM analysis_events
      WHERE created_at >= ?
      GROUP BY mode
      ORDER BY count DESC
    `)
    .all(sinceWindow) as unknown as { mode: string; count: number }[];

  const languages = db
    .prepare(`
      SELECT COALESCE(language, 'unknown') AS language, COUNT(*) AS count
      FROM analysis_events
      WHERE created_at >= ?
      GROUP BY COALESCE(language, 'unknown')
      ORDER BY count DESC
    `)
    .all(sinceWindow) as unknown as { language: string; count: number }[];

  const daily = db
    .prepare(`
      SELECT
        substr(created_at, 1, 10) AS day,
        COUNT(*) AS total,
        SUM(CASE WHEN status = 'success' THEN 1 ELSE 0 END) AS success,
        SUM(CASE WHEN status = 'error' THEN 1 ELSE 0 END) AS errors
      FROM analysis_events
      WHERE created_at >= ?
      GROUP BY substr(created_at, 1, 10)
      ORDER BY day ASC
    `)
    .all(sinceWindow) as unknown as DailyStat[];

  const users = db
    .prepare(`
      SELECT
        u.client_id AS clientId,
        u.first_seen_at AS firstSeenAt,
        u.last_seen_at AS lastSeenAt,
        u.app_version AS appVersion,
        u.last_language AS lastLanguage,
        u.total_requests AS totalRequests,
        u.total_success AS totalSuccess,
        u.total_errors AS totalErrors,
        (
          SELECT e.category
          FROM analysis_events e
          WHERE e.client_id = u.client_id AND e.category IS NOT NULL
          GROUP BY e.category
          ORDER BY COUNT(*) DESC
          LIMIT 1
        ) AS topCategory
      FROM users u
      ORDER BY u.last_seen_at DESC
      LIMIT 200
    `)
    .all() as unknown as UserStat[];

  const recentEvents = db
    .prepare(`
      SELECT
        id,
        client_id AS clientId,
        created_at AS createdAt,
        mode,
        language,
        category,
        status,
        app_version AS appVersion
      FROM analysis_events
      ORDER BY id DESC
      LIMIT 50
    `)
    .all() as unknown as RecentEvent[];

  return {
    generatedAt: new Date().toISOString(),
    windowDays,
    overview: {
      totalUsers: Number(totalUsersRow?.count ?? 0),
      activeUsers7d: Number(activeUsers7dRow?.count ?? 0),
      activeUsers30d: Number(activeUsers30dRow?.count ?? 0),
      totalAnalyses,
      totalSuccess,
      totalErrors,
      successRate,
      legacyRequests,
    },
    categories,
    modes,
    languages,
    daily,
    users,
    recentEvents,
  };
}
