const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const ALICE = "alice_uid";
const BOB = "bob_uid";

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
  if (testEnv) await testEnv.cleanup();
});

beforeEach(async () => {
  if (testEnv) await testEnv.clearFirestore();
});

test("Unauthenticated users are denied across private and shared collections", async () => {
  const unauth = testEnv.unauthenticatedContext().firestore();
  await assertFails(unauth.collection("users").doc(ALICE).get());
  await assertFails(unauth.collection("users").doc(ALICE).collection("tasks").get());
  await assertFails(unauth.collection("community_posts").where("visibility", "==", "public").get());
  await assertFails(unauth.collection("study_rooms").doc("room_1").collection("checkins").where("visibility", "==", "public").get());
});

test("User profile enforces strict ownership and immutable createdAt", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE).firestore();
  const bobDb = testEnv.authenticatedContext(BOB).firestore();
  const now = new Date(Date.now() - 2000);

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE).set({
      userId: ALICE,
      displayName: "Alice",
      major: "CS",
      dailyGoalMinutes: 120,
      pomodoroMinutes: 25,
      breakMinutes: 5,
      strictModeDefault: false,
      createdAt: now,
      updatedAt: now,
    })
  );

  // Bob cannot read or overwrite Alice's profile
  await assertFails(bobDb.collection("users").doc(ALICE).get());
  await assertFails(
    bobDb.collection("users").doc(ALICE).update({
      displayName: "Hijacked",
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Alice can partially update mutable fields
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE).update({
      dailyGoalMinutes: 180,
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Alice cannot tamper with createdAt or inject ghost field
  await assertFails(
    aliceDb.collection("users").doc(ALICE).update({
      createdAt: new Date(Date.now() - 100),
      updatedAt: new Date(Date.now() - 100),
    })
  );
  await assertFails(
    aliceDb.collection("users").doc(ALICE).update({
      isAdmin: true,
      updatedAt: new Date(Date.now() - 100),
    })
  );
});

test("User tasks, notebooks, and focus sessions enforce strict subcollection isolation", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE).firestore();
  const bobDb = testEnv.authenticatedContext(BOB).firestore();
  const past = new Date(Date.now() - 5000);

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE).collection("tasks").doc("task_1").set({
      userId: ALICE,
      title: "Study Baddeley model",
      subject: "Psych",
      targetPomos: 2,
      completedPomos: 0,
      completed: false,
      createdAt: past,
      updatedAt: past,
    })
  );

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE).collection("tasks").get()
  );
  await assertFails(
    bobDb.collection("users").doc(ALICE).collection("tasks").get()
  );
  await assertFails(
    bobDb.collection("users").doc(ALICE).collection("tasks").doc("task_1").delete()
  );

  // Future timestamp must fail
  await assertFails(
    aliceDb.collection("users").doc(ALICE).collection("focus_sessions").doc("sess_1").set({
      userId: ALICE,
      taskTitle: "Future spoof",
      mode: "POMODORO",
      durationMinutes: 25,
      createdAt: new Date(Date.now() + 60000),
    })
  );
});

test("Community posts enforce public visibility query filter, ownership, and cheer delta", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE).firestore();
  const bobDb = testEnv.authenticatedContext(BOB).firestore();
  const past = new Date(Date.now() - 5000);

  await assertSucceeds(
    aliceDb.collection("community_posts").doc("post_1").set({
      userId: ALICE,
      authorName: "Alice",
      authorMajor: "CS",
      tag: "Streak",
      body: "Hit a 14-day focus streak!",
      cheerCount: 0,
      visibility: "public",
      createdAt: past,
      updatedAt: past,
    })
  );

  // Unfiltered list fails; visibility-filtered list succeeds
  await assertFails(bobDb.collection("community_posts").get());
  await assertSucceeds(
    bobDb.collection("community_posts").where("visibility", "==", "public").get()
  );

  // Bob can cheer (+1) but cannot edit body or jump counter by +99
  await assertSucceeds(
    bobDb.collection("community_posts").doc("post_1").update({
      cheerCount: 1,
      updatedAt: new Date(Date.now() - 1000),
    })
  );
  await assertFails(
    bobDb.collection("community_posts").doc("post_1").update({
      cheerCount: 99,
      updatedAt: new Date(Date.now() - 1000),
    })
  );
  await assertFails(
    bobDb.collection("community_posts").doc("post_1").update({
      body: "Defaced",
      updatedAt: new Date(Date.now() - 1000),
    })
  );
  await assertFails(bobDb.collection("community_posts").doc("post_1").delete());
  await assertSucceeds(aliceDb.collection("community_posts").doc("post_1").delete());
});

test("Room check-ins isolate writes to owning userId", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE).firestore();
  const bobDb = testEnv.authenticatedContext(BOB).firestore();
  const past = new Date(Date.now() - 3000);

  await assertSucceeds(
    aliceDb.collection("study_rooms").doc("twilight_hall").collection("checkins").doc(ALICE).set({
      userId: ALICE,
      roomKey: "twilight_hall",
      displayName: "Alice",
      major: "CS",
      statusText: "Reading chapter 4",
      focusMinutes: 50,
      visibility: "public",
      updatedAt: past,
    })
  );

  await assertSucceeds(
    bobDb.collection("study_rooms").doc("twilight_hall").collection("checkins")
      .where("visibility", "==", "public").get()
  );

  await assertFails(
    bobDb.collection("study_rooms").doc("twilight_hall").collection("checkins").doc(ALICE).update({
      statusText: "Spoofed status",
      updatedAt: new Date(Date.now() - 1000),
    })
  );
});
