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

test("Unauthenticated users cannot read or write any Callix collection", async () => {
  const unauth = testEnv.unauthenticatedContext().firestore();
  const now = new Date(Date.now() - 1000);

  await assertFails(unauth.collection("users").doc(ALICE_UID).get());
  await assertFails(unauth.collection("users").doc(ALICE_UID).collection("contacts").get());
  await assertFails(unauth.collection("spam_reports").get());
  await assertFails(
    unauth.collection("spam_reports").doc("rep_1").set({
      userId: ALICE_UID,
      phoneNumber: "+15550101",
      category: "scam",
      spamScore: 95,
      createdAt: now,
      updatedAt: now,
    })
  );
});

test("User profile: owner create, partial update, and cross-user denial", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const created = new Date(Date.now() - 5000);

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).set({
      userId: ALICE_UID,
      displayName: "Alice",
      phoneNumber: "+14155550100",
      email: "alice@example.com",
      subscriptionTier: "free",
      languageCode: "en",
      blockUnknownCallers: false,
      silenceSpam: true,
      callerIdEnabled: true,
      callRecordingConsent: false,
      profileViewsCount: 4,
      createdAt: created,
      updatedAt: created,
    })
  );

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).update({
      subscriptionTier: "yearly",
      languageCode: "ar",
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Reject ghost field / shadow update
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      isAdmin: true,
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Reject future timestamp
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      displayName: "Alice Future",
      updatedAt: new Date(Date.now() + 60000),
    })
  );

  // Cross-user read & write denied
  await assertFails(bobDb.collection("users").doc(ALICE_UID).get());
  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).update({
      displayName: "Hijacked",
      updatedAt: new Date(Date.now() - 1000),
    })
  );
});

test("Contacts subcollection: Kotlin-aligned payload, @DocumentId exclusion, and isolation", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const now = new Date(Date.now() - 2000);

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("contacts").doc("c_1").set({
      userId: ALICE_UID,
      displayName: "Layla Hassan",
      phoneNumber: "+971501234567",
      notes: "Product designer",
      favorite: true,
      blocked: false,
      customRingtone: "Pulse Blue",
      vibrationPattern: "Heartbeat",
      callBackground: "Aurora",
      savedByOthers: ["Layla Design", "Layla Dubai"],
      createdAt: now,
      updatedAt: now,
    })
  );

  // Reject redundant `id` key
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("contacts").doc("c_2").set({
      id: "c_2",
      userId: ALICE_UID,
      displayName: "Bad Contact",
      phoneNumber: "+15550102",
      favorite: false,
      blocked: false,
      createdAt: now,
      updatedAt: now,
    })
  );

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("contacts").get()
  );

  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).collection("contacts").get()
  );
});

test("Blocked numbers, call reminders, and AI summaries: CRUD & isolation", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const now = new Date(Date.now() - 2000);

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("blocked_numbers").doc("b_1").set({
      userId: ALICE_UID,
      phoneNumber: "+18005559999",
      label: "Solar Sales",
      reason: "Repeated robocalls",
      createdAt: now,
      updatedAt: now,
    })
  );

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("call_reminders").doc("r_1").set({
      userId: ALICE_UID,
      contactName: "Omar Zaki",
      phoneNumber: "+14155550199",
      scheduledAtMillis: Date.now() + 3600000,
      note: "Discuss Q1 roadmap",
      completed: false,
      createdAt: now,
      updatedAt: now,
    })
  );

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("ai_call_summaries").doc("s_1").set({
      userId: ALICE_UID,
      contactName: "Omar Zaki",
      phoneNumber: "+14155550199",
      transcriptSnippet: "Confirmed Friday launch at 2 PM.",
      summaryText: "Agreed on Friday 2 PM launch and final QA check.",
      actionItems: ["Send QA checklist", "Confirm release tag"],
      sentiment: "Positive",
      createdAt: now,
      updatedAt: now,
    })
  );

  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).collection("ai_call_summaries").get()
  );
});

test("Spam reports: filtered query alignment succeeds, unfiltered list fails", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const now = new Date(Date.now() - 2000);

  await assertSucceeds(
    aliceDb.collection("spam_reports").doc("sr_1").set({
      userId: ALICE_UID,
      phoneNumber: "+18885550144",
      reportedName: "Fake Bank Support",
      category: "fraud",
      spamScore: 98,
      comment: "Asked for OTP code",
      createdAt: now,
      updatedAt: now,
    })
  );

  await assertSucceeds(
    aliceDb.collection("spam_reports").where("userId", "==", ALICE_UID).get()
  );

  // Unfiltered query must fail
  await assertFails(aliceDb.collection("spam_reports").get());

  // Cross-user read must fail
  await assertFails(bobDb.collection("spam_reports").doc("sr_1").get());
  await assertFails(
    bobDb.collection("spam_reports").where("userId", "==", ALICE_UID).get()
  );
});
