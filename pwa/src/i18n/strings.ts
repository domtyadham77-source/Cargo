import type { PaymentMethod, RideStatus, VehicleType } from '../types/models.ts';

export type AppLang = 'ar' | 'en';

export function statusLabel(status: RideStatus, lang: AppLang): string {
  const ar: Record<RideStatus, string> = {
    OPEN: 'جاري البحث عن كباتن',
    MATCHED: 'الكابتن في الطريق إليك',
    ARRIVED: 'الكابتن وصل لنقطة الركوب',
    IN_PROGRESS: 'الرحلة جارية',
    COMPLETED: 'تمت الرحلة',
    CANCELLED: 'ملغية',
  };
  const en: Record<RideStatus, string> = {
    OPEN: 'Finding Drivers',
    MATCHED: 'Driver On The Way',
    ARRIVED: 'Driver Arrived',
    IN_PROGRESS: 'On Trip',
    COMPLETED: 'Completed',
    CANCELLED: 'Cancelled',
  };
  return lang === 'ar' ? ar[status] : en[status];
}

export function vehicleLabel(type: VehicleType, lang: AppLang): string {
  if (type === 'MOTORCYCLE') return lang === 'ar' ? 'موتوسيكل' : 'Motorcycle';
  return lang === 'ar' ? 'عربية' : 'Car';
}

export function paymentLabel(method: PaymentMethod, lang: AppLang): string {
  const ar: Record<PaymentMethod, string> = {
    CASH: 'كاش',
    INSTAPAY: 'إنستاباي',
    VODAFONE_CASH: 'فودافون كاش',
  };
  const en: Record<PaymentMethod, string> = {
    CASH: 'Cash',
    INSTAPAY: 'InstaPay',
    VODAFONE_CASH: 'Vodafone Cash',
  };
  return lang === 'ar' ? ar[method] : en[method];
}

export function formatAuthError(code: string, lang: AppLang): string {
  const isAr = lang === 'ar';
  switch (code) {
    case 'auth/invalid-email':
      return isAr ? 'البريد الإلكتروني غير صحيح.' : 'Invalid email address.';
    case 'auth/user-disabled':
      return isAr ? 'تم إيقاف هذا الحساب. تواصل مع الدعم.' : 'This account has been disabled.';
    case 'auth/invalid-credential':
    case 'auth/user-not-found':
    case 'auth/wrong-password':
      return isAr
        ? 'البريد الإلكتروني أو كلمة المرور غير صحيحة.'
        : 'Incorrect email or password.';
    case 'auth/email-already-in-use':
      return isAr
        ? 'البريد الإلكتروني مسجل بالفعل. سجّل دخولك.'
        : 'Email is already registered. Please sign in.';
    case 'auth/weak-password':
      return isAr
        ? 'كلمة المرور ضعيفة (6 أحرف على الأقل).'
        : 'Password must be at least 6 characters.';
    case 'auth/too-many-requests':
      return isAr
        ? 'محاولات كثيرة. انتظر قليلاً وحاول مجدداً.'
        : 'Too many attempts. Please wait and try again.';
    case 'auth/network-request-failed':
      return isAr
        ? 'تعذر الاتصال بالإنترنت. تحقق من الشبكة.'
        : 'Network error. Please check your connection.';
    case 'auth/popup-closed-by-user':
      return isAr ? 'تم إغلاق نافذة تسجيل الدخول.' : 'Sign-in window was closed.';
    case 'auth/unauthorized-domain':
      return isAr
        ? 'هذا النطاق غير مضاف في Firebase Authorized Domains بعد.'
        : 'This domain is not authorized in Firebase Auth yet.';
    default:
      return isAr
        ? 'حدث خطأ أثناء تسجيل الدخول. حاول مرة أخرى.'
        : 'Authentication failed. Please try again.';
  }
}

export const SEARCH_PHRASES_AR = [
  'بنبحث عن أقرب كابتن متاح ليك...',
  'بنراجع الكباتن القريبين من نقطة الركوب...',
  'طلبك ظاهر دلوقتي للكباتن حواليك...',
  'استعد، أول ما يوصلك عرض هيظهر فوراً...',
];

export const SEARCH_PHRASES_EN = [
  'Scanning for the nearest available captain...',
  'Checking captains around your pickup point...',
  'Your request is live to nearby captains...',
  'Incoming offers will appear right here...',
];

export const CANCEL_REASONS_AR = [
  'لقيت وسيلة تانية',
  'غيّرت رأيي أو اتأخر الطلب',
  'عايز أغيّر نقطة الركوب أو الوجهة',
  'عايز أعدّل السعر المقترح',
  'سبب شخصي آخر',
];

export const CANCEL_REASONS_EN = [
  'Found another ride',
  'Wait time is too long',
  'Need to change pickup or dropoff',
  'Want to adjust the fare',
  'Other reason',
];
