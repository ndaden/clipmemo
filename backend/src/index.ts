import fastify from "fastify";
import cors from "@fastify/cors";
import rateLimit from "@fastify/rate-limit";
import multipart from "@fastify/multipart";
import dotenv from "dotenv";
import path from "node:path";
import {
  FREE_RECIPE_QUOTA,
  getDeviceQuotaUsed,
  incrementDeviceQuota,
  initAnalyticsDb,
  recordAnalysisEvent,
  sanitizeDeviceHash,
} from "./analytics.js";
import { registerAdminRoutes } from "./admin.js";

dotenv.config();

const PORT = parseInt(process.env.PORT || "3000", 10);
const HOST = process.env.HOST || "0.0.0.0";
const GEMINI_API_KEY = process.env.GEMINI_API_KEY || "";
const APP_SECRET_KEY = process.env.APP_SECRET_KEY || "";
const ADMIN_USER = process.env.ADMIN_USER || "admin";
const ADMIN_TOKEN = process.env.ADMIN_TOKEN || "";
const ANALYTICS_DB_PATH = process.env.ANALYTICS_DB_PATH || path.join(process.cwd(), "data", "analytics.db");
const DEFAULT_MODEL = process.env.GEMINI_MODEL || "gemini-3.5-flash";
const FALLBACK_MODEL = process.env.GEMINI_FALLBACK_MODEL || "gemini-3.8-flash";

initAnalyticsDb(ANALYTICS_DB_PATH);

const server = fastify({
  logger: true,
  bodyLimit: 50 * 1024 * 1024, // 50MB max payload
});

// Setup plugins
await server.register(cors, {
  origin: true,
});

await server.register(rateLimit, {
  max: 60,
  timeWindow: "1 minute",
});

await server.register(multipart, {
  limits: {
    fileSize: 45 * 1024 * 1024, // 45MB max file upload
  },
});

// Auth hook: check X-App-Key if APP_SECRET_KEY is configured
server.addHook("preHandler", async (request, reply) => {
  const pathname = request.url.split("?")[0];
  if (
    pathname === "/health" ||
    pathname === "/" ||
    pathname === "/privacy" ||
    pathname === "/app-ads.txt" ||
    pathname === "/admin" ||
    pathname.startsWith("/admin/")
  ) {
    return;
  }

  if (APP_SECRET_KEY) {
    const providedKey = request.headers["x-app-key"];
    if (!providedKey || providedKey !== APP_SECRET_KEY) {
      reply.code(401).send({ error: "Unauthorized: Invalid or missing X-App-Key header" });
      return;
    }
  }
});

const PRIVACY_POLICY_HTML = `<!DOCTYPE html>
<html lang="en">
<head>
    <meta charset="UTF-8">
    <meta name="viewport" content="width=device-width, initial-scale=1.0">
    <title>Privacy Policy / Politique de Confidentialité — ClipMemo</title>
    <style>
        :root {
            --bg: #0f172a;
            --surface: #1e293b;
            --border: #334155;
            --text: #f8fafc;
            --muted: #cbd5e1;
            --accent: #a855f7;
            --accent-soft: rgba(168, 85, 247, 0.15);
        }
        * { box-sizing: border-box; }
        body {
            font-family: -apple-system, BlinkMacSystemFont, "Segoe UI", Roboto, Helvetica, Arial, sans-serif;
            line-height: 1.65;
            color: var(--text);
            background-color: var(--bg);
            margin: 0;
            padding: 24px 16px;
        }
        .container {
            max-width: 820px;
            margin: 0 auto;
            background: var(--surface);
            border: 1px solid var(--border);
            padding: 36px 28px;
            border-radius: 16px;
        }
        .topbar {
            display: flex;
            flex-wrap: wrap;
            justify-content: space-between;
            align-items: center;
            gap: 12px;
            margin-bottom: 24px;
            padding-bottom: 16px;
            border-bottom: 1px solid var(--border);
        }
        .lang-switch { display: inline-flex; gap: 8px; }
        .lang-btn {
            background: transparent;
            color: var(--muted);
            border: 1px solid var(--border);
            border-radius: 999px;
            padding: 6px 14px;
            font-size: 0.9rem;
            font-weight: 600;
            cursor: pointer;
        }
        .lang-btn.active {
            background: var(--accent-soft);
            color: #e9d5ff;
            border-color: var(--accent);
        }
        h1 { margin: 0 0 6px 0; font-size: 1.75rem; color: #ffffff; }
        h2 { color: #e9d5ff; margin-top: 28px; font-size: 1.2rem; border-bottom: 1px solid var(--border); padding-bottom: 6px; }
        p, li { color: var(--muted); }
        strong { color: #ffffff; }
        a { color: #d8b4fe; }
        .date { color: #94a3b8; font-size: 0.9rem; margin-bottom: 20px; }
        .lang-section { display: none; }
        .lang-section.visible { display: block; }
    </style>
</head>
<body>
    <div class="container">
        <div class="topbar">
            <div><strong>ClipMemo</strong> — DanStudios</div>
            <div class="lang-switch" role="tablist" aria-label="Language selector">
                <button id="btn-en" class="lang-btn active" onclick="setLang('en')">English</button>
                <button id="btn-fr" class="lang-btn" onclick="setLang('fr')">Français</button>
            </div>
        </div>

        <section id="sec-en" class="lang-section visible" lang="en">
            <h1>Privacy Policy — ClipMemo</h1>
            <div class="date">Last updated: December 19, 2026</div>

            <p><strong>ClipMemo</strong> (package <code>com.danstudios.clipmemo</code>, published by <strong>DanStudios</strong>) respects your privacy. This policy explains what data is processed when you use the ClipMemo Android application and how it is protected.</p>

            <h2>1. Local Storage &amp; No Mandatory Account</h2>
            <ul>
                <li><strong>On-device database:</strong> All your saved notes, recipes, checklists, favorites, and language preferences are stored locally on your Android device (Room / SQLite).</li>
                <li><strong>No user account required:</strong> ClipMemo does not require you to create an account or provide your name, email address, or phone number to use the app.</li>
            </ul>

            <h2>2. AI Processing of Shared Instagram Reels</h2>
            <p>When you share or paste an Instagram Reel link or caption into ClipMemo:</p>
            <ul>
                <li>The app retrieves publicly accessible metadata or media from the Reel URL you explicitly submit.</li>
                <li>To generate structured notes (ingredients, steps, summaries), the Reel caption and/or temporary audio-video stream are transmitted over encrypted HTTPS (TLS) to ClipMemo's backend proxy (<code>clipmemo.dnabil.ovh</code>), which forwards the request to the <strong>Google Gemini API</strong>.</li>
                <li><strong>Transient processing only:</strong> Submitted Reel captions, media streams, and generated summaries are processed transiently in memory and are <strong>not stored or archived</strong> on ClipMemo servers once the structured note is returned to your device.</li>
                <li><strong>Anonymous usage statistics:</strong> To monitor service health and understand feature usage, the backend logs strictly anonymous counters (random installation ID, timestamp, analysis mode, detected category, preferred language, app version, and success/error status). <strong>No Reel URLs, captions, media, or note contents are ever stored.</strong></li>
            </ul>

            <h2>3. Optional Instagram WebView Login</h2>
            <p>ClipMemo offers an optional login via the built-in Android system WebView solely so you can access age-restricted or login-gated Instagram Reels on your own device. Your Instagram credentials are entered directly on <code>instagram.com</code> and are never read, intercepted, logged, or transmitted to DanStudios servers. Session cookies remain strictly local on your device and can be cleared at any time using the <strong>Log out</strong> button in Settings.</p>

            <h2>4. Advertising (Google AdMob)</h2>
            <p>In the free version of ClipMemo, we use the <strong>Google Mobile Ads SDK (AdMob)</strong> to display banners and occasional interstitial ads. When ads are enabled, Google AdMob may collect and process:</p>
            <ul>
                <li><strong>Device or other IDs</strong> (such as the Android Advertising ID),</li>
                <li><strong>Approximate location</strong> (inferred from IP address),</li>
                <li><strong>App interactions &amp; ad performance data</strong>, and</li>
                <li><strong>Crash logs and diagnostics</strong> for fraud prevention, frequency capping, and ad delivery.</li>
            </ul>
            <p>You can reset or delete your Advertising ID at any time in your Android system settings (<em>Settings &gt; Privacy &gt; Ads</em>), or permanently disable all ads by purchasing <strong>ClipMemo Pro</strong>. Learn more in <a href="https://policies.google.com/privacy" target="_blank" rel="noopener noreferrer">Google's Privacy Policy</a>.</p>

            <h2>5. In-App Purchases (Google Play Billing &amp; RevenueCat)</h2>
            <p>ClipMemo offers an optional one-time lifetime upgrade (<strong>ClipMemo Pro</strong>) to remove ads. All payment transactions are processed directly by <strong>Google Play Billing</strong>; DanStudios never receives or stores your credit card or billing details. We use <strong>RevenueCat</strong> (<a href="https://www.revenuecat.com/privacy" target="_blank" rel="noopener noreferrer">RevenueCat Privacy Policy</a>) with an anonymous app user identifier and Google Play purchase tokens solely to validate and restore your Pro entitlement across devices.</p>

            <h2>6. Security, Data Retention &amp; Deletion</h2>
            <ul>
                <li>All network transmissions between the app, our API proxy, Google services, and RevenueCat are encrypted in transit via HTTPS/TLS.</li>
                <li>You can delete individual notes inside the app, disconnect your local Instagram session in Settings, or erase all local app data at any time via Android system settings or by uninstalling ClipMemo.</li>
                <li>We never sell your personal data to third parties.</li>
            </ul>

            <h2>7. Contact Us</h2>
            <p>If you have any questions or privacy requests regarding ClipMemo, please contact DanStudios at: <strong><a href="mailto:contact.danstudios@gmail.com">contact.danstudios@gmail.com</a></strong>.</p>
        </section>

        <section id="sec-fr" class="lang-section" lang="fr">
            <h1>Politique de Confidentialité — ClipMemo</h1>
            <div class="date">Dernière mise à jour : 19 décembre 2026</div>

            <p>L'application <strong>ClipMemo</strong> (package <code>com.danstudios.clipmemo</code>, éditée par <strong>DanStudios</strong>) respecte la vie privée de ses utilisateurs. Cette politique détaille les données traitées lors de l'utilisation de l'application Android ClipMemo et les garanties mises en place.</p>

            <h2>1. Stockage Local &amp; Absence de Compte Obligatoire</h2>
            <ul>
                <li><strong>Base de données locale :</strong> Toutes vos fiches de notes, recettes, cases cochées, favoris et préférences de langue sont enregistrés exclusivement sur votre appareil Android (Room / SQLite).</li>
                <li><strong>Aucune inscription requise :</strong> ClipMemo ne demande ni création de compte, ni nom, ni adresse e-mail pour fonctionner.</li>
            </ul>

            <h2>2. Traitement IA des Reels Partagés</h2>
            <p>Lorsque vous partagez ou collez volontairement un lien ou une légende de Reel Instagram dans ClipMemo :</p>
            <ul>
                <li>L'application récupère les métadonnées ou le flux média du Reel soumis afin d'en extraire le contenu utile.</li>
                <li>Pour générer la fiche structurée (ingrédients, étapes, résumé), la légende et/ou le flux audio-vidéo temporaire sont transmis de manière chiffrée via HTTPS (TLS) à notre serveur relais sécurisé (<code>clipmemo.dnabil.ovh</code>), qui interroge l'API <strong>Google Gemini</strong>.</li>
                <li><strong>Traitement éphémère uniquement :</strong> Les médias et textes soumis sont traités uniquement en mémoire vive le temps de la génération et ne sont <strong>jamais stockés ni archivés</strong> sur nos serveurs une fois la fiche renvoyée à votre téléphone.</li>
                <li><strong>Statistiques d'utilisation anonymes :</strong> Afin de suivre le bon fonctionnement du service, notre serveur enregistre uniquement des compteurs anonymes (identifiant d'installation aléatoire, date, mode d'analyse, catégorie détectée, langue, version de l'application et statut succès/erreur). <strong>Aucune URL de Reel, légende, vidéo ou note n'est jamais stockée.</strong></li>
            </ul>

            <h2>3. Connexion Instagram Optionnelle (WebView)</h2>
            <p>ClipMemo propose une connexion facultative via le composant système Android WebView uniquement pour vous permettre d'analyser sur votre appareil des Reels soumis à une restriction d'âge ou d'accès. Vos identifiants sont saisis directement sur <code>instagram.com</code> et ne sont jamais lus, interceptés ni transmis aux serveurs de DanStudios. Les cookies de session restent stockés localement sur votre appareil et peuvent être effacés à tout moment via le bouton <strong>Se déconnecter</strong> dans les Paramètres.</p>

            <h2>4. Publicité (Google AdMob)</h2>
            <p>Dans sa version gratuite, ClipMemo intègre le SDK <strong>Google Mobile Ads (AdMob)</strong> pour afficher des bannières et des publicités interstitielles ponctuelles. Lorsque les publicités sont actives, Google AdMob peut collecter et traiter :</p>
            <ul>
                <li><strong>Identifiants de l'appareil</strong> (tels que l'identifiant publicitaire Android / AAID),</li>
                <li><strong>Localisation approximative</strong> (déduite de l'adresse IP),</li>
                <li><strong>Interactions avec l'application et les annonces</strong>, ainsi que</li>
                <li><strong>Journaux de plantage et diagnostics techniques</strong> à des fins de diffusion publicitaire, limitation de fréquence et lutte contre la fraude.</li>
            </ul>
            <p>Vous pouvez réinitialiser ou supprimer votre identifiant publicitaire à tout moment dans les réglages Android (<em>Paramètres &gt; Confidentialité &gt; Annonces</em>), ou désactiver définitivement toute publicité via l'option <strong>ClipMemo Pro</strong>. Pour plus d'informations, consultez les <a href="https://policies.google.com/privacy" target="_blank" rel="noopener noreferrer">Règles de confidentialité de Google</a>.</p>

            <h2>5. Achats Intégrés (Google Play Billing &amp; RevenueCat)</h2>
            <p>ClipMemo propose un achat unique optionnel (<strong>ClipMemo Pro</strong>) supprimant les publicités à vie. Les paiements sont traités exclusivement par <strong>Google Play Billing</strong> ; DanStudios n'a jamais accès à vos coordonnées bancaires. Nous utilisons <strong>RevenueCat</strong> (<a href="https://www.revenuecat.com/privacy" target="_blank" rel="noopener noreferrer">Politique de confidentialité RevenueCat</a>) avec un identifiant applicatif anonyme et les jetons d'achat Google Play uniquement pour vérifier et restaurer votre statut Pro sur vos appareils.</p>

            <h2>6. Sécurité, Conservation &amp; Suppression des Données</h2>
            <ul>
                <li>Toutes les communications réseau entre l'application, notre relais API, les services Google et RevenueCat sont chiffrées en transit via HTTPS/TLS.</li>
                <li>Vous pouvez supprimer vos fiches individuellement dans l'application, déconnecter votre session Instagram locale dans les Paramètres, ou effacer toutes les données locales en désinstallant ClipMemo.</li>
                <li>Nous ne revendons aucune donnée personnelle à des tiers.</li>
            </ul>

            <h2>7. Contact</h2>
            <p>Pour toute question relative à la confidentialité ou à vos droits, vous pouvez contacter DanStudios à l'adresse : <strong><a href="mailto:contact.danstudios@gmail.com">contact.danstudios@gmail.com</a></strong>.</p>
        </section>
    </div>

    <script>
        function setLang(lang) {
            var isFr = (lang === 'fr');
            document.getElementById('sec-en').className = isFr ? 'lang-section' : 'lang-section visible';
            document.getElementById('sec-fr').className = isFr ? 'lang-section visible' : 'lang-section';
            document.getElementById('btn-en').className = isFr ? 'lang-btn' : 'lang-btn active';
            document.getElementById('btn-fr').className = isFr ? 'lang-btn active' : 'lang-btn';
            document.documentElement.lang = isFr ? 'fr' : 'en';
        }
        (function initLang() {
            var params = new URLSearchParams(window.location.search);
            var q = (params.get('lang') || '').toLowerCase();
            if (q === 'fr' || q === 'en') {
                setLang(q);
            } else if ((navigator.language || '').toLowerCase().indexOf('fr') === 0) {
                setLang('fr');
            }
        })();
    </script>
</body>
</html>`;

// Register admin dashboard & stats API (protected by ADMIN_TOKEN)
registerAdminRoutes(server, {
  adminUser: ADMIN_USER,
  adminToken: ADMIN_TOKEN,
});

// Public Privacy Policy endpoint
server.get("/privacy", async (_request, reply) => {
  return reply.type("text/html; charset=utf-8").send(PRIVACY_POLICY_HTML);
});

// Public AdMob app-ads.txt endpoint
const APP_ADS_TXT = "google.com, pub-6318635608591557, DIRECT, f08c47fec0942fa0\n";
server.get("/app-ads.txt", async (_request, reply) => {
  return reply.type("text/plain; charset=utf-8").send(APP_ADS_TXT);
});

// Health check endpoint
server.get("/health", async () => {
  return { status: "ok", timestamp: new Date().toISOString() };
});

server.get("/", async () => {
  return { name: "ClipMemo Backend Proxy", status: "running" };
});

interface SummarizeTextBody {
  caption: string;
  preferredLanguage?: string;
}

interface SummarizeMultimodalBody {
  mediaBase64?: string;
  mimeType?: string;
  captionContext?: string;
  preferredLanguage?: string;
}

function cleanAiJsonResponse(rawText: string): any {
  let clean = rawText.trim();
  const codeBlockMatch = clean.match(/```(?:json)?\s*([\s\S]*?)\s*```/);
  if (codeBlockMatch && codeBlockMatch[1]) {
    clean = codeBlockMatch[1].trim();
  } else {
    const firstBrace = clean.indexOf("{");
    const lastBrace = clean.lastIndexOf("}");
    if (firstBrace !== -1 && lastBrace > firstBrace) {
      clean = clean.substring(firstBrace, lastBrace + 1).trim();
    }
  }
  return JSON.parse(clean);
}

async function callGeminiApi(
  contents: any[],
  systemInstruction?: string
): Promise<any> {
  if (!GEMINI_API_KEY) {
    throw new Error("GEMINI_API_KEY is not configured on the backend server.");
  }

  const models = [DEFAULT_MODEL, FALLBACK_MODEL, "gemini-3.5-flash-lite"];
  let lastError: any = null;

  for (const model of models) {
    const url = `https://generativelanguage.googleapis.com/v1beta/models/${model}:generateContent?key=${GEMINI_API_KEY}`;
    
    const requestPayload: any = {
      contents,
      generationConfig: {
        responseMimeType: "application/json",
        temperature: 0.2,
      },
    };

    if (systemInstruction) {
      requestPayload.systemInstruction = {
        parts: [{ text: systemInstruction }],
      };
    }

    try {
      const resp = await fetch(url, {
        method: "POST",
        headers: { "Content-Type": "application/json" },
        body: JSON.stringify(requestPayload),
      });

      if (resp.status === 429 || resp.status === 503) {
        server.log.warn(`Model ${model} returned ${resp.status}, trying fallback model...`);
        lastError = new Error(`HTTP ${resp.status} from Gemini (${model})`);
        continue;
      }

      if (!resp.ok) {
        const errorText = await resp.text();
        server.log.error(`Gemini API error (${model} - HTTP ${resp.status}): ${errorText}`);
        lastError = new Error(`Gemini error (${model}): HTTP ${resp.status}`);
        continue;
      }

      const jsonResponse: any = await resp.json();
      const candidateText = jsonResponse.candidates?.[0]?.content?.parts?.[0]?.text;
      if (!candidateText) {
        lastError = new Error("No text candidate returned from Gemini");
        continue;
      }

      return cleanAiJsonResponse(candidateText);
    } catch (err: any) {
      server.log.error(`Error calling Gemini model ${model}:`, err);
      lastError = err;
    }
  }

  throw lastError || new Error("Failed to call all Gemini models");
}

const SYSTEM_PROMPT = `
You are an expert AI assistant specialized in analyzing Instagram Reels and transforming them into structured, actionable notes.
CRITICAL MEASUREMENT & LANGUAGE RULES:
- When Output language is French (Français), ALWAYS convert US/Imperial measurements (cups, oz, fl oz, lbs, tbsp, tsp, °F) into accurate Metric / French units (g, kg, ml, L, c. à soupe, c. à café, °C) taking ingredient density into account (e.g. 1 cup flour = 120 g, 350°F = 180°C).
- When the Reel mentions specific places, restaurants, hotels, cafes, museums, shops, or travel spots, extract them into the "places" array so the user can open them directly in Google Maps.

Extract the information into valid JSON with this exact schema:
{
  "category": "RECIPE" | "TUTORIAL" | "WORKOUT" | "TIPS_INFO" | "TRAVEL" | "PRODUCT" | "GENERAL",
  "title": "Clear, precise title describing the content",
  "summary": "1-2 sentence TL;DR of the reel",
  "prepTime": "e.g. 15 min or null",
  "cookTime": "e.g. 25 min or null",
  "servings": "localized serving label matching Output language (e.g. '4 servings' in English or '4 personnes' in French) or null",
  "ingredients": [
    {"name": "ingredient name", "amount": "number or fraction", "unit": "g, ml, c. à soupe, etc"}
  ],
  "steps": [
    {"stepNumber": 1, "instruction": "Clear, concise action step"}
  ],
  "places": [
    {"name": "Place / Restaurant / Spot name", "cityOrArea": "City or neighborhood or null", "categoryLabel": "e.g. Restaurant, Café, Musée, Hôtel or null", "addressOrQuery": "Full search query for Google Maps (e.g. 'Trattoria Da Enzo al 29, Rome')", "note": "What to order or why it's recommended or null"}
  ],
  "keyTakeaways": ["Key takeaway 1", "Key takeaway 2"],
  "tips": ["Pro tip or advice mentioned in reel"],
  "tags": ["tag1", "tag2"]
}
`;

// Device quota check (anti-reinstall via salted SHA-256 ANDROID_ID hash)
server.get("/api/quota", async (request, reply) => {
  const deviceHash = sanitizeDeviceHash(request.headers["x-device-hash"]);
  const usedCount = deviceHash ? getDeviceQuotaUsed(deviceHash) : 0;
  const remaining = Math.max(0, FREE_RECIPE_QUOTA - usedCount);
  return reply.send({
    usedCount,
    limit: FREE_RECIPE_QUOTA,
    remaining,
    quotaExceeded: usedCount >= FREE_RECIPE_QUOTA,
  });
});

// Text-only summarization
server.post<{ Body: SummarizeTextBody }>("/api/summarize", async (request, reply) => {
  const { caption, preferredLanguage = "fr" } = request.body || {};
  const clientId = request.headers["x-client-id"] as string | undefined;
  const appVersion = request.headers["x-app-version"] as string | undefined;
  const deviceHash = sanitizeDeviceHash(request.headers["x-device-hash"]);
  const isProActive = request.headers["x-pro-active"] === "true";

  if (!isProActive && deviceHash) {
    const used = getDeviceQuotaUsed(deviceHash);
    if (used >= FREE_RECIPE_QUOTA) {
      return reply.code(402).send({
        error: "quota_exceeded",
        usedCount: used,
        limit: FREE_RECIPE_QUOTA,
      });
    }
  }

  if (!caption || !caption.trim()) {
    return reply.code(400).send({ error: "Caption is required" });
  }

  const langPrompt = preferredLanguage.startsWith("fr") ? "French (Français)" : "English";
  const userPrompt = `
Output language: ${langPrompt}.

Analyze the following Instagram Reel caption / text:
"${caption}"
`;

  try {
    const contents = [
      {
        role: "user",
        parts: [{ text: userPrompt }],
      },
    ];

    const structuredData = await callGeminiApi(contents, SYSTEM_PROMPT);
    recordAnalysisEvent({
      clientId,
      mode: "text",
      language: preferredLanguage,
      category: structuredData?.category,
      status: "success",
      appVersion,
    });
    if (!isProActive && deviceHash) {
      incrementDeviceQuota(deviceHash);
    }
    return reply.send(structuredData);
  } catch (error: any) {
    recordAnalysisEvent({
      clientId,
      mode: "text",
      language: preferredLanguage,
      status: "error",
      appVersion,
    });
    server.log.error("Summarize error:", error);
    return reply.code(500).send({
      error: error.message || "Failed to summarize text with Gemini",
    });
  }
});

// Multimodal summarization (accepts JSON or Multipart file)
server.post("/api/summarize-multimodal", async (request, reply) => {
  const clientId = request.headers["x-client-id"] as string | undefined;
  const appVersion = request.headers["x-app-version"] as string | undefined;
  const deviceHash = sanitizeDeviceHash(request.headers["x-device-hash"]);
  const isProActive = request.headers["x-pro-active"] === "true";

  if (!isProActive && deviceHash) {
    const used = getDeviceQuotaUsed(deviceHash);
    if (used >= FREE_RECIPE_QUOTA) {
      return reply.code(402).send({
        error: "quota_exceeded",
        usedCount: used,
        limit: FREE_RECIPE_QUOTA,
      });
    }
  }
  let mediaBase64 = "";
  let mimeType = "video/mp4";
  let captionContext = "";
  let preferredLanguage = "fr";

  if (request.isMultipart()) {
    const parts = request.parts();
    for await (const part of parts) {
      if (part.type === "file") {
        const buffer = await part.toBuffer();
        mediaBase64 = buffer.toString("base64");
        mimeType = part.mimetype || "video/mp4";
      } else {
        const fieldName = part.fieldname;
        const value = part.value as string;
        if (fieldName === "captionContext") captionContext = value;
        if (fieldName === "preferredLanguage") preferredLanguage = value;
        if (fieldName === "mimeType") mimeType = value;
      }
    }
  } else {
    const body = (request.body as SummarizeMultimodalBody) || {};
    mediaBase64 = body.mediaBase64 || "";
    mimeType = body.mimeType || "video/mp4";
    captionContext = body.captionContext || "";
    preferredLanguage = body.preferredLanguage || "fr";
  }

  if (!mediaBase64) {
    return reply.code(400).send({ error: "Media file or mediaBase64 is required" });
  }

  const langPrompt = preferredLanguage.startsWith("fr") ? "French (Français)" : "English";
  const userPrompt = `
Output language: ${langPrompt}.

IMPORTANT INSTRUCTIONS:
1. Listen to the spoken audio and watch the video carefully. Transcribe all spoken instructions, ingredients, and exact measurements.
2. Take into account any text overlays, labels, or captions visible in the clip.
3. Context or caption provided: "${captionContext}"
`;

  try {
    const contents = [
      {
        role: "user",
        parts: [
          { text: userPrompt },
          {
            inlineData: {
              mimeType: mimeType,
              data: mediaBase64,
            },
          },
        ],
      },
    ];

    const structuredData = await callGeminiApi(contents, SYSTEM_PROMPT);
    recordAnalysisEvent({
      clientId,
      mode: "multimodal",
      language: preferredLanguage,
      category: structuredData?.category,
      status: "success",
      appVersion,
    });
    if (!isProActive && deviceHash) {
      incrementDeviceQuota(deviceHash);
    }
    return reply.send(structuredData);
  } catch (error: any) {
    recordAnalysisEvent({
      clientId,
      mode: "multimodal",
      language: preferredLanguage,
      status: "error",
      appVersion,
    });
    server.log.error("Multimodal summarize error:", error);
    return reply.code(500).send({
      error: error.message || "Failed to summarize media with Gemini",
    });
  }
});

// Start server
async function start() {
  try {
    await server.listen({ port: PORT, host: HOST });
    console.log(`ClipMemo Backend Proxy listening on http://${HOST}:${PORT}`);
  } catch (err) {
    server.log.error(err);
    process.exit(1);
  }
}

start();
