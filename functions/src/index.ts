import * as crypto from "crypto";
import { initializeApp, getApps } from "firebase-admin/app";
import { FieldValue, Timestamp, getFirestore } from "firebase-admin/firestore";
import { HttpsError, onCall, onRequest } from "firebase-functions/v2/https";
import * as logger from "firebase-functions/logger";

const adminApp = getApps().length > 0 ? getApps()[0] : initializeApp();

const DEFAULT_DATABASE_ID =
  "ai-studio-android-veeracha-be7daf87-8bae-40ef-bcbc-e2d3bad533db";

const FIREBASE_UID_REGEX = /^[a-zA-Z0-9_-]{1,128}$/;
const RAZORPAY_PAYMENT_ID_REGEX = /^pay_[A-Za-z0-9]{10,40}$/;

type SupportedPlan = "monthly" | "annual" | "lifetime";

const TRIAL_DURATION_MS = 7 * 24 * 60 * 60 * 1000;

const PLAN_DURATION_MS: Record<Exclude<SupportedPlan, "lifetime">, number> = {
  monthly: 30 * 24 * 60 * 60 * 1000,
  annual: 365 * 24 * 60 * 60 * 1000,
};

interface RazorpayWebhookPayload {
  event?: unknown;
  payload?: {
    payment?: {
      entity?: {
        id?: unknown;
        status?: unknown;
        notes?: Record<string, unknown>;
      };
    };
  };
}

function verifyRazorpaySignature(
  rawBody: Buffer,
  receivedSignature: string,
  webhookSecret: string
): boolean {
  if (!receivedSignature || !/^[a-fA-F0-9]{64}$/.test(receivedSignature)) {
    return false;
  }
  const expectedHex = crypto
    .createHmac("sha256", webhookSecret)
    .update(rawBody)
    .digest("hex");

  const expectedBuf = Buffer.from(expectedHex, "hex");
  const receivedBuf = Buffer.from(receivedSignature.toLowerCase(), "hex");
  if (expectedBuf.length !== receivedBuf.length) {
    return false;
  }
  return crypto.timingSafeEqual(expectedBuf, receivedBuf);
}

function readNoteString(
  notes: Record<string, unknown> | undefined,
  primaryKey: string,
  bracketKey: string
): string {
  if (!notes || typeof notes !== "object") return "";
  const raw = notes[primaryKey] ?? notes[bracketKey];
  return typeof raw === "string" ? raw.trim() : "";
}

function parsePlan(rawPlan: string): SupportedPlan | null {
  const normalized = rawPlan.trim().toLowerCase();
  if (
    normalized === "monthly" ||
    normalized === "annual" ||
    normalized === "lifetime"
  ) {
    return normalized;
  }
  return null;
}

/**
 * Razorpay Webhook endpoint to grant Veerya Pro entitlements in Firestore.
 *
 * Expects:
 * - HTTP POST with raw JSON body
 * - Header `X-Razorpay-Signature` signed with HMAC SHA-256 using `RAZORPAY_WEBHOOK_SECRET`
 * - Event `payment.captured` containing `payload.payment.entity.notes.firebase_uid`
 *   and `payload.payment.entity.notes.plan` (`monthly` | `annual` | `lifetime`).
 */
export const razorpayWebhook = onRequest(
  {
    region: "asia-south1",
    cors: false,
    maxInstances: 10,
  },
  async (req, res) => {
    if (req.method !== "POST") {
      res.setHeader("Allow", "POST");
      res.status(405).json({ error: "Method Not Allowed" });
      return;
    }

    const contentType = (req.get("content-type") || "").toLowerCase();
    if (!contentType.includes("application/json")) {
      res.status(415).json({ error: "Unsupported Media Type" });
      return;
    }

    const webhookSecret = process.env.RAZORPAY_WEBHOOK_SECRET?.trim();
    if (!webhookSecret) {
      logger.error("RAZORPAY_WEBHOOK_SECRET is not configured.");
      res.status(500).json({ error: "Webhook secret not configured" });
      return;
    }

    const receivedSignature = (req.get("x-razorpay-signature") || "").trim();
    const rawBody = req.rawBody;
    if (!rawBody || !Buffer.isBuffer(rawBody)) {
      res.status(400).json({ error: "Missing raw request body" });
      return;
    }

    if (!verifyRazorpaySignature(rawBody, receivedSignature, webhookSecret)) {
      logger.warn("Rejected Razorpay webhook with invalid signature.");
      res.status(401).json({ error: "Invalid signature" });
      return;
    }

    const body = req.body as RazorpayWebhookPayload | undefined;
    const eventName = typeof body?.event === "string" ? body.event : "";

    if (eventName !== "payment.captured") {
      res.status(200).json({ ok: true, ignored: true, event: eventName });
      return;
    }

    const paymentEntity = body?.payload?.payment?.entity;
    const paymentId =
      typeof paymentEntity?.id === "string" ? paymentEntity.id.trim() : "";
    const paymentStatus =
      typeof paymentEntity?.status === "string"
        ? paymentEntity.status.trim().toLowerCase()
        : "";
    if (!RAZORPAY_PAYMENT_ID_REGEX.test(paymentId) || paymentStatus !== "captured") {
      logger.warn("payment.captured missing valid payment id or captured status.");
      res.status(400).json({ error: "Invalid payment entity" });
      return;
    }

    const notes = paymentEntity?.notes;

    const firebaseUid = readNoteString(
      notes,
      "firebase_uid",
      "notes[firebase_uid]"
    );
    const planRaw = readNoteString(notes, "plan", "notes[plan]");
    const plan = parsePlan(planRaw);

    if (!FIREBASE_UID_REGEX.test(firebaseUid)) {
      logger.warn("payment.captured missing or invalid firebase_uid note.");
      res.status(400).json({ error: "Missing or invalid firebase_uid note" });
      return;
    }

    if (!plan) {
      logger.warn("payment.captured missing or invalid plan note.", {
        firebaseUid,
      });
      res.status(400).json({ error: "Missing or invalid plan note" });
      return;
    }

    const nowMs = Date.now();
    const proActivatedAt = Timestamp.fromMillis(nowMs);
    const proExpiresAt =
      plan === "lifetime"
        ? null
        : Timestamp.fromMillis(nowMs + PLAN_DURATION_MS[plan]);

    const databaseId =
      process.env.FIRESTORE_DATABASE_ID?.trim() || DEFAULT_DATABASE_ID;
    const db = getFirestore(adminApp, databaseId);
    const eventRef = db.collection("razorpay_webhook_events").doc(paymentId);
    const userRef = db.collection("users").doc(firebaseUid);

    try {
      const alreadyProcessed = await db.runTransaction(async (tx) => {
        const eventSnap = await tx.get(eventRef);
        if (eventSnap.exists) {
          return true;
        }
        tx.set(eventRef, {
          paymentId,
          firebaseUid,
          plan,
          processedAt: FieldValue.serverTimestamp(),
        });
        tx.set(
          userRef,
          {
            proActive: true,
            proTier: plan,
            proPlan: plan,
            proProductId: `razorpay_${plan}`,
            proActivatedAt,
            proExpiresAt,
            updatedAt: FieldValue.serverTimestamp(),
          },
          { merge: true }
        );
        return false;
      });

      if (alreadyProcessed) {
        logger.info("Duplicate Razorpay webhook ignored.", { paymentId, firebaseUid });
        res.status(200).json({ ok: true, duplicate: true, paymentId });
        return;
      }

      logger.info("Granted Veerya Pro entitlement via Razorpay webhook.", {
        firebaseUid,
        plan,
        paymentId,
      });

      res.status(200).json({
        ok: true,
        firebaseUid,
        plan,
        proExpiresAt: proExpiresAt ? proExpiresAt.toDate().toISOString() : null,
      });
    } catch (err) {
      logger.error("Failed to update user entitlement in Firestore.", err);
      res.status(500).json({ error: "Failed to persist entitlement" });
    }
  }
);

/**
 * Authenticated callable function granting a one-time instant 7-day Veerya Pro
 * free trial (₹0 today, no auto-debit) using a Firestore transaction on /users/{uid}.
 */
export const activateFreeTrial = onCall(
  {
    region: "us-central1",
    maxInstances: 10,
    enforceAppCheck: true,
    cors: false,
  },
  async (request) => {
    const uid = request.auth?.uid;
    if (!uid || !FIREBASE_UID_REGEX.test(uid)) {
      throw new HttpsError(
        "unauthenticated",
        "You must be signed in to activate your 7-day free trial."
      );
    }

    const databaseId =
      process.env.FIRESTORE_DATABASE_ID?.trim() || DEFAULT_DATABASE_ID;
    const db = getFirestore(adminApp, databaseId);
    const userRef = db.collection("users").doc(uid);
    const nowMs = Date.now();
    const proExpiresAt = Timestamp.fromMillis(nowMs + TRIAL_DURATION_MS);

    await db.runTransaction(async (tx) => {
      const snap = await tx.get(userRef);
      const data = snap.exists ? snap.data() || {} : {};

      if (data.trialUsed === true) {
        throw new HttpsError(
          "failed-precondition",
          "Your one-time 7-day free trial has already been used."
        );
      }

      const existingProActive = data.proActive === true;
      const existingExpiresMs =
        data.proExpiresAt instanceof Timestamp
          ? data.proExpiresAt.toMillis()
          : null;
      const hasActiveUnexpiredPro =
        existingProActive &&
        (existingExpiresMs === null || existingExpiresMs > nowMs);

      if (hasActiveUnexpiredPro) {
        throw new HttpsError(
          "failed-precondition",
          "Veerya Pro is already active on this account."
        );
      }

      tx.set(
        userRef,
        {
          proActive: true,
          trialUsed: true,
          proPlan: "trial_7d",
          proTier: "trial_7d",
          proProductId: "trial_7d",
          proActivatedAt: FieldValue.serverTimestamp(),
          proExpiresAt,
          updatedAt: FieldValue.serverTimestamp(),
        },
        { merge: true }
      );
    });

    logger.info("Activated one-time 7-day Veerya Pro trial.", {
      uid,
      proExpiresAt: proExpiresAt.toDate().toISOString(),
    });

    return {
      ok: true,
      proActive: true,
      trialUsed: true,
      proPlan: "trial_7d",
      proExpiresAtMs: proExpiresAt.toMillis(),
    };
  }
);
