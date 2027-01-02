# Security Summary

Version bump: Android `versionCode = 22` (`versionName = "1.5"`), `AppReleaseConfig.latestVersionCode = 22L`, and PWA `PWA_VERSION_CODE = 22` (`DEFAULT_RELEASE_CONFIG.latestVersionCode = 22`).

## Scope Audited
- Backend rules: `firestore.rules` (verified against local Firestore Emulator via `firestore.test.js`)
- Cloud Functions: `functions/index.js`
- Android client: `app/src/main/AndroidManifest.xml`, `app/src/main/java/com/example/data/EmberRepository.kt`, `app/src/main/java/com/example/data/Models.kt`, `app/build.gradle.kts`
- PWA client: `pwa/src/config/firebase.ts`, `pwa/src/services/repository.ts`, `pwa/src/types/models.ts`
- Dependencies: `npm --prefix pwa audit --json` (0 vulnerabilities across 269 packages)

## Vulnerabilities Identified & Remediated
1. **High — Backend missing captain verification, ban, disabled, and subscription checks (`firestore.rules`)**
   - Previously, `EmberViewModel.checkCaptainEligibility` enforced `accountDisabled`, `bannedUntilMillis`, `verificationStatus == 'VERIFIED'`, and `enforceSubscription` only in the frontend. Any authenticated user calling Firestore directly could go online (`active_drivers`), post offers (`offers`), or claim open rides (`rides`).
   - **Fix:** Added `isNotBannedOrDisabled()`, `isActiveCaptainData()`, and `isVerifiedAndActiveCaptain()` in `firestore.rules` and enforced them on `active_drivers` create/go-online, `rides` create/claim, `offers` create/update, `messages` create, and `app_reviews` create.
2. **High — Owner self-inflation of `ratingAvg`, `ratingCount`, and `totalTrips` (`firestore.rules`)**
   - Owners could freely overwrite `ratingAvg`, `ratingCount`, and `totalTrips` on update and pre-seed inflated values on profile creation.
   - **Fix:** Enforced `ratingCount == 0` and `totalTrips == 0` on profile creation; removed `ratingAvg`/`ratingCount` from owner update allowlist; restricted owner `totalTrips` updates to strictly monotonic `+1`.
3. **High — Unbounded counterparty rating manipulation (`firestore.rules`)**
   - Any signed-in user could overwrite another user's `ratingAvg` to any number in `[0, 5]` while incrementing `ratingCount` by `1`.
   - **Fix:** Added mathematical bounds ensuring `ratingAvg` remains in `[1.0, 5.0]` and within a single `1..5` star step from the existing weighted average (`±0.02` rounding tolerance).
4. **High — Rider offer-acceptance forgery (`firestore.rules`)**
   - When transitioning `rides/{rideId}` from `OPEN` to `MATCHED` as the rider, rules did not verify that `acceptedOfferId` existed or matched `driverId` and `agreedFare`.
   - **Fix:** Added `isValidAcceptedOffer()` verifying the referenced offer exists, is `PENDING`, and matches both `driverId` and `offerPrice == agreedFare`. Also reordered rule evaluation to eliminate Firestore's 1000-expression evaluation limit warnings.
5. **Medium — Rating target spoofing & offline driver location exposure (`firestore.rules`)**
   - Participants on a completed ride could set `targetUserId` to a third party on `/rides/{rideId}/ratings/{raterId}`, and any signed-in user could `get` an offline driver's `active_drivers/{driverId}` coordinates.
   - **Fix:** Bound `targetUserId` strictly to the ride counterparty, and restricted `active_drivers` `get` to admin, owner, or `online == true`.
6. **Medium — Unbounded Firestore queries & Cloud Function fan-out (`EmberRepository.kt`, `functions/index.js`)**
   - Added `.limit(...)` caps to 18 Android repository queries (realtime listeners and one-shot fetches) and capped `onRideCreated` `active_drivers` fan-out at `limit(200)` plus `onAdminNotificationCreated` user scan at `limit(2000)`, clamping all notification string lengths.
7. **Medium — Android backup extraction (`AndroidManifest.xml`)**
   - Disabled `android:allowBackup` (`false`) to prevent backup extraction of local session/cached files.
8. **Low-Medium — Recovery code redemption timestamp (`firestore.rules`)**
   - Added a `±5 min` server-time bound on `usedAtMillis` during single-use redemption of `recovery_codes/{code}`.

## Remaining Recommendations (Require Firebase Console / Architecture Changes)
- **Enable & enforce Firebase App Check** (Play Integrity for Android, reCAPTCHA v3/Enterprise for PWA) to add hardware/browser attestation and abuse protection against bots.
- **Deploy updated `firestore.rules` and `functions/index.js`**, then configure **Firestore budget alerts** and **Blaze spending caps**.
- **Move aggregate rating updates & recovery code redemption to Cloud Functions** so clients never modify another user's `users/{uid}` document or query `recovery_codes/{code}` unauthenticated.
- **Migrate inline base64 `vehiclePhotoData` (~40 KB/doc)** to Firebase Storage URLs to reduce Firestore read bandwidth.
- **Move `driverWalletNumber` / `driverPhone` out of `PENDING` offers** if pre-accept payment display is not strictly required, reducing captain contact exposure.

## PoC Verification
- Executed `firebase emulators:exec --only firestore --project demo-no-project "node --test firestore.test.js"` with 19/19 tests passing, including the new regression suite covering:
  - Rejection of pre-seeded `ratingCount`/`totalTrips` on user creation
  - Rejection of owner self-inflation of `ratingAvg`, `ratingCount`, and `+100` `totalTrips` jumps
  - Rejection of counterparty rating drops outside the `[1..5]` star weighted step bound
  - Rejection of unverified, banned, and expired-subscription captains going online (`active_drivers`), posting offers (`offers`), or claiming rides
  - Rejection of offline driver `active_drivers` reads by non-owners
  - Rejection of banned users creating rides
  - Rejection of forged `acceptedOfferId` or `agreedFare` during rider offer acceptance
  - Rejection of `ratings` targeting a non-counterparty user
  - Rejection of spoofed historical `usedAtMillis` on `recovery_codes` redemption
- Verified Android compilation via `compile_applet` (succeeded).
- Verified `functions/index.js` syntax via `node --check`, PWA build via `npm --prefix pwa run build`, and PWA unit tests (6/6 passed).
- Verified PWA dependency audit via `npm --prefix pwa audit --json` (0 vulnerabilities).
