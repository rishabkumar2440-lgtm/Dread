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
const AGENT_UID = "agent_uid_003";
const SUPER_ADMIN_UID = "super_admin_uid";
const SUPER_ADMIN_EMAIL = "bhagatdarshan234@gmail.com";

const [emulatorHost, emulatorPortStr] = (process.env.FIRESTORE_EMULATOR_HOST || "127.0.0.1:8085").split(":");
const emulatorPort = parseInt(emulatorPortStr, 10);

function superAdminDb() {
  return testEnv
    .authenticatedContext(SUPER_ADMIN_UID, {
      email: SUPER_ADMIN_EMAIL,
      email_verified: true,
    })
    .firestore();
}

function spoofedAdminDb() {
  return testEnv
    .authenticatedContext("spoof_uid", {
      email: SUPER_ADMIN_EMAIL,
      email_verified: false,
    })
    .firestore();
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

test("Unauthenticated users are denied across all collections", async () => {
  const unauth = testEnv.unauthenticatedContext().firestore();
  await assertFails(unauth.collection("tournaments").get());
  await assertFails(unauth.collection("users").doc(ALICE_UID).get());
  await assertFails(unauth.collection("wallets").doc(ALICE_UID).get());
  await assertFails(unauth.collection("tickets").get());
});

test("Spoofed unverified admin email is rejected", async () => {
  const spoof = spoofedAdminDb();
  const now = new Date(Date.now() - 2000);
  await assertFails(
    spoof.collection("announcements").doc("ann_1").set({
      title: "Fake Admin",
      body: "Trying to bypass email_verified check",
      category: "tournament",
      pinned: true,
      createdBy: "spoof_uid",
      createdAt: now,
    })
  );
});

test("Player profile creation, update, and PII isolation", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const now = new Date(Date.now() - 2000);

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).set({
      userId: ALICE_UID,
      displayName: "Alice",
      ign: "DreadAlice",
      ffUid: "1234567890",
      gameVersion: "Free Fire MAX",
      accountStatus: "active",
      matchesPlayed: 0,
      totalWins: 0,
      totalKills: 0,
      createdAt: now,
      updatedAt: now,
    })
  );

  // Reject ghost field / self-suspension / stat manipulation
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      totalWins: 99,
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Allowed profile update
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).update({
      ign: "DreadQueen",
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // PII info isolated to owner
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("private").doc("info").set({
      userId: ALICE_UID,
      email: "alice@example.com",
      alertsEnabled: true,
      createdAt: now,
      updatedAt: now,
    })
  );
  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("private").doc("info").get());
});

test("Wallet isolation and zero-client-credit invariant", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const adminDb = superAdminDb();
  const now = new Date(Date.now() - 2000);

  // Player can initialize own zero wallet
  await assertSucceeds(
    aliceDb.collection("wallets").doc(ALICE_UID).set({
      userId: ALICE_UID,
      balanceInr: 0,
      totalWinningsInr: 0,
      totalDepositedInr: 0,
      updatedAt: now,
    })
  );

  // Player CANNOT credit own wallet or write transaction
  await assertFails(
    aliceDb.collection("wallets").doc(ALICE_UID).update({
      balanceInr: 5000,
      updatedAt: new Date(Date.now() - 500),
    })
  );
  await assertFails(
    aliceDb.collection("wallets").doc(ALICE_UID).collection("transactions").doc("tx_1").set({
      userId: ALICE_UID,
      txType: "prize",
      amountInr: 500,
      direction: "credit",
      title: "Fake prize",
      status: "completed",
      createdAt: now,
    })
  );

  // Cross-user read denied
  await assertFails(bobDb.collection("wallets").doc(ALICE_UID).get());

  // Super Admin can credit prize and record transaction
  await assertSucceeds(
    adminDb.collection("wallets").doc(ALICE_UID).update({
      balanceInr: 500,
      totalWinningsInr: 500,
      updatedAt: new Date(Date.now() - 500),
    })
  );
  await assertSucceeds(
    adminDb.collection("wallets").doc(ALICE_UID).collection("transactions").doc("tx_1").set({
      userId: ALICE_UID,
      txType: "prize",
      amountInr: 500,
      direction: "credit",
      title: "Dread Cup #1 Winner",
      status: "completed",
      createdAt: now,
    })
  );
});

test("Tournament registration atomicity and timed Room ID/Password gating", async () => {
  const adminDb = superAdminDb();
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const now = new Date(Date.now() - 5000);
  const futureReveal = new Date(Date.now() + 600000);
  const pastReveal = new Date(Date.now() - 1000);

  await assertSucceeds(
    adminDb.collection("tournaments").doc("tour_1").set({
      title: "Bermuda Clash Cup",
      mode: "solo",
      gameTitle: "Free Fire MAX",
      mapName: "Bermuda",
      entryFeeInr: 0,
      prizePoolInr: 1000,
      perKillInr: 10,
      matchTimeMillis: Date.now() + 3600000,
      roomRevealAtMillis: Date.now() - 1000,
      maxSlots: 48,
      filledSlots: 0,
      status: "upcoming",
      rules: "No emulators, no teaming, fair play strictly enforced.",
      createdBy: SUPER_ADMIN_UID,
      createdAt: now,
      updatedAt: now,
    })
  );

  // Publish future-gated room credentials
  await assertSucceeds(
    adminDb.collection("tournaments").doc("tour_1").collection("room").doc("credentials").set({
      tournamentId: "tour_1",
      roomId: "88442211",
      roomPassword: "DREAD",
      revealAt: futureReveal,
      updatedBy: SUPER_ADMIN_UID,
      updatedAt: now,
    })
  );

  // Unregistered Bob cannot read room even if revealAt were past
  await assertFails(
    bobDb.collection("tournaments").doc("tour_1").collection("room").doc("credentials").get()
  );

  // Alice registers atomically with batch
  const batch = aliceDb.batch();
  batch.set(aliceDb.collection("registrations").doc(`tour_1_${ALICE_UID}`), {
    userId: ALICE_UID,
    tournamentId: "tour_1",
    tournamentTitle: "Bermuda Clash Cup",
    mode: "solo",
    ign: "DreadAlice",
    ffUid: "1234567890",
    entryFeeInr: 0,
    paymentState: "free",
    regStatus: "confirmed",
    matchTimeMillis: Date.now() + 3600000,
    createdAt: now,
    updatedAt: now,
  });
  batch.update(aliceDb.collection("tournaments").doc("tour_1"), {
    filledSlots: 1,
    updatedAt: new Date(Date.now() - 1000),
  });
  await assertSucceeds(batch.commit());

  // Registered Alice still cannot read before revealAt
  await assertFails(
    aliceDb.collection("tournaments").doc("tour_1").collection("room").doc("credentials").get()
  );

  // Admin updates revealAt to past -> registered Alice succeeds, unregistered Bob still fails
  await assertSucceeds(
    adminDb.collection("tournaments").doc("tour_1").collection("room").doc("credentials").update({
      revealAt: pastReveal,
      updatedBy: SUPER_ADMIN_UID,
      updatedAt: new Date(Date.now() - 500),
    })
  );
  await assertSucceeds(
    aliceDb.collection("tournaments").doc("tour_1").collection("room").doc("credentials").get()
  );
  await assertFails(
    bobDb.collection("tournaments").doc("tour_1").collection("room").doc("credentials").get()
  );
});

test("Support ticket isolation, chat messages, and agent assignment", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const agentDb = testEnv.authenticatedContext(AGENT_UID).firestore();
  const adminDb = superAdminDb();
  const now = new Date(Date.now() - 3000);

  // Super Admin registers agent role
  await assertSucceeds(
    adminDb.collection("admins").doc(AGENT_UID).set({
      userId: AGENT_UID,
      email: "agent@dreadempire.gg",
      displayName: "Agent Nova",
      role: "support_agent",
      createdAt: now,
      updatedAt: now,
    })
  );

  // Alice creates a support ticket
  await assertSucceeds(
    aliceDb.collection("tickets").doc("tkt_1").set({
      ticketCode: "DE-SUP-101",
      userId: ALICE_UID,
      playerIgn: "DreadAlice",
      category: "missing_prize",
      priority: "urgent",
      status: "open",
      subject: "Prize pending from Sunday Clash",
      description: "Won #1 place in Sunday Clash Squad but wallet not updated yet.",
      lastMessagePreview: "Won #1 place in Sunday Clash Squad",
      unreadForPlayer: 0,
      unreadForStaff: 1,
      createdAt: now,
      updatedAt: now,
    })
  );

  // Alice queries her own tickets (filtered); Bob cannot read or list Alice's tickets
  await assertSucceeds(aliceDb.collection("tickets").where("userId", "==", ALICE_UID).get());
  await assertFails(bobDb.collection("tickets").doc("tkt_1").get());
  await assertFails(bobDb.collection("tickets").get());

  // Alice sends chat message
  await assertSucceeds(
    aliceDb.collection("tickets").doc("tkt_1").collection("messages").doc("msg_1").set({
      ticketId: "tkt_1",
      ticketOwnerUid: ALICE_UID,
      senderUid: ALICE_UID,
      senderName: "DreadAlice",
      senderRole: "player",
      body: "Here is my match ID 4491.",
      createdAt: now,
    })
  );
  await assertSucceeds(
    aliceDb
      .collection("tickets")
      .doc("tkt_1")
      .collection("messages")
      .where("ticketOwnerUid", "==", ALICE_UID)
      .get()
  );

  // Bob cannot post to Alice's ticket
  await assertFails(
    bobDb.collection("tickets").doc("tkt_1").collection("messages").doc("msg_2").set({
      ticketId: "tkt_1",
      ticketOwnerUid: ALICE_UID,
      senderUid: BOB_UID,
      senderName: "Bob",
      senderRole: "player",
      body: "Hijack",
      createdAt: now,
    })
  );

  // Super Admin assigns ticket to Agent Nova and Agent Nova replies
  await assertSucceeds(
    adminDb.collection("tickets").doc("tkt_1").update({
      assignedAgentUid: AGENT_UID,
      assignedAgentName: "Agent Nova",
      status: "in_progress",
      updatedAt: new Date(Date.now() - 500),
    })
  );
  await assertSucceeds(
    agentDb.collection("tickets").where("assignedAgentUid", "==", AGENT_UID).get()
  );
  await assertSucceeds(
    agentDb.collection("tickets").doc("tkt_1").collection("messages").doc("msg_3").set({
      ticketId: "tkt_1",
      ticketOwnerUid: ALICE_UID,
      senderUid: AGENT_UID,
      senderName: "Agent Nova",
      senderRole: "support",
      body: "Checking your match logs right now!",
      createdAt: new Date(Date.now() - 400),
    })
  );
});
