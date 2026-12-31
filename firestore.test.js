const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const ALICE_UID = "alice_sakina_1";
const BOB_UID = "bob_sakina_2";

const [emulatorHost, emulatorPortStr] = (
  process.env.FIRESTORE_EMULATOR_HOST || "127.0.0.1:8085"
).split(":");
const emulatorPort = parseInt(emulatorPortStr, 10);

function pastDate(msOffset = 2000) {
  return new Date(Date.now() - msOffset);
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

test("Unauthenticated user cannot read or write any collection", async () => {
  const unauth = testEnv.unauthenticatedContext().firestore();
  await assertFails(unauth.collection("users").doc(ALICE_UID).get());
  await assertFails(
    unauth.collection("supportMessages").where("room", "==", "YOUTH").get()
  );
  await assertFails(
    unauth.collection("duaRequests").where("visibility", "==", "COMMUNITY").get()
  );
});

test("UserProfile: owner can create and partially update; cross-user denied; ghost fields denied", async () => {
  const alice = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bob = testEnv.authenticatedContext(BOB_UID).firestore();
  const ts = pastDate(5000);

  await assertSucceeds(
    alice.collection("users").doc(ALICE_UID).set({
      userId: ALICE_UID,
      persona: "YOUTH",
      darkMode: true,
      onboardingCompleted: true,
      quranMinutesPerDay: 15,
      quranPagesCompleted: 12,
      lastReadSurah: 1,
      goodDeedsPoints: 20,
      tasbihTotalCount: 33,
      remindersEnabled: true,
      createdAt: ts,
      updatedAt: ts,
    })
  );

  // Partial update succeeds
  await assertSucceeds(
    alice.collection("users").doc(ALICE_UID).update({
      quranPagesCompleted: 15,
      tasbihTotalCount: 66,
      prayerCityId: "makkah",
      adhanNotificationsEnabled: true,
      selectedMuezzinId: "makkah",
      salawatEnabled: true,
      salawatIntervalMinutes: 15,
      salawatVoiceEnabled: true,
      salawatPhraseIndex: 1,
      updatedAt: pastDate(1000),
    })
  );

  // Out-of-range salawatIntervalMinutes rejected
  await assertFails(
    alice.collection("users").doc(ALICE_UID).update({
      salawatIntervalMinutes: 1,
      updatedAt: pastDate(800),
    })
  );
  await assertFails(
    alice.collection("users").doc(ALICE_UID).update({
      salawatIntervalMinutes: 999,
      updatedAt: pastDate(700),
    })
  );

  // Cross-user read & update denied
  await assertFails(bob.collection("users").doc(ALICE_UID).get());
  await assertFails(
    bob.collection("users").doc(ALICE_UID).update({
      persona: "KIDS",
      updatedAt: pastDate(500),
    })
  );

  // Ghost field / immutable createdAt rejected
  await assertFails(
    alice.collection("users").doc(ALICE_UID).update({
      isAdmin: true,
      updatedAt: pastDate(500),
    })
  );
  await assertFails(
    alice.collection("users").doc(ALICE_UID).update({
      createdAt: pastDate(100),
      updatedAt: pastDate(100),
    })
  );
});

test("User subcollections (prayers, moods, habitPlans): owner CRUD succeeds; cross-user denied", async () => {
  const alice = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bob = testEnv.authenticatedContext(BOB_UID).firestore();
  const ts = pastDate(5000);

  // Prayers
  await assertSucceeds(
    alice
      .collection("users")
      .doc(ALICE_UID)
      .collection("prayers")
      .doc("2026-12-20")
      .set({
        fajr: "ON_TIME",
        dhuhr: "LATE",
        asr: "NONE",
        maghrib: "NONE",
        isha: "NONE",
        createdAt: ts,
        updatedAt: ts,
      })
  );
  await assertSucceeds(
    alice.collection("users").doc(ALICE_UID).collection("prayers").get()
  );
  await assertFails(
    bob.collection("users").doc(ALICE_UID).collection("prayers").get()
  );

  // Moods
  await assertSucceeds(
    alice
      .collection("users")
      .doc(ALICE_UID)
      .collection("moods")
      .doc("mood_1")
      .set({
        dateKey: "2026-12-20",
        moodType: "ANXIOUS",
        createdAt: ts,
      })
  );
  await assertSucceeds(
    alice.collection("users").doc(ALICE_UID).collection("moods").get()
  );
  await assertFails(
    bob.collection("users").doc(ALICE_UID).collection("moods").get()
  );

  // HabitPlans
  await assertSucceeds(
    alice
      .collection("users")
      .doc(ALICE_UID)
      .collection("habitPlans")
      .doc("plan_1")
      .set({
        habitName: "تأخير الصلاة",
        completedDays: [1, 2],
        streakDays: 2,
        rescueCount: 1,
        active: true,
        createdAt: ts,
        updatedAt: ts,
      })
  );
  await assertSucceeds(
    alice
      .collection("users")
      .doc(ALICE_UID)
      .collection("habitPlans")
      .doc("plan_1")
      .update({
        completedDays: [1, 2, 3],
        streakDays: 3,
        updatedAt: pastDate(1000),
      })
  );
  await assertFails(
    bob.collection("users").doc(ALICE_UID).collection("habitPlans").get()
  );
});

test("SupportMessages: segregated room query succeeds; unfiltered query fails; report action enforced", async () => {
  const alice = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bob = testEnv.authenticatedContext(BOB_UID).firestore();
  const ts = pastDate(5000);

  await assertSucceeds(
    alice.collection("supportMessages").doc("msg_1").set({
      authorUid: ALICE_UID,
      room: "YOUTH",
      content: "أشعر ببعض الضيق اليوم وأحتاج لكلمة طيبة تشد أزري",
      reportCount: 0,
      reportedByUids: [],
      createdAt: ts,
      updatedAt: ts,
    })
  );

  // Segregated room query succeeds
  await assertSucceeds(
    bob.collection("supportMessages").where("room", "==", "YOUTH").get()
  );
  // Unfiltered scraping rejected
  await assertFails(bob.collection("supportMessages").get());

  // Bob can report once
  await assertSucceeds(
    bob.collection("supportMessages").doc("msg_1").update({
      reportCount: 1,
      reportedByUids: [BOB_UID],
      updatedAt: pastDate(1000),
    })
  );
  // Bob cannot edit content or double-report
  await assertFails(
    bob.collection("supportMessages").doc("msg_1").update({
      content: "تم التعديل",
      updatedAt: pastDate(500),
    })
  );
  await assertFails(
    bob.collection("supportMessages").doc("msg_1").update({
      reportCount: 2,
      reportedByUids: [BOB_UID, BOB_UID],
      updatedAt: pastDate(500),
    })
  );
  // Bob cannot delete Alice's message; Alice can
  await assertFails(bob.collection("supportMessages").doc("msg_1").delete());
  await assertSucceeds(alice.collection("supportMessages").doc("msg_1").delete());
});

test("DuaRequests: community query succeeds; Ameen counter & report enforced; tampering rejected", async () => {
  const alice = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bob = testEnv.authenticatedContext(BOB_UID).firestore();
  const ts = pastDate(5000);

  await assertSucceeds(
    alice.collection("duaRequests").doc("dua_1").set({
      authorUid: ALICE_UID,
      visibility: "COMMUNITY",
      content: "اللهم اشرح صدري ويسر أمري وثبت قلبي على دينك",
      ameenCount: 0,
      ameenByUids: [],
      reportCount: 0,
      reportedByUids: [],
      createdAt: ts,
      updatedAt: ts,
    })
  );

  await assertSucceeds(
    bob
      .collection("duaRequests")
      .where("visibility", "==", "COMMUNITY")
      .get()
  );
  await assertFails(bob.collection("duaRequests").get());

  // Bob taps Ameen once
  await assertSucceeds(
    bob.collection("duaRequests").doc("dua_1").update({
      ameenCount: 1,
      ameenByUids: [BOB_UID],
      updatedAt: pastDate(1000),
    })
  );

  // Bob cannot inflate Ameen count
  await assertFails(
    bob.collection("duaRequests").doc("dua_1").update({
      ameenCount: 99,
      ameenByUids: [BOB_UID, "fake_uid"],
      updatedAt: pastDate(500),
    })
  );

  // Future timestamp rejected
  await assertFails(
    alice.collection("duaRequests").doc("dua_future").set({
      authorUid: ALICE_UID,
      visibility: "COMMUNITY",
      content: "دعاء صالح",
      ameenCount: 0,
      ameenByUids: [],
      reportCount: 0,
      reportedByUids: [],
      createdAt: new Date(Date.now() + 60000),
      updatedAt: new Date(Date.now() + 60000),
    })
  );
});
