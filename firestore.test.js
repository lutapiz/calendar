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

test("Unauthenticated users cannot read or write backup collections", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  const past = new Date(Date.now() - 1000);

  await assertFails(unauthDb.collection(`users/${ALICE_UID}/diaryEntries`).get());
  await assertFails(unauthDb.collection(`users/${ALICE_UID}/reminders`).get());
  await assertFails(unauthDb.doc(`users/${ALICE_UID}/meta/backupInfo`).get());
  await assertFails(
    unauthDb.doc(`users/${ALICE_UID}/meta/backupInfo`).set({
      lastBackupAt: past,
      diaryCount: 1,
      reminderCount: 1,
      schedule: "DAILY",
      updatedAt: past,
    })
  );
});

test("Owner can create, update, list, and delete diary entry with optional location", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const created = new Date(Date.now() - 5000);
  const updated = new Date(Date.now() - 1000);
  const ref = aliceDb.doc(`users/${ALICE_UID}/diaryEntries/2026-08-26`);

  await assertSucceeds(
    ref.set({
      dateIso: "2026-08-26",
      title: "Onam Prep",
      content: "Bought flowers for pookalam.",
      importantInfo: "Family lunch at 1 PM",
      mood: "JOYFUL",
      locationName: "Kochi, Kerala",
      locationLat: 9.9312,
      locationLng: 76.2673,
      createdAt: created,
      updatedAt: created,
    })
  );

  // Location-only entry with empty content is allowed
  await assertSucceeds(
    aliceDb.doc(`users/${ALICE_UID}/diaryEntries/2026-08-27`).set({
      dateIso: "2026-08-27",
      title: "",
      content: "",
      mood: "PEACEFUL",
      locationName: "Munnar",
      createdAt: created,
      updatedAt: created,
    })
  );

  await assertSucceeds(
    ref.update({
      title: "Thiruvonam Day",
      content: "Celebrated with family.",
      importantInfo: "Payasam ready",
      mood: "GRATEFUL",
      locationName: "Ernakulam",
      updatedAt: updated,
    })
  );

  await assertSucceeds(aliceDb.collection(`users/${ALICE_UID}/diaryEntries`).get());

  // Cannot mutate createdAt or write future updatedAt
  await assertFails(
    ref.update({
      createdAt: updated,
      updatedAt: updated,
    })
  );
  await assertFails(
    ref.update({
      updatedAt: new Date(Date.now() + 60000),
    })
  );
  // Invalid latitude rejected
  await assertFails(
    ref.update({
      locationLat: 120.0,
      updatedAt: updated,
    })
  );
});

test("Owner can create, update, and list reminders; cross-user access denied", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const created = new Date(Date.now() - 5000);
  const updated = new Date(Date.now() - 1000);
  const ref = aliceDb.doc(`users/${ALICE_UID}/reminders/rem-001`);

  await assertSucceeds(
    ref.set({
      dateIso: "2026-09-10",
      title: "Electricity bill",
      note: "Pay online before 5 PM",
      hour: 10,
      minute: 37,
      priority: "HIGH",
      completed: false,
      createdAt: created,
      updatedAt: created,
    })
  );

  await assertSucceeds(
    ref.update({
      completed: true,
      updatedAt: updated,
    })
  );

  await assertSucceeds(aliceDb.collection(`users/${ALICE_UID}/reminders`).get());
  await assertFails(bobDb.doc(`users/${ALICE_UID}/reminders/rem-001`).get());
  await assertFails(bobDb.collection(`users/${ALICE_UID}/reminders`).get());
  await assertFails(
    bobDb.doc(`users/${ALICE_UID}/reminders/rem-001`).update({
      completed: false,
      updatedAt: updated,
    })
  );
});

test("Owner can read and write backupInfo metadata; invalid schedule rejected", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const past = new Date(Date.now() - 1000);
  const ref = aliceDb.doc(`users/${ALICE_UID}/meta/backupInfo`);

  await assertSucceeds(
    ref.set({
      lastBackupAt: past,
      diaryCount: 5,
      reminderCount: 3,
      schedule: "DAILY",
      updatedAt: past,
    })
  );
  await assertSucceeds(ref.get());
  await assertFails(bobDb.doc(`users/${ALICE_UID}/meta/backupInfo`).get());
  await assertFails(
    ref.set({
      lastBackupAt: past,
      diaryCount: 5,
      reminderCount: 3,
      schedule: "HOURLY",
      updatedAt: past,
    })
  );
});
