import { getToken, onMessage } from 'firebase/messaging';
import { FIREBASE_VAPID_KEY, getMessagingInstance } from '../config/firebase.ts';

export interface BeforeInstallPromptEvent extends Event {
  prompt(): Promise<void>;
  readonly userChoice: Promise<{ outcome: 'accepted' | 'dismissed' }>;
}

export function isStandalonePwa(): boolean {
  return (
    window.matchMedia('(display-mode: standalone)').matches ||
    (window.navigator as Navigator & { standalone?: boolean }).standalone === true
  );
}

export function isIosSafari(): boolean {
  const ua = window.navigator.userAgent.toLowerCase();
  const isIos = /iphone|ipad|ipod/.test(ua);
  const isSafari = /safari/.test(ua) && !/crios|fxios|edgios|opios/.test(ua);
  return isIos && isSafari;
}

export function registerServiceWorker(
  onUpdateReady: (registration: ServiceWorkerRegistration) => void,
): () => void {
  if (!('serviceWorker' in navigator)) return () => {};

  let cancelled = false;
  let reloading = false;

  const onControllerChange = () => {
    if (reloading) return;
    reloading = true;
    window.location.reload();
  };

  navigator.serviceWorker.addEventListener('controllerchange', onControllerChange);

  navigator.serviceWorker
    .register('/sw.js', { scope: '/' })
    .then((registration) => {
      if (cancelled) return;
      if (registration.waiting && navigator.serviceWorker.controller) {
        onUpdateReady(registration);
      }
      registration.addEventListener('updatefound', () => {
        const nextWorker = registration.installing;
        if (!nextWorker) return;
        nextWorker.addEventListener('statechange', () => {
          if (nextWorker.state === 'installed' && navigator.serviceWorker.controller) {
            onUpdateReady(registration);
          }
        });
      });
    })
    .catch(() => {
      // SW registration failure should never break app usage
    });

  return () => {
    cancelled = true;
    navigator.serviceWorker.removeEventListener('controllerchange', onControllerChange);
  };
}

export function applyPendingUpdate(registration: ServiceWorkerRegistration | null): void {
  if (registration?.waiting) {
    registration.waiting.postMessage({ type: 'SKIP_WAITING' });
  } else {
    window.location.reload();
  }
}

export async function clearAppCacheAndReload(): Promise<void> {
  try {
    if ('caches' in window) {
      const keys = await caches.keys();
      await Promise.all(keys.map((k) => caches.delete(k)));
    }
    if ('serviceWorker' in navigator) {
      const regs = await navigator.serviceWorker.getRegistrations();
      await Promise.all(regs.map((r) => r.update()));
    }
  } finally {
    window.location.reload();
  }
}

export function webPushCapability(): {
  supported: boolean;
  requiresInstallOnIos: boolean;
  hasVapidKey: boolean;
  permission: NotificationPermission | 'unsupported';
} {
  const iosNeedsInstall = isIosSafari() && !isStandalonePwa();
  const supported =
    typeof window !== 'undefined' &&
    'Notification' in window &&
    'serviceWorker' in navigator &&
    'PushManager' in window;
  return {
    supported,
    requiresInstallOnIos: iosNeedsInstall,
    hasVapidKey: FIREBASE_VAPID_KEY.length > 0,
    permission: supported ? Notification.permission : 'unsupported',
  };
}

export async function enableWebPush(): Promise<string | null> {
  const cap = webPushCapability();
  if (!cap.supported || !cap.hasVapidKey) return null;

  const permission = await Notification.requestPermission();
  if (permission !== 'granted') return null;

  const messaging = await getMessagingInstance();
  if (!messaging) return null;

  const swReg = await navigator.serviceWorker.register('/firebase-messaging-sw.js', {
    scope: '/firebase-cloud-messaging-push-scope',
  });
  const token = await getToken(messaging, {
    vapidKey: FIREBASE_VAPID_KEY,
    serviceWorkerRegistration: swReg,
  });
  return token || null;
}

export async function subscribeForegroundPush(
  onMessageReceived: (title: string, body: string) => void,
): Promise<() => void> {
  const messaging = await getMessagingInstance();
  if (!messaging) return () => {};
  return onMessage(messaging, (payload) => {
    const title = payload.notification?.title ?? 'Cargo';
    const body = payload.notification?.body ?? '';
    if (body || title) onMessageReceived(title, body);
  });
}
