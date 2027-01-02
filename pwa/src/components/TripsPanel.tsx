import { useEffect, useState } from 'react';
import { Clock, MapPin, Trash2 } from 'lucide-react';
import { statusLabel, vehicleLabel, type AppLang } from '../i18n/strings.ts';
import { haptics } from '../services/haptics.ts';
import { hideTrip, observeTripsHistory } from '../services/repository.ts';
import { displayFare, type Ride, type UserRole } from '../types/models.ts';

interface TripsPanelProps {
  uid: string;
  role: UserRole;
  currency: string;
  lang: AppLang;
  onNotify: (msg: string) => void;
}

export function TripsPanel({ uid, role, currency, lang, onNotify }: TripsPanelProps) {
  const isAr = lang === 'ar';
  const [rides, setRides] = useState<Ride[]>([]);
  const [hiddenIds, setHiddenIds] = useState<string[]>([]);
  const [loading, setLoading] = useState(true);

  useEffect(() => {
    setLoading(true);
    const unsub = observeTripsHistory(uid, role, (list) => {
      setRides(list);
      setLoading(false);
    });
    return unsub;
  }, [uid, role]);

  const visibleRides = rides.filter((r) => !hiddenIds.includes(r.id));

  async function handleHide(rideId: string) {
    haptics.warning();
    setHiddenIds((prev) => [...prev, rideId]);
    try {
      await hideTrip(rideId, role);
      onNotify(isAr ? 'تم إخفاء الرحلة من السجل.' : 'Trip hidden from history.');
    } catch {
      setHiddenIds((prev) => prev.filter((id) => id !== rideId));
      onNotify(isAr ? 'تعذر إخفاء الرحلة حالياً.' : 'Could not hide trip.');
    }
  }

  return (
    <div className="scroll-page stack" style={{ gap: 14 }} dir={isAr ? 'rtl' : 'ltr'}>
      <div className="row-between">
        <div>
          <h2 style={{ margin: 0, fontSize: 22 }}>{isAr ? 'رحلاتي' : 'My Trips'}</h2>
          <div className="small muted">
            {role === 'DRIVER'
              ? isAr
                ? 'سجل رحلات الكابتن المتزامن مع التطبيق'
                : 'Synced captain trip history'
              : isAr
                ? 'سجل رحلاتك المتزامن مع تطبيق Android'
                : 'Synced rider trip history'}
          </div>
        </div>
        <span className="pill">{visibleRides.length}</span>
      </div>

      {loading ? (
        <div className="card muted">{isAr ? 'جاري التحميل...' : 'Loading trips...'}</div>
      ) : visibleRides.length === 0 ? (
        <div className="card stack" style={{ alignItems: 'center', padding: 32, textAlign: 'center' }}>
          <Clock size={32} color="var(--text-muted)" />
          <div style={{ fontWeight: 700 }}>
            {isAr ? 'مفيش رحلات مسجلة لسه' : 'No trips recorded yet'}
          </div>
          <div className="small muted">
            {isAr
              ? 'أي رحلة تعملها من هنا أو من تطبيق Android هتظهر فوراً.'
              : 'Trips created here or in the Android app appear automatically.'}
          </div>
        </div>
      ) : (
        visibleRides.map((r) => {
          const canHide = r.status === 'COMPLETED' || r.status === 'CANCELLED';
          const pillTone =
            r.status === 'COMPLETED'
              ? 'green'
              : r.status === 'CANCELLED'
                ? 'red'
                : 'amber';
          return (
            <div key={r.id} className="card stack" style={{ gap: 10 }}>
              <div className="row-between">
                <span className={`pill ${pillTone}`}>{statusLabel(r.status, lang)}</span>
                <div className="row" style={{ gap: 8 }}>
                  <span
                    style={{
                      fontWeight: 800,
                      fontSize: 15,
                      background: 'var(--accent)',
                      color: '#fff',
                      padding: '4px 10px',
                      borderRadius: 10,
                    }}
                  >
                    {displayFare(r)} {currency}
                  </span>
                  {canHide && (
                    <button
                      type="button"
                      className="btn-icon"
                      style={{ minWidth: 38, minHeight: 38 }}
                      onClick={() => handleHide(r.id)}
                      aria-label={isAr ? 'إخفاء الرحلة' : 'Hide trip'}
                    >
                      <Trash2 size={16} />
                    </button>
                  )}
                </div>
              </div>

              <div className="stack" style={{ gap: 6 }}>
                <div className="row" style={{ fontSize: 14 }}>
                  <MapPin size={15} color="var(--accent)" />
                  <span>{r.pickupName}</span>
                </div>
                <div className="row" style={{ fontSize: 14 }}>
                  <MapPin size={15} color="var(--azure)" />
                  <span>{r.dropoffName}</span>
                </div>
              </div>

              <div className="row-between small muted">
                <span>
                  {vehicleLabel(r.vehicleType, lang)} · {r.distanceKm.toFixed(1)} km ·{' '}
                  {r.etaMinutes} min
                </span>
                <span>
                  {r.createdAtMillis > 0
                    ? new Date(r.createdAtMillis).toLocaleDateString(isAr ? 'ar-EG' : 'en-GB')
                    : ''}
                </span>
              </div>
            </div>
          );
        })
      )}
    </div>
  );
}
