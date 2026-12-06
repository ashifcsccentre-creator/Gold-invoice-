const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const ALICE_UID = "alice_gold_shop";
const BOB_UID = "bob_other_shop";

const [emulatorHost, emulatorPortStr] = (process.env.FIRESTORE_EMULATOR_HOST || "127.0.0.1:8085").split(":");
const emulatorPort = parseInt(emulatorPortStr, 10);

function validShopProfile(uid, ts) {
  return {
    userId: uid,
    shopName: "RIJU JEWELLERS",
    tagline: "Gold | Silver",
    founderName: "MORSALIM HOQUE",
    address: "BASUDE PUR, CHACHANDA, SAMSERGANJ, MSD",
    phone: "8167466070",
    email: "riju.jewellers@example.com",
    gstin: "19AIVPH0431M1ZV",
    hallmarkRegNo: "HM/C-5190911316",
    invoicePrefix: "SB-",
    nextInvoiceNumber: 5188,
    defaultCgstRate: 1.5,
    defaultSgstRate: 1.5,
    defaultIgstRate: 0.0,
    defaultGold24kRate: 12500.0,
    defaultGold22kRate: 11500.0,
    defaultSilverRate: 110.0,
    createdAt: ts,
    updatedAt: ts,
  };
}

function validClientProfile(uid, ts) {
  return {
    userId: uid,
    name: "NAJMINA AKTARI",
    phone: "9832170084",
    email: "najmina@example.com",
    address: "BHABANIBATI, MURSHIDABAD",
    cityPin: "BHABANIBATI - 742224",
    gstin: "NA",
    pan: "",
    aadhar: "",
    notes: "Regular 22K buyer",
    createdAt: ts,
    updatedAt: ts,
  };
}

function validTaxPreset(uid, ts) {
  return {
    userId: uid,
    name: "Standard Bullion & Jewellery GST (3%)",
    cgstRate: 1.5,
    sgstRate: 1.5,
    igstRate: 0.0,
    defaultPreset: true,
    createdAt: ts,
    updatedAt: ts,
  };
}

function validInvoice(uid, ts) {
  return {
    userId: uid,
    invoiceNumber: "SB-5187",
    invoiceDateEpochMs: Date.now() - 2000,
    invoiceDateDisplay: "10/12/2026",
    transactionType: "SALE",
    client: {
      clientId: "client_1",
      name: "NAJMINA AKTARI",
      phone: "9832170084",
      email: "najmina@example.com",
      address: "BHABANIBATI, MURSHIDABAD",
      cityPin: "BHABANIBATI - 742224",
      gstin: "NA",
      pan: "",
      aadhar: "",
    },
    shop: {
      name: "RIJU JEWELLERS",
      tagline: "Gold | Silver",
      founder: "MORSALIM HOQUE",
      address: "BASUDE PUR, CHACHANDA, SAMSERGANJ, MSD",
      phone: "8167466070",
      email: "riju.jewellers@example.com",
      gstin: "19AIVPH0431M1ZV",
      hallmarkRegNo: "HM/C-5190911316",
    },
    items: [
      {
        pcs: 1,
        particulars: "EARING",
        purity: "22K",
        huid: "5VNEEH",
        grossWeightGrams: 1.29,
        netWeightGrams: 1.29,
        ratePerGram: 11500.0,
        makingCharges: 1300.0,
        lineTotal: 16135.0,
      },
    ],
    totals: {
      totalPieces: 1,
      totalGrossWeightGrams: 1.29,
      totalNetWeightGrams: 1.29,
      totalMakingCharges: 1300.0,
      grossAmount: 16135.0,
      cgstRate: 1.5,
      sgstRate: 1.5,
      igstRate: 0.0,
      cgstAmount: 242.03,
      sgstAmount: 242.03,
      igstAmount: 0.0,
      subTotal: 16619.06,
      lessUrd: 0.0,
      lessDiscount: 19.0,
      lessAdvance: 0.0,
      roundOff: -0.06,
      netPayable: 16600.0,
      amountReceived: 10000.0,
      amountDue: 6600.0,
    },
    paymentMode: "By Cash/Online",
    narration: "TOFS",
    urdDocNo: "",
    electronicRefNo: "",
    amountInWords: "Rupees Sixteen Thousand Six Hundred Only",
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
  if (testEnv) {
    await testEnv.cleanup();
  }
});

beforeEach(async () => {
  if (testEnv) {
    await testEnv.clearFirestore();
  }
});

test("Unauthenticated users cannot read or write any GoldLedger collection", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  const ts = new Date(Date.now() - 2000);
  await assertFails(unauthDb.collection(`users/${ALICE_UID}/clients`).get());
  await assertFails(unauthDb.collection(`users/${ALICE_UID}/invoices`).get());
  await assertFails(unauthDb.collection(`users/${ALICE_UID}/taxPresets`).get());
  await assertFails(unauthDb.collection(`users/${ALICE_UID}/shopProfiles`).get());
  await assertFails(
    unauthDb.collection(`users/${ALICE_UID}/clients`).doc("c1").set(validClientProfile(ALICE_UID, ts))
  );
  await assertFails(
    unauthDb.collection(`users/${ALICE_UID}/invoices`).doc("inv1").set(validInvoice(ALICE_UID, ts))
  );
});

test("Owner can create, update, list, and delete ShopProfile, ClientProfile, and TaxPreset", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const created = new Date(Date.now() - 10000);
  const updated = new Date(Date.now() - 1000);

  await assertSucceeds(
    aliceDb.collection(`users/${ALICE_UID}/shopProfiles`).doc("default").set(validShopProfile(ALICE_UID, created))
  );
  await assertSucceeds(
    aliceDb.collection(`users/${ALICE_UID}/shopProfiles`).doc("default").update({
      defaultGold24kRate: 12650.0,
      nextInvoiceNumber: 5189,
      updatedAt: updated,
    })
  );

  await assertSucceeds(
    aliceDb.collection(`users/${ALICE_UID}/clients`).doc("client_1").set(validClientProfile(ALICE_UID, created))
  );
  await assertSucceeds(
    aliceDb.collection(`users/${ALICE_UID}/clients`).doc("client_1").update({
      phone: "9832170085",
      updatedAt: updated,
    })
  );
  await assertSucceeds(aliceDb.collection(`users/${ALICE_UID}/clients`).get());

  await assertSucceeds(
    aliceDb.collection(`users/${ALICE_UID}/taxPresets`).doc("preset_1").set(validTaxPreset(ALICE_UID, created))
  );
  await assertSucceeds(
    aliceDb.collection(`users/${ALICE_UID}/taxPresets`).doc("preset_1").update({
      cgstRate: 0.0,
      sgstRate: 0.0,
      igstRate: 3.0,
      updatedAt: updated,
    })
  );
  await assertSucceeds(aliceDb.collection(`users/${ALICE_UID}/taxPresets`).doc("preset_1").delete());
});

test("Owner can create, update, and list BullionInvoice; rejects @DocumentId id key, future timestamps, empty items, and immutable field tampering", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const created = new Date(Date.now() - 10000);
  const updated = new Date(Date.now() - 1000);

  await assertSucceeds(
    aliceDb.collection(`users/${ALICE_UID}/invoices`).doc("inv_5187").set(validInvoice(ALICE_UID, created))
  );

  // Partial payment update mirroring invoice payment update
  const inv = validInvoice(ALICE_UID, created);
  await assertSucceeds(
    aliceDb.collection(`users/${ALICE_UID}/invoices`).doc("inv_5187").update({
      totals: { ...inv.totals, amountReceived: 16600.0, amountDue: 0.0 },
      updatedAt: updated,
    })
  );

  // List query matching repository
  await assertSucceeds(aliceDb.collection(`users/${ALICE_UID}/invoices`).get());

  // Reject @DocumentId "id" inside body
  const withId = { ...validInvoice(ALICE_UID, created), id: "inv_bad" };
  await assertFails(aliceDb.collection(`users/${ALICE_UID}/invoices`).doc("inv_bad").set(withId));

  // Reject future timestamp
  const futureInv = validInvoice(ALICE_UID, new Date(Date.now() + 60000));
  await assertFails(aliceDb.collection(`users/${ALICE_UID}/invoices`).doc("inv_future").set(futureInv));

  // Reject empty items array
  const emptyItemsInv = { ...validInvoice(ALICE_UID, created), items: [] };
  await assertFails(aliceDb.collection(`users/${ALICE_UID}/invoices`).doc("inv_empty").set(emptyItemsInv));

  // Reject invalid transactionType
  const badTypeInv = { ...validInvoice(ALICE_UID, created), transactionType: "INVALID" };
  await assertFails(aliceDb.collection(`users/${ALICE_UID}/invoices`).doc("inv_type").set(badTypeInv));

  // Reject immutable createdAt update
  await assertFails(
    aliceDb.collection(`users/${ALICE_UID}/invoices`).doc("inv_5187").update({
      createdAt: updated,
      updatedAt: updated,
    })
  );

  // Reject shadow ghost field
  await assertFails(
    aliceDb.collection(`users/${ALICE_UID}/invoices`).doc("inv_5187").update({
      ghostField: "hack",
      updatedAt: updated,
    })
  );
});

test("Cross-user isolation: Bob cannot read, list, update, or delete Alice's records", async () => {
  const created = new Date(Date.now() - 10000);
  await testEnv.withSecurityRulesDisabled(async (context) => {
    const db = context.firestore();
    await db.collection(`users/${ALICE_UID}/clients`).doc("c_alice").set(validClientProfile(ALICE_UID, created));
    await db.collection(`users/${ALICE_UID}/invoices`).doc("inv_alice").set(validInvoice(ALICE_UID, created));
  });

  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  await assertFails(bobDb.collection(`users/${ALICE_UID}/clients`).doc("c_alice").get());
  await assertFails(bobDb.collection(`users/${ALICE_UID}/clients`).get());
  await assertFails(bobDb.collection(`users/${ALICE_UID}/invoices`).doc("inv_alice").get());
  await assertFails(bobDb.collection(`users/${ALICE_UID}/invoices`).get());
  await assertFails(
    bobDb.collection(`users/${ALICE_UID}/invoices`).doc("inv_alice").update({
      narration: "Hijacked",
      updatedAt: new Date(Date.now() - 1000),
    })
  );
  await assertFails(bobDb.collection(`users/${ALICE_UID}/invoices`).doc("inv_alice").delete());
});
