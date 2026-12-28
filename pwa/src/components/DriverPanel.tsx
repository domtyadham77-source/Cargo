import { useEffect, useState } from 'react';
import {
  CheckCircle2,
  MapPin,
  MessageSquare,
  Power,
  Radar,
  Send,
  X,
} from 'lucide-react';
import { haversineKm } from '../geo/geoHash.ts';
import { paymentLabel, statusLabel, type AppLang } from '../i18n/strings.ts';
import {
  acceptRideAtRiderFare,
  advanceDriverTrip,
  cancelRide,
  observeOpenRadarRides,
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

  const displayedRide =
    activeRide && optimisticStatus && optimisticStatus.rideId === activeRide.id
      ? { ...activeRide, status: optimisticStatus.status }
      : activeRide;

  // Publish presence beacon while online
  useEffect(() => {
    if (!online) return;
    let active = true;
    const publish = () => {
      if (!active) return;
      void updateDriverPresence({
        profile,
        online: true,
        lat: currentLocation.lat,
        lng: currentLocation.lng,
        bearing: 0,
      }).catch(() => {});
    };
    publish();
    const id = window.setInterval(publish, 15_000);
    return () => {
      active = false;
      window.clearInterval(id);
    };
  }, [online, currentLocation.lat, currentLocation.lng, profile]);

  // Listen to open nearby rides inside 7-hex ring-1 cluster
  useEffect(() => {
    if (!online || activeRide) {
      setOpenRides([]);
      return;
    }
    return observeOpenRadarRides(
      currentLocation.lat,
      currentLocation.lng,
      profile.vehicleType,
      setOpenRides,
    );
  }, [online, activeRide, currentLocation.lat, currentLocation.lng, profile.vehicleType]);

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
            <span className="pill green">{statusLabel(displayedRide.status, lang)}</span>
            <span style={{ fontWeight: 900, fontSize: 18 }}>
              {displayFare(displayedRide)} {pricing.currencyLabel}
            </span>
          </div>
          <div style={{ fontWeight: 700 }}>{displayedRide.riderName}</div>
          <div className="small muted">
            {displayedRide.pickupName} → {displayedRide.dropoffName}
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
          {displayedRide.status === 'IN_PROGRESS' && (
            <button
              type="button"
              className="btn-success"
              disabled={busyId === displayedRide.id}
              onClick={() => handleAdvance('COMPLETED')}
            >
              <CheckCircle2 size={18} />
              <span>{isAr ? 'إنهاء الرحلة' : 'Complete Trip'}</span>
            </button>
          )}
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
                <span style={{ fontWeight: 800 }}>{r.riderName}</span>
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
