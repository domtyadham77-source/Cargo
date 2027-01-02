# Cargo Passenger App — Design System

This document records the unified dark-mode visual design system applied across both the **Android app (Jetpack Compose)** and the **PWA (React + CSS)** with zero changes to business logic, API contracts, routes, or existing features.

## 1. Color Tokens

| Token | Hex / Value | Usage |
| :--- | :--- | :--- |
| `primary` | `#FF6B00` | Primary CTAs, active nav tabs, pickup pin, outgoing chat bubbles, ratings/stars, fare accents, geofence radar/hex overlays |
| `background` | `#121214` | Main app background, bottom navigation background, map backdrop |
| `surface` | `#1E1E24` | Cards, bottom sheets, input backgrounds, modals |
| `surfaceElevated` | `#2A2A32` | Elevated surfaces, incoming chat bubbles, secondary chips |
| `borderSubtle` | `rgba(255, 255, 255, 0.08)` (`0x14FFFFFF`) | Hairline card/input borders and dividers |
| `secondary` | `#2563EB` | Accept Offer buttons, main route polyline, destination pin, active links, incoming chat accent border, focused input outlines |
| `textPrimary` | `#FFFFFF` | Headings, primary copy, prices, text on primary/secondary CTAs |
| `textSecondary` | `#9CA3AF` | Subtitles, timestamps, placeholders, inactive icons |
| `success` | `#10B981` | Accepted/completed badges, approach route, verification checkmarks |

### Map Styling
- Basemap: MapLibre dark OpenFreeMap (`https://tiles.openfreemap.org/styles/dark`)
- Pickup marker & geofence/hex overlays: `#FF6B00`
- Dropoff marker & main route polyline: `#2563EB`
- Approach route: `#10B981`
- Alternative routes: `#9CA3AF`

## 2. Typography

- **Arabic (RTL):** `Cairo`
  - Android: bundled locally at `app/src/main/res/font/cairo.ttf` (`R.font.cairo`)
  - PWA: loaded via Google Fonts `<link>` in `pwa/index.html` and applied under `html[dir='rtl']`
- **English (LTR):** `Plus Jakarta Sans`
  - Android: bundled locally at `app/src/main/res/font/plus_jakarta_sans.ttf` (`R.font.plus_jakarta_sans`)
  - PWA: loaded via Google Fonts `<link>` in `pwa/index.html`

### Scale Hierarchy
| Role | Size |
| :--- | :--- |
| Display Bold | `32sp` / `32px` |
| Heading | `24sp` / `24px` |
| Subheading | `18sp` / `18px` |
| Body Regular | `14sp` / `14px` |
| Caption | `12sp` / `12px` |

## 3. Component Styling Rules

- **Primary CTA:** Solid `#FF6B00`, pure `#FFFFFF` text, rounded corners, minimum `48dp` / `48px` touch target.
- **Accept Offer CTA:** Solid Electric Blue `#2563EB` (`.btn-accept` on PWA; `AzureBlue` fill + white text in Android `RiderFlowSheet.kt`).
- **Cards & Sheets:** `#1E1E24` surface with `1px` `rgba(255,255,255,0.08)` border and rounded corners (`16dp`–`24dp`).
- **Inputs:** `#1E1E24` background, subtle border unfocused, `#2563EB` focused highlight.
- **Chat Bubbles:**
  - Outgoing (Passenger/Mine): `#FF6B00` background with `#FFFFFF` text.
  - Incoming (Peer): `#2A2A32` background, subtle border, and RTL-safe `3dp`/`3px` start accent strip in `#2563EB`.
- **Switch to Captain Mode Banner:** Charcoal-to-blue gradient card (`#1E1E24` → `#12203E`) with subtle blue border and vibrant `#FF6B00` CTA.
- **Offer Card:** Orange-tinted border with `#FF6B00` → `#2563EB` countdown drain bar, `#FFFFFF` offer price, `#FF6B00` star rating.
- **Directionality & Accessibility:** Full RTL/LTR mirroring (`borderInlineStart` / Compose `start`/`end`) and minimum `48dp` interactive targets preserved.

## 4. Screen & File Mapping

### Android
- Theme & tokens: `app/src/main/java/com/example/ui/theme/Color.kt`, `Type.kt`, `Theme.kt`, `app/src/main/res/values/colors.xml`
- Shared components: `app/src/main/java/com/example/ui/components/EmberComponents.kt`, `LiveOsmMap.kt`, `CaptainDocumentsSection.kt`
- Screens: `app/src/main/java/com/example/ui/screens/AuthScreen.kt`, `RiderFlowSheet.kt`, `ChatSheet.kt`

### PWA
- Theme & fonts: `pwa/index.html`, `pwa/src/styles/theme.css`
- Map & panels: `pwa/src/components/CargoMap.tsx`, `RiderPanel.tsx`, `ChatDrawer.tsx`, `TripsPanel.tsx`, `AuthScreen.tsx`, `AccountPanel.tsx`

## 5. Preserved Existing Features
All existing Cargo features, business logic, API calls, Firestore rules, event handlers, routes, and localization keys remain untouched—including:
- Round Trip (`مشوارك ذهاب وعودة`) and Auto-accept toggles
- Fare bidding and offer countdowns
- Seasonal themes and low-data optimizations
- Dual-role / Admin switching (`canSwitchDualAccounts(profile) || isAdmin`)
- Mostakbal City landmark & building directory (Arabic + English search)
