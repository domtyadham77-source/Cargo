import { initializeApp, type FirebaseApp } from 'firebase/app';
import {
  browserLocalPersistence,
  getAuth,
  setPersistence,
  type Auth,
} from 'firebase/auth';
import {
  getFirestore,
  initializeFirestore,
  persistentLocalCache,
  persistentMultipleTabManager,
  type Firestore,
} from 'firebase/firestore';
import { getMessaging, isSupported, type Messaging } from 'firebase/messaging';

export const DEFAULT_PROJECT_ID = 'gen-lang-client-0890888981';
export const DEFAULT_DATABASE_ID =
  'ai-studio-android-embergo-ca596986-b4a2-4dd7-b0f0-d697c1951b79';

const rawConfig = {
  apiKey: (import.meta.env.VITE_FIREBASE_API_KEY ?? '').trim(),
  authDomain: (import.meta.env.VITE_FIREBASE_AUTH_DOMAIN ?? '').trim(),
  projectId: (import.meta.env.VITE_FIREBASE_PROJECT_ID ?? DEFAULT_PROJECT_ID).trim(),
  storageBucket: (import.meta.env.VITE_FIREBASE_STORAGE_BUCKET ?? '').trim(),
  messagingSenderId: (import.meta.env.VITE_FIREBASE_MESSAGING_SENDER_ID ?? '').trim(),
  appId: (import.meta.env.VITE_FIREBASE_APP_ID ?? '').trim(),
};

export const FIRESTORE_DATABASE_ID = (
  import.meta.env.VITE_FIRESTORE_DATABASE_ID ?? DEFAULT_DATABASE_ID
).trim();

export const FIREBASE_VAPID_KEY = (import.meta.env.VITE_FIREBASE_VAPID_KEY ?? '').trim();

const requiredChecks: Array<[string, string]> = [
  ['VITE_FIREBASE_API_KEY', rawConfig.apiKey],
  ['VITE_FIREBASE_AUTH_DOMAIN', rawConfig.authDomain],
  ['VITE_FIREBASE_PROJECT_ID', rawConfig.projectId],
  ['VITE_FIREBASE_APP_ID', rawConfig.appId],
];

export const missingConfigKeys: string[] = requiredChecks
  .filter(([, value]) => value.length === 0)
  .map(([key]) => key);

export const isFirebaseConfigured = missingConfigKeys.length === 0;

let appInstance: FirebaseApp | null = null;
let authInstance: Auth | null = null;
let dbInstance: Firestore | null = null;

if (isFirebaseConfigured) {
  appInstance = initializeApp(rawConfig);
  authInstance = getAuth(appInstance);
  void setPersistence(authInstance, browserLocalPersistence).catch(() => {
    // Fallback to default persistence if restricted (e.g. private browsing)
  });
  try {
    const cacheSettings = {
      localCache: persistentLocalCache({
        tabManager: persistentMultipleTabManager(),
      }),
    };
    dbInstance = FIRESTORE_DATABASE_ID
      ? initializeFirestore(appInstance, cacheSettings, FIRESTORE_DATABASE_ID)
      : initializeFirestore(appInstance, cacheSettings);
  } catch {
    // Fallback to default in-memory Firestore if IndexedDB is blocked (e.g. strict private mode)
    dbInstance = FIRESTORE_DATABASE_ID
      ? getFirestore(appInstance, FIRESTORE_DATABASE_ID)
      : getFirestore(appInstance);
  }
}

export const firebaseApp = appInstance;
export const auth = authInstance;
export const db = dbInstance;

export async function getMessagingInstance(): Promise<Messaging | null> {
  if (!appInstance) return null;
  try {
    const supported = await isSupported();
    if (!supported) return null;
    return getMessaging(appInstance);
  } catch {
    return null;
  }
}
