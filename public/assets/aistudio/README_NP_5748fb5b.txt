QUOTATION MAKER PRO - NEPAL EDITION
====================================

Included:
- Android Studio project (Java WebView wrapper + responsive HTML/JS app)
- Nepali + English quotation interface
- Bikram Sambat (BS) date entry field and AD date picker
- Multiple quotation line items, quantities, rates and automatic amounts
- Discount, configurable VAT, subtotal and grand total
- Company profile, PAN/VAT, logo, contacts and authorized signatory
- Quotation history and customer directory
- Local offline storage and JSON backup/restore
- A4 print/PDF dialog (Android WebView PrintManager; Save as PDF)
- PWA manifest and service worker for HTTPS web installation

IMPORTANT CURRENT SCOPE:
- Data is stored locally on the device. It works offline after the app has loaded.
- Cloud synchronization across multiple phones is not included yet; it requires a backend/server and account setup.
- BS date is manually entered in this version (e.g. २०८३/०९/१२); automatic BS/AD conversion is not included yet. AD has a date picker.
- VAT percentage is editable. Confirm the applicable tax treatment with your accountant.
- No online payment collection is included.

BUILD APK IN ANDROID STUDIO:
1. Install Android Studio (stable) and Android SDK Platform 35.
2. Open this project folder (the folder containing settings.gradle).
3. Wait for Gradle sync.
4. Select Build > Build Bundle(s) / APK(s) > Build APK(s).
5. Debug APK output: app/build/outputs/apk/debug/app-debug.apk.
6. For distribution, use Build > Generate Signed Bundle / APK and create a signed release APK.
7. Set your company details and logo from the app's Company Profile screen.

QUICK WEB INSTALL:
Host app/src/main/assets contents on an HTTPS website. Open the site in Chrome on Android and select browser menu > Add to Home screen / Install app. Offline caching is available after the first successful load.

This ZIP is the complete editable source project, not a precompiled APK. The current build environment has no Android SDK or Gradle installed, so an APK cannot be compiled in this session.
