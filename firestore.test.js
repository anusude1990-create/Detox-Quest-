const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const ALICE_UID = "alice_uid_001";
const BOB_UID = "bob_uid_002";
const CAROL_UID = "carol_uid_003";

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
  if (testEnv) {
    await testEnv.cleanup();
  }
});

beforeEach(async () => {
  if (testEnv) {
    await testEnv.clearFirestore();
  }
});

function pastDate(offsetMs = 5000) {
  return new Date(Date.now() - offsetMs);
}

function futureDate(offsetMs = 60000) {
  return new Date(Date.now() + offsetMs);
}

function makeUserProfile(uid, username = "AliceZen", squadId = undefined) {
  const doc = {
    userId: uid,
    username,
    avatarId: "emerald_fox",
    points: 100,
    weeklyPoints: 100,
    streakDays: 3,
    baselineScreenMinutes: 240,
    dailyFocusGoalMinutes: 60,
    primaryGoal: "STUDY",
    todayScreenMinutes: 45,
    todayDoomscrollMinutes: 15,
    lastPenaltyDate: "",
    weeklyScreenMinutes: [220, 190, 160, 140, 110, 95, 45],
    badges: ["first_detox"],
    onboardingCompleted: true,
    createdAt: pastDate(10000),
    updatedAt: pastDate(10000),
  };
  if (squadId) doc.squadId = squadId;
  return doc;
}

test("Unauthenticated requests are denied across all collections", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).get());
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).set(makeUserProfile(ALICE_UID)));
  await assertFails(unauthDb.collection("squads").where("memberUids", "array-contains", ALICE_UID).get());
  await assertFails(unauthDb.collection("leaderboard_squads").where("memberCount", ">=", 1).get());
  await assertFails(unauthDb.collection("squad_invites").doc("ABC123").get());
});

test("UserProfile & DailyScreenLog: owner-isolated, rejects cross-user and ghost fields", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();

  // Valid create
  await assertSucceeds(aliceDb.collection("users").doc(ALICE_UID).set(makeUserProfile(ALICE_UID)));

  // Valid partial update
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).update({
      points: 125,
      weeklyPoints: 125,
      updatedAt: pastDate(1000),
    })
  );

  // Reject immutable createdAt modification
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      createdAt: pastDate(500),
      updatedAt: pastDate(500),
    })
  );

  // Reject ghost field / role escalation
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      isAdmin: true,
      updatedAt: pastDate(1000),
    })
  );

  // Reject tampered future timestamp
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      points: 150,
      updatedAt: futureDate(),
    })
  );

  // Cross-user read & write rejected
  await assertFails(bobDb.collection("users").doc(ALICE_UID).get());
  await assertFails(bobDb.collection("users").doc(ALICE_UID).update({ points: 0, updatedAt: pastDate(1000) }));

  // DailyScreenLog owner-only CRUD
  const dateKey = "2026-12-13";
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("daily_logs").doc(dateKey).set({
      dateKey,
      userId: ALICE_UID,
      totalMinutes: 90,
      doomscrollMinutes: 25,
      focusMinutes: 50,
      questsCompleted: 2,
      penalized: false,
      topApps: ["YouTube: 25m", "Docs: 40m"],
      createdAt: pastDate(5000),
      updatedAt: pastDate(5000),
    })
  );
  await assertSucceeds(aliceDb.collection("users").doc(ALICE_UID).collection("daily_logs").get());
  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("daily_logs").get());
});

test("Squad creation, invite lookup, join (max 10 cap), and filtered queries", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const squadId = "squad_alpha";
  const inviteCode = "ALP123";
  const now = pastDate(10000);

  // Batch create squad + invite + leaderboard entry + initial leader member
  const batch = aliceDb.batch();
  batch.set(aliceDb.collection("squads").doc(squadId), {
    name: "Emerald Guardians",
    inviteCode,
    leaderUid: ALICE_UID,
    memberUids: [ALICE_UID],
    memberCount: 1,
    totalPoints: 100,
    weeklyPoints: 100,
    cycleNumber: 1,
    crestId: "crest_emerald",
    createdAt: now,
    updatedAt: now,
  });
  batch.set(aliceDb.collection("squad_invites").doc(inviteCode), {
    squadId,
    squadName: "Emerald Guardians",
    leaderUid: ALICE_UID,
    memberCount: 1,
    createdAt: now,
    updatedAt: now,
  });
  batch.set(aliceDb.collection("leaderboard_squads").doc(squadId), {
    squadName: "Emerald Guardians",
    leaderUid: ALICE_UID,
    memberCount: 1,
    totalPoints: 100,
    weeklyPoints: 100,
    cycleNumber: 1,
    crestId: "crest_emerald",
    createdAt: now,
    updatedAt: now,
  });
  await assertSucceeds(batch.commit());

  await assertSucceeds(
    aliceDb.collection("squads").doc(squadId).collection("members").doc(ALICE_UID).set({
      userId: ALICE_UID,
      squadId,
      username: "AliceZen",
      avatarId: "emerald_fox",
      role: "leader",
      points: 100,
      weeklyPoints: 100,
      streakDays: 3,
      todayScreenMinutes: 45,
      memberUids: [ALICE_UID],
      joinedAt: now,
      updatedAt: now,
    })
  );

  // Unfiltered squad list query fails; member-scoped query succeeds
  await assertFails(aliceDb.collection("squads").get());
  await assertSucceeds(aliceDb.collection("squads").where("memberUids", "array-contains", ALICE_UID).get());

  // Bob looks up invite code and joins squad
  await assertSucceeds(bobDb.collection("squad_invites").doc(inviteCode).get());
  await assertFails(bobDb.collection("squad_invites").get()); // list forbidden

  await assertSucceeds(
    bobDb.collection("squads").doc(squadId).update({
      memberUids: [ALICE_UID, BOB_UID],
      memberCount: 2,
      updatedAt: pastDate(2000),
    })
  );

  // Bob creates his member doc
  await assertSucceeds(
    bobDb.collection("squads").doc(squadId).collection("members").doc(BOB_UID).set({
      userId: BOB_UID,
      squadId,
      username: "BobFocus",
      avatarId: "purple_owl",
      role: "member",
      points: 100,
      weeklyPoints: 100,
      streakDays: 1,
      todayScreenMinutes: 60,
      memberUids: [ALICE_UID, BOB_UID],
      joinedAt: pastDate(1500),
      updatedAt: pastDate(1500),
    })
  );

  // Global leaderboard filtered query succeeds
  await assertSucceeds(
    bobDb.collection("leaderboard_squads").where("memberCount", ">=", 1).get()
  );

  // Enforce 10-member cap: seed 10-member squad and confirm 11th join fails
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    const tenUids = Array.from({ length: 10 }, (_, i) => `u_${i}`);
    await ctx.firestore().collection("squads").doc("full_squad").set({
      name: "Full Ten",
      inviteCode: "TEN999",
      leaderUid: "u_0",
      memberUids: tenUids,
      memberCount: 10,
      totalPoints: 500,
      weeklyPoints: 500,
      cycleNumber: 1,
      crestId: "crest_emerald",
      createdAt: now,
      updatedAt: now,
    });
  });

  const carolDb = testEnv.authenticatedContext(CAROL_UID).firestore();
  await assertFails(carolDb.collection("squads").doc("full_squad").get());
  await assertFails(
    carolDb.collection("squads").doc("full_squad").update({
      memberUids: [...Array.from({ length: 10 }, (_, i) => `u_${i}`), CAROL_UID],
      memberCount: 11,
      updatedAt: pastDate(1000),
    })
  );
});

test("Proposals, majority voting, terminal state lock, quests, and group chat", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const carolDb = testEnv.authenticatedContext(CAROL_UID).firestore();
  const squadId = "squad_beta";
  const members = [ALICE_UID, BOB_UID];
  const now = pastDate(10000);

  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    await ctx.firestore().collection("squads").doc(squadId).set({
      name: "Night Owls",
      inviteCode: "OWL777",
      leaderUid: ALICE_UID,
      memberUids: members,
      memberCount: 2,
      totalPoints: 200,
      weeklyPoints: 200,
      cycleNumber: 1,
      crestId: "crest_purple",
      createdAt: now,
      updatedAt: now,
    });
  });

  // Create quest
  await assertSucceeds(
    aliceDb.collection("squads").doc(squadId).collection("quests").doc("q1").set({
      squadId,
      title: "Deep Study 45m",
      description: "Focus session with zero social media.",
      category: "STUDY",
      scope: "COMMON",
      pointValue: 30,
      durationMinutes: 45,
      createdByUid: ALICE_UID,
      completedByUids: [],
      status: "ACTIVE",
      memberUids: members,
      createdAt: now,
      updatedAt: now,
    })
  );

  // Create appeal proposal
  await assertSucceeds(
    bobDb.collection("squads").doc(squadId).collection("proposals").doc("p1").set({
      squadId,
      type: "APPEAL_PENALTY",
      title: "Appeal 2h Limit Penalty",
      statement: "Used YouTube for university lecture recordings.",
      proposerUid: BOB_UID,
      proposerName: "BobFocus",
      targetUid: BOB_UID,
      targetName: "BobFocus",
      pointsDelta: 20,
      questDurationMinutes: 0,
      approveUids: [BOB_UID],
      rejectUids: [],
      requiredMajority: 2,
      statements: ["BobFocus: Used YouTube for university lecture recordings."],
      status: "OPEN",
      executed: false,
      memberUids: members,
      createdAt: now,
      updatedAt: now,
    })
  );

  // Alice adds statement & approves -> reaches majority 2 -> APPROVED + executed
  await assertSucceeds(
    aliceDb.collection("squads").doc(squadId).collection("proposals").doc("p1").update({
      approveUids: [BOB_UID, ALICE_UID],
      statements: [
        "BobFocus: Used YouTube for university lecture recordings.",
        "AliceZen: Confirmed lecture notes shared!",
      ],
      status: "APPROVED",
      executed: true,
      updatedAt: pastDate(1000),
    })
  );

  // Terminal state lock: once APPROVED, cannot revert to OPEN or change votes
  await assertFails(
    bobDb.collection("squads").doc(squadId).collection("proposals").doc("p1").update({
      status: "OPEN",
      executed: false,
      updatedAt: pastDate(500),
    })
  );

  // Group chat message
  await assertSucceeds(
    aliceDb.collection("squads").doc(squadId).collection("messages").doc("m1").set({
      squadId,
      senderUid: ALICE_UID,
      senderName: "AliceZen",
      senderAvatarId: "emerald_fox",
      text: "Stay focused today squad!",
      messageType: "CHAT",
      memberUids: members,
      createdAt: pastDate(1000),
    })
  );

  // Non-member Carol cannot read or write squad subcollections
  await assertFails(
    carolDb.collection("squads").doc(squadId).collection("messages").get()
  );
  await assertFails(
    carolDb.collection("squads").doc(squadId).collection("messages").doc("m1").get()
  );
  await assertFails(
    carolDb.collection("squads").doc(squadId).collection("proposals").doc("p1").get()
  );
});
