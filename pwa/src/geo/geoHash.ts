import {
  DEFAULT_PRICING_CONFIG,
  maxFareFor,
  minFareFor,
  type LatLng,
  type PricingConfig,
  type VehicleType,
} from '../types/models.ts';

const SQRT3 = 1.7320508075688772;
const METERS_PER_DEG_LAT = 111_320.0;
const REF_LAT = 30.1656;
const REF_LNG = 31.5511;
const METERS_PER_DEG_LNG = 111_320.0 * Math.cos((REF_LAT * Math.PI) / 180);

export const HEX_RADIUS_METERS = 850.0;
const HEX_CODE_OFFSET = 839_808;

export interface HexCell {
  q: number;
  r: number;
}

const AXIAL_DIRECTIONS: readonly HexCell[] = [
  { q: 0, r: 0 },
  { q: 1, r: 0 },
  { q: 1, r: -1 },
  { q: 0, r: -1 },
  { q: -1, r: 0 },
  { q: -1, r: 1 },
  { q: 0, r: 1 },
];

function clamp(v: number, min: number, max: number): number {
  return Math.min(max, Math.max(min, v));
}

function toRad(deg: number): number {
  return (deg * Math.PI) / 180;
}

export function encodeHexCell(cell: HexCell): string {
  const qCode = Math.trunc(clamp(cell.q + HEX_CODE_OFFSET, 0, 1_679_615))
    .toString(36)
    .padStart(4, '0');
  const rCode = Math.trunc(clamp(cell.r + HEX_CODE_OFFSET, 0, 1_679_615))
    .toString(36)
    .padStart(4, '0');
  return `hx${qCode}${rCode}`;
}

export function latLngToHex(lat: number, lng: number): HexCell {
  const xMeters = (clamp(lng, -179.9999, 179.9999) - REF_LNG) * METERS_PER_DEG_LNG;
  const yMeters = (clamp(lat, -89.9999, 89.9999) - REF_LAT) * METERS_PER_DEG_LAT;

  const qFrac = ((SQRT3 / 3.0) * xMeters - (1.0 / 3.0) * yMeters) / HEX_RADIUS_METERS;
  const rFrac = ((2.0 / 3.0) * yMeters) / HEX_RADIUS_METERS;
  const sFrac = -qFrac - rFrac;

  let rq = Math.round(qFrac);
  let rr = Math.round(rFrac);
  const rs = Math.round(sFrac);

  const qDiff = Math.abs(rq - qFrac);
  const rDiff = Math.abs(rr - rFrac);
  const sDiff = Math.abs(rs - sFrac);

  if (qDiff > rDiff && qDiff > sDiff) {
    rq = -rr - rs;
  } else if (rDiff > sDiff) {
    rr = -rq - rs;
  }
  return { q: rq === 0 ? 0 : rq, r: rr === 0 ? 0 : rr };
}

export function encodeGeoHash(lat: number, lng: number): string {
  return encodeHexCell(latLngToHex(lat, lng));
}

export function decodeHex(hexId: string): HexCell | null {
  if (!hexId.startsWith('hx') || hexId.length !== 10) return null;
  const q = Number.parseInt(hexId.slice(2, 6), 36);
  const r = Number.parseInt(hexId.slice(6, 10), 36);
  if (Number.isNaN(q) || Number.isNaN(r)) return null;
  return { q: q - HEX_CODE_OFFSET, r: r - HEX_CODE_OFFSET };
}

export function neighborWindow(lat: number, lng: number): string[] {
  const center = latLngToHex(lat, lng);
  const out = new Set<string>();
  for (const d of AXIAL_DIRECTIONS) {
    out.add(encodeHexCell({ q: center.q + d.q, r: center.r + d.r }));
  }
  return Array.from(out);
}

export function exactHaversineMeters(a: LatLng, b: LatLng): number {
  const rMeters = 6_371_000.0;
  const dLat = toRad(b.lat - a.lat);
  const dLng = toRad(b.lng - a.lng);
  const sinLat = Math.sin(dLat / 2.0);
  const sinLng = Math.sin(dLng / 2.0);
  const h =
    sinLat * sinLat + Math.cos(toRad(a.lat)) * Math.cos(toRad(b.lat)) * sinLng * sinLng;
  const c = 2.0 * Math.atan2(Math.sqrt(h), Math.sqrt(Math.max(0.0, 1.0 - h)));
  return rMeters * c;
}

export function haversineKm(a: LatLng, b: LatLng): number {
  return Math.max(0.1, exactHaversineMeters(a, b) / 1000.0);
}

export function estimateRoadKm(straightLineKm: number): number {
  return Math.max(0.2, Math.round(straightLineKm * 1.3 * 10) / 10);
}

export function bearingDegrees(from: LatLng, to: LatLng): number {
  const lat1 = toRad(from.lat);
  const lat2 = toRad(to.lat);
  const dLng = toRad(to.lng - from.lng);
  const y = Math.sin(dLng) * Math.cos(lat2);
  const x =
    Math.cos(lat1) * Math.sin(lat2) - Math.sin(lat1) * Math.cos(lat2) * Math.cos(dLng);
  const deg = (Math.atan2(y, x) * 180.0) / Math.PI;
  return (deg + 360.0) % 360.0;
}

export function estimateMinutes(distanceKm: number, vehicleType: VehicleType = 'CAR'): number {
  const speedKmh = vehicleType === 'MOTORCYCLE' ? 38.0 : 32.0;
  const mins = Math.round((distanceKm / speedKmh) * 60.0 + 0.5);
  return Math.trunc(clamp(mins, 2, 180));
}

export function calibrateOsrmMinutes(
  distanceKm: number,
  osrmDurationSeconds: number,
  vehicleType: VehicleType = 'CAR',
): number {
  const rawMins = osrmDurationSeconds / 60.0;
  const isMoto = vehicleType === 'MOTORCYCLE';
  const adjustedRaw = isMoto ? Math.round(rawMins * 0.85) : Math.round(rawMins);
  const urbanCapSpeed = isMoto ? 38.0 : 32.0;
  const urbanMaxMins = Math.max(2, Math.round((distanceKm / urbanCapSpeed) * 60.0 + 0.5));
  const minSpeed = isMoto ? 75.0 : 65.0;
  const minPhysical = Math.max(2, Math.round((distanceKm / minSpeed) * 60.0));
  return Math.trunc(clamp(Math.max(Math.min(adjustedRaw, urbanMaxMins), minPhysical), 2, 240));
}

export function calculateSuggestedFare(
  distanceKm: number,
  etaMinutes: number,
  pricing: PricingConfig = DEFAULT_PRICING_CONFIG,
  vehicleType: VehicleType = 'CAR',
  insideMostakbal = false,
): number {
  const base = vehicleType === 'MOTORCYCLE' ? pricing.motoBaseFare : pricing.baseFare;
  const perKm = vehicleType === 'MOTORCYCLE' ? pricing.motoPerKmRate : pricing.perKmRate;
  const perMin = vehicleType === 'MOTORCYCLE' ? pricing.motoPerMinRate : pricing.perMinRate;
  const minF = minFareFor(pricing, vehicleType, insideMostakbal);
  const maxF = maxFareFor(pricing, vehicleType, insideMostakbal);
  const raw = (base + distanceKm * perKm + etaMinutes * perMin) * pricing.surgeMultiplier;
  return clamp(Math.round(raw), minF, maxF);
}
