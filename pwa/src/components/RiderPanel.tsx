import { useEffect, useMemo, useState } from 'react';
import {
  Bike,
  CarFront,
  Check,
  MapPin,
  MessageSquare,
  Minus,
  Navigation,
  Phone,
  Plus,
  Repeat,
  Search,
  ShieldCheck,
  Star,
  X,
} from 'lucide-react';
import { searchPlaces } from '../geo/routing.ts';
import {
  CANCEL_REASONS_AR,
  CANCEL_REASONS_EN,
  paymentLabel,
  SEARCH_PHRASES_AR,
  SEARCH_PHRASES_EN,
  statusLabel,
  vehicleLabel,
  type AppLang,
} from '../i18n/strings.ts';
import {
  acceptOfferAtomically,
  cancelRide,
  createRide,
  declineOffer,
  markRiderComing,
  submitTripRating,
  updateOpenRideFare,
} from '../services/repository.ts';
import { haptics } from '../services/haptics.ts';
import {
  displayFare,
  isSafeTelPhone,
  maxFareFor,
  minFareFor,
  OFFER_DURATION_MS,
  type CityPlace,
  type LatLng,
  type OfferSortMode,
  type PaymentMethod,
  type PricingConfig,
  type Ride,
  type RideOffer,
  type UserProfile,
  type VehicleType,
} from '../types/models.ts';
import { isTripInsideMostakbalCity } from '../geo/serviceArea.ts';

interface RiderPanelProps {
  profile: UserProfile;
  pricing: PricingConfig;
  lang: AppLang;
  pickup: CityPlace | null;
  dropoff: CityPlace | null;
  routeDistanceKm: number;
  routeEtaMinutes: number;
  suggestedFare: number;
  vehicleType: VehicleType;
  onVehicleTypeChange: (v: VehicleType) => void;
  roundTrip: boolean;
  onRoundTripChange: (enabled: boolean) => void;
  onSelectPickup: (p: CityPlace) => void;
  onSelectDropoff: (p: CityPlace) => void;
  onStartMapPick: (target: 'pickup' | 'dropoff') => void;
  mapPickTarget: 'pickup' | 'dropoff' | null;
  activeRide: Ride | null;
  offersCount: number;
  onOpenChat: (ride: Ride) => void;
  onOpenCancelRequest: () => void;
  onNotify: (msg: string) => void;
  showCancelDialog: boolean;
  onCloseCancelDialog: () => void;
}

export function RiderPanel({
  profile,
  pricing,
  lang,
  pickup,
  dropoff,
  routeDistanceKm,
  routeEtaMinutes,
  suggestedFare,
  vehicleType,
  onVehicleTypeChange,
  roundTrip,
  onRoundTripChange,
  onSelectPickup,
  onSelectDropoff,
  onStartMapPick,
  mapPickTarget,
  activeRide,
  offersCount,
  onOpenChat,
  onOpenCancelRequest,
  onNotify,
  showCancelDialog,
  onCloseCancelDialog,
}: RiderPanelProps) {
  const isAr = lang === 'ar';
  const [fare, setFare] = useState(suggestedFare || pricing.minFare);
  const [fareDirty, setFareDirty] = useState(false);
  const [paymentMethod, setPaymentMethod] = useState<PaymentMethod>('CASH');
  const [note, setNote] = useState('');
  const [submitting, setSubmitting] = useState(false);
  const [searchTarget, setSearchTarget] = useState<'pickup' | 'dropoff' | null>(null);
  const [searchQuery, setSearchQuery] = useState('');
  const [searchResults, setSearchResults] = useState<CityPlace[]>([]);
  const [searchingPlaces, setSearchingPlaces] = useState(false);
  const [searchElapsedSec, setSearchElapsedSec] = useState(0);
  const [nextPromptAtSec, setNextPromptAtSec] = useState(45);
  const [showLongSearchPrompt, setShowLongSearchPrompt] = useState(false);
  const [pendingFareEdit, setPendingFareEdit] = useState<number | null>(null);
  const [optimisticFare, setOptimisticFare] = useState<number | null>(null);
  const [optimisticComing, setOptimisticComing] = useState(false);
  const [ratingStars, setRatingStars] = useState(5);

  const insideMostakbal =
    pickup && dropoff
      ? isTripInsideMostakbalCity(
          { lat: pickup.lat, lng: pickup.lng },
          { lat: dropoff.lat, lng: dropoff.lng },
        )
      : false;
  const tripMult = roundTrip ? 2 : 1;
  const displayDistanceKm = routeDistanceKm * tripMult;
  const displayEtaMinutes = routeEtaMinutes * tripMult;
  const minF = minFareFor(pricing, vehicleType, insideMostakbal) * tripMult;
  const maxF = maxFareFor(pricing, vehicleType, insideMostakbal) * tripMult;

  useEffect(() => {
    if (!fareDirty && suggestedFare > 0) {
      setFare(suggestedFare);
    }
  }, [suggestedFare, fareDirty]);

  useEffect(() => {
    setFareDirty(false);
  }, [pickup?.id, dropoff?.id, vehicleType, roundTrip]);

  useEffect(() => {
    setOptimisticFare(null);
  }, [activeRide?.riderOfferFare]);

  // Search modal debounced lookup
  useEffect(() => {
    if (!searchTarget) return;
    let active = true;
    setSearchingPlaces(true);
    const id = window.setTimeout(async () => {
      const bias: LatLng | undefined = pickup
        ? { lat: pickup.lat, lng: pickup.lng }
        : undefined;
      const results = await searchPlaces(searchQuery, bias);
      if (active) {
        setSearchResults(results);
        setSearchingPlaces(false);
      }
    }, 380);
    return () => {
      active = false;
      window.clearTimeout(id);
    };
  }, [searchQuery, searchTarget, pickup]);

  // Elapsed timer + repeatable 45s/+60s prompt while searching
  useEffect(() => {
    if (activeRide?.status !== 'OPEN') {
      setSearchElapsedSec(0);
      setNextPromptAtSec(45);
      setShowLongSearchPrompt(false);
      setPendingFareEdit(null);
      setOptimisticFare(null);
      setOptimisticComing(false);
      return;
    }
    const baseMs = activeRide.createdAtMillis || Date.now();
    const tick = () => {
      const sec = Math.max(0, Math.floor((Date.now() - baseMs) / 1000));
      setSearchElapsedSec(sec);
    };
    tick();
    const id = window.setInterval(tick, 1000);
    return () => window.clearInterval(id);
  }, [activeRide?.id, activeRide?.status, activeRide?.createdAtMillis]);

  useEffect(() => {
    if (
      activeRide?.status === 'OPEN' &&
      offersCount === 0 &&
      searchElapsedSec >= nextPromptAtSec &&
      !showLongSearchPrompt &&
      !showCancelDialog
    ) {
      setShowLongSearchPrompt(true);
    }
  }, [
    activeRide?.status,
    offersCount,
    searchElapsedSec,
    nextPromptAtSec,
    showLongSearchPrompt,
    showCancelDialog,
  ]);

  const phrases = isAr ? SEARCH_PHRASES_AR : SEARCH_PHRASES_EN;
  const currentPhrase = phrases[Math.floor(searchElapsedSec / 5) % phrases.length];

  async function handleRequestRide() {
    if (!pickup || !dropoff || submitting) return;
    setSubmitting(true);
    try {
      await createRide({
        profile,
        pickupName: pickup.name,
        pickupLat: pickup.lat,
        pickupLng: pickup.lng,
        dropoffName: dropoff.name,
        dropoffLat: dropoff.lat,
        dropoffLng: dropoff.lng,
        distanceKm: displayDistanceKm || tripMult,
        etaMinutes: displayEtaMinutes || 5 * tripMult,
        suggestedFare: suggestedFare || fare,
        riderOfferFare: Math.min(maxF, Math.max(minF, fare)),
        vehicleType,
        paymentMethod,
        note,
        roundTrip,
      });
      onNotify(
        roundTrip
          ? isAr
            ? 'تم نشر طلب ذهاب وعودة للكباتن القريبين!'
            : 'Round trip broadcast to nearby captains!'
          : isAr
            ? 'تم نشر طلبك للكباتن القريبين!'
            : 'Ride request broadcast to nearby captains!',
      );
    } catch (err) {
      const msg = (err as Error).message;
      if (msg === 'OUTSIDE_SERVICE_AREA') {
        onNotify(
          isAr
            ? 'نقطة الركوب أو الوجهة خارج نطاق الخدمة.'
            : 'Pickup or dropoff is outside the service area.',
        );
      } else {
        onNotify(isAr ? 'تعذر إرسال الطلب. حاول مرة أخرى.' : 'Could not create ride request.');
      }
    } finally {
      setSubmitting(false);
    }
  }

  async function handleCancelConfirm(reason: string) {
    if (!activeRide || submitting) return;
    setSubmitting(true);
    try {
      await cancelRide({
        rideId: activeRide.id,
        reason,
        cancelledByName: profile.displayName,
        cancelledByRole: 'RIDER',
      });
      onCloseCancelDialog();
      setShowLongSearchPrompt(false);
      onNotify(isAr ? 'تم إلغاء الطلب.' : 'Ride cancelled.');
    } catch {
      onNotify(isAr ? 'تعذر إلغاء الطلب.' : 'Could not cancel ride.');
    } finally {
      setSubmitting(false);
    }
  }

  async function handleConfirmOpenFare() {
    if (!activeRide || pendingFareEdit === null || submitting) return;
    const nextFare = pendingFareEdit;
    haptics.confirm();
    setOptimisticFare(nextFare);
    setPendingFareEdit(null);
    setSubmitting(true);
    try {
      await updateOpenRideFare(activeRide.id, nextFare, activeRide.note);
      onNotify(isAr ? 'تم تحديث السعر المقترح.' : 'Target fare updated.');
    } catch {
      setOptimisticFare(null);
      onNotify(isAr ? 'تعذر تحديث السعر.' : 'Failed to update fare.');
    } finally {
      setSubmitting(false);
    }
  }

  async function handleRateDriver() {
    if (!activeRide || submitting) return;
    setSubmitting(true);
    try {
      await submitTripRating(activeRide, 'RIDER', ratingStars);
      onNotify(isAr ? 'شكراً لتقييمك!' : 'Thanks for rating!');
    } catch {
      onNotify(isAr ? 'تعذر إرسال التقييم.' : 'Could not submit rating.');
    } finally {
      setSubmitting(false);
    }
  }

  const cancelReasons = isAr ? CANCEL_REASONS_AR : CANCEL_REASONS_EN;

  return (
    <div className="sheet-panel stack" style={{ gap: 12 }} dir={isAr ? 'rtl' : 'ltr'}>
      <div className="sheet-handle" />

      {!activeRide ? (
        <>
          <div className="row-between">
            <div style={{ fontWeight: 900, fontSize: 18 }}>
              {isAr ? 'احجز مشوارك' : 'Plan your ride'}
            </div>
            <span className="pill">{isAr ? 'عرض السعر بإيدك' : 'Your fare'}</span>
          </div>

          {mapPickTarget && (
            <div className="pill amber" style={{ justifyContent: 'space-between', width: '100%' }}>
              <span>
                {mapPickTarget === 'pickup'
                  ? isAr
                    ? 'اضغط على الخريطة لتحديد نقطة الركوب'
                    : 'Tap the map to set pickup'
                  : isAr
                    ? 'اضغط على الخريطة لتحديد الوجهة'
                    : 'Tap the map to set dropoff'}
              </span>
            </div>
          )}

          {/* Pickup & Dropoff */}
          <div className="stack" style={{ gap: 8 }}>
            <div className="row" style={{ gap: 8 }}>
              <button
                type="button"
                className="btn-secondary"
                style={{ flex: 1, justifyContent: 'flex-start' }}
                onClick={() => {
                  setSearchTarget('pickup');
                  setSearchQuery('');
                }}
              >
                <MapPin size={16} color="var(--accent)" />
                <span style={{ overflow: 'hidden', textOverflow: 'ellipsis', whiteSpace: 'nowrap' }}>
                  {pickup?.name ?? (isAr ? 'نقطة الركوب' : 'Pickup location')}
                </span>
              </button>
              <button
                type="button"
                className={`btn-icon ${mapPickTarget === 'pickup' ? 'chip active' : ''}`}
                onClick={() => onStartMapPick('pickup')}
                aria-label="Pick pickup on map"
              >
                <Navigation size={16} />
              </button>
            </div>

            <div className="row" style={{ gap: 8 }}>
              <button
                type="button"
                className="btn-secondary"
                style={{ flex: 1, justifyContent: 'flex-start' }}
                onClick={() => {
                  setSearchTarget('dropoff');
                  setSearchQuery('');
                }}
              >
                <MapPin size={16} color="var(--azure)" />
                <span style={{ overflow: 'hidden', textOverflow: 'ellipsis', whiteSpace: 'nowrap' }}>
                  {dropoff?.name ?? (isAr ? 'رايح فين؟' : 'Where to?')}
                </span>
              </button>
              <button
                type="button"
                className={`btn-icon ${mapPickTarget === 'dropoff' ? 'chip active' : ''}`}
                onClick={() => onStartMapPick('dropoff')}
                aria-label="Pick dropoff on map"
              >
                <Navigation size={16} />
              </button>
            </div>
          </div>

          {/* Vehicle tier */}
          <div className="grid-2">
            <button
              type="button"
              className={`chip ${vehicleType === 'CAR' ? 'active' : ''}`}
              onClick={() => onVehicleTypeChange('CAR')}
              style={{ minHeight: 48 }}
            >
              <CarFront size={17} />
              <span>{vehicleLabel('CAR', lang)}</span>
            </button>
            <button
              type="button"
              className={`chip ${vehicleType === 'MOTORCYCLE' ? 'active' : ''}`}
              onClick={() => onVehicleTypeChange('MOTORCYCLE')}
              style={{ minHeight: 48 }}
            >
              <Bike size={17} />
              <span>{vehicleLabel('MOTORCYCLE', lang)}</span>
            </button>
          </div>

          {/* Round Trip toggle */}
          <button
            type="button"
            className={`chip ${roundTrip ? 'active' : ''}`}
            onClick={() => {
              haptics.toggle();
              onRoundTripChange(!roundTrip);
            }}
            style={{
              width: '100%',
              minHeight: 48,
              justifyContent: 'space-between',
              paddingInline: 12,
            }}
            aria-pressed={roundTrip}
          >
            <span className="row" style={{ gap: 8 }}>
              <Repeat size={17} />
              <span>{isAr ? 'مشوارك ذهاب وعودة' : 'Round trip'}</span>
            </span>
            <span className="small" style={{ fontWeight: 800 }}>
              {roundTrip ? (isAr ? 'مفعّل · السعر ×2' : 'ON · Fare ×2') : isAr ? 'السعر ×2' : 'Fare ×2'}
            </span>
          </button>

          {/* Fare stepper */}
          {pickup && dropoff && (
            <div className="card stack" style={{ gap: 10 }}>
              <div className="row-between small muted">
                <span>
                  {displayDistanceKm.toFixed(1)} km · ~{displayEtaMinutes} min
                  {roundTrip ? (isAr ? ' (ذهاب وعودة)' : ' (RT)') : ''}
                </span>
                <span>
                  {isAr ? 'المقترح:' : 'Suggested:'} {suggestedFare} {pricing.currencyLabel}
                </span>
              </div>
              <div className="row-between">
                <button
                  type="button"
                  className="btn-icon"
                  onClick={() => {
                    setFareDirty(true);
                    setFare((f) => Math.max(minF, f - 5));
                  }}
                  aria-label="Decrease fare"
                >
                  <Minus size={18} />
                </button>
                <div style={{ textAlign: 'center' }}>
                  <div style={{ fontWeight: 900, fontSize: 24 }}>
                    {fare} <span style={{ fontSize: 13 }}>{pricing.currencyLabel}</span>
                  </div>
                  <div className="small" style={{ color: 'var(--azure-glow)' }}>
                    {minF} – {maxF} {pricing.currencyLabel}
                  </div>
                </div>
                <button
                  type="button"
                  className="btn-icon"
                  style={{
                    background: 'var(--accent)',
                    borderColor: 'var(--accent)',
                    color: '#fff',
                    borderRadius: '50%',
                  }}
                  onClick={() => {
                    setFareDirty(true);
                    setFare((f) => Math.min(maxF, f + 5));
                  }}
                  aria-label="Increase fare"
                >
                  <Plus size={18} />
                </button>
              </div>
            </div>
          )}

          {/* Payment */}
          <div className="grid-3">
            {(['CASH', 'INSTAPAY', 'VODAFONE_CASH'] as PaymentMethod[]).map((pm) => (
              <button
                key={pm}
                type="button"
                className={`chip ${paymentMethod === pm ? 'active' : ''}`}
                style={{ fontSize: 12, paddingInline: 6 }}
                onClick={() => setPaymentMethod(pm)}
              >
                {paymentLabel(pm, lang)}
              </button>
            ))}
          </div>

          <input
            className="input"
            placeholder={isAr ? 'ملاحظة للكابتن (اختياري)' : 'Note for captain (optional)'}
            value={note}
            maxLength={200}
            onChange={(e) => setNote(e.target.value)}
          />

          <button
            className="btn-primary"
            type="button"
            disabled={!pickup || !dropoff || submitting}
            onClick={handleRequestRide}
          >
            {submitting
              ? isAr
                ? 'جاري النشر...'
                : 'Requesting...'
              : isAr
                ? 'اطلب رحلة الآن'
                : 'Request Cargo Ride'}
          </button>
        </>
      ) : activeRide.status === 'OPEN' ? (
        <div className="stack" style={{ gap: 12 }}>
          <div className="row-between">
            <div className="row" style={{ gap: 6 }}>
              <span className="pill amber">{isAr ? 'جاري البحث عن كباتن' : 'Finding captains'}</span>
              {activeRide.roundTrip && (
                <span className="pill">
                  <Repeat size={12} /> {isAr ? 'ذهاب وعودة ×2' : 'Round Trip ×2'}
                </span>
              )}
            </div>
            <span className="small muted">
              {Math.floor(searchElapsedSec / 60)}:{String(searchElapsedSec % 60).padStart(2, '0')}
            </span>
          </div>
          <div className="progress-track">
            <div className="progress-bar-indeterminate" />
          </div>
          <div style={{ fontWeight: 700, fontSize: 15 }}>{currentPhrase}</div>

          <div className="card stack" style={{ gap: 8 }}>
            <div className="row-between small muted">
              <span>{isAr ? 'سعرك الحالي:' : 'Your target fare:'}</span>
              <span>
                {activeRide.pickupName} → {activeRide.dropoffName}
              </span>
            </div>
            <div className="row-between">
              <button
                type="button"
                className="btn-icon"
                onClick={() => {
                  haptics.selection();
                  setPendingFareEdit((p) =>
                    Math.max(10, (p ?? optimisticFare ?? activeRide.riderOfferFare) - 5),
                  );
                }}
                aria-label="Lower fare"
              >
                <Minus size={18} />
              </button>
              <div style={{ fontWeight: 900, fontSize: 22 }}>
                {pendingFareEdit ?? optimisticFare ?? activeRide.riderOfferFare} {pricing.currencyLabel}
              </div>
              <button
                type="button"
                className="btn-icon"
                style={{
                  background: 'var(--accent)',
                  borderColor: 'var(--accent)',
                  color: '#fff',
                  borderRadius: '50%',
                }}
                onClick={() => {
                  haptics.selection();
                  setPendingFareEdit((p) =>
                    Math.min(10000, (p ?? optimisticFare ?? activeRide.riderOfferFare) + 5),
                  );
                }}
                aria-label="Raise fare"
              >
                <Plus size={18} />
              </button>
            </div>
            {pendingFareEdit !== null && pendingFareEdit !== activeRide.riderOfferFare && (
              <button
                type="button"
                className="btn-success"
                disabled={submitting}
                onClick={handleConfirmOpenFare}
              >
                <Check size={16} />
                <span>
                  {isAr
                    ? `تأكيد تعديل السعر إلى ${pendingFareEdit} ${pricing.currencyLabel}`
                    : `Update fare to ${pendingFareEdit} ${pricing.currencyLabel}`}
                </span>
              </button>
            )}
          </div>

          <button type="button" className="btn-danger" onClick={onOpenCancelRequest}>
            <X size={16} />
            <span>{isAr ? 'إلغاء الطلب' : 'Cancel request'}</span>
          </button>
        </div>
      ) : (
        <div className="stack" style={{ gap: 12 }}>
          <div className="row-between">
            <div className="row" style={{ gap: 6 }}>
              <span
                className={`pill ${
                  activeRide.status === 'COMPLETED'
                    ? 'green'
                    : activeRide.status === 'ARRIVED'
                      ? 'amber'
                      : 'green'
                }`}
              >
                {statusLabel(activeRide.status, lang)}
              </span>
              {activeRide.roundTrip && (
                <span className="pill amber">
                  <Repeat size={12} />{' '}
                  {activeRide.tripLeg === 'RETURN'
                    ? isAr
                      ? 'رحلة العودة'
                      : 'Return leg'
                    : isAr
                      ? 'ذهاب وعودة'
                      : 'Round Trip'}
                </span>
              )}
            </div>
            <span style={{ fontWeight: 900, fontSize: 18 }}>
              {displayFare(activeRide)} {pricing.currencyLabel}
            </span>
          </div>
          {activeRide.roundTrip && (
            <div className="small muted">
              {activeRide.tripLeg === 'RETURN'
                ? `${activeRide.dropoffName} → ${activeRide.pickupName}`
                : `${activeRide.pickupName} → ${activeRide.dropoffName} → ${activeRide.pickupName}`}
            </div>
          )}

          <div className="card stack" style={{ gap: 8 }}>
            <div className="row-between">
              <div>
                <div style={{ fontWeight: 800, fontSize: 16 }}>
                  {activeRide.driverName || (isAr ? 'الكابتن' : 'Captain')}
                </div>
                <div className="small muted">
                  {activeRide.vehicleSummary} · {activeRide.vehiclePlate}
                </div>
              </div>
              <span className="pill">
                <Star size={13} color="var(--accent)" fill="var(--accent)" />
                {activeRide.driverRatingAvg.toFixed(1)}
              </span>
            </div>

            <div className="row" style={{ gap: 8 }}>
              <button
                type="button"
                className="btn-primary"
                style={{ flex: 1 }}
                onClick={() => onOpenChat(activeRide)}
              >
                <MessageSquare size={16} />
                <span>{isAr ? 'محادثة' : 'Chat'}</span>
              </button>
              {activeRide.driverPhone && (
                <a
                  className="btn-accept"
                  href={`tel:${isSafeTelPhone(activeRide.driverPhone)}`}
                  style={{ flex: 1, textDecoration: 'none' }}
                >
                  <Phone size={16} />
                  <span>{isAr ? 'اتصال' : 'Call'}</span>
                </a>
              )}
            </div>
          </div>

          {activeRide.status === 'ARRIVED' && !activeRide.riderIsComing && !optimisticComing && (
            <button
              type="button"
              className="btn-success"
              onClick={() => {
                haptics.success();
                setOptimisticComing(true);
                void markRiderComing(activeRide.id)
                  .then(() =>
                    onNotify(isAr ? 'تم إشعار الكابتن إنك نازل!' : 'Captain notified!'),
                  )
                  .catch(() => {
                    setOptimisticComing(false);
                    onNotify(isAr ? 'تعذر إرسال التنبيه.' : 'Could not notify captain.');
                  });
              }}
            >
              {isAr ? 'أنا نازل حالا' : "I'm coming out"}
            </button>
          )}
          {activeRide.status === 'ARRIVED' && (activeRide.riderIsComing || optimisticComing) && (
            <div className="pill green" style={{ justifyContent: 'center' }}>
              {isAr ? 'تم إبلاغ الكابتن إنك نازل ✓' : 'Captain notified ✓'}
            </div>
          )}

          {activeRide.status === 'COMPLETED' && !activeRide.riderRated && (
            <div className="card stack" style={{ gap: 10, alignItems: 'center', borderColor: 'rgba(255, 107, 0, 0.35)' }}>
              <div
                style={{
                  width: 52,
                  height: 52,
                  borderRadius: '50%',
                  background: 'var(--accent)',
                  color: '#fff',
                  display: 'flex',
                  alignItems: 'center',
                  justifyContent: 'center',
                }}
              >
                <Check size={28} />
              </div>
              <div style={{ fontWeight: 700 }}>
                {isAr ? 'قيّم رحلتك مع الكابتن' : 'Rate your captain'}
              </div>
              <div className="row">
                {[1, 2, 3, 4, 5].map((s) => (
                  <button
                    key={s}
                    type="button"
                    className="btn-icon"
                    onClick={() => setRatingStars(s)}
                    aria-label={`${s} stars`}
                  >
                    <Star
                      size={20}
                      color="var(--accent)"
                      fill={s <= ratingStars ? 'var(--accent)' : 'none'}
                    />
                  </button>
                ))}
              </div>
              <button
                type="button"
                className="btn-primary"
                style={{ width: '100%' }}
                onClick={handleRateDriver}
                disabled={submitting}
              >
                {isAr ? 'إرسال التقييم' : 'Submit Rating'}
              </button>
            </div>
          )}

          {(activeRide.status === 'MATCHED' || activeRide.status === 'ARRIVED') && (
            <button type="button" className="btn-danger" onClick={onOpenCancelRequest}>
              {isAr ? 'إلغاء الرحلة' : 'Cancel ride'}
            </button>
          )}
        </div>
      )}

      {/* Place search modal */}
      {searchTarget && (
        <div className="modal-backdrop" onClick={() => setSearchTarget(null)}>
          <div className="modal-card stack" style={{ gap: 12 }} onClick={(e) => e.stopPropagation()}>
            <div className="row-between">
              <div style={{ fontWeight: 800 }}>
                {searchTarget === 'pickup'
                  ? isAr
                    ? 'اختيار نقطة الركوب'
                    : 'Choose pickup'
                  : isAr
                    ? 'اختيار الوجهة'
                    : 'Choose destination'}
              </div>
              <button className="btn-icon" type="button" onClick={() => setSearchTarget(null)}>
                <X size={18} />
              </button>
            </div>
            <div className="row">
              <Search size={18} color="var(--text-muted)" />
              <input
                className="input"
                autoFocus
                placeholder={isAr ? 'ابحث باسم مكان أو مول أو بوابة...' : 'Search landmark, mall, or gate...'}
                value={searchQuery}
                onChange={(e) => setSearchQuery(e.target.value)}
              />
            </div>
            <div style={{ maxHeight: '48dvh', overflowY: 'auto' }} className="stack">
              {searchingPlaces ? (
                <div className="small muted">{isAr ? 'جاري البحث...' : 'Searching...'}</div>
              ) : searchResults.length === 0 ? (
                <div className="small muted">
                  {isAr ? 'لا توجد نتائج داخل نطاق الخدمة.' : 'No matches inside service area.'}
                </div>
              ) : (
                searchResults.map((p) => (
                  <button
                    key={p.id}
                    type="button"
                    className="btn-secondary"
                    style={{
                      justifyContent: 'flex-start',
                      flexDirection: 'column',
                      alignItems: 'flex-start',
                      padding: '10px 12px',
                      height: 'auto',
                    }}
                    onClick={() => {
                      if (searchTarget === 'pickup') onSelectPickup(p);
                      else onSelectDropoff(p);
                      setSearchTarget(null);
                    }}
                  >
                    <span style={{ fontWeight: 700, fontSize: 14 }}>{p.name}</span>
                    <span className="small muted">{p.subtitle}</span>
                  </button>
                ))
              )}
            </div>
          </div>
        </div>
      )}

      {/* Quick cancel reasons dialog */}
      {showCancelDialog && activeRide && (
        <div className="modal-backdrop" onClick={onCloseCancelDialog}>
          <div className="modal-card stack" style={{ gap: 10 }} onClick={(e) => e.stopPropagation()}>
            <div style={{ fontWeight: 800, fontSize: 17 }}>
              {isAr ? 'ليه عايز تلغي الطلب؟' : 'Why are you cancelling?'}
            </div>
            {cancelReasons.map((reason) => (
              <button
                key={reason}
                type="button"
                className="btn-secondary"
                style={{ justifyContent: 'flex-start' }}
                disabled={submitting}
                onClick={() => handleCancelConfirm(reason)}
              >
                {reason}
              </button>
            ))}
            <button
              type="button"
              className="btn-danger"
              disabled={submitting}
              onClick={() => handleCancelConfirm(isAr ? 'إلغاء مباشر' : 'Skipped reason')}
            >
              {isAr ? 'تخطي وإلغاء الطلب' : 'Skip & cancel'}
            </button>
            <button type="button" className="btn-secondary" onClick={onCloseCancelDialog}>
              {isAr ? 'رجوع' : 'Keep searching'}
            </button>
          </div>
        </div>
      )}

      {/* Long search prompt (45s then every +60s) */}
      {showLongSearchPrompt && activeRide?.status === 'OPEN' && (
        <div className="modal-backdrop" onClick={() => setShowLongSearchPrompt(false)}>
          <div className="modal-card stack" style={{ gap: 12 }} onClick={(e) => e.stopPropagation()}>
            <div style={{ fontWeight: 800, fontSize: 17 }}>
              {isAr ? 'البحث أخد وقت أطول من المعتاد' : 'Search is taking a bit longer'}
            </div>
            <div className="small muted" style={{ lineHeight: 1.6 }}>
              {isAr
                ? 'تحب تكمل بحث (وممكن ترفع السعر شوية لجذب الكباتن أسرع)، ولا تلغي الطلب؟'
                : 'Would you like to keep waiting (raising your fare can attract captains faster), or cancel this request?'}
            </div>
            <button
              type="button"
              className="btn-primary"
              onClick={() => {
                setShowLongSearchPrompt(false);
                setNextPromptAtSec(searchElapsedSec + 60);
              }}
            >
              {isAr ? 'كمّل بحث' : 'Keep searching'}
            </button>
            <button
              type="button"
              className="btn-danger"
              onClick={() => {
                setShowLongSearchPrompt(false);
                onOpenCancelRequest();
              }}
            >
              {isAr ? 'إلغاء الطلب' : 'Cancel request'}
            </button>
          </div>
        </div>
      )}
    </div>
  );
}

interface FloatingOffersOverlayProps {
  ride: Ride;
  offers: RideOffer[];
  currency: string;
  lang: AppLang;
  onCancelRequest: () => void;
  onNotify: (msg: string) => void;
}

export function FloatingOffersOverlay({
  ride,
  offers,
  currency,
  lang,
  onCancelRequest,
  onNotify,
}: FloatingOffersOverlayProps) {
  const isAr = lang === 'ar';
  const [sortMode, setSortMode] = useState<OfferSortMode>('BEST');
  const [nowMs, setNowMs] = useState(() => Date.now());
  const [busyId, setBusyId] = useState<string | null>(null);
  const [optimisticDeclinedIds, setOptimisticDeclinedIds] = useState<string[]>([]);

  useEffect(() => {
    const id = window.setInterval(() => setNowMs(Date.now()), 250);
    return () => window.clearInterval(id);
  }, []);

  const visibleOffers = useMemo(() => {
    const active = offers.filter(
      (o) =>
        !optimisticDeclinedIds.includes(o.id) &&
        (o.expiresAtMillis === 0 || o.expiresAtMillis > nowMs),
    );
    return [...active].sort((a, b) => {
      if (sortMode === 'PRICE') return a.offerPrice - b.offerPrice;
      if (sortMode === 'ETA') return a.etaMinutes - b.etaMinutes;
      return a.offerPrice + a.etaMinutes * 2 - (b.offerPrice + b.etaMinutes * 2);
    });
  }, [offers, nowMs, sortMode, optimisticDeclinedIds]);

  if (visibleOffers.length === 0) return null;

  async function handleAccept(offer: RideOffer) {
    haptics.success();
    setBusyId(offer.id);
    try {
      await acceptOfferAtomically(ride, offer);
      onNotify(
        isAr
          ? `تم قبول عرض ${offer.driverName}! الكابتن في طريقه.`
          : `Accepted ${offer.driverName}'s offer!`,
      );
    } catch {
      onNotify(isAr ? 'انتهى العرض أو لم يعد الطلب متاحاً.' : 'Offer is no longer available.');
    } finally {
      setBusyId(null);
    }
  }

  async function handleDecline(offer: RideOffer) {
    haptics.warning();
    setOptimisticDeclinedIds((prev) => [...prev, offer.id]);
    setBusyId(offer.id);
    try {
      await declineOffer(ride.id, offer.id);
    } catch {
      setOptimisticDeclinedIds((prev) => prev.filter((id) => id !== offer.id));
      onNotify(isAr ? 'تعذر رفض العرض.' : 'Could not decline offer.');
    } finally {
      setBusyId(null);
    }
  }

  return (
    <div className="offers-scrim" dir={isAr ? 'rtl' : 'ltr'}>
      <div className="row-between">
        <span className="pill green">
          <ShieldCheck size={14} />
          <span>
            {isAr
              ? `${visibleOffers.length} عروض من كباتن موثقين`
              : `${visibleOffers.length} verified captain offers`}
          </span>
        </span>
        <button
          type="button"
          className="btn-danger"
          style={{ minHeight: 38, paddingInline: 12, fontSize: 12 }}
          onClick={onCancelRequest}
        >
          {isAr ? 'إلغاء الطلب' : 'Cancel'}
        </button>
      </div>

      <div className="grid-3">
        {([
          ['BEST', isAr ? 'الأفضل' : 'Best'],
          ['PRICE', isAr ? 'الأقل سعراً' : 'Lowest'],
          ['ETA', isAr ? 'الأسرع' : 'Fastest'],
        ] as Array<[OfferSortMode, string]>).map(([mode, label]) => (
          <button
            key={mode}
            type="button"
            className={`chip ${sortMode === mode ? 'active' : ''}`}
            onClick={() => setSortMode(mode)}
          >
            {label}
          </button>
        ))}
      </div>

      <div className="offers-list">
        {visibleOffers.map((offer) => {
          const remainingMs =
            offer.expiresAtMillis > 0 ? Math.max(0, offer.expiresAtMillis - nowMs) : OFFER_DURATION_MS;
          const pct = Math.min(100, (remainingMs / OFFER_DURATION_MS) * 100);
          return (
            <div key={offer.id} className="offer-card stack" style={{ gap: 10 }}>
              <div className="row-between">
                <div>
                  <div style={{ fontWeight: 800, fontSize: 16 }}>{offer.driverName}</div>
                  <div className="small muted">
                    {offer.vehicleSummary} · {offer.vehiclePlate}
                  </div>
                </div>
                <div style={{ textAlign: 'end' }}>
                  <div style={{ fontWeight: 900, fontSize: 21, color: 'var(--text)' }}>
                    {offer.offerPrice} {currency}
                  </div>
                  <div className="small muted">
                    {offer.etaMinutes} min · {offer.distanceToPickupKm.toFixed(1)} km
                  </div>
                </div>
              </div>

              <div className="row-between small muted">
                <span className="row" style={{ gap: 4 }}>
                  <Star size={14} color="var(--accent)" fill="var(--accent)" />
                  {offer.driverRating.toFixed(1)} ({offer.driverTripsCount}{' '}
                  {isAr ? 'رحلة' : 'trips'})
                </span>
                <span>{Math.ceil(remainingMs / 1000)}s</span>
              </div>

              <div className="grid-2">
                <button
                  type="button"
                  className="btn-secondary"
                  disabled={busyId === offer.id}
                  onClick={() => handleDecline(offer)}
                >
                  {isAr ? 'رفض' : 'Decline'}
                </button>
                <button
                  type="button"
                  className="btn-accept"
                  disabled={busyId === offer.id}
                  onClick={() => handleAccept(offer)}
                >
                  {busyId === offer.id
                    ? isAr
                      ? 'جاري...'
                      : 'Accepting...'
                    : isAr
                      ? 'قبول العرض'
                      : 'Accept'}
                </button>
              </div>
              <div className="offer-drain-bar" style={{ width: `${pct}%` }} />
            </div>
          );
        })}
      </div>
    </div>
  );
}
