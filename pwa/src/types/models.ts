export const ADMIN_EMAIL = 'domtyadham77@gmail.com';
export const ADMIN_SUPPORT_PHONE = '01031730512';
export const OFFER_DURATION_MS = 30_000;
export const PWA_APP_VERSION =
  typeof __CARGO_APP_VERSION__ !== 'undefined' ? __CARGO_APP_VERSION__ : '1.6.0';
export const PWA_BUILD_TIME =
  typeof __CARGO_BUILD_TIME__ !== 'undefined' ? __CARGO_BUILD_TIME__ : '';

export const PWA_VERSION_CODE = 24;

export type UserRole = 'RIDER' | 'DRIVER';
export type VehicleType = 'CAR' | 'MOTORCYCLE';
export type PaymentMethod = 'CASH' | 'INSTAPAY' | 'VODAFONE_CASH';
export type RideStatus =
  | 'OPEN'
  | 'MATCHED'
  | 'ARRIVED'
  | 'IN_PROGRESS'
  | 'COMPLETED'
  | 'CANCELLED';
export type OfferStatus = 'PENDING' | 'ACCEPTED' | 'DECLINED';
export type OfferSortMode = 'BEST' | 'PRICE' | 'ETA';
export type AppThemeId = 'standard' | 'ramadan' | 'eid_fitr' | 'eid_adha';
export type VerificationStatus = 'NONE' | 'PENDING_REVIEW' | 'VERIFIED' | 'REJECTED';

export interface LatLng {
  lat: number;
  lng: number;
}

export interface CityPlace {
  id: string;
  name: string;
  subtitle: string;
  lat: number;
  lng: number;
}

export interface UserProfile {
  id: string;
  userId: string;
  displayName: string;
  email: string;
  photoUrl: string;
  mobileNumber: string;
  walletNumber: string;
  preferredRole: UserRole;
  vehicleType: VehicleType;
  vehicleMakeModel: string;
  vehicleColor: string;
  vehiclePlate: string;
  vehiclePhotoData: string;
  ratingAvg: number;
  ratingCount: number;
  totalTrips: number;
  cancellationCount: number;
  verificationStatus: VerificationStatus;
  docsUploadedCount: number;
  hasRiderAccount: boolean;
  hasCaptainAccount: boolean;
  bannedUntilMillis: number;
  banReason: string;
  accountDisabled: boolean;
  subscriptionActiveUntilMillis: number;
  subscriptionExempt: boolean;
  seenNotificationIds: string[];
  fcmToken: string;
  createdAtMillis: number;
  updatedAtMillis: number;
}

export interface ActiveDriver {
  id: string;
  driverId: string;
  online: boolean;
  vehicleType: VehicleType;
  geohash6: string;
  lat: number;
  lng: number;
  bearing: number;
  driverName: string;
  vehicleSummary: string;
  ratingAvg: number;
  updatedAtMillis: number;
}

export interface Ride {
  id: string;
  riderId: string;
  riderName: string;
  riderPhotoUrl: string;
  driverId: string;
  driverName: string;
  driverPhotoUrl: string;
  driverPhone: string;
  driverWalletNumber: string;
  vehicleType: VehicleType;
  vehicleSummary: string;
  vehiclePlate: string;
  driverVehicleColor: string;
  driverVehiclePhotoData: string;
  driverRatingAvg: number;
  driverRatingCount: number;
  driverTripsCount: number;
  paymentMethod: PaymentMethod;
  acceptedOfferId: string;
  status: RideStatus;
  pickupName: string;
  pickupLat: number;
  pickupLng: number;
  pickupGeohash: string;
  dropoffName: string;
  dropoffLat: number;
  dropoffLng: number;
  distanceKm: number;
  etaMinutes: number;
  suggestedFare: number;
  riderOfferFare: number;
  agreedFare: number | null;
  note: string;
  driverLat: number | null;
  driverLng: number | null;
  driverBearing: number | null;
  riderRatingGiven: number | null;
  riderRated: boolean;
  driverRated: boolean;
  riderIsComing: boolean;
  cancelReason: string;
  cancelledByName: string;
  cancelledByRole: string;
  cancelledById: string;
  lastMessagePreview: string;
  lastMessageSenderId: string;
  hiddenByRider: boolean;
  hiddenByDriver: boolean;
  roundTrip: boolean;
  tripLeg: 'OUTBOUND' | 'RETURN';
  createdAtMillis: number;
  updatedAtMillis: number;
}

export interface RideOffer {
  id: string;
  rideId: string;
  riderId: string;
  driverId: string;
  driverName: string;
  driverPhotoUrl: string;
  driverPhone: string;
  driverWalletNumber: string;
  vehicleType: VehicleType;
  vehicleSummary: string;
  vehicleColor: string;
  vehiclePlate: string;
  vehiclePhotoData: string;
  driverRating: number;
  driverRatingCount: number;
  driverTripsCount: number;
  offerPrice: number;
  etaMinutes: number;
  distanceToPickupKm: number;
  expiresAtMillis: number;
  status: OfferStatus;
  createdAtMillis: number;
  updatedAtMillis: number;
}

export interface ChatMessage {
  id: string;
  rideId: string;
  riderId: string;
  driverId: string;
  senderId: string;
  senderName: string;
  text: string;
  createdAtMillis: number;
}

export interface PricingConfig {
  baseFare: number;
  perKmRate: number;
  perMinRate: number;
  minFare: number;
  maxFare: number;
  mostakbalMinFare: number;
  mostakbalMaxFare: number;
  surgeMultiplier: number;
  currencyLabel: string;
  motoBaseFare: number;
  motoPerKmRate: number;
  motoPerMinRate: number;
  motoMinFare: number;
  motoMaxFare: number;
  monthlySubscriptionFee: number;
  enforceSubscription: boolean;
  updatedAtMillis: number;
}

export interface AppReleaseConfig {
  latestVersionCode: number;
  latestVersionName: string;
  minSupportedVersionCode: number;
  updateUrl: string;
  releaseNotes: string;
  maintenanceMode: boolean;
  maintenanceMessage: string;
  updatedAtMillis: number;
}

export interface AdminNotification {
  id: string;
  targetUserId: string;
  targetName: string;
  title: string;
  body: string;
  createdAtMillis: number;
}

export const DEFAULT_PRICING_CONFIG: PricingConfig = {
  baseFare: 15,
  perKmRate: 7,
  perMinRate: 1,
  minFare: 25,
  maxFare: 60,
  mostakbalMinFare: 25,
  mostakbalMaxFare: 50,
  surgeMultiplier: 1,
  currencyLabel: 'EGP',
  motoBaseFare: 8,
  motoPerKmRate: 3.5,
  motoPerMinRate: 0.5,
  motoMinFare: 15,
  motoMaxFare: 40,
  monthlySubscriptionFee: 100,
  enforceSubscription: true,
  updatedAtMillis: 0,
};

export const DEFAULT_RELEASE_CONFIG: AppReleaseConfig = {
  latestVersionCode: 24,
  latestVersionName: '1.6',
  minSupportedVersionCode: 1,
  updateUrl: '',
  releaseNotes: '',
  maintenanceMode: false,
  maintenanceMessage: '',
  updatedAtMillis: 0,
};

export function isAdminEmail(email: string | null | undefined): boolean {
  return (email ?? '').trim().toLowerCase() === ADMIN_EMAIL;
}

export function isActiveForRider(status: RideStatus): boolean {
  return (
    status === 'OPEN' ||
    status === 'MATCHED' ||
    status === 'ARRIVED' ||
    status === 'IN_PROGRESS'
  );
}

export function isActiveForDriver(status: RideStatus): boolean {
  return status === 'MATCHED' || status === 'ARRIVED' || status === 'IN_PROGRESS';
}

export function isChatAvailable(status: RideStatus): boolean {
  return (
    status === 'MATCHED' ||
    status === 'ARRIVED' ||
    status === 'IN_PROGRESS' ||
    status === 'COMPLETED'
  );
}

export function displayFare(ride: Ride): number {
  return ride.agreedFare ?? ride.riderOfferFare;
}

export function vehicleSummaryOf(profile: Pick<UserProfile, 'vehicleColor' | 'vehicleMakeModel' | 'vehicleType'>): string {
  const summary = [profile.vehicleColor, profile.vehicleMakeModel]
    .map((s) => s.trim())
    .filter(Boolean)
    .join(' ');
  return summary || (profile.vehicleType === 'MOTORCYCLE' ? 'Motorcycle' : 'City Sedan');
}

export function minFareFor(
  pricing: PricingConfig,
  vehicleType: VehicleType,
  insideMostakbal = false,
): number {
  if (vehicleType === 'MOTORCYCLE') {
    return Math.max(1, pricing.motoMinFare);
  }
  return Math.max(1, insideMostakbal ? pricing.mostakbalMinFare : pricing.minFare);
}

export function maxFareFor(
  pricing: PricingConfig,
  vehicleType: VehicleType,
  insideMostakbal = false,
): number {
  const floor = minFareFor(pricing, vehicleType, insideMostakbal);
  if (vehicleType === 'MOTORCYCLE') {
    const raw = insideMostakbal
      ? Math.min(pricing.motoMaxFare, pricing.mostakbalMaxFare)
      : pricing.motoMaxFare;
    return Math.max(floor, raw);
  }
  const raw = insideMostakbal ? pricing.mostakbalMaxFare : pricing.maxFare;
  return Math.max(floor, raw);
}

export function hasValidDisplayName(name: string): boolean {
  const clean = name.trim();
  return clean.length >= 3 && clean !== 'Cargo User' && clean !== 'Cargo Rider';
}

export function hasValidMobile(mobile: string): boolean {
  return mobile.replace(/\D/g, '').length >= 10;
}

export function hasCompleteVehicleDetails(profile: UserProfile): boolean {
  const plateClean = profile.vehiclePlate.trim().toUpperCase();
  const makeClean = profile.vehicleMakeModel.trim();
  const colorClean = profile.vehicleColor.trim();
  const isAutoPlate =
    plateClean.length === 0 || (plateClean.startsWith('EMB-') && plateClean.length <= 7);
  return makeClean.length >= 3 && colorClean.length >= 2 && plateClean.length >= 3 && !isAutoPlate;
}

export function riderAccountEnabled(profile: UserProfile): boolean {
  return profile.hasRiderAccount || profile.preferredRole === 'RIDER';
}

export function captainAccountEnabled(profile: UserProfile): boolean {
  return (
    profile.hasCaptainAccount ||
    profile.preferredRole === 'DRIVER' ||
    profile.verificationStatus === 'VERIFIED' ||
    (!profile.hasRiderAccount &&
      (profile.verificationStatus !== 'NONE' || profile.docsUploadedCount > 0))
  );
}

export function canSwitchDualAccounts(profile: UserProfile): boolean {
  return (
    riderAccountEnabled(profile) &&
    captainAccountEnabled(profile) &&
    profile.verificationStatus === 'VERIFIED'
  );
}

export function requiresProfileCompletion(profile: UserProfile, isAdmin: boolean): boolean {
  if (isAdmin) return false;
  if (!hasValidDisplayName(profile.displayName) || !hasValidMobile(profile.mobileNumber)) {
    return true;
  }
  return false;
}

export function isValidHttpsUrlOrEmpty(raw: string): boolean {
  const value = raw.trim();
  if (!value) return true;
  try {
    const parsed = new URL(value);
    return parsed.protocol === 'https:';
  } catch {
    return false;
  }
}

export function isSafeTelPhone(raw: string): string {
  return raw.replace(/[^\d+]/g, '').slice(0, 20);
}
