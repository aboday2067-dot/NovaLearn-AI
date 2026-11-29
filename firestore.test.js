const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const ALICE_UID = "alice_uid_123";
const BOB_UID = "bob_uid_456";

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

test("Unauthenticated user: cannot read or write any collection", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  const now = new Date(Date.now() - 1000);

  await assertFails(unauthDb.collection("users").doc(ALICE_UID).get());
  await assertFails(
    unauthDb.collection("users").doc(ALICE_UID).set({
      userId: ALICE_UID,
      displayName: "Unauth",
      educationLevel: "UNIVERSITY",
      preferredWorld: "UNIVERSITY",
      preferredLanguage: "en",
      themeMode: "system",
      novaLiteMode: false,
      xpPoints: 0,
      streakDays: 1,
      createdAt: now,
      updatedAt: now,
    })
  );
  await assertFails(
    unauthDb
      .collection("community_posts")
      .where("visibility", "==", "PUBLIC")
      .get()
  );
});

test("UserProfile: owner create, partial update with avatarBase64, and cross-user denial", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const created = new Date(Date.now() - 10000);

  // Valid create matching Kotlin UserProfile payload (no `id` key)
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).set({
      userId: ALICE_UID,
      displayName: "Alice Learner",
      educationLevel: "UNIVERSITY",
      preferredWorld: "UNIVERSITY",
      preferredLanguage: "en",
      themeMode: "light",
      novaLiteMode: false,
      xpPoints: 100,
      streakDays: 3,
      interests: ["Physics", "AI"],
      learningGoals: ["Master Quantum Optics"],
      preferredSubjects: ["Quantum Mechanics"],
      createdAt: created,
      updatedAt: created,
    })
  );

  // Partial update including avatarBase64 & bio (immutable createdAt/userId preserved)
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).update({
      displayName: "Alice N.",
      avatarBase64: "data:image/jpeg;base64,/9j/4AAQSkZJRgABAQAAAQABAAD/",
      bio: "Exploring Nova University & Research.",
      country: "Saudi Arabia",
      city: "Riyadh",
      preferredLanguage: "ar",
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Reject ghost field (Shadow Update test)
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      isAdmin: true,
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Reject tampering with createdAt
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      createdAt: new Date(Date.now() - 500),
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Reject future timestamp
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      bio: "Future tamper",
      updatedAt: new Date(Date.now() + 60000),
    })
  );

  // Cross-user isolation: Bob cannot read or update Alice's profile
  await assertFails(bobDb.collection("users").doc(ALICE_UID).get());
  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).update({
      bio: "Hacked",
      updatedAt: new Date(Date.now() - 1000),
    })
  );
});

test("User subcollections: lesson_progress, practice_records, nova_notes parity and isolation", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const created = new Date(Date.now() - 10000);

  // lesson_progress
  await assertSucceeds(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("lesson_progress")
      .doc("school_physics_1")
      .set({
        lessonId: "school_physics_1",
        world: "SCHOOL",
        title: "Kinematics & Projectile Motion",
        completed: true,
        bookmarked: true,
        masteryScore: 92,
        notes: "Reviewed parabolic trajectory.",
        createdAt: created,
        updatedAt: created,
      })
  );

  await assertSucceeds(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("lesson_progress")
      .get()
  );

  await assertFails(
    bobDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("lesson_progress")
      .get()
  );

  // practice_records
  await assertSucceeds(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("practice_records")
      .doc("rec_1")
      .set({
        world: "SCHOOL",
        labType: "PROJECTILE_LAB",
        title: "45-Degree Optimal Launch",
        summary: "Range 40.8m at v0=20m/s",
        score: 95,
        createdAt: created,
        updatedAt: created,
      })
  );

  // nova_notes
  await assertSucceeds(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("nova_notes")
      .doc("note_1")
      .set({
        role: "TEACHER",
        world: "RESEARCH",
        topic: "Literature Matrix",
        content: "Compare methodology, sample size, and limitations.",
        createdAt: created,
        updatedAt: created,
      })
  );

  await assertFails(
    bobDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("nova_notes")
      .doc("note_1")
      .get()
  );
});

test("CommunityPost: filtered query, owner update/delete, non-owner like increment only", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const created = new Date(Date.now() - 10000);

  await assertSucceeds(
    aliceDb.collection("community_posts").doc("post_1").set({
      authorId: ALICE_UID,
      authorName: "Alice",
      world: "UNIVERSITY",
      title: "Linear Algebra Tip",
      body: "Visualize eigenvectors as invariant directions.",
      visibility: "PUBLIC",
      likesCount: 0,
      createdAt: created,
      updatedAt: created,
    })
  );

  // Client query aligned with allow list (visibility == PUBLIC)
  await assertSucceeds(
    bobDb
      .collection("community_posts")
      .where("visibility", "==", "PUBLIC")
      .get()
  );

  // Unfiltered list fails
  await assertFails(bobDb.collection("community_posts").get());

  // Bob can increment likesCount by +1
  await assertSucceeds(
    bobDb.collection("community_posts").doc("post_1").update({
      likesCount: 1,
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Bob cannot jump likesCount by +5 or edit Alice's body or delete Alice's post
  await assertFails(
    bobDb.collection("community_posts").doc("post_1").update({
      likesCount: 6,
      updatedAt: new Date(Date.now() - 1000),
    })
  );
  await assertFails(
    bobDb.collection("community_posts").doc("post_1").update({
      body: "Hijacked",
      updatedAt: new Date(Date.now() - 1000),
    })
  );
  await assertFails(bobDb.collection("community_posts").doc("post_1").delete());

  // Alice can edit and delete her own post
  await assertSucceeds(
    aliceDb.collection("community_posts").doc("post_1").update({
      title: "Linear Algebra Visual Tip",
      updatedAt: new Date(Date.now() - 500),
    })
  );
  await assertSucceeds(aliceDb.collection("community_posts").doc("post_1").delete());
});
