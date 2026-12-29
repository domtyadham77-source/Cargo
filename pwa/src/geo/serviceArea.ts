import type { CityPlace, LatLng } from '../types/models.ts';

/**
 * Irregular service-area geofence mirrored 1:1 from Android `ServiceArea.kt`:
 *   - El-Mostakbal City / El-Hikestep
 *   - El Shorouk City
 *   - Obour City
 *   - Madinaty
 */
export const MIN_LAT = 30.045;
export const MAX_LAT = 30.285;
export const MIN_LNG = 31.400;
export const MAX_LNG = 31.710;

export const MAP_SCROLL_MIN_LAT = 30.015;
export const MAP_SCROLL_MAX_LAT = 30.325;
export const MAP_SCROLL_MIN_LNG = 31.355;
export const MAP_SCROLL_MAX_LNG = 31.750;

export const PRIMARY_HUB: LatLng = { lat: 30.1656, lng: 31.5511 };

export const POLYGON: readonly LatLng[] = [
  { lat: 30.2680, lng: 31.4100 }, // NW Obour City
  { lat: 30.2850, lng: 31.5150 }, // N Obour / New Obour
  { lat: 30.2150, lng: 31.6100 }, // NE Ismailia Rd corridor
  { lat: 30.1950, lng: 31.6920 }, // NE El Shorouk City
  { lat: 30.1300, lng: 31.6950 }, // E El Shorouk City
  { lat: 30.1050, lng: 31.7080 }, // E Madinaty / New Cairo east perimeter
  { lat: 30.0520, lng: 31.6950 }, // SE Madinaty / Craft Zone & B12
  { lat: 30.0480, lng: 31.6020 }, // SW Madinaty / Gate 1 Suez Rd
  { lat: 30.1020, lng: 31.5650 }, // S El Shorouk / Mostakbal border
  { lat: 30.1380, lng: 31.4700 }, // SW El-Mostakbal / Hikestep
  { lat: 30.1800, lng: 31.4020 }, // W Obour Market / Salam border
];

export const SERVICE_AREA_LANDMARKS: readonly CityPlace[] = [
  { id: 'mostakbal_center', name: 'مدينة المستقبل (الهايكستب)', subtitle: 'El-Mostakbal Center · مركز الخدمة الرئيسي', lat: 30.16560, lng: 31.55110 },
  { id: 'mostakbal_gate', name: 'بوابة مدينة المستقبل', subtitle: 'طريق الإسماعيلية الصحراوي', lat: 30.17250, lng: 31.54450 },
  { id: 'mostakbal_services', name: 'منطقة الخدمات والسوق', subtitle: 'مدينة المستقبل', lat: 30.16180, lng: 31.55680 },
  { id: 'mostakbal_a1_gas', name: 'محطة بنزين A1 مدينة المستقبل', subtitle: 'A1 Future City · A1 Gas Station', lat: 30.16485, lng: 31.56250 },
  { id: 'lrt_future', name: 'محطة القطار الكهربائي - المستقبل (LRT)', subtitle: 'محطة المستقبل · طريق الإسماعيلية', lat: 30.17312, lng: 31.55410 },
  { id: 'lrt_obour', name: 'محطة القطار الكهربائي - العبور (LRT)', subtitle: 'محطة العبور · طريق الإسماعيلية', lat: 30.16293, lng: 31.48161 },
  { id: 'lrt_shorouk', name: 'محطة القطار الكهربائي - الشروق (LRT)', subtitle: 'محطة الشروق · طريق الإسماعيلية', lat: 30.17963, lng: 31.60580 },
  { id: 'lrt_new_heliopolis', name: 'محطة هليوبوليس الجديدة (LRT)', subtitle: 'القطار الكهربائي · شرق الشروق', lat: 30.18373, lng: 31.65267 },
  { id: 'shorouk_center', name: 'مدينة الشروق', subtitle: 'El Shorouk Center · وسط الشروق', lat: 30.14450, lng: 31.63990 },
  { id: 'dar_misr_shorouk', name: 'كمبوند دار مصر الشروق', subtitle: 'مدينة الشروق', lat: 30.16044, lng: 31.63819 },
  { id: 'paradise_shorouk', name: 'كمبوند باراديس الشروق', subtitle: 'مدينة الشروق', lat: 30.15610, lng: 31.65696 },
  { id: 'madinaty_center', name: 'مدينتي - المنطقة المركزية', subtitle: 'Madinaty Central · القاهرة الجديدة', lat: 30.09560, lng: 31.63490 },
  { id: 'madinaty_gate_1', name: 'بوابة مدينتي ١ (Gate 1)', subtitle: 'مدينتي · طريق القاهرة السويس', lat: 30.08990, lng: 31.61910 },
  { id: 'madinaty_gate_2', name: 'بوابة مدينتي ٢ (Gate 2)', subtitle: 'مدخل مدينتي · أوبن إير مول', lat: 30.10883, lng: 31.63307 },
  { id: 'madinaty_gate_3', name: 'بوابة مدينتي ٣ (Gate 3)', subtitle: 'مدينتي · البوابة الوسطى', lat: 30.09160, lng: 31.62380 },
  { id: 'madinaty_gate_5', name: 'بوابة مدينتي ٥ (Gate 5)', subtitle: 'مدينتي · المدخل الشرقي وإيست هاب', lat: 30.09150, lng: 31.64400 },
  { id: 'madinaty_craft_zone', name: 'كرافت زون مدينتي (Craft Zone)', subtitle: 'مدينتي · المنطقة الحرفية والخدمية', lat: 30.06500, lng: 31.66800 },
  { id: 'obour_center', name: 'مدينة العبور', subtitle: 'Obour Center · وسط العبور', lat: 30.22830, lng: 31.47500 },
  { id: 'high_city_obour', name: 'كمبوند هاي سيتي العبور', subtitle: 'مدينة العبور', lat: 30.22550, lng: 31.46174 },
  { id: 'amoun_obour', name: 'الحي الترفيهي وميدان آمون', subtitle: 'مدينة العبور', lat: 30.18627, lng: 31.46860 },
  { id: 'obour_shabab', name: 'إسكان الشباب العبور', subtitle: 'طريق بلبيس · العبور', lat: 30.27276, lng: 31.48439 },
  { id: 'obour_new', name: 'العبور الجديدة', subtitle: 'شمال مدينة العبور', lat: 30.26100, lng: 31.50150 },
  { id: 'nahda_city', name: 'مدينة النهضة', subtitle: 'السلام · النهضة', lat: 30.16069, lng: 31.43364 },
  { id: 'edu_east_capital', name: 'جامعة شرق العاصمة (UEC)', subtitle: 'University Of East Capital · مدينة المستقبل', lat: 30.16655, lng: 31.53810 },
  { id: 'edu_bue', name: 'الجامعة البريطانية في مصر (BUE)', subtitle: 'طريق السويس / الشروق · الحي الجامعي', lat: 30.11874, lng: 31.61143 },
  { id: 'edu_miu', name: 'جامعة مصر الدولية (MIU)', subtitle: 'طريق مصر الإسماعيلية · العبور', lat: 30.16943, lng: 31.49299 },
  { id: 'edu_aou', name: 'الجامعة العربية المفتوحة (AOU)', subtitle: 'مدينة الشروق', lat: 30.15500, lng: 31.61247 },
  { id: 'edu_shorouk_academy', name: 'أكاديمية الشروق', subtitle: 'مدينة الشروق · طريق السويس', lat: 30.11956, lng: 31.60685 },
  { id: 'edu_bism_madinaty', name: 'المدرسة البريطانية الدولية بمدينتي (BISM)', subtitle: 'مدينتي · الحي التعليمي', lat: 30.10770, lng: 31.64390 },
  { id: 'edu_nis_shorouk', name: 'مدارس NIS الدولية الشروق', subtitle: 'مدينة الشروق', lat: 30.15922, lng: 31.59357 },
  { id: 'edu_falcon_shorouk', name: 'مدرسة فالكون الشروق', subtitle: 'شارع جمال عبد الناصر · الشروق', lat: 30.13576, lng: 31.66375 },
  { id: 'edu_stem_obour', name: 'مدرسة STEM القليوبية العبور', subtitle: 'مدينة العبور', lat: 30.22648, lng: 31.44861 },
  { id: 'edu_japanese_obour', name: 'المدرسة اليابانية بالعبور', subtitle: 'مدينة العبور', lat: 30.19368, lng: 31.48053 },
  { id: 'edu_oxford_obour', name: 'أكسفورد مودرن سكول العبور', subtitle: 'مدينة العبور', lat: 30.20962, lng: 31.44813 },
  { id: 'mall_carrefour_obour', name: 'كارفور العبور (جولف سيتي)', subtitle: 'طريق مصر الإسماعيلية · العبور', lat: 30.17446, lng: 31.47597 },
  { id: 'obour_golf', name: 'جولف سيتي مول العبور', subtitle: 'طريق مصر الإسماعيلية · العبور', lat: 30.17428, lng: 31.47614 },
  { id: 'mall_carrefour_shorouk', name: 'كارفور الشروق (طريق الشهداء)', subtitle: 'مدخل الشروق · طريق الشهداء', lat: 30.17449, lng: 31.59360 },
  { id: 'shorouk_panoramic', name: 'بانوراما مول الشروق', subtitle: 'مدخل الشروق · طريق الإسماعيلية', lat: 30.13260, lng: 31.61220 },
  { id: 'mall_terrace', name: 'تيراس مول الشروق', subtitle: 'مدينة الشروق', lat: 30.15074, lng: 31.62709 },
  { id: 'mall_sky', name: 'سكاي مول الشروق', subtitle: 'طريق الشهداء · الشروق', lat: 30.17098, lng: 31.59619 },
  { id: 'mall_value', name: 'فاليو مول الشروق', subtitle: 'مدينة الشروق', lat: 30.15580, lng: 31.64045 },
  { id: 'mall_town_center_shorouk', name: 'تاون سنتر مول الشروق', subtitle: 'وسط مدينة الشروق', lat: 30.16381, lng: 31.63831 },
  { id: 'mall_future_shorouk', name: 'فيوتشر مول الشروق', subtitle: 'مدينة الشروق', lat: 30.16444, lng: 31.65153 },
  { id: 'mall_country', name: 'كانتري مول الشروق', subtitle: 'مدينة الشروق', lat: 30.16378, lng: 31.61203 },
  { id: 'mall_the_gate', name: 'مول البوابة ومون يارد', subtitle: 'مدينة الشروق', lat: 30.16288, lng: 31.64044 },
  { id: 'mall_marbella', name: 'ماربيلا مول الشروق', subtitle: 'مدينة الشروق', lat: 30.13911, lng: 31.63318 },
  { id: 'mall_high_city', name: 'هاي سيتي مول العبور', subtitle: 'العبور', lat: 30.22404, lng: 31.46046 },
  { id: 'mall_open_air', name: 'أوبن إير مول مدينتي (Open Air Mall)', subtitle: 'مدينتي · بوابة ٢', lat: 30.10778, lng: 31.62718 },
  { id: 'mall_carrefour_madinaty', name: 'كارفور مدينتي (Carrefour)', subtitle: 'مدينتي · أوبن إير مول', lat: 30.10600, lng: 31.62950 },
  { id: 'mall_arabesque', name: 'أرابيسك مول مدينتي (Arabesque)', subtitle: 'مدينتي · منطقة الخدمات', lat: 30.08350, lng: 31.64500 },
  { id: 'mall_south_park', name: 'ساوث بارك مدينتي (South Park)', subtitle: 'مدينتي · مجمع المطاعم والحدائق', lat: 30.07920, lng: 31.64150 },
  { id: 'mall_east_hub', name: 'إيست هاب مدينتي (East Hub)', subtitle: 'مدينتي · المركز التجاري الشرقي', lat: 30.08950, lng: 31.65200 },
  { id: 'obour_market', name: 'سوق العبور للجملة', subtitle: 'طريق الإسماعيلية · العبور', lat: 30.16565, lng: 31.47064 },
  { id: 'med_imc', name: 'المركز الطبي العالمي (IMC)', subtitle: 'طريق مصر الإسماعيلية · الشروق', lat: 30.19418, lng: 31.65666 },
  { id: 'med_farid_habib', name: 'مستشفى فريد حبيب العبور', subtitle: 'مدينة العبور', lat: 30.22214, lng: 31.48269 },
  { id: 'med_almashfa', name: 'مستشفى المشفى الشروق', subtitle: 'طريق الإسماعيلية · الشروق', lat: 30.19826, lng: 31.65535 },
  { id: 'club_yasmin_1', name: 'نادي الياسمين', subtitle: 'Al-Yasmin Club · مكتبة فكرة · مدينة المستقبل', lat: 30.16335, lng: 31.56315 },
  { id: 'club_yasmin_2', name: 'نادي ياسمين ٢', subtitle: 'Al-Yasmin Club 2 · مدينة المستقبل', lat: 30.16700, lng: 31.56940 },
  { id: 'club_yasmin_3', name: 'نادي الياسمين ٣', subtitle: 'Al-Yasmin Club 3 · مدينة المستقبل', lat: 30.16265, lng: 31.54760 },
  { id: 'club_heliopolis', name: 'نادي هليوبوليس الرياضي الشروق', subtitle: 'مدينة الشروق', lat: 30.12982, lng: 31.61562 },
  { id: 'shorouk_club', name: 'نادي الشروق الرياضي', subtitle: 'حي النادي · مدينة الشروق', lat: 30.12890, lng: 31.61550 },
  { id: 'club_madinaty', name: 'نادي مدينتي الرياضي', subtitle: 'مدينتي · الملاعب والمنطقة الرياضية', lat: 30.08800, lng: 31.63500 },
  { id: 'club_obour', name: 'نادي العبور الرياضي', subtitle: 'مدينة العبور', lat: 30.23399, lng: 31.45413 },
  { id: 'club_autovroom', name: 'أوتو فروم العبور (AutoVroom)', subtitle: 'الحي الترفيهي · العبور', lat: 30.20138, lng: 31.45528 },
  { id: 'club_aqua_park', name: 'أكوا بارك طريق الإسماعيلية', subtitle: 'طريق الإسماعيلية · المستقبل', lat: 30.17582, lng: 31.53800 },
  { id: 'club_salam_stadium', name: 'ستاد السلام', subtitle: 'طريق السلام · العبور', lat: 30.17442, lng: 31.43509 },
];

export function contains(lat: number, lng: number): boolean {
  if (lat < MIN_LAT || lat > MAX_LAT || lng < MIN_LNG || lng > MAX_LNG) {
    return false;
  }
  let inside = false;
  const n = POLYGON.length;
  let j = n - 1;
  for (let i = 0; i < n; i++) {
    const pi = POLYGON[i];
    const pj = POLYGON[j];
    const denom = pj.lat - pi.lat === 0 ? 1e-12 : pj.lat - pi.lat;
    const intersects =
      pi.lat > lat !== pj.lat > lat &&
      lng < ((pj.lng - pi.lng) * (lat - pi.lat)) / denom + pi.lng;
    if (intersects) inside = !inside;
    j = i;
  }
  return inside;
}

function isMadinatyCoord(lat: number, lng: number): boolean {
  return lat < 30.111 && lng >= 31.595;
}

export function isMostakbalCity(lat: number, lng: number): boolean {
  return contains(lat, lng) && lat >= 30.140 && lat <= 30.185 && lng >= 31.530 && lng <= 31.592;
}

export function isTripInsideMostakbalCity(
  pickup: LatLng,
  dropoff: LatLng,
): boolean {
  return isMostakbalCity(pickup.lat, pickup.lng) && isMostakbalCity(dropoff.lat, dropoff.lng);
}

export function zoneNameFor(lat: number, lng: number, isArabic: boolean): string {
  if (!contains(lat, lng)) {
    return isArabic ? 'خارج نطاق الخدمة' : 'Outside service area';
  }
  if (isMadinatyCoord(lat, lng)) {
    return isArabic ? 'مدينتي' : 'Madinaty';
  }
  if (lng >= 31.595) {
    return isArabic ? 'مدينة الشروق' : 'El Shorouk City';
  }
  if (lat >= 30.180 && lng <= 31.540) {
    return isArabic ? 'مدينة العبور' : 'Obour City';
  }
  return isArabic ? 'مدينة المستقبل' : 'El-Mostakbal City';
}

export function outsideZoneMessage(isArabic: boolean): string {
  return isArabic
    ? 'الموقع ده خارج نطاق الخدمة. كار جو شغال حالياً جوا مدينة المستقبل والشروق والعبور ومدينتي فقط.'
    : 'Outside service area. Cargo operates inside El-Mostakbal, El Shorouk, Obour, and Madinaty only.';
}
