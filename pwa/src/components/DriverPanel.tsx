import { useEffect, useRef, useState } from 'react';
import {
  CheckCircle2,
  MapPin,
  MessageSquare,
  Power,
  Radar,
  Repeat,
  Send,
  X,
} from 'lucide-react';
import { encodeGeoHash, haversineKm } from '../geo/geoHash.ts';
import { paymentLabel, statusLabel, type AppLang } from '../i18n/strings.ts';
import {
  acceptRideAtRiderFare,
  advanceDriverTrip,
  cancelRide,
  observeOpenRadarRides,
  startReturnLeg,
  submitDriverOffer,
  updateDriverPresence,
} from '../services/repository.ts';
import { haptics } from '../services/haptics.ts';
import {
  displayFare,
  type LatLng,
  type PricingConfig,
  type Ride,
  type UserProfile,
} from '../types/models.ts';

interface DriverPanelProps {
  profile: UserProfile;
  pricing: PricingConfig;
  lang: AppLang;
  currentLocation: LatLng;
  activeRide: Ride | null;
  onOpenChat: (ride: Ride) => void;
  onNotify: (msg: string) => void;
}

export function DriverPanel({
  profile,
  pricing,
  lang,
  currentLocation,
  activeRide,
  onOpenChat,
  onNotify,
}: DriverPanelProps) {
  const isAr = lang === 'ar';
  const [online, setOnline] = useState(false);
  const [openRides, setOpenRides] = useState<Ride[]>([]);
  const [bidPrices, setBidPrices] = useState<Record<string, number>>({});
  const [busyId, setBusyId] = useState<string | null>(null);
  const [optimisticStatus, setOptimisticStatus] = useState<{
    rideId: string;
    status: Ride['status'];
  } | null>(null);
  const [optimisticReturnRideId, setOptimisticReturnRideId] = useState<string | null>(null);

  const displayedRide: Ride | null = activeRide
    ? {
        ...activeRide,
        status:
          optimisticStatus && optimisticStatus.rideId === activeRide.id
            ? optimisticStatus.status
            : activeRide.status,
        tripLeg:
          optimisticReturnRideId === activeRide.id && activeRide.roundTrip
            ? 'RETURN'
            : activeRide.tripLeg,
      }
    : null;

  const lastPresenceRef = useRef<{ lat: number; lng: number; ms: number } | null>(null);
  const profileRef = useRef(profile);
  const locRef = useRef(currentLocation);
  profileRef.current = profile;
  locRef.current = currentLocation;

  const [isVisible, setIsVisible] = useState(() => document.visibilityState === 'visible');
  useEffect(() => {
    const onVis = () => setIsVisible(document.visibilityState === 'visible');
    document.addEventListener('visibilitychange', onVis);
    return () => document.removeEventListener('visibilitychange', onVis);
  }, []);

  // Publish presence beacon while online (adaptive 25m move or 45s heartbeat, matches Android GpsPublishPolicy)
  useEffect(() => {
    if (!online) {
      lastPresenceRef.current = null;
      return;
    }
    let active = true;
    const maybePublish = (force = false) => {
      if (!active || document.visibilityState !== 'visible') return;
      const now = Date.now();
      const loc = locRef.current;
      const prev = lastPresenceRef.current;
      const elapsed = prev ? now - prev.ms : Number.MAX_SAFE_INTEGER;
      const movedKm = prev ? haversineKm(prev, loc) : 999;
      if (!force && !(movedKm >= 0.025 && elapsed >= 4_500) && elapsed < 45_000) return;
      lastPresenceRef.current = { lat: loc.lat, lng: loc.lng, ms: now };
      void updateDriverPresence({
        profile: profileRef.current,
        online: true,
        lat: loc.lat,
        lng: loc.lng,
        bearing: 0,
      }).catch(() => {});
    };
    maybePublish(true);
    const id = window.setInterval(() => maybePublish(false), 15_000);
    return () => {
      active = false;
      window.clearInterval(id);
    };
  }, [online, currentLocation.lat, currentLocation.lng]);

  // Listen to open nearby rides inside 7-hex ring-1 cluster (keyed by geohash cell to avoid GPS re-subscribes)
  const radarGeohash = encodeGeoHash(currentLocation.lat, currentLocation.lng);
  useEffect(() => {
    if (!online || activeRide || !isVisible) {
      setOpenRides([]);
      return;
    }
    return observeOpenRadarRides(
      locRef.current.lat,
      locRef.current.lng,
      profile.vehicleType,
      setOpenRides,
    );
  }, [online, Boolean(activeRide), isVisible, radarGeohash, profile.vehicleType]);

  async function toggleOnline() {
    const prev = online;
    const next = !online;
    if (next) haptics.success();
    else haptics.toggle();
    setOnline(next);
    try {
      await updateDriverPresence({
        profile,
        online: next,
        lat: currentLocation.lat,
        lng: currentLocation.lng,
        bearing: 0,
      });
      onNotify(
        next
          ? isAr
            ? 'أنت الآن متصل وتستقبل الطلبات.'
            : 'You are now online.'
          : isAr
            ? 'تم التحويل إلى غير متصل.'
            : 'You are now offline.',
      );
    } catch {
      setOnline(prev);
      onNotify(isAr ? 'تعذر تحديث الحالة.' : 'Failed to update status.');
    }
  }

  async function handleAcceptRiderFare(ride: Ride) {
    haptics.success();
    setBusyId(ride.id);
    try {
      await acceptRideAtRiderFare(
        ride,
        profile,
        currentLocation.lat,
        currentLocation.lng,
      );
      onNotify(isAr ? 'تم قبول الرحلة!' : 'Ride accepted!');
    } catch {
      onNotify(isAr ? 'الرحلة لم تعد متاحة.' : 'Ride is no longer available.');
    } finally {
      setBusyId(null);
    }
  }

  async function handleSendOffer(ride: Ride) {
    haptics.confirm();
    const price = bidPrices[ride.id] ?? ride.riderOfferFare + 5;
    const dist = haversineKm(currentLocation, { lat: ride.pickupLat, lng: ride.pickupLng });
    const eta = Math.max(2, Math.round(dist * 2.4));
    setBusyId(ride.id);
    try {
      await submitDriverOffer({
        ride,
        profile,
        offerPrice: price,
        etaMinutes: eta,
        distanceToPickupKm: dist,
      });
      onNotify(isAr ? 'تم إرسال عرضك للراكب!' : 'Offer sent to rider!');
    } catch {
      onNotify(isAr ? 'تعذر إرسال العرض.' : 'Could not send offer.');
    } finally {
      setBusyId(null);
    }
  }

  async function handleAdvance(next: 'ARRIVED' | 'IN_PROGRESS' | 'COMPLETED') {
    if (!activeRide) return;
    if (next === 'COMPLETED') haptics.success();
    else haptics.confirm();
    setOptimisticStatus({ rideId: activeRide.id, status: next });
    setBusyId(activeRide.id);
    try {
      await advanceDriverTrip(
        activeRide.id,
        next,
        currentLocation.lat,
        currentLocation.lng,
      );
      setOptimisticStatus(null);
      onNotify(statusLabel(next, lang));
    } catch {
      setOptimisticStatus(null);
      onNotify(isAr ? 'تعذر تحديث حالة الرحلة.' : 'Could not update trip status.');
    } finally {
      setBusyId(null);
    }
  }

  async function handleStartReturnLeg() {
    if (!activeRide) return;
    haptics.confirm();
    setOptimisticReturnRideId(activeRide.id);
    setBusyId(activeRide.id);
    try {
      await startReturnLeg(activeRide.id, currentLocation.lat, currentLocation.lng);
      setOptimisticReturnRideId(null);
      onNotify(
        isAr
          ? 'بدأت رحلة العودة لنقطة الركوب!'
          : 'Return leg started — heading back to pickup!',
      );
    } catch {
      setOptimisticReturnRideId(null);
      onNotify(isAr ? 'تعذر بدء رحلة العودة.' : 'Could not start return leg.');
    } finally {
      setBusyId(null);
    }
  }

  async function handleCancel() {
    if (!activeRide) return;
    haptics.warning();
    setBusyId(activeRide.id);
    try {
      await cancelRide({
        rideId: activeRide.id,
        reason: isAr ? 'إلغاء من الكابتن' : 'Cancelled by captain',
        cancelledByName: profile.displayName,
        cancelledByRole: 'DRIVER',
      });
      onNotify(isAr ? 'تم إلغاء الرحلة.' : 'Ride cancelled.');
    } finally {
      setBusyId(null);
    }
  }

  return (
    <div className="sheet-panel stack" style={{ gap: 12 }} dir={isAr ? 'rtl' : 'ltr'}>
      <div className="sheet-handle" />

      <div className="row-between">
        <div>
          <div style={{ fontWeight: 900, fontSize: 18 }}>
            {isAr ? 'وضع الكابتن' : 'Captain Mode'}
          </div>
          <div className="small muted">{profile.vehiclePlate}</div>
        </div>
        <button
          type="button"
          className={online ? 'btn-success' : 'btn-secondary'}
          style={{ minHeight: 42 }}
          onClick={toggleOnline}
        >
          <Power size={16} />
          <span>{online ? (isAr ? 'متصل' : 'Online') : isAr ? 'غير متصل' : 'Offline'}</span>
        </button>
      </div>

      {displayedRide ? (
        <div className="card stack" style={{ gap: 10 }}>
          <div className="row-between">
            <div className="row" style={{ gap: 6 }}>
              <span className="pill green">{statusLabel(displayedRide.status, lang)}</span>
              {displayedRide.roundTrip && (
                <span className="pill amber">
                  <Repeat size={12} />{' '}
                  {displayedRide.tripLeg === 'RETURN'
                    ? isAr
                      ? 'العودة'
                      : 'Return'
                    : isAr
                      ? 'ذهاب وعودة'
                      : 'Round Trip'}
                </span>
              )}
            </div>
            <span style={{ fontWeight: 900, fontSize: 18 }}>
              {displayFare(displayedRide)} {pricing.currencyLabel}
            </span>
          </div>
          <div style={{ fontWeight: 700 }}>{displayedRide.riderName}</div>
          <div className="small muted">
            {displayedRide.roundTrip && displayedRide.tripLeg === 'RETURN'
              ? `${displayedRide.dropoffName} → ${displayedRide.pickupName}`
              : `${displayedRide.pickupName} → ${displayedRide.dropoffName}`}
          </div>
          {displayedRide.riderIsComing && (
            <div className="pill amber">{isAr ? 'الراكب نازل الآن!' : 'Rider is coming out!'}</div>
          )}
          <div className="row">
            <button
              type="button"
              className="btn-secondary"
              style={{ flex: 1 }}
              onClick={() => onOpenChat(displayedRide)}
            >
              <MessageSquare size={16} />
              <span>{isAr ? 'محادثة' : 'Chat'}</span>
            </button>
            {(displayedRide.status === 'MATCHED' || displayedRide.status === 'ARRIVED') && (
              <button
                type="button"
                className="btn-danger"
                onClick={handleCancel}
                disabled={busyId === displayedRide.id}
              >
                <X size={16} />
                <span>{isAr ? 'إلغاء' : 'Cancel'}</span>
              </button>
            )}
          </div>
          {displayedRide.status === 'MATCHED' && (
            <button
              type="button"
              className="btn-primary"
              disabled={busyId === displayedRide.id}
              onClick={() => handleAdvance('ARRIVED')}
            >
              {isAr ? 'وصلت لنقطة الركوب' : 'I Have Arrived'}
            </button>
          )}
          {displayedRide.status === 'ARRIVED' && (
            <button
              type="button"
              className="btn-primary"
              disabled={busyId === displayedRide.id}
              onClick={() => handleAdvance('IN_PROGRESS')}
            >
              {isAr ? 'بدء الرحلة' : 'Start Trip'}
            </button>
          )}
          {displayedRide.status === 'IN_PROGRESS' &&
            (displayedRide.roundTrip && displayedRide.tripLeg !== 'RETURN' ? (
              <button
                type="button"
                className="btn-primary"
                disabled={busyId === displayedRide.id}
                onClick={handleStartReturnLeg}
              >
                <Repeat size={18} />
                <span>
                  {isAr ? 'وصلت الوجهة — ابدأ العودة' : 'Reached Dropoff — Start Return'}
                </span>
              </button>
            ) : (
              <button
                type="button"
                className="btn-success"
                disabled={busyId === displayedRide.id}
                onClick={() => handleAdvance('COMPLETED')}
              >
                <CheckCircle2 size={18} />
                <span>
                  {displayedRide.roundTrip
                    ? isAr
                      ? 'إنهاء رحلة الذهاب والعودة'
                      : 'Complete Round Trip'
                    : isAr
                      ? 'إنهاء الرحلة'
                      : 'Complete Trip'}
                </span>
              </button>
            ))}
        </div>
      ) : !online ? (
        <div className="card stack" style={{ alignItems: 'center', textAlign: 'center', padding: 24 }}>
          <Radar size={28} color="var(--text-muted)" />
          <div style={{ fontWeight: 700 }}>
            {isAr ? 'فعّل الاتصال لاستقبال الطلبات' : 'Go online to see nearby requests'}
          </div>
          <div className="small muted">
            {isAr
              ? 'الطلبات المتاحة في نطاقك هتظهر هنا فوراً بالتزامن مع تطبيق Android.'
              : 'Live requests in your hex cluster appear here automatically.'}
          </div>
        </div>
      ) : openRides.length === 0 ? (
        <div className="card small muted" style={{ textAlign: 'center', padding: 20 }}>
          {isAr
            ? 'لا توجد طلبات مفتوحة في منطقتك حالياً. بنراقب الرادار...'
            : 'No open requests nearby yet. Scanning radar...'}
        </div>
      ) : (
        openRides.map((r) => {
          const dist = haversineKm(currentLocation, { lat: r.pickupLat, lng: r.pickupLng });
          const offerValue = bidPrices[r.id] ?? r.riderOfferFare + 5;
          return (
            <div key={r.id} className="card stack" style={{ gap: 8 }}>
              <div className="row-between">
                <div className="row" style={{ gap: 6 }}>
                  <span style={{ fontWeight: 800 }}>{r.riderName}</span>
                  {r.roundTrip && (
                    <span className="pill amber">
                      <Repeat size={11} /> {isAr ? 'ذهاب وعودة' : 'Round Trip'}
                    </span>
                  )}
                </div>
                <span style={{ fontWeight: 900, color: '#86efac' }}>
                  {r.riderOfferFare} {pricing.currencyLabel}
                </span>
              </div>
              <div className="small muted">
                <MapPin size={13} /> {r.pickupName} → {r.dropoffName}
              </div>
              <div className="small muted">
                {dist.toFixed(1)} km {isAr ? 'منك' : 'away'} · {r.distanceKm.toFixed(1)} km ·{' '}
                {paymentLabel(r.paymentMethod, lang)}
              </div>
              <button
                type="button"
                className="btn-success"
                disabled={busyId === r.id}
                onClick={() => handleAcceptRiderFare(r)}
              >
                {isAr
                  ? `قبول فوراً بـ ${r.riderOfferFare} ${pricing.currencyLabel}`
                  : `Accept at ${r.riderOfferFare} ${pricing.currencyLabel}`}
              </button>
              <div className="row">
                <input
                  className="input"
                  type="number"
                  min={10}
                  max={10000}
                  value={offerValue}
                  onChange={(e) =>
                    setBidPrices((prev) => ({
                      ...prev,
                      [r.id]: Number(e.target.value) || r.riderOfferFare,
                    }))
                  }
                />
                <button
                  type="button"
                  className="btn-primary"
                  disabled={busyId === r.id}
                  onClick={() => handleSendOffer(r)}
                >
                  <Send size={16} />
                  <span>{isAr ? 'عرض' : 'Bid'}</span>
                </button>
              </div>
            </div>
          );
        })
      )}
    </div>
  );
}
