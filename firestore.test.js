const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const ALICE_UID = "alice_123";
const BOB_UID = "bob_456";
const [emulatorHost, emulatorPortStr] = (
  process.env.FIRESTORE_EMULATOR_HOST || "127.0.0.1:8085"
).split(":");
const emulatorPort = parseInt(emulatorPortStr, 10);

function validPerfumePayload(userId, created = new Date(Date.now() - 10000)) {
  return {
    userId,
    house: "Amouage",
    name: "Decision",
    climate: "VERSATILE",
    year: 2025,
    perfumer: "Quentin Bisch",
    concentration: "Eau de Parfum",
    family: "Woody Aromatic",
    topNotes: ["Pink Pepper", "Bergamot", "Cardamom"],
    heartNotes: ["Frankincense", "Juniper Berries", "Myrrh"],
    baseNotes: ["Patchouli", "Atlas Cedar", "Vanilla"],
    accordTags: ["Woody:95", "Amber:85", "Warm Spicy:80"],
    longevity: 8,
    sillage: 7,
    timeOfDay: "ANY",
    occasions: ["Office", "Date Night", "Formal"],
    visualGroup: "VERSATILE",
    accentHueHex: "#B8934A",
    referenceSource: "Fragrantica / Parfumo",
    wearCount: 0,
    favorite: true,
    userNotes: "Crisp resinous opening.",
    createdAt: created,
    updatedAt: created,
  };
}

function validScenarioPayload(userId, created = new Date(Date.now() - 10000)) {
  return {
    userId,
    name: "Party",
    description: "Bold evening presence that can override climate.",
    iconKey: "celebration",
    overrideClimate: true,
    preferredClimates: ["COOL", "VERSATILE", "WARM"],
    sillageMin: 6,
    sillageMax: 10,
    includedAccords: ["Amber", "Oud", "Vanilla", "Sweet"],
    excludedAccords: [],
    custom: false,
    createdAt: created,
    updatedAt: created,
  };
}

function validWearLogPayload(userId, created = new Date(Date.now() - 5000)) {
  return {
    userId,
    bottleId: "amouage_jubilation_xxv",
    bottleName: "Jubilation XXV",
    house: "Amouage",
    scenarioName: "Party",
    climate: "WARM",
    wasOverride: true,
    note: "Worn indoors for rooftop celebration.",
    createdAt: created,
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
  const unauth = testEnv.unauthenticatedContext().firestore();
  await assertFails(unauth.collection("users").doc(ALICE_UID).collection("perfumes").get());
  await assertFails(
    unauth.collection("users").doc(ALICE_UID).collection("perfumes").doc("amouage_decision").set(validPerfumePayload(ALICE_UID))
  );
  await assertFails(unauth.collection("users").doc(ALICE_UID).collection("scenarios").get());
  await assertFails(unauth.collection("users").doc(ALICE_UID).collection("wearLogs").get());
});

test("Owner can create, list, partially update, and delete perfumes while blocking invalid mutations", async () => {
  const alice = testEnv.authenticatedContext(ALICE_UID).firestore();
  const col = alice.collection("users").doc(ALICE_UID).collection("perfumes");
  await assertSucceeds(col.doc("amouage_decision").set(validPerfumePayload(ALICE_UID)));
  await assertSucceeds(col.get());

  // Partial update mirroring Kotlin repository (climate + favorite + userNotes + wearCount + lastWornAt)
  await assertSucceeds(
    col.doc("amouage_decision").update({
      climate: "COOL",
      favorite: false,
      wearCount: 1,
      lastWornAt: new Date(Date.now() - 1000),
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Reject ghost field
  await assertFails(
    col.doc("amouage_decision").update({
      ghostField: "bad",
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Reject immutable createdAt mutation
  await assertFails(
    col.doc("amouage_decision").update({
      createdAt: new Date(Date.now() - 500),
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Reject @DocumentId 'id' inside create map
  await assertFails(
    col.doc("extra_id_bottle").set({
      id: "extra_id_bottle",
      ...validPerfumePayload(ALICE_UID),
    })
  );

  // Reject future timestamp
  await assertFails(
    col.doc("future_bottle").set(validPerfumePayload(ALICE_UID, new Date(Date.now() + 60000)))
  );

  await assertSucceeds(col.doc("amouage_decision").delete());
});

test("Cross-user access is strictly denied across perfumes, scenarios, and wearLogs", async () => {
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    const db = ctx.firestore();
    await db.collection("users").doc(BOB_UID).collection("perfumes").doc("bob_bottle").set(validPerfumePayload(BOB_UID));
    await db.collection("users").doc(BOB_UID).collection("scenarios").doc("party").set(validScenarioPayload(BOB_UID));
    await db.collection("users").doc(BOB_UID).collection("wearLogs").doc("log_1").set(validWearLogPayload(BOB_UID));
  });

  const alice = testEnv.authenticatedContext(ALICE_UID).firestore();
  await assertFails(alice.collection("users").doc(BOB_UID).collection("perfumes").get());
  await assertFails(alice.collection("users").doc(BOB_UID).collection("perfumes").doc("bob_bottle").get());
  await assertFails(alice.collection("users").doc(BOB_UID).collection("perfumes").doc("bob_bottle").update({ climate: "WARM" }));
  await assertFails(alice.collection("users").doc(BOB_UID).collection("scenarios").doc("party").get());
  await assertFails(alice.collection("users").doc(BOB_UID).collection("wearLogs").doc("log_1").delete());
});

test("Owner can manage scenarios and create/delete immutable wear logs", async () => {
  const alice = testEnv.authenticatedContext(ALICE_UID).firestore();
  const scenarios = alice.collection("users").doc(ALICE_UID).collection("scenarios");
  const logs = alice.collection("users").doc(ALICE_UID).collection("wearLogs");

  await assertSucceeds(scenarios.doc("party").set(validScenarioPayload(ALICE_UID)));
  await assertSucceeds(
    scenarios.doc("party").update({
      overrideClimate: false,
      updatedAt: new Date(Date.now() - 1000),
    })
  );
  // Reject invalid sillage range
  await assertFails(
    scenarios.doc("party").update({
      sillageMin: 9,
      sillageMax: 4,
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  await assertSucceeds(logs.doc("log_1").set(validWearLogPayload(ALICE_UID)));
  await assertSucceeds(logs.orderBy("createdAt", "desc").get());
  // Wear logs are immutable (no updates)
  await assertFails(logs.doc("log_1").update({ note: "tampered" }));
  await assertSucceeds(logs.doc("log_1").delete());
});
