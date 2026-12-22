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

test("Unauthenticated user cannot read or write diary entries or reminders", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  const now = new Date(Date.now() - 1000);

  await assertFails(
    unauthDb.collection("users").doc(ALICE_UID).collection("diaryEntries").get()
  );
  await assertFails(
    unauthDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("diaryEntries")
      .doc("2026-12-21")
      .set({
        dateIso: "2026-12-21",
        title: "Hack",
        content: "Unauthorized diary write",
        mood: "PEACEFUL",
        createdAt: now,
        updatedAt: now,
      })
  );
  await assertFails(
    unauthDb.collection("users").doc(ALICE_UID).collection("reminders").get()
  );
});

test("Owner can create, update, list, and delete valid diary entry", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const created = new Date(Date.now() - 10000);
  const updated = new Date(Date.now() - 1000);
  const ref = aliceDb
    .collection("users")
    .doc(ALICE_UID)
    .collection("diaryEntries")
    .doc("2026-12-21");

  // Empty list query must succeed (no resource.data reference in allow list)
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("diaryEntries").get()
  );

  // Create without optional importantInfo and without @DocumentId `id`
  await assertSucceeds(
    ref.set({
      dateIso: "2026-12-21",
      title: "Morning walk",
      content: "Visited temple and caught up with family.",
      mood: "GRATEFUL",
      createdAt: created,
      updatedAt: created,
    })
  );

  // Partial update mirroring Kotlin UserDataRepository
  await assertSucceeds(
    ref.update({
      title: "Morning walk & lunch",
      content: "Visited temple and had sadya with family.",
      importantInfo: "Confirm flight tickets tomorrow.",
      mood: "JOYFUL",
      updatedAt: updated,
    })
  );

  // Reject mutating immutable createdAt
  await assertFails(
    ref.update({
      createdAt: updated,
      updatedAt: updated,
    })
  );

  // Reject extra @DocumentId `id` field on create
  await assertFails(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("diaryEntries")
      .doc("2026-12-22")
      .set({
        id: "2026-12-22",
        dateIso: "2026-12-22",
        title: "Bad",
        content: "Should fail",
        mood: "PEACEFUL",
        createdAt: created,
        updatedAt: created,
      })
  );

  // Reject invalid mood enum & future timestamp
  await assertFails(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("diaryEntries")
      .doc("2026-12-23")
      .set({
        dateIso: "2026-12-23",
        title: "Bad mood",
        content: "Invalid enum",
        mood: "ANGRY",
        createdAt: created,
        updatedAt: created,
      })
  );

  await assertFails(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("diaryEntries")
      .doc("2026-12-24")
      .set({
        dateIso: "2026-12-24",
        title: "Future",
        content: "Future timestamp",
        mood: "PEACEFUL",
        createdAt: new Date(Date.now() + 60000),
        updatedAt: new Date(Date.now() + 60000),
      })
  );

  await assertSucceeds(ref.delete());
});

test("Owner can create, toggle, edit, and delete valid reminder", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const created = new Date(Date.now() - 10000);
  const updated = new Date(Date.now() - 1000);
  const ref = aliceDb
    .collection("users")
    .doc(ALICE_UID)
    .collection("reminders")
    .doc("rem-001");

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("reminders").get()
  );

  await assertSucceeds(
    ref.set({
      dateIso: "2026-12-25",
      title: "Call Amma",
      note: "Christmas wishes",
      hour: 9,
      minute: 30,
      priority: "HIGH",
      completed: false,
      createdAt: created,
      updatedAt: created,
    })
  );

  // Toggle completion branch
  await assertSucceeds(
    ref.update({
      completed: true,
      updatedAt: updated,
    })
  );

  // Full edit branch
  await assertSucceeds(
    ref.update({
      dateIso: "2026-12-26",
      title: "Call Amma & Appa",
      note: "Morning call",
      hour: 10,
      minute: 0,
      priority: "NORMAL",
      completed: false,
      updatedAt: updated,
    })
  );

  // Reject out-of-range hour and shadow field
  await assertFails(
    ref.update({
      hour: 25,
      updatedAt: updated,
    })
  );
  await assertFails(
    ref.update({
      completed: true,
      ghostField: "hack",
      updatedAt: updated,
    })
  );

  await assertSucceeds(ref.delete());
});

test("Cross-user access is strictly denied", async () => {
  const created = new Date(Date.now() - 10000);
  await testEnv.withSecurityRulesDisabled(async (context) => {
    const db = context.firestore();
    await db
      .collection("users")
      .doc(BOB_UID)
      .collection("diaryEntries")
      .doc("2026-12-21")
      .set({
        dateIso: "2026-12-21",
        title: "Bob Private",
        content: "Private note",
        mood: "REFLECTIVE",
        createdAt: created,
        updatedAt: created,
      });
    await db
      .collection("users")
      .doc(BOB_UID)
      .collection("reminders")
      .doc("bob-rem")
      .set({
        dateIso: "2026-12-25",
        title: "Bob Reminder",
        hour: 8,
        minute: 0,
        priority: "NORMAL",
        completed: false,
        createdAt: created,
        updatedAt: created,
      });
  });

  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  await assertFails(
    aliceDb
      .collection("users")
      .doc(BOB_UID)
      .collection("diaryEntries")
      .doc("2026-12-21")
      .get()
  );
  await assertFails(
    aliceDb.collection("users").doc(BOB_UID).collection("diaryEntries").get()
  );
  await assertFails(
    aliceDb
      .collection("users")
      .doc(BOB_UID)
      .collection("reminders")
      .doc("bob-rem")
      .delete()
  );
});
