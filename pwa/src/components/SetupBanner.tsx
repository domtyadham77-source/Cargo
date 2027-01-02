import { AlertTriangle, ExternalLink } from 'lucide-react';
import { FIRESTORE_DATABASE_ID, missingConfigKeys } from '../config/firebase.ts';
import type { AppLang } from '../i18n/strings.ts';

interface SetupBannerProps {
  lang: AppLang;
  onToggleLang: () => void;
}

export function SetupBanner({ lang, onToggleLang }: SetupBannerProps) {
  const isAr = lang === 'ar';
  return (
    <div className="auth-page" dir={isAr ? 'rtl' : 'ltr'}>
      <div className="auth-card stack" style={{ gap: 16 }}>
        <div className="row-between">
          <div className="row">
            <picture>
              <source srcSet="/icons/icon-192.webp" type="image/webp" />
              <img
                src="/icons/icon-192.png"
                alt="Cargo"
                width={40}
                height={40}
                decoding="async"
                style={{ borderRadius: 12 }}
              />
            </picture>
            <div>
              <div style={{ fontWeight: 800, fontSize: 18 }}>Cargo Web / PWA</div>
              <div className="small muted">
                {isAr ? 'إعداد الاتصال بنفس قاعدة بيانات التطبيق' : 'Shared Firebase configuration required'}
              </div>
            </div>
          </div>
          <button className="chip" type="button" onClick={onToggleLang}>
            {isAr ? 'EN' : 'عربي'}
          </button>
        </div>

        <div
          className="card stack"
          style={{ borderColor: 'rgba(255,176,32,0.45)', background: 'rgba(255,176,32,0.08)' }}
        >
          <div className="row" style={{ color: '#fcd34d', fontWeight: 700 }}>
            <AlertTriangle size={18} />
            <span>
              {isAr
                ? 'بيانات Firebase Web غير مضافة بعد في البيئة'
                : 'Firebase Web environment variables are missing'}
            </span>
          </div>
          <p className="small muted" style={{ margin: 0, lineHeight: 1.6 }}>
            {isAr
              ? 'النسخة دي بتتصل مباشرة بنفس Firebase Auth ونفس قاعدة بيانات Firestore المستخدمة في تطبيق Android الأصلي. أضف المتغيرات التالية في ملف pwa/.env.local أو في إعدادات Cloudflare Pages ثم أعد البناء:'
              : 'This PWA connects directly to the exact same Firebase Auth and Firestore database as the native Android app. Add these variables in pwa/.env.local or Cloudflare Pages Environment Variables, then rebuild:'}
          </p>
          <ul style={{ margin: 0, paddingInlineStart: 18, fontSize: 13 }}>
            {missingConfigKeys.map((k) => (
              <li key={k} style={{ marginBottom: 4, direction: 'ltr', textAlign: 'start' }}>
                <code>{k}</code>
              </li>
            ))}
          </ul>
          <div className="small muted" style={{ direction: 'ltr', textAlign: 'start' }}>
            <div>Database ID: <code>{FIRESTORE_DATABASE_ID}</code></div>
          </div>
        </div>

        <div className="small muted" style={{ lineHeight: 1.6 }}>
          {isAr
            ? 'لا يتم تخزين أي مفاتيح سرية داخل الكود. يمكنك نسخ الملف pwa/.env.example إلى pwa/.env.local وإضافة قيم تطبيق الويب من Firebase Console.'
            : 'No secrets are hardcoded in source code. Copy pwa/.env.example to pwa/.env.local and fill in your Firebase Web App values from Firebase Console.'}
        </div>

        <a
          className="btn-primary"
          href="https://console.firebase.google.com/project/gen-lang-client-0890888981/settings/general"
          target="_blank"
          rel="noopener noreferrer"
          style={{ textDecoration: 'none' }}
        >
          <span>{isAr ? 'فتح إعدادات Firebase Console' : 'Open Firebase Console'}</span>
          <ExternalLink size={16} />
        </a>
      </div>
    </div>
  );
}
