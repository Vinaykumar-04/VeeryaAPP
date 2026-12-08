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

function validProfile(uid, overrides = {}) {
  const now = new Date(Date.now() - 2000);
  return {
    uid,
    displayName: "Nikhil",
    email: "nikhil@example.com",
    primaryGoal: "Discipline",
    dailyStepTarget: 10000,
    tutorialCompleted: false,
    theme: "dark",
    createdAt: now,
    updatedAt: now,
    ...overrides,
  };
}

function validDailyStep(dateKey = "2026-12-06", overrides = {}) {
  const now = new Date(Date.now() - 2000);
  return {
    date: dateKey,
    steps: 4520,
    target: 10000,
    source: "sensor",
    createdAt: now,
    updatedAt: now,
    ...overrides,
  };
}

test("Unauthenticated user cannot read or write user profiles or daily steps", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).get());
  await assertFails(unauthDb.collection("users").get());
  await assertFails(
    unauthDb.collection("users").doc(ALICE_UID).set(validProfile(ALICE_UID))
  );
  await assertFails(
    unauthDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("daily_steps")
      .doc("2026-12-06")
      .set(validDailyStep("2026-12-06"))
  );
});

test("Authenticated owner can create, read, partially update, and delete own profile", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const profileRef = aliceDb.collection("users").doc(ALICE_UID);

  // Create without optional email also succeeds
  const withoutEmail = validProfile(ALICE_UID);
  delete withoutEmail.email;
  await assertSucceeds(profileRef.set(withoutEmail));
  await assertSucceeds(profileRef.get());

  // Partial update mutable fields only
  await assertSucceeds(
    profileRef.update({
      displayName: "Nikhil V",
      primaryGoal: "Cut",
      dailyStepTarget: 12000,
      tutorialCompleted: true,
      theme: "light",
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Listing /users collection is always denied (PII isolation)
  await assertFails(aliceDb.collection("users").get());

  await assertSucceeds(profileRef.delete());
});

test("Profile rejects shadow fields, @DocumentId id key, immutable edits, future timestamps, and invalid values", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const profileRef = aliceDb.collection("users").doc(ALICE_UID);

  // Reject ghost/admin field on create
  await assertFails(
    profileRef.set(validProfile(ALICE_UID, { isAdmin: true }))
  );

  // Reject @DocumentId 'id' key inside payload
  await assertFails(
    profileRef.set(validProfile(ALICE_UID, { id: ALICE_UID }))
  );

  // Reject spoofed uid
  await assertFails(
    profileRef.set(validProfile(BOB_UID))
  );

  // Reject future timestamp
  await assertFails(
    profileRef.set(
      validProfile(ALICE_UID, { createdAt: new Date(Date.now() + 60000) })
    )
  );

  // Reject invalid primaryGoal enum
  await assertFails(
    profileRef.set(validProfile(ALICE_UID, { primaryGoal: "Superhuman" }))
  );

  // Seed valid profile then test invalid updates
  await assertSucceeds(profileRef.set(validProfile(ALICE_UID)));

  // Reject immutable createdAt modification
  await assertFails(
    profileRef.update({
      createdAt: new Date(Date.now() - 500),
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Reject out-of-bounds dailyStepTarget
  await assertFails(
    profileRef.update({
      dailyStepTarget: 200,
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Reject ghost key on update
  await assertFails(
    profileRef.update({
      role: "admin",
      updatedAt: new Date(Date.now() - 500),
    })
  );
});

test("Cross-user access to profiles and daily steps is denied", async () => {
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    const db = ctx.firestore();
    await db.collection("users").doc(BOB_UID).set(validProfile(BOB_UID));
    await db
      .collection("users")
      .doc(BOB_UID)
      .collection("daily_steps")
      .doc("2026-12-06")
      .set(validDailyStep("2026-12-06"));
  });

  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  await assertFails(aliceDb.collection("users").doc(BOB_UID).get());
  await assertFails(
    aliceDb.collection("users").doc(BOB_UID).update({
      displayName: "Hijacked",
      updatedAt: new Date(Date.now() - 500),
    })
  );
  await assertFails(
    aliceDb.collection("users").doc(BOB_UID).collection("daily_steps").get()
  );
  await assertFails(
    aliceDb
      .collection("users")
      .doc(BOB_UID)
      .collection("daily_steps")
      .doc("2026-12-06")
      .get()
  );
});

test("Authenticated owner can create, update, list, and delete own daily_steps records", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const stepsCol = aliceDb
    .collection("users")
    .doc(ALICE_UID)
    .collection("daily_steps");
  const todayRef = stepsCol.doc("2026-12-06");

  // Empty subcollection list query succeeds (mirrors Kotlin observeDailySteps)
  await assertSucceeds(stepsCol.get());

  // Create valid sensor record
  await assertSucceeds(todayRef.set(validDailyStep("2026-12-06")));

  // Partial update from sensor or manual
  await assertSucceeds(
    todayRef.update({
      steps: 8250,
      target: 10000,
      source: "sensor",
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // List query succeeds
  await assertSucceeds(stepsCol.get());

  // Reject mismatched date key vs field
  await assertFails(
    stepsCol.doc("2026-12-07").set(validDailyStep("2026-12-06"))
  );

  // Reject invalid dateKey format
  await assertFails(
    stepsCol.doc("not-a-date").set(validDailyStep("not-a-date"))
  );

  // Reject invalid source enum
  await assertFails(
    todayRef.update({
      source: "spoofed",
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Reject negative steps
  await assertFails(
    todayRef.update({
      steps: -10,
      updatedAt: new Date(Date.now() - 500),
    })
  );

  await assertSucceeds(todayRef.delete());
});

test("Client cannot create or modify server-managed Pro entitlement fields, but Pro users can update their profile", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const profileRef = aliceDb.collection("users").doc(ALICE_UID);
  const now = new Date(Date.now() - 1000);
  const expires = new Date(Date.now() + 30 * 24 * 60 * 60 * 1000);

  // Client create with any Pro field must fail
  await assertFails(
    profileRef.set(validProfile(ALICE_UID, { proActive: true }))
  );
  await assertFails(
    profileRef.set(validProfile(ALICE_UID, { proTier: "lifetime" }))
  );
  await assertFails(
    profileRef.set(validProfile(ALICE_UID, { proProductId: "razorpay_annual" }))
  );
  await assertFails(
    profileRef.set(validProfile(ALICE_UID, { proActivatedAt: now }))
  );
  await assertFails(
    profileRef.set(validProfile(ALICE_UID, { proExpiresAt: expires }))
  );

  // Valid baseline profile create succeeds
  await assertSucceeds(profileRef.set(validProfile(ALICE_UID)));

  // Client update attempting to touch any of the 5 Pro fields must fail
  await assertFails(
    profileRef.update({ proActive: true, updatedAt: now })
  );
  await assertFails(
    profileRef.update({ proTier: "annual", updatedAt: now })
  );
  await assertFails(
    profileRef.update({ proProductId: "razorpay_annual", updatedAt: now })
  );
  await assertFails(
    profileRef.update({ proActivatedAt: now, updatedAt: now })
  );
  await assertFails(
    profileRef.update({ proExpiresAt: expires, updatedAt: now })
  );

  // Simulate Admin SDK / Cloud Function granting annual Pro entitlement
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    await ctx.firestore().collection("users").doc(ALICE_UID).set(
      {
        proActive: true,
        proTier: "annual",
        proProductId: "razorpay_annual",
        proActivatedAt: now,
        proExpiresAt: expires,
        updatedAt: now,
      },
      { merge: true }
    );
  });

  // Owner can still read and update their normal profile fields after Pro grant
  await assertSucceeds(profileRef.get());
  await assertSucceeds(
    profileRef.update({
      displayName: "Nikhil Pro",
      theme: "light",
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Simulate Admin SDK granting lifetime Pro (proExpiresAt = null)
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    await ctx.firestore().collection("users").doc(ALICE_UID).set(
      {
        proActive: true,
        proTier: "lifetime",
        proProductId: "razorpay_lifetime",
        proActivatedAt: now,
        proExpiresAt: null,
        updatedAt: now,
      },
      { merge: true }
    );
  });

  // Owner can still update normal fields when proExpiresAt is null
  await assertSucceeds(
    profileRef.update({
      primaryGoal: "Bulk",
      updatedAt: new Date(Date.now() - 200),
    })
  );
});

test("Authenticated owner can join Aacharya Early Access waitlist with valid fields only", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const profileRef = aliceDb.collection("users").doc(ALICE_UID);
  const past = new Date(Date.now() - 1000);
  const future = new Date(Date.now() + 60000);

  await assertSucceeds(profileRef.set(validProfile(ALICE_UID)));

  // Valid waitlist join succeeds
  await assertSucceeds(
    profileRef.update({
      aacharyaWaitlist: true,
      aacharyaWaitlistAt: past,
      updatedAt: past,
    })
  );

  // Reject wrong type for aacharyaWaitlist
  await assertFails(
    profileRef.update({
      aacharyaWaitlist: "yes",
      aacharyaWaitlistAt: past,
      updatedAt: past,
    })
  );

  // Reject future aacharyaWaitlistAt timestamp
  await assertFails(
    profileRef.update({
      aacharyaWaitlist: true,
      aacharyaWaitlistAt: future,
      updatedAt: past,
    })
  );

  // Reject cross-user waitlist write
  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).update({
      aacharyaWaitlist: true,
      aacharyaWaitlistAt: past,
      updatedAt: past,
    })
  );

  // Reject piggybacking Pro escalation on waitlist write
  await assertFails(
    profileRef.update({
      aacharyaWaitlist: true,
      aacharyaWaitlistAt: past,
      proActive: true,
      updatedAt: past,
    })
  );
});

test("Client cannot forge trialUsed or proPlan fields, and owner profile updates succeed after Admin SDK trial grant", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const profileRef = aliceDb.collection("users").doc(ALICE_UID);
  const now = new Date(Date.now() - 1000);
  const trialExpires = new Date(Date.now() + 7 * 24 * 60 * 60 * 1000);

  // Client create with trialUsed or proPlan must fail
  await assertFails(
    profileRef.set(validProfile(ALICE_UID, { trialUsed: true }))
  );
  await assertFails(
    profileRef.set(validProfile(ALICE_UID, { proPlan: "trial_7d" }))
  );

  // Valid baseline profile create succeeds
  await assertSucceeds(profileRef.set(validProfile(ALICE_UID)));

  // Client update attempting to touch trialUsed or proPlan must fail
  await assertFails(
    profileRef.update({ trialUsed: false, updatedAt: now })
  );
  await assertFails(
    profileRef.update({ trialUsed: true, updatedAt: now })
  );
  await assertFails(
    profileRef.update({ proPlan: "trial_7d", updatedAt: now })
  );

  // Simulate activateFreeTrial Cloud Function granting 7-day trial
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    await ctx.firestore().collection("users").doc(ALICE_UID).set(
      {
        proActive: true,
        trialUsed: true,
        proPlan: "trial_7d",
        proTier: "trial_7d",
        proProductId: "trial_7d",
        proActivatedAt: now,
        proExpiresAt: trialExpires,
        updatedAt: now,
      },
      { merge: true }
    );
  });

  // Owner can still read and update normal preferences while on 7-day trial
  await assertSucceeds(profileRef.get());
  await assertSucceeds(
    profileRef.update({
      displayName: "Nikhil Trial",
      dailyStepTarget: 11000,
      updatedAt: new Date(Date.now() - 200),
    })
  );

  // Owner still cannot reset trialUsed or extend proExpiresAt
  await assertFails(
    profileRef.update({
      trialUsed: false,
      updatedAt: new Date(Date.now() - 100),
    })
  );
  await assertFails(
    profileRef.update({
      proExpiresAt: new Date(Date.now() + 30 * 24 * 60 * 60 * 1000),
      updatedAt: new Date(Date.now() - 100),
    })
  );
});

test("Anonymous guest user can create profile with isAnonymous boolean while invalid types are rejected", async () => {
  const guestUid = "anon_guest_789";
  const guestDb = testEnv.authenticatedContext(guestUid).firestore();
  const profileRef = guestDb.collection("users").doc(guestUid);

  // Reject non-boolean isAnonymous
  await assertFails(
    profileRef.set(validProfile(guestUid, { isAnonymous: "true" }))
  );

  // Valid anonymous guest profile create succeeds
  const guestDoc = validProfile(guestUid, {
    displayName: "Guest Warrior",
    isAnonymous: true,
  });
  delete guestDoc.email;
  await assertSucceeds(profileRef.set(guestDoc));

  // Upgrading guest to permanent account can toggle isAnonymous to false
  await assertSucceeds(
    profileRef.update({
      isAnonymous: false,
      updatedAt: new Date(Date.now() - 200),
    })
  );
});

test("Client can activate one-time ₹10 7-day trial only with valid Razorpay trialPaymentId and <= 7d+5m expiry", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const profileRef = aliceDb.collection("users").doc(ALICE_UID);
  const past = new Date(Date.now() - 1000);
  const sevenDays = new Date(Date.now() + 7 * 24 * 60 * 60 * 1000);
  const sevenDaysTenMin = new Date(Date.now() + 7 * 24 * 60 * 60 * 1000 + 10 * 60 * 1000);
  const validPaymentId = "pay_AbCd1234567890";

  await assertSucceeds(profileRef.set(validProfile(ALICE_UID)));

  // Reject missing trialPaymentId
  await assertFails(
    profileRef.update({
      proActive: true,
      trialUsed: true,
      proPlan: "trial_7d",
      proTier: "trial_7d",
      proProductId: "trial_7d",
      proActivatedAt: past,
      proExpiresAt: sevenDays,
      updatedAt: past,
    })
  );

  // Reject malformed / too-short trialPaymentId
  await assertFails(
    profileRef.update({
      proActive: true,
      trialUsed: true,
      proPlan: "trial_7d",
      proTier: "trial_7d",
      proProductId: "trial_7d",
      trialPaymentId: "pay_short",
      proActivatedAt: past,
      proExpiresAt: sevenDays,
      updatedAt: past,
    })
  );
  await assertFails(
    profileRef.update({
      proActive: true,
      trialUsed: true,
      proPlan: "trial_7d",
      proTier: "trial_7d",
      proProductId: "trial_7d",
      trialPaymentId: "invalid_1234567890",
      proActivatedAt: past,
      proExpiresAt: sevenDays,
      updatedAt: past,
    })
  );

  // Reject spoofing a paid plan (annual/lifetime) even with a valid trialPaymentId
  await assertFails(
    profileRef.update({
      proActive: true,
      trialUsed: true,
      proPlan: "annual",
      proTier: "annual",
      proProductId: "razorpay_annual",
      trialPaymentId: validPaymentId,
      proActivatedAt: past,
      proExpiresAt: sevenDays,
      updatedAt: past,
    })
  );

  // Reject forging an expiry beyond 7 days + 5 minutes
  await assertFails(
    profileRef.update({
      proActive: true,
      trialUsed: true,
      proPlan: "trial_7d",
      proTier: "trial_7d",
      proProductId: "trial_7d",
      trialPaymentId: validPaymentId,
      proActivatedAt: past,
      proExpiresAt: sevenDaysTenMin,
      updatedAt: past,
    })
  );

  // Valid first-time atomic ₹10 7-day trial activation succeeds
  await assertSucceeds(
    profileRef.update({
      proActive: true,
      trialUsed: true,
      proPlan: "trial_7d",
      proTier: "trial_7d",
      proProductId: "trial_7d",
      trialPaymentId: validPaymentId,
      proActivatedAt: past,
      proExpiresAt: sevenDays,
      updatedAt: past,
    })
  );

  // Owner can still update normal preferences after trial activation (trialPaymentId passes isValidUserProfile)
  await assertSucceeds(
    profileRef.update({
      displayName: "Nikhil ₹10 Trial",
      theme: "light",
      updatedAt: new Date(Date.now() - 400),
    })
  );

  // Reject resetting trialUsed to false or extending proExpiresAt
  await assertFails(
    profileRef.update({
      trialUsed: false,
      updatedAt: new Date(Date.now() - 300),
    })
  );
  await assertFails(
    profileRef.update({
      proExpiresAt: new Date(Date.now() + 14 * 24 * 60 * 60 * 1000),
      updatedAt: new Date(Date.now() - 300),
    })
  );

  // Repeat trial activation attempt is strictly denied (trialUsed == true), even with a new valid payment ID
  await assertFails(
    profileRef.update({
      proActive: true,
      trialUsed: true,
      proPlan: "trial_7d",
      proTier: "trial_7d",
      proProductId: "trial_7d",
      trialPaymentId: "pay_SecondAttempt99",
      proActivatedAt: new Date(Date.now() - 250),
      proExpiresAt: new Date(Date.now() + 7 * 24 * 60 * 60 * 1000),
      updatedAt: new Date(Date.now() - 250),
    })
  );

  // Even if server later expires proActive = false while trialUsed remains true, client cannot reactivate trial
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    await ctx.firestore().collection("users").doc(ALICE_UID).update({
      proActive: false,
    });
  });

  await assertFails(
    profileRef.update({
      proActive: true,
      trialUsed: true,
      proPlan: "trial_7d",
      proTier: "trial_7d",
      proProductId: "trial_7d",
      trialPaymentId: "pay_ThirdAttempt999",
      proActivatedAt: new Date(Date.now() - 200),
      proExpiresAt: new Date(Date.now() + 7 * 24 * 60 * 60 * 1000),
      updatedAt: new Date(Date.now() - 200),
    })
  );

  // Creating a brand-new user doc directly with valid trial fields also succeeds (resource == null)
  await assertSucceeds(
    bobDb.collection("users").doc(BOB_UID).set(
      validProfile(BOB_UID, {
        proActive: true,
        trialUsed: true,
        proPlan: "trial_7d",
        proTier: "trial_7d",
        proProductId: "trial_7d",
        trialPaymentId: "pay_BobValidTrial99",
        proActivatedAt: past,
        proExpiresAt: sevenDays,
      })
    )
  );
});
