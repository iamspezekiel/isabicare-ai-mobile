const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const ALICE_UID = "alice_123";
const BOB_UID = "bob_456";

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

test("Unauthenticated user: denied across all IsabiCare collections", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  const now = new Date(Date.now() - 1000);

  await assertFails(unauthDb.collection("users").doc(ALICE_UID).get());
  await assertFails(unauthDb.collection("activities").doc(ALICE_UID).get());
  await assertFails(unauthDb.collection("wallets").doc(ALICE_UID).get());
  await assertFails(unauthDb.collection("wallet_transactions").get());
  await assertFails(
    unauthDb.collection("facility_submissions").doc("sub_1").set({
      userId: ALICE_UID,
      name: "Test Clinic",
      address: "10 Broad Street, Lagos",
      facilityType: "Clinic",
      services: "General Care",
      openingHours: "24/7",
      submitterName: "Alice",
      submitterEmail: "alice@example.com",
      status: "pending",
      createdAt: now,
      updatedAt: now,
    })
  );
});

test("UserProfile: owner create & partial update succeed; cross-user & ghost fields fail", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const created = new Date(Date.now() - 10000);

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).set({
      userId: ALICE_UID,
      fullName: "Adaeze Okafor",
      email: "adaeze@example.com",
      bloodType: "O+",
      shareLocationInSos: true,
      subscriptionTier: "free",
      createdAt: created,
      updatedAt: created,
    })
  );

  // Partial update preserves immutable userId & createdAt and supports all Medical ID fields
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).update({
      phone: "+2348012345678",
      height: "172 cm",
      weight: "68 kg",
      genotype: "AA",
      organDonor: "Yes",
      allergies: "Penicillin",
      medicalConditions: "Asthma",
      currentMedications: "Salbutamol inhaler",
      primaryDoctorContact: "Dr. Bello - +2348023456789",
      insuranceProvider: "Hygeia HMO",
      policyNumber: "HYG-904821",
      additionalMedicalNotes: "Carry rescue inhaler",
      primaryHospitalName: "Lagoon Hospital Ikoyi",
      primaryHospitalNumber: "+23414484500",
      otherMedicalInfo: "Genotype: AA",
      emergencyContactName: "Chidi Okafor",
      emergencyContactPhone: "+2348098765432",
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Reject removed family subscriptionTier
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      subscriptionTier: "family",
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Cross-user read/write denied
  await assertFails(bobDb.collection("users").doc(ALICE_UID).get());
  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).update({
      fullName: "Hijacked",
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Reject ghost field & immutable createdAt overwrite
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      createdAt: new Date(Date.now() - 500),
      updatedAt: new Date(Date.now() - 500),
    })
  );
  await assertFails(
    aliceDb.collection("users").doc("another_doc").set({
      userId: ALICE_UID,
      fullName: "Adaeze",
      email: "a@b.com",
      isAdmin: true,
      createdAt: created,
      updatedAt: created,
    })
  );
});

test("Activities & Daily subcollection: owner sync succeeds; cross-user fails", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const created = new Date(Date.now() - 10000);

  await assertSucceeds(
    aliceDb.collection("activities").doc(ALICE_UID).set({
      userId: ALICE_UID,
      totalRunningMiles: 2.5,
      totalWalkingMiles: 1.2,
      totalCyclingMiles: 0.0,
      totalSleepMinutes: 420,
      activeType: "NONE",
      activeStartedAtMs: 0,
      activeDistanceMiles: 0.0,
      createdAt: created,
      updatedAt: created,
    })
  );

  await assertSucceeds(
    aliceDb
      .collection("activities")
      .doc(ALICE_UID)
      .collection("daily")
      .doc("2026-12-03")
      .set({
        userId: ALICE_UID,
        dateKey: "2026-12-03",
        runningMiles: 2.5,
        walkingMiles: 1.2,
        cyclingMiles: 0.0,
        sleepMinutes: 420,
        createdAt: created,
        updatedAt: created,
      })
  );

  await assertSucceeds(
    aliceDb.collection("activities").doc(ALICE_UID).collection("daily").get()
  );

  await assertFails(
    bobDb.collection("activities").doc(ALICE_UID).collection("daily").get()
  );
});

test("ActivitySessions subcollection: unconfirmed auto-capture, confirm/reclassify, route clear, delete succeed; cross-user & invalid payloads fail", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const created = new Date(Date.now() - 15000);
  const startedAtMs = Date.now() - 1800000;
  const endedAtMs = Date.now() - 60000;

  const sessionRef = aliceDb
    .collection("activities")
    .doc(ALICE_UID)
    .collection("sessions")
    .doc("sess_auto_1");

  // Mirror Kotlin ActivityRepository create payload for an auto-detected unconfirmed session
  await assertSucceeds(
    sessionRef.set({
      userId: ALICE_UID,
      activityType: "WALKING",
      detectedType: "WALKING",
      confirmationStatus: "UNCONFIRMED",
      startedAtMs,
      endedAtMs,
      activeDurationSeconds: 1740,
      pausedDurationSeconds: 0,
      distanceMiles: 1.42,
      stepCount: 2850,
      averageSpeedKmh: 4.7,
      autoDetected: true,
      confidenceScore: 0.86,
      signalSummary: "Cadence 104 spm • GPS displacement 42m",
      routePointsJson: "[{\"lat\":4.9517,\"lng\":8.3220}]",
      createdAt: created,
      updatedAt: created,
    })
  );

  // Owner can list all sessions
  await assertSucceeds(
    aliceDb.collection("activities").doc(ALICE_UID).collection("sessions").get()
  );

  // Owner confirms & reclassifies to RUNNING, or strips GPS route for privacy
  await assertSucceeds(
    sessionRef.update({
      activityType: "RUNNING",
      confirmationStatus: "CONFIRMED",
      routePointsJson: "[]",
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Reject tampering with immutable startedAtMs or invalid confirmationStatus
  await assertFails(
    sessionRef.update({
      startedAtMs: startedAtMs - 1000,
      updatedAt: new Date(Date.now() - 500),
    })
  );
  await assertFails(
    sessionRef.update({
      confirmationStatus: "AUTO_APPROVED",
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Cross-user read/update/delete strictly denied
  await assertFails(
    bobDb.collection("activities").doc(ALICE_UID).collection("sessions").get()
  );
  await assertFails(
    bobDb
      .collection("activities")
      .doc(ALICE_UID)
      .collection("sessions")
      .doc("sess_auto_1")
      .update({
        confirmationStatus: "DISMISSED",
        updatedAt: new Date(Date.now() - 200),
      })
  );
  await assertFails(
    bobDb
      .collection("activities")
      .doc(ALICE_UID)
      .collection("sessions")
      .doc("sess_auto_1")
      .delete()
  );

  // Owner can discard/delete session
  await assertSucceeds(sessionRef.delete());
});

test("Wallets & WalletTransactions: scoped queries succeed; unfiltered list & terminal tampering fail", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const created = new Date(Date.now() - 10000);

  await assertSucceeds(
    aliceDb.collection("wallets").doc(ALICE_UID).set({
      userId: ALICE_UID,
      ngnBalanceKobo: 500000,
      totalInKobo: 500000,
      totalOutKobo: 0,
      pinConfigured: true,
      pinHash: "abc123hash",
      virtualAccountBank: "Wema Bank",
      virtualAccountNumber: "0123456789",
      virtualAccountName: "IsabiCare - Adaeze Okafor",
      handle: "@adaeze",
      createdAt: created,
      updatedAt: created,
    })
  );

  await assertSucceeds(
    aliceDb.collection("wallet_transactions").doc("tx_1").set({
      userId: ALICE_UID,
      txType: "deposit",
      currency: "NGN",
      amountMinor: 500000,
      displayAmount: 5000.0,
      description: "Wallet Deposit via Transfer",
      counterparty: "Wema Bank",
      reference: "ISABI-1001",
      status: "completed",
      createdAt: created,
      updatedAt: created,
    })
  );

  // Scoped query matches Kotlin repository
  await assertSucceeds(
    aliceDb.collection("wallet_transactions").where("userId", "==", ALICE_UID).get()
  );

  // Unfiltered query must fail
  await assertFails(aliceDb.collection("wallet_transactions").get());

  // Terminal status locking: cannot modify completed transaction
  await assertFails(
    aliceDb.collection("wallet_transactions").doc("tx_1").update({
      status: "refunded",
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Funded wallet cannot be deleted directly
  await assertFails(aliceDb.collection("wallets").doc(ALICE_UID).delete());

  // Zero-balance wallet can be deleted by owner during account deletion
  await assertSucceeds(
    aliceDb.collection("wallets").doc(ALICE_UID).update({
      ngnBalanceKobo: 0,
      updatedAt: new Date(Date.now() - 500),
    })
  );
  await assertSucceeds(aliceDb.collection("wallets").doc(ALICE_UID).delete());

  // Cross-user wallet access denied
  await assertFails(bobDb.collection("wallets").doc(ALICE_UID).get());
  await assertFails(bobDb.collection("wallet_transactions").doc("tx_1").get());
});

test("LoginActivity: owner create, list, delete succeed; update & cross-user fail", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const now = new Date(Date.now() - 1000);

  const entryRef = aliceDb
    .collection("users")
    .doc(ALICE_UID)
    .collection("login_activity")
    .doc("session_1");

  await assertSucceeds(
    entryRef.set({
      userId: ALICE_UID,
      deviceName: "Google Pixel 9",
      osVersion: "Android 15",
      appVersion: "1.0 (1)",
      signInMethod: "Google Sign-In",
      createdAt: now,
    })
  );

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("login_activity").get()
  );

  // Immutable once written
  await assertFails(
    entryRef.update({
      deviceName: "Tampered Device",
    })
  );

  // Cross-user read/write/delete denied
  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).collection("login_activity").get()
  );
  await assertFails(
    bobDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("login_activity")
      .doc("session_1")
      .delete()
  );

  // Owner can clear/delete login activity
  await assertSucceeds(entryRef.delete());
});

test("FacilitySubmissions: valid create succeeds; invalid status or future timestamp fails", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const now = new Date(Date.now() - 1000);

  await assertSucceeds(
    aliceDb.collection("facility_submissions").doc("sub_1").set({
      userId: ALICE_UID,
      name: "Reddington Hospital",
      address: "12 Idowu Martins St, Victoria Island, Lagos",
      facilityType: "Hospital",
      services: "Emergency, Cardiology, Maternity",
      phone: "+23412715341",
      openingHours: "24/7",
      submitterName: "Adaeze",
      submitterEmail: "adaeze@example.com",
      status: "pending",
      createdAt: now,
      updatedAt: now,
    })
  );

  // Reject future timestamp
  await assertFails(
    aliceDb.collection("facility_submissions").doc("sub_2").set({
      userId: ALICE_UID,
      name: "Future Clinic",
      address: "10 Broad Street, Lagos Island",
      facilityType: "Clinic",
      services: "Primary Care",
      openingHours: "24/7",
      submitterName: "Adaeze",
      submitterEmail: "adaeze@example.com",
      status: "pending",
      createdAt: new Date(Date.now() + 60000),
      updatedAt: new Date(Date.now() + 60000),
    })
  );
});

test("WalletHandles & P2pTransfers: exact lookup, sender create, recipient claim succeed; list & tampering fail", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const charlieDb = testEnv.authenticatedContext("charlie_789").firestore();
  const created = new Date(Date.now() - 10000);

  // Bob registers his wallet handle
  await assertSucceeds(
    bobDb.collection("wallet_handles").doc("handle_bob").set({
      userId: BOB_UID,
      handle: "@bob",
      displayName: "Bob Ade",
      createdAt: created,
      updatedAt: created,
    })
  );

  // Alice can exact-get Bob's handle, but cannot list all handles or overwrite Bob's handle
  await assertSucceeds(aliceDb.collection("wallet_handles").doc("handle_bob").get());
  await assertFails(aliceDb.collection("wallet_handles").get());
  await assertFails(
    aliceDb.collection("wallet_handles").doc("handle_bob").update({
      displayName: "Hijacked",
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Alice sends a pending P2P transfer to Bob
  await assertSucceeds(
    aliceDb.collection("p2p_transfers").doc("p2p_1").set({
      senderUid: ALICE_UID,
      recipientUid: BOB_UID,
      senderHandle: "@adaeze",
      recipientHandle: "@bob",
      amountKobo: 250000,
      note: "Clinic transport",
      reference: "P2P-1001",
      status: "pending",
      createdAt: created,
      updatedAt: created,
    })
  );

  // Reject self-transfer
  await assertFails(
    aliceDb.collection("p2p_transfers").doc("p2p_self").set({
      senderUid: ALICE_UID,
      recipientUid: ALICE_UID,
      senderHandle: "@adaeze",
      recipientHandle: "@adaeze",
      amountKobo: 250000,
      reference: "P2P-SELF",
      status: "pending",
      createdAt: created,
      updatedAt: created,
    })
  );

  // Third party cannot read or claim
  await assertFails(charlieDb.collection("p2p_transfers").doc("p2p_1").get());
  await assertFails(
    charlieDb.collection("p2p_transfers").doc("p2p_1").update({
      status: "claimed",
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Bob can query his pending incoming transfers and claim them
  await assertSucceeds(
    bobDb
      .collection("p2p_transfers")
      .where("recipientUid", "==", BOB_UID)
      .where("status", "==", "pending")
      .get()
  );
  await assertSucceeds(
    bobDb.collection("p2p_transfers").doc("p2p_1").update({
      status: "claimed",
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Cannot re-claim or tamper with claimed transfer
  await assertFails(
    aliceDb.collection("p2p_transfers").doc("p2p_1").update({
      status: "cancelled",
      updatedAt: new Date(Date.now() - 200),
    })
  );
});

