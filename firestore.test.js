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
const ADMIN_UID = "admin_uid_001";
const ADMIN_CLAIMS = { email: "staff@novalearn.ai", role: "senior_administration" };
const SPOOFED_ADMIN_UID = "spoofed_uid_999";
const SPOOFED_EMAIL = "aboday2067@gmail.com";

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
  await assertFails(unauthDb.collection("user_directory").get());
  await assertFails(unauthDb.collection("app_config").doc("announcement").get());
  await assertFails(
    unauthDb.collection("community_posts").where("visibility", "==", "PUBLIC").get()
  );
  await assertFails(
    unauthDb.collection("study_groups").where("visibility", "==", "PUBLIC").get()
  );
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
});

test("UserProfile & Universal Lab practice_records: parity and cross-user isolation", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID, { email: "alice@example.com" }).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID, { email: "bob@example.com" }).firestore();
  const adminDb = testEnv.authenticatedContext(ADMIN_UID, ADMIN_CLAIMS).firestore();
  const spoofedDb = testEnv.authenticatedContext(SPOOFED_ADMIN_UID, { email: SPOOFED_EMAIL }).firestore();
  const created = new Date(Date.now() - 10000);

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).set({
      userId: ALICE_UID,
      displayName: "Alice Learner",
      educationLevel: "UNIVERSITY",
      preferredWorld: "UNIVERSITY",
      preferredLanguage: "en",
      themeMode: "light",
      novaLiteMode: false,
      xpPoints: 25,
      streakDays: 1,
      interests: ["Physics", "AI"],
      learningGoals: ["Master Quantum Optics"],
      preferredSubjects: ["Quantum Mechanics"],
      createdAt: created,
      updatedAt: created,
    })
  );

  // Expanded Universal Lab types work
  await assertSucceeds(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("practice_records")
      .doc("coding_1")
      .set({
        world: "PROFESSIONAL",
        labType: "CODING_LAB",
        title: "Kotlin Coroutines Sandbox",
        summary: "Time O(n), Space O(1)",
        score: 96,
        createdAt: created,
        updatedAt: created,
      })
  );

  // Non-admin Bob and owner Alice cannot boost XP; spoofed email without role claim is DENIED
  await assertFails(bobDb.collection("users").get());
  await assertFails(spoofedDb.collection("users").get());
  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).update({
      xpPoints: 9999,
      updatedAt: new Date(Date.now() - 1000),
    })
  );
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      xpPoints: 9999,
      updatedAt: new Date(Date.now() - 800),
    })
  );

  // Backend-claimed admin CAN list users and award XP
  await assertSucceeds(adminDb.collection("users").get());
  await assertSucceeds(
    adminDb.collection("users").doc(ALICE_UID).update({
      xpPoints: 150,
      updatedAt: new Date(Date.now() - 500),
    })
  );
});

test("UserDirectory & AppAnnouncement: admin-only broadcast enforcement", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID, { email: "alice@example.com" }).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID, { email: "bob@example.com" }).firestore();
  const adminDb = testEnv.authenticatedContext(ADMIN_UID, ADMIN_CLAIMS).firestore();
  const spoofedDb = testEnv.authenticatedContext(SPOOFED_ADMIN_UID, { email: SPOOFED_EMAIL }).firestore();
  const now = new Date(Date.now() - 1000);

  await assertSucceeds(
    aliceDb.collection("user_directory").doc(ALICE_UID).set({
      userId: ALICE_UID,
      displayName: "Alice",
      preferredWorld: "UNIVERSITY",
      xpPoints: 100,
      updatedAt: now,
    })
  );
  await assertFails(
    bobDb.collection("user_directory").doc(ALICE_UID).update({
      displayName: "Hijacked",
      updatedAt: now,
    })
  );
  await assertSucceeds(bobDb.collection("user_directory").get());

  // Announcement: non-admin & spoofed-email users cannot write, role-claimed admin can write, signed-in can get
  await assertFails(
    aliceDb.collection("app_config").doc("announcement").set({
      messageAr: "Fake",
      messageEn: "Fake",
      active: true,
      updatedBy: ALICE_UID,
      updatedAt: now,
    })
  );
  await assertFails(
    spoofedDb.collection("app_config").doc("announcement").set({
      messageAr: "Spoofed",
      messageEn: "Spoofed",
      active: true,
      updatedBy: SPOOFED_EMAIL,
      updatedAt: now,
    })
  );
  await assertSucceeds(
    adminDb.collection("app_config").doc("announcement").set({
      messageAr: "تحديث جديد للمنصة!",
      messageEn: "New live arena update!",
      active: true,
      updatedBy: ADMIN_UID,
      updatedAt: now,
    })
  );
  await assertSucceeds(bobDb.collection("app_config").doc("announcement").get());
});

test("WhatsApp StudyGroups & DirectChats: membership, join, messaging & isolation", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID, { email: "alice@example.com" }).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID, { email: "bob@example.com" }).firestore();
  const charlieDb = testEnv.authenticatedContext("charlie_789", { email: "c@example.com" }).firestore();
  const created = new Date(Date.now() - 5000);

  // Study Group create & public join
  await assertSucceeds(
    aliceDb.collection("study_groups").doc("grp_physics").set({
      name: "Quantum & Coding",
      description: "Daily problem solving",
      world: "UNIVERSITY",
      visibility: "PUBLIC",
      createdBy: ALICE_UID,
      memberIds: [ALICE_UID],
      lastMessageText: "",
      lastSenderName: "Alice",
      createdAt: created,
      updatedAt: created,
    })
  );

  // Bob discovers public groups and joins
  await assertSucceeds(
    bobDb.collection("study_groups").where("visibility", "==", "PUBLIC").get()
  );
  await assertSucceeds(
    bobDb.collection("study_groups").doc("grp_physics").update({
      memberIds: [ALICE_UID, BOB_UID],
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Now Bob can send a voice note message in the group
  await assertSucceeds(
    bobDb
      .collection("study_groups")
      .doc("grp_physics")
      .collection("messages")
      .doc("msg_1")
      .set({
        senderId: BOB_UID,
        senderName: "Bob",
        messageType: "VOICE_NOTE",
        text: "Voice note about Schrödinger eq",
        durationSec: 12,
        createdAt: new Date(Date.now() - 500),
      })
  );

  // Direct 1:1 chat between Alice & Bob
  const chatId = `${ALICE_UID}_${BOB_UID}`;
  await assertSucceeds(
    aliceDb.collection("direct_chats").doc(chatId).set({
      participantIds: [ALICE_UID, BOB_UID],
      participantNames: { [ALICE_UID]: "Alice", [BOB_UID]: "Bob" },
      lastMessageText: "Salam Bob!",
      lastSenderId: ALICE_UID,
      createdAt: created,
      updatedAt: created,
    })
  );
  await assertSucceeds(
    bobDb.collection("direct_chats").where("participantIds", "array-contains", BOB_UID).get()
  );
  // Charlie cannot read Alice-Bob private chat
  await assertFails(charlieDb.collection("direct_chats").doc(chatId).get());
  await assertFails(
    charlieDb.collection("direct_chats").doc(chatId).collection("messages").get()
  );
});

test("LiveChallenges & CallRooms: creation, leaderboard score & signaling parity", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID, { email: "alice@example.com" }).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID, { email: "bob@example.com" }).firestore();
  const charlieDb = testEnv.authenticatedContext("charlie_789", { email: "c@example.com" }).firestore();
  const now = new Date(Date.now() - 2000);

  await assertSucceeds(
    aliceDb.collection("live_challenges").doc("chal_1").set({
      title: "Physics Speed Battle",
      topic: "Newtonian Mechanics",
      world: "SCHOOL",
      hostId: ALICE_UID,
      hostName: "Alice",
      status: "LIVE",
      questionCount: 4,
      questionsJson: "[]",
      visibility: "PUBLIC",
      participantCount: 1,
      createdAt: now,
      updatedAt: now,
    })
  );
  await assertSucceeds(
    bobDb.collection("live_challenges").where("visibility", "==", "PUBLIC").get()
  );
  await assertSucceeds(
    bobDb
      .collection("live_challenges")
      .doc("chal_1")
      .collection("participants")
      .doc(BOB_UID)
      .set({
        userId: BOB_UID,
        displayName: "Bob",
        score: 75,
        answeredCount: 4,
        finished: true,
        updatedAt: new Date(Date.now() - 500),
      })
  );

  // Voice/Video Call Room
  await assertSucceeds(
    aliceDb.collection("call_rooms").doc("call_1").set({
      hostId: ALICE_UID,
      hostName: "Alice",
      targetType: "DIRECT",
      targetId: `${ALICE_UID}_${BOB_UID}`,
      targetName: "Bob",
      callType: "VIDEO",
      status: "RINGING",
      memberIds: [ALICE_UID, BOB_UID],
      activeUids: [ALICE_UID],
      createdAt: now,
      updatedAt: now,
    })
  );
  await assertSucceeds(
    bobDb.collection("call_rooms").where("memberIds", "array-contains", BOB_UID).get()
  );
  await assertSucceeds(
    bobDb.collection("call_rooms").doc("call_1").update({
      status: "ACTIVE",
      activeUids: [ALICE_UID, BOB_UID],
      updatedAt: new Date(Date.now() - 500),
    })
  );
  await assertFails(charlieDb.collection("call_rooms").doc("call_1").get());
});

test("Curricula: Admin-only creation/update/delete, public learner read & user academic scope persistence", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID, { email: "alice@example.com" }).firestore();
  const adminDb = testEnv.authenticatedContext(ADMIN_UID, ADMIN_CLAIMS).firestore();
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  const now = new Date(Date.now() - 1000);

  const sampleDoc = {
    world: "SCHOOL",
    academicYear: "2025-2026",
    gradeOrLevel: "الصف الأول الثانوي",
    subjectName: "الفيزياء",
    textbookTitle: "كتاب الفيزياء المعتمد - الصف الأول",
    unitOrChapter: "الوحدة الأولى: الحركة والقوى",
    syllabusContent: "قوانين نيوتن الثلاثة، التسارع، السرعة المتجهة، وتطبيقات السقوط الحر.",
    orderIndex: 1,
    strictScope: true,
    visibility: "PUBLIC",
    createdBy: ADMIN_UID,
    createdAt: now,
    updatedAt: now,
  };

  // Non-admin and unauth cannot create curricula
  await assertFails(aliceDb.collection("curricula").doc("phys_g10_u1").set(sampleDoc));
  await assertFails(unauthDb.collection("curricula").where("visibility", "==", "PUBLIC").get());

  // Role-claimed admin can create & update
  await assertSucceeds(adminDb.collection("curricula").doc("phys_g10_u1").set(sampleDoc));
  await assertSucceeds(
    adminDb.collection("curricula").doc("phys_g10_u1").update({
      syllabusContent: "تحديث المحتوى الرسمي للوحدة الأولى.",
      updatedAt: new Date(Date.now() - 300),
    })
  );

  // Signed-in learner can list and read PUBLIC curricula, cannot delete
  await assertSucceeds(
    aliceDb.collection("curricula").where("visibility", "==", "PUBLIC").get()
  );
  await assertFails(aliceDb.collection("curricula").doc("phys_g10_u1").delete());

  // Signed-in learner can persist selectedAcademicYear, selectedGradeOrLevel, selectedSubject
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).set({
      userId: ALICE_UID,
      displayName: "Alice",
      educationLevel: "SCHOOL",
      preferredWorld: "SCHOOL",
      preferredLanguage: "ar",
      themeMode: "system",
      novaLiteMode: false,
      xpPoints: 25,
      streakDays: 1,
      createdAt: now,
      updatedAt: now,
    })
  );
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).update({
      selectedAcademicYear: "2025-2026",
      selectedGradeOrLevel: "الصف الأول الثانوي",
      selectedSubject: "الفيزياء",
      updatedAt: new Date(Date.now() - 200),
    })
  );
});

test("UserProfile P0 zero-trust: forbid passwordHash/passwordSalt and lock XP/streak mutations", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID, { email: "alice@example.com" }).firestore();
  const now = new Date(Date.now() - 1000);

  // Attempting to create profile with passwordHash/passwordSalt MUST be rejected
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).set({
      userId: ALICE_UID,
      displayName: "Alice",
      educationLevel: "SCHOOL",
      preferredWorld: "SCHOOL",
      preferredLanguage: "ar",
      themeMode: "system",
      novaLiteMode: false,
      accountEmail: "alice@example.com",
      passwordSalt: "a1b2c3d4e5f60718293a4b5c6d7e8f90",
      passwordHash: "0123456789abcdef0123456789abcdef0123456789abcdef0123456789abcdef",
      xpPoints: 25,
      streakDays: 1,
      createdAt: now,
      updatedAt: now,
    })
  );

  // Creating profile with inflated XP on signup MUST be rejected
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).set({
      userId: ALICE_UID,
      displayName: "Alice",
      educationLevel: "SCHOOL",
      preferredWorld: "SCHOOL",
      preferredLanguage: "ar",
      themeMode: "system",
      novaLiteMode: false,
      xpPoints: 5000,
      streakDays: 1,
      createdAt: now,
      updatedAt: now,
    })
  );

  // Clean profile creation succeeds
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).set({
      userId: ALICE_UID,
      displayName: "Alice",
      educationLevel: "SCHOOL",
      preferredWorld: "SCHOOL",
      preferredLanguage: "ar",
      themeMode: "system",
      novaLiteMode: false,
      accountEmail: "alice@example.com",
      xpPoints: 25,
      streakDays: 1,
      createdAt: now,
      updatedAt: now,
    })
  );

  // Updating profile with passwordHash or streakDays MUST be rejected
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      passwordHash: "fedcba9876543210fedcba9876543210",
      updatedAt: new Date(Date.now() - 500),
    })
  );
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      streakDays: 365,
      updatedAt: new Date(Date.now() - 400),
    })
  );
});

test("WhatsApp Chat Enhancements: IMAGE messages, reply quotes, @Nova AI flag, and oversized image rejection", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID, { email: "alice@example.com" }).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID, { email: "bob@example.com" }).firestore();
  const created = new Date(Date.now() - 5000);

  await assertSucceeds(
    aliceDb.collection("study_groups").doc("grp_math").set({
      name: "Calculus Circle",
      world: "UNIVERSITY",
      visibility: "PUBLIC",
      createdBy: ALICE_UID,
      memberIds: [ALICE_UID, BOB_UID],
      createdAt: created,
      updatedAt: created,
    })
  );

  // Valid IMAGE + reply quote message
  await assertSucceeds(
    aliceDb
      .collection("study_groups")
      .doc("grp_math")
      .collection("messages")
      .doc("img_msg_1")
      .set({
        senderId: ALICE_UID,
        senderName: "Alice",
        messageType: "IMAGE",
        text: "Derivative problem photo",
        durationSec: 0,
        imageBase64: "data:image/jpeg;base64,/9j/4AAQSkZJRg==",
        replyToMessageId: "prev_1",
        replyToSenderName: "Bob",
        replyToPreview: "Try chain rule first",
        aiMentorReply: false,
        createdAt: new Date(Date.now() - 1000),
      })
  );

  // Valid @Nova AI mentor reply in group chat
  await assertSucceeds(
    bobDb
      .collection("study_groups")
      .doc("grp_math")
      .collection("messages")
      .doc("ai_msg_1")
      .set({
        senderId: BOB_UID,
        senderName: "Nova AI",
        messageType: "TEXT",
        text: "Use power rule then chain rule!",
        durationSec: 0,
        replyToMessageId: "img_msg_1",
        replyToSenderName: "Alice",
        replyToPreview: "Derivative problem photo",
        aiMentorReply: true,
        createdAt: new Date(Date.now() - 500),
      })
  );

  // Oversized imageBase64 (>140,000 chars) must be denied
  await assertFails(
    aliceDb
      .collection("study_groups")
      .doc("grp_math")
      .collection("messages")
      .doc("img_too_big")
      .set({
        senderId: ALICE_UID,
        senderName: "Alice",
        messageType: "IMAGE",
        text: "Too large",
        durationSec: 0,
        imageBase64: "A".repeat(145000),
        createdAt: new Date(Date.now() - 200),
      })
  );
});


