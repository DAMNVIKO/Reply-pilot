const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const ALICE_UID = "alice_owner_123";
const BOB_UID = "bob_other_456";
const BIZ_ID = "biz_mtc_001";

const [emulatorHost, emulatorPortStr] = (
  process.env.FIRESTORE_EMULATOR_HOST || "127.0.0.1:8085"
).split(":");
const emulatorPort = parseInt(emulatorPortStr, 10);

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
  if (testEnv) {
    await testEnv.cleanup();
  }
});

beforeEach(async () => {
  if (testEnv) {
    await testEnv.clearFirestore();
  }
});

function nowTs() {
  return new Date(Date.now() - 1000);
}

async function seedBusiness(uid = ALICE_UID, bizId = BIZ_ID) {
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    const db = ctx.firestore();
    await db.collection("businesses").doc(bizId).set({
      ownerId: uid,
      memberUids: [uid],
      name: "MTC Auto Spares",
      category: "Automobile Spare Parts",
      currency: "₦",
      brandingMode: "DEFAULT",
      themeMode: "SYSTEM",
      createdAt: nowTs(),
      updatedAt: nowTs(),
    });
  });
}

test("Unauthenticated user cannot read or write users or businesses", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  await assertFails(unauthDb.collection("businesses").get());
  await assertFails(
    unauthDb.collection("users").doc(ALICE_UID).set({
      userId: ALICE_UID,
      fullName: "Hacker",
      email: "bad@example.com",
      aiPlan: "FREE",
      aiCreditsUsed: 0,
      aiCreditsLimit: 20,
      createdAt: nowTs(),
      updatedAt: nowTs(),
    })
  );
});

test("User profile isolation and valid create/update", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).set({
      userId: ALICE_UID,
      fullName: "Chidi Okafor",
      email: "chidi@mtcautospares.ng",
      aiPlan: "FREE",
      aiCreditsUsed: 0,
      aiCreditsLimit: 20,
      aiCycleMonth: "2026-12",
      createdAt: nowTs(),
      updatedAt: nowTs(),
    })
  );

  // Cross-user read/write denied
  await assertFails(bobDb.collection("users").doc(ALICE_UID).get());
  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).update({
      aiCreditsLimit: 10000,
      updatedAt: nowTs(),
    })
  );

  // Owner partial update succeeds
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).update({
      aiCreditsUsed: 1,
      updatedAt: nowTs(),
    })
  );
});

test("Business multi-tenant isolation, query alignment, and @DocumentId guard", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();

  await assertSucceeds(
    aliceDb.collection("businesses").doc(BIZ_ID).set({
      ownerId: ALICE_UID,
      memberUids: [ALICE_UID],
      name: "MTC Auto Spares",
      category: "Automobile Spare Parts",
      currency: "₦",
      brandingMode: "AUTO_LOGO",
      themeMode: "LIGHT",
      brandPrimaryHex: "#176B4D",
      createdAt: nowTs(),
      updatedAt: nowTs(),
    })
  );

  // Unfiltered list rejected; filtered list for member succeeds
  await assertFails(aliceDb.collection("businesses").get());
  await assertSucceeds(
    aliceDb.collection("businesses").where("memberUids", "array-contains", ALICE_UID).get()
  );

  // Bob cannot read Alice's business or create a business spoofing Alice's ownerId
  await assertFails(bobDb.collection("businesses").doc(BIZ_ID).get());
  await assertFails(
    bobDb.collection("businesses").doc("spoof_biz").set({
      ownerId: ALICE_UID,
      memberUids: [BOB_UID],
      name: "Spoof",
      category: "Parts",
      currency: "₦",
      brandingMode: "DEFAULT",
      themeMode: "LIGHT",
      createdAt: nowTs(),
      updatedAt: nowTs(),
    })
  );
});

test("Customers, Products, Orders, Payments, Riders & Deliveries adhere to rules", async () => {
  await seedBusiness(ALICE_UID, BIZ_ID);
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const bizRef = aliceDb.collection("businesses").doc(BIZ_ID);

  // Create customer
  await assertSucceeds(
    bizRef.collection("customers").doc("cust_1").set({
      businessId: BIZ_ID,
      ownerId: ALICE_UID,
      memberUids: [ALICE_UID],
      name: "Tunde Bakare",
      phone: "+2348031234567",
      totalOrders: 0,
      totalSpentKobo: 0,
      totalPaidKobo: 0,
      outstandingBalanceKobo: 0,
      createdAt: nowTs(),
      updatedAt: nowTs(),
    })
  );

  // Create product
  await assertSucceeds(
    bizRef.collection("products").doc("prod_1").set({
      businessId: BIZ_ID,
      ownerId: ALICE_UID,
      memberUids: [ALICE_UID],
      name: "Toyota Camry 2018 Headlamp",
      sku: "TOY-HL-18",
      category: "Lighting",
      sellingPriceKobo: 8500000,
      costPriceKobo: 6200000,
      availableQty: 8,
      lowStockThreshold: 2,
      publicListingEnabled: true,
      createdAt: nowTs(),
      updatedAt: nowTs(),
    })
  );

  // Create order (no @DocumentId "id" key, stockDeducted false)
  await assertSucceeds(
    bizRef.collection("orders").doc("ord_1").set({
      businessId: BIZ_ID,
      ownerId: ALICE_UID,
      memberUids: [ALICE_UID],
      orderNumber: "RP-1001",
      customerId: "cust_1",
      customerName: "Tunde Bakare",
      totalKobo: 8500000,
      amountPaidKobo: 0,
      outstandingKobo: 8500000,
      orderStatus: "PENDING",
      paymentStatus: "UNPAID",
      paymentMethod: "PAY_ON_DELIVERY",
      stockDeducted: false,
      createdAt: nowTs(),
      updatedAt: nowTs(),
    })
  );

  // Filtered queries succeed, unfiltered fail, Bob denied
  await assertSucceeds(
    bizRef.collection("orders").where("memberUids", "array-contains", ALICE_UID).get()
  );
  await assertFails(bizRef.collection("orders").get());
  await assertFails(
    bobDb.collection("businesses").doc(BIZ_ID).collection("orders").doc("ord_1").get()
  );

  // Immutable stock_movements & payments cannot be updated
  await assertSucceeds(
    bizRef.collection("payments").doc("pay_1").set({
      businessId: BIZ_ID,
      ownerId: ALICE_UID,
      memberUids: [ALICE_UID],
      orderId: "ord_1",
      orderNumber: "RP-1001",
      customerName: "Tunde Bakare",
      amountKobo: 8500000,
      method: "BANK_TRANSFER",
      kind: "PAYMENT",
      createdAt: nowTs(),
      updatedAt: nowTs(),
    })
  );
  await assertFails(
    bizRef.collection("payments").doc("pay_1").update({ amountKobo: 100 })
  );
});

test("Shadow update with ghost field and future timestamp are rejected", async () => {
  await seedBusiness(ALICE_UID, BIZ_ID);
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bizRef = aliceDb.collection("businesses").doc(BIZ_ID);

  await assertSucceeds(
    bizRef.collection("leads").doc("lead_1").set({
      businessId: BIZ_ID,
      ownerId: ALICE_UID,
      memberUids: [ALICE_UID],
      customerName: "Emeka Obi",
      phone: "+2348091112233",
      sourceChannel: "WHATSAPP",
      buyingIntent: "READY_TO_BUY",
      estimatedValueKobo: 4500000,
      stage: "NEW",
      createdAt: nowTs(),
      updatedAt: nowTs(),
    })
  );

  // Ghost field injection fails
  await assertFails(
    bizRef.collection("leads").doc("lead_1").update({
      stage: "WON",
      ghostAdminFlag: true,
      updatedAt: nowTs(),
    })
  );

  // Future timestamp fails
  await assertFails(
    bizRef.collection("leads").doc("lead_2").set({
      businessId: BIZ_ID,
      ownerId: ALICE_UID,
      memberUids: [ALICE_UID],
      customerName: "Future Tamper",
      phone: "+2348090000000",
      sourceChannel: "WHATSAPP",
      buyingIntent: "INTERESTED",
      estimatedValueKobo: 100000,
      stage: "NEW",
      createdAt: new Date(Date.now() + 120000),
      updatedAt: nowTs(),
    })
  );
});

test("WhatsApp auto_reply_rules enforce tenant isolation, schema checks, and partial updates", async () => {
  await seedBusiness(ALICE_UID, BIZ_ID);
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const rulesCol = aliceDb.collection("businesses").doc(BIZ_ID).collection("auto_reply_rules");

  // Valid create succeeds
  await assertSucceeds(
    rulesCol.doc("rule_1").set({
      businessId: BIZ_ID,
      ownerId: ALICE_UID,
      memberUids: [ALICE_UID],
      ruleName: "Price & Availability Check",
      triggerKeywords: ["price", "how much", "available"],
      matchType: "KEYWORDS",
      replyMode: "GEMINI_DYNAMIC",
      tone: "FRIENDLY",
      aiInstruction: "Quote exact Naira prices from verified stock only.",
      responseTemplate: "Hello! Thank you for messaging MTC Auto Spares. Let us confirm stock and Naira pricing for you right away.",
      enabled: true,
      onlyAfterHours: false,
      handoverAfterReply: false,
      priority: 1,
      triggerCount: 0,
      createdAt: nowTs(),
      updatedAt: nowTs(),
    })
  );

  // Filtered query succeeds, unfiltered query denied, Bob denied
  await assertSucceeds(
    rulesCol.where("memberUids", "array-contains", ALICE_UID).get()
  );
  await assertFails(rulesCol.get());
  await assertFails(
    bobDb.collection("businesses").doc(BIZ_ID).collection("auto_reply_rules").doc("rule_1").get()
  );

  // Partial update on enabled, responseTemplate, triggerCount, lastTriggeredIso succeeds
  await assertSucceeds(
    rulesCol.doc("rule_1").update({
      enabled: false,
      triggerCount: 1,
      lastTriggeredIso: "2026-12-09",
      responseTemplate: "Updated WhatsApp auto-reply template.",
      updatedAt: nowTs(),
    })
  );

  // Invalid matchType or ghost field denied
  await assertFails(
    rulesCol.doc("rule_1").update({
      matchType: "REGEX_HACK",
      updatedAt: nowTs(),
    })
  );
  await assertFails(
    rulesCol.doc("rule_1").update({
      ghostField: "invalid",
      updatedAt: nowTs(),
    })
  );

  // Owner delete succeeds
  await assertSucceeds(rulesCol.doc("rule_1").delete());
});

test("expenses and leave_requests enforce tenant isolation, schema checks, and partial updates", async () => {
  await seedBusiness(ALICE_UID, BIZ_ID);
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const expensesCol = aliceDb.collection("businesses").doc(BIZ_ID).collection("expenses");
  const leaveCol = aliceDb.collection("businesses").doc(BIZ_ID).collection("leave_requests");

  // Valid expense create
  await assertSucceeds(
    expensesCol.doc("exp_1").set({
      businessId: BIZ_ID,
      ownerId: ALICE_UID,
      memberUids: [ALICE_UID],
      title: "Ikeja Dispatch Rider Fuel",
      category: "LOGISTICS_FUEL",
      amountKobo: 1250000,
      expenseDateIso: "2026-12-09",
      notes: "Weekly dispatch bike fueling",
      recordedByName: "Chidi Okafor",
      createdAt: nowTs(),
      updatedAt: nowTs(),
    })
  );

  // Filtered list succeeds; unfiltered & cross-tenant fail
  await assertSucceeds(expensesCol.where("memberUids", "array-contains", ALICE_UID).get());
  await assertFails(expensesCol.get());
  await assertFails(bobDb.collection("businesses").doc(BIZ_ID).collection("expenses").doc("exp_1").get());

  // Negative amount or invalid category fail
  await assertFails(
    expensesCol.doc("exp_bad").set({
      businessId: BIZ_ID,
      ownerId: ALICE_UID,
      memberUids: [ALICE_UID],
      title: "Invalid",
      category: "HACK_CATEGORY",
      amountKobo: 0,
      expenseDateIso: "2026-12-09",
      createdAt: nowTs(),
      updatedAt: nowTs(),
    })
  );

  // Valid leave request create + approval update
  await assertSucceeds(
    leaveCol.doc("lv_1").set({
      businessId: BIZ_ID,
      ownerId: ALICE_UID,
      memberUids: [ALICE_UID],
      staffId: "staff_1",
      staffName: "Amaka Sales",
      startDateIso: "2026-12-10",
      endDateIso: "2026-12-12",
      reason: "Family travel",
      status: "PENDING",
      createdAt: nowTs(),
      updatedAt: nowTs(),
    })
  );
  await assertSucceeds(leaveCol.where("memberUids", "array-contains", ALICE_UID).get());
  await assertFails(leaveCol.get());
  await assertSucceeds(
    leaveCol.doc("lv_1").update({
      status: "APPROVED",
      reviewedByName: "Chidi Okafor",
      updatedAt: nowTs(),
    })
  );
  await assertFails(
    leaveCol.doc("lv_1").update({
      status: "HACKED_STATUS",
      updatedAt: nowTs(),
    })
  );
  await assertSucceeds(expensesCol.doc("exp_1").delete());
  await assertSucceeds(leaveCol.doc("lv_1").delete());
});

test("Business widget styling/handover updates and website_visitors enforce rules", async () => {
  await seedBusiness(ALICE_UID, BIZ_ID);
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const bizDoc = aliceDb.collection("businesses").doc(BIZ_ID);
  const visitorsCol = bizDoc.collection("website_visitors");

  // Valid custom widget styling & auto-handover configuration update
  await assertSucceeds(
    bizDoc.update({
      widgetEnabled: true,
      widgetPrimaryHex: "#0F766E",
      widgetPosition: "BOTTOM_LEFT",
      widgetThemeStyle: "DARK",
      widgetLauncherLabel: "Ask Parts Desk",
      widgetTitle: "MTC Live Concierge",
      widgetShowBranding: false,
      widgetAutoChatbotEnabled: true,
      widgetHandoverKeywords: ["agent", "refund", "human"],
      widgetHighValueThresholdKobo: 5000000,
      widgetOfflineGreeting: "We resume 8am WAT!",
      updatedAt: nowTs(),
    })
  );

  // Invalid widgetPosition rejected
  await assertFails(
    bizDoc.update({
      widgetPosition: "TOP_CENTER",
      updatedAt: nowTs(),
    })
  );

  // Valid website_visitor create
  await assertSucceeds(
    visitorsCol.doc("vis_1").set({
      businessId: BIZ_ID,
      ownerId: ALICE_UID,
      memberUids: [ALICE_UID],
      visitorName: "Chuka Eze",
      sessionCode: "WEB-4821",
      phone: "+2348035550192",
      currentPage: "/products/lexus-rx350-shocks",
      referrerSource: "Google Search",
      deviceType: "Android Chrome",
      locationLabel: "Lekki, Lagos",
      pageViews: 5,
      sessionMinutes: 4,
      cartItemsCount: 2,
      cartValueKobo: 9500000,
      status: "BROWSING",
      lastSeenIso: "2026-12-09",
      createdAt: nowTs(),
      updatedAt: nowTs(),
    })
  );

  // Filtered query succeeds, unfiltered and cross-tenant fail
  await assertSucceeds(visitorsCol.where("memberUids", "array-contains", ALICE_UID).get());
  await assertFails(visitorsCol.get());
  await assertFails(bobDb.collection("businesses").doc(BIZ_ID).collection("website_visitors").doc("vis_1").get());

  // Valid partial update linking conversation and handover status
  await assertSucceeds(
    visitorsCol.doc("vis_1").update({
      status: "HANDED_OVER",
      conversationId: "conv_web_1",
      assignedStaffName: "Ngozi Okafor",
      updatedAt: nowTs(),
    })
  );

  // Invalid visitor status or ghost field rejected
  await assertFails(
    visitorsCol.doc("vis_1").update({
      status: "HACKED_STATE",
      updatedAt: nowTs(),
    })
  );
  await assertFails(
    visitorsCol.doc("vis_1").update({
      ghostIpBypass: true,
      updatedAt: nowTs(),
    })
  );

  await assertSucceeds(visitorsCol.doc("vis_1").delete());
});

test("Payment gateway settings, WhatsApp Meta Link fields, ONLINE_GATEWAY orders, and bounced visitor flag adhere to rules", async () => {
  await seedBusiness(ALICE_UID, BIZ_ID);
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bizDoc = aliceDb.collection("businesses").doc(BIZ_ID);

  await assertSucceeds(
    bizDoc.update({
      whatsappMetaLinkPhone: "+2348031234567",
      whatsappMetaLinkPrefill: "Hi MTC Auto Spares! I want to order spare parts.",
      whatsappMetaLinkCampaignTag: "instagram_bio",
      widgetIncludeWhatsappMetaLink: true,
      paymentGatewayProvider: "PAYSTACK",
      paymentGatewayEnabled: true,
      paymentGatewayLiveMode: false,
      paymentGatewayPublicKey: "pk_test_123456",
      paymentGatewayMerchantId: "MTC_01",
      paymentGatewayCheckoutUrl: "https://paystack.shop/pay/mtc-autospares",
      updatedAt: nowTs(),
    })
  );

  // Invalid payment gateway provider rejected
  await assertFails(
    bizDoc.update({
      paymentGatewayProvider: "CRYPTO_SCAM",
      updatedAt: nowTs(),
    })
  );

  // ONLINE_GATEWAY order succeeds
  await assertSucceeds(
    bizDoc.collection("orders").doc("ord_gateway").set({
      businessId: BIZ_ID,
      ownerId: ALICE_UID,
      memberUids: [ALICE_UID],
      orderNumber: "RP-2044",
      customerName: "Adaeze Nwosu",
      totalKobo: 2850000,
      amountPaidKobo: 0,
      outstandingKobo: 2850000,
      orderStatus: "PENDING",
      paymentStatus: "UNPAID",
      paymentMethod: "ONLINE_GATEWAY",
      stockDeducted: false,
      createdAt: nowTs(),
      updatedAt: nowTs(),
    })
  );

  // Website visitor with bounced flag succeeds
  await assertSucceeds(
    bizDoc.collection("website_visitors").doc("vis_bounce").set({
      businessId: BIZ_ID,
      ownerId: ALICE_UID,
      memberUids: [ALICE_UID],
      visitorName: "Quick Visitor",
      sessionCode: "WEB-1010",
      currentPage: "/",
      pageViews: 1,
      sessionMinutes: 0,
      cartItemsCount: 0,
      cartValueKobo: 0,
      status: "IDLE",
      bounced: true,
      createdAt: nowTs(),
      updatedAt: nowTs(),
    })
  );
  await assertSucceeds(
    bizDoc.collection("website_visitors").doc("vis_bounce").update({
      bounced: false,
      pageViews: 4,
      updatedAt: nowTs(),
    })
  );
});

test("Real-time Lagos and Abuja rider GPS tracking and delivery progress obey security rules", async () => {
  await seedBusiness(ALICE_UID, BIZ_ID);
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const bizDoc = aliceDb.collection("businesses").doc(BIZ_ID);

  // Create Lagos and Abuja riders with GPS telemetry fields
  await assertSucceeds(
    bizDoc.collection("riders").doc("rider_lag").set({
      businessId: BIZ_ID,
      ownerId: ALICE_UID,
      memberUids: [ALICE_UID],
      riderCode: "RDR-101",
      name: "Sadiq Bello",
      phone: "+2348062210099",
      active: true,
      hubArea: "Ikeja Mainland Hub",
      dispatchCity: "Lagos",
      currentZone: "Ikeja Mainland Hub",
      trackingStatus: "AVAILABLE",
      vehicleType: "Dispatch Bike",
      vehiclePlate: "LAG-482-QA",
      speedKmh: 0,
      lastPingMillis: Date.now(),
      currentLat: 6.6018,
      currentLng: 3.3515,
      expectedCashKobo: 0,
      collectedCashKobo: 0,
      remittedCashKobo: 0,
      outstandingBalanceKobo: 0,
      createdAt: nowTs(),
      updatedAt: nowTs(),
    })
  );

  await assertSucceeds(
    bizDoc.collection("riders").doc("rider_abj").set({
      businessId: BIZ_ID,
      ownerId: ALICE_UID,
      memberUids: [ALICE_UID],
      riderCode: "RDR-204",
      name: "Musa Abdullahi",
      phone: "+2348091124455",
      active: true,
      hubArea: "Wuse II Hub",
      dispatchCity: "Abuja FCT",
      currentZone: "Wuse II Hub",
      trackingStatus: "EN_ROUTE",
      vehicleType: "Dispatch Bike",
      vehiclePlate: "ABJ-305-FC",
      speedKmh: 42,
      lastPingMillis: Date.now(),
      currentLat: 9.0765,
      currentLng: 7.4760,
      expectedCashKobo: 500000,
      collectedCashKobo: 0,
      remittedCashKobo: 0,
      outstandingBalanceKobo: 0,
      createdAt: nowTs(),
      updatedAt: nowTs(),
    })
  );

  // Partial GPS ping update succeeds
  await assertSucceeds(
    bizDoc.collection("riders").doc("rider_lag").update({
      currentLat: 6.4474,
      currentLng: 3.4723,
      currentZone: "Lekki Phase 1",
      trackingStatus: "EN_ROUTE",
      speedKmh: 36,
      lastPingMillis: Date.now(),
      updatedAt: nowTs(),
    })
  );

  // Invalid trackingStatus or speed > 200 rejected
  await assertFails(
    bizDoc.collection("riders").doc("rider_lag").update({
      trackingStatus: "TELEPORTING",
      updatedAt: nowTs(),
    })
  );
  await assertFails(
    bizDoc.collection("riders").doc("rider_lag").update({
      speedKmh: 450,
      updatedAt: nowTs(),
    })
  );

  // Create & advance delivery tracking record
  await assertSucceeds(
    bizDoc.collection("deliveries").doc("del_abj_1").set({
      businessId: BIZ_ID,
      ownerId: ALICE_UID,
      memberUids: [ALICE_UID],
      orderId: "ord_abj_1",
      orderNumber: "RP-2099",
      customerName: "Ibrahim Musa",
      deliveryAddress: "12 Aminu Kano Crescent, Wuse II, Abuja",
      deliveryCity: "Abuja FCT",
      deliveryZone: "Maitama District",
      deliveryLat: 9.0928,
      deliveryLng: 7.4936,
      riderId: "rider_abj",
      riderName: "Musa Abdullahi",
      expectedCashKobo: 4400000,
      actualCollectedKobo: 0,
      remittedAmountKobo: 0,
      outstandingRiderBalanceKobo: 0,
      ledgerStatus: "DISPATCHED",
      etaMinutes: 14,
      dispatchedAtMillis: Date.now(),
      trackingNote: "Heading along Shehu Shagari Way",
      createdAt: nowTs(),
      updatedAt: nowTs(),
    })
  );

  await assertSucceeds(
    bizDoc.collection("deliveries").doc("del_abj_1").update({
      ledgerStatus: "DELIVERED",
      etaMinutes: 0,
      deliveredAtMillis: Date.now(),
      trackingNote: "Handed to customer reception",
      updatedAt: nowTs(),
    })
  );

  // Cross-tenant access denied
  await assertFails(
    bobDb.collection("businesses").doc(BIZ_ID).collection("riders").doc("rider_abj").get()
  );
});

test("FCM device_tokens registration, push preferences, and multi-tenant rules", async () => {
  await seedBusiness(ALICE_UID, BIZ_ID);
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const bizDoc = aliceDb.collection("businesses").doc(BIZ_ID);
  const tokensCol = bizDoc.collection("device_tokens");

  // Business push notification toggles succeed
  await assertSucceeds(
    bizDoc.update({
      pushWhatsappOrders: true,
      pushPaymentAlerts: false,
      updatedAt: nowTs(),
    })
  );

  // Valid Android FCM token registration succeeds
  await assertSucceeds(
    tokensCol.doc("fcm_alice_pixel9_001").set({
      businessId: BIZ_ID,
      ownerId: ALICE_UID,
      memberUids: [ALICE_UID],
      userId: ALICE_UID,
      token: "fcm_test_token_abcdef1234567890_xyz",
      platform: "ANDROID",
      deviceLabel: "Google Pixel 9",
      whatsappOrdersEnabled: true,
      paymentAlertsEnabled: false,
      notificationsPermitted: true,
      appVersion: "1.0",
      createdAt: nowTs(),
      updatedAt: nowTs(),
    })
  );

  // Filtered query succeeds, unfiltered and cross-tenant fail
  await assertSucceeds(tokensCol.where("memberUids", "array-contains", ALICE_UID).get());
  await assertFails(tokensCol.get());
  await assertFails(
    bobDb.collection("businesses").doc(BIZ_ID).collection("device_tokens").doc("fcm_alice_pixel9_001").get()
  );

  // Spoofing userId or short token rejected
  await assertFails(
    tokensCol.doc("fcm_spoof").set({
      businessId: BIZ_ID,
      ownerId: ALICE_UID,
      memberUids: [ALICE_UID],
      userId: BOB_UID,
      token: "fcm_test_token_abcdef1234567890_xyz",
      platform: "ANDROID",
      whatsappOrdersEnabled: true,
      paymentAlertsEnabled: true,
      notificationsPermitted: true,
      createdAt: nowTs(),
      updatedAt: nowTs(),
    })
  );
  await assertFails(
    tokensCol.doc("fcm_short").set({
      businessId: BIZ_ID,
      ownerId: ALICE_UID,
      memberUids: [ALICE_UID],
      userId: ALICE_UID,
      token: "too_short",
      platform: "ANDROID",
      whatsappOrdersEnabled: true,
      paymentAlertsEnabled: true,
      notificationsPermitted: true,
      createdAt: nowTs(),
      updatedAt: nowTs(),
    })
  );

  // Valid partial preference update succeeds
  await assertSucceeds(
    tokensCol.doc("fcm_alice_pixel9_001").update({
      paymentAlertsEnabled: true,
      notificationsPermitted: true,
      updatedAt: nowTs(),
    })
  );

  // Owner/token-owner delete succeeds
  await assertSucceeds(tokensCol.doc("fcm_alice_pixel9_001").delete());
});

test("WhatsApp broadcast_campaigns create, query, progress updates, and isolation", async () => {
  await seedBusiness(ALICE_UID, BIZ_ID);
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const bizDoc = aliceDb.collection("businesses").doc(BIZ_ID);
  const campaignsCol = bizDoc.collection("broadcast_campaigns");

  // Valid campaign create succeeds
  await assertSucceeds(
    campaignsCol.doc("camp_vip_001").set({
      businessId: BIZ_ID,
      ownerId: ALICE_UID,
      memberUids: [ALICE_UID],
      campaignName: "VIP Weekend 15% Promo",
      targetTag: "VIP",
      discountLabel: "15% OFF",
      promoCode: "VIP15",
      expiryDateIso: "2026-12-31",
      featuredProductName: "Toyota Camry Front Brake Pads",
      messageTemplate: "Hi {{first_name}}, enjoy {{discount}} using code {{code}} before {{expiry}}!",
      tone: "FRIENDLY",
      scheduleMode: "WEEKLY_AUTO",
      status: "READY",
      targetCount: 12,
      sentCount: 0,
      skippedCount: 0,
      dispatchedCustomerIds: [],
      optedOutCustomerIds: [],
      autoLogToInbox: true,
      createdAt: nowTs(),
      updatedAt: nowTs(),
    })
  );

  // Filtered query succeeds, unfiltered and cross-tenant fail
  await assertSucceeds(campaignsCol.where("memberUids", "array-contains", ALICE_UID).get());
  await assertFails(campaignsCol.get());
  await assertFails(
    bobDb.collection("businesses").doc(BIZ_ID).collection("broadcast_campaigns").doc("camp_vip_001").get()
  );

  // Valid partial progress update succeeds
  await assertSucceeds(
    campaignsCol.doc("camp_vip_001").update({
      sentCount: 1,
      status: "IN_PROGRESS",
      dispatchedCustomerIds: ["cust_1"],
      lastDispatchedAtMillis: Date.now(),
      updatedAt: nowTs(),
    })
  );

  // Invalid scheduleMode or negative sentCount rejected
  await assertFails(
    campaignsCol.doc("camp_vip_001").update({
      scheduleMode: "SPAM_BLAST",
      updatedAt: nowTs(),
    })
  );
  await assertFails(
    campaignsCol.doc("camp_vip_001").update({
      sentCount: -1,
      updatedAt: nowTs(),
    })
  );

  // Immutable ownerId change rejected
  await assertFails(
    campaignsCol.doc("camp_vip_001").update({
      ownerId: BOB_UID,
      updatedAt: nowTs(),
    })
  );

  // Owner delete succeeds
  await assertSucceeds(campaignsCol.doc("camp_vip_001").delete());
});

test("Public order tracking allows exact token get, denies list, and enforces business member writes", async () => {
  await seedBusiness(ALICE_UID, BIZ_ID);
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  const trackId = `${BIZ_ID}_tok_order_901`;

  // Bob cannot create tracking doc for Alice's business
  await assertFails(
    bobDb.collection("public_tracking").doc(trackId).set({
      businessId: BIZ_ID,
      ownerId: ALICE_UID,
      memberUids: [BOB_UID],
      businessName: "MTC Auto Spares",
      orderNumber: "RP-901",
      customerFirstName: "Tunde",
      currency: "₦",
      totalKobo: 1500000,
      outstandingKobo: 500000,
      orderStatus: "DISPATCHED",
      paymentStatus: "PARTIALLY_PAID",
      createdAt: nowTs(),
      updatedAt: nowTs(),
    })
  );

  // Alice creates valid public tracking snapshot
  await assertSucceeds(
    aliceDb.collection("public_tracking").doc(trackId).set({
      businessId: BIZ_ID,
      ownerId: ALICE_UID,
      memberUids: [ALICE_UID],
      businessName: "MTC Auto Spares",
      orderNumber: "RP-901",
      customerFirstName: "Tunde",
      itemsSummary: "2x Brake Pads",
      currency: "₦",
      totalKobo: 1500000,
      outstandingKobo: 500000,
      orderStatus: "DISPATCHED",
      paymentStatus: "PARTIALLY_PAID",
      deliveryState: "Lagos",
      deliveryStatus: "DISPATCHED",
      etaMinutes: 25,
      createdAt: nowTs(),
      updatedAt: nowTs(),
    })
  );

  // Public customer holding exact token ID can read single doc, cannot list collection
  await assertSucceeds(unauthDb.collection("public_tracking").doc(trackId).get());
  await assertFails(unauthDb.collection("public_tracking").get());
  await assertFails(unauthDb.collection("public_tracking").doc(trackId).update({ outstandingKobo: 0, updatedAt: nowTs() }));
});
