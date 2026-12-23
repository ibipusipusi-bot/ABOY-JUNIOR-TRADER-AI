const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const ALICE = "alice_uid_001";
const BOB = "bob_uid_002";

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
  if (testEnv) await testEnv.cleanup();
});

beforeEach(async () => {
  if (testEnv) await testEnv.clearFirestore();
});

test("Unauthenticated users cannot read or write any user collections", async () => {
  const unauth = testEnv.unauthenticatedContext().firestore();
  await assertFails(unauth.collection("users").doc(ALICE).get());
  await assertFails(unauth.collection("users").doc(ALICE).collection("watchlist").get());
  await assertFails(unauth.collection("users").doc(ALICE).collection("reports").doc("rep_1").set({
    userId: ALICE,
    title: "Unauthorized",
  }));
});

test("Owner can create and partially update profile; cross-user denied", async () => {
  const alice = testEnv.authenticatedContext(ALICE).firestore();
  const bob = testEnv.authenticatedContext(BOB).firestore();
  const now = new Date(Date.now() - 2000);

  await assertSucceeds(
    alice.collection("users").doc(ALICE).set({
      userId: ALICE,
      displayName: "Junior Trader",
      email: "alice@example.com",
      darkTheme: true,
      experienceLevel: "BEGINNER",
      notificationsEnabled: true,
      createdAt: now,
      updatedAt: now,
    })
  );

  await assertSucceeds(
    alice.collection("users").doc(ALICE).update({
      darkTheme: false,
      experienceLevel: "INTERMEDIATE",
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Reject ghost field
  await assertFails(
    alice.collection("users").doc(ALICE).update({
      isAdmin: true,
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Reject cross-user read and write
  await assertFails(bob.collection("users").doc(ALICE).get());
  await assertFails(bob.collection("users").doc(ALICE).update({ displayName: "Hijacked", updatedAt: now }));
});

test("Owner can manage conversations, messages, reports, watchlist, and academy progress", async () => {
  const alice = testEnv.authenticatedContext(ALICE).firestore();
  const bob = testEnv.authenticatedContext(BOB).firestore();
  const now = new Date(Date.now() - 2000);

  // Conversation
  await assertSucceeds(
    alice.collection("users").doc(ALICE).collection("conversations").doc("conv_1").set({
      userId: ALICE,
      title: "EUR/USD H4 Research",
      lastMessagePreview: "Analyze EUR/USD",
      messageCount: 1,
      saved: true,
      createdAt: now,
      updatedAt: now,
    })
  );
  await assertSucceeds(alice.collection("users").doc(ALICE).collection("conversations").get());
  await assertFails(bob.collection("users").doc(ALICE).collection("conversations").get());

  // Message
  await assertSucceeds(
    alice.collection("users").doc(ALICE).collection("conversations").doc("conv_1").collection("messages").doc("msg_1").set({
      userId: ALICE,
      role: "model",
      text: "Bullish and bearish scenarios evaluated.",
      feedback: "NONE",
      createdAt: now,
    })
  );
  await assertSucceeds(
    alice.collection("users").doc(ALICE).collection("conversations").doc("conv_1").collection("messages").doc("msg_1").update({
      feedback: "HELPFUL",
    })
  );
  await assertFails(
    alice.collection("users").doc(ALICE).collection("conversations").doc("conv_1").collection("messages").doc("msg_1").update({
      text: "Tampered",
    })
  );

  // Report
  await assertSucceeds(
    alice.collection("users").doc(ALICE).collection("reports").doc("rep_1").set({
      userId: ALICE,
      title: "Gold Daily Intelligence",
      symbol: "XAU/USD",
      reportType: "DAILY",
      conclusion: "DEVELOPING SCENARIO",
      executiveSummary: "Balanced macro drivers.",
      content: "Full structured report text.",
      dataTimestamp: "2026-12-22 12:00 UTC",
      sources: "Educational Reference",
      createdAt: now,
      updatedAt: now,
    })
  );
  await assertFails(
    alice.collection("users").doc(ALICE).collection("reports").doc("rep_bad").set({
      userId: ALICE,
      title: "Bad Future Timestamp",
      symbol: "XAU/USD",
      reportType: "DAILY",
      conclusion: "DEVELOPING SCENARIO",
      executiveSummary: "x",
      content: "y",
      dataTimestamp: "now",
      sources: "src",
      createdAt: new Date(Date.now() + 60000),
      updatedAt: new Date(Date.now() + 60000),
    })
  );

  // Watchlist
  await assertSucceeds(
    alice.collection("users").doc(ALICE).collection("watchlist").doc("EUR_USD").set({
      userId: ALICE,
      symbol: "EUR/USD",
      name: "Euro / US Dollar",
      category: "FOREX_MAJOR",
      createdAt: now,
      updatedAt: now,
    })
  );
  await assertFails(
    alice.collection("users").doc(ALICE).collection("watchlist").doc("GBP_USD").set({
      id: "GBP_USD", // @DocumentId forbidden
      userId: ALICE,
      symbol: "GBP/USD",
      name: "British Pound / US Dollar",
      category: "FOREX_MAJOR",
      createdAt: now,
      updatedAt: now,
    })
  );

  // Academy progress
  await assertSucceeds(
    alice.collection("users").doc(ALICE).collection("academy_progress").doc("vol_1_ch_1").set({
      userId: ALICE,
      volumeNumber: 1,
      chapterNumber: 1,
      chapterTitle: "What Financial Markets Are",
      completed: true,
      bookmarked: true,
      quizScore: 3,
      quizTotal: 3,
      updatedAt: now,
    })
  );
  await assertFails(
    alice.collection("users").doc(ALICE).collection("academy_progress").doc("vol_1_ch_bad").set({
      userId: ALICE,
      volumeNumber: 99,
      chapterNumber: 1,
      chapterTitle: "Invalid Volume",
      completed: true,
      bookmarked: false,
      quizScore: 0,
      quizTotal: 0,
      updatedAt: now,
    })
  );
});

test("New v2 collections enforce ownership, immutability, and ACL update constraints", async () => {
  const alice = testEnv.authenticatedContext(ALICE).firestore();
  const bob = testEnv.authenticatedContext(BOB).firestore();
  const now = new Date(Date.now() - 2000);

  // setup_records: create allowed, update DENIED (immutable versioned records)
  const setupRef = alice.collection("users").doc(ALICE).collection("setup_records").doc("setup_v1");
  await assertSucceeds(
    setupRef.set({
      userId: ALICE,
      symbol: "EUR/USD",
      mode: "SETUP_GENERATOR",
      versionNumber: 1,
      timeframesIncluded: "D1,H4,H1,M30,M15,M5,M1",
      missingTimeframes: "",
      conclusion: "DEVELOPING SCENARIO",
      gateVerdict: "DOWNGRADE",
      verificationState: "PARTIALLY_VERIFIED",
      executiveSummary: "Balanced 7/7 scenario.",
      reportContent: "Full 4-role report text.",
      screenshotHashes: "D1:aaa,H4:bbb",
      contentHash: "abcdef123456",
      rubricVersion: "aboy-rubric-v2",
      dataTimestamp: "2026-12-23 10:00 UTC",
      createdAt: now,
      updatedAt: now,
    })
  );
  await assertFails(setupRef.update({ conclusion: "BULLISH SCENARIO" }));
  await assertFails(bob.collection("users").doc(ALICE).collection("setup_records").doc("setup_v1").get());

  // knowledge_docs: ACL toggle update allowed, sha256 tamper denied
  const docRef = alice.collection("users").doc(ALICE).collection("knowledge_docs").doc("doc_1");
  await assertSucceeds(
    docRef.set({
      userId: ALICE,
      title: "Fed Minutes Note",
      fileType: "MD",
      sha256: "1234567890abcdef",
      pageCount: 2,
      allowAiAssistant: true,
      allowSetupGenerator: true,
      allowSetupReview: true,
      allowTradingAcademy: true,
      allowResearchIntelligence: true,
      createdAt: now,
      updatedAt: now,
    })
  );
  await assertSucceeds(
    docRef.update({
      allowSetupGenerator: false,
      updatedAt: new Date(Date.now() - 1000),
    })
  );
  await assertFails(
    docRef.update({
      sha256: "tampered_hash_value",
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // experiments: create & update allowed for owner
  const expRef = alice.collection("users").doc(ALICE).collection("experiments").doc("exp_1");
  await assertSucceeds(
    expRef.set({
      userId: ALICE,
      title: "Mean Reversion Study",
      symbol: "EUR/USD",
      hypothesis: "Test London open range fades.",
      status: "HYPOTHESIS",
      createdAt: now,
      updatedAt: now,
    })
  );
  await assertFails(bob.collection("users").doc(ALICE).collection("experiments").get());

  // journal_entries: exPostAnnotation update allowed, thesis tamper DENIED
  const jRef = alice.collection("users").doc(ALICE).collection("journal_entries").doc("j_1");
  await assertSucceeds(
    jRef.set({
      userId: ALICE,
      symbol: "EUR/USD",
      entryType: "REPLAY",
      thesis: "Original ex-ante thesis before cutoff.",
      exAnteCutoffUtc: "2026-12-23 09:00 UTC",
      emotionTag: "DISCIPLINED",
      ruleFollowed: true,
      createdAt: now,
      updatedAt: now,
    })
  );
  await assertSucceeds(
    jRef.update({
      exPostAnnotation: "Price moved higher after CPI.",
      lessonLearned: "Check event calendar before replay cutoff.",
      ruleFollowed: true,
      updatedAt: new Date(Date.now() - 500),
    })
  );
  await assertFails(
    jRef.update({
      thesis: "Rewritten hindsight thesis!",
      updatedAt: new Date(Date.now() - 200),
    })
  );

  // notifications: owner create & mark read only
  const nRef = alice.collection("users").doc(ALICE).collection("notifications").doc("notif_1");
  await assertSucceeds(
    nRef.set({
      userId: ALICE,
      category: "RESEARCH",
      title: "Setup Ready",
      preview: "EUR/USD 7/7 generated.",
      deepLinkRoute: "SETUP_GENERATOR",
      dedupeKey: "dedupe_1",
      read: false,
      createdAt: now,
    })
  );
  await assertSucceeds(nRef.update({ read: true }));
  await assertFails(nRef.update({ title: "Hijacked" }));
});

