import type { CityPlace, LatLng, VehicleType } from '../types/models.ts';
import {
  calibrateOsrmMinutes,
  estimateMinutes,
  estimateRoadKm,
  haversineKm,
} from './geoHash.ts';
import {
  MAX_LAT,
  MAX_LNG,
  MIN_LAT,
  MIN_LNG,
  SERVICE_AREA_LANDMARKS,
  contains,
} from './serviceArea.ts';

export interface RouteResult {
  points: LatLng[];
  distanceKm: number;
  etaMinutes: number;
  source: 'valhalla' | 'osrm' | 'offline';
}

function normalizeArabic(raw: string): string {
  return raw
    .trim()
    .toLowerCase()
    .replace(/[\u064B-\u065F\u0670\u0640]/g, '')
    .replace(/[أإآٱ]/g, 'ا')
    .replace(/ة/g, 'ه')
    .replace(/ى/g, 'ي')
    .replace(/[ؤئ]/g, (c) => (c === 'ؤ' ? 'و' : 'ي'))
    .replace(/[٠-٩]/g, (d) => String('٠١٢٣٤٥٦٧٨٩'.indexOf(d)))
    .replace(/[-_/\\.,·،()[\]:!]+/g, ' ')
    .replace(/\s+/g, ' ')
    .trim();
}

const BILINGUAL_SEARCH_GROUPS: string[][] = [
  ['الياسمين', 'ياسمين', 'yasmin', 'yasmine', 'al yasmin', 'alyasmin'],
  ['مكتبه فكره', 'فكره', 'fikra'],
  ['نادي', 'club', 'sport'],
  ['بنزينه', 'محطه بنزين', 'وقود', 'gas', 'station', 'fuel', 'petrol'],
  ['a1', 'a1 future city', 'a1 gas station', 'future city'],
  ['المستقبل', 'مستقبل', 'mostakbal', 'mustakbal', 'future'],
  ['جامعة', 'جامعه', 'university', 'uec'],
  ['شرق العاصمه', 'east capital', 'eastcapital', 'uec'],
  ['الشروق', 'شروق', 'shorouk', 'shorok'],
  ['العبور', 'عبور', 'obour', 'obor'],
  ['مدينتي', 'madinaty', 'madinty'],
  ['كارفور', 'carrefour'],
  ['بوابه', 'gate'],
  ['مول', 'mall'],
  ['مستشفي', 'hospital', 'medical', 'imc'],
];

function tokenMatchesHaystack(token: string, haystack: string): boolean {
  if (haystack.includes(token)) return true;
  for (const group of BILINGUAL_SEARCH_GROUPS) {
    const normalizedGroup = group.map(normalizeArabic);
    if (normalizedGroup.some((g) => g === token || g.split(' ').includes(token))) {
      if (normalizedGroup.some((alt) => haystack.includes(alt))) {
        return true;
      }
    }
  }
  return false;
}

function decodePolyline6(encoded: string): LatLng[] {
  const coords: LatLng[] = [];
  let index = 0;
  let lat = 0;
  let lng = 0;
  while (index < encoded.length) {
    let shift = 0;
    let result = 0;
    let b: number;
    do {
      b = encoded.charCodeAt(index++) - 63;
      result |= (b & 0x1f) << shift;
      shift += 5;
    } while (b >= 0x20 && index < encoded.length);
    const dLat = result & 1 ? ~(result >> 1) : result >> 1;
    lat += dLat;

    shift = 0;
    result = 0;
    do {
      b = encoded.charCodeAt(index++) - 63;
      result |= (b & 0x1f) << shift;
      shift += 5;
    } while (b >= 0x20 && index < encoded.length);
    const dLng = result & 1 ? ~(result >> 1) : result >> 1;
    lng += dLng;
    coords.push({ lat: lat / 1e6, lng: lng / 1e6 });
  }
  return coords;
}

async function fetchWithTimeout(
  url: string,
  options: RequestInit,
  timeoutMs = 5500,
): Promise<Response> {
  const controller = new AbortController();
  const id = window.setTimeout(() => controller.abort(), timeoutMs);
  try {
    return await fetch(url, { ...options, signal: controller.signal });
  } finally {
    window.clearTimeout(id);
  }
}

const MAX_ROUTE_CACHE = 80;
const MAX_SEARCH_CACHE = 100;
const MAX_REVERSE_CACHE = 60;
const SEARCH_CACHE_TTL_MS = 10 * 60 * 1000;

const routeCache = new Map<string, RouteResult>();
const inFlightRoutes = new Map<string, Promise<RouteResult>>();
const searchCache = new Map<string, { results: CityPlace[]; ts: number }>();
const reverseCache = new Map<string, string>();
const inFlightReverse = new Map<string, Promise<string>>();

function lruSet<T>(map: Map<string, T>, key: string, value: T, max: number) {
  if (map.has(key)) map.delete(key);
  map.set(key, value);
  if (map.size > max) {
    const oldestKey = map.keys().next().value;
    if (oldestKey !== undefined) map.delete(oldestKey);
  }
}

function lruGet<T>(map: Map<string, T>, key: string): T | undefined {
  const val = map.get(key);
  if (val === undefined) return undefined;
  map.delete(key);
  map.set(key, val);
  return val;
}

export async function fetchDrivingRoute(
  from: LatLng,
  to: LatLng,
  vehicleType: VehicleType = 'CAR',
): Promise<RouteResult> {
  const straightKm = haversineKm(from, to);
  if (straightKm < 0.05) {
    return {
      points: [from, to],
      distanceKm: 0.1,
      etaMinutes: 2,
      source: 'offline',
    };
  }

  const cacheKey = `${vehicleType}:${from.lat.toFixed(4)},${from.lng.toFixed(4)}->${to.lat.toFixed(4)},${to.lng.toFixed(4)}`;
  const cached = lruGet(routeCache, cacheKey);
  if (cached) return cached;

  const existing = inFlightRoutes.get(cacheKey);
  if (existing) return existing;

  const task = (async (): Promise<RouteResult> => {
    // 1) Valhalla (compact response without unused turn-by-turn text instructions)
    try {
      const body = {
        locations: [
          { lat: from.lat, lon: from.lng },
          { lat: to.lat, lon: to.lng },
        ],
        costing: vehicleType === 'MOTORCYCLE' ? 'motorcycle' : 'auto',
        alternates: 0,
        directions_options: { units: 'kilometers', directions_type: 'none' },
      };
      const res = await fetchWithTimeout('https://valhalla1.openstreetmap.de/route', {
        method: 'POST',
        headers: { 'Content-Type': 'application/json' },
        body: JSON.stringify(body),
      });
      if (res.ok) {
        const json = (await res.json()) as {
          trip?: {
            summary?: { length?: number; time?: number };
            legs?: Array<{ shape?: string }>;
          };
        };
        const distKm = Number(json.trip?.summary?.length ?? 0);
        const timeSec = Number(json.trip?.summary?.time ?? 0);
        const shape = json.trip?.legs?.[0]?.shape ?? '';
        if (distKm > 0 && shape) {
          const points = decodePolyline6(shape);
          if (points.length >= 2) {
            const result: RouteResult = {
              points,
              distanceKm: Math.max(0.2, Math.round(distKm * 10) / 10),
              etaMinutes: calibrateOsrmMinutes(distKm, timeSec, vehicleType),
              source: 'valhalla',
            };
            lruSet(routeCache, cacheKey, result, MAX_ROUTE_CACHE);
            return result;
          }
        }
      }
    } catch {
      // Fall through to OSRM
    }

    // 2) OSRM public mirrors (simplified geometry, no steps text)
    const osrmHosts = [
      'https://router.project-osrm.org/route/v1/driving',
      'https://routing.openstreetmap.de/routed-car/route/v1/driving',
    ];
    for (const host of osrmHosts) {
      try {
        const url = `${host}/${from.lng.toFixed(6)},${from.lat.toFixed(6)};${to.lng.toFixed(6)},${to.lat.toFixed(6)}?overview=simplified&geometries=geojson&steps=false`;
        const res = await fetchWithTimeout(url, { method: 'GET' });
        if (!res.ok) continue;
        const json = (await res.json()) as {
          routes?: Array<{
            distance?: number;
            duration?: number;
            geometry?: { coordinates?: Array<[number, number]> };
          }>;
        };
        const route = json.routes?.[0];
        const coords = route?.geometry?.coordinates;
        if (route && coords && coords.length >= 2) {
          const distKm = Math.max(0.2, Math.round(((route.distance ?? 0) / 1000) * 10) / 10);
          const durSec = Number(route.duration ?? 0);
          const result: RouteResult = {
            points: coords.map(([lng, lat]) => ({ lat, lng })),
            distanceKm: distKm,
            etaMinutes: calibrateOsrmMinutes(distKm, durSec, vehicleType),
            source: 'osrm',
          };
          lruSet(routeCache, cacheKey, result, MAX_ROUTE_CACHE);
          return result;
        }
      } catch {
        // Try next fallback
      }
    }

    // 3) Offline Haversine road-factor estimate
    const roadKm = estimateRoadKm(straightKm);
    return {
      points: [from, to],
      distanceKm: roadKm,
      etaMinutes: estimateMinutes(roadKm, vehicleType),
      source: 'offline',
    };
  })();

  inFlightRoutes.set(cacheKey, task);
  try {
    return await task;
  } finally {
    inFlightRoutes.delete(cacheKey);
  }
}

export async function searchPlaces(
  rawQuery: string,
  bias?: LatLng,
): Promise<CityPlace[]> {
  const trimmed = rawQuery.trim();
  if (!trimmed) {
    return [...SERVICE_AREA_LANDMARKS];
  }

  const qNorm = normalizeArabic(trimmed);
  const tokens = qNorm.split(/\s+/).filter(Boolean);
  const localMatches = SERVICE_AREA_LANDMARKS.filter((p) => {
    const haystack = normalizeArabic(`${p.name} ${p.subtitle}`);
    return tokens.every((token) => tokenMatchesHaystack(token, haystack));
  });

  if (localMatches.length >= 6 || trimmed.length < 3) {
    return localMatches.slice(0, 25);
  }

  const centerLat = bias?.lat ?? 30.1656;
  const centerLng = bias?.lng ?? 31.5511;
  const cacheKey = `${qNorm}:${centerLat.toFixed(2)},${centerLng.toFixed(2)}`;
  const cached = lruGet(searchCache, cacheKey);
  if (cached && Date.now() - cached.ts < SEARCH_CACHE_TTL_MS) {
    return cached.results;
  }

  // Query Photon inside service area bbox (matches Android RoutingAndGeocoding.kt)
  try {
    const url =
      `https://photon.komoot.io/api/?q=${encodeURIComponent(trimmed)}` +
      `&limit=10&lat=${centerLat.toFixed(4)}&lon=${centerLng.toFixed(4)}` +
      `&bbox=${MIN_LNG},${MIN_LAT},${MAX_LNG},${MAX_LAT}`;
    const res = await fetchWithTimeout(url, { method: 'GET' }, 4500);
    if (res.ok) {
      const json = (await res.json()) as {
        features?: Array<{
          geometry?: { coordinates?: [number, number] };
          properties?: {
            osm_id?: number;
            name?: string;
            street?: string;
            district?: string;
            city?: string;
          };
        }>;
      };
      const remote: CityPlace[] = [];
      for (const f of json.features ?? []) {
        const coords = f.geometry?.coordinates;
        if (!coords) continue;
        const [lng, lat] = coords;
        if (!contains(lat, lng)) continue;
        const name = (f.properties?.name ?? f.properties?.street ?? '').trim();
        if (!name) continue;
        const sub = [f.properties?.district, f.properties?.city]
          .filter(Boolean)
          .join(' · ');
        remote.push({
          id: `photon_${f.properties?.osm_id ?? `${lat.toFixed(5)}_${lng.toFixed(5)}`}`,
          name,
          subtitle: sub || 'داخل نطاق خدمة كار جو',
          lat,
          lng,
        });
      }
      const seen = new Set(localMatches.map((m) => m.name));
      const merged = [...localMatches, ...remote.filter((r) => !seen.has(r.name))].slice(0, 25);
      lruSet(searchCache, cacheKey, { results: merged, ts: Date.now() }, MAX_SEARCH_CACHE);
      return merged;
    }
  } catch {
    // Return local matches only
  }

  return localMatches.slice(0, 25);
}

export async function reverseGeocode(lat: number, lng: number, isArabic: boolean): Promise<string> {
  // Prefer nearest named landmark if within 300m
  let nearest: CityPlace | null = null;
  let nearestKm = 999;
  for (const lm of SERVICE_AREA_LANDMARKS) {
    const km = haversineKm({ lat, lng }, { lat: lm.lat, lng: lm.lng });
    if (km < nearestKm) {
      nearestKm = km;
      nearest = lm;
    }
  }
  if (nearest && nearestKm <= 0.25) {
    return nearest.name;
  }

  const lang = isArabic ? 'ar' : 'en';
  const cacheKey = `${lang}:${lat.toFixed(4)},${lng.toFixed(4)}`;
  const cached = lruGet(reverseCache, cacheKey);
  if (cached) return cached;

  const existing = inFlightReverse.get(cacheKey);
  if (existing) return existing;

  const task = (async (): Promise<string> => {
    try {
      const url = `https://nominatim.openstreetmap.org/reverse?format=json&lat=${lat.toFixed(6)}&lon=${lng.toFixed(6)}&accept-language=${lang}`;
      const res = await fetchWithTimeout(url, { method: 'GET' }, 4500);
      if (res.ok) {
        const json = (await res.json()) as {
          name?: string;
          address?: {
            road?: string;
            neighbourhood?: string;
            suburb?: string;
            city?: string;
          };
        };
        const parts = [
          json.name,
          json.address?.road,
          json.address?.neighbourhood ?? json.address?.suburb,
        ].filter((p): p is string => Boolean(p && p.trim()));
        if (parts.length > 0) {
          const label = Array.from(new Set(parts)).slice(0, 2).join('، ');
          lruSet(reverseCache, cacheKey, label, MAX_REVERSE_CACHE);
          return label;
        }
      }
    } catch {
      // Fall back to coordinate label
    }

    if (nearest && nearestKm <= 1.2) {
      return isArabic ? `بالقرب من ${nearest.name}` : `Near ${nearest.name}`;
    }
    return `${lat.toFixed(5)}, ${lng.toFixed(5)}`;
  })();

  inFlightReverse.set(cacheKey, task);
  try {
    return await task;
  } finally {
    inFlightReverse.delete(cacheKey);
  }
}
