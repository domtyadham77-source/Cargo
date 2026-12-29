import { useEffect, useRef, useState } from 'react';
import maplibregl from 'maplibre-gl';
import 'maplibre-gl/dist/maplibre-gl.css';
import {
  MAP_SCROLL_MAX_LAT,
  MAP_SCROLL_MAX_LNG,
  MAP_SCROLL_MIN_LAT,
  MAP_SCROLL_MIN_LNG,
  POLYGON,
  PRIMARY_HUB,
} from '../geo/serviceArea.ts';
import type { ActiveDriver, LatLng } from '../types/models.ts';

interface CargoMapProps {
  darkMode: boolean;
  pickup: LatLng | null;
  dropoff: LatLng | null;
  driverLocation?: LatLng | null;
  routePoints: LatLng[];
  nearbyDrivers: ActiveDriver[];
  isSearchingDrivers: boolean;
  focusTarget?: LatLng | null;
  onMapTap?: (latLng: LatLng) => void;
}

const DARK_STYLE = 'https://tiles.openfreemap.org/styles/dark';
const LIGHT_STYLE = 'https://tiles.openfreemap.org/styles/liberty';

function addOverlayLayers(map: maplibregl.Map, routePoints: LatLng[]) {
  const polygonCoords = [
    ...POLYGON.map((p) => [p.lng, p.lat] as [number, number]),
    [POLYGON[0].lng, POLYGON[0].lat] as [number, number],
  ];

  if (!map.getSource('cargo-geofence')) {
    map.addSource('cargo-geofence', {
      type: 'geojson',
      data: {
        type: 'Feature',
        properties: {},
        geometry: {
          type: 'Polygon',
          coordinates: [polygonCoords],
        },
      },
    });
    map.addLayer({
      id: 'cargo-geofence-fill',
      type: 'fill',
      source: 'cargo-geofence',
      paint: {
        'fill-color': '#ff5a1f',
        'fill-opacity': 0.04,
      },
    });
    map.addLayer({
      id: 'cargo-geofence-line',
      type: 'line',
      source: 'cargo-geofence',
      paint: {
        'line-color': '#ff5a1f',
        'line-width': 2,
        'line-dasharray': [2, 2],
        'line-opacity': 0.65,
      },
    });
  }

  const lineCoords = routePoints.map((p) => [p.lng, p.lat] as [number, number]);
  if (!map.getSource('cargo-route')) {
    map.addSource('cargo-route', {
      type: 'geojson',
      data: {
        type: 'Feature',
        properties: {},
        geometry: { type: 'LineString', coordinates: lineCoords },
      },
    });
    map.addLayer({
      id: 'cargo-route-line',
      type: 'line',
      source: 'cargo-route',
      layout: { 'line-cap': 'round', 'line-join': 'round' },
      paint: {
        'line-color': '#ff5a1f',
        'line-width': 5,
        'line-opacity': 0.92,
      },
    });
  } else {
    const src = map.getSource('cargo-route') as maplibregl.GeoJSONSource;
    src.setData({
      type: 'Feature',
      properties: {},
      geometry: { type: 'LineString', coordinates: lineCoords },
    });
  }
}

export function CargoMap({
  darkMode,
  pickup,
  dropoff,
  driverLocation,
  routePoints,
  nearbyDrivers,
  isSearchingDrivers,
  focusTarget,
  onMapTap,
}: CargoMapProps) {
  const containerRef = useRef<HTMLDivElement | null>(null);
  const mapRef = useRef<maplibregl.Map | null>(null);
  const pickupMarkerRef = useRef<maplibregl.Marker | null>(null);
  const dropoffMarkerRef = useRef<maplibregl.Marker | null>(null);
  const liveDriverMarkerRef = useRef<maplibregl.Marker | null>(null);
  const nearbyMarkersRef = useRef<Map<string, maplibregl.Marker>>(new Map());
  const onMapTapRef = useRef(onMapTap);
  const routeRef = useRef(routePoints);
  const [pulseScreenPos, setPulseScreenPos] = useState<{ x: number; y: number } | null>(null);
  const currentStyleRef = useRef(darkMode ? DARK_STYLE : LIGHT_STYLE);

  onMapTapRef.current = onMapTap;
  routeRef.current = routePoints;

  useEffect(() => {
    if (!containerRef.current || mapRef.current) return;
    const navConn = (navigator as Navigator & { connection?: { saveData?: boolean } }).connection;
    const isSaveData = Boolean(navConn?.saveData);
    const map = new maplibregl.Map({
      container: containerRef.current,
      style: currentStyleRef.current,
      center: [PRIMARY_HUB.lng, PRIMARY_HUB.lat],
      zoom: 12.6,
      maxBounds: [
        [MAP_SCROLL_MIN_LNG, MAP_SCROLL_MIN_LAT],
        [MAP_SCROLL_MAX_LNG, MAP_SCROLL_MAX_LAT],
      ],
      attributionControl: { compact: true },
      maxTileCacheSize: 120,
      refreshExpiredTiles: false,
      collectResourceTiming: false,
      fadeDuration: 0,
      pixelRatio: isSaveData ? 1 : Math.min(window.devicePixelRatio || 1, 2),
    });
    mapRef.current = map;

    map.on('style.load', () => {
      addOverlayLayers(map, routeRef.current);
    });

    map.on('click', (e) => {
      onMapTapRef.current?.({ lat: e.lngLat.lat, lng: e.lngLat.lng });
    });

    const resizeObs = new ResizeObserver(() => map.resize());
    resizeObs.observe(containerRef.current);

    return () => {
      resizeObs.disconnect();
      nearbyMarkersRef.current.forEach((m) => m.remove());
      nearbyMarkersRef.current.clear();
      pickupMarkerRef.current?.remove();
      dropoffMarkerRef.current?.remove();
      liveDriverMarkerRef.current?.remove();
      map.remove();
      mapRef.current = null;
    };
  }, []);

  // Switch dark/light basemap cleanly
  useEffect(() => {
    const map = mapRef.current;
    const desired = darkMode ? DARK_STYLE : LIGHT_STYLE;
    if (!map || currentStyleRef.current === desired) return;
    currentStyleRef.current = desired;
    map.setStyle(desired);
  }, [darkMode]);

  // Update route polyline
  useEffect(() => {
    const map = mapRef.current;
    if (!map || !map.isStyleLoaded()) return;
    addOverlayLayers(map, routePoints);
  }, [routePoints]);

  // Update pickup/dropoff/driver markers
  useEffect(() => {
    const map = mapRef.current;
    if (!map) return;

    if (pickup) {
      if (!pickupMarkerRef.current) {
        const el = document.createElement('div');
        el.className = 'cargo-marker-pin pickup';
        pickupMarkerRef.current = new maplibregl.Marker({ element: el })
          .setLngLat([pickup.lng, pickup.lat])
          .addTo(map);
      } else {
        pickupMarkerRef.current.setLngLat([pickup.lng, pickup.lat]);
      }
    } else if (pickupMarkerRef.current) {
      pickupMarkerRef.current.remove();
      pickupMarkerRef.current = null;
    }

    if (dropoff) {
      if (!dropoffMarkerRef.current) {
        const el = document.createElement('div');
        el.className = 'cargo-marker-pin dropoff';
        dropoffMarkerRef.current = new maplibregl.Marker({ element: el })
          .setLngLat([dropoff.lng, dropoff.lat])
          .addTo(map);
      } else {
        dropoffMarkerRef.current.setLngLat([dropoff.lng, dropoff.lat]);
      }
    } else if (dropoffMarkerRef.current) {
      dropoffMarkerRef.current.remove();
      dropoffMarkerRef.current = null;
    }

    if (driverLocation) {
      if (!liveDriverMarkerRef.current) {
        const el = document.createElement('div');
        el.className = 'cargo-marker-car';
        el.textContent = '▲';
        liveDriverMarkerRef.current = new maplibregl.Marker({ element: el })
          .setLngLat([driverLocation.lng, driverLocation.lat])
          .addTo(map);
      } else {
        liveDriverMarkerRef.current.setLngLat([driverLocation.lng, driverLocation.lat]);
      }
    } else if (liveDriverMarkerRef.current) {
      liveDriverMarkerRef.current.remove();
      liveDriverMarkerRef.current = null;
    }
  }, [pickup, dropoff, driverLocation]);

  // Update real nearby online drivers from Firestore
  useEffect(() => {
    const map = mapRef.current;
    if (!map) return;
    const markers = nearbyMarkersRef.current;
    const activeIds = new Set(nearbyDrivers.map((d) => d.driverId));

    markers.forEach((marker, id) => {
      if (!activeIds.has(id)) {
        marker.remove();
        markers.delete(id);
      }
    });

    for (const d of nearbyDrivers) {
      const existing = markers.get(d.driverId);
      if (existing) {
        existing.setLngLat([d.lng, d.lat]);
        const el = existing.getElement();
        el.style.transform = `rotate(${Math.round(d.bearing)}deg)`;
      } else {
        const el = document.createElement('div');
        el.className = 'cargo-marker-car';
        el.title = d.driverName;
        el.textContent = d.vehicleType === 'MOTORCYCLE' ? '•' : '▲';
        el.style.fontSize = '11px';
        el.style.transform = `rotate(${Math.round(d.bearing)}deg)`;
        const marker = new maplibregl.Marker({ element: el })
          .setLngLat([d.lng, d.lat])
          .addTo(map);
        markers.set(d.driverId, marker);
      }
    }
  }, [nearbyDrivers]);

  // Focus camera when target changes
  useEffect(() => {
    const map = mapRef.current;
    if (!map || !focusTarget) return;
    map.easeTo({
      center: [focusTarget.lng, focusTarget.lat],
      zoom: Math.max(map.getZoom(), 14),
      duration: 500,
    });
  }, [focusTarget]);

  // Anchor expanding search pulse rings on pickup screen coordinates
  useEffect(() => {
    const map = mapRef.current;
    if (!map || !isSearchingDrivers || !pickup) {
      setPulseScreenPos(null);
      return;
    }

    const update = () => {
      const pt = map.project([pickup.lng, pickup.lat]);
      setPulseScreenPos({ x: pt.x, y: pt.y });
    };
    update();
    map.on('move', update);
    map.on('zoom', update);
    map.on('resize', update);
    return () => {
      map.off('move', update);
      map.off('zoom', update);
      map.off('resize', update);
    };
  }, [isSearchingDrivers, pickup]);

  return (
    <div style={{ position: 'absolute', inset: 0 }}>
      <div ref={containerRef} className="map-container" />
      {isSearchingDrivers && pulseScreenPos && (
        <div className="search-pulse-layer" aria-hidden="true">
          <div
            className="search-pulse-anchor"
            style={{ left: pulseScreenPos.x, top: pulseScreenPos.y }}
          >
            <div className="search-ring" />
            <div className="search-ring r2" />
            <div className="search-ring r3" />
          </div>
        </div>
      )}
    </div>
  );
}
