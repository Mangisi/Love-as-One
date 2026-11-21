const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const HOST_UID = "host_alice";
const GUEST_UID = "guest_bob";
const STRANGER_UID = "stranger_eve";
const ROOM_ID = "LUV429";
const ROUND_ID = "round_0";

const [emulatorHost, emulatorPortStr] = (process.env.FIRESTORE_EMULATOR_HOST || "127.0.0.1:8085").split(":");
const emulatorPort = parseInt(emulatorPortStr, 10);

function pastDate(offsetMs = 2000) {
  return new Date(Date.now() - offsetMs);
}

function makeRoomPayload(created) {
  return {
    roomCode: ROOM_ID,
    hostUid: HOST_UID,
    hostName: "Alice",
    hostAvatarId: 0,
    memberUids: [HOST_UID],
    hostReady: false,
    guestReady: false,
    categories: ["KNOW_ME", "ROMANCE"],
    includeIntimate: false,
    hostAgreedIntimate: false,
    guestAgreedIntimate: false,
    totalRounds: 10,
    difficulty: "ALL",
    startingPlayerRole: "HOST",
    status: "WAITING",
    currentRoundIndex: 0,
    hostScore: 0,
    guestScore: 0,
    hostCorrectCount: 0,
    guestCorrectCount: 0,
    hostRoundsGuessed: 0,
    guestRoundsGuessed: 0,
    hostLastSeenAt: created,
    createdAt: created,
    updatedAt: created,
  };
}

function makeRoundPayload(created) {
  return {
    roundIndex: 0,
    memberUids: [HOST_UID, GUEST_UID],
    questionId: "km_colour",
    category: "KNOW_ME",
    promptForGuesser: "What is Bob's favourite colour?",
    promptForConfirmer: "What is your favourite colour? Enter your actual answer to confirm.",
    answerType: "MULTIPLE_CHOICE",
    options: ["Red", "Blue", "Green", "Black", "White", "Pink", "Purple", "Other"],
    acceptableAliases: [],
    numericTolerance: 0,
    guesserUid: HOST_UID,
    confirmerUid: GUEST_UID,
    guesserSubmitted: false,
    confirmerSubmitted: false,
    status: "ANSWERING",
    pointsAwarded: 0,
    createdAt: created,
    updatedAt: created,
  };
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

test("Unauthenticated users cannot read or write any collection", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  await assertFails(unauthDb.collection("users").doc(HOST_UID).get());
  await assertFails(unauthDb.collection("rooms").doc(ROOM_ID).get());
  await assertFails(unauthDb.collection("rooms").where("memberUids", "array-contains", HOST_UID).get());
});

test("User profile, custom questions, and game history enforce strict owner isolation", async () => {
  const aliceDb = testEnv.authenticatedContext(HOST_UID).firestore();
  const bobDb = testEnv.authenticatedContext(GUEST_UID).firestore();
  const now = pastDate();

  await assertSucceeds(
    aliceDb.collection("users").doc(HOST_UID).set({
      userId: HOST_UID,
      displayName: "Alice",
      avatarId: 1,
      partnerName: "Bob",
      gamesPlayed: 0,
      gamesWon: 0,
      totalCorrect: 0,
      totalGuessed: 0,
      createdAt: now,
      updatedAt: now,
    })
  );

  // Bob cannot read or overwrite Alice's profile
  await assertFails(bobDb.collection("users").doc(HOST_UID).get());
  await assertFails(bobDb.collection("users").doc(HOST_UID).update({ displayName: "Hacked", updatedAt: pastDate(500) }));

  // Custom question CRUD
  await assertSucceeds(
    aliceDb.collection("users").doc(HOST_UID).collection("custom_questions").doc("q1").set({
      userId: HOST_UID,
      promptText: "Where did we take our first trip?",
      answerType: "SHORT_TEXT",
      options: [],
      createdAt: now,
      updatedAt: now,
    })
  );
  await assertSucceeds(aliceDb.collection("users").doc(HOST_UID).collection("custom_questions").get());
  await assertFails(bobDb.collection("users").doc(HOST_UID).collection("custom_questions").get());

  // Game history create & delete
  await assertSucceeds(
    aliceDb.collection("users").doc(HOST_UID).collection("game_history").doc("h1").set({
      userId: HOST_UID,
      roomCode: ROOM_ID,
      hostName: "Alice",
      guestName: "Bob",
      hostScore: 6,
      guestScore: 4,
      totalRounds: 10,
      hostCorrect: 3,
      guestCorrect: 2,
      winnerName: "Alice",
      tied: false,
      categories: ["KNOW_ME"],
      playedAt: now,
    })
  );
  await assertSucceeds(aliceDb.collection("users").doc(HOST_UID).collection("game_history").doc("h1").delete());
  await assertFails(bobDb.collection("users").doc(HOST_UID).collection("game_history").get());
});

test("Rooms are non-searchable, allow joining by exact code, and enforce dual-consent for intimate mode", async () => {
  const aliceDb = testEnv.authenticatedContext(HOST_UID).firestore();
  const bobDb = testEnv.authenticatedContext(GUEST_UID).firestore();
  const eveDb = testEnv.authenticatedContext(STRANGER_UID).firestore();
  const created = pastDate(5000);

  await assertSucceeds(aliceDb.collection("rooms").doc(ROOM_ID).set(makeRoomPayload(created)));

  // Unfiltered room list query is rejected (anti-scraping)
  await assertFails(eveDb.collection("rooms").get());
  // Filtered member query succeeds for Alice
  await assertSucceeds(aliceDb.collection("rooms").where("memberUids", "array-contains", HOST_UID).get());

  // Bob joins by exact room code
  await assertSucceeds(
    bobDb.collection("rooms").doc(ROOM_ID).update({
      guestUid: GUEST_UID,
      guestName: "Bob",
      guestAvatarId: 2,
      memberUids: [HOST_UID, GUEST_UID],
      guestReady: false,
      guestLastSeenAt: pastDate(2000),
      updatedAt: pastDate(2000),
    })
  );

  // Stranger Eve can no longer get the room once joined
  await assertFails(eveDb.collection("rooms").doc(ROOM_ID).get());

  // Host cannot enable includeIntimate without Guest agreeing
  await assertFails(
    aliceDb.collection("rooms").doc(ROOM_ID).update({
      hostAgreedIntimate: true,
      includeIntimate: true,
      updatedAt: pastDate(1500),
    })
  );

  // Host agrees, then Guest agrees -> includeIntimate can be enabled
  await assertSucceeds(
    aliceDb.collection("rooms").doc(ROOM_ID).update({
      hostAgreedIntimate: true,
      hostReady: true,
      updatedAt: pastDate(1400),
    })
  );
  await assertSucceeds(
    bobDb.collection("rooms").doc(ROOM_ID).update({
      guestAgreedIntimate: true,
      includeIntimate: true,
      guestReady: true,
      updatedAt: pastDate(1200),
    })
  );
});

test("Anti-cheat: answers stay strictly private & immutable until both submit, then reveal simultaneously", async () => {
  const aliceDb = testEnv.authenticatedContext(HOST_UID).firestore();
  const bobDb = testEnv.authenticatedContext(GUEST_UID).firestore();
  const created = pastDate(10000);

  // Setup joined & playing room + round_0
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    const db = ctx.firestore();
    await db.collection("rooms").doc(ROOM_ID).set({
      ...makeRoomPayload(created),
      guestUid: GUEST_UID,
      guestName: "Bob",
      guestAvatarId: 2,
      memberUids: [HOST_UID, GUEST_UID],
      hostReady: true,
      guestReady: true,
      status: "PLAYING",
      guestLastSeenAt: created,
    });
    await db.collection("rooms").doc(ROOM_ID).collection("rounds").doc(ROUND_ID).set(makeRoundPayload(created));
  });

  const roundRefAlice = aliceDb.collection("rooms").doc(ROOM_ID).collection("rounds").doc(ROUND_ID);
  const roundRefBob = bobDb.collection("rooms").doc(ROOM_ID).collection("rounds").doc(ROUND_ID);

  // 1. Alice (Guesser) atomically locks her guess "White"
  const aliceBatch = aliceDb.batch();
  aliceBatch.set(roundRefAlice.collection("submissions").doc(HOST_UID), {
    uid: HOST_UID,
    memberUids: [HOST_UID, GUEST_UID],
    role: "GUESSER",
    answer: "White",
    submittedAt: pastDate(4000),
  });
  aliceBatch.update(roundRefAlice, {
    guesserSubmitted: true,
    updatedAt: pastDate(4000),
  });
  await assertSucceeds(aliceBatch.commit());

  // 2. ANTI-CHEAT CHECK: Bob (Confirmer) CANNOT read Alice's guess before submitting!
  await assertFails(roundRefBob.collection("submissions").doc(HOST_UID).get());
  // Neither can list submissions!
  await assertFails(roundRefBob.collection("submissions").get());
  // Alice CANNOT edit or delete her locked guess!
  await assertFails(
    roundRefAlice.collection("submissions").doc(HOST_UID).update({ answer: "Green" })
  );
  await assertFails(roundRefAlice.collection("submissions").doc(HOST_UID).delete());
  // Neither player can trigger REVEALED while confirmerSubmitted is false!
  await assertFails(
    roundRefBob.update({
      status: "REVEALED",
      revealedGuess: "White",
      revealedActual: "Green",
      answerMatched: false,
      pointsAwarded: 0,
      updatedAt: pastDate(3500),
    })
  );

  // 3. Bob (Confirmer) locks his actual answer "Green"
  const bobBatch = bobDb.batch();
  bobBatch.set(roundRefBob.collection("submissions").doc(GUEST_UID), {
    uid: GUEST_UID,
    memberUids: [HOST_UID, GUEST_UID],
    role: "CONFIRMER",
    answer: "Green",
    submittedAt: pastDate(3000),
  });
  bobBatch.update(roundRefBob, {
    confirmerSubmitted: true,
    updatedAt: pastDate(3000),
  });
  await assertSucceeds(bobBatch.commit());

  // 4. Bob CANNOT change his actual answer after submitting!
  await assertFails(
    roundRefBob.collection("submissions").doc(GUEST_UID).update({ answer: "White" })
  );

  // 5. Now BOTH have submitted, both can read both submissions and reveal!
  await assertSucceeds(roundRefBob.collection("submissions").doc(HOST_UID).get());
  await assertSucceeds(roundRefAlice.collection("submissions").doc(GUEST_UID).get());

  await assertSucceeds(
    roundRefBob.update({
      status: "REVEALED",
      revealedGuess: "White",
      revealedActual: "Green",
      answerMatched: false,
      pointsAwarded: 0,
      updatedAt: pastDate(2000),
    })
  );

  // 6. Post-reveal emoji reactions work; room terminal locking works
  await assertSucceeds(roundRefAlice.update({ guesserReaction: "😂", updatedAt: pastDate(1000) }));
  await assertSucceeds(
    aliceDb.collection("rooms").doc(ROOM_ID).update({
      status: "FINISHED",
      updatedAt: pastDate(500),
    })
  );
  // Once FINISHED, room cannot be modified (terminal lock)
  await assertFails(
    aliceDb.collection("rooms").doc(ROOM_ID).update({
      hostScore: 99,
      updatedAt: pastDate(100),
    })
  );
});
