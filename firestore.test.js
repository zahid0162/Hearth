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

  // Ghost field rejected
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      isAdmin: true,
      updatedAt: pastTime(),
    })
  );

  // Future timestamp rejected
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      displayName: "Alice Future",
      updatedAt: new Date(Date.now() + 60000),
    })
  );

  // Valid partial update
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).update({
      activeFamilyId: FAMILY_ID,
      totalEmbers: 25,
      updatedAt: pastTime(),
    })
  );

  // Cross-user read/write denied
  await assertFails(bobDb.collection("users").doc(ALICE_UID).get());
  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).update({
      displayName: "Hijacked",
      updatedAt: pastTime(),
    })
  );
});

test("FamilyHub: create, filtered list, self-join via code, and deny unfiltered list / non-member rename", async () => {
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

  // Filtered list query matching Kotlin repository succeeds for member
  await assertSucceeds(
    aliceDb.collection("families").where("memberUids", "array-contains", ALICE_UID).get()
  );

  // Unfiltered list fails
  await assertFails(aliceDb.collection("families").get());

  // Bob cannot rename family before joining
  await assertFails(
    bobDb.collection("families").doc(FAMILY_ID).update({
      name: "Bob's Hearth",
      updatedAt: pastTime(),
    })
  );

  // Bob can self-join with exact invite code by appending only himself
  await assertSucceeds(
    bobDb.collection("families").doc(FAMILY_ID).update({
      memberUids: [ALICE_UID, BOB_UID],
      updatedAt: pastTime(),
    })
  );

  // Charlie cannot hijack Bob's join or drop Alice
  await assertFails(
    charlieDb.collection("families").doc(FAMILY_ID).update({
      memberUids: [CHARLIE_UID],
      updatedAt: pastTime(),
    })
  );
});

test("DailyQuests: Kotlin-aligned create, complete (terminal lock), edit, and cross-family denial", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const charlieDb = testEnv.authenticatedContext(CHARLIE_UID).firestore();
  const ts = pastTime(10000);

  // Seed family with Alice & Bob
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

  // Create quest (omits null assignedToUid / completedByUid / id)
  await assertSucceeds(
    aliceDb.collection("families").doc(FAMILY_ID).collection("quests").doc("quest_1").set({
      title: "Make beds before breakfast",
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

  // Creating with @DocumentId `id` field fails
  await assertFails(
    aliceDb.collection("families").doc(FAMILY_ID).collection("quests").doc("quest_2").set({
      id: "quest_2",
      title: "Extra ID",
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

  // Filtered list succeeds for Bob
  await assertSucceeds(
    bobDb.collection("families").doc(FAMILY_ID).collection("quests")
      .where("memberUids", "array-contains", BOB_UID)
      .get()
  );

  // Charlie (non-member) cannot list Alice's quests, run unfiltered query, or read quest_1
  await assertFails(
    charlieDb.collection("families").doc(FAMILY_ID).collection("quests")
      .where("memberUids", "array-contains", ALICE_UID)
      .get()
  );
  await assertFails(
    charlieDb.collection("families").doc(FAMILY_ID).collection("quests").get()
  );
  await assertFails(
    charlieDb.collection("families").doc(FAMILY_ID).collection("quests").doc("quest_1").get()
  );

  // Bob completes quest
  await assertSucceeds(
    bobDb.collection("families").doc(FAMILY_ID).collection("quests").doc("quest_1").update({
      status: "COMPLETED",
      completedByUid: BOB_UID,
      completedByName: "Bob",
      updatedAt: pastTime(),
    })
  );

  // Terminal state lock: cannot reopen or edit COMPLETED quest
  await assertFails(
    aliceDb.collection("families").doc(FAMILY_ID).collection("quests").doc("quest_1").update({
      status: "OPEN",
      updatedAt: pastTime(),
    })
  );
});

test("MemoryJar & WheelOptions: create, heart reaction, spin winCount increment, and non-member denial", async () => {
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
      hearthStreak: 0,
      createdAt: ts,
      updatedAt: ts,
    });
  });

  // Memory note create
  await assertSucceeds(
    aliceDb.collection("families").doc(FAMILY_ID).collection("memories").doc("mem_1").set({
      message: "Pancake Saturday with strawberry smiles!",
      authorUid: ALICE_UID,
      authorName: "Alice",
      authorColor: "AMBER",
      tag: "GRATITUDE",
      heartsCount: 0,
      likedByUids: [],
      memberUids: [ALICE_UID, BOB_UID],
      createdAt: ts,
      updatedAt: ts,
    })
  );

  // Bob hearts the memory
  await assertSucceeds(
    bobDb.collection("families").doc(FAMILY_ID).collection("memories").doc("mem_1").update({
      heartsCount: 1,
      likedByUids: [BOB_UID],
      updatedAt: pastTime(),
    })
  );

  // Bob cannot edit Alice's message text
  await assertFails(
    bobDb.collection("families").doc(FAMILY_ID).collection("memories").doc("mem_1").update({
      message: "Edited by Bob",
      updatedAt: pastTime(),
    })
  );

  // Wheel option create & spin win increment
  await assertSucceeds(
    aliceDb.collection("families").doc(FAMILY_ID).collection("wheelOptions").doc("opt_1").set({
      wheelType: "DINNER",
      title: "Homemade Pizza Night",
      subtitle: "Everyone builds their own toppings",
      colorToken: "TERRACOTTA",
      createdByUid: ALICE_UID,
      winCount: 0,
      memberUids: [ALICE_UID, BOB_UID],
      createdAt: ts,
      updatedAt: ts,
    })
  );

  await assertSucceeds(
    bobDb.collection("families").doc(FAMILY_ID).collection("wheelOptions").doc("opt_1").update({
      winCount: 1,
      updatedAt: pastTime(),
    })
  );

  // Cannot jump winCount by +5
  await assertFails(
    bobDb.collection("families").doc(FAMILY_ID).collection("wheelOptions").doc("opt_1").update({
      winCount: 6,
      updatedAt: pastTime(),
    })
  );

  // Non-member Charlie cannot write
  await assertFails(
    charlieDb.collection("families").doc(FAMILY_ID).collection("wheelOptions").doc("opt_2").set({
      wheelType: "ADVENTURE",
      title: "Sneak in",
      subtitle: "",
      colorToken: "SAGE",
      createdByUid: CHARLIE_UID,
      winCount: 0,
      memberUids: [ALICE_UID, BOB_UID],
      createdAt: ts,
      updatedAt: ts,
    })
  );
});
