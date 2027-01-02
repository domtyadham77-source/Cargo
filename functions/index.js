"use strict";

const { initializeApp } = require("firebase-admin/app");
const { getFirestore, FieldValue } = require("firebase-admin/firestore");
const { getMessaging } = require("firebase-admin/messaging");
const { onDocumentCreated, onDocumentUpdated } = require("firebase-functions/v2/firestore");
const logger = require("firebase-functions/logger");

// Must match the named Firestore database configured in firebase.json
const DATABASE_ID = "ai-studio-android-embergo-ca596986-b4a2-4dd7-b0f0-d697c1951b79";
const CHANNEL_ID = "cargo_alerts";
const MULTICAST_CHUNK_SIZE = 500;
const INVALID_TOKEN_CODES = new Set([
  "messaging/invalid-registration-token",
  "messaging/registration-token-not-registered",
]);

initializeApp();
const db = getFirestore(DATABASE_ID);
const messaging = getMessaging();

/**
 * Safely converts all data payload values to strings as required by FCM.
 */
function toStringData(obj) {
  const out = {};
  for (const [k, v] of Object.entries(obj)) {
    if (v !== undefined && v !== null) {
      out[k] = String(v);
    }
  }
  return out;
}

/**
 * Sends a high-priority push notification to one or more users (looked up by uid).
 * Includes both `notification` (so killed apps display instantly even on strict OEM phones)
 * and `data` (so CargoFirebaseMessagingService handles custom channels & foreground alerts).
 * Automatically clears stale/unregistered tokens from Firestore.
 */
async function sendPushToUsers(userIds, { title, body, data }) {
  const uniqueIds = [...new Set(userIds.filter((id) => typeof id === "string" && id.trim().length > 0))];
  if (uniqueIds.length === 0) return;

  const userRefs = uniqueIds.map((uid) => db.collection("users").doc(uid));
  const snaps = await db.getAll(...userRefs);

  const targets = [];
  for (const snap of snaps) {
    if (!snap.exists) continue;
    const token = (snap.get("fcmToken") || "").trim();
    if (token.length > 0) {
      targets.push({ uid: snap.id, token });
    }
  }

  await sendToTargets(targets, { title, body, data });
}

async function sendToTargets(targets, { title, body, data }) {
  if (!targets.length) return;
  const stringData = toStringData({ ...data, title, body });

  for (let i = 0; i < targets.length; i += MULTICAST_CHUNK_SIZE) {
    const chunk = targets.slice(i, i + MULTICAST_CHUNK_SIZE);
    const tokens = chunk.map((t) => t.token);

    const response = await messaging.sendEachForMulticast({
      tokens,
      notification: {
        title: String(title).slice(0, 100),
        body: String(body).slice(0, 300),
      },
      data: stringData,
      android: {
        priority: "high",
        notification: {
          channelId: CHANNEL_ID,
          priority: "high",
          sound: "default",
        },
      },
    });

    const staleCleanup = [];
    response.responses.forEach((res, idx) => {
      if (!res.success && res.error && INVALID_TOKEN_CODES.has(res.error.code)) {
        const uid = chunk[idx].uid;
        staleCleanup.push(
          db.collection("users").doc(uid).update({
            fcmToken: "",
            updatedAt: FieldValue.serverTimestamp(),
          }).catch((err) => logger.warn("Failed to clear stale token", { uid, err: err.message }))
        );
      }
    });

    if (staleCleanup.length > 0) {
      await Promise.all(staleCleanup);
    }

    logger.info("FCM batch sent", {
      type: stringData.type,
      requested: tokens.length,
      successCount: response.successCount,
      failureCount: response.failureCount,
    });
  }
}

/**
 * 1. Notify all online drivers matching the vehicle type when a new ride is posted.
 */
exports.onRideCreated = onDocumentCreated(
  {
    document: "rides/{rideId}",
    database: DATABASE_ID,
    region: "europe-west1",
  },
  async (event) => {
    const ride = event.data?.data();
    if (!ride || ride.status !== "OPEN" || !ride.riderId) return;

    const rideId = event.params.rideId;
    const requestedVehicle = String(ride.vehicleType || "CAR").toUpperCase();
    const pickup = String(ride.pickupName || "نقطة الركوب").slice(0, 100);
    const dropoff = String(ride.dropoffName || "الوجهة").slice(0, 100);
    const fare = Number(ride.riderOfferFare || 0);
    const priceText = fare > 0 && fare <= 10000 ? `${Math.round(fare)} EGP` : "";

    // Cap fan-out read volume to protect Firestore/FCM quotas during bursts
    const onlineSnap = await db.collection("active_drivers")
      .where("online", "==", true)
      .limit(200)
      .get();

    const driverIds = [];
    onlineSnap.forEach((doc) => {
      const d = doc.data();
      const driverId = d.driverId || doc.id;
      const driverVehicle = String(d.vehicleType || "CAR").toUpperCase();
      if (driverId && driverId !== ride.riderId && driverVehicle === requestedVehicle) {
        driverIds.push(driverId);
      }
    });

    if (driverIds.length === 0) return;

    await sendPushToUsers(driverIds, {
      title: "طلب رحلة جديدة 🚗",
      body: `من ${pickup} إلى ${dropoff}${priceText ? ` • ${priceText}` : ""}`,
      data: {
        type: "NEW_RIDE",
        rideId,
        pickup,
        dropoff,
        priceText,
      },
    });
  }
);

/**
 * 2. Notify the rider when a captain submits a fare offer.
 */
exports.onOfferCreated = onDocumentCreated(
  {
    document: "rides/{rideId}/offers/{offerId}",
    database: DATABASE_ID,
    region: "europe-west1",
  },
  async (event) => {
    const offer = event.data?.data();
    if (!offer || offer.status !== "PENDING" || !offer.riderId) return;

    const rideId = event.params.rideId;
    const driverName = String(offer.driverName || "كابتن").slice(0, 80);
    const price = Number(offer.offerPrice || 0);
    const priceText = price > 0 && price <= 10000 ? `${Math.round(price)} EGP` : "EGP";
    const etaMinutes = Math.min(180, Math.max(1, Math.round(Number(offer.etaMinutes || 3))));

    await sendPushToUsers([offer.riderId], {
      title: `عرض جديد من ${driverName}`,
      body: `${priceText} • الوصول خلال ${etaMinutes} دقيقة`,
      data: {
        type: "OFFER",
        rideId,
        driverName,
        priceText,
        etaMinutes,
      },
    });
  }
);

/**
 * 3. Notify the counterparty when ride status changes (matched, arrived, started, completed, cancelled).
 */
exports.onRideStatusUpdated = onDocumentUpdated(
  {
    document: "rides/{rideId}",
    database: DATABASE_ID,
    region: "europe-west1",
  },
  async (event) => {
    const before = event.data?.before.data();
    const after = event.data?.after.data();
    if (!before || !after || before.status === after.status) return;

    const rideId = event.params.rideId;
    const status = String(after.status || "").toUpperCase();
    const driverName = String(after.driverName || "الكابتن").slice(0, 80);

    if (status === "MATCHED" && after.riderId) {
      await sendPushToUsers([after.riderId], {
        title: "تم قبول رحلتك ✓",
        body: `${driverName} في الطريق إليك الآن.`,
        data: { type: "RIDE_STATUS", rideId, status },
      });
    } else if (status === "ARRIVED" && after.riderId) {
      await sendPushToUsers([after.riderId], {
        title: "الكابتن وصل!",
        body: `${driverName} منتظرك في نقطة الركوب.`,
        data: { type: "RIDE_STATUS", rideId, status },
      });
    } else if (status === "IN_PROGRESS" && after.riderId) {
      const safeDropoff = String(after.dropoffName || "وجهتك").slice(0, 100);
      await sendPushToUsers([after.riderId], {
        title: "بدأت رحلتك الآن",
        body: `أتمنى لك رحلة آمنة إلى ${safeDropoff}.`,
        data: { type: "RIDE_STATUS", rideId, status },
      });
    } else if (status === "COMPLETED") {
      const targets = [after.riderId, after.driverId].filter(Boolean);
      await sendPushToUsers(targets, {
        title: "تم إنهاء الرحلة",
        body: "شكرًا لاستخدامك Cargo. يمكنك تقييم الرحلة الآن.",
        data: { type: "RIDE_STATUS", rideId, status },
      });
    } else if (status === "CANCELLED") {
      const cancelledById = String(after.cancelledById || "");
      const targetUid = cancelledById === after.riderId ? after.driverId : after.riderId;
      if (targetUid) {
        const safeReason = after.cancelReason ? String(after.cancelReason).slice(0, 200) : "";
        await sendPushToUsers([targetUid], {
          title: "تم إلغاء الرحلة",
          body: safeReason ? `السبب: ${safeReason}` : "تم إلغاء الرحلة من الطرف الآخر.",
          data: { type: "RIDE_STATUS", rideId, status },
        });
      }
    }
  }
);

/**
 * 4. Notify the recipient when a new in-trip chat message is sent.
 */
exports.onChatMessageCreated = onDocumentCreated(
  {
    document: "rides/{rideId}/messages/{messageId}",
    database: DATABASE_ID,
    region: "europe-west1",
  },
  async (event) => {
    const msg = event.data?.data();
    if (!msg || !msg.text || !msg.senderId) return;

    const rideId = event.params.rideId;
    const recipientId = msg.senderId === msg.riderId ? msg.driverId : msg.riderId;
    if (!recipientId) return;

    const senderName = String(msg.senderName || "Cargo").slice(0, 80);
    const body = String(msg.text).slice(0, 240);

    await sendPushToUsers([recipientId], {
      title: `رسالة من ${senderName}`,
      body,
      data: {
        type: "CHAT",
        rideId,
        senderName,
        body,
      },
    });
  }
);

/**
 * 5. Send push notifications created from the Admin Dashboard (to one user or ALL users).
 */
exports.onAdminNotificationCreated = onDocumentCreated(
  {
    document: "admin_notifications/{notifId}",
    database: DATABASE_ID,
    region: "europe-west1",
  },
  async (event) => {
    const notif = event.data?.data();
    if (!notif || !notif.title || !notif.body) return;

    const notifId = event.params.notifId;
    const targetUserId = String(notif.targetUserId || "ALL").trim();
    const title = String(notif.title).slice(0, 80);
    const body = String(notif.body).slice(0, 300);

    if (targetUserId === "ALL" || targetUserId.length === 0) {
      const usersSnap = await db.collection("users").select("fcmToken").limit(2000).get();
      const targets = [];
      usersSnap.forEach((doc) => {
        const token = (doc.get("fcmToken") || "").trim();
        if (token.length > 0) {
          targets.push({ uid: doc.id, token });
        }
      });
      await sendToTargets(targets, {
        title,
        body,
        data: { type: "ADMIN_ALERT", notifId },
      });
    } else {
      await sendPushToUsers([targetUserId], {
        title,
        body,
        data: { type: "ADMIN_ALERT", notifId },
      });
    }
  }
);
