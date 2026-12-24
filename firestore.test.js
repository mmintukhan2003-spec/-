const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const ALICE_UID = "alice_uid_101";
const BOB_UID = "bob_uid_202";
const ADMIN_UID = "owner_admin_001";
const ADMIN_EMAIL = "mmintukhan2003@gmail.com";

const [emulatorHost, emulatorPortStr] = (
  process.env.FIRESTORE_EMULATOR_HOST || "127.0.0.1:8085"
).split(":");
const emulatorPort = parseInt(emulatorPortStr, 10);

function pastDate(offsetMs = 5000) {
  return new Date(Date.now() - offsetMs);
}

function makeUserPayload(uid, digitalId = "RM-100001") {
  const ts = pastDate();
  return {
    userId: uid,
    digitalId,
    displayName: "Royal Guest",
    country: "India",
    accountLanguage: "Hindi",
    coins: 50000,
    cumulativeRechargeInr: 0,
    playedCoinGame: false,
    gamerTag: false,
    accountLevel: 1,
    vipLevel: 0,
    vipExpiresAtMs: 0,
    activeFrameId: "starter_welcome",
    customNameFrameText: "",
    ownedFrames: ["starter_welcome"],
    banned: false,
    role: "USER",
    agencyId: "",
    cpPartnerUid: "",
    cpPartnerName: "",
    cpLevel: 0,
    firstEntryCompleted: false,
    pkCards: 0,
    dailyGiftEarnings: 0,
    monthlyGiftEarnings: 0,
    activeShiftHours: 0,
    createdAt: ts,
    updatedAt: ts,
  };
}

function makeRoomPayload(ownerUid, overrides = {}) {
  const ts = pastDate();
  return {
    ownerUid,
    ownerName: "Host Alice",
    ownerDigitalId: "RM-100001",
    title: "Royal Sapphire Lounge",
    officialBoard: false,
    publicRoom: true,
    liveActive: true,
    activeHostOrAdminUids: [ownerUid],
    adminUids: [],
    roomLevel: 10,
    roomExp: 5000,
    seatCount: 10,
    coupleModeEnabled: false,
    themeId: "royal_palace",
    passwordPin: "",
    youtubeTitle: "Midnight Jazz",
    youtubeUrl: "https://www.youtube.com/watch?v=jfKfPfyJRdk",
    musicPlaying: false,
    rocketPoolCoins: 0,
    rocketTier: 0,
    rocketActiveUntilMs: 0,
    rocketLauncherName: "",
    rocketCaughtUids: [],
    seats: [],
    micQueueUids: [],
    listenerCount: 1,
    createdAt: ts,
    updatedAt: ts,
    ...overrides,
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

test("Unauthenticated user cannot read or write any RUMIVO collection", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).get());
  await assertFails(unauthDb.collection("rooms").where("publicRoom", "==", true).get());
  await assertFails(unauthDb.collection("moments").where("publicPost", "==", true).get());
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).set(makeUserPayload(ALICE_UID)));
});

test("User account creation, self-update, role-escalation block, and PII isolation", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();

  // Valid create succeeds
  await assertSucceeds(aliceDb.collection("users").doc(ALICE_UID).set(makeUserPayload(ALICE_UID)));

  // Role escalation on create fails
  await assertFails(
    bobDb.collection("users").doc(BOB_UID).set({ ...makeUserPayload(BOB_UID, "RM-200002"), role: "SUPER_ADMIN" })
  );

  // Cross-user read & write fails
  await assertFails(bobDb.collection("users").doc(ALICE_UID).get());
  await assertFails(bobDb.collection("users").doc(ALICE_UID).update({ coins: 999999999, updatedAt: pastDate(1000) }));

  // Owner cannot self-escalate role or unban
  await assertFails(aliceDb.collection("users").doc(ALICE_UID).update({ role: "SUPER_ADMIN", updatedAt: pastDate(1000) }));

  // Owner partial update succeeds
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).update({
      accountLanguage: "Bengali",
      firstEntryCompleted: true,
      updatedAt: pastDate(1000),
    })
  );

  // PII subcollection strictly owner-only
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("private").doc("account").set({
      userId: ALICE_UID,
      email: "alice@example.com",
      phoneNumber: "+919876543210",
      loginProvider: "GOOGLE",
      updatedAt: pastDate(1000),
    })
  );
  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("private").doc("account").get());
});

test("Voice rooms enforce Public/Unpublic visibility and Room Admin cap (5 vs 10 at Lv 120+)", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();

  // Alice creates a public room
  await assertSucceeds(aliceDb.collection("rooms").doc("room_alice").set(makeRoomPayload(ALICE_UID)));

  // Unfiltered room list fails; scoped publicRoom query succeeds
  await assertFails(bobDb.collection("rooms").get());
  await assertSucceeds(bobDb.collection("rooms").where("publicRoom", "==", true).get());

  // Room Level < 120 rejects > 5 admins
  await assertFails(
    aliceDb.collection("rooms").doc("room_alice").update({
      adminUids: ["a1", "a2", "a3", "a4", "a5", "a6"],
      updatedAt: pastDate(1000),
    })
  );

  // Room Level 120+ allows up to 10 admins
  await assertSucceeds(
    aliceDb.collection("rooms").doc("room_alice").update({
      roomLevel: 120,
      adminUids: ["a1", "a2", "a3", "a4", "a5", "a6"],
      updatedAt: pastDate(1000),
    })
  );

  // Alice switches room to Unpublic -> Bob cannot read it
  await assertSucceeds(
    aliceDb.collection("rooms").doc("room_alice").update({
      publicRoom: false,
      updatedAt: pastDate(1000),
    })
  );
  await assertFails(bobDb.collection("rooms").doc("room_alice").get());
  // Owner can still query own rooms
  await assertSucceeds(aliceDb.collection("rooms").where("ownerUid", "==", ALICE_UID).get());
});

test("CP proposal terminal state locking, Inbox scoping, and Mega Gift broadcasts", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const ts = pastDate();

  // Create CP proposal
  await assertSucceeds(
    aliceDb.collection("cpProposals").doc("cp_1").set({
      senderUid: ALICE_UID,
      senderName: "Alice",
      senderDigitalId: "RM-100001",
      receiverUid: BOB_UID,
      receiverName: "Bob",
      receiverDigitalId: "RM-200002",
      participantUids: [ALICE_UID, BOB_UID],
      ringName: "Royal Promise Ring",
      ringCostCoins: 500000,
      status: "PENDING",
      expiresAtMs: Date.now() + 86400000,
      createdAt: ts,
      updatedAt: ts,
    })
  );

  // Bob accepts proposal
  await assertSucceeds(
    bobDb.collection("cpProposals").doc("cp_1").update({
      status: "ACCEPTED",
      updatedAt: pastDate(1000),
    })
  );

  // Terminal state lock prevents reverting ACCEPTED to REFUNDED
  await assertFails(
    aliceDb.collection("cpProposals").doc("cp_1").update({
      status: "REFUNDED",
      updatedAt: pastDate(500),
    })
  );

  // Mega gift broadcast requires >= 5,000,000 coins
  await assertFails(
    aliceDb.collection("globalBroadcasts").doc("b_small").set({
      senderUid: ALICE_UID,
      senderName: "Alice",
      receiverName: "Bob",
      giftName: "Rose",
      giftCoins: 50,
      roomTitle: "Official Board",
      activeBroadcast: true,
      createdAt: pastDate(1000),
    })
  );
  await assertSucceeds(
    aliceDb.collection("globalBroadcasts").doc("b_mega").set({
      senderUid: ALICE_UID,
      senderName: "Alice",
      receiverName: "Bob",
      giftName: "Royal Palace",
      giftCoins: 50000000,
      roomTitle: "RUMIVO Official Board",
      activeBroadcast: true,
      createdAt: pastDate(1000),
    })
  );
  await assertSucceeds(bobDb.collection("globalBroadcasts").where("activeBroadcast", "==", true).get());
});

test("Bootstrapped Super Admin verified email access vs spoofed unverified email rejection", async () => {
  const realAdminDb = testEnv
    .authenticatedContext(ADMIN_UID, { email: ADMIN_EMAIL, email_verified: true })
    .firestore();
  const spoofAdminDb = testEnv
    .authenticatedContext("spoof_uid", { email: ADMIN_EMAIL, email_verified: false })
    .firestore();
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();

  await assertSucceeds(aliceDb.collection("users").doc(ALICE_UID).set(makeUserPayload(ALICE_UID)));

  // Spoofed unverified email cannot read Alice or treasury
  await assertFails(spoofAdminDb.collection("users").doc(ALICE_UID).get());
  await assertFails(spoofAdminDb.collection("platformLedger").doc("treasury").get());

  // Verified Owner Admin can read/update any user and manage treasury
  await assertSucceeds(realAdminDb.collection("users").doc(ALICE_UID).get());
  await assertSucceeds(
    realAdminDb.collection("platformLedger").doc("treasury").set({
      totalInrRevenue: 180,
      companyRocketVaultCoins: 3750000,
      totalRechargesCount: 1,
      updatedAt: pastDate(1000),
    })
  );
  await assertFails(aliceDb.collection("platformLedger").doc("treasury").get());
});
