# ClipMemo Backend Proxy

Ce service léger en **Node.js / TypeScript (Fastify)** sert de passerelle sécurisée entre l'application mobile Android **ClipMemo** et l'API **Google Gemini AI**.

---

## Fonctionnalités
- **Sécurisation absolue :** Votre `GEMINI_API_KEY` reste exclusivement sur votre cluster k3s.
- **Protection anti-abus :**
  - Authentification par en-tête `X-App-Key`.
  - Rate limiting automatique (60 requêtes/minute par IP).
- **Fallback automatique :** Essai sur `gemini-3.5-flash`, puis repli sur `gemini-3.8-flash` et `gemini-3.5-flash-lite` en cas d'erreur ou quota.
- **Support Multimodal & Texte :** Reçoit soit une légende brute, soit un flux vidéo/audio pour transcription et mise en forme.

---

## 1. Démarrage en local (Développement)

```bash
cd backend
cp .env.example .env
# Éditez .env avec votre GEMINI_API_KEY
npm install
npm run dev
```

Test du healthcheck :
```bash
curl http://localhost:3000/health
```

---

## 2. Déploiement Automatisé via GitHub Actions (Recommandé - Modèle Quizzy)

Le déploiement est entièrement automatisé via le workflow [`.github/workflows/deploy.yml`](../.github/workflows/deploy.yml).

Il se connecte directement à votre cluster k3s via `KUBECONFIG` (stocké en base64 dans les GitHub Secrets) et applique les manifestes Traefik `IngressRoute` sur `https://clipmemo.dnabil.ovh`.

Pour voir les instructions détaillées de configuration :  
👉 Consultez [Configuration des GitHub Secrets & CI/CD](../docs/ci_cd_github_secrets.md).

---

## 3. Déploiement Manuel sur k3s

Si vous préférez déployer manuellement :

### Étape 1 : Création du Namespace et des Secrets
```bash
kubectl apply -f k8s/01-namespace.yaml

kubectl apply -f - <<EOF
apiVersion: v1
kind: Secret
metadata:
  name: clipmemo-secrets
  namespace: clipmemo
type: Opaque
stringData:
  GEMINI_API_KEY: "VOTRE_CLE_GOOGLE_AI_STUDIO"
  APP_SECRET_KEY: "clipmemo_secret_app_key_2026"
EOF
```

### Étape 2 : Application des manifestes
```bash
kubectl apply -f k8s/02b-pvc.yaml
kubectl apply -f k8s/03-api-deployment.yaml
kubectl apply -f k8s/04-api-service.yaml
kubectl apply -f k8s/05-ingressroute.yaml
```

## 4. Interface d'Administration (`/admin`)
Une interface d'administration légère et protégée est disponible sur `https://clipmemo.dnabil.ovh/admin`.
- **Authentification :** HTTP Basic Auth (`ADMIN_USER`, par défaut `admin`, et mot de passe `ADMIN_TOKEN` défini dans le secret k8s `clipmemo-secrets`).
- **Confidentialité :** Seuls les compteurs anonymes (ID d'installation aléatoire, date, mode, catégorie, langue, version, statut) sont enregistrés dans SQLite (`/app/data/analytics.db` sur le PVC `clipmemo-analytics-pvc`). Aucune URL de Reel ni contenu n'est stocké.
- **API JSON :** `GET /admin/api/stats?days=30` (supporte aussi `Authorization: Bearer <ADMIN_TOKEN>` ou `X-Admin-Key: <ADMIN_TOKEN>`).
- Si `ADMIN_TOKEN` n'est pas configuré, `/admin` renvoie `503` (désactivé par sécurité).
