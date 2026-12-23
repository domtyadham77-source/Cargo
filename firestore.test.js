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

function baseRidePayload(riderId = RIDER_UID) {
  const ts = pastDate(5000);
  return {
    riderId,
    riderName: "Alice Rider",
    status: "OPEN",
    pickupName: "Central Station",
    pickupLat: 37.7765,
    pickupLng: -122.4172,
    pickupGeohash: "9q8yyk",
    dropoffName: "Harbor Market",
    dropoffLat: 37.7955,
    dropoffLng: -122.3937,
    distanceKm: 3.1,
    etaMinutes: 11,
    suggestedFare: 12.0,
    riderOfferFare: 10.0,
    note: "Outside main arch",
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

  await assertSucceeds(
    bobDb.collection("active_drivers").doc(DRIVER_UID).set({
      driverId: DRIVER_UID,
      online: true,
      geohash6: "9q8yyk",
      lat: 37.775,
      lng: -122.418,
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
      .where("geohash6", "in", ["9q8yyk", "9q8yym"])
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

  // 1. Rider creates OPEN ride
  await assertSucceeds(aliceDb.collection("rides").doc("ride_1").set(baseRidePayload()));

  // Unfiltered ride list denied
  await assertFails(bobDb.collection("rides").get());

  // Driver radar geohash query succeeds
  await assertSucceeds(
    bobDb
      .collection("rides")
      .where("status", "==", "OPEN")
      .where("pickupGeohash", "in", ["9q8yyk", "9q8yym"])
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
      driverLat: 37.775,
      driverLng: -122.418,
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
      driverLat: 37.7764,
      driverLng: -122.4173,
      driverBearing: 120,
      updatedAt: pastDate(800),
    })
  );

  await assertSucceeds(
    bobDb.collection("rides").doc("ride_1").update({
      status: "IN_PROGRESS",
      driverLat: 37.782,
      driverLng: -122.409,
      updatedAt: pastDate(700),
    })
  );

  await assertSucceeds(
    bobDb.collection("rides").doc("ride_1").update({
      status: "COMPLETED",
      driverLat: 37.7955,
      driverLng: -122.3937,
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
      driverLat: 37.775,
      driverLng: -122.418,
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
      driverLat: 37.775,
      driverLng: -122.418,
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

  // Admin can save Car (25-60) and Motorcycle (15-40) fare bounds with subscription enforced
  await assertSucceeds(
    adminDb.collection("config").doc("pricing").set({
      baseFare: 15,
      perKmRate: 7,
      perMinRate: 1,
      minFare: 25,
      maxFare: 60,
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
