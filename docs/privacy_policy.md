# Politique de Confidentialité / Privacy Policy — ClipMemo

*Dernière mise à jour / Last updated : 19 décembre 2026*  
*URL publique : https://clipmemo.dnabil.ovh/privacy*

---

## 🇫🇷 Version Française

L'application **ClipMemo** (`com.danstudios.clipmemo`, éditée par **DanStudios**) respecte la vie privée de ses utilisateurs. Cette politique détaille les données traitées lors de l'utilisation de l'application Android ClipMemo et les garanties mises en place.

### 1. Stockage Local & Absence de Compte Obligatoire
- **Base de données locale :** Toutes vos fiches de notes, recettes, cases cochées, favoris et préférences de langue sont enregistrés exclusivement sur votre appareil Android (Room / SQLite).
- **Aucune inscription requise :** ClipMemo ne demande ni création de compte, ni nom, ni adresse e-mail pour fonctionner.

### 2. Traitement IA des Reels Partagés
Lorsque vous partagez ou collez volontairement un lien ou une légende de Reel Instagram dans ClipMemo :
- L'application récupère les métadonnées ou le flux média du Reel soumis afin d'en extraire le contenu utile.
- Pour générer la fiche structurée (ingrédients, étapes, résumé), la légende et/ou le flux audio-vidéo temporaire sont transmis de manière chiffrée via HTTPS (TLS) à notre serveur relais sécurisé (`clipmemo.dnabil.ovh`), qui interroge l'API **Google Gemini**.
- **Traitement éphémère uniquement :** Les médias et textes soumis sont traités uniquement en mémoire vive le temps de la génération et ne sont **jamais stockés ni archivés** sur nos serveurs une fois la fiche renvoyée à votre téléphone.
- **Statistiques d'utilisation anonymes :** Afin de suivre le bon fonctionnement du service, notre serveur enregistre uniquement des compteurs anonymes (identifiant d'installation aléatoire, date, mode d'analyse, catégorie détectée, langue, version de l'application et statut succès/erreur). **Aucune URL de Reel, légende, vidéo ou note n'est jamais stockée.**

### 3. Connexion Instagram Optionnelle (WebView)
ClipMemo propose une connexion facultative via le composant système Android WebView uniquement pour vous permettre d'analyser sur votre appareil des Reels soumis à une restriction d'âge ou d'accès. Vos identifiants sont saisis directement sur `instagram.com` et ne sont jamais lus, interceptés ni transmis aux serveurs de DanStudios. Les cookies de session restent stockés localement sur votre appareil et peuvent être effacés à tout moment via le bouton **Se déconnecter** dans les Paramètres.

### 4. Publicité (Google AdMob)
Dans sa version gratuite, ClipMemo intègre le SDK **Google Mobile Ads (AdMob)** pour afficher des bannières et des publicités interstitielles ponctuelles. Lorsque les publicités sont actives, Google AdMob peut collecter et traiter :
- **Identifiants de l'appareil** (tels que l'identifiant publicitaire Android / AAID),
- **Localisation approximative** (déduite de l'adresse IP),
- **Interactions avec l'application et les annonces**, ainsi que
- **Journaux de plantage et diagnostics techniques** à des fins de diffusion publicitaire, limitation de fréquence et lutte contre la fraude.

Vous pouvez réinitialiser ou supprimer votre identifiant publicitaire dans les réglages Android (*Paramètres > Confidentialité > Annonces*), ou désactiver définitivement toute publicité via l'option **ClipMemo Pro**. Règles de confidentialité Google : https://policies.google.com/privacy

### 5. Achats Intégrés (Google Play Billing & RevenueCat)
ClipMemo propose un achat unique optionnel (**ClipMemo Pro**) supprimant les publicités à vie. Les paiements sont traités exclusivement par **Google Play Billing** ; DanStudios n'a jamais accès à vos coordonnées bancaires. Nous utilisons **RevenueCat** (https://www.revenuecat.com/privacy) avec un identifiant applicatif anonyme et les jetons d'achat Google Play uniquement pour vérifier et restaurer votre statut Pro sur vos appareils.

### 6. Sécurité, Conservation & Suppression des Données
- Toutes les communications réseau sont chiffrées en transit via HTTPS/TLS.
- Vous pouvez supprimer vos fiches dans l'application, déconnecter votre session Instagram locale dans les Paramètres, ou effacer toutes les données locales en désinstallant ClipMemo.
- Nous ne revendons aucune donnée personnelle à des tiers.

### 7. Contact
Pour toute question relative à la confidentialité : **contact.danstudios@gmail.com**

---

## 🇬🇧 English Version

**ClipMemo** (`com.danstudios.clipmemo`, published by **DanStudios**) respects your privacy. This policy explains what data is processed when you use the ClipMemo Android application and how it is protected.

### 1. Local Storage & No Mandatory Account
- **On-device database:** All your saved notes, recipes, checklists, favorites, and language preferences are stored locally on your Android device (Room / SQLite).
- **No user account required:** ClipMemo does not require you to create an account or provide your name, email address, or phone number to use the app.

### 2. AI Processing of Shared Instagram Reels
When you share or paste an Instagram Reel link or caption into ClipMemo:
- The app retrieves publicly accessible metadata or media from the Reel URL you explicitly submit.
- To generate structured notes (ingredients, steps, summaries), the Reel caption and/or temporary audio-video stream are transmitted over encrypted HTTPS (TLS) to ClipMemo's backend proxy (`clipmemo.dnabil.ovh`), which forwards the request to the **Google Gemini API**.
- **Transient processing only:** Submitted Reel captions, media streams, and generated summaries are processed transiently in memory and are **not stored or archived** on ClipMemo servers once the structured note is returned to your device.
- **Anonymous usage statistics:** To monitor service health and understand feature usage, the backend logs strictly anonymous counters (random installation ID, timestamp, analysis mode, detected category, preferred language, app version, and success/error status). **No Reel URLs, captions, media, or note contents are ever stored.**

### 3. Optional Instagram WebView Login
ClipMemo offers an optional login via the built-in Android system WebView solely so you can access age-restricted or login-gated Instagram Reels on your own device. Your Instagram credentials are entered directly on `instagram.com` and are never read, intercepted, logged, or transmitted to DanStudios servers. Session cookies remain strictly local on your device and can be cleared at any time using the **Log out** button in Settings.

### 4. Advertising (Google AdMob)
In the free version of ClipMemo, we use the **Google Mobile Ads SDK (AdMob)** to display banners and occasional interstitial ads. When ads are enabled, Google AdMob may collect and process device identifiers (Android Advertising ID), approximate IP-based location, app/ad interactions, and crash/diagnostic logs for ad delivery, frequency capping, and fraud prevention. Users can reset/delete their Advertising ID in Android settings or purchase **ClipMemo Pro** to permanently disable all ads. Google Privacy Policy: https://policies.google.com/privacy

### 5. In-App Purchases (Google Play Billing & RevenueCat)
ClipMemo offers an optional one-time lifetime upgrade (**ClipMemo Pro**) to remove ads. All payment transactions are processed directly by **Google Play Billing**; DanStudios never receives or stores payment card details. We use **RevenueCat** (https://www.revenuecat.com/privacy) with an anonymous app user ID and Google Play purchase tokens solely to validate and restore Pro entitlements across devices.

### 6. Security, Data Retention & Deletion
- All network communications are encrypted in transit via HTTPS/TLS.
- You can delete individual notes in the app, disconnect your local Instagram session in Settings, or erase all local data by uninstalling ClipMemo.
- We never sell personal data to third parties.

### 7. Contact Us
For any privacy questions or requests: **contact.danstudios@gmail.com**
