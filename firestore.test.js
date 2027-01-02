const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const RIDER_UID = "rider_alice";
const DRIVER_UID = "driver_bob";
const STRANGER_UID = "stranger_eve";
const [emulatorHost, emulatorPortStr] = (
  process.env.FIRESTORE_EMULATOR_HOST || "127.0.0.1:8085"
).split(":");
const emulatorPort = parseInt(emulatorPortStr, 10);

function pastDate(msAgo = 2000) {
  return new Date(Date.now() - msAgo);
}

async function seedVerifiedCaptain(uid = DRIVER_UID, overrides = {}) {
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    await ctx.firestore().collection("users").doc(uid).set({
      userId: uid,
      displayName: "Bob Driver",
      preferredRole: "DRIVER",
      verificationStatus: "VERIFIED",
      accountDisabled: false,
      bannedUntilMillis: 0,
      subscriptionExempt: true,
      subscriptionActiveUntilMillis: Date.now() + 30 * 24 * 60 * 60 * 1000,
      ratingAvg: 4.9,
      ratingCount: 10,
      totalTrips: 20,
      createdAt: pastDate(10000),
      updatedAt: pastDate(5000),
      ...overrides,
    });
  });
}

function baseRidePayload(riderId = RIDER_UID) {
  const ts = pastDate(5000);
  return {
    riderId,
    riderName: "Alice Rider",
    status: "OPEN",
    pickupName: "El-Mostakbal Center",
    pickupLat: 30.1656,
    pickupLng: 31.5511,
    pickupGeohash: "stq7tg",
    dropoffName: "El Shorouk Center",
    dropoffLat: 30.1445,
    dropoffLng: 31.6399,
    distanceKm: 9.8,
    etaMinutes: 18,
    suggestedFare: 45.0,
    riderOfferFare: 40.0,
    note: "Outside main gate",
    createdAt: ts,
    updatedAt: ts,
  };
}

function baseOfferPayload(rideId, riderId = RIDER_UID, driverId = DRIVER_UID) {
  const ts = pastDate(3000);
  return {
    rideId,
    riderId,
    driverId,
    driverName: "Bob Driver",
    vehicleSummary: "Black Toyota Camry",
    vehiclePlate: "EMB-408",
    driverRating: 4.9,
    offerPrice: 11.5,
    etaMinutes: 4,
    distanceToPickupKm: 1.2,
    status: "PENDING",
    createdAt: ts,
    updatedAt: ts,
  };
}

before(async () => {
  const rules = fs.readFileSync("./firestore.rules", "utf8");
  testEnv = await initializeTestEnvironment({
    projectId: PROJECT_ID,
    firestore: {
      rules,
      host: emulatorHost,
      port: emulatorPort,
    },
  });
});

after(async () => {
  if (testEnv) await testEnv.cleanup();
});

beforeEach(async () => {
  if (testEnv) await testEnv.clearFirestore();
});

test("Unauthenticated users cannot read or write any collection", async () => {
  const db = testEnv.unauthenticatedContext().firestore();
  await assertFails(db.collection("users").doc(RIDER_UID).get());
  await assertFails(db.collection("rides").where("status", "==", "OPEN").get());
  await assertFails(db.collection("rides").doc("ride_1").set(baseRidePayload()));
  await assertFails(db.collection("active_drivers").where("online", "==", true).get());
});

test("User profiles are strictly owner-isolated", async () => {
  const aliceDb = testEnv.authenticatedContext(RIDER_UID).firestore();
  const eveDb = testEnv.authenticatedContext(STRANGER_UID).firestore();
  const ts = pastDate(4000);

  await assertSucceeds(
    aliceDb.collection("users").doc(RIDER_UID).set({
      userId: RIDER_UID,
      displayName: "Alice Rider",
      mobileNumber: "+15551234567",
      preferredRole: "RIDER",
      hasRiderAccount: true,
      hasCaptainAccount: false,
      vehicleMakeModel: "Honda Civic",
      vehicleColor: "Charcoal",
      vehiclePlate: "7EMR91",
      ratingAvg: 5.0,
      ratingCount: 0,
      totalTrips: 0,
      createdAt: ts,
      updatedAt: ts,
    })
  );

  // Owner partial update succeeds (applying for linked Captain account)
  await assertSucceeds(
    aliceDb.collection("users").doc(RIDER_UID).update({
      preferredRole: "DRIVER",
      mobileNumber: "+15559876543",
      hasRiderAccount: true,
      hasCaptainAccount: true,
      verificationStatus: "PENDING_REVIEW",
      docsUploadedCount: 5,
      updatedAt: pastDate(1000),
    })
  );

  // Self-promoting to VERIFIED is rejected
  await assertFails(
    aliceDb.collection("users").doc(RIDER_UID).update({
      verificationStatus: "VERIFIED",
      updatedAt: pastDate(900),
    })
  );

  // Oversized mobile number rejected
  await assertFails(
    aliceDb.collection("users").doc(RIDER_UID).update({
      mobileNumber: "1234567890123456789012345",
      updatedAt: pastDate(800),
    })
  );

  // Stranger cannot read or update
  await assertFails(eveDb.collection("users").doc(RIDER_UID).get());
  await assertFails(
    eveDb.collection("users").doc(RIDER_UID).update({
      displayName: "Hacked",
      updatedAt: pastDate(500),
    })
  );

  // Reject ghost field / @DocumentId field in payload
  await assertFails(
    aliceDb.collection("users").doc("extra_id_test").set({
      id: "extra_id_test",
      userId: "extra_id_test",
      displayName: "Bad",
      preferredRole: "RIDER",
      ratingAvg: 5.0,
      ratingCount: 0,
      totalTrips: 0,
      createdAt: ts,
      updatedAt: ts,
    })
  );
});

test("Active driver beacons follow geohash query alignment and ownership", async () => {
  const bobDb = testEnv.authenticatedContext(DRIVER_UID).firestore();
  const aliceDb = testEnv.authenticatedContext(RIDER_UID).firestore();
  const eveDb = testEnv.authenticatedContext(STRANGER_UID).firestore();
  await seedVerifiedCaptain(DRIVER_UID);

  await assertSucceeds(
    bobDb.collection("active_drivers").doc(DRIVER_UID).set({
      driverId: DRIVER_UID,
      online: true,
      geohash6: "stq7tg",
      lat: 30.1656,
      lng: 31.5511,
      bearing: 90,
      driverName: "Bob Driver",
      vehicleSummary: "Black Camry",
      ratingAvg: 4.9,
      updatedAt: pastDate(1000),
    })
  );

  // Aligned geohash query succeeds
  await assertSucceeds(
    aliceDb
      .collection("active_drivers")
      .where("online", "==", true)
      .where("geohash6", "in", ["stq7tg", "stq7tu"])
      .get()
  );

  // Unfiltered query denied
  await assertFails(aliceDb.collection("active_drivers").get());

  // Stranger cannot mutate Bob's beacon
  await assertFails(
    eveDb.collection("active_drivers").doc(DRIVER_UID).update({
      online: false,
      updatedAt: pastDate(500),
    })
  );
});

test("Full ride lifecycle: OPEN -> OFFER -> MATCHED -> ARRIVED -> IN_PROGRESS -> COMPLETED -> RATE + CHAT", async () => {
  const aliceDb = testEnv.authenticatedContext(RIDER_UID).firestore();
  const bobDb = testEnv.authenticatedContext(DRIVER_UID).firestore();
  const eveDb = testEnv.authenticatedContext(STRANGER_UID).firestore();
  await seedVerifiedCaptain(DRIVER_UID);

  // 1. Rider creates OPEN ride
  await assertSucceeds(aliceDb.collection("rides").doc("ride_1").set(baseRidePayload()));

  // Unfiltered ride list denied
  await assertFails(bobDb.collection("rides").get());

  // Driver radar geohash query succeeds
  await assertSucceeds(
    bobDb
      .collection("rides")
      .where("status", "==", "OPEN")
      .where("pickupGeohash", "in", ["stq7tg", "stq7tu"])
      .get()
  );

  // Rider bumps fare while OPEN
  await assertSucceeds(
    aliceDb.collection("rides").doc("ride_1").update({
      riderOfferFare: 11.0,
      updatedAt: pastDate(1500),
    })
  );

  // 2. Driver posts offer (verified against parent ride)
  await assertSucceeds(
    bobDb.collection("rides").doc("ride_1").collection("offers").doc("offer_bob").set(
      baseOfferPayload("ride_1")
    )
  );

  // Spoofed riderId on offer rejected
  await assertFails(
    bobDb.collection("rides").doc("ride_1").collection("offers").doc("offer_spoof").set(
      baseOfferPayload("ride_1", STRANGER_UID, DRIVER_UID)
    )
  );

  // Stranger cannot read Bob's offer
  await assertFails(
    eveDb.collection("rides").doc("ride_1").collection("offers").doc("offer_bob").get()
  );

  // Rider queries offers scoped by riderId
  await assertSucceeds(
    aliceDb
      .collection("rides")
      .doc("ride_1")
      .collection("offers")
      .where("riderId", "==", RIDER_UID)
      .get()
  );

  // 3. Rider accepts offer atomically
  await assertSucceeds(
    aliceDb.collection("rides").doc("ride_1").update({
      status: "MATCHED",
      driverId: DRIVER_UID,
      driverName: "Bob Driver",
      vehicleSummary: "Black Toyota Camry",
      vehiclePlate: "EMB-408",
      acceptedOfferId: "offer_bob",
      agreedFare: 11.5,
      driverLat: 30.1656,
      driverLng: 31.5511,
      driverBearing: 45,
      updatedAt: pastDate(1200),
    })
  );

  await assertSucceeds(
    aliceDb.collection("rides").doc("ride_1").collection("offers").doc("offer_bob").update({
      status: "ACCEPTED",
      updatedAt: pastDate(1200),
    })
  );

  // Stranger can no longer read matched ride
  await assertFails(eveDb.collection("rides").doc("ride_1").get());

  // 4. Matched chat works for Rider & Driver, blocked for Stranger
  await assertSucceeds(
    aliceDb.collection("rides").doc("ride_1").collection("messages").doc("msg_1").set({
      rideId: "ride_1",
      riderId: RIDER_UID,
      driverId: DRIVER_UID,
      senderId: RIDER_UID,
      senderName: "Alice Rider",
      text: "I am by the south entrance!",
      createdAt: pastDate(1100),
    })
  );

  await assertSucceeds(
    bobDb.collection("rides").doc("ride_1").collection("messages").doc("msg_2").set({
      rideId: "ride_1",
      riderId: RIDER_UID,
      driverId: DRIVER_UID,
      senderId: DRIVER_UID,
      senderName: "Bob Driver",
      text: "On my way, black Camry.",
      createdAt: pastDate(1000),
    })
  );

  await assertFails(
    eveDb.collection("rides").doc("ride_1").collection("messages").doc("msg_evil").set({
      rideId: "ride_1",
      riderId: RIDER_UID,
      driverId: DRIVER_UID,
      senderId: STRANGER_UID,
      senderName: "Eve",
      text: "Intruder!",
      createdAt: pastDate(900),
    })
  );

  await assertFails(
    eveDb
      .collection("rides")
      .doc("ride_1")
      .collection("messages")
      .where("riderId", "==", RIDER_UID)
      .get()
  );

  // Chat messages are immutable
  await assertFails(
    aliceDb.collection("rides").doc("ride_1").collection("messages").doc("msg_1").update({
      text: "Edited",
    })
  );

  // 5. Driver cannot skip states (MATCHED -> COMPLETED denied)
  await assertFails(
    bobDb.collection("rides").doc("ride_1").update({
      status: "COMPLETED",
      updatedAt: pastDate(900),
    })
  );

  // Valid sequential driver progression + GPS update
  await assertSucceeds(
    bobDb.collection("rides").doc("ride_1").update({
      status: "ARRIVED",
      driverLat: 30.1655,
      driverLng: 31.5512,
      driverBearing: 120,
      updatedAt: pastDate(800),
    })
  );

  await assertSucceeds(
    bobDb.collection("rides").doc("ride_1").update({
      status: "IN_PROGRESS",
      driverLat: 30.1552,
      driverLng: 31.6310,
      updatedAt: pastDate(700),
    })
  );

  await assertSucceeds(
    bobDb.collection("rides").doc("ride_1").update({
      status: "COMPLETED",
      driverLat: 30.1445,
      driverLng: 31.6399,
      updatedAt: pastDate(600),
    })
  );

  // 6. Rider submits one-time rating after COMPLETED
  await assertSucceeds(
    aliceDb.collection("rides").doc("ride_1").update({
      riderRatingGiven: 5,
      updatedAt: pastDate(500),
    })
  );

  // Terminal state lock: second rating or status rewrite rejected
  await assertFails(
    aliceDb.collection("rides").doc("ride_1").update({
      riderRatingGiven: 2,
      updatedAt: pastDate(400),
    })
  );
  await assertFails(
    bobDb.collection("rides").doc("ride_1").update({
      status: "OPEN",
      updatedAt: pastDate(400),
    })
  );
});

test("Tampered future timestamp and immutable field edits are rejected", async () => {
  const aliceDb = testEnv.authenticatedContext(RIDER_UID).firestore();
  const payload = baseRidePayload();
  payload.createdAt = new Date(Date.now() + 60000);
  await assertFails(aliceDb.collection("rides").doc("ride_future").set(payload));
});

test("Admin can manage live pricing and approve/reject Captains while regular users cannot", async () => {
  const adminDb = testEnv.authenticatedContext("admin_uid", {
    email: "domtyadham77@gmail.com",
    email_verified: true,
  }).firestore();
  const riderDb = testEnv.authenticatedContext(RIDER_UID, {
    email: "rider@example.com",
    email_verified: true,
  }).firestore();

  const pricing = {
    baseFare: 5.0,
    perKmRate: 2.5,
    perMinRate: 0.5,
    minFare: 10.0,
    surgeMultiplier: 1.2,
    currencyLabel: "EGP",
    updatedAt: pastDate(5),
  };

  // Non-admin cannot write pricing
  await assertFails(riderDb.collection("config").doc("pricing").set(pricing));

  // Admin can write pricing and signed-in users can read it
  await assertSucceeds(adminDb.collection("config").doc("pricing").set(pricing));
  await assertSucceeds(riderDb.collection("config").doc("pricing").get());

  // Seed Captain profile with PENDING_REVIEW
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    await ctx.firestore().collection("users").doc(DRIVER_UID).set({
      userId: DRIVER_UID,
      displayName: "Captain Omar",
      preferredRole: "DRIVER",
      ratingAvg: 4.9,
      ratingCount: 10,
      totalTrips: 20,
      verificationStatus: "PENDING_REVIEW",
      docsUploadedCount: 5,
      createdAt: pastDate(100),
      updatedAt: pastDate(50),
    });
  });

  // Non-admin cannot list all users or approve a Captain
  await assertFails(riderDb.collection("users").get());
  await assertFails(
    riderDb.collection("users").doc(DRIVER_UID).update({
      verificationStatus: "VERIFIED",
      updatedAt: pastDate(2),
    })
  );

  // Admin can list users, approve Captain, and read all rides
  await assertSucceeds(adminDb.collection("users").get());
  await assertSucceeds(
    adminDb.collection("users").doc(DRIVER_UID).update({
      verificationStatus: "VERIFIED",
      updatedAt: pastDate(2),
    })
  );
  await assertSucceeds(adminDb.collection("rides").get());
});

test("First captain atomic accept prevents double-assignment; riderIsComing and anonymous ratings stay private", async () => {
  const adminDb = testEnv.authenticatedContext("admin_uid", {
    email: "domtyadham77@gmail.com",
    email_verified: true,
  }).firestore();
  const aliceDb = testEnv.authenticatedContext(RIDER_UID).firestore();
  const bobDb = testEnv.authenticatedContext(DRIVER_UID).firestore();
  const eveDb = testEnv.authenticatedContext(STRANGER_UID).firestore();
  await seedVerifiedCaptain(DRIVER_UID);
  await seedVerifiedCaptain(STRANGER_UID);

  const ride = { ...baseRidePayload(), vehicleType: "MOTORCYCLE" };
  await assertSucceeds(aliceDb.collection("rides").doc("ride_atomic").set(ride));

  // First captain accepts atomically at rider's offer fare
  await assertSucceeds(
    bobDb.collection("rides").doc("ride_atomic").update({
      status: "MATCHED",
      driverId: DRIVER_UID,
      driverName: "Bob Moto Captain",
      vehicleSummary: "Red Honda",
      vehiclePlate: "MTO-77",
      agreedFare: ride.riderOfferFare,
      driverLat: 30.1656,
      driverLng: 31.5511,
      driverBearing: 45,
      updatedAt: pastDate(900),
    })
  );

  // Second captain CANNOT steal the already-MATCHED ride
  await assertFails(
    eveDb.collection("rides").doc("ride_atomic").update({
      status: "MATCHED",
      driverId: STRANGER_UID,
      driverName: "Eve Stealer",
      vehicleSummary: "Blue Car",
      vehiclePlate: "STEAL-1",
      agreedFare: ride.riderOfferFare,
      driverLat: 30.1656,
      driverLng: 31.5511,
      driverBearing: 45,
      updatedAt: pastDate(800),
    })
  );

  // Captain marks ARRIVED, Rider taps "I'm Coming"
  await assertSucceeds(
    bobDb.collection("rides").doc("ride_atomic").update({ status: "ARRIVED", updatedAt: pastDate(700) })
  );
  await assertSucceeds(
    aliceDb.collection("rides").doc("ride_atomic").update({ riderIsComing: true, updatedAt: pastDate(600) })
  );
  await assertSucceeds(
    bobDb.collection("rides").doc("ride_atomic").update({ status: "IN_PROGRESS", updatedAt: pastDate(500) })
  );
  await assertSucceeds(
    bobDb.collection("rides").doc("ride_atomic").update({ status: "COMPLETED", updatedAt: pastDate(400) })
  );

  // Anonymous mutual rating: write-once by participant, unreadable by counterparty, readable by Admin
  await assertSucceeds(
    aliceDb.collection("rides").doc("ride_atomic").collection("ratings").doc(RIDER_UID).set({
      rideId: "ride_atomic",
      raterId: RIDER_UID,
      targetUserId: DRIVER_UID,
      stars: 5,
      createdAt: pastDate(300),
    })
  );
  await assertFails(
    bobDb.collection("rides").doc("ride_atomic").collection("ratings").doc(RIDER_UID).get()
  );
  await assertSucceeds(
    adminDb.collection("rides").doc("ride_atomic").collection("ratings").doc(RIDER_UID).get()
  );
  await assertSucceeds(
    aliceDb.collection("rides").doc("ride_atomic").update({ riderRated: true, updatedAt: pastDate(200) })
  );
});

test("App reviews, admin notifications, motorcycle pricing, and bans/subscriptions are enforced", async () => {
  const adminDb = testEnv.authenticatedContext("admin_uid", {
    email: "domtyadham77@gmail.com",
    email_verified: true,
  }).firestore();
  const aliceDb = testEnv.authenticatedContext(RIDER_UID).firestore();
  const bobDb = testEnv.authenticatedContext(DRIVER_UID).firestore();

  // Admin writes car + moto + monthly subscription pricing
  await assertSucceeds(
    adminDb.collection("config").doc("pricing").set({
      baseFare: 15,
      perKmRate: 7,
      perMinRate: 1,
      minFare: 25,
      surgeMultiplier: 1.0,
      currencyLabel: "EGP",
      motoBaseFare: 8,
      motoPerKmRate: 3.5,
      motoPerMinRate: 0.5,
      motoMinFare: 15,
      monthlySubscriptionFee: 100,
      enforceSubscription: true,
      updatedAt: pastDate(100),
    })
  );

  // Rider creates a 5-trip app review; Bob cannot read Alice's review, Admin can
  await assertSucceeds(
    aliceDb.collection("app_reviews").doc("rev_1").set({
      userId: RIDER_UID,
      userName: "Alice",
      userRole: "RIDER",
      stars: 5,
      comment: "Great fast rides!",
      ratedOnPlay: true,
      createdAt: pastDate(50),
    })
  );
  await assertFails(bobDb.collection("app_reviews").doc("rev_1").get());
  await assertSucceeds(adminDb.collection("app_reviews").get());

  // Non-admin cannot broadcast notifications; Admin can send broadcast & direct notifications
  await assertFails(
    aliceDb.collection("admin_notifications").doc("n_bad").set({
      targetUserId: "ALL",
      title: "Fake",
      body: "Spam",
      createdAt: pastDate(40),
    })
  );
  await assertSucceeds(
    adminDb.collection("admin_notifications").doc("n_all").set({
      targetUserId: "ALL",
      targetName: "Everyone",
      title: "Welcome",
      body: "Cargo update is live!",
      createdAt: pastDate(40),
    })
  );
  await assertSucceeds(
    adminDb.collection("admin_notifications").doc("n_bob").set({
      targetUserId: DRIVER_UID,
      targetName: "Bob",
      title: "Verified",
      body: "Your captain account is active",
      createdAt: pastDate(30),
    })
  );
  await assertSucceeds(
    bobDb.collection("admin_notifications").where("targetUserId", "in", ["ALL", DRIVER_UID]).get()
  );
  await assertFails(aliceDb.collection("admin_notifications").doc("n_bob").get());

  // User cannot unban or grant themselves a subscription; Admin can ban, grant sub, and delete profile
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    await ctx.firestore().collection("users").doc(DRIVER_UID).set({
      userId: DRIVER_UID,
      displayName: "Bob",
      preferredRole: "DRIVER",
      vehicleType: "MOTORCYCLE",
      ratingAvg: 5.0,
      ratingCount: 0,
      totalTrips: 0,
      verificationStatus: "VERIFIED",
      bannedUntilMillis: 0,
      accountDisabled: false,
      subscriptionActiveUntilMillis: 0,
      createdAt: pastDate(200),
      updatedAt: pastDate(100),
    });
  });
  await assertFails(
    bobDb.collection("users").doc(DRIVER_UID).update({
      subscriptionActiveUntilMillis: Date.now() + 999999999,
      updatedAt: pastDate(10),
    })
  );
  await assertSucceeds(
    adminDb.collection("users").doc(DRIVER_UID).update({
      bannedUntilMillis: Date.now() + 7 * 24 * 3600 * 1000,
      banReason: "Policy warning",
      updatedAt: pastDate(10),
    })
  );
  await assertSucceeds(
    adminDb.collection("users").doc(DRIVER_UID).update({
      subscriptionActiveUntilMillis: Date.now() + 30 * 24 * 3600 * 1000,
      updatedAt: pastDate(5),
    })
  );
  await assertSucceeds(adminDb.collection("users").doc(DRIVER_UID).delete());
});

test("Pricing maxFare/motoMaxFare and 15-character single-use recovery codes are enforced", async () => {
  const adminDb = testEnv.authenticatedContext("admin_uid", {
    email: "domtyadham77@gmail.com",
    email_verified: true,
  }).firestore();
  const aliceDb = testEnv.authenticatedContext(RIDER_UID).firestore();
  const anonDb = testEnv.unauthenticatedContext().firestore();

  // Admin can save Car (25-60), El-Mostakbal (25-50), and Motorcycle (15-40) fare bounds with subscription enforced
  await assertSucceeds(
    adminDb.collection("config").doc("pricing").set({
      baseFare: 15,
      perKmRate: 7,
      perMinRate: 1,
      minFare: 25,
      maxFare: 60,
      mostakbalMinFare: 25,
      mostakbalMaxFare: 50,
      surgeMultiplier: 1.0,
      currencyLabel: "EGP",
      motoBaseFare: 8,
      motoPerKmRate: 3.5,
      motoPerMinRate: 0.5,
      motoMinFare: 15,
      motoMaxFare: 40,
      monthlySubscriptionFee: 100,
      enforceSubscription: true,
      updatedAt: pastDate(100),
    })
  );

  // Admin cannot save inverted El-Mostakbal min/max bounds (max < min)
  await assertFails(
    adminDb.collection("config").doc("pricing").set({
      baseFare: 15,
      perKmRate: 7,
      perMinRate: 1,
      minFare: 25,
      maxFare: 60,
      mostakbalMinFare: 55,
      mostakbalMaxFare: 40,
      surgeMultiplier: 1.0,
      currencyLabel: "EGP",
      updatedAt: pastDate(90),
    })
  );

  // Non-admin cannot modify pricing config
  await assertFails(
    aliceDb.collection("config").doc("pricing").update({
      mostakbalMinFare: 10,
      mostakbalMaxFare: 20,
      updatedAt: pastDate(80),
    })
  );

  const code = "AB23CD45EF67GH8";
  const expiresAt = Date.now() + 30 * 60 * 1000;

  // Non-admin cannot create or list recovery codes
  await assertFails(
    aliceDb.collection("recovery_codes").doc(code).set({
      code,
      targetContact: "01012345678",
      expiresAtMillis: expiresAt,
      used: false,
      usedAtMillis: 0,
      createdAt: pastDate(50),
    })
  );
  await assertFails(aliceDb.collection("recovery_codes").get());
  await assertFails(anonDb.collection("recovery_codes").get());

  // Admin creates a 15-character recovery code and lists it
  await assertSucceeds(
    adminDb.collection("recovery_codes").doc(code).set({
      code,
      targetContact: "01012345678",
      targetUserId: DRIVER_UID,
      expiresAtMillis: expiresAt,
      used: false,
      usedAtMillis: 0,
      createdAt: pastDate(50),
    })
  );
  await assertSucceeds(adminDb.collection("recovery_codes").get());

  // Exact 15-char code get allowed; redemption flips used=false -> true once
  await assertSucceeds(anonDb.collection("recovery_codes").doc(code).get());
  await assertSucceeds(
    anonDb.collection("recovery_codes").doc(code).update({
      used: true,
      usedAtMillis: Date.now(),
    })
  );

  // Second redemption is denied
  await assertFails(
    anonDb.collection("recovery_codes").doc(code).update({
      used: true,
      usedAtMillis: Date.now(),
    })
  );

  // Expired code redemption is denied
  const expCode = "ZX98CV76BN54ML3";
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    await ctx.firestore().collection("recovery_codes").doc(expCode).set({
      code: expCode,
      targetContact: "01099999999",
      expiresAtMillis: Date.now() - 1000,
      used: false,
      usedAtMillis: 0,
      createdAt: pastDate(5000),
    });
  });
  await assertFails(
    anonDb.collection("recovery_codes").doc(expCode).update({
      used: true,
      usedAtMillis: Date.now(),
    })
  );

  // Admin can revoke/delete codes
  await assertSucceeds(adminDb.collection("recovery_codes").doc(code).delete());
});

test("Rides outside El-Mostakbal, El Shorouk, Obour, and Madinaty service area are blocked", async () => {
  const aliceDb = testEnv.authenticatedContext(RIDER_UID).firestore();

  // Pickup outside zone (Downtown Cairo)
  const badPickup = {
    ...baseRidePayload(),
    pickupName: "Tahrir Square",
    pickupLat: 30.0444,
    pickupLng: 31.2357,
    pickupGeohash: "stq4yv",
  };
  await assertFails(aliceDb.collection("rides").doc("ride_bad_pickup").set(badPickup));

  // Drop-off outside zone (Fifth Settlement)
  const badDropoff = {
    ...baseRidePayload(),
    dropoffName: "Fifth Settlement",
    dropoffLat: 30.0258,
    dropoffLng: 31.4748,
  };
  await assertFails(aliceDb.collection("rides").doc("ride_bad_dropoff").set(badDropoff));

  // Valid ride inside El-Mostakbal -> Obour succeeds
  const validRide = {
    ...baseRidePayload(),
    dropoffName: "Obour Center",
    dropoffLat: 30.2283,
    dropoffLng: 31.4750,
  };
  await assertSucceeds(aliceDb.collection("rides").doc("ride_in_zone").set(validRide));

  // Valid ride inside Madinaty succeeds
  const madinatyRide = {
    ...baseRidePayload(),
    pickupName: "Open Air Mall Madinaty",
    pickupLat: 30.10778,
    pickupLng: 31.62718,
    dropoffName: "Madinaty Gate 1",
    dropoffLat: 30.08990,
    dropoffLng: 31.61910,
  };
  await assertSucceeds(aliceDb.collection("rides").doc("ride_madinaty").set(madinatyRide));
});

test("Wallet/vehicle photo, paymentMethod, offer timer & re-bid, and cancel reasons work securely", async () => {
  const riderDb = testEnv.authenticatedContext(RIDER_UID).firestore();
  const driverDb = testEnv.authenticatedContext(DRIVER_UID).firestore();

  // Captain profile with walletNumber & vehiclePhotoData succeeds
  await assertSucceeds(
    driverDb.collection("users").doc(DRIVER_UID).set({
      userId: DRIVER_UID,
      displayName: "Captain Karim",
      preferredRole: "DRIVER",
      vehicleType: "CAR",
      vehicleMakeModel: "Nissan Sunny",
      vehicleColor: "Silver",
      vehiclePlate: "ABC 1234",
      walletNumber: "01012345678",
      vehiclePhotoData: "data:image/jpeg;base64,/9j/4AAQ",
      ratingAvg: 5.0,
      ratingCount: 0,
      totalTrips: 0,
      cancellationCount: 0,
      verificationStatus: "PENDING_REVIEW",
      docsUploadedCount: 5,
      hasRiderAccount: false,
      hasCaptainAccount: true,
      bannedUntilMillis: 0,
      accountDisabled: false,
      subscriptionActiveUntilMillis: 0,
      createdAt: pastDate(200),
      updatedAt: pastDate(100),
    })
  );

  // Admin verifies Captain Karim and grants active subscription so backend allows bidding
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    await ctx.firestore().collection("users").doc(DRIVER_UID).update({
      verificationStatus: "VERIFIED",
      subscriptionActiveUntilMillis: Date.now() + 30 * 24 * 60 * 60 * 1000,
    });
  });

  // Ride with INSTAPAY paymentMethod succeeds
  const rideId = "ride_new_features";
  await assertSucceeds(
    riderDb.collection("rides").doc(rideId).set({
      ...baseRidePayload(),
      paymentMethod: "INSTAPAY",
    })
  );

  // Driver submits offer with full details & 30s expiry
  const offerRef = driverDb.collection("rides").doc(rideId).collection("offers").doc(DRIVER_UID);
  const expiresAt = Date.now() + 30000;
  await assertSucceeds(
    offerRef.set({
      rideId,
      riderId: RIDER_UID,
      driverId: DRIVER_UID,
      driverName: "Captain Karim",
      driverPhone: "01012345678",
      driverWalletNumber: "01012345678",
      vehicleType: "CAR",
      vehicleSummary: "Silver Nissan Sunny",
      vehicleColor: "Silver",
      vehiclePlate: "ABC 1234",
      vehiclePhotoData: "data:image/jpeg;base64,/9j/4AAQ",
      driverRating: 4.8,
      driverRatingCount: 10,
      driverTripsCount: 25,
      offerPrice: 65,
      etaMinutes: 6,
      distanceToPickupKm: 1.8,
      expiresAtMillis: expiresAt,
      status: "PENDING",
      createdAt: pastDate(100),
      updatedAt: pastDate(100),
    })
  );

  // Rider declines offer
  await assertSucceeds(
    riderDb.collection("rides").doc(rideId).collection("offers").doc(DRIVER_UID).update({
      status: "DECLINED",
      updatedAt: pastDate(50),
    })
  );

  // Captain can re-send a fresh offer after decline while ride is OPEN
  await assertSucceeds(
    offerRef.update({
      offerPrice: 55,
      expiresAtMillis: Date.now() + 30000,
      status: "PENDING",
      updatedAt: pastDate(10),
    })
  );

  // Rider cancels ride with account name & reason
  await assertSucceeds(
    riderDb.collection("rides").doc(rideId).update({
      status: "CANCELLED",
      cancelReason: "Changed my mind",
      cancelledByName: "Alice Rider",
      cancelledByRole: "RIDER",
      cancelledById: RIDER_UID,
      updatedAt: pastDate(5),
    })
  );

  // Captain increments own cancellationCount monotonically (+1)
  await assertSucceeds(
    driverDb.collection("users").doc(DRIVER_UID).update({
      cancellationCount: 1,
      updatedAt: pastDate(5),
    })
  );

  // Spoofing another user's cancelledById is denied
  const rideId2 = "ride_cancel_spoof";
  await assertSucceeds(riderDb.collection("rides").doc(rideId2).set(baseRidePayload()));
  await assertFails(
    riderDb.collection("rides").doc(rideId2).update({
      status: "CANCELLED",
      cancelReason: "Spoof",
      cancelledByName: "Someone",
      cancelledByRole: "RIDER",
      cancelledById: DRIVER_UID,
      updatedAt: pastDate(5),
    })
  );
});

test("Password reset requests enforce user isolation and Admin-only fulfillment", async () => {
  const riderDb = testEnv.authenticatedContext(RIDER_UID).firestore();
  const strangerDb = testEnv.authenticatedContext(STRANGER_UID).firestore();
  const adminDb = testEnv.authenticatedContext("admin_uid", {
    email: "domtyadham77@gmail.com",
    email_verified: true,
  }).firestore();

  const reqRef = riderDb.collection("password_reset_requests").doc("req_rider_1");
  await assertSucceeds(
    reqRef.set({
      userId: RIDER_UID,
      userName: "Alice Rider",
      contact: "01011112222",
      status: "PENDING",
      createdAt: pastDate(100),
    })
  );

  // Spoofed userId or pre-fulfilled status denied
  await assertFails(
    riderDb.collection("password_reset_requests").doc("req_spoof").set({
      userId: DRIVER_UID,
      userName: "Spoofer",
      contact: "01011112222",
      status: "PENDING",
      createdAt: pastDate(100),
    })
  );
  await assertFails(
    riderDb.collection("password_reset_requests").doc("req_fulfilled").set({
      userId: RIDER_UID,
      userName: "Alice Rider",
      contact: "01011112222",
      status: "FULFILLED",
      createdAt: pastDate(100),
    })
  );

  // Owner reads own, stranger cannot read or list
  await assertSucceeds(reqRef.get());
  await assertFails(strangerDb.collection("password_reset_requests").doc("req_rider_1").get());
  await assertFails(strangerDb.collection("password_reset_requests").get());

  // Non-admin cannot fulfill own request
  await assertFails(reqRef.update({ status: "FULFILLED" }));

  // Admin can list and mark fulfilled
  await assertSucceeds(adminDb.collection("password_reset_requests").get());
  await assertSucceeds(
    adminDb.collection("password_reset_requests").doc("req_rider_1").update({ status: "FULFILLED" })
  );
});

test("Seen direct notifications auto-delete safely, broadcasts stay protected, and old trips can be hidden from history", async () => {
  const adminDb = testEnv.authenticatedContext("admin_uid", {
    email: "domtyadham77@gmail.com",
    email_verified: true,
  }).firestore();
  const riderDb = testEnv.authenticatedContext(RIDER_UID).firestore();
  const driverDb = testEnv.authenticatedContext(DRIVER_UID).firestore();
  const strangerDb = testEnv.authenticatedContext(STRANGER_UID).firestore();

  // Seed direct & broadcast admin notifications
  await assertSucceeds(
    adminDb.collection("admin_notifications").doc("n_direct_bob").set({
      targetUserId: DRIVER_UID,
      targetName: "Bob",
      title: "Direct Notice",
      body: "Account approved!",
      createdAt: pastDate(50),
    })
  );
  await assertSucceeds(
    adminDb.collection("admin_notifications").doc("n_broadcast").set({
      targetUserId: "ALL",
      targetName: "Everyone",
      title: "City Promo",
      body: "Weekend rates live!",
      createdAt: pastDate(40),
    })
  );

  // Stranger cannot delete Bob's direct notification; recipient CANNOT delete ALL broadcast; Bob CAN delete his direct notification once seen
  await assertFails(strangerDb.collection("admin_notifications").doc("n_direct_bob").delete());
  await assertFails(driverDb.collection("admin_notifications").doc("n_broadcast").delete());
  await assertSucceeds(driverDb.collection("admin_notifications").doc("n_direct_bob").delete());

  // User saves seenNotificationIds onto own profile for broadcasts
  await assertSucceeds(
    riderDb.collection("users").doc(RIDER_UID).set({
      userId: RIDER_UID,
      displayName: "Alice",
      preferredRole: "RIDER",
      ratingAvg: 5.0,
      ratingCount: 0,
      totalTrips: 0,
      createdAt: pastDate(100),
      updatedAt: pastDate(100),
    })
  );
  await assertSucceeds(
    riderDb.collection("users").doc(RIDER_UID).update({
      seenNotificationIds: ["n_broadcast"],
      updatedAt: pastDate(10),
    })
  );

  // Admin can still delete broadcasts
  await assertSucceeds(adminDb.collection("admin_notifications").doc("n_broadcast").delete());

  // Completed ride can be hidden from history by rider and driver independently, OPEN ride cannot
  await assertSucceeds(riderDb.collection("rides").doc("ride_open_no_hide").set(baseRidePayload()));
  await assertFails(
    riderDb.collection("rides").doc("ride_open_no_hide").update({
      hiddenByRider: true,
      updatedAt: pastDate(5),
    })
  );

  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    await ctx.firestore().collection("rides").doc("ride_done_hide").set({
      ...baseRidePayload(),
      status: "COMPLETED",
      driverId: DRIVER_UID,
      driverName: "Bob",
      agreedFare: 40.0,
    });
  });

  await assertFails(
    strangerDb.collection("rides").doc("ride_done_hide").update({
      hiddenByRider: true,
      updatedAt: pastDate(5),
    })
  );
  await assertSucceeds(
    riderDb.collection("rides").doc("ride_done_hide").update({
      hiddenByRider: true,
      updatedAt: pastDate(5),
    })
  );
  await assertSucceeds(
    driverDb.collection("rides").doc("ride_done_hide").update({
      hiddenByDriver: true,
      updatedAt: pastDate(5),
    })
  );
});

test("Users can save own fcmToken and Admin controls /config/release safely", async () => {
  const adminDb = testEnv.authenticatedContext("admin_uid", {
    email: "domtyadham77@gmail.com",
    email_verified: true,
  }).firestore();
  const riderDb = testEnv.authenticatedContext(RIDER_UID).firestore();
  const strangerDb = testEnv.authenticatedContext(STRANGER_UID).firestore();

  await assertSucceeds(
    riderDb.collection("users").doc(RIDER_UID).set({
      userId: RIDER_UID,
      displayName: "Alice",
      preferredRole: "RIDER",
      ratingAvg: 5.0,
      ratingCount: 0,
      totalTrips: 0,
      createdAt: pastDate(100),
      updatedAt: pastDate(100),
    })
  );

  // Owner can save fcmToken; stranger cannot; overlong token rejected
  await assertSucceeds(
    riderDb.collection("users").doc(RIDER_UID).update({
      fcmToken: "fcm_sample_token_abc123",
      updatedAt: pastDate(10),
    })
  );
  await assertFails(
    strangerDb.collection("users").doc(RIDER_UID).update({
      fcmToken: "hijacked_token",
      updatedAt: pastDate(10),
    })
  );
  await assertFails(
    riderDb.collection("users").doc(RIDER_UID).update({
      fcmToken: "x".repeat(600),
      updatedAt: pastDate(10),
    })
  );

  // Non-admin cannot write /config/release
  await assertFails(
    riderDb.collection("config").doc("release").set({
      latestVersionCode: 4,
      latestVersionName: "1.3",
      minSupportedVersionCode: 3,
      updateUrl: "https://play.google.com/store/apps/details?id=com.aistudio.embergo.qwkzmp",
      maintenanceMode: false,
      updatedAt: pastDate(10),
    })
  );

  // Admin write enforces minSupportedVersionCode <= latestVersionCode and https:// URL
  await assertFails(
    adminDb.collection("config").doc("release").set({
      latestVersionCode: 3,
      latestVersionName: "1.2",
      minSupportedVersionCode: 5,
      updatedAt: pastDate(10),
    })
  );
  await assertFails(
    adminDb.collection("config").doc("release").set({
      latestVersionCode: 4,
      latestVersionName: "1.3",
      minSupportedVersionCode: 3,
      updateUrl: "http://insecure.example.com/app.apk",
      updatedAt: pastDate(10),
    })
  );
  await assertSucceeds(
    adminDb.collection("config").doc("release").set({
      latestVersionCode: 4,
      latestVersionName: "1.3",
      minSupportedVersionCode: 3,
      updateUrl: "https://play.google.com/store/apps/details?id=com.aistudio.embergo.qwkzmp",
      releaseNotes: "Push alerts and smoother offer cards",
      maintenanceMode: false,
      maintenanceMessage: "",
      updatedAt: pastDate(10),
    })
  );

  // Signed-in users can read /config/release
  await assertSucceeds(riderDb.collection("config").doc("release").get());
});

test("Users can sync own email; Admin can reduce subscriptions and toggle per-Captain subscriptionExempt", async () => {
  const adminDb = testEnv.authenticatedContext("admin_uid", {
    email: "domtyadham77@gmail.com",
    email_verified: true,
  }).firestore();
  const captainDb = testEnv.authenticatedContext(DRIVER_UID).firestore();
  const strangerDb = testEnv.authenticatedContext(STRANGER_UID).firestore();

  await assertSucceeds(
    captainDb.collection("users").doc(DRIVER_UID).set({
      userId: DRIVER_UID,
      displayName: "Captain Kareem",
      email: "kareem@example.com",
      preferredRole: "DRIVER",
      ratingAvg: 5.0,
      ratingCount: 0,
      totalTrips: 0,
      createdAt: pastDate(100),
      updatedAt: pastDate(100),
    })
  );

  // Non-admin cannot toggle subscriptionExempt on self or others
  await assertFails(
    captainDb.collection("users").doc(DRIVER_UID).update({
      subscriptionExempt: true,
      updatedAt: pastDate(10),
    })
  );
  await assertFails(
    strangerDb.collection("users").doc(DRIVER_UID).update({
      subscriptionExempt: true,
      updatedAt: pastDate(10),
    })
  );

  // Admin grants 30 days, reduces to 23 days, and toggles subscriptionExempt
  const dayMs = 24 * 3600 * 1000;
  const monthUntil = Date.now() + 30 * dayMs;
  await assertSucceeds(
    adminDb.collection("users").doc(DRIVER_UID).update({
      subscriptionActiveUntilMillis: monthUntil,
      updatedAt: pastDate(8),
    })
  );
  await assertSucceeds(
    adminDb.collection("users").doc(DRIVER_UID).update({
      subscriptionActiveUntilMillis: monthUntil - 7 * dayMs,
      subscriptionExempt: true,
      updatedAt: pastDate(5),
    })
  );
  await assertSucceeds(
    adminDb.collection("users").doc(DRIVER_UID).update({
      subscriptionExempt: false,
      updatedAt: pastDate(2),
    })
  );
});

test("Seasonal app theme config (/config/theme) is admin-write only with strict enum validation", async () => {
  const adminDb = testEnv.authenticatedContext("admin_uid", {
    email: "domtyadham77@gmail.com",
    email_verified: true,
  }).firestore();
  const riderDb = testEnv.authenticatedContext(RIDER_UID).firestore();
  const unauthDb = testEnv.unauthenticatedContext().firestore();

  // Unauthenticated cannot read or write
  await assertFails(unauthDb.collection("config").doc("theme").get());
  await assertFails(
    unauthDb.collection("config").doc("theme").set({
      activeTheme: "ramadan",
      updatedAt: pastDate(10),
    })
  );

  // Non-admin cannot write or list config
  await assertFails(
    riderDb.collection("config").doc("theme").set({
      activeTheme: "ramadan",
      updatedAt: pastDate(10),
    })
  );
  await assertFails(riderDb.collection("config").get());

  // Unverified admin email cannot write
  const unverifiedAdminDb = testEnv.authenticatedContext("fake_admin_uid", {
    email: "domtyadham77@gmail.com",
    email_verified: false,
  }).firestore();
  await assertFails(
    unverifiedAdminDb.collection("config").doc("theme").set({
      activeTheme: "ramadan",
      updatedAt: pastDate(10),
    })
  );

  // Admin cannot write invalid theme ID or unexpected extra fields
  await assertFails(
    adminDb.collection("config").doc("theme").set({
      activeTheme: "halloween",
      updatedAt: pastDate(10),
    })
  );
  await assertFails(
    adminDb.collection("config").doc("theme").set({
      activeTheme: "ramadan",
      autoSchedule: true,
      updatedAt: pastDate(10),
    })
  );

  // Admin can write each valid seasonal theme
  for (const theme of ["ramadan", "eid_fitr", "eid_adha", "standard"]) {
    await assertSucceeds(
      adminDb.collection("config").doc("theme").set({
        activeTheme: theme,
        updatedAt: pastDate(10),
      })
    );
  }

  // Signed-in users can read /config/theme
  await assertSucceeds(riderDb.collection("config").doc("theme").get());

  // Nobody (including admin) can delete /config/theme
  await assertFails(adminDb.collection("config").doc("theme").delete());
});

test("Users can delete their own profile for Play account deletion compliance, but cannot delete others", async () => {
  const riderDb = testEnv.authenticatedContext(RIDER_UID).firestore();
  const strangerDb = testEnv.authenticatedContext(STRANGER_UID).firestore();

  await assertSucceeds(
    riderDb.collection("users").doc(RIDER_UID).set({
      userId: RIDER_UID,
      displayName: "Self Delete Rider",
      preferredRole: "RIDER",
      ratingAvg: 5.0,
      ratingCount: 0,
      totalTrips: 0,
      createdAt: pastDate(100),
      updatedAt: pastDate(100),
    })
  );

  // Another signed-in user cannot delete someone else's profile
  await assertFails(strangerDb.collection("users").doc(RIDER_UID).delete());

  // Owner can delete their own profile
  await assertSucceeds(riderDb.collection("users").doc(RIDER_UID).delete());
});

test("Round trip rides enforce optional fields, outbound start, immutable roundTrip, and driver return leg before completion", async () => {
  const riderDb = testEnv.authenticatedContext(RIDER_UID).firestore();
  const driverDb = testEnv.authenticatedContext(DRIVER_UID).firestore();
  const strangerDb = testEnv.authenticatedContext(STRANGER_UID).firestore();
  await seedVerifiedCaptain(DRIVER_UID);
  const rideId = "ride_round_trip_1";

  // Creating a round trip starting on RETURN leg must fail
  await assertFails(
    riderDb.collection("rides").doc("ride_round_trip_bad_leg").set({
      ...baseRidePayload(RIDER_UID),
      roundTrip: true,
      tripLeg: "RETURN",
      distanceKm: 19.6,
      etaMinutes: 36,
      suggestedFare: 90.0,
      riderOfferFare: 90.0,
    })
  );

  // Creating a valid round trip starting on OUTBOUND leg succeeds
  await assertSucceeds(
    riderDb.collection("rides").doc(rideId).set({
      ...baseRidePayload(RIDER_UID),
      roundTrip: true,
      tripLeg: "OUTBOUND",
      distanceKm: 19.6,
      etaMinutes: 36,
      suggestedFare: 90.0,
      riderOfferFare: 90.0,
    })
  );

  // Rider cannot mutate roundTrip after create
  await assertFails(
    riderDb.collection("rides").doc(rideId).update({
      roundTrip: false,
      updatedAt: pastDate(1000),
    })
  );

  // Driver claims the open round trip ride
  await assertSucceeds(
    driverDb.collection("rides").doc(rideId).update({
      status: "MATCHED",
      driverId: DRIVER_UID,
      driverName: "Bob Driver",
      vehicleSummary: "Black Toyota Camry",
      vehiclePlate: "EMB-408",
      agreedFare: 90.0,
      driverLat: 30.16,
      driverLng: 31.55,
      driverBearing: 45,
      updatedAt: pastDate(900),
    })
  );

  // Advance MATCHED -> ARRIVED -> IN_PROGRESS
  await assertSucceeds(
    driverDb.collection("rides").doc(rideId).update({
      status: "ARRIVED",
      updatedAt: pastDate(800),
    })
  );
  await assertSucceeds(
    driverDb.collection("rides").doc(rideId).update({
      status: "IN_PROGRESS",
      updatedAt: pastDate(700),
    })
  );

  // Skipping straight from OUTBOUND -> COMPLETED on a round trip must fail
  await assertFails(
    driverDb.collection("rides").doc(rideId).update({
      status: "COMPLETED",
      updatedAt: pastDate(600),
    })
  );

  // Rider and stranger cannot switch tripLeg
  await assertFails(
    riderDb.collection("rides").doc(rideId).update({
      tripLeg: "RETURN",
      updatedAt: pastDate(550),
    })
  );
  await assertFails(
    strangerDb.collection("rides").doc(rideId).update({
      tripLeg: "RETURN",
      updatedAt: pastDate(550),
    })
  );

  // Assigned driver transitions OUTBOUND -> RETURN while staying IN_PROGRESS
  await assertSucceeds(
    driverDb.collection("rides").doc(rideId).update({
      tripLeg: "RETURN",
      driverLat: 30.1445,
      driverLng: 31.6399,
      driverBearing: 225,
      updatedAt: pastDate(500),
    })
  );

  // Driver cannot flip RETURN back to OUTBOUND
  await assertFails(
    driverDb.collection("rides").doc(rideId).update({
      tripLeg: "OUTBOUND",
      updatedAt: pastDate(400),
    })
  );

  // Now on RETURN leg, driver can complete the round trip
  await assertSucceeds(
    driverDb.collection("rides").doc(rideId).update({
      status: "COMPLETED",
      driverLat: 30.1656,
      driverLng: 31.5511,
      updatedAt: pastDate(300),
    })
  );
});

test("Security audit: backend enforces captain verification, bans, rating/trip integrity, offer binding, and offline privacy", async () => {
  const riderDb = testEnv.authenticatedContext(RIDER_UID).firestore();
  const unverifiedDb = testEnv.authenticatedContext("unverified_cap").firestore();
  const bannedDb = testEnv.authenticatedContext("banned_user").firestore();
  const expiredSubDb = testEnv.authenticatedContext("expired_sub_cap").firestore();
  const verifiedDb = testEnv.authenticatedContext(DRIVER_UID).firestore();
  const strangerDb = testEnv.authenticatedContext(STRANGER_UID).firestore();

  // Seed user states
  await seedVerifiedCaptain(DRIVER_UID, { ratingAvg: 4.8, ratingCount: 10, totalTrips: 20 });
  await seedVerifiedCaptain("unverified_cap", { verificationStatus: "PENDING_REVIEW" });
  await seedVerifiedCaptain("banned_user", { bannedUntilMillis: Date.now() + 60 * 60 * 1000 });
  await seedVerifiedCaptain("expired_sub_cap", {
    subscriptionExempt: false,
    subscriptionActiveUntilMillis: Date.now() - 1000,
  });
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    await ctx.firestore().collection("config").doc("pricing").set({
      baseFare: 15,
      perKmRate: 7,
      perMinRate: 1,
      minFare: 25,
      surgeMultiplier: 1,
      currencyLabel: "EGP",
      enforceSubscription: true,
      updatedAt: pastDate(5000),
    });
  });

  // 1. Pre-seeded inflated ratingCount / totalTrips on create is DENIED
  await assertFails(
    strangerDb.collection("users").doc(STRANGER_UID).set({
      userId: STRANGER_UID,
      displayName: "Fake Pro",
      preferredRole: "DRIVER",
      ratingAvg: 5.0,
      ratingCount: 99,
      totalTrips: 500,
      createdAt: pastDate(100),
      updatedAt: pastDate(100),
    })
  );

  // 2. Owner cannot self-inflate ratingAvg, ratingCount, or jump totalTrips by +100
  await assertFails(
    verifiedDb.collection("users").doc(DRIVER_UID).update({
      ratingAvg: 5.0,
      updatedAt: pastDate(50),
    })
  );
  await assertFails(
    verifiedDb.collection("users").doc(DRIVER_UID).update({
      ratingCount: 999,
      updatedAt: pastDate(50),
    })
  );
  await assertFails(
    verifiedDb.collection("users").doc(DRIVER_UID).update({
      totalTrips: 120,
      updatedAt: pastDate(50),
    })
  );
  // Owner CAN increment totalTrips monotonically by +1
  await assertSucceeds(
    verifiedDb.collection("users").doc(DRIVER_UID).update({
      totalTrips: 21,
      updatedAt: pastDate(40),
    })
  );

  // 3. Stranger cannot slam target rating outside mathematical 1..5 star step bound
  await assertFails(
    strangerDb.collection("users").doc(DRIVER_UID).update({
      ratingAvg: 1.0,
      ratingCount: 11,
      updatedAt: pastDate(30),
    })
  );
  // Valid 1-star mathematical update ((4.8 * 10 + 1) / 11 = 4.45) succeeds
  await assertSucceeds(
    strangerDb.collection("users").doc(DRIVER_UID).update({
      ratingAvg: 4.45,
      ratingCount: 11,
      updatedAt: pastDate(20),
    })
  );

  // 4. Unverified, banned, and expired-subscription captains CANNOT go online
  const beaconPayload = (uid) => ({
    driverId: uid,
    online: true,
    geohash6: "stq7tg",
    lat: 30.1656,
    lng: 31.5511,
    bearing: 90,
    driverName: "Test Cap",
    vehicleSummary: "Sedan",
    ratingAvg: 4.9,
    updatedAt: pastDate(100),
  });
  await assertFails(unverifiedDb.collection("active_drivers").doc("unverified_cap").set(beaconPayload("unverified_cap")));
  await assertFails(bannedDb.collection("active_drivers").doc("banned_user").set(beaconPayload("banned_user")));
  await assertFails(expiredSubDb.collection("active_drivers").doc("expired_sub_cap").set(beaconPayload("expired_sub_cap")));

  // 5. Offline driver's beacon cannot be fetched by another user
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    await ctx.firestore().collection("active_drivers").doc(DRIVER_UID).set({
      ...beaconPayload(DRIVER_UID),
      online: false,
    });
  });
  await assertFails(riderDb.collection("active_drivers").doc(DRIVER_UID).get());
  await assertSucceeds(verifiedDb.collection("active_drivers").doc(DRIVER_UID).get());

  // 6. Banned user CANNOT create rides; unverified/expired captain CANNOT post offers
  await assertFails(bannedDb.collection("rides").doc("ride_banned").set(baseRidePayload("banned_user")));
  await assertSucceeds(riderDb.collection("rides").doc("ride_sec_1").set(baseRidePayload(RIDER_UID)));
  await assertFails(
    unverifiedDb.collection("rides").doc("ride_sec_1").collection("offers").doc("off_unv").set(
      baseOfferPayload("ride_sec_1", RIDER_UID, "unverified_cap")
    )
  );
  await assertFails(
    expiredSubDb.collection("rides").doc("ride_sec_1").collection("offers").doc("off_exp").set(
      baseOfferPayload("ride_sec_1", RIDER_UID, "expired_sub_cap")
    )
  );

  // 7. Rider CANNOT forge acceptedOfferId or agreedFare when accepting an offer
  await assertSucceeds(
    verifiedDb.collection("rides").doc("ride_sec_1").collection("offers").doc("offer_real").set({
      ...baseOfferPayload("ride_sec_1", RIDER_UID, DRIVER_UID),
      offerPrice: 55.0,
    })
  );
  await assertFails(
    riderDb.collection("rides").doc("ride_sec_1").update({
      status: "MATCHED",
      driverId: DRIVER_UID,
      driverName: "Bob Driver",
      vehicleSummary: "Black Toyota Camry",
      vehiclePlate: "EMB-408",
      acceptedOfferId: "offer_real",
      agreedFare: 5.0, // forged lower price!
      driverLat: 30.1656,
      driverLng: 31.5511,
      driverBearing: 45,
      updatedAt: pastDate(50),
    })
  );
  await assertFails(
    riderDb.collection("rides").doc("ride_sec_1").update({
      status: "MATCHED",
      driverId: DRIVER_UID,
      driverName: "Bob Driver",
      vehicleSummary: "Black Toyota Camry",
      vehiclePlate: "EMB-408",
      acceptedOfferId: "nonexistent_offer",
      agreedFare: 55.0,
      driverLat: 30.1656,
      driverLng: 31.5511,
      driverBearing: 45,
      updatedAt: pastDate(50),
    })
  );
  await assertSucceeds(
    riderDb.collection("rides").doc("ride_sec_1").update({
      status: "MATCHED",
      driverId: DRIVER_UID,
      driverName: "Bob Driver",
      vehicleSummary: "Black Toyota Camry",
      vehiclePlate: "EMB-408",
      acceptedOfferId: "offer_real",
      agreedFare: 55.0,
      driverLat: 30.1656,
      driverLng: 31.5511,
      driverBearing: 45,
      updatedAt: pastDate(50),
    })
  );

  // 8. Completed ride rating targetUserId MUST match counterparty
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    await ctx.firestore().collection("rides").doc("ride_sec_1").update({ status: "COMPLETED" });
  });
  await assertFails(
    riderDb.collection("rides").doc("ride_sec_1").collection("ratings").doc(RIDER_UID).set({
      rideId: "ride_sec_1",
      raterId: RIDER_UID,
      targetUserId: STRANGER_UID, // wrong target!
      stars: 1,
      createdAt: pastDate(20),
    })
  );
  await assertSucceeds(
    riderDb.collection("rides").doc("ride_sec_1").collection("ratings").doc(RIDER_UID).set({
      rideId: "ride_sec_1",
      raterId: RIDER_UID,
      targetUserId: DRIVER_UID,
      stars: 5,
      createdAt: pastDate(20),
    })
  );

  // 9. Recovery code redemption rejects spoofed far-past/far-future timestamps
  const secCode = "SEC23456789ABCD";
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    await ctx.firestore().collection("recovery_codes").doc(secCode).set({
      code: secCode,
      targetContact: "01012345678",
      expiresAtMillis: Date.now() + 30 * 60 * 1000,
      used: false,
      usedAtMillis: 0,
      createdAt: pastDate(100),
    });
  });
  const anonDb = testEnv.unauthenticatedContext().firestore();
  await assertFails(
    anonDb.collection("recovery_codes").doc(secCode).update({
      used: true,
      usedAtMillis: 12345, // spoofed historical timestamp
    })
  );
  await assertSucceeds(
    anonDb.collection("recovery_codes").doc(secCode).update({
      used: true,
      usedAtMillis: Date.now(),
    })
  );
});




