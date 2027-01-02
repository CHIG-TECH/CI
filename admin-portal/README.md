# COAP | DA’AWATUL-RUSUL — Standalone Web Admin Portal

This responsive browser-based Admin Portal shares the exact same data schema (`coap-ecosystem-bundle-v1`), 6-role RBAC permission matrix, content publication workflow (`DRAFT → IN_REVIEW → APPROVED → SCHEDULED → PUBLISHED → ARCHIVED`), salted SHA-256 authentication, one-time recovery code flow, and immutable audit log model as the Android Admin Control Panel.

## Hosting for Free
- **GitHub Pages**: Push the repository to GitHub, open *Settings → Pages*, and serve the `admin-portal/` directory (or copy it into `docs/`).
- **Local Preview**: Open `admin-portal/index.html` over `http://localhost` (e.g., `python3 -m http.server 8080 -d admin-portal`). HTTPS or `localhost` is recommended so the browser enables the native Web Crypto API (`crypto.subtle`) for salted SHA-256 hashing.

## Synchronizing with the Android App
1. **Portable JSON Bundle (Zero-Server Sync)**:
   - Export a sanitized `coap-ecosystem-bundle-v1` JSON file from **Android → Admin Control Panel → Settings & Sync → Export JSON** (or from **Web Portal → Settings & Sync → Export Bundle**).
   - Import the file on the other platform. Password hashes, salts, and recovery codes are **never** included in exported bundles.
2. **Optional Central HTTPS Backend**:
   - Because Firebase Firestore provisioning was declined during setup, this portal does **not** pretend to maintain a live cloud database on its own.
   - To enable real-time multi-device sync later, approve Firebase Firestore or host a REST API matching the `coap-ecosystem-bundle-v1` schema and enter its `https://` endpoint in **Settings & Sync**.

## Ultimate Edition Safeguards
- **Sacred Text Integrity**: No AI-generated Qur’an verses or Hadith; bundled starter texts preserve verified Arabic with citations (`Hafs ‘an ‘Asim`, six canonical Hadith books).
- **Safe Account Deletion**: Both Android (**My Account → Delete My Account**) and this Web Portal enforce passphrase confirmation and block removing the last active Super Administrator.
- **No COAP GRS**: Organisational reporting, payroll, and DOS hierarchy features are excluded by design.
- **Free vs Optional Paid Services**: Room SQLite, DataStore, WorkManager, local 10-language i18n, and GitHub Pages hosting are free/open-source. Real-time cross-device sync, live multi-user chat, and cloud push notifications require an optional cloud backend (Firebase or self-hosted HTTPS API).

