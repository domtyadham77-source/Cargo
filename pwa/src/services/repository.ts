import {
  collection,
  deleteDoc,
  doc,
  getDoc,
  getDocs,
  limit,
  onSnapshot,
  orderBy,
  query,
  runTransaction,
  serverTimestamp,
  setDoc,
  Timestamp,
  updateDoc,
  where,
  type Unsubscribe,
} from 'firebase/firestore';
import { auth, db } from '../config/firebase.ts';
import { encodeGeoHash, neighborWindow } from '../geo/geoHash.ts';
import { contains } from '../geo/serviceArea.ts';
import {
  DEFAULT_PRICING_CONFIG,
  DEFAULT_RELEASE_CONFIG,
  isValidHttpsUrlOrEmpty,
  vehicleSummaryOf,
  type ActiveDriver,
  type AdminNotification,
  type AppReleaseConfig,
  type AppThemeId,
  type ChatMessage,
  type PaymentMethod,
  type PricingConfig,
  type Ride,
  type RideOffer,
  type RideStatus,
  type UserProfile,
  type UserRole,
  type VehicleType,
  OFFER_DURATION_MS,
} from '../types/models.ts';

function tsMillis(value: unknown): number {
  if (value instanceof Timestamp) return value.toMillis();
  if (typeof value === 'number' && Number.isFinite(value)) return value;
  return 0;
}

function asStr(v: unknown, fallback = ''): string {
  return typeof v === 'string' ? v : fallback;
}

function asNum(v: unknown, fallback = 0): number {
  return typeof v === 'number' && Number.isFinite(v) ? v : fallback;
}

function asBool(v: unknown, fallback = false): boolean {
  return typeof v === 'boolean' ? v : fallback;
}

function parseProfile(id: string, data: Record<string, unknown>): UserProfile {
  return {
    id,
    userId: asStr(data.userId, id),
    displayName: asStr(data.displayName, 'Cargo Rider'),
    email: asStr(data.email),
    photoUrl: asStr(data.photoUrl),
    mobileNumber: asStr(data.mobileNumber),
    walletNumber: asStr(data.walletNumber),
    preferredRole: data.preferredRole === 'DRIVER' ? 'DRIVER' : 'RIDER',
    vehicleType: data.vehicleType === 'MOTORCYCLE' ? 'MOTORCYCLE' : 'CAR',
    vehicleMakeModel: asStr(data.vehicleMakeModel, 'City Sedan'),
    vehicleColor: asStr(data.vehicleColor, 'Black'),
    vehiclePlate: asStr(data.vehiclePlate, 'EMB-204'),
    vehiclePhotoData: asStr(data.vehiclePhotoData),
    ratingAvg: asNum(data.ratingAvg, 5),
    ratingCount: Math.trunc(asNum(data.ratingCount, 0)),
    totalTrips: Math.trunc(asNum(data.totalTrips, 0)),
    cancellationCount: Math.trunc(asNum(data.cancellationCount, 0)),
    verificationStatus: (['NONE', 'PENDING_REVIEW', 'VERIFIED', 'REJECTED'].includes(
      asStr(data.verificationStatus),
    )
      ? data.verificationStatus
      : 'NONE') as UserProfile['verificationStatus'],
    docsUploadedCount: Math.trunc(asNum(data.docsUploadedCount, 0)),
    hasRiderAccount: asBool(data.hasRiderAccount),
    hasCaptainAccount: asBool(data.hasCaptainAccount),
    bannedUntilMillis: Math.trunc(asNum(data.bannedUntilMillis, 0)),
    banReason: asStr(data.banReason),
    accountDisabled: asBool(data.accountDisabled),
    subscriptionActiveUntilMillis: Math.trunc(asNum(data.subscriptionActiveUntilMillis, 0)),
    subscriptionExempt: asBool(data.subscriptionExempt),
    seenNotificationIds: Array.isArray(data.seenNotificationIds)
      ? data.seenNotificationIds.filter((x): x is string => typeof x === 'string')
      : [],
    fcmToken: asStr(data.fcmToken),
    createdAtMillis: tsMillis(data.createdAt),
    updatedAtMillis: tsMillis(data.updatedAt),
  };
}

function parseDriver(id: string, data: Record<string, unknown>): ActiveDriver {
  return {
    id,
    driverId: asStr(data.driverId, id),
    online: asBool(data.online),
    vehicleType: data.vehicleType === 'MOTORCYCLE' ? 'MOTORCYCLE' : 'CAR',
    geohash6: asStr(data.geohash6),
    lat: asNum(data.lat),
    lng: asNum(data.lng),
    bearing: asNum(data.bearing),
    driverName: asStr(data.driverName, 'Captain'),
    vehicleSummary: asStr(data.vehicleSummary, 'Car'),
    ratingAvg: asNum(data.ratingAvg, 5),
    updatedAtMillis: tsMillis(data.updatedAt),
  };
}

function parseRide(id: string, data: Record<string, unknown>): Ride {
  const validStatuses: RideStatus[] = [
    'OPEN',
    'MATCHED',
    'ARRIVED',
    'IN_PROGRESS',
    'COMPLETED',
    'CANCELLED',
  ];
  const rawStatus = asStr(data.status, 'OPEN');
  return {
    id,
    riderId: asStr(data.riderId),
    riderName: asStr(data.riderName),
    riderPhotoUrl: asStr(data.riderPhotoUrl),
    driverId: asStr(data.driverId),
    driverName: asStr(data.driverName),
    driverPhotoUrl: asStr(data.driverPhotoUrl),
    driverPhone: asStr(data.driverPhone),
    driverWalletNumber: asStr(data.driverWalletNumber),
    vehicleType: data.vehicleType === 'MOTORCYCLE' ? 'MOTORCYCLE' : 'CAR',
    vehicleSummary: asStr(data.vehicleSummary),
    vehiclePlate: asStr(data.vehiclePlate),
    driverVehicleColor: asStr(data.driverVehicleColor),
    driverVehiclePhotoData: asStr(data.driverVehiclePhotoData),
    driverRatingAvg: asNum(data.driverRatingAvg, 5),
    driverRatingCount: Math.trunc(asNum(data.driverRatingCount, 0)),
    driverTripsCount: Math.trunc(asNum(data.driverTripsCount, 0)),
    paymentMethod: (['CASH', 'INSTAPAY', 'VODAFONE_CASH'].includes(asStr(data.paymentMethod))
      ? data.paymentMethod
      : 'CASH') as PaymentMethod,
    acceptedOfferId: asStr(data.acceptedOfferId),
    status: (validStatuses.includes(rawStatus as RideStatus) ? rawStatus : 'OPEN') as RideStatus,
    pickupName: asStr(data.pickupName),
    pickupLat: asNum(data.pickupLat),
    pickupLng: asNum(data.pickupLng),
    pickupGeohash: asStr(data.pickupGeohash),
    dropoffName: asStr(data.dropoffName),
    dropoffLat: asNum(data.dropoffLat),
    dropoffLng: asNum(data.dropoffLng),
    distanceKm: asNum(data.distanceKm),
    etaMinutes: Math.trunc(asNum(data.etaMinutes, 1)),
    suggestedFare: asNum(data.suggestedFare),
    riderOfferFare: asNum(data.riderOfferFare),
    agreedFare: typeof data.agreedFare === 'number' ? data.agreedFare : null,
    note: asStr(data.note),
    driverLat: typeof data.driverLat === 'number' ? data.driverLat : null,
    driverLng: typeof data.driverLng === 'number' ? data.driverLng : null,
    driverBearing: typeof data.driverBearing === 'number' ? data.driverBearing : null,
    riderRatingGiven:
      typeof data.riderRatingGiven === 'number' ? Math.trunc(data.riderRatingGiven) : null,
    riderRated: asBool(data.riderRated),
    driverRated: asBool(data.driverRated),
    riderIsComing: asBool(data.riderIsComing),
    cancelReason: asStr(data.cancelReason),
    cancelledByName: asStr(data.cancelledByName),
    cancelledByRole: asStr(data.cancelledByRole),
    cancelledById: asStr(data.cancelledById),
    lastMessagePreview: asStr(data.lastMessagePreview),
    lastMessageSenderId: asStr(data.lastMessageSenderId),
    hiddenByRider: asBool(data.hiddenByRider),
    hiddenByDriver: asBool(data.hiddenByDriver),
    roundTrip: asBool(data.roundTrip),
    tripLeg: data.tripLeg === 'RETURN' ? 'RETURN' : 'OUTBOUND',
    createdAtMillis: tsMillis(data.createdAt),
    updatedAtMillis: tsMillis(data.updatedAt),
  };
}

function parseOffer(id: string, data: Record<string, unknown>): RideOffer {
  return {
    id,
    rideId: asStr(data.rideId),
    riderId: asStr(data.riderId),
    driverId: asStr(data.driverId),
    driverName: asStr(data.driverName),
    driverPhotoUrl: asStr(data.driverPhotoUrl),
    driverPhone: asStr(data.driverPhone),
    driverWalletNumber: asStr(data.driverWalletNumber),
    vehicleType: data.vehicleType === 'MOTORCYCLE' ? 'MOTORCYCLE' : 'CAR',
    vehicleSummary: asStr(data.vehicleSummary),
    vehicleColor: asStr(data.vehicleColor),
    vehiclePlate: asStr(data.vehiclePlate),
    vehiclePhotoData: asStr(data.vehiclePhotoData),
    driverRating: asNum(data.driverRating, 5),
    driverRatingCount: Math.trunc(asNum(data.driverRatingCount, 0)),
    driverTripsCount: Math.trunc(asNum(data.driverTripsCount, 0)),
    offerPrice: asNum(data.offerPrice),
    etaMinutes: Math.trunc(asNum(data.etaMinutes, 1)),
    distanceToPickupKm: asNum(data.distanceToPickupKm),
    expiresAtMillis: Math.trunc(asNum(data.expiresAtMillis, 0)),
    status: (['PENDING', 'ACCEPTED', 'DECLINED'].includes(asStr(data.status))
      ? data.status
      : 'PENDING') as RideOffer['status'],
    createdAtMillis: tsMillis(data.createdAt),
    updatedAtMillis: tsMillis(data.updatedAt),
  };
}

function parseMessage(id: string, data: Record<string, unknown>): ChatMessage {
  return {
    id,
    rideId: asStr(data.rideId),
    riderId: asStr(data.riderId),
    driverId: asStr(data.driverId),
    senderId: asStr(data.senderId),
    senderName: asStr(data.senderName),
    text: asStr(data.text),
    createdAtMillis: tsMillis(data.createdAt),
  };
}

function requireDb() {
  if (!db) throw new Error('Firebase is not configured');
  return db;
}

function requireUid(): string {
  const uid = auth?.currentUser?.uid;
  if (!uid) throw new Error('Sign in required');
  return uid;
}

function clampStr(v: string, max: number): string {
  return v.trim().slice(0, max);
}

// --- Profiles ---
export function observeProfile(
  uid: string,
  onChange: (profile: UserProfile | null) => void,
  onError?: (err: Error) => void,
): Unsubscribe {
  const database = requireDb();
  return onSnapshot(
    doc(database, 'users', uid),
    (snap) => {
      onChange(snap.exists() ? parseProfile(snap.id, snap.data()) : null);
    },
    (err) => onError?.(err),
  );
}

export async function ensureUserProfile(params: {
  uid: string;
  displayName: string;
  email: string;
  photoUrl?: string;
  mobileNumber?: string;
  preferredRole?: UserRole;
}): Promise<UserProfile> {
  const database = requireDb();
  const ref = doc(database, 'users', params.uid);
  const existing = await getDoc(ref);
  if (existing.exists()) {
    return parseProfile(existing.id, existing.data());
  }
  const role: UserRole = params.preferredRole ?? 'RIDER';
  const cleanName = clampStr(params.displayName || 'Cargo Rider', 80);
  const payload = {
    userId: params.uid,
    displayName: cleanName,
    email: clampStr(params.email, 120),
    photoUrl: clampStr(params.photoUrl ?? '', 600),
    mobileNumber: clampStr(params.mobileNumber ?? '', 24),
    preferredRole: role,
    vehicleType: 'CAR',
    vehicleMakeModel: 'City Sedan',
    vehicleColor: 'Black',
    vehiclePlate: 'EMB-204',
    walletNumber: '',
    vehiclePhotoData: '',
    ratingAvg: 5,
    ratingCount: 0,
    totalTrips: 0,
    cancellationCount: 0,
    verificationStatus: 'NONE',
    docsUploadedCount: 0,
    hasRiderAccount: role === 'RIDER',
    hasCaptainAccount: role === 'DRIVER',
    bannedUntilMillis: 0,
    banReason: '',
    accountDisabled: false,
    subscriptionActiveUntilMillis: 0,
    seenNotificationIds: [] as string[],
    fcmToken: '',
    createdAt: serverTimestamp(),
    updatedAt: serverTimestamp(),
  };
  await setDoc(ref, payload);
  return parseProfile(params.uid, {
    ...payload,
    createdAt: Timestamp.now(),
    updatedAt: Timestamp.now(),
  });
}

export async function updateProfileFields(
  fields: Partial<{
    displayName: string;
    mobileNumber: string;
    walletNumber: string;
    preferredRole: UserRole;
    vehicleType: VehicleType;
    vehicleMakeModel: string;
    vehicleColor: string;
    vehiclePlate: string;
    hasRiderAccount: boolean;
    hasCaptainAccount: boolean;
    fcmToken: string;
    seenNotificationIds: string[];
  }>,
): Promise<void> {
  const database = requireDb();
  const uid = requireUid();
  const patch: Record<string, unknown> = { updatedAt: serverTimestamp() };
  if (fields.displayName !== undefined) patch.displayName = clampStr(fields.displayName, 80);
  if (fields.mobileNumber !== undefined) patch.mobileNumber = clampStr(fields.mobileNumber, 24);
  if (fields.walletNumber !== undefined) patch.walletNumber = clampStr(fields.walletNumber, 40);
  if (fields.preferredRole !== undefined) patch.preferredRole = fields.preferredRole;
  if (fields.vehicleType !== undefined) patch.vehicleType = fields.vehicleType;
  if (fields.vehicleMakeModel !== undefined)
    patch.vehicleMakeModel = clampStr(fields.vehicleMakeModel, 60);
  if (fields.vehicleColor !== undefined) patch.vehicleColor = clampStr(fields.vehicleColor, 30);
  if (fields.vehiclePlate !== undefined) patch.vehiclePlate = clampStr(fields.vehiclePlate, 20);
  if (fields.hasRiderAccount !== undefined) patch.hasRiderAccount = fields.hasRiderAccount;
  if (fields.hasCaptainAccount !== undefined) patch.hasCaptainAccount = fields.hasCaptainAccount;
  if (fields.fcmToken !== undefined) patch.fcmToken = clampStr(fields.fcmToken, 512);
  if (fields.seenNotificationIds !== undefined)
    patch.seenNotificationIds = fields.seenNotificationIds.slice(-200);
  await updateDoc(doc(database, 'users', uid), patch);
}

// --- Global Config ---
export function observePricingConfig(
  onChange: (cfg: PricingConfig) => void,
): Unsubscribe {
  const database = requireDb();
  return onSnapshot(
    doc(database, 'config', 'pricing'),
    (snap) => {
      if (!snap.exists()) {
        onChange(DEFAULT_PRICING_CONFIG);
        return;
      }
      const d = snap.data();
      onChange({
        baseFare: asNum(d.baseFare, DEFAULT_PRICING_CONFIG.baseFare),
        perKmRate: asNum(d.perKmRate, DEFAULT_PRICING_CONFIG.perKmRate),
        perMinRate: asNum(d.perMinRate, DEFAULT_PRICING_CONFIG.perMinRate),
        minFare: asNum(d.minFare, DEFAULT_PRICING_CONFIG.minFare),
        maxFare: asNum(d.maxFare, DEFAULT_PRICING_CONFIG.maxFare),
        mostakbalMinFare: asNum(d.mostakbalMinFare, DEFAULT_PRICING_CONFIG.mostakbalMinFare),
        mostakbalMaxFare: asNum(d.mostakbalMaxFare, DEFAULT_PRICING_CONFIG.mostakbalMaxFare),
        surgeMultiplier: asNum(d.surgeMultiplier, DEFAULT_PRICING_CONFIG.surgeMultiplier),
        currencyLabel: asStr(d.currencyLabel, DEFAULT_PRICING_CONFIG.currencyLabel),
        motoBaseFare: asNum(d.motoBaseFare, DEFAULT_PRICING_CONFIG.motoBaseFare),
        motoPerKmRate: asNum(d.motoPerKmRate, DEFAULT_PRICING_CONFIG.motoPerKmRate),
        motoPerMinRate: asNum(d.motoPerMinRate, DEFAULT_PRICING_CONFIG.motoPerMinRate),
        motoMinFare: asNum(d.motoMinFare, DEFAULT_PRICING_CONFIG.motoMinFare),
        motoMaxFare: asNum(d.motoMaxFare, DEFAULT_PRICING_CONFIG.motoMaxFare),
        monthlySubscriptionFee: asNum(
          d.monthlySubscriptionFee,
          DEFAULT_PRICING_CONFIG.monthlySubscriptionFee,
        ),
        enforceSubscription: asBool(
          d.enforceSubscription,
          DEFAULT_PRICING_CONFIG.enforceSubscription,
        ),
        updatedAtMillis: tsMillis(d.updatedAt),
      });
    },
    () => onChange(DEFAULT_PRICING_CONFIG),
  );
}

export function observeReleaseConfig(
  onChange: (cfg: AppReleaseConfig) => void,
): Unsubscribe {
  const database = requireDb();
  return onSnapshot(
    doc(database, 'config', 'release'),
    (snap) => {
      if (!snap.exists()) {
        onChange(DEFAULT_RELEASE_CONFIG);
        return;
      }
      const d = snap.data();
      onChange({
        latestVersionCode: Math.trunc(asNum(d.latestVersionCode, DEFAULT_RELEASE_CONFIG.latestVersionCode)),
        latestVersionName: asStr(d.latestVersionName, DEFAULT_RELEASE_CONFIG.latestVersionName),
        minSupportedVersionCode: Math.trunc(
          asNum(d.minSupportedVersionCode, DEFAULT_RELEASE_CONFIG.minSupportedVersionCode),
        ),
        updateUrl: asStr(d.updateUrl),
        releaseNotes: asStr(d.releaseNotes),
        maintenanceMode: asBool(d.maintenanceMode),
        maintenanceMessage: asStr(d.maintenanceMessage),
        updatedAtMillis: tsMillis(d.updatedAt),
      });
    },
    () => onChange(DEFAULT_RELEASE_CONFIG),
  );
}

export function observeThemeConfig(onChange: (theme: AppThemeId) => void): Unsubscribe {
  const database = requireDb();
  return onSnapshot(
    doc(database, 'config', 'theme'),
    (snap) => {
      const raw = asStr(snap.data()?.activeTheme, 'standard');
      onChange(
        ['standard', 'ramadan', 'eid_fitr', 'eid_adha'].includes(raw)
          ? (raw as AppThemeId)
          : 'standard',
      );
    },
    () => onChange('standard'),
  );
}

// --- Active Drivers ---
export function observeNearbyDrivers(
  onChange: (drivers: ActiveDriver[]) => void,
  center?: { lat: number; lng: number },
): Unsubscribe {
  const database = requireDb();
  const q = center
    ? query(
        collection(database, 'active_drivers'),
        where('online', '==', true),
        where('geohash6', 'in', neighborWindow(center.lat, center.lng)),
        limit(25),
      )
    : query(collection(database, 'active_drivers'), where('online', '==', true), limit(25));
  return onSnapshot(
    q,
    (snap) => onChange(snap.docs.map((d) => parseDriver(d.id, d.data()))),
    () => onChange([]),
  );
}

export async function updateDriverPresence(params: {
  profile: UserProfile;
  online: boolean;
  lat: number;
  lng: number;
  bearing: number;
}): Promise<void> {
  const database = requireDb();
  const uid = requireUid();
  const ref = doc(database, 'active_drivers', uid);
  if (!params.online) {
    await deleteDoc(ref).catch(() => {});
    return;
  }
  const safeLat = Math.min(90, Math.max(-90, params.lat));
  const safeLng = Math.min(180, Math.max(-180, params.lng));
  const safeBearing = ((params.bearing % 360) + 360) % 360;
  await setDoc(ref, {
    driverId: uid,
    online: true,
    vehicleType: params.profile.vehicleType,
    geohash6: encodeGeoHash(safeLat, safeLng),
    lat: safeLat,
    lng: safeLng,
    bearing: safeBearing,
    driverName: clampStr(params.profile.displayName || 'Captain', 60),
    vehicleSummary: clampStr(vehicleSummaryOf(params.profile), 80),
    ratingAvg: Math.min(5, Math.max(0, params.profile.ratingAvg)),
    updatedAt: serverTimestamp(),
  });
}

// --- Rides ---
export function observeActiveRiderRide(
  uid: string,
  onChange: (ride: Ride | null) => void,
): Unsubscribe {
  const database = requireDb();
  const q = query(
    collection(database, 'rides'),
    where('riderId', '==', uid),
    where('status', 'in', ['OPEN', 'MATCHED', 'ARRIVED', 'IN_PROGRESS']),
    limit(5),
  );
  return onSnapshot(
    q,
    (snap) => {
      const rides = snap.docs
        .map((d) => parseRide(d.id, d.data()))
        .sort((a, b) => b.updatedAtMillis - a.updatedAtMillis);
      onChange(rides[0] ?? null);
    },
    () => onChange(null),
  );
}

export function observeActiveDriverRide(
  uid: string,
  onChange: (ride: Ride | null) => void,
): Unsubscribe {
  const database = requireDb();
  const q = query(
    collection(database, 'rides'),
    where('driverId', '==', uid),
    where('status', 'in', ['MATCHED', 'ARRIVED', 'IN_PROGRESS']),
    limit(5),
  );
  return onSnapshot(
    q,
    (snap) => {
      const rides = snap.docs
        .map((d) => parseRide(d.id, d.data()))
        .sort((a, b) => b.updatedAtMillis - a.updatedAtMillis);
      onChange(rides[0] ?? null);
    },
    () => onChange(null),
  );
}

export function observeOpenRadarRides(
  lat: number,
  lng: number,
  vehicleType: VehicleType,
  onChange: (rides: Ride[]) => void,
): Unsubscribe {
  const database = requireDb();
  const hexes = neighborWindow(lat, lng);
  const q = query(
    collection(database, 'rides'),
    where('status', '==', 'OPEN'),
    where('pickupGeohash', 'in', hexes),
    limit(25),
  );
  return onSnapshot(
    q,
    (snap) => {
      const rides = snap.docs
        .map((d) => parseRide(d.id, d.data()))
        .filter((r) => r.vehicleType === vehicleType)
        .sort((a, b) => b.createdAtMillis - a.createdAtMillis);
      onChange(rides);
    },
    () => onChange([]),
  );
}

export function observeTripsHistory(
  uid: string,
  role: UserRole,
  onChange: (rides: Ride[]) => void,
): Unsubscribe {
  const database = requireDb();
  const field = role === 'DRIVER' ? 'driverId' : 'riderId';
  const q = query(collection(database, 'rides'), where(field, '==', uid), limit(25));
  return onSnapshot(
    q,
    (snap) => {
      const rides = snap.docs
        .map((d) => parseRide(d.id, d.data()))
        .filter((r) => (role === 'DRIVER' ? !r.hiddenByDriver : !r.hiddenByRider))
        .sort((a, b) => b.createdAtMillis - a.createdAtMillis);
      onChange(rides);
    },
    () => onChange([]),
  );
}

export async function createRide(params: {
  profile: UserProfile;
  pickupName: string;
  pickupLat: number;
  pickupLng: number;
  dropoffName: string;
  dropoffLat: number;
  dropoffLng: number;
  distanceKm: number;
  etaMinutes: number;
  suggestedFare: number;
  riderOfferFare: number;
  vehicleType: VehicleType;
  paymentMethod: PaymentMethod;
  note: string;
  roundTrip?: boolean;
}): Promise<string> {
  const database = requireDb();
  const uid = requireUid();
  if (!contains(params.pickupLat, params.pickupLng) || !contains(params.dropoffLat, params.dropoffLng)) {
    throw new Error('OUTSIDE_SERVICE_AREA');
  }
  const ref = doc(collection(database, 'rides'));
  await setDoc(ref, {
    riderId: uid,
    riderName: clampStr(params.profile.displayName || 'Cargo Rider', 80),
    riderPhotoUrl: clampStr(params.profile.photoUrl, 600),
    status: 'OPEN',
    vehicleType: params.vehicleType,
    paymentMethod: params.paymentMethod,
    pickupName: clampStr(params.pickupName || 'Pickup', 100),
    pickupLat: params.pickupLat,
    pickupLng: params.pickupLng,
    pickupGeohash: encodeGeoHash(params.pickupLat, params.pickupLng),
    dropoffName: clampStr(params.dropoffName || 'Dropoff', 100),
    dropoffLat: params.dropoffLat,
    dropoffLng: params.dropoffLng,
    distanceKm: Math.min(200, Math.max(0.05, Number(params.distanceKm.toFixed(2)))),
    etaMinutes: Math.min(300, Math.max(1, Math.round(params.etaMinutes))),
    suggestedFare: Math.min(10000, Math.max(1, Math.round(params.suggestedFare))),
    riderOfferFare: Math.min(10000, Math.max(1, Math.round(params.riderOfferFare))),
    roundTrip: Boolean(params.roundTrip),
    tripLeg: 'OUTBOUND',
    note: clampStr(params.note, 200),
    createdAt: serverTimestamp(),
    updatedAt: serverTimestamp(),
  });
  return ref.id;
}

export async function updateOpenRideFare(
  rideId: string,
  riderOfferFare: number,
  note: string,
): Promise<void> {
  const database = requireDb();
  await updateDoc(doc(database, 'rides', rideId), {
    riderOfferFare: Math.min(10000, Math.max(1, Math.round(riderOfferFare))),
    note: clampStr(note, 200),
    updatedAt: serverTimestamp(),
  });
}

export async function cancelRide(params: {
  rideId: string;
  reason: string;
  cancelledByName: string;
  cancelledByRole: UserRole;
}): Promise<void> {
  const database = requireDb();
  const uid = requireUid();
  await updateDoc(doc(database, 'rides', params.rideId), {
    status: 'CANCELLED',
    cancelReason: clampStr(params.reason || 'Cancelled', 240),
    cancelledByName: clampStr(params.cancelledByName || 'User', 80),
    cancelledByRole: params.cancelledByRole,
    cancelledById: uid,
    updatedAt: serverTimestamp(),
  });
}

export async function hideTrip(rideId: string, role: UserRole): Promise<void> {
  const database = requireDb();
  await updateDoc(
    doc(database, 'rides', rideId),
    role === 'DRIVER'
      ? { hiddenByDriver: true, updatedAt: serverTimestamp() }
      : { hiddenByRider: true, updatedAt: serverTimestamp() },
  );
}

export async function markRiderComing(rideId: string): Promise<void> {
  const database = requireDb();
  await updateDoc(doc(database, 'rides', rideId), {
    riderIsComing: true,
    updatedAt: serverTimestamp(),
  });
}

// --- Offers ---
export function observeOffers(
  rideId: string,
  onChange: (offers: RideOffer[]) => void,
): Unsubscribe {
  const database = requireDb();
  const q = query(
    collection(database, 'rides', rideId, 'offers'),
    where('status', '==', 'PENDING'),
    limit(15),
  );
  return onSnapshot(
    q,
    (snap) => onChange(snap.docs.map((d) => parseOffer(d.id, d.data()))),
    () => onChange([]),
  );
}

export async function submitDriverOffer(params: {
  ride: Ride;
  profile: UserProfile;
  offerPrice: number;
  etaMinutes: number;
  distanceToPickupKm: number;
}): Promise<void> {
  const database = requireDb();
  const uid = requireUid();
  const ref = doc(database, 'rides', params.ride.id, 'offers', uid);
  const expiresAtMillis = Date.now() + OFFER_DURATION_MS;
  const existing = await getDoc(ref);
  const common = {
    driverName: clampStr(params.profile.displayName || 'Captain', 80),
    driverPhotoUrl: clampStr(params.profile.photoUrl, 600),
    driverPhone: clampStr(params.profile.mobileNumber, 24),
    driverWalletNumber: clampStr(params.profile.walletNumber, 40),
    vehicleType: params.profile.vehicleType,
    vehicleSummary: clampStr(vehicleSummaryOf(params.profile), 80),
    vehicleColor: clampStr(params.profile.vehicleColor, 30),
    vehiclePlate: clampStr(params.profile.vehiclePlate || 'CARGO', 20),
    vehiclePhotoData: clampStr(params.profile.vehiclePhotoData, 40000),
    driverRating: Math.min(5, Math.max(0, params.profile.ratingAvg)),
    driverRatingCount: Math.max(0, Math.trunc(params.profile.ratingCount)),
    driverTripsCount: Math.max(0, Math.trunc(params.profile.totalTrips)),
    offerPrice: Math.min(10000, Math.max(1, Math.round(params.offerPrice))),
    etaMinutes: Math.min(180, Math.max(1, Math.round(params.etaMinutes))),
    distanceToPickupKm: Math.min(100, Math.max(0, Number(params.distanceToPickupKm.toFixed(1)))),
    expiresAtMillis,
    status: 'PENDING',
    updatedAt: serverTimestamp(),
  };
  if (existing.exists()) {
    await updateDoc(ref, common);
  } else {
    await setDoc(ref, {
      rideId: params.ride.id,
      riderId: params.ride.riderId,
      driverId: uid,
      ...common,
      createdAt: serverTimestamp(),
    });
  }
}

export async function declineOffer(rideId: string, offerId: string): Promise<void> {
  const database = requireDb();
  await updateDoc(doc(database, 'rides', rideId, 'offers', offerId), {
    status: 'DECLINED',
    updatedAt: serverTimestamp(),
  });
}

export async function acceptOfferAtomically(
  ride: Ride,
  offer: RideOffer,
): Promise<void> {
  const database = requireDb();
  const rideRef = doc(database, 'rides', ride.id);
  const offerRef = doc(database, 'rides', ride.id, 'offers', offer.id);
  await runTransaction(database, async (tx) => {
    const rideSnap = await tx.get(rideRef);
    if (!rideSnap.exists() || rideSnap.data().status !== 'OPEN') {
      throw new Error('RIDE_NO_LONGER_OPEN');
    }
    const offerSnap = await tx.get(offerRef);
    if (!offerSnap.exists() || offerSnap.data().status !== 'PENDING') {
      throw new Error('OFFER_NO_LONGER_AVAILABLE');
    }
    tx.update(offerRef, { status: 'ACCEPTED', updatedAt: serverTimestamp() });
    tx.update(rideRef, {
      status: 'MATCHED',
      driverId: offer.driverId,
      driverName: clampStr(offer.driverName, 80),
      driverPhotoUrl: clampStr(offer.driverPhotoUrl, 600),
      driverPhone: clampStr(offer.driverPhone, 24),
      driverWalletNumber: clampStr(offer.driverWalletNumber, 40),
      vehicleSummary: clampStr(offer.vehicleSummary, 80),
      driverVehicleColor: clampStr(offer.vehicleColor, 30),
      vehiclePlate: clampStr(offer.vehiclePlate, 20),
      driverVehiclePhotoData: clampStr(offer.vehiclePhotoData, 40000),
      driverRatingAvg: Math.min(5, Math.max(0, offer.driverRating)),
      driverRatingCount: Math.max(0, Math.trunc(offer.driverRatingCount)),
      driverTripsCount: Math.max(0, Math.trunc(offer.driverTripsCount)),
      acceptedOfferId: offer.id,
      agreedFare: Math.min(10000, Math.max(1, Math.round(offer.offerPrice))),
      driverLat: ride.pickupLat,
      driverLng: ride.pickupLng,
      driverBearing: 0,
      updatedAt: serverTimestamp(),
    });
  });
}

export async function acceptRideAtRiderFare(
  ride: Ride,
  profile: UserProfile,
  driverLat: number,
  driverLng: number,
  bearing = 0,
): Promise<void> {
  const database = requireDb();
  const uid = requireUid();
  await updateDoc(doc(database, 'rides', ride.id), {
    status: 'MATCHED',
    driverId: uid,
    driverName: clampStr(profile.displayName || 'Captain', 80),
    driverPhotoUrl: clampStr(profile.photoUrl, 600),
    driverPhone: clampStr(profile.mobileNumber, 24),
    driverWalletNumber: clampStr(profile.walletNumber, 40),
    vehicleSummary: clampStr(vehicleSummaryOf(profile), 80),
    driverVehicleColor: clampStr(profile.vehicleColor, 30),
    vehiclePlate: clampStr(profile.vehiclePlate || 'CARGO', 20),
    driverVehiclePhotoData: clampStr(profile.vehiclePhotoData, 40000),
    driverRatingAvg: Math.min(5, Math.max(0, profile.ratingAvg)),
    driverRatingCount: Math.max(0, Math.trunc(profile.ratingCount)),
    driverTripsCount: Math.max(0, Math.trunc(profile.totalTrips)),
    agreedFare: ride.riderOfferFare,
    driverLat: Math.min(90, Math.max(-90, driverLat)),
    driverLng: Math.min(180, Math.max(-180, driverLng)),
    driverBearing: ((bearing % 360) + 360) % 360,
    updatedAt: serverTimestamp(),
  });
}

export async function advanceDriverTrip(
  rideId: string,
  nextStatus: 'ARRIVED' | 'IN_PROGRESS' | 'COMPLETED',
  lat: number,
  lng: number,
  bearing = 0,
): Promise<void> {
  const database = requireDb();
  await updateDoc(doc(database, 'rides', rideId), {
    status: nextStatus,
    driverLat: Math.min(90, Math.max(-90, lat)),
    driverLng: Math.min(180, Math.max(-180, lng)),
    driverBearing: ((bearing % 360) + 360) % 360,
    updatedAt: serverTimestamp(),
  });
}

export async function startReturnLeg(
  rideId: string,
  lat: number,
  lng: number,
  bearing = 0,
): Promise<void> {
  const database = requireDb();
  await updateDoc(doc(database, 'rides', rideId), {
    tripLeg: 'RETURN',
    driverLat: Math.min(90, Math.max(-90, lat)),
    driverLng: Math.min(180, Math.max(-180, lng)),
    driverBearing: ((bearing % 360) + 360) % 360,
    updatedAt: serverTimestamp(),
  });
}

// --- Chat ---
export function observeMessages(
  rideId: string,
  onChange: (messages: ChatMessage[]) => void,
): Unsubscribe {
  const database = requireDb();
  const q = query(
    collection(database, 'rides', rideId, 'messages'),
    orderBy('createdAt', 'asc'),
    limit(60),
  );
  return onSnapshot(
    q,
    (snap) => onChange(snap.docs.map((d) => parseMessage(d.id, d.data()))),
    () => onChange([]),
  );
}

export async function sendMessage(
  ride: Ride,
  senderName: string,
  text: string,
): Promise<void> {
  const database = requireDb();
  const uid = requireUid();
  const cleanText = clampStr(text, 500);
  if (!cleanText || !ride.driverId) return;
  const msgRef = doc(collection(database, 'rides', ride.id, 'messages'));
  await setDoc(msgRef, {
    rideId: ride.id,
    riderId: ride.riderId,
    driverId: ride.driverId,
    senderId: uid,
    senderName: clampStr(senderName || 'User', 80),
    text: cleanText,
    createdAt: serverTimestamp(),
  });
  await updateDoc(doc(database, 'rides', ride.id), {
    lastMessagePreview: clampStr(cleanText, 120),
    lastMessageSenderId: uid,
    updatedAt: serverTimestamp(),
  }).catch(() => {
    // Preview update is optional after COMPLETED
  });
}

// --- Ratings ---
export async function submitTripRating(
  ride: Ride,
  raterRole: UserRole,
  stars: number,
): Promise<void> {
  const database = requireDb();
  const uid = requireUid();
  const safeStars = Math.min(5, Math.max(1, Math.trunc(stars)));
  const targetUserId = raterRole === 'RIDER' ? ride.driverId : ride.riderId;
  if (!targetUserId) return;

  await setDoc(doc(database, 'rides', ride.id, 'ratings', uid), {
    rideId: ride.id,
    raterId: uid,
    targetUserId,
    stars: safeStars,
    createdAt: serverTimestamp(),
  });

  if (raterRole === 'RIDER') {
    await updateDoc(doc(database, 'rides', ride.id), {
      riderRated: true,
      updatedAt: serverTimestamp(),
    });
  } else {
    await updateDoc(doc(database, 'rides', ride.id), {
      driverRated: true,
      updatedAt: serverTimestamp(),
    });
  }
}

// --- Admin ---
export async function fetchAdminSnapshot(): Promise<{
  usersCount: number;
  rides: Ride[];
  notifications: AdminNotification[];
}> {
  const database = requireDb();
  const [usersSnap, ridesSnap, notifSnap] = await Promise.all([
    getDocs(query(collection(database, 'users'), limit(100))),
    getDocs(query(collection(database, 'rides'), orderBy('createdAt', 'desc'), limit(50))),
    getDocs(query(collection(database, 'admin_notifications'), orderBy('createdAt', 'desc'), limit(20))),
  ]);
  return {
    usersCount: usersSnap.size,
    rides: ridesSnap.docs.map((d) => parseRide(d.id, d.data())),
    notifications: notifSnap.docs.map((d) => {
      const data = d.data();
      return {
        id: d.id,
        targetUserId: asStr(data.targetUserId, 'ALL'),
        targetName: asStr(data.targetName),
        title: asStr(data.title),
        body: asStr(data.body),
        createdAtMillis: tsMillis(data.createdAt),
      };
    }),
  };
}

export async function savePricingConfig(cfg: PricingConfig): Promise<void> {
  const database = requireDb();
  await setDoc(doc(database, 'config', 'pricing'), {
    baseFare: cfg.baseFare,
    perKmRate: cfg.perKmRate,
    perMinRate: cfg.perMinRate,
    minFare: cfg.minFare,
    maxFare: cfg.maxFare,
    mostakbalMinFare: cfg.mostakbalMinFare,
    mostakbalMaxFare: cfg.mostakbalMaxFare,
    surgeMultiplier: cfg.surgeMultiplier,
    currencyLabel: clampStr(cfg.currencyLabel || 'EGP', 8),
    motoBaseFare: cfg.motoBaseFare,
    motoPerKmRate: cfg.motoPerKmRate,
    motoPerMinRate: cfg.motoPerMinRate,
    motoMinFare: cfg.motoMinFare,
    motoMaxFare: cfg.motoMaxFare,
    monthlySubscriptionFee: cfg.monthlySubscriptionFee,
    enforceSubscription: cfg.enforceSubscription,
    updatedAt: serverTimestamp(),
  });
}

export async function saveReleaseConfig(cfg: AppReleaseConfig): Promise<void> {
  const database = requireDb();
  if (!isValidHttpsUrlOrEmpty(cfg.updateUrl)) {
    throw new Error('INVALID_UPDATE_URL');
  }
  const latestCode = Math.max(1, Math.trunc(cfg.latestVersionCode));
  const minCode = Math.min(latestCode, Math.max(1, Math.trunc(cfg.minSupportedVersionCode)));
  await setDoc(doc(database, 'config', 'release'), {
    latestVersionCode: latestCode,
    latestVersionName: clampStr(cfg.latestVersionName || '1.0', 24),
    minSupportedVersionCode: minCode,
    updateUrl: clampStr(cfg.updateUrl, 400),
    releaseNotes: clampStr(cfg.releaseNotes, 400),
    maintenanceMode: cfg.maintenanceMode,
    maintenanceMessage: clampStr(cfg.maintenanceMessage, 240),
    updatedAt: serverTimestamp(),
  });
}

export async function saveThemeConfig(theme: AppThemeId): Promise<void> {
  const database = requireDb();
  await setDoc(doc(database, 'config', 'theme'), {
    activeTheme: theme,
    updatedAt: serverTimestamp(),
  });
}

export async function sendAdminNotification(title: string, body: string): Promise<void> {
  const database = requireDb();
  const ref = doc(collection(database, 'admin_notifications'));
  await setDoc(ref, {
    targetUserId: 'ALL',
    targetName: 'All Users',
    title: clampStr(title, 80),
    body: clampStr(body, 300),
    createdAt: serverTimestamp(),
  });
}
