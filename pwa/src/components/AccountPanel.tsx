import { useState } from 'react';
import { signOut } from 'firebase/auth';
import {
  Bell,
  CarFront,
  Download,
  Globe,
  LogOut,
  RefreshCw,
  Shield,
  Smartphone,
} from 'lucide-react';
import { auth } from '../config/firebase.ts';
import type { AppLang } from '../i18n/strings.ts';
import {
  applyPendingUpdate,
  clearAppCacheAndReload,
  enableWebPush,
  isIosSafari,
  isStandalonePwa,
  webPushCapability,
  type BeforeInstallPromptEvent,
} from '../services/pwa.ts';
import { updateProfileFields } from '../services/repository.ts';
import {
  canSwitchDualAccounts,
  PWA_APP_VERSION,
  PWA_BUILD_TIME,
  type AppReleaseConfig,
  type UserProfile,
  type UserRole,
} from '../types/models.ts';

interface AccountPanelProps {
  profile: UserProfile;
  role: UserRole;
  lang: AppLang;
  isAdmin: boolean;
  release: AppReleaseConfig;
  installPrompt: BeforeInstallPromptEvent | null;
  updateReady: boolean;
  swRegistration: ServiceWorkerRegistration | null;
  onToggleLang: () => void;
  onSwitchRole: (next: UserRole) => void;
  onClearInstallPrompt: () => void;
  onNotify: (msg: string) => void;
}

export function AccountPanel({
  profile,
  role,
  lang,
  isAdmin,
  release,
  installPrompt,
  updateReady,
  swRegistration,
  onToggleLang,
  onSwitchRole,
  onClearInstallPrompt,
  onNotify,
}: AccountPanelProps) {
  const isAr = lang === 'ar';
  const [name, setName] = useState(profile.displayName);
  const [mobile, setMobile] = useState(profile.mobileNumber);
  const [saving, setSaving] = useState(false);
  const [pushBusy, setPushBusy] = useState(false);

  const cap = webPushCapability();
  const iosSafari = isIosSafari();
  const standalone = isStandalonePwa();

  async function handleSaveProfile() {
    setSaving(true);
    try {
      await updateProfileFields({ displayName: name.trim(), mobileNumber: mobile.trim() });
      onNotify(isAr ? 'تم حفظ التعديلات.' : 'Profile saved.');
    } catch {
      onNotify(isAr ? 'تعذر حفظ التعديلات.' : 'Failed to save profile.');
    } finally {
      setSaving(false);
    }
  }

  async function handleInstallClick() {
    if (!installPrompt) return;
    await installPrompt.prompt();
    const res = await installPrompt.userChoice;
    if (res.outcome === 'accepted') {
      onNotify(isAr ? 'تم تثبيت تطبيق Cargo!' : 'Cargo installed!');
    }
    onClearInstallPrompt();
  }

  async function handleEnablePush() {
    setPushBusy(true);
    try {
      const token = await enableWebPush();
      if (token) {
        await updateProfileFields({ fcmToken: token });
        onNotify(isAr ? 'تم تفعيل إشعارات المتصفح.' : 'Web push enabled.');
      } else {
        onNotify(
          isAr
            ? 'تعذر التفعيل — تحقق من إذن الإشعارات أو مفتاح VAPID.'
            : 'Could not enable push notifications.',
        );
      }
    } catch {
      onNotify(isAr ? 'تعذر تفعيل الإشعارات حالياً.' : 'Push activation failed.');
    } finally {
      setPushBusy(false);
    }
  }

  return (
    <div className="scroll-page stack" style={{ gap: 14 }} dir={isAr ? 'rtl' : 'ltr'}>
      <h2 style={{ margin: 0, fontSize: 22 }}>{isAr ? 'حسابي' : 'Account'}</h2>

      <div className="card stack" style={{ gap: 10 }}>
        <div className="row-between">
          <div>
            <div style={{ fontWeight: 800, fontSize: 18 }}>{profile.displayName}</div>
            <div className="small muted">{profile.email}</div>
          </div>
          <span className="pill">
            {isAdmin ? (
              <>
                <Shield size={13} />
                Admin
              </>
            ) : role === 'DRIVER' ? (
              isAr ? 'كابتن' : 'Captain'
            ) : isAr ? (
              'راكب'
            ) : (
              'Rider'
            )}
          </span>
        </div>

        {(canSwitchDualAccounts(profile) || isAdmin) && (
          <div
            className="stack"
            style={{
              gap: 8,
              padding: 16,
              borderRadius: 18,
              background: 'linear-gradient(135deg, #1d4ed8 0%, #2563eb 55%, #1e3a8a 100%)',
              border: '1px solid rgba(96, 165, 250, 0.35)',
            }}
          >
            <div style={{ fontWeight: 800, fontSize: 15, color: '#fff' }}>
              {role === 'RIDER'
                ? isAr
                  ? 'انطلق واكسب مع Cargo'
                  : 'Drive & Earn'
                : isAr
                  ? 'العودة لوضع الراكب'
                  : 'Ride with Cargo'}
            </div>
            <button
              type="button"
              className="btn-primary"
              style={{ width: '100%' }}
              onClick={() => onSwitchRole(role === 'RIDER' ? 'DRIVER' : 'RIDER')}
            >
              <CarFront size={16} />
              <span>
                {role === 'RIDER'
                  ? isAr
                    ? 'التبديل إلى حساب الكابتن'
                    : 'Switch to Captain mode'
                  : isAr
                    ? 'التبديل إلى حساب الراكب'
                    : 'Switch to Rider mode'}
              </span>
            </button>
          </div>
        )}
      </div>

      {/* Edit basic info */}
      <div className="card stack" style={{ gap: 10 }}>
        <div style={{ fontWeight: 700 }}>{isAr ? 'البيانات الأساسية' : 'Profile details'}</div>
        <input
          className="input"
          value={name}
          onChange={(e) => setName(e.target.value)}
          placeholder={isAr ? 'الاسم الكامل' : 'Full name'}
        />
        <input
          className="input"
          value={mobile}
          onChange={(e) => setMobile(e.target.value)}
          placeholder={isAr ? 'رقم الموبايل' : 'Mobile number'}
        />
        <button className="btn-primary" type="button" onClick={handleSaveProfile} disabled={saving}>
          {saving ? (isAr ? 'جاري الحفظ...' : 'Saving...') : isAr ? 'حفظ التعديلات' : 'Save changes'}
        </button>
      </div>

      {/* Install PWA */}
      <div className="card stack" style={{ gap: 10 }}>
        <div className="row" style={{ fontWeight: 700 }}>
          <Smartphone size={18} color="var(--accent)" />
          <span>{isAr ? 'تثبيت تطبيق الويب (PWA)' : 'Install Web App (PWA)'}</span>
        </div>
        {standalone ? (
          <div className="small muted">
            {isAr ? 'التطبيق مثبت ويعمل بوضع Standalone.' : 'Running as an installed standalone app.'}
          </div>
        ) : installPrompt ? (
          <button type="button" className="btn-primary" onClick={handleInstallClick}>
            <Download size={16} />
            <span>{isAr ? 'إضافة Cargo للشاشة الرئيسية' : 'Add Cargo to Home Screen'}</span>
          </button>
        ) : iosSafari ? (
          <div className="small muted" style={{ lineHeight: 1.6 }}>
            {isAr
              ? 'على iPhone / Safari: اضغط زر المشاركة (Share) أسفل الشاشة ثم اختر "Add to Home Screen" لتثبيت Cargo كـ تطبيق مستقل.'
              : 'On iPhone Safari: tap Share, then select "Add to Home Screen" to install Cargo.'}
          </div>
        ) : (
          <div className="small muted">
            {isAr
              ? 'يمكنك تثبيت Cargo من قائمة المتصفح (Add to Home Screen / Install app).'
              : 'Install Cargo from your browser menu.'}
          </div>
        )}
      </div>

      {/* Push Notifications */}
      <div className="card stack" style={{ gap: 10 }}>
        <div className="row" style={{ fontWeight: 700 }}>
          <Bell size={18} color="var(--azure)" />
          <span>{isAr ? 'الإشعارات' : 'Notifications'}</span>
        </div>
        {cap.requiresInstallOnIos ? (
          <div className="small muted" style={{ lineHeight: 1.6 }}>
            {isAr
              ? 'على iOS 16.4+، يجب أولاً تثبيت التطبيق على الشاشة الرئيسية لتفعيل إشعارات الويب.'
              : 'On iOS 16.4+, add Cargo to the Home Screen first to enable Web Push.'}
          </div>
        ) : !cap.supported ? (
          <div className="small muted">
            {isAr ? 'المتصفح الحالي لا يدعم إشعارات Web Push.' : 'Web Push is not supported in this browser.'}
          </div>
        ) : !cap.hasVapidKey ? (
          <div className="small muted" style={{ lineHeight: 1.6 }}>
            {isAr
              ? 'إشعارات الويب جاهزة للتفعيل بمجرد إضافة مفتاح VITE_FIREBASE_VAPID_KEY من Firebase Console.'
              : 'Web Push activates once VITE_FIREBASE_VAPID_KEY is configured.'}
          </div>
        ) : (
          <button
            type="button"
            className="btn-secondary"
            disabled={pushBusy || cap.permission === 'granted'}
            onClick={handleEnablePush}
          >
            {cap.permission === 'granted'
              ? isAr
                ? 'الإشعارات مفعّلة ✓'
                : 'Notifications enabled ✓'
              : pushBusy
                ? isAr
                  ? 'جاري التفعيل...'
                  : 'Enabling...'
                : isAr
                  ? 'تفعيل إشعارات الرحلات'
                  : 'Enable trip notifications'}
          </button>
        )}
      </div>

      {/* Language & Updates */}
      <div className="card stack" style={{ gap: 10 }}>
        <button type="button" className="btn-secondary" onClick={onToggleLang}>
          <Globe size={16} />
          <span>{isAr ? 'Switch to English (LTR)' : 'التحويل إلى العربية (RTL)'}</span>
        </button>

        <div className="row-between small muted">
          <span>
            {isAr ? 'إصدار الويب:' : 'Web version:'} v{PWA_APP_VERSION}
          </span>
          <span>
            {isAr ? 'إصدار Android:' : 'Latest Android:'} v{release.latestVersionName}
          </span>
        </div>
        {PWA_BUILD_TIME && (
          <div className="small muted" style={{ direction: 'ltr', textAlign: 'start' }}>
            Build: {PWA_BUILD_TIME}
          </div>
        )}

        {updateReady ? (
          <button
            type="button"
            className="btn-success"
            onClick={() => applyPendingUpdate(swRegistration)}
          >
            <RefreshCw size={16} />
            <span>{isAr ? 'تحديث جديد متاح — اضغط للتحديث' : 'Update ready — Reload now'}</span>
          </button>
        ) : (
          <button type="button" className="btn-secondary" onClick={clearAppCacheAndReload}>
            <RefreshCw size={16} />
            <span>{isAr ? 'تحديث الكاش وإعادة التحميل' : 'Refresh cache & reload'}</span>
          </button>
        )}
      </div>

      <button
        type="button"
        className="btn-danger"
        onClick={() => {
          if (auth) void signOut(auth);
        }}
      >
        <LogOut size={16} />
        <span>{isAr ? 'تسجيل الخروج' : 'Sign out'}</span>
      </button>
    </div>
  );
}
