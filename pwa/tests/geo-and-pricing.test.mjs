import assert from 'node:assert/strict';
import test from 'node:test';

import {
  calculateSuggestedFare,
  calibrateOsrmMinutes,
  decodeHex,
  encodeGeoHash,
  estimateMinutes,
  haversineKm,
  latLngToHex,
  neighborWindow,
} from '../src/geo/geoHash.ts';
import {
  contains,
  isMostakbalCity,
  isTripInsideMostakbalCity,
  PRIMARY_HUB,
  zoneNameFor,
} from '../src/geo/serviceArea.ts';
import {
  DEFAULT_PRICING_CONFIG,
  isAdminEmail,
  isSafeTelPhone,
  isValidHttpsUrlOrEmpty,
} from '../src/types/models.ts';

test('GeoHash encodes PRIMARY_HUB deterministically as 10-char hex cell', () => {
  const id = encodeGeoHash(PRIMARY_HUB.lat, PRIMARY_HUB.lng);
  assert.match(id, /^hx[0-9a-z]{8}$/);
  const decoded = decodeHex(id);
  assert.deepEqual(decoded, { q: 0, r: 0 });
});

test('GeoHash neighborWindow returns 7 unique ring-1 cells including center', () => {
  const center = encodeGeoHash(PRIMARY_HUB.lat, PRIMARY_HUB.lng);
  const windowCells = neighborWindow(PRIMARY_HUB.lat, PRIMARY_HUB.lng);
  assert.equal(windowCells.length, 7);
  assert.equal(new Set(windowCells).size, 7);
  assert.ok(windowCells.includes(center));
  assert.ok(latLngToHex(30.1725, 31.5445).q !== undefined);
});

test('ServiceArea polygon accurately accepts interior cities and rejects outside points', () => {
  assert.equal(contains(30.1656, 31.5511), true); // El-Mostakbal
  assert.equal(contains(30.1445, 31.6399), true); // El Shorouk
  assert.equal(contains(30.2283, 31.4750), true); // Obour
  assert.equal(contains(30.0956, 31.6349), true); // Madinaty
  assert.equal(contains(30.0444, 31.2357), false); // Downtown Cairo
  assert.equal(contains(31.2001, 29.9187), false); // Alexandria
});

test('Mostakbal inner zone check separates internal trips from cross-city trips', () => {
  const mostakbalA = { lat: 30.1656, lng: 31.5511 };
  const mostakbalB = { lat: 30.1725, lng: 31.5445 };
  const madinaty = { lat: 30.0956, lng: 31.6349 };
  assert.equal(isMostakbalCity(mostakbalA.lat, mostakbalA.lng), true);
  assert.equal(isTripInsideMostakbalCity(mostakbalA, mostakbalB), true);
  assert.equal(isTripInsideMostakbalCity(mostakbalA, madinaty), false);
  assert.equal(zoneNameFor(madinaty.lat, madinaty.lng, true), 'مدينتي');
});

test('Pricing and ETA calibration respect configured bounds', () => {
  const km = haversineKm({ lat: 30.1656, lng: 31.5511 }, { lat: 30.1445, lng: 31.6399 });
  assert.ok(km > 7 && km < 12);
  const etaCar = estimateMinutes(km, 'CAR');
  const etaMoto = estimateMinutes(km, 'MOTORCYCLE');
  assert.ok(etaMoto <= etaCar);
  assert.ok(calibrateOsrmMinutes(km, 600, 'CAR') >= 2);
  // 3.6 km inside Mostakbal City should be ~7 min by car even if raw OSM duration is inflated
  assert.equal(estimateMinutes(3.6, 'CAR'), 7);
  assert.equal(calibrateOsrmMinutes(3.0, 975, 'CAR'), 6);
  assert.equal(calibrateOsrmMinutes(3.6, 720, 'CAR'), 7);
  assert.equal(calibrateOsrmMinutes(10.0, 600, 'CAR'), 10);

  // New Mostakbal City landmarks must be strictly inside Mostakbal City bounds
  assert.equal(isMostakbalCity(30.16485, 31.56250), true); // A1 Future City
  assert.equal(isMostakbalCity(30.16335, 31.56315), true); // Al-Yasmin Club
  assert.equal(isMostakbalCity(30.16700, 31.56940), true); // Al-Yasmin Club 2
  assert.equal(isMostakbalCity(30.16265, 31.54760), true); // Al-Yasmin Club 3
  assert.equal(isMostakbalCity(30.16655, 31.53810), true); // University Of East Capital

  const carMostakbal = calculateSuggestedFare(2, 5, DEFAULT_PRICING_CONFIG, 'CAR', true);
  assert.ok(carMostakbal >= DEFAULT_PRICING_CONFIG.mostakbalMinFare);
  assert.ok(carMostakbal <= DEFAULT_PRICING_CONFIG.mostakbalMaxFare);

  const motoFare = calculateSuggestedFare(3, 6, DEFAULT_PRICING_CONFIG, 'MOTORCYCLE', false);
  assert.ok(motoFare >= DEFAULT_PRICING_CONFIG.motoMinFare);
  assert.ok(motoFare <= DEFAULT_PRICING_CONFIG.motoMaxFare);
});

test('Input validation helpers enforce HTTPS URLs, safe tel, and admin check', () => {
  assert.equal(isValidHttpsUrlOrEmpty(''), true);
  assert.equal(isValidHttpsUrlOrEmpty('https://cargo.example.com/app.apk'), true);
  assert.equal(isValidHttpsUrlOrEmpty('http://insecure.example.com'), false);
  assert.equal(isValidHttpsUrlOrEmpty('javascript:alert(1)'), false);
  assert.equal(isSafeTelPhone('+20 103-173-0512abc'), '+201031730512');
  assert.equal(isAdminEmail('DOMTYADHAM77@gmail.com'), true);
  assert.equal(isAdminEmail('other@example.com'), false);
});
