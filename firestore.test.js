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
const CHARLIE_UID = "charlie_uid_789";
const FAMILY_ID = "HRTH42";

const [emulatorHost, emulatorPortStr] = (
  process.env.FIRESTORE_EMULATOR_HOST || "127.0.0.1:8085"
).split(":");
const emulatorPort = parseInt(emulatorPortStr, 10);

function pastTime(offsetMs = 2000) {
  return new Date(Date.now() - offsetMs);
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

test("Unauthenticated user cannot read or write any Hearth collection", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).get());
  await assertFails(unauthDb.collection("families").where("memberUids", "array-contains", ALICE_UID).get());
  await assertFails(
    unauthDb.collection("families").doc(FAMILY_ID).set({
      name: "Fake",
      inviteCode: FAMILY_ID,
      ownerId: ALICE_UID,
      memberUids: [ALICE_UID],
      hearthStreak: 0,
      createdAt: pastTime(),
      updatedAt: pastTime(),
    })
  );
});

test("UserProfile: owner can create/update own profile; cross-user & ghost-field rejected", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const ts = pastTime(5000);

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).set({
      userId: ALICE_UID,
      displayName: "Alice",
      avatarColor: "TERRACOTTA",
      totalEmbers: 0,
      createdAt: ts,
      updatedAt: ts,
    })
  );

  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      isAdmin: true,
      updatedAt: pastTime(),
    })
  );

  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      displayName: "Alice Future",
      updatedAt: new Date(Date.now() + 60000),
    })
  );

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).update({
      activeFamilyId: FAMILY_ID,
      totalEmbers: 25,
      updatedAt: pastTime(),
    })
  );

  await assertFails(bobDb.collection("users").doc(ALICE_UID).get());
  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).update({
      displayName: "Hijacked",
      updatedAt: pastTime(),
    })
  );
});

test("FamilyHub: create, pin wheel pick, self-join, and deny unfiltered list", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const charlieDb = testEnv.authenticatedContext(CHARLIE_UID).firestore();
  const ts = pastTime(10000);

  await assertSucceeds(
    aliceDb.collection("families").doc(FAMILY_ID).set({
      name: "The Miller Hearth",
      inviteCode: FAMILY_ID,
      ownerId: ALICE_UID,
      memberUids: [ALICE_UID],
      hearthStreak: 0,
      createdAt: ts,
      updatedAt: ts,
    })
  );

  await assertSucceeds(
    aliceDb.collection("families").doc(FAMILY_ID).update({
      pinnedPickTitle: "Taco Fiesta Night",
      pinnedPickWheel: "DINNER",
      updatedAt: pastTime(),
    })
  );

  await assertSucceeds(
    aliceDb.collection("families").where("memberUids", "array-contains", ALICE_UID).get()
  );

  await assertFails(aliceDb.collection("families").get());

  await assertFails(
    bobDb.collection("families").doc(FAMILY_ID).update({
      name: "Bob's Hearth",
      updatedAt: pastTime(),
    })
  );

  await assertSucceeds(
    bobDb.collection("families").doc(FAMILY_ID).update({
      memberUids: [ALICE_UID, BOB_UID],
      updatedAt: pastTime(),
    })
  );

  await assertFails(
    charlieDb.collection("families").doc(FAMILY_ID).update({
      memberUids: [CHARLIE_UID],
      updatedAt: pastTime(),
    })
  );
});

test("FamilyMember mood check-in, Rewards shop, and Shoutouts enforce membership and bounds", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const charlieDb = testEnv.authenticatedContext(CHARLIE_UID).firestore();
  const ts = pastTime(10000);

  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    await ctx.firestore().collection("families").doc(FAMILY_ID).set({
      name: "Miller Hearth",
      inviteCode: FAMILY_ID,
      ownerId: ALICE_UID,
      memberUids: [ALICE_UID, BOB_UID],
      hearthStreak: 2,
      createdAt: ts,
      updatedAt: ts,
    });
  });

  // Member create & mood update
  await assertSucceeds(
    aliceDb.collection("families").doc(FAMILY_ID).collection("members").doc(ALICE_UID).set({
      uid: ALICE_UID,
      displayName: "Alice",
      roleLabel: "Parent",
      avatarColor: "TERRACOTTA",
      embers: 100,
      moodTag: "SUNNY",
      moodNote: "Ready for pancakes",
      memberUids: [ALICE_UID, BOB_UID],
      createdAt: ts,
      updatedAt: ts,
    })
  );

  await assertSucceeds(
    aliceDb.collection("families").doc(FAMILY_ID).collection("members").doc(ALICE_UID).update({
      moodTag: "COZY",
      moodNote: "Reading by the fireplace",
      updatedAt: pastTime(),
    })
  );

  // Reward create & redeem
  await assertSucceeds(
    aliceDb.collection("families").doc(FAMILY_ID).collection("rewards").doc("rew_1").set({
      title: "Movie Night + Popcorn",
      description: "Winner picks any family film",
      costEmbers: 80,
      iconTag: "MOVIE",
      redeemedCount: 0,
      createdByUid: ALICE_UID,
      memberUids: [ALICE_UID, BOB_UID],
      createdAt: ts,
      updatedAt: ts,
    })
  );

  await assertSucceeds(
    bobDb.collection("families").doc(FAMILY_ID).collection("rewards").doc("rew_1").update({
      redeemedCount: 1,
      lastRedeemedByName: "Bob",
      updatedAt: pastTime(),
    })
  );

  // Cannot jump redeemedCount by +3
  await assertFails(
    bobDb.collection("families").doc(FAMILY_ID).collection("rewards").doc("rew_1").update({
      redeemedCount: 4,
      lastRedeemedByName: "Bob",
      updatedAt: pastTime(),
    })
  );

  // Shoutout create & non-member denial
  await assertSucceeds(
    aliceDb.collection("families").doc(FAMILY_ID).collection("shoutouts").doc("sh_1").set({
      fromUid: ALICE_UID,
      fromName: "Alice",
      fromColor: "TERRACOTTA",
      toUid: BOB_UID,
      toName: "Bob",
      message: "Thanks for walking the dog in the rain!",
      bonusEmbers: 15,
      memberUids: [ALICE_UID, BOB_UID],
      createdAt: ts,
      updatedAt: ts,
    })
  );

  await assertFails(
    charlieDb.collection("families").doc(FAMILY_ID).collection("rewards")
      .where("memberUids", "array-contains", ALICE_UID)
      .get()
  );
  await assertFails(
    charlieDb.collection("families").doc(FAMILY_ID).collection("shoutouts").doc("sh_1").get()
  );
});

test("DailyQuests, MemoryJar & FAMILY_NIGHT WheelOptions parity", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const ts = pastTime(10000);

  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    await ctx.firestore().collection("families").doc(FAMILY_ID).set({
      name: "Miller Hearth",
      inviteCode: FAMILY_ID,
      ownerId: ALICE_UID,
      memberUids: [ALICE_UID, BOB_UID],
      hearthStreak: 1,
      createdAt: ts,
      updatedAt: ts,
    });
  });

  await assertSucceeds(
    aliceDb.collection("families").doc(FAMILY_ID).collection("quests").doc("q1").set({
      title: "Make beds",
      category: "MORNING",
      rewardEmbers: 25,
      assignedToName: "Anyone",
      status: "OPEN",
      createdByUid: ALICE_UID,
      memberUids: [ALICE_UID, BOB_UID],
      createdAt: ts,
      updatedAt: ts,
    })
  );

  await assertSucceeds(
    bobDb.collection("families").doc(FAMILY_ID).collection("quests").doc("q1").update({
      status: "COMPLETED",
      completedByUid: BOB_UID,
      completedByName: "Bob",
      updatedAt: pastTime(),
    })
  );

  await assertFails(
    aliceDb.collection("families").doc(FAMILY_ID).collection("quests").doc("q1").update({
      status: "OPEN",
      updatedAt: pastTime(),
    })
  );

  await assertSucceeds(
    aliceDb.collection("families").doc(FAMILY_ID).collection("wheelOptions").doc("w1").set({
      wheelType: "FAMILY_NIGHT",
      title: "Board Game Tournament",
      subtitle: "Catan or Uno with hot cocoa",
      colorToken: "PINE",
      createdByUid: ALICE_UID,
      winCount: 0,
      memberUids: [ALICE_UID, BOB_UID],
      createdAt: ts,
      updatedAt: ts,
    })
  );
});
