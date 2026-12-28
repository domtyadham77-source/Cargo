import { useEffect, useState } from 'react';
import { Bell, RefreshCw, Shield } from 'lucide-react';
import { statusLabel, type AppLang } from '../i18n/strings.ts';
import {
  fetchAdminSnapshot,
  savePricingConfig,
  saveReleaseConfig,
  saveThemeConfig,
  sendAdminNotification,
} from '../services/repository.ts';
import {
  displayFare,
  type AppReleaseConfig,
  type AppThemeId,
  type PricingConfig,
  type Ride,
} from '../types/models.ts';

interface AdminPanelProps {
  pricing: PricingConfig;
  release: AppReleaseConfig;
  activeTheme: AppThemeId;
  lang: AppLang;
  onNotify: (msg: string) => void;
}

export function AdminPanel({
  pricing,
  release,
  activeTheme,
  lang,
  onNotify,
}: AdminPanelProps) {
  const isAr = lang === 'ar';
  const [usersCount, setUsersCount] = useState(0);
  const [rides, setRides] = useState<Ride[]>([]);
  const [loading, setLoading] = useState(true);
  const [priceDraft, setPriceDraft] = useState(pricing);
  const [releaseDraft, setReleaseDraft] = useState(release);
  const [notifTitle, setNotifTitle] = useState('');
  const [notifBody, setNotifBody] = useState('');
  const [busy, setBusy] = useState(false);

  useEffect(() => setPriceDraft(pricing), [pricing]);
  useEffect(() => setReleaseDraft(release), [release]);

  async function refresh() {
    setLoading(true);
    try {
      const snap = await fetchAdminSnapshot();
      setUsersCount(snap.usersCount);
      setRides(snap.rides);
    } catch {
      onNotify(isAr ? 'تعذر تحميل بيانات الإدارة.' : 'Failed to load admin snapshot.');
    } finally {
      setLoading(false);
    }
  }

  useEffect(() => {
    void refresh();
  }, []);

  async function handleSavePricing() {
    setBusy(true);
    try {
      await savePricingConfig(priceDraft);
      onNotify(isAr ? 'تم حفظ التسعير.' : 'Pricing saved.');
    } catch {
      onNotify(isAr ? 'خطأ أثناء حفظ التسعير.' : 'Failed to save pricing.');
    } finally {
      setBusy(false);
    }
  }

  async function handleSaveRelease() {
    setBusy(true);
    try {
      await saveReleaseConfig(releaseDraft);
      onNotify(isAr ? 'تم تحديث إعدادات الإصدار.' : 'Release config saved.');
    } catch (err) {
      if ((err as Error).message === 'INVALID_UPDATE_URL') {
        onNotify(isAr ? 'رابط التحديث يجب أن يبدأ بـ https://' : 'Update URL must use https://');
      } else {
        onNotify(isAr ? 'خطأ أثناء حفظ الإصدار.' : 'Failed to save release config.');
      }
    } finally {
      setBusy(false);
    }
  }

  async function handleBroadcast() {
    if (!notifTitle.trim() || !notifBody.trim()) return;
    setBusy(true);
    try {
      await sendAdminNotification(notifTitle.trim(), notifBody.trim());
      setNotifTitle('');
      setNotifBody('');
      onNotify(isAr ? 'تم إرسال الإشعار لجميع المستخدمين.' : 'Notification broadcast sent.');
    } catch {
      onNotify(isAr ? 'تعذر إرسال الإشعار.' : 'Failed to send notification.');
    } finally {
      setBusy(false);
    }
  }

  return (
    <div className="scroll-page stack" style={{ gap: 14 }} dir={isAr ? 'rtl' : 'ltr'}>
      <div className="row-between">
        <div className="row">
          <Shield size={22} color="var(--accent)" />
          <h2 style={{ margin: 0, fontSize: 22 }}>{isAr ? 'لوحة الإدارة' : 'Admin Panel'}</h2>
        </div>
        <button type="button" className="btn-icon" onClick={refresh} aria-label="Refresh">
          <RefreshCw size={16} />
        </button>
      </div>

      <div className="grid-2">
        <div className="card">
          <div className="small muted">{isAr ? 'المستخدمون' : 'Users'}</div>
          <div style={{ fontWeight: 900, fontSize: 24 }}>{loading ? '…' : usersCount}</div>
        </div>
        <div className="card">
          <div className="small muted">{isAr ? 'آخر الرحلات' : 'Recent rides'}</div>
          <div style={{ fontWeight: 900, fontSize: 24 }}>{loading ? '…' : rides.length}</div>
        </div>
      </div>

      {/* Theme */}
      <div className="card stack" style={{ gap: 10 }}>
        <div style={{ fontWeight: 700 }}>{isAr ? 'الثيم الموسمي' : 'Seasonal theme'}</div>
        <div className="grid-2">
          {(['standard', 'ramadan', 'eid_fitr', 'eid_adha'] as AppThemeId[]).map((t) => (
            <button
              key={t}
              type="button"
              className={`chip ${activeTheme === t ? 'active' : ''}`}
              onClick={() => {
                void saveThemeConfig(t).then(() =>
                  onNotify(isAr ? 'تم تغيير الثيم.' : 'Theme updated.'),
                );
              }}
            >
              {t}
            </button>
          ))}
        </div>
      </div>

      {/* Pricing */}
      <div className="card stack" style={{ gap: 10 }}>
        <div style={{ fontWeight: 700 }}>{isAr ? 'التسعير' : 'Pricing config'}</div>
        <div className="grid-2">
          <label className="stack small" style={{ gap: 4 }}>
            <span className="muted">Base Fare</span>
            <input
              className="input"
              type="number"
              value={priceDraft.baseFare}
              onChange={(e) => setPriceDraft({ ...priceDraft, baseFare: Number(e.target.value) })}
            />
          </label>
          <label className="stack small" style={{ gap: 4 }}>
            <span className="muted">Per Km</span>
            <input
              className="input"
              type="number"
              step="0.5"
              value={priceDraft.perKmRate}
              onChange={(e) => setPriceDraft({ ...priceDraft, perKmRate: Number(e.target.value) })}
            />
          </label>
          <label className="stack small" style={{ gap: 4 }}>
            <span className="muted">Min Fare</span>
            <input
              className="input"
              type="number"
              value={priceDraft.minFare}
              onChange={(e) => setPriceDraft({ ...priceDraft, minFare: Number(e.target.value) })}
            />
          </label>
          <label className="stack small" style={{ gap: 4 }}>
            <span className="muted">Max Fare</span>
            <input
              className="input"
              type="number"
              value={priceDraft.maxFare}
              onChange={(e) => setPriceDraft({ ...priceDraft, maxFare: Number(e.target.value) })}
            />
          </label>
        </div>
        <button type="button" className="btn-primary" disabled={busy} onClick={handleSavePricing}>
          {isAr ? 'حفظ التسعير' : 'Save Pricing'}
        </button>
      </div>

      {/* Releases */}
      <div className="card stack" style={{ gap: 10 }}>
        <div style={{ fontWeight: 700 }}>
          {isAr ? 'التحديثات والإصدارات (Android APK)' : 'Releases & Updates'}
        </div>
        <div className="grid-2">
          <input
            className="input"
            type="number"
            placeholder="Latest versionCode"
            value={releaseDraft.latestVersionCode}
            onChange={(e) =>
              setReleaseDraft({ ...releaseDraft, latestVersionCode: Number(e.target.value) })
            }
          />
          <input
            className="input"
            type="number"
            placeholder="Min supported"
            value={releaseDraft.minSupportedVersionCode}
            onChange={(e) =>
              setReleaseDraft({ ...releaseDraft, minSupportedVersionCode: Number(e.target.value) })
            }
          />
        </div>
        <input
          className="input"
          placeholder="Latest version name (e.g. 1.3)"
          value={releaseDraft.latestVersionName}
          onChange={(e) => setReleaseDraft({ ...releaseDraft, latestVersionName: e.target.value })}
        />
        <input
          className="input"
          placeholder="https://... update URL"
          value={releaseDraft.updateUrl}
          onChange={(e) => setReleaseDraft({ ...releaseDraft, updateUrl: e.target.value })}
        />
        <label className="row small">
          <input
            type="checkbox"
            checked={releaseDraft.maintenanceMode}
            onChange={(e) =>
              setReleaseDraft({ ...releaseDraft, maintenanceMode: e.target.checked })
            }
          />
          <span>{isAr ? 'تفعيل وضع الصيانة' : 'Enable maintenance mode'}</span>
        </label>
        <button type="button" className="btn-primary" disabled={busy} onClick={handleSaveRelease}>
          {isAr ? 'حفظ إعدادات الإصدار' : 'Save Release Config'}
        </button>
      </div>

      {/* Broadcast */}
      <div className="card stack" style={{ gap: 10 }}>
        <div className="row" style={{ fontWeight: 700 }}>
          <Bell size={16} />
          <span>{isAr ? 'إشعار عام لجميع المستخدمين' : 'Broadcast notification'}</span>
        </div>
        <input
          className="input"
          placeholder={isAr ? 'العنوان' : 'Title'}
          value={notifTitle}
          maxLength={80}
          onChange={(e) => setNotifTitle(e.target.value)}
        />
        <input
          className="input"
          placeholder={isAr ? 'نص الرسالة' : 'Message body'}
          value={notifBody}
          maxLength={300}
          onChange={(e) => setNotifBody(e.target.value)}
        />
        <button
          type="button"
          className="btn-primary"
          disabled={busy || !notifTitle.trim() || !notifBody.trim()}
          onClick={handleBroadcast}
        >
          {isAr ? 'إرسال الإشعار' : 'Send Broadcast'}
        </button>
      </div>

      {/* Recent Rides */}
      <div className="card stack" style={{ gap: 8 }}>
        <div style={{ fontWeight: 700 }}>{isAr ? 'أحدث الرحلات' : 'Latest rides'}</div>
        {rides.slice(0, 10).map((r) => (
          <div
            key={r.id}
            className="row-between small"
            style={{ borderBottom: '1px solid var(--border)', paddingBottom: 8 }}
          >
            <div>
              <div style={{ fontWeight: 700 }}>{r.riderName}</div>
              <div className="muted">
                {r.pickupName} → {r.dropoffName}
              </div>
            </div>
            <div style={{ textAlign: 'end' }}>
              <div style={{ fontWeight: 700 }}>{displayFare(r)}</div>
              <div className="muted">{statusLabel(r.status, lang)}</div>
            </div>
          </div>
        ))}
      </div>
    </div>
  );
}
