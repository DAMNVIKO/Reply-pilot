const crypto = require("crypto");
const { onRequest } = require("firebase-functions/v2/https");
const { onDocumentCreated } = require("firebase-functions/v2/firestore");
const { defineSecret } = require("firebase-functions/params");
const { initializeApp } = require("firebase-admin/app");
const { getAuth } = require("firebase-admin/auth");
const { getFirestore, FieldValue } = require("firebase-admin/firestore");
const { getMessaging } = require("firebase-admin/messaging");
const { google } = require("googleapis");

initializeApp();

const DATABASE_ID = "ai-studio-android-replypil-c11145a4-a5f3-461e-b984-36060f7a4164";
const db = getFirestore(DATABASE_ID);

const PAYSTACK_SECRET_KEY = defineSecret("PAYSTACK_SECRET_KEY");
const WHATSAPP_VERIFY_TOKEN = defineSecret("WHATSAPP_VERIFY_TOKEN");

const PLAN_LIMITS = {
  replypilot_starter_monthly: { plan: "STARTER", credits: 300 },
  replypilot_pro_monthly: { plan: "PRO", credits: 1500 },
};

const TOPUP_CREDITS = {
  replypilot_credits_100: 100,
  replypilot_credits_500: 500,
  replypilot_credits_1500: 1500,
};

/**
 * 1. Google Play Billing purchase verification (subscriptions & consumable top-up packs)
 * Requires Firebase Auth ID token in Authorization: Bearer <idToken>.
 */
exports.verifyPlayPurchase = onRequest(async (req, res) => {
  if (req.method !== "POST") {
    res.status(405).json({ error: "Method not allowed" });
    return;
  }

  try {
    const authHeader = req.headers.authorization || "";
    const idToken = authHeader.startsWith("Bearer ") ? authHeader.slice(7).trim() : "";
    if (!idToken) {
      res.status(401).json({ error: "Missing Firebase ID token" });
      return;
    }

    const decoded = await getAuth().verifyIdToken(idToken);
    const uid = decoded.uid;
    const { packageName, productId, purchaseToken, isSubscription } = req.body || {};
    if (!packageName || !productId || !purchaseToken) {
      res.status(400).json({ error: "packageName, productId, and purchaseToken are required" });
      return;
    }

    const auth = new google.auth.GoogleAuth({
      scopes: ["https://www.googleapis.com/auth/androidpublisher"],
    });
    const androidPublisher = google.androidpublisher({ version: "v3", auth });

    let verified = false;
    if (isSubscription) {
      const subRes = await androidPublisher.purchases.subscriptionsv2.get({
        packageName,
        token: purchaseToken,
      });
      const state = subRes.data.subscriptionState;
      verified = state === "SUBSCRIPTION_STATE_ACTIVE" || state === "SUBSCRIPTION_STATE_IN_GRACE_PERIOD";
      if (verified && PLAN_LIMITS[productId]) {
        const target = PLAN_LIMITS[productId];
        await db.collection("users").doc(uid).set(
          {
            userId: uid,
            aiPlan: target.plan,
            aiCreditsLimit: target.credits,
            updatedAt: FieldValue.serverTimestamp(),
          },
          { merge: true }
        );
      }
    } else {
      const prodRes = await androidPublisher.purchases.products.get({
        packageName,
        productId,
        token: purchaseToken,
      });
      verified = prodRes.data.purchaseState === 0;
      const topUpAmt = TOPUP_CREDITS[productId] || 0;
      if (verified && topUpAmt > 0) {
        const tokenDocRef = db.collection("users").doc(uid).collection("verified_play_tokens").doc(
          crypto.createHash("sha256").update(purchaseToken).digest("hex")
        );
        await db.runTransaction(async (tx) => {
          const existing = await tx.get(tokenDocRef);
          if (existing.exists) return;
          tx.set(tokenDocRef, {
            productId,
            creditsAdded: topUpAmt,
            createdAt: FieldValue.serverTimestamp(),
          });
          tx.update(db.collection("users").doc(uid), {
            aiCreditsLimit: FieldValue.increment(topUpAmt),
            updatedAt: FieldValue.serverTimestamp(),
          });
        });
      }
    }

    res.status(200).json({
      verified,
      message: verified
        ? "Verified via Google Play Developer API."
        : "Purchase not in active/purchased state.",
    });
  } catch (err) {
    console.error("verifyPlayPurchase error:", err);
    res.status(500).json({ error: err.message || "Purchase verification failed" });
  }
});

/**
 * 2. Paystack Charge Success Webhook -> verifies HMAC-SHA512 signature, marks order PAID,
 * records PaymentRecord, updates public_tracking, and dispatches FCM push notification.
 */
exports.paystackWebhook = onRequest(
  { secrets: [PAYSTACK_SECRET_KEY] },
  async (req, res) => {
    if (req.method !== "POST") {
      res.status(405).send("Method Not Allowed");
      return;
    }

    const secret = PAYSTACK_SECRET_KEY.value() || "";
    const sig = req.headers["x-paystack-signature"];
    if (secret && sig) {
      const hash = crypto.createHmac("sha512", secret).update(req.rawBody).digest("hex");
      if (hash !== sig) {
        res.status(401).send("Invalid signature");
        return;
      }
    }

    const event = req.body;
    if (event?.event === "charge.success") {
      const data = event.data || {};
      const amountKobo = Number(data.amount || 0);
      const reference = String(data.reference || "");
      const meta = data.metadata || {};
      const businessId = meta.businessId;
      const orderNumber = meta.orderNumber || reference.split("_")[0];

      if (businessId && orderNumber && amountKobo > 0) {
        const ordersSnap = await db
          .collection("businesses")
          .doc(businessId)
          .collection("orders")
          .where("orderNumber", "==", orderNumber)
          .limit(1)
          .get();

        if (!ordersSnap.empty) {
          const orderDoc = ordersSnap.docs[0];
          const order = orderDoc.data();
          const newPaid = Math.min(Number(order.totalKobo || amountKobo), Number(order.amountPaidKobo || 0) + amountKobo);
          const newOut = Math.max(0, Number(order.totalKobo || 0) - newPaid);
          const newPayStatus = newOut <= 0 ? "PAID" : "PARTIALLY_PAID";

          await db.runTransaction(async (tx) => {
            tx.update(orderDoc.ref, {
              amountPaidKobo: newPaid,
              outstandingKobo: newOut,
              paymentStatus: newPayStatus,
              paymentMethod: "ONLINE_GATEWAY",
              updatedAt: FieldValue.serverTimestamp(),
            });
            const payRef = db.collection("businesses").doc(businessId).collection("payments").doc();
            tx.set(payRef, {
              businessId,
              ownerId: order.ownerId,
              memberUids: order.memberUids,
              orderId: orderDoc.id,
              orderNumber,
              customerId: order.customerId || "",
              customerName: order.customerName || "Customer",
              amountKobo,
              method: "ONLINE_GATEWAY",
              kind: "PAYMENT",
              reference: `Paystack ${reference}`,
              recordedByName: "Paystack Webhook",
              createdAt: FieldValue.serverTimestamp(),
              updatedAt: FieldValue.serverTimestamp(),
            });

            if (order.trackingToken) {
              const trackId = `${businessId}_${order.trackingToken}`.replace(/[^a-zA-Z0-9_-]/g, "").slice(0, 120);
              tx.set(
                db.collection("public_tracking").doc(trackId),
                {
                  amountPaidKobo: newPaid,
                  outstandingKobo: newOut,
                  paymentStatus: newPayStatus,
                  paymentMethod: "Online Gateway",
                  updatedAt: FieldValue.serverTimestamp(),
                },
                { merge: true }
              );
            }
          });
        }
      }
    }

    res.status(200).json({ received: true });
  }
);

/**
 * 3. Meta WhatsApp Cloud API Webhook (GET verification challenge + POST incoming customer reply)
 */
exports.whatsappWebhook = onRequest(
  { secrets: [WHATSAPP_VERIFY_TOKEN] },
  async (req, res) => {
    if (req.method === "GET") {
      const mode = req.query["hub.mode"];
      const token = req.query["hub.verify_token"];
      const challenge = req.query["hub.challenge"];
      if (mode === "subscribe" && token && token === WHATSAPP_VERIFY_TOKEN.value()) {
        res.status(200).send(challenge);
      } else {
        res.status(403).send("Forbidden");
      }
      return;
    }

    if (req.method === "POST") {
      try {
        const entry = req.body?.entry?.[0];
        const change = entry?.changes?.[0]?.value;
        const phoneNumberId = change?.metadata?.phone_number_id;
        const msg = change?.messages?.[0];
        if (phoneNumberId && msg?.text?.body) {
          const fromPhone = `+${String(msg.from || "").replace(/\D/g, "")}`;
          const contactName = change?.contacts?.[0]?.profile?.name || fromPhone;
          const textBody = String(msg.text.body).slice(0, 2000);

          const bizSnap = await db
            .collection("businesses")
            .where("whatsappPhoneNumberId", "==", phoneNumberId)
            .limit(1)
            .get();

          if (!bizSnap.empty) {
            const bizDoc = bizSnap.docs[0];
            const biz = bizDoc.data();
            const convRef = bizDoc.ref.collection("conversations").doc(`wa_${msg.from}`);
            await convRef.set(
              {
                businessId: bizDoc.id,
                ownerId: biz.ownerId,
                memberUids: biz.memberUids,
                customerName: contactName,
                customerPhone: fromPhone,
                channel: "WHATSAPP",
                status: "NEW",
                lastMessagePreview: textBody.slice(0, 140),
                lastMessageSender: "CUSTOMER",
                unreadCount: FieldValue.increment(1),
                updatedAt: FieldValue.serverTimestamp(),
              },
              { merge: true }
            );
            await bizDoc.ref.collection("messages").add({
              businessId: bizDoc.id,
              ownerId: biz.ownerId,
              memberUids: biz.memberUids,
              conversationId: convRef.id,
              senderType: "CUSTOMER",
              senderName: contactName,
              body: textBody,
              internalNote: false,
              deliveryStatus: "DELIVERED",
              createdAt: FieldValue.serverTimestamp(),
              updatedAt: FieldValue.serverTimestamp(),
            });
            await dispatchFcmForBusiness(bizDoc.id, "whatsappOrdersEnabled", {
              category: "WHATSAPP_ORDER",
              title: `WhatsApp · ${contactName}`,
              body: textBody.slice(0, 120),
              route: "inbox",
              businessId: bizDoc.id,
            });
          }
        }
      } catch (err) {
        console.error("whatsappWebhook error:", err);
      }
      res.status(200).send("EVENT_RECEIVED");
      return;
    }

    res.status(405).send("Method Not Allowed");
  }
);

async function dispatchFcmForBusiness(businessId, prefField, dataPayload) {
  const tokenDocs = await db
    .collection("businesses")
    .doc(businessId)
    .collection("device_tokens")
    .get();
  const tokens = tokenDocs.docs
    .map((d) => d.data())
    .filter((d) => d.token && d[prefField] !== false)
    .map((d) => d.token);

  if (tokens.length === 0) return;

  await getMessaging().sendEachForMulticast({
    tokens,
    notification: {
      title: dataPayload.title,
      body: dataPayload.body,
    },
    data: dataPayload,
  });
}

/**
 * 4. Automatic FCM Push Triggers on new Orders & new Payments
 */
exports.onOrderCreatedPush = onDocumentCreated(
  {
    database: DATABASE_ID,
    document: "businesses/{businessId}/orders/{orderId}",
  },
  async (event) => {
    const data = event.data?.data();
    if (!data) return;
    await dispatchFcmForBusiness(event.params.businessId, "whatsappOrdersEnabled", {
      category: "WHATSAPP_ORDER",
      title: `New Order ${data.orderNumber || ""}`.trim(),
      body: `${data.customerName || "Customer"} · ${data.itemsSummary || "New order created"}`,
      route: "orders",
      businessId: event.params.businessId,
      orderId: event.params.orderId,
    });
  }
);

exports.onPaymentCreatedPush = onDocumentCreated(
  {
    database: DATABASE_ID,
    document: "businesses/{businessId}/payments/{paymentId}",
  },
  async (event) => {
    const data = event.data?.data();
    if (!data || data.kind === "REFUND") return;
    const naira = Math.round(Number(data.amountKobo || 0) / 100).toLocaleString("en-NG");
    await dispatchFcmForBusiness(event.params.businessId, "paymentAlertsEnabled", {
      category: "PAYMENT_ALERT",
      title: `Payment Received · ₦${naira}`,
      body: `${data.customerName || "Customer"} · ${data.orderNumber || ""} (${data.method || "Payment"})`,
      route: "orders",
      businessId: event.params.businessId,
      orderId: data.orderId || "",
    });
  }
);
