import { useState, type FormEvent } from 'react';
import {
  createUserWithEmailAndPassword,
  GoogleAuthProvider,
  sendPasswordResetEmail,
  signInWithEmailAndPassword,
  signInWithPopup,
  signInWithRedirect,
  updateProfile,
} from 'firebase/auth';
import { CarFront, LogIn, Mail, ShieldCheck, UserPlus } from 'lucide-react';
import { auth } from '../config/firebase.ts';
import { formatAuthError, type AppLang } from '../i18n/strings.ts';
import { ensureUserProfile } from '../services/repository.ts';
import type { UserRole } from '../types/models.ts';

interface AuthScreenProps {
  lang: AppLang;
  onToggleLang: () => void;
  onNotify: (message: string) => void;
}

export function AuthScreen({ lang, onToggleLang, onNotify }: AuthScreenProps) {
  const isAr = lang === 'ar';
  const [mode, setMode] = useState<'login' | 'signup' | 'reset'>('login');
  const [email, setEmail] = useState('');
  const [password, setPassword] = useState('');
  const [fullName, setFullName] = useState('');
  const [mobile, setMobile] = useState('');
  const [role, setRole] = useState<UserRole>('RIDER');
  const [busy, setBusy] = useState(false);
  const [error, setError] = useState('');

  async function handleEmailSubmit(e: FormEvent) {
    e.preventDefault();
    if (!auth) return;
    setError('');
    const cleanEmail = email.trim();
    if (!cleanEmail) {
      setError(isAr ? 'أدخل البريد الإلكتروني.' : 'Enter your email address.');
      return;
    }

    setBusy(true);
    try {
      if (mode === 'reset') {
        await sendPasswordResetEmail(auth, cleanEmail);
        onNotify(
          isAr
            ? 'تم إرسال رابط إعادة تعيين كلمة المرور إلى بريدك الإلكتروني.'
            : 'Password reset link sent to your email.',
        );
        setMode('login');
        return;
      }

      if (mode === 'login') {
        const cred = await signInWithEmailAndPassword(auth, cleanEmail, password);
        await ensureUserProfile({
          uid: cred.user.uid,
          displayName: cred.user.displayName || cleanEmail.split('@')[0] || 'Cargo Rider',
          email: cred.user.email || cleanEmail,
          photoUrl: cred.user.photoURL || '',
        });
        return;
      }

      if (fullName.trim().length < 3) {
        setError(isAr ? 'أدخل اسمك الكامل (3 أحرف على الأقل).' : 'Enter your full name (min 3 characters).');
        return;
      }
      if (mobile.replace(/\D/g, '').length < 10) {
        setError(isAr ? 'أدخل رقم موبايل صحيح.' : 'Enter a valid mobile number.');
        return;
      }
      if (password.length < 6) {
        setError(isAr ? 'كلمة المرور 6 أحرف على الأقل.' : 'Password must be at least 6 characters.');
        return;
      }

      const cred = await createUserWithEmailAndPassword(auth, cleanEmail, password);
      await updateProfile(cred.user, { displayName: fullName.trim() });
      await ensureUserProfile({
        uid: cred.user.uid,
        displayName: fullName.trim(),
        email: cred.user.email || cleanEmail,
        mobileNumber: mobile.trim(),
        preferredRole: role,
      });
      onNotify(isAr ? 'تم إنشاء حسابك بنجاح!' : 'Account created successfully!');
    } catch (err) {
      const code = (err as { code?: string }).code ?? '';
      setError(formatAuthError(code, lang));
    } finally {
      setBusy(false);
    }
  }

  async function handleGoogleSignIn() {
    if (!auth) return;
    setError('');
    setBusy(true);
    const provider = new GoogleAuthProvider();
    provider.setCustomParameters({ prompt: 'select_account' });
    try {
      const cred = await signInWithPopup(auth, provider);
      await ensureUserProfile({
        uid: cred.user.uid,
        displayName: cred.user.displayName || 'Cargo Rider',
        email: cred.user.email || '',
        photoUrl: cred.user.photoURL || '',
      });
    } catch (err) {
      const code = (err as { code?: string }).code ?? '';
      if (code === 'auth/popup-blocked') {
        try {
          await signInWithRedirect(auth, provider);
          return;
        } catch (redirectErr) {
          setError(formatAuthError((redirectErr as { code?: string }).code ?? '', lang));
        }
      } else {
        setError(formatAuthError(code, lang));
      }
    } finally {
      setBusy(false);
    }
  }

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
                width={48}
                height={48}
                decoding="async"
                style={{ borderRadius: 14, border: '1px solid var(--border)' }}
              />
            </picture>
            <div>
              <div style={{ fontWeight: 900, fontSize: 22 }}>Cargo</div>
              <div className="small muted">
                {isAr
                  ? 'المستقبل · الشروق · العبور · مدينتي'
                  : 'Mostakbal · Shorouk · Obour · Madinaty'}
              </div>
            </div>
          </div>
          <button className="chip" type="button" onClick={onToggleLang}>
            {isAr ? 'EN' : 'عربي'}
          </button>
        </div>

        <div className="grid-2" style={{ background: 'var(--bg)', padding: 4, borderRadius: 14 }}>
          <button
            type="button"
            className={`chip ${mode === 'login' ? 'active' : ''}`}
            style={{ border: 'none' }}
            onClick={() => {
              setMode('login');
              setError('');
            }}
          >
            <LogIn size={16} />
            <span>{isAr ? 'تسجيل الدخول' : 'Sign In'}</span>
          </button>
          <button
            type="button"
            className={`chip ${mode === 'signup' ? 'active' : ''}`}
            style={{ border: 'none' }}
            onClick={() => {
              setMode('signup');
              setError('');
            }}
          >
            <UserPlus size={16} />
            <span>{isAr ? 'حساب جديد' : 'Sign Up'}</span>
          </button>
        </div>

        <form className="stack" onSubmit={handleEmailSubmit} style={{ gap: 12 }}>
          {mode === 'signup' && (
            <>
              <div className="grid-2">
                <button
                  type="button"
                  className={`chip ${role === 'RIDER' ? 'active' : ''}`}
                  onClick={() => setRole('RIDER')}
                >
                  <span>{isAr ? 'راكب' : 'Rider'}</span>
                </button>
                <button
                  type="button"
                  className={`chip ${role === 'DRIVER' ? 'active' : ''}`}
                  onClick={() => setRole('DRIVER')}
                >
                  <CarFront size={15} />
                  <span>{isAr ? 'كابتن' : 'Captain'}</span>
                </button>
              </div>
              <input
                className="input"
                type="text"
                placeholder={isAr ? 'الاسم الكامل' : 'Full name'}
                value={fullName}
                onChange={(e) => setFullName(e.target.value)}
                autoComplete="name"
                required
              />
              <input
                className="input"
                type="tel"
                placeholder={isAr ? 'رقم الموبايل (مثال: 010...)' : 'Mobile number'}
                value={mobile}
                onChange={(e) => setMobile(e.target.value)}
                autoComplete="tel"
                required
              />
            </>
          )}

          <input
            className="input"
            type="email"
            placeholder={isAr ? 'البريد الإلكتروني' : 'Email address'}
            value={email}
            onChange={(e) => setEmail(e.target.value)}
            autoComplete="email"
            required
          />

          {mode !== 'reset' && (
            <input
              className="input"
              type="password"
              placeholder={isAr ? 'كلمة المرور' : 'Password'}
              value={password}
              onChange={(e) => setPassword(e.target.value)}
              autoComplete={mode === 'signup' ? 'new-password' : 'current-password'}
              required
            />
          )}

          {error && (
            <div
              className="small"
              style={{
                padding: '10px 12px',
                borderRadius: 12,
                background: 'rgba(239,68,68,0.14)',
                border: '1px solid rgba(239,68,68,0.35)',
                color: '#fca5a5',
              }}
            >
              {error}
            </div>
          )}

          <button className="btn-primary" type="submit" disabled={busy}>
            <Mail size={17} />
            <span>
              {busy
                ? isAr
                  ? 'جاري التنفيذ...'
                  : 'Please wait...'
                : mode === 'login'
                  ? isAr
                    ? 'دخول بالحساب'
                    : 'Sign in with Email'
                  : mode === 'signup'
                    ? isAr
                      ? 'إنشاء الحساب'
                      : 'Create Account'
                    : isAr
                      ? 'إرسال رابط الاستعادة'
                      : 'Send Reset Link'}
            </span>
          </button>
        </form>

        {mode !== 'reset' ? (
          <>
            <div className="row" style={{ gap: 10 }}>
              <div style={{ flex: 1, height: 1, background: 'var(--border)' }} />
              <span className="small muted">{isAr ? 'أو' : 'or'}</span>
              <div style={{ flex: 1, height: 1, background: 'var(--border)' }} />
            </div>

            <button
              className="btn-secondary"
              type="button"
              onClick={handleGoogleSignIn}
              disabled={busy}
            >
              <ShieldCheck size={18} color="var(--green)" />
              <span>{isAr ? 'المتابعة بحساب Google' : 'Continue with Google'}</span>
            </button>

            <button
              type="button"
              className="small"
              style={{ textAlign: 'center', minHeight: 36, color: 'var(--azure-glow)', fontWeight: 600 }}
              onClick={() => {
                setMode('reset');
                setError('');
              }}
            >
              {isAr ? 'نسيت كلمة المرور؟' : 'Forgot password?'}
            </button>
          </>
        ) : (
          <button
            type="button"
            className="btn-secondary"
            onClick={() => {
              setMode('login');
              setError('');
            }}
          >
            {isAr ? 'العودة لتسجيل الدخول' : 'Back to Sign In'}
          </button>
        )}

        <div className="small muted" style={{ textAlign: 'center', lineHeight: 1.5 }}>
          {isAr
            ? 'نفس حساب تطبيق Android يعمل هنا مباشرة بنفس الرحلات والرصيد والتاريخ.'
            : 'Use the exact same account as the Cargo Android app. Trips and data stay synced.'}
        </div>
      </div>
    </div>
  );
}
