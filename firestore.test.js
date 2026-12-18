const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const ALICE_UID = "alice_farmer_123";
const BOB_UID = "bob_farmer_456";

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

function validProfile(uid) {
  const now = new Date(Date.now() - 2000);
  return {
    userId: uid,
    farmerName: "रामेश्वर किसान",
    phone: "9839112233",
    languageCode: "hi",
    state: "उत्तर प्रदेश",
    district: "लखनऊ",
    block: "बख्शी का तालाब",
    panchayat: "चंद्रिका देवी",
    village: "कठवारा",
    latitude: 26.995,
    longitude: 80.892,
    createdAt: now,
    updatedAt: now,
  };
}

function validListing(uid) {
  const now = new Date(Date.now() - 2000);
  return {
    userId: uid,
    titleHi: "महिंद्रा ट्रैक्टर",
    titleEn: "Mahindra Tractor",
    categoryId: "MACHINERY",
    modeId: "SELL",
    priceRupees: 350000,
    priceUnitHi: "कुल कीमत",
    quantityHi: "1 नग",
    descriptionHi: "अच्छी हालत में",
    sellerName: "रामेश्वर किसान",
    phone: "9839112233",
    state: "उत्तर प्रदेश",
    district: "लखनऊ",
    block: "बख्शी का तालाब",
    panchayat: "चंद्रिका देवी",
    village: "कठवारा",
    latitude: 26.995,
    longitude: 80.892,
    drawableKey: "img_tractor_sample",
    photoUris: ["content://media/photo1.jpg"],
    sold: false,
    moderationStatus: "APPROVED",
    moderationReason: "",
    createdAt: now,
    updatedAt: now,
  };
}

test("Unauthenticated user: cannot read or write profiles, listings, saved_listings, or doctor_logs", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).get());
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).set(validProfile(ALICE_UID)));
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).collection("listings").get());
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).collection("saved_listings").get());
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).collection("doctor_logs").get());
});

test("Authenticated owner: valid profile create and partial update succeed; ghost fields & createdAt mutation fail", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const profileRef = aliceDb.collection("users").doc(ALICE_UID);

  await assertSucceeds(profileRef.set(validProfile(ALICE_UID)));
  await assertSucceeds(profileRef.get());

  await assertSucceeds(
    profileRef.update({
      languageCode: "en",
      village: "अचरामऊ",
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Reject ghost field
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      isAdmin: true,
      updatedAt: new Date(Date.now() - 400),
    })
  );

  // Reject createdAt mutation
  await assertFails(
    profileRef.update({
      createdAt: new Date(Date.now() - 300),
      updatedAt: new Date(Date.now() - 300),
    })
  );
});

test("Cross-user isolation: Bob cannot read, list, create, update, or delete Alice's PII or listings", async () => {
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    const db = ctx.firestore();
    await db.collection("users").doc(ALICE_UID).set(validProfile(ALICE_UID));
    await db.collection("users").doc(ALICE_UID).collection("listings").doc("ad_1").set(validListing(ALICE_UID));
  });

  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  await assertFails(bobDb.collection("users").doc(ALICE_UID).get());
  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("listings").get());
  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("listings").doc("ad_1").get());
  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).collection("listings").doc("ad_1").update({
      sold: true,
      updatedAt: new Date(Date.now() - 500),
    })
  );
  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("listings").doc("ad_1").delete());
});

test("Authenticated owner: listing CRUD, sold toggle, saved_listings, and doctor_logs succeed; invalid payloads fail", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const listingsCol = aliceDb.collection("users").doc(ALICE_UID).collection("listings");

  // List empty subcollection must succeed
  await assertSucceeds(listingsCol.get());

  // Create listing (no @DocumentId 'id' field)
  await assertSucceeds(listingsCol.doc("ad_1").set(validListing(ALICE_UID)));

  // Reject listing with forbidden 'id' field
  await assertFails(
    listingsCol.doc("ad_2").set({
      ...validListing(ALICE_UID),
      id: "ad_2",
    })
  );

  // Partial update toggling sold status and moderation status
  await assertSucceeds(
    listingsCol.doc("ad_1").update({
      sold: true,
      moderationStatus: "PENDING",
      moderationReason: "Pending review",
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Reject invalid moderationStatus enum
  await assertFails(
    listingsCol.doc("ad_1").update({
      moderationStatus: "BYPASSED",
      updatedAt: new Date(Date.now() - 450),
    })
  );

  // Saved listing bookmark
  const savedCol = aliceDb.collection("users").doc(ALICE_UID).collection("saved_listings");
  await assertSucceeds(savedCol.get());
  await assertSucceeds(
    savedCol.doc("sample_tractor_1").set({
      userId: ALICE_UID,
      listingId: "sample_tractor_1",
      createdAt: new Date(Date.now() - 500),
    })
  );

  // Doctor log create & list
  const doctorCol = aliceDb.collection("users").doc(ALICE_UID).collection("doctor_logs");
  await assertSucceeds(doctorCol.get());
  await assertSucceeds(
    doctorCol.doc("log_1").set({
      userId: ALICE_UID,
      targetType: "CROP",
      diseaseName: "पत्ती झुलसा रोग",
      cause: "फफूंद संक्रमण",
      medicineAndDosage: "मैंकोज़ेब 2 ग्राम प्रति लीटर पानी",
      preventionTip: "खेत में जल निकासी रखें",
      urgency: "मध्यम",
      createdAt: new Date(Date.now() - 500),
    })
  );

  // Delete listing
  await assertSucceeds(listingsCol.doc("ad_1").delete());
});
