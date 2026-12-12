const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const ALICE_UID = "alice_store_1";
const BOB_UID = "bob_store_2";

const [emulatorHost, emulatorPortStr] = (process.env.FIRESTORE_EMULATOR_HOST || "127.0.0.1:8085").split(":");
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

function buildProductPayload(uid, overrides = {}) {
  const now = new Date(Date.now() - 5000);
  return {
    userId: uid,
    sku: "SKU-001",
    shortName: "Leche",
    fullName: "Leche entera 1L",
    category: "Lácteos",
    iconKey: "milk",
    stock: 20,
    minStock: 6,
    maxCapacity: 25,
    salePrice: 1.5,
    costPrice: 1.05,
    soldUnits: 32,
    revenueTotal: 48.0,
    profitTotal: 14.4,
    createdAt: now,
    updatedAt: now,
    ...overrides,
  };
}

function buildDailyStatsPayload(uid, overrides = {}) {
  const now = new Date(Date.now() - 5000);
  return {
    userId: uid,
    salesTotal: 120.0,
    profitTotal: 35.0,
    purchaseOrdersCount: 3,
    purchasesTotal: 85.0,
    slot9: 22.0,
    slot12: 30.0,
    slot15: 32.0,
    slot18: 36.0,
    createdAt: now,
    updatedAt: now,
    ...overrides,
  };
}

test("Unauthenticated user: cannot read or write store data", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).collection("products").get());
  await assertFails(
    unauthDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("products")
      .doc("prod_leche")
      .set(buildProductPayload(ALICE_UID))
  );
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).collection("dailyStats").doc("today").get());
});

test("Owner: valid product, movement, and dailyStats batch create & partial updates succeed", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const prodRef = aliceDb.collection("users").doc(ALICE_UID).collection("products").doc("prod_leche");
  const statsRef = aliceDb.collection("users").doc(ALICE_UID).collection("dailyStats").doc("today");
  const movRef = aliceDb.collection("users").doc(ALICE_UID).collection("movements").doc("mov_1");

  await assertSucceeds(prodRef.set(buildProductPayload(ALICE_UID)));
  await assertSucceeds(statsRef.set(buildDailyStatsPayload(ALICE_UID)));
  await assertSucceeds(
    movRef.set({
      userId: ALICE_UID,
      productId: "prod_leche",
      productName: "Leche",
      type: "VOICE_SALE",
      label: "Venta por voz",
      timeLabel: "Hoy · 10:24",
      quantityDelta: -2,
      amount: 3.0,
      profit: 0.9,
      createdAt: new Date(Date.now() - 1000),
    })
  );

  // Partial sale update
  await assertSucceeds(
    prodRef.update({
      stock: 18,
      soldUnits: 34,
      revenueTotal: 51.0,
      profitTotal: 15.3,
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Partial purchase update
  await assertSucceeds(
    prodRef.update({
      stock: 28,
      updatedAt: new Date(Date.now() - 200),
    })
  );

  // Partial dailyStats sale update
  await assertSucceeds(
    statsRef.update({
      salesTotal: 123.0,
      profitTotal: 35.9,
      slot18: 39.0,
      updatedAt: new Date(Date.now() - 100),
    })
  );

  // Partial dailyStats purchase update
  await assertSucceeds(
    statsRef.update({
      purchaseOrdersCount: 4,
      purchasesTotal: 95.5,
      updatedAt: new Date(Date.now() - 50),
    })
  );

  // Owner list queries succeed
  await assertSucceeds(aliceDb.collection("users").doc(ALICE_UID).collection("products").get());
  await assertSucceeds(aliceDb.collection("users").doc(ALICE_UID).collection("movements").get());
  await assertSucceeds(aliceDb.collection("users").doc(ALICE_UID).collection("dailyStats").get());
});

test("Security bounds: reject ghost fields, @DocumentId id field, immutable changes, future timestamps, and orphaned movements", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const prodRef = aliceDb.collection("users").doc(ALICE_UID).collection("products").doc("prod_leche");
  await assertSucceeds(prodRef.set(buildProductPayload(ALICE_UID)));

  // Reject ghost field
  await assertFails(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("products")
      .doc("prod_ghost")
      .set(buildProductPayload(ALICE_UID, { isVerified: true }))
  );

  // Reject @DocumentId 'id' inside payload
  await assertFails(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("products")
      .doc("prod_with_id")
      .set(buildProductPayload(ALICE_UID, { id: "prod_with_id" }))
  );

  // Reject immutable createdAt or sku update
  await assertFails(
    prodRef.update({
      sku: "SKU-999",
      updatedAt: new Date(Date.now() - 100),
    })
  );
  await assertFails(
    prodRef.update({
      createdAt: new Date(Date.now() - 100),
      updatedAt: new Date(Date.now() - 100),
    })
  );

  // Reject tampered future timestamp
  await assertFails(
    prodRef.update({
      stock: 19,
      updatedAt: new Date(Date.now() + 60000),
    })
  );

  // Reject negative stock
  await assertFails(
    prodRef.update({
      stock: -1,
      updatedAt: new Date(Date.now() - 100),
    })
  );

  // Reject orphaned movement referencing missing productId
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("movements").doc("mov_orphan").set({
      userId: ALICE_UID,
      productId: "non_existent_prod",
      productName: "Ghost",
      type: "PURCHASE",
      label: "Compra registrada",
      timeLabel: "Hoy · 09:00",
      quantityDelta: 5,
      amount: 5.0,
      profit: 0.0,
      createdAt: new Date(Date.now() - 1000),
    })
  );
});

test("Cross-user isolation: Bob cannot read or modify Alice's store", async () => {
  await testEnv.withSecurityRulesDisabled(async (context) => {
    await context
      .firestore()
      .collection("users")
      .doc(ALICE_UID)
      .collection("products")
      .doc("prod_leche")
      .set(buildProductPayload(ALICE_UID));
  });

  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("products").get());
  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("products").doc("prod_leche").get());
  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).collection("products").doc("prod_leche").update({
      stock: 0,
      updatedAt: new Date(Date.now() - 100),
    })
  );
  await assertFails(
    bobDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("products")
      .doc("prod_bob")
      .set(buildProductPayload(BOB_UID))
  );
});
