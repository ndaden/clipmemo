import crypto from "node:crypto";
import type { FastifyInstance, FastifyReply, FastifyRequest } from "fastify";
import { getAdminStats } from "./analytics.js";

function safeEqual(a: string, b: string): boolean {
  const bufA = Buffer.from(a, "utf8");
  const bufB = Buffer.from(b, "utf8");
  if (bufA.length !== bufB.length) {
    // Compare against dummy buffer to avoid leaking length timing trivially
    crypto.timingSafeEqual(bufA, bufA);
    return false;
  }
  return crypto.timingSafeEqual(bufA, bufB);
}

function isAuthorized(
  request: FastifyRequest,
  adminUser: string,
  adminToken: string
): boolean {
  const xAdminKey = request.headers["x-admin-key"];
  if (typeof xAdminKey === "string" && safeEqual(xAdminKey, adminToken)) {
    return true;
  }

  const authHeader = request.headers.authorization;
  if (!authHeader || typeof authHeader !== "string") {
    return false;
  }

  if (authHeader.startsWith("Bearer ")) {
    const token = authHeader.slice("Bearer ".length).trim();
    return safeEqual(token, adminToken);
  }

  if (authHeader.startsWith("Basic ")) {
    try {
      const decoded = Buffer.from(authHeader.slice("Basic ".length).trim(), "base64").toString("utf8");
      const sepIndex = decoded.indexOf(":");
      if (sepIndex === -1) return false;
      const user = decoded.slice(0, sepIndex);
      const pass = decoded.slice(sepIndex + 1);
      // Accept either (adminUser, adminToken) or empty user with adminToken
      const userOk = safeEqual(user, adminUser);
      const passOk = safeEqual(pass, adminToken);
      return userOk && passOk;
    } catch {
      return false;
    }
  }

  return false;
}

function requireAdminAuth(
  request: FastifyRequest,
  reply: FastifyReply,
  adminUser: string,
  adminToken: string
): boolean {
  if (!adminToken) {
    reply.code(503).send({
      error: "Admin interface is disabled: ADMIN_TOKEN is not configured.",
    });
    return false;
  }

  if (!isAuthorized(request, adminUser, adminToken)) {
    reply.header("WWW-Authenticate", 'Basic realm="ClipMemo Admin", charset="UTF-8"');
    reply.code(401).send({ error: "Unauthorized" });
    return false;
  }

  return true;
}

const ADMIN_DASHBOARD_HTML = `<!DOCTYPE html>
<html lang="fr">
<head>
  <meta charset="UTF-8" />
  <meta name="viewport" content="width=device-width, initial-scale=1.0" />
  <title>ClipMemo — Admin</title>
  <style>
    :root {
      --bg: #0f172a;
      --surface: #1e293b;
      --surface-2: #0b1220;
      --border: #334155;
      --text: #f8fafc;
      --muted: #94a3b8;
      --accent: #a855f7;
      --accent-soft: rgba(168, 85, 247, 0.16);
      --green: #22c55e;
      --green-soft: rgba(34, 197, 94, 0.15);
      --red: #ef4444;
      --red-soft: rgba(239, 68, 68, 0.15);
      --blue: #38bdf8;
      --blue-soft: rgba(56, 189, 248, 0.15);
    }
    * { box-sizing: border-box; }
    body {
      margin: 0;
      font-family: -apple-system, BlinkMacSystemFont, "Segoe UI", Roboto, Helvetica, Arial, sans-serif;
      background: var(--bg);
      color: var(--text);
      line-height: 1.5;
      padding: 20px 16px 48px;
    }
    .container { max-width: 1180px; margin: 0 auto; }
    header {
      display: flex;
      flex-wrap: wrap;
      justify-content: space-between;
      align-items: center;
      gap: 12px;
      margin-bottom: 24px;
      padding-bottom: 16px;
      border-bottom: 1px solid var(--border);
    }
    .brand { display: flex; align-items: center; gap: 10px; }
    .badge-dot {
      width: 10px; height: 10px; border-radius: 999px;
      background: var(--accent);
      box-shadow: 0 0 12px var(--accent);
    }
    h1 { margin: 0; font-size: 1.4rem; }
    .subtitle { color: var(--muted); font-size: 0.85rem; margin-top: 2px; }
    .controls { display: flex; align-items: center; gap: 8px; flex-wrap: wrap; }
    select, button {
      background: var(--surface);
      color: var(--text);
      border: 1px solid var(--border);
      border-radius: 10px;
      padding: 8px 12px;
      font-size: 0.88rem;
      cursor: pointer;
    }
    button:hover, select:hover { border-color: var(--accent); }
    button.primary {
      background: var(--accent-soft);
      border-color: var(--accent);
      color: #e9d5ff;
      font-weight: 600;
    }
    .kpi-grid {
      display: grid;
      grid-template-columns: repeat(auto-fit, minmax(170px, 1fr));
      gap: 12px;
      margin-bottom: 20px;
    }
    .card {
      background: var(--surface);
      border: 1px solid var(--border);
      border-radius: 14px;
      padding: 16px;
    }
    .kpi-label { color: var(--muted); font-size: 0.8rem; margin-bottom: 6px; }
    .kpi-value { font-size: 1.75rem; font-weight: 700; letter-spacing: -0.02em; }
    .kpi-sub { color: var(--muted); font-size: 0.78rem; margin-top: 4px; }
    .grid-2 {
      display: grid;
      grid-template-columns: repeat(auto-fit, minmax(320px, 1fr));
      gap: 16px;
      margin-bottom: 20px;
    }
    h2 {
      margin: 0 0 12px;
      font-size: 1rem;
      font-weight: 600;
      display: flex;
      justify-content: space-between;
      align-items: center;
    }
    h2 span { color: var(--muted); font-size: 0.8rem; font-weight: 400; }
    .bar-list { display: flex; flex-direction: column; gap: 10px; }
    .bar-row { display: flex; flex-direction: column; gap: 4px; }
    .bar-meta { display: flex; justify-content: space-between; font-size: 0.85rem; }
    .bar-track {
      height: 8px; border-radius: 999px;
      background: var(--surface-2); overflow: hidden;
    }
    .bar-fill {
      height: 100%; border-radius: 999px;
      background: linear-gradient(90deg, #7c3aed, #c084fc);
    }
    .chart-bars {
      display: flex;
      align-items: flex-end;
      gap: 4px;
      height: 140px;
      padding-top: 8px;
      border-bottom: 1px solid var(--border);
    }
    .chart-col {
      flex: 1;
      min-width: 6px;
      display: flex;
      flex-direction: column;
      align-items: center;
      justify-content: flex-end;
      height: 100%;
    }
    .chart-bar {
      width: 100%;
      border-radius: 4px 4px 0 0;
      background: linear-gradient(180deg, #c084fc, #7c3aed);
      min-height: 2px;
    }
    .chart-bar.has-err { background: linear-gradient(180deg, #f87171, #a855f7); }
    .chart-caption {
      display: flex;
      justify-content: space-between;
      font-size: 0.75rem;
      color: var(--muted);
      margin-top: 6px;
    }
    .table-wrap { overflow-x: auto; }
    table {
      width: 100%;
      border-collapse: collapse;
      font-size: 0.85rem;
    }
    th, td {
      text-align: left;
      padding: 10px 8px;
      border-bottom: 1px solid rgba(51, 65, 85, 0.6);
      white-space: nowrap;
    }
    th { color: var(--muted); font-weight: 600; font-size: 0.78rem; text-transform: uppercase; letter-spacing: 0.03em; }
    tbody tr:hover { background: rgba(255, 255, 255, 0.025); }
    .mono { font-family: ui-monospace, SFMono-Regular, Menlo, Monaco, Consolas, monospace; font-size: 0.8rem; }
    .pill {
      display: inline-block;
      padding: 2px 8px;
      border-radius: 999px;
      font-size: 0.75rem;
      font-weight: 600;
    }
    .pill-purple { background: var(--accent-soft); color: #e9d5ff; }
    .pill-green { background: var(--green-soft); color: #86efac; }
    .pill-red { background: var(--red-soft); color: #fca5a5; }
    .pill-blue { background: var(--blue-soft); color: #7dd3fc; }
    .pill-gray { background: rgba(148, 163, 184, 0.15); color: #cbd5e1; }
    .empty { color: var(--muted); font-size: 0.88rem; padding: 12px 0; }
    .error-box {
      background: var(--red-soft);
      border: 1px solid var(--red);
      color: #fecaca;
      padding: 12px 16px;
      border-radius: 12px;
      margin-bottom: 16px;
      display: none;
    }
    .section-gap { margin-bottom: 20px; }
    footer { color: var(--muted); font-size: 0.78rem; margin-top: 24px; text-align: center; }
  </style>
</head>
<body>
  <div class="container">
    <header>
      <div>
        <div class="brand">
          <span class="badge-dot"></span>
          <h1>ClipMemo — Admin</h1>
        </div>
        <div class="subtitle">Statistiques anonymes (compteurs &amp; catégories uniquement — aucune URL stockée)</div>
      </div>
      <div class="controls">
        <select id="daysSelect" aria-label="Période">
          <option value="7">7 derniers jours</option>
          <option value="30" selected>30 derniers jours</option>
          <option value="90">90 derniers jours</option>
          <option value="365">12 mois</option>
        </select>
        <button id="refreshBtn" class="primary">Actualiser</button>
      </div>
    </header>

    <div id="errorBox" class="error-box"></div>

    <div class="kpi-grid">
      <div class="card">
        <div class="kpi-label">Utilisateurs identifiés</div>
        <div class="kpi-value" id="kpiTotalUsers">—</div>
        <div class="kpi-sub" id="kpiActiveSub">7j: — • 30j: —</div>
      </div>
      <div class="card">
        <div class="kpi-label">Reels analysés (total)</div>
        <div class="kpi-value" id="kpiTotalAnalyses">—</div>
        <div class="kpi-sub" id="kpiLegacySub">dont anciennes versions: —</div>
      </div>
      <div class="card">
        <div class="kpi-label">Succès / Erreurs</div>
        <div class="kpi-value" id="kpiSuccessRate">—</div>
        <div class="kpi-sub" id="kpiCountsSub">OK: — • Err: —</div>
      </div>
      <div class="card">
        <div class="kpi-label">Modes (période)</div>
        <div class="kpi-value" id="kpiModes">—</div>
        <div class="kpi-sub" id="kpiLangsSub">—</div>
      </div>
    </div>

    <div class="grid-2">
      <div class="card">
        <h2>Volume quotidien <span id="dailyLabel">30 derniers jours</span></h2>
        <div id="dailyChart" class="chart-bars"></div>
        <div class="chart-caption">
          <span id="dailyStart">—</span>
          <span id="dailyMax">max: —</span>
          <span id="dailyEnd">—</span>
        </div>
      </div>
      <div class="card">
        <h2>Catégories <span id="catLabel">30 derniers jours</span></h2>
        <div id="categoriesList" class="bar-list"></div>
      </div>
    </div>

    <div class="card section-gap">
      <h2>Utilisateurs anonymes <span id="usersCount">0</span></h2>
      <div class="table-wrap">
        <table>
          <thead>
            <tr>
              <th>Client ID</th>
              <th>Reels</th>
              <th>Succès</th>
              <th>Erreurs</th>
              <th>Catégorie favorite</th>
              <th>Langue</th>
              <th>Version</th>
              <th>1ère visite</th>
              <th>Dernière activité</th>
            </tr>
          </thead>
          <tbody id="usersTableBody"></tbody>
        </table>
      </div>
    </div>

    <div class="card">
      <h2>Dernières analyses <span id="eventsCount">0</span></h2>
      <div class="table-wrap">
        <table>
          <thead>
            <tr>
              <th>Date</th>
              <th>Client ID</th>
              <th>Mode</th>
              <th>Catégorie</th>
              <th>Statut</th>
              <th>Langue</th>
              <th>Version</th>
            </tr>
          </thead>
          <tbody id="eventsTableBody"></tbody>
        </table>
      </div>
    </div>

    <footer id="footerMeta">ClipMemo Admin</footer>
  </div>

  <script>
    function esc(value) {
      return String(value ?? "")
        .replace(/&/g, "&amp;")
        .replace(/</g, "&lt;")
        .replace(/>/g, "&gt;")
        .replace(/"/g, "&quot;");
    }

    function fmtDate(iso) {
      if (!iso) return "—";
      const d = new Date(iso);
      if (Number.isNaN(d.getTime())) return esc(iso);
      return d.toLocaleString("fr-FR", {
        day: "2-digit", month: "2-digit", year: "2-digit",
        hour: "2-digit", minute: "2-digit"
      });
    }

    function shortId(id) {
      if (!id) return "—";
      if (id === "legacy-anonymous") return "legacy (≤1.6.2)";
      return id.length > 14 ? id.slice(0, 8) + "…" + id.slice(-4) : id;
    }

    async function loadStats() {
      const days = document.getElementById("daysSelect").value;
      const errBox = document.getElementById("errorBox");
      errBox.style.display = "none";

      try {
        const res = await fetch("/admin/api/stats?days=" + encodeURIComponent(days), {
          credentials: "same-origin"
        });
        if (!res.ok) {
          throw new Error("HTTP " + res.status);
        }
        const data = await res.json();
        render(data);
      } catch (err) {
        errBox.textContent = "Erreur lors du chargement des statistiques : " + err.message;
        errBox.style.display = "block";
      }
    }

    function render(data) {
      const o = data.overview;
      document.getElementById("kpiTotalUsers").textContent = o.totalUsers;
      document.getElementById("kpiActiveSub").textContent =
        "7j: " + o.activeUsers7d + " • 30j: " + o.activeUsers30d;
      document.getElementById("kpiTotalAnalyses").textContent = o.totalAnalyses;
      document.getElementById("kpiLegacySub").textContent =
        "dont anciennes versions: " + o.legacyRequests;
      document.getElementById("kpiSuccessRate").textContent = o.successRate + "%";
      document.getElementById("kpiCountsSub").textContent =
        "OK: " + o.totalSuccess + " • Err: " + o.totalErrors;

      const multi = (data.modes.find(m => m.mode === "multimodal") || {}).count || 0;
      const text = (data.modes.find(m => m.mode === "text") || {}).count || 0;
      document.getElementById("kpiModes").textContent = multi + " / " + text;
      document.getElementById("kpiLangsSub").textContent =
        "vidéo: " + multi + " • texte: " + text +
        (data.languages.length ? " | " + data.languages.map(l => l.language + ": " + l.count).join(", ") : "");

      const periodText = data.windowDays + " derniers jours";
      document.getElementById("dailyLabel").textContent = periodText;
      document.getElementById("catLabel").textContent = periodText;

      // Daily chart
      const chart = document.getElementById("dailyChart");
      if (!data.daily.length) {
        chart.innerHTML = '<div class="empty">Aucune donnée sur cette période.</div>';
        document.getElementById("dailyStart").textContent = "—";
        document.getElementById("dailyMax").textContent = "max: 0";
        document.getElementById("dailyEnd").textContent = "—";
      } else {
        const max = Math.max(...data.daily.map(d => d.total), 1);
        chart.innerHTML = data.daily.map(d => {
          const pct = Math.max(Math.round((d.total / max) * 100), 4);
          const errClass = d.errors > 0 ? " has-err" : "";
          const title = esc(d.day + " : " + d.total + " (OK " + d.success + ", Err " + d.errors + ")");
          return '<div class="chart-col" title="' + title + '"><div class="chart-bar' + errClass + '" style="height:' + pct + '%"></div></div>';
        }).join("");
        document.getElementById("dailyStart").textContent = data.daily[0].day;
        document.getElementById("dailyMax").textContent = "max: " + max + "/j";
        document.getElementById("dailyEnd").textContent = data.daily[data.daily.length - 1].day;
      }

      // Categories
      const catList = document.getElementById("categoriesList");
      if (!data.categories.length) {
        catList.innerHTML = '<div class="empty">Aucune analyse réussie sur cette période.</div>';
      } else {
        const catTotal = data.categories.reduce((acc, c) => acc + c.count, 0) || 1;
        catList.innerHTML = data.categories.map(c => {
          const pct = Math.round((c.count / catTotal) * 100);
          return '<div class="bar-row">' +
            '<div class="bar-meta"><span>' + esc(c.category) + '</span><span>' + c.count + ' (' + pct + '%)</span></div>' +
            '<div class="bar-track"><div class="bar-fill" style="width:' + pct + '%"></div></div>' +
          '</div>';
        }).join("");
      }

      // Users table
      document.getElementById("usersCount").textContent = data.users.length + " affiché(s)";
      const usersBody = document.getElementById("usersTableBody");
      if (!data.users.length) {
        usersBody.innerHTML = '<tr><td colspan="9" class="empty">Aucun utilisateur enregistré pour le moment.</td></tr>';
      } else {
        usersBody.innerHTML = data.users.map(u => {
          const isLegacy = u.clientId === "legacy-anonymous";
          const catBadge = u.topCategory
            ? '<span class="pill pill-purple">' + esc(u.topCategory) + '</span>'
            : '<span class="pill pill-gray">—</span>';
          return '<tr>' +
            '<td class="mono" title="' + esc(u.clientId) + '">' + (isLegacy ? '<span class="pill pill-gray">' + esc(shortId(u.clientId)) + '</span>' : esc(shortId(u.clientId))) + '</td>' +
            '<td><strong>' + u.totalRequests + '</strong></td>' +
            '<td>' + u.totalSuccess + '</td>' +
            '<td>' + u.totalErrors + '</td>' +
            '<td>' + catBadge + '</td>' +
            '<td>' + esc(u.lastLanguage || "—") + '</td>' +
            '<td class="mono">' + esc(u.appVersion || "—") + '</td>' +
            '<td>' + fmtDate(u.firstSeenAt) + '</td>' +
            '<td>' + fmtDate(u.lastSeenAt) + '</td>' +
          '</tr>';
        }).join("");
      }

      // Recent events
      document.getElementById("eventsCount").textContent = data.recentEvents.length + " dernière(s)";
      const eventsBody = document.getElementById("eventsTableBody");
      if (!data.recentEvents.length) {
        eventsBody.innerHTML = '<tr><td colspan="7" class="empty">Aucune analyse enregistrée.</td></tr>';
      } else {
        eventsBody.innerHTML = data.recentEvents.map(e => {
          const modeBadge = e.mode === "multimodal"
            ? '<span class="pill pill-blue">vidéo</span>'
            : '<span class="pill pill-gray">texte</span>';
          const statusBadge = e.status === "success"
            ? '<span class="pill pill-green">OK</span>'
            : '<span class="pill pill-red">Erreur</span>';
          const catBadge = e.category
            ? '<span class="pill pill-purple">' + esc(e.category) + '</span>'
            : '<span class="pill pill-gray">—</span>';
          return '<tr>' +
            '<td>' + fmtDate(e.createdAt) + '</td>' +
            '<td class="mono" title="' + esc(e.clientId) + '">' + esc(shortId(e.clientId)) + '</td>' +
            '<td>' + modeBadge + '</td>' +
            '<td>' + catBadge + '</td>' +
            '<td>' + statusBadge + '</td>' +
            '<td>' + esc(e.language || "—") + '</td>' +
            '<td class="mono">' + esc(e.appVersion || "—") + '</td>' +
          '</tr>';
        }).join("");
      }

      document.getElementById("footerMeta").textContent =
        "Mis à jour le " + fmtDate(data.generatedAt) + " — Aucune URL ni contenu de Reel n'est stocké.";
    }

    document.getElementById("daysSelect").addEventListener("change", loadStats);
    document.getElementById("refreshBtn").addEventListener("click", loadStats);
    loadStats();
  </script>
</body>
</html>`;

export function registerAdminRoutes(
  server: FastifyInstance,
  options: { adminUser: string; adminToken: string }
): void {
  server.get("/admin", async (request, reply) => {
    if (!requireAdminAuth(request, reply, options.adminUser, options.adminToken)) {
      return;
    }
    return reply.type("text/html; charset=utf-8").send(ADMIN_DASHBOARD_HTML);
  });

  server.get<{ Querystring: { days?: string } }>(
    "/admin/api/stats",
    async (request, reply) => {
      if (!requireAdminAuth(request, reply, options.adminUser, options.adminToken)) {
        return;
      }
      const parsedDays = request.query?.days ? parseInt(request.query.days, 10) : 30;
      const stats = getAdminStats(parsedDays);
      return reply.send(stats);
    }
  );
}
