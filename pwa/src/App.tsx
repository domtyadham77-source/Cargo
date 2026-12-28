import { useCallback, useEffect, useMemo, useState } from 'react';
import { onAuthStateChanged, type User } from 'firebase/auth';
import {
  Clock,
  Crosshair,
  Map as MapIcon,
  Moon,
  RefreshCw,
  Shield,
  Sun,
  User as UserIcon,
  WifiOff,
} from 'lucide-react';
import { auth, isFirebaseConfigured } from './config/firebase.ts';
import { calculateSuggestedFare } from './geo/geoHash.ts';
import { fetchDrivingRoute, reverseGeocode } from './geo/routing.ts';
import {
  contains,
  isTripInsideMostakbalCity,
  outsideZoneMessage,
  PRIMARY_HUB,
} from './geo/serviceArea.ts';
import type { AppLang } from './i18n/strings.ts';
import { haptics } from './services/haptics.ts';
import {
  applyPendingUpdate,
  registerServiceWorker,
  subscribeForegroundPush,
  type BeforeInstallPromptEvent,
} from './services/pwa.ts';
import {
  ensureUserProfile,
  observeActiveDriverRide,
  observeActiveRiderRide,
  observeNearbyDrivers,
  observeOffers,
  observePricingConfig,
  observeProfile,
  observeReleaseConfig,
  observeThemeConfig,
  updateProfileFields,
} from './services/repository.ts';
import {
  DEFAULT_PRICING_CONFIG,
  DEFAULT_RELEASE_CONFIG,
  isAdminEmail,
  requiresProfileCompletion,
  type ActiveDriver,
  type AppReleaseConfig,
  type AppThemeId,
  type CityPlace,
  type LatLng,
  type PricingConfig,
  type Ride,
  type RideOffer,
  type UserProfile,
  type UserRole,
  type VehicleType,
} from './types/models.ts';
import { AccountPanel } from './components/AccountPanel.tsx';
import { AdminPanel } from './components/AdminPanel.tsx';
import { AuthScreen } from './components/AuthScreen.tsx';
import { CargoMap } from './components/CargoMap.tsx';
import { ChatDrawer } from './components/ChatDrawer.tsx';
import { CompleteProfileModal } from './components/CompleteProfileModal.tsx';
import { DriverPanel } from './components/DriverPanel.tsx';
import { FloatingOffersOverlay, RiderPanel } from './components/RiderPanel.tsx';
import { SetupBanner } from './components/SetupBanner.tsx';
import { TripsPanel } from './components/TripsPanel.tsx';

type TabKey = 'home' | 'trips' | 'account' | 'admin';

export function App() {
  const [lang, setLang] = useState<AppLang>(() => {
    const saved = window.localStorage.getItem('cargo_pwa_lang');
    return saved === 'en' ? 'en' : 'ar';
  });
  const [darkMap, setDarkMap] = useState(true);
  const [online, setOnline] = useState(() => navigator.onLine);
  const [authReady, setAuthReady] = useState(!isFirebaseConfigured);
  const [firebaseUser, setFirebaseUser] = useState<User | null>(null);
  const [profile, setProfile] = useState<UserProfile | null>(null);
  const [activeTab, setActiveTab] = useState<TabKey>('home');
  const [role, setRole] = useState<UserRole>('RIDER');
  const [pricing, setPricing] = useState<PricingConfig>(DEFAULT_PRICING_CONFIG);
  const [release, setRelease] = useState<AppReleaseConfig>(DEFAULT_RELEASE_CONFIG);
  const [activeTheme, setActiveTheme] = useState<AppThemeId>('standard');
  const [nearbyDrivers, setNearbyDrivers] = useState<ActiveDriver[]>([]);
  const [riderRide, setRiderRide] = useState<Ride | null>(null);
  const [driverRide, setDriverRide] = useState<Ride | null>(null);
  const [offers, setOffers] = useState<RideOffer[]>([]);
  const [pickup, setPickup] = useState<CityPlace | null>(null);
  const [dropoff, setDropoff] = useState<CityPlace | null>(null);
  const [mapPickTarget, setMapPickTarget] = useState<'pickup' | 'dropoff' | null>(null);
  const [routePoints, setRoutePoints] = useState<LatLng[]>([]);
  const [routeDistanceKm, setRouteDistanceKm] = useState(0);
  const [routeEtaMinutes, setRouteEtaMinutes] = useState(0);
  const [vehicleType, setVehicleType] = useState<VehicleType>('CAR');
  const [focusTarget, setFocusTarget] = useState<LatLng | null>(null);
  const [currentLocation, setCurrentLocation] = useState<LatLng>(PRIMARY_HUB);
  const [chatRide, setChatRide] = useState<Ride | null>(null);
  const [showCancelDialog, setShowCancelDialog] = useState(false);
  const [toast, setToast] = useState<string | null>(null);
  const [swRegistration, setSwRegistration] = useState<ServiceWorkerRegistration | null>(null);
  const [updateReady, setUpdateReady] = useState(false);
  const [installPrompt, setInstallPrompt] = useState<BeforeInstallPromptEvent | null>(null);

  const isAr = lang === 'ar';
  const isAdmin = Boolean(firebaseUser?.emailVerified && isAdminEmail(firebaseUser.email));

  const notify = useCallback((msg: string) => {
    setToast(msg);
    const lower = msg.toLowerCase();
    if (
      msg.includes('تعذر') ||
      msg.includes('خطأ') ||
      msg.includes('خارج نطاق') ||
      lower.includes('could not') ||
      lower.includes('failed') ||
      lower.includes('no longer') ||
      lower.includes('denied')
    ) {
      haptics.reject();
    } else if (
      msg.includes('تم ') ||
      lower.includes('accepted') ||
      lower.includes('saved') ||
      lower.includes('broadcast') ||
      lower.includes('updated')
    ) {
      haptics.success();
    }
  }, []);

  useEffect(() => {
    if (!toast) return;
    const id = window.setTimeout(() => setToast(null), 3200);
    return () => window.clearTimeout(id);
  }, [toast]);

  // Language + RTL direction sync
  useEffect(() => {
    document.documentElement.lang = lang;
    document.documentElement.dir = lang === 'ar' ? 'rtl' : 'ltr';
    window.localStorage.setItem('cargo_pwa_lang', lang);
  }, [lang]);

  // Seasonal theme sync
  useEffect(() => {
    document.documentElement.dataset.theme = activeTheme;
  }, [activeTheme]);

  // Online/offline status
  useEffect(() => {
    const up = () => setOnline(true);
    const down = () => setOnline(false);
    window.addEventListener('online', up);
    window.addEventListener('offline', down);
    return () => {
      window.removeEventListener('online', up);
      window.removeEventListener('offline', down);
    };
  }, []);

  // Service worker registration + install prompt
  useEffect(() => {
    const unsubSw = registerServiceWorker((reg) => {
      setSwRegistration(reg);
      setUpdateReady(true);
    });
    const onBeforeInstall = (e: Event) => {
      e.preventDefault();
      setInstallPrompt(e as BeforeInstallPromptEvent);
    };
    window.addEventListener('beforeinstallprompt', onBeforeInstall);
    return () => {
      unsubSw();
      window.removeEventListener('beforeinstallprompt', onBeforeInstall);
    };
  }, []);

  // Foreground push notifications
  useEffect(() => {
    let cleanup: (() => void) | undefined;
    void subscribeForegroundPush((title, body) => {
      notify(body ? `${title}: ${body}` : title);
    }).then((fn) => {
      cleanup = fn;
    });
    return () => cleanup?.();
  }, [notify]);

  // Firebase Auth listener
  useEffect(() => {
    if (!auth) return;
    return onAuthStateChanged(auth, async (user) => {
      setFirebaseUser(user);
      setAuthReady(true);
      if (user) {
        try {
          await ensureUserProfile({
            uid: user.uid,
            displayName: user.displayName || user.email?.split('@')[0] || 'Cargo Rider',
            email: user.email || '',
            photoUrl: user.photoURL || '',
          });
        } catch {
          // Profile observer will retry
        }
      } else {
        setProfile(null);
        setRiderRide(null);
        setDriverRide(null);
        setOffers([]);
      }
    });
  }, []);

  // Firestore observers after sign-in
  useEffect(() => {
    if (!firebaseUser) return;
    const unsubs = [
      observeProfile(firebaseUser.uid, (p) => {
        setProfile(p);
        if (p) setRole(p.preferredRole);
      }),
      observePricingConfig(setPricing),
      observeReleaseConfig(setRelease),
      observeThemeConfig(setActiveTheme),
      observeNearbyDrivers(setNearbyDrivers),
      observeActiveRiderRide(firebaseUser.uid, setRiderRide),
      observeActiveDriverRide(firebaseUser.uid, setDriverRide),
    ];
    return () => unsubs.forEach((u) => u());
  }, [firebaseUser]);

  // Offers observer for open rider ride
  useEffect(() => {
    if (!riderRide || riderRide.status !== 'OPEN') {
      setOffers([]);
      return;
    }
    return observeOffers(riderRide.id, setOffers);
  }, [riderRide?.id, riderRide?.status]);

  // Route calculation for planning or active ride
  useEffect(() => {
    const active = role === 'DRIVER' ? driverRide : riderRide;
    const from = active
      ? { lat: active.pickupLat, lng: active.pickupLng }
      : pickup
        ? { lat: pickup.lat, lng: pickup.lng }
        : null;
    const to = active
      ? { lat: active.dropoffLat, lng: active.dropoffLng }
      : dropoff
        ? { lat: dropoff.lat, lng: dropoff.lng }
        : null;
    if (!from || !to) {
      setRoutePoints([]);
      setRouteDistanceKm(0);
      setRouteEtaMinutes(0);
      return;
    }
    let cancelled = false;
    void fetchDrivingRoute(from, to, active?.vehicleType ?? vehicleType).then((res) => {
      if (cancelled) return;
      setRoutePoints(res.points);
      setRouteDistanceKm(res.distanceKm);
      setRouteEtaMinutes(res.etaMinutes);
    });
    return () => {
      cancelled = true;
    };
  }, [pickup, dropoff, riderRide, driverRide, role, vehicleType]);

  const suggestedFare = useMemo(() => {
    if (!pickup || !dropoff || routeDistanceKm <= 0) return pricing.minFare;
    const insideMostakbal = isTripInsideMostakbalCity(
      { lat: pickup.lat, lng: pickup.lng },
      { lat: dropoff.lat, lng: dropoff.lng },
    );
    return calculateSuggestedFare(
      routeDistanceKm,
      routeEtaMinutes,
      pricing,
      vehicleType,
      insideMostakbal,
    );
  }, [pickup, dropoff, routeDistanceKm, routeEtaMinutes, pricing, vehicleType]);

  const locateMe = useCallback(() => {
    if (!('geolocation' in navigator)) {
      notify(isAr ? 'تحديد الموقع غير متاح في المتصفح.' : 'Geolocation is not supported.');
      return;
    }
    navigator.geolocation.getCurrentPosition(
      async (pos) => {
        const coords: LatLng = {
          lat: pos.coords.latitude,
          lng: pos.coords.longitude,
        };
        if (!contains(coords.lat, coords.lng)) {
          notify(outsideZoneMessage(isAr));
          setFocusTarget(PRIMARY_HUB);
          return;
        }
        setCurrentLocation(coords);
        setFocusTarget(coords);
        const label = await reverseGeocode(coords.lat, coords.lng, isAr);
        setPickup({ id: 'gps_pickup', name: label, subtitle: 'GPS', lat: coords.lat, lng: coords.lng });
      },
      () => {
        notify(
          isAr
            ? 'تعذر الحصول على الموقع. فعّل إذن الموقع أو اختر من الخريطة.'
            : 'Location denied. Pick a point on the map instead.',
        );
      },
      { enableHighAccuracy: true, timeout: 8000 },
    );
  }, [isAr, notify]);

  const handleMapTap = useCallback(
    async (coords: LatLng) => {
      if (role !== 'RIDER' || riderRide) return;
      if (!contains(coords.lat, coords.lng)) {
        notify(outsideZoneMessage(isAr));
        return;
      }
      const target = mapPickTarget ?? (!pickup ? 'pickup' : 'dropoff');
      const name = await reverseGeocode(coords.lat, coords.lng, isAr);
      const place: CityPlace = {
        id: `tap_${Date.now()}`,
        name,
        subtitle: isAr ? 'محدد من الخريطة' : 'Selected on map',
        lat: coords.lat,
        lng: coords.lng,
      };
      if (target === 'pickup') setPickup(place);
      else setDropoff(place);
      setMapPickTarget(null);
    },
    [role, riderRide, mapPickTarget, pickup, isAr, notify],
  );

  const toggleLang = () => setLang((prev) => (prev === 'ar' ? 'en' : 'ar'));

  if (!isFirebaseConfigured) {
    return <SetupBanner lang={lang} onToggleLang={toggleLang} />;
  }

  if (!authReady) {
    return (
      <div className="auth-page">
        <div className="stack" style={{ alignItems: 'center' }}>
          <img
            src="/icons/icon-192.png"
            alt="Cargo"
            width={56}
            height={56}
            style={{ borderRadius: 16 }}
          />
          <div className="muted small">{isAr ? 'جاري تحميل Cargo...' : 'Loading Cargo...'}</div>
        </div>
      </div>
    );
  }

  if (!firebaseUser) {
    return (
      <>
        <AuthScreen lang={lang} onToggleLang={toggleLang} onNotify={notify} />
        {toast && <div className="toast">{toast}</div>}
      </>
    );
  }

  if (!profile) {
    return (
      <div className="auth-page">
        <div className="muted small">{isAr ? 'جاري مزامنة حسابك...' : 'Syncing your profile...'}</div>
      </div>
    );
  }

  if (release.maintenanceMode && !isAdmin) {
    return (
      <div className="auth-page" dir={isAr ? 'rtl' : 'ltr'}>
        <div className="auth-card stack" style={{ textAlign: 'center' }}>
          <h2 style={{ margin: 0 }}>{isAr ? 'التطبيق تحت الصيانة حالياً' : 'Under Maintenance'}</h2>
          <p className="muted" style={{ margin: 0 }}>
            {release.maintenanceMessage ||
              (isAr
                ? 'نعمل على تحسين الخدمة وسنعود قريباً.'
                : 'We are improving the service and will be back shortly.')}
          </p>
        </div>
      </div>
    );
  }

  const activeRideForRole = role === 'DRIVER' ? driverRide : riderRide;
  const hasVisibleOffers =
    role === 'RIDER' && riderRide?.status === 'OPEN' && offers.length > 0;
  const mapPickup = activeRideForRole
    ? { lat: activeRideForRole.pickupLat, lng: activeRideForRole.pickupLng }
    : pickup
      ? { lat: pickup.lat, lng: pickup.lng }
      : null;
  const mapDropoff = activeRideForRole
    ? { lat: activeRideForRole.dropoffLat, lng: activeRideForRole.dropoffLng }
    : dropoff
      ? { lat: dropoff.lat, lng: dropoff.lng }
      : null;
  const liveDriverLoc =
    activeRideForRole &&
    activeRideForRole.driverLat !== null &&
    activeRideForRole.driverLng !== null
      ? { lat: activeRideForRole.driverLat, lng: activeRideForRole.driverLng }
      : null;

  const navItems: Array<{ key: TabKey; label: string; icon: typeof MapIcon }> = [
    { key: 'home', label: isAr ? 'الرئيسية' : 'Home', icon: MapIcon },
    { key: 'trips', label: isAr ? 'رحلاتي' : 'Trips', icon: Clock },
    { key: 'account', label: isAr ? 'حسابي' : 'Account', icon: UserIcon },
    ...(isAdmin ? [{ key: 'admin' as TabKey, label: isAr ? 'الإدارة' : 'Admin', icon: Shield }] : []),
  ];

  const handleSwitchRole = async (next: UserRole) => {
    haptics.toggle();
    setRole(next);
    await updateProfileFields({ preferredRole: next }).catch(() => {});
    notify(
      next === 'DRIVER'
        ? isAr
          ? 'تم التبديل إلى وضع الكابتن'
          : 'Switched to Captain mode'
        : isAr
          ? 'تم التبديل إلى وضع الراكب'
          : 'Switched to Rider mode',
    );
  };

  return (
    <div className="app-shell" dir={isAr ? 'rtl' : 'ltr'}>
      {/* Desktop navigation rail */}
      <aside className="nav-rail">
        <img
          src="/icons/icon-192.png"
          alt="Cargo"
          width={42}
          height={42}
          style={{ borderRadius: 12, marginBottom: 12 }}
        />
        {navItems.map((item) => {
          const Icon = item.icon;
          return (
            <button
              key={item.key}
              type="button"
              className={`nav-item ${activeTab === item.key ? 'active' : ''}`}
              onClick={() => {
                if (activeTab !== item.key) haptics.selection();
                setActiveTab(item.key);
              }}
            >
              <Icon size={20} />
              <span>{item.label}</span>
            </button>
          );
        })}
      </aside>

      <div className="app-main">
        {!online && (
          <div className="status-banner">
            <span className="row" style={{ gap: 6 }}>
              <WifiOff size={15} />
              {isAr ? 'أنت غير متصل بالإنترنت — البيانات قد لا تكون محدثة' : 'You are offline'}
            </span>
          </div>
        )}

        {updateReady && (
          <div
            className="status-banner"
            style={{
              background: 'rgba(34,197,94,0.16)',
              borderColor: 'rgba(34,197,94,0.35)',
              color: '#86efac',
            }}
          >
            <span>{isAr ? 'تحديث جديد متاح لتطبيق الويب' : 'A new version is ready'}</span>
            <button
              type="button"
              className="btn-success"
              style={{ minHeight: 34, paddingInline: 12, fontSize: 12 }}
              onClick={() => applyPendingUpdate(swRegistration)}
            >
              <RefreshCw size={13} />
              <span>{isAr ? 'تحديث الآن' : 'Update'}</span>
            </button>
          </div>
        )}

        {activeTab === 'home' && (
          <div className="map-workspace">
            <div className="map-stage">
              <CargoMap
                darkMode={darkMap}
                pickup={mapPickup}
                dropoff={mapDropoff}
                driverLocation={liveDriverLoc}
                routePoints={routePoints}
                nearbyDrivers={nearbyDrivers}
                isSearchingDrivers={role === 'RIDER' && riderRide?.status === 'OPEN'}
                focusTarget={focusTarget}
                onMapTap={handleMapTap}
              />

              {!hasVisibleOffers && (
                <div className="map-top-bar">
                  <div className="brand-chip">
                    <span className="brand-dot" />
                    <span>Cargo</span>
                    <span className="small muted">
                      {nearbyDrivers.length} {isAr ? 'متصل' : 'online'}
                    </span>
                  </div>
                  <div className="map-controls">
                    <button
                      type="button"
                      className="btn-icon"
                      onClick={() => {
                        haptics.tap();
                        setDarkMap((d) => !d);
                      }}
                      aria-label="Toggle map theme"
                    >
                      {darkMap ? <Sun size={18} /> : <Moon size={18} />}
                    </button>
                    <button
                      type="button"
                      className="btn-icon"
                      onClick={() => {
                        haptics.tap();
                        locateMe();
                      }}
                      aria-label="Use my location"
                    >
                      <Crosshair size={18} />
                    </button>
                  </div>
                </div>
              )}

              {hasVisibleOffers && riderRide && (
                <FloatingOffersOverlay
                  ride={riderRide}
                  offers={offers}
                  currency={pricing.currencyLabel}
                  lang={lang}
                  onCancelRequest={() => setShowCancelDialog(true)}
                  onNotify={notify}
                />
              )}
            </div>

            {role === 'DRIVER' ? (
              <DriverPanel
                profile={profile}
                pricing={pricing}
                lang={lang}
                currentLocation={currentLocation}
                activeRide={driverRide}
                onOpenChat={setChatRide}
                onNotify={notify}
              />
            ) : (
              <RiderPanel
                profile={profile}
                pricing={pricing}
                lang={lang}
                pickup={pickup}
                dropoff={dropoff}
                routeDistanceKm={routeDistanceKm}
                routeEtaMinutes={routeEtaMinutes}
                suggestedFare={suggestedFare}
                vehicleType={vehicleType}
                onVehicleTypeChange={setVehicleType}
                onSelectPickup={(p) => {
                  setPickup(p);
                  setFocusTarget({ lat: p.lat, lng: p.lng });
                }}
                onSelectDropoff={(p) => {
                  setDropoff(p);
                  setFocusTarget({ lat: p.lat, lng: p.lng });
                }}
                onStartMapPick={setMapPickTarget}
                mapPickTarget={mapPickTarget}
                activeRide={riderRide}
                offersCount={offers.length}
                onOpenChat={setChatRide}
                onOpenCancelRequest={() => setShowCancelDialog(true)}
                onNotify={notify}
                showCancelDialog={showCancelDialog}
                onCloseCancelDialog={() => setShowCancelDialog(false)}
              />
            )}
          </div>
        )}

        {activeTab === 'trips' && (
          <TripsPanel
            uid={firebaseUser.uid}
            role={role}
            currency={pricing.currencyLabel}
            lang={lang}
            onNotify={notify}
          />
        )}

        {activeTab === 'account' && (
          <AccountPanel
            profile={profile}
            role={role}
            lang={lang}
            isAdmin={isAdmin}
            release={release}
            installPrompt={installPrompt}
            updateReady={updateReady}
            swRegistration={swRegistration}
            onToggleLang={toggleLang}
            onSwitchRole={handleSwitchRole}
            onClearInstallPrompt={() => setInstallPrompt(null)}
            onNotify={notify}
          />
        )}

        {activeTab === 'admin' && isAdmin && (
          <AdminPanel
            pricing={pricing}
            release={release}
            activeTheme={activeTheme}
            lang={lang}
            onNotify={notify}
          />
        )}
      </div>

      {/* Mobile bottom navigation */}
      <nav className="bottom-nav">
        {navItems.map((item) => {
          const Icon = item.icon;
          return (
            <button
              key={item.key}
              type="button"
              className={`nav-item ${activeTab === item.key ? 'active' : ''}`}
              onClick={() => {
                if (activeTab !== item.key) haptics.selection();
                setActiveTab(item.key);
              }}
            >
              <Icon size={20} />
              <span>{item.label}</span>
            </button>
          );
        })}
      </nav>

      {requiresProfileCompletion(profile, isAdmin) && (
        <CompleteProfileModal profile={profile} lang={lang} onNotify={notify} />
      )}

      {chatRide && (
        <ChatDrawer
          ride={chatRide}
          currentUid={firebaseUser.uid}
          currentName={profile.displayName}
          lang={lang}
          onClose={() => setChatRide(null)}
        />
      )}

      {toast && <div className="toast">{toast}</div>}
    </div>
  );
}
