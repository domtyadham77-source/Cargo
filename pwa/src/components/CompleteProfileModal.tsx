import { useState, type FormEvent } from 'react';
import { UserCheck } from 'lucide-react';
import type { AppLang } from '../i18n/strings.ts';
import { updateProfileFields } from '../services/repository.ts';
import type { UserProfile } from '../types/models.ts';

interface CompleteProfileModalProps {
  profile: UserProfile;
  lang: AppLang;
  onNotify: (msg: string) => void;
}

export function CompleteProfileModal({ profile, lang, onNotify }: CompleteProfileModalProps) {
  const isAr = lang === 'ar';
  const [name, setName] = useState(
    profile.displayName === 'Cargo Rider' || profile.displayName === 'Cargo User'
      ? ''
      : profile.displayName,
  );
  const [mobile, setMobile] = useState(profile.mobileNumber);
  const [busy, setBusy] = useState(false);
  const [error, setError] = useState('');

  async function handleSave(e: FormEvent) {
    e.preventDefault();
    setError('');
    if (name.trim().length < 3) {
      setError(isAr ? 'أدخل الاسم الكامل (3 أحرف على الأقل).' : 'Enter at least 3 characters.');
      return;
    }
    if (mobile.replace(/\D/g, '').length < 10) {
      setError(isAr ? 'أدخل رقم موبايل صحيح.' : 'Enter a valid mobile number.');
      return;
    }
    setBusy(true);
    try {
      await updateProfileFields({
        displayName: name.trim(),
        mobileNumber: mobile.trim(),
      });
      onNotify(isAr ? 'تم تحديث بياناتك بنجاح.' : 'Profile updated.');
    } catch {
      setError(isAr ? 'تعذر حفظ البيانات. حاول مرة أخرى.' : 'Failed to save profile.');
    } finally {
      setBusy(false);
    }
  }

  return (
    <div className="modal-backdrop" dir={isAr ? 'rtl' : 'ltr'}>
      <form className="modal-card stack" style={{ gap: 14 }} onSubmit={handleSave}>
        <div className="row">
          <div
            style={{
              width: 44,
              height: 44,
              borderRadius: 14,
              background: 'rgba(255,90,31,0.16)',
              display: 'flex',
              alignItems: 'center',
              justifyContent: 'center',
              color: 'var(--accent)',
            }}
          >
            <UserCheck size={22} />
          </div>
          <div>
            <div style={{ fontWeight: 800, fontSize: 18 }}>
              {isAr ? 'أكمل بيانات حسابك' : 'Complete your profile'}
            </div>
            <div className="small muted">
              {isAr
                ? 'مطلوب للتواصل مع الكابتن أو الراكب أثناء الرحلات.'
                : 'Required so captains and riders can coordinate trips.'}
            </div>
          </div>
        </div>

        <label className="stack" style={{ gap: 6 }}>
          <span className="small muted">{isAr ? 'الاسم الكامل' : 'Full name'}</span>
          <input
            className="input"
            value={name}
            onChange={(e) => setName(e.target.value)}
            placeholder={isAr ? 'مثال: أحمد محمد' : 'e.g. Ahmed Mohamed'}
            required
          />
        </label>

        <label className="stack" style={{ gap: 6 }}>
          <span className="small muted">{isAr ? 'رقم الموبايل' : 'Mobile number'}</span>
          <input
            className="input"
            type="tel"
            value={mobile}
            onChange={(e) => setMobile(e.target.value)}
            placeholder="010xxxxxxxx"
            required
          />
        </label>

        {error && (
          <div className="small" style={{ color: '#fca5a5' }}>
            {error}
          </div>
        )}

        <button className="btn-primary" type="submit" disabled={busy}>
          {busy ? (isAr ? 'جاري الحفظ...' : 'Saving...') : isAr ? 'حفظ والمتابعة' : 'Save & Continue'}
        </button>
      </form>
    </div>
  );
}
