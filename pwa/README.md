# Cargo Web / PWA (`pwa/`)

نسخة Web / PWA مستقلة بالكامل لتطبيق **Cargo** تعمل على iOS Safari وAndroid Chrome وسطح المكتب، ومتصلة مباشرة بنفس **Firebase Auth** ونفس قاعدة بيانات **Firestore** (`ai-studio-android-embergo-ca596986-b4a2-4dd7-b0f0-d697c1951b79`) التي يستخدمها تطبيق Android الأصلي.

> لم يتم إنشاء قاعدة بيانات جديدة أو Backend بديل، ولم يتم تعديل أي ملفات في تطبيق Android (`app/`, `build.gradle.kts`, `settings.gradle.kts`, `firestore.rules`, `functions/`).

## 1. الإعداد المحلي (Local Setup)

1. ادخل إلى المجلد:
   ```bash
   cd pwa
   npm install
   ```
2. انسخ ملف البيئة وأضف بيانات تطبيق الويب من Firebase Console:
   ```bash
   cp .env.example .env.local
   ```
   المتغيرات المطلوبة:
   - `VITE_FIREBASE_API_KEY`
   - `VITE_FIREBASE_AUTH_DOMAIN`
   - `VITE_FIREBASE_PROJECT_ID` (`gen-lang-client-0890888981`)
   - `VITE_FIREBASE_STORAGE_BUCKET` (`gen-lang-client-0890888981.firebasestorage.app`)
   - `VITE_FIREBASE_MESSAGING_SENDER_ID` (`412274295467`)
   - `VITE_FIREBASE_APP_ID`
   - `VITE_FIRESTORE_DATABASE_ID` (`ai-studio-android-embergo-ca596986-b4a2-4dd7-b0f0-d697c1951b79`)
   - `VITE_FIREBASE_VAPID_KEY` (اختياري — لتفعيل Web Push)

3. في **Firebase Console → Authentication → Settings → Authorized domains** أضف نطاقات التشغيل:
   - `localhost` (للتجربة المحلية)
   - نطاق Cloudflare Pages (`cargo-pwa.pages.dev` أو نطاقك المخصص)

4. التشغيل والبناء والفحص:
   ```bash
   npm run dev
   npm run typecheck
   npm test
   npm run build
   ```

## 2. النشر على Cloudflare Pages (Static HTTPS + Preview)

- **Root directory:** `pwa`
- **Build command:** `npm run build`
- **Build output directory:** `dist`
- **Environment variables:** أضف نفس متغيرات `VITE_FIREBASE_*` في إعدادات Cloudflare Pages.
- يتم تطبيق ترويسات الأمان (`CSP`, `HSTS`, `nosniff`, `Referrer-Policy`, `Permissions-Policy`) تلقائياً عبر `public/_headers` وتوجيه SPA عبر `public/_redirects`.

## 3. إدارة التحديثات (Update Matrix)

| نوع التحديث | يحتاج APK جديد؟ | يحتاج نشر PWA؟ | يحتاج تعديل Firebase؟ |
| --- | --- | --- | --- |
| تعديل واجهة الويب فقط | لا | نعم (تحديث `version` و`CACHE_VERSION`) | لا |
| تعديل واجهة Android فقط | نعم | لا | لا |
| تعديل الأسعار / الثيم / رسالة الصيانة | لا | لا | تحديث من لوحة الإدارة |
| تغيير Backend أو قواعد الأمان | حسب التوافق | حسب التوافق | نعم (بموافقة صريحة فقط) |

## 4. فروق الإشعارات بين المنصات

- **Android APK:** يستخدم FCM Native (`channelId: cargo_alerts`) ويعمل في الخلفية دائماً.
- **Android Chrome & Desktop (PWA):** يدعم Web Push عبر `firebase-messaging-sw.js` بعد منح الإذن وتهيئة `VITE_FIREBASE_VAPID_KEY`.
- **iOS Safari (PWA):** يتطلب iOS 16.4+ وتثبيت التطبيق أولاً عبر **Share → Add to Home Screen** قبل تفعيل إشعارات Web Push.

## 5. أوامر Git (إنشاء فرع `feature/pwa-web`)

لأن بيئة العمل الحالية لا تحتوي على مجلد `.git`، نفّذ الأوامر التالية محلياً داخل الـ Repository الأصلي:

```bash
git checkout -b feature/pwa-web
git add pwa/ .github/workflows/pwa-ci.yml
git commit -m "feat(pwa): add standalone Cargo Web/PWA sharing Firebase backend"
git push -u origin feature/pwa-web
```
