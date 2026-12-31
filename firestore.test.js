const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const ALICE = "alice_uid_123";
const BOB = "bob_uid_456";
const [emulatorHost, emulatorPortStr] = (process.env.FIRESTORE_EMULATOR_HOST || "127.0.0.1:8085").split(":");
const emulatorPort = parseInt(emulatorPortStr, 10);

let testEnv;

before(async () => {
  const rules = fs.readFileSync("./firestore.rules", "utf8");
  testEnv = await initializeTestEnvironment({
    projectId: PROJECT_ID,
    firestore: { rules, host: emulatorHost, port: emulatorPort },
  });
});

after(async () => {
  if (testEnv) await testEnv.cleanup();
});

beforeEach(async () => {
  if (testEnv) await testEnv.clearFirestore();
});

function samplePrediction(uid) {
  const now = new Date(Date.now() - 2000);
  return {
    userId: uid,
    fixtureId: "fix_100",
    homeTeam: "Arsenal",
    awayTeam: "Chelsea",
    leagueName: "Premier League",
    marketKey: "1X2",
    marketName: "Match Result",
    selectionKey: "1",
    selectionLabel: "Home Win",
    originalProbability: 0.58,
    fairOdds: 1.72,
    originalOdds: 1.85,
    originalEv: 0.073,
    predictionConfidence: 76,
    dataConfidence: 84,
    dataSources: "ESPN",
    modelVersion: "DC-Poisson-MC-v2.1",
    settlement: "PENDING",
    kickoffUtc: Date.now() + 3600000,
    createdAt: now,
    updatedAt: now,
  };
}

function sampleSlip(uid) {
  const now = new Date(Date.now() - 2000);
  return {
    userId: uid,
    dateKey: "2026-12-31",
    tier: "SAFE",
    version: 1,
    combinedOdds: 1.62,
    combinedProbability: 0.62,
    simulation: true,
    noBet: false,
    tracked: true,
    simulatedStake: 10.0,
    earliestKickoffUtc: Date.now() + 7200000,
    selections: [{ fixtureId: "fix_100", selectionLabel: "Home Win", oddsUsed: 1.62 }],
    createdAt: now,
    updatedAt: now,
  };
}

test("Unauthenticated users cannot read or write predictions or slips", async () => {
  const db = testEnv.unauthenticatedContext().firestore();
  await assertFails(db.collection(`users/${ALICE}/predictions`).get());
  await assertFails(db.collection(`users/${ALICE}/predictions`).doc("pred_1").set(samplePrediction(ALICE)));
  await assertFails(db.collection(`users/${ALICE}/slips`).doc("slip_1").set(sampleSlip(ALICE)));
});

test("Owner can create, list, settle, and cannot tamper/delete settled prediction", async () => {
  const db = testEnv.authenticatedContext(ALICE).firestore();
  const col = db.collection(`users/${ALICE}/predictions`);
  await assertSucceeds(col.doc("pred_1").set(samplePrediction(ALICE)));
  await assertSucceeds(col.get());

  // Settle prediction
  await assertSucceeds(col.doc("pred_1").update({
    settlement: "WON",
    updatedAt: new Date(Date.now() - 500),
  }));

  // Immutable once settled: cannot update or delete
  await assertFails(col.doc("pred_1").update({
    settlement: "LOST",
    updatedAt: new Date(Date.now() - 200),
  }));
  await assertFails(col.doc("pred_1").delete());

  // Pending prediction can be deleted before kickoff
  await assertSucceeds(col.doc("pred_2").set(samplePrediction(ALICE)));
  await assertSucceeds(col.doc("pred_2").delete());

  // Reject ghost field & future timestamp & @DocumentId 'id'
  await assertFails(col.doc("pred_3").set({ ...samplePrediction(ALICE), id: "pred_3" }));
  await assertFails(col.doc("pred_4").set({ ...samplePrediction(ALICE), isAdmin: true }));
  await assertFails(col.doc("pred_5").set({ ...samplePrediction(ALICE), createdAt: new Date(Date.now() + 60000) }));
});

test("Cross-user access to predictions, slips, and preferences is denied", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE).firestore();
  const bobDb = testEnv.authenticatedContext(BOB).firestore();
  await assertSucceeds(aliceDb.collection(`users/${ALICE}/predictions`).doc("pred_1").set(samplePrediction(ALICE)));
  await assertSucceeds(aliceDb.collection(`users/${ALICE}/slips`).doc("slip_1").set(sampleSlip(ALICE)));

  await assertFails(bobDb.collection(`users/${ALICE}/predictions`).get());
  await assertFails(bobDb.collection(`users/${ALICE}/predictions`).doc("pred_1").get());
  await assertFails(bobDb.collection(`users/${ALICE}/predictions`).doc("pred_1").delete());
  await assertFails(bobDb.collection(`users/${ALICE}/slips`).doc("slip_1").get());
});

test("Owner can create and update synced slips and preferences", async () => {
  const db = testEnv.authenticatedContext(ALICE).firestore();
  const slips = db.collection(`users/${ALICE}/slips`);
  await assertSucceeds(slips.doc("slip_1").set(sampleSlip(ALICE)));
  await assertSucceeds(slips.doc("slip_1").update({
    tracked: false,
    updatedAt: new Date(Date.now() - 500),
  }));

  const now = new Date(Date.now() - 2000);
  const prefs = db.collection(`users/${ALICE}/preferences`);
  await assertSucceeds(prefs.doc("main").set({
    userId: ALICE,
    languageCode: "fa",
    themeMode: "DARK",
    oddsFormat: "DECIMAL",
    fontScale: 1.0,
    useEnglishDigits: false,
    timezoneId: "AUTO",
    createdAt: now,
    updatedAt: now,
  }));
  await assertSucceeds(prefs.doc("main").update({
    fontScale: 1.12,
    useEnglishDigits: true,
    updatedAt: new Date(Date.now() - 500),
  }));
  await assertFails(prefs.doc("main").update({
    fontScale: 9.0,
    updatedAt: new Date(Date.now() - 500),
  }));
});
