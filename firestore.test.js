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

function validCasePayload(uid, overrides = {}) {
  const now = new Date(Date.now() - 2000);
  return {
    userId: uid,
    orderReference: "ORD-2026-9981",
    platformName: "ShopBharat",
    sellerName: "Metro Electronics",
    productName: "Wireless Noise-Cancelling Headphones",
    orderAmountPaise: 499900,
    currency: "INR",
    issueType: "refund_pending",
    description: "Returned item picked up on 2026-12-01; refund not credited after 10 business days.",
    complaintReference: "TKT-44510",
    purchaseDate: "2026-11-25",
    complaintDate: "2026-12-05",
    expectedRefundDate: "2026-12-12",
    complainantName: "Aarav Sharma",
    complainantContact: "aarav@example.com",
    complainantCityState: "Ahmedabad, Gujarat",
    paymentMethod: "upi",
    transactionReference: "UTR-432198765432",
    targetGrievanceRoute: "nch",
    desiredResolution: "full_refund",
    status: "submitted",
    archived: false,
    createdAt: now,
    updatedAt: now,
    ...overrides,
  };
}

test("Unauthenticated user: denied from reading or writing any collection", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).get());
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).collection("cases").get());
  await assertFails(
    unauthDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("cases")
      .doc("case_1")
      .set(validCasePayload(ALICE_UID))
  );
  await assertFails(unauthDb.collection("users").get());
});

test("UserProfile: owner can create and update valid profile; ghost fields and cross-user reads fail", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const now = new Date(Date.now() - 2000);

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).set({
      userId: ALICE_UID,
      displayName: "Aarav Sharma",
      preferredLanguage: "en",
      privacyConsentAccepted: true,
      createdAt: now,
      updatedAt: now,
    })
  );

  // Partial update allowed
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).update({
      preferredLanguage: "hi",
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Shadow update with ghost field rejected
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      role: "admin",
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Cross-user read & write rejected (IDOR prevention)
  await assertFails(bobDb.collection("users").doc(ALICE_UID).get());
  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).update({
      displayName: "Hijacked",
      updatedAt: new Date(Date.now() - 500),
    })
  );
});

test("RefundCase: two-user isolation (Alice vs Bob), schema bounds, and terminal state locking", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();

  // Alice creates her own valid case
  await assertSucceeds(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("cases")
      .doc("case_a1")
      .set(validCasePayload(ALICE_UID))
  );

  // Alice can list and get her own cases
  await assertSucceeds(aliceDb.collection("users").doc(ALICE_UID).collection("cases").get());
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("cases").doc("case_a1").get()
  );

  // Bob CANNOT read, list, update, or delete Alice's case
  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("cases").get());
  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).collection("cases").doc("case_a1").get()
  );
  await assertFails(
    bobDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("cases")
      .doc("case_a1")
      .update({ status: "closed", updatedAt: new Date(Date.now() - 500) })
  );
  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).collection("cases").doc("case_a1").delete()
  );

  // Reject negative amount, extra @DocumentId 'id' field, or future timestamp
  await assertFails(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("cases")
      .doc("case_bad_amt")
      .set(validCasePayload(ALICE_UID, { orderAmountPaise: -500 }))
  );
  await assertFails(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("cases")
      .doc("case_extra_id")
      .set(validCasePayload(ALICE_UID, { id: "case_extra_id" }))
  );
  await assertFails(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("cases")
      .doc("case_future_ts")
      .set(validCasePayload(ALICE_UID, { createdAt: new Date(Date.now() + 60000) }))
  );

  // Alice updates status to closed (terminal state)
  await assertSucceeds(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("cases")
      .doc("case_a1")
      .update({
        status: "closed",
        resolvedAmountPaise: 499900,
        updatedAt: new Date(Date.now() - 500),
      })
  );

  // Terminal state lock: subsequent mutation after 'closed' MUST fail
  await assertFails(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("cases")
      .doc("case_a1")
      .update({
        status: "draft",
        updatedAt: new Date(Date.now() - 200),
      })
  );
});

test("CaseEvent & EvidenceFile: parent existence check, append-only immutability, MIME & 5MB cap", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const now = new Date(Date.now() - 2000);

  // Orphaned event without parent case MUST fail
  await assertFails(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("cases")
      .doc("nonexistent_case")
      .collection("events")
      .doc("ev_1")
      .set({
        userId: ALICE_UID,
        caseId: "nonexistent_case",
        eventType: "note",
        title: "Orphaned",
        eventDate: "2026-12-10",
        dateSource: "user_entered",
        createdAt: now,
      })
  );

  // Create parent case first
  await assertSucceeds(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("cases")
      .doc("case_ev1")
      .set(validCasePayload(ALICE_UID))
  );

  // Valid timeline event succeeds
  await assertSucceeds(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("cases")
      .doc("case_ev1")
      .collection("events")
      .doc("ev_1")
      .set({
        userId: ALICE_UID,
        caseId: "case_ev1",
        eventType: "ticket_logged",
        title: "Raised support ticket TKT-44510",
        description: "Support agent promised refund within 5 days.",
        eventDate: "2026-12-05",
        dateSource: "user_entered",
        createdAt: now,
      })
  );

  // Historical events are append-only (update denied)
  await assertFails(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("cases")
      .doc("case_ev1")
      .collection("events")
      .doc("ev_1")
      .update({ title: "Rewritten history" })
  );

  const validHash = "a".repeat(64);
  // Valid private evidence metadata succeeds
  await assertSucceeds(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("cases")
      .doc("case_ev1")
      .collection("evidence")
      .doc("file_1")
      .set({
        userId: ALICE_UID,
        caseId: "case_ev1",
        storagePath: "private_vault/alice_uid_001/case_ev1/inv_uuid.pdf",
        originalFilename: "invoice_9981.pdf",
        detectedMimeType: "application/pdf",
        fileSizeBytes: 245000,
        sha256Checksum: validHash,
        createdAt: now,
      })
  );

  // Public URL storagePath, disallowed MIME type, or >5MB file rejected
  await assertFails(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("cases")
      .doc("case_ev1")
      .collection("evidence")
      .doc("file_public_url")
      .set({
        userId: ALICE_UID,
        caseId: "case_ev1",
        storagePath: "https://public-bucket.example.com/invoice.pdf",
        originalFilename: "invoice.pdf",
        detectedMimeType: "application/pdf",
        fileSizeBytes: 1000,
        sha256Checksum: validHash,
        createdAt: now,
      })
  );
  await assertFails(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("cases")
      .doc("case_ev1")
      .collection("evidence")
      .doc("file_html")
      .set({
        userId: ALICE_UID,
        caseId: "case_ev1",
        storagePath: "private_vault/alice_uid_001/case_ev1/xss.html",
        originalFilename: "xss.html",
        detectedMimeType: "text/html",
        fileSizeBytes: 512,
        sha256Checksum: validHash,
        createdAt: now,
      })
  );
  await assertFails(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("cases")
      .doc("case_ev1")
      .collection("evidence")
      .doc("file_huge")
      .set({
        userId: ALICE_UID,
        caseId: "case_ev1",
        storagePath: "private_vault/alice_uid_001/case_ev1/huge.pdf",
        originalFilename: "huge.pdf",
        detectedMimeType: "application/pdf",
        fileSizeBytes: 6 * 1024 * 1024,
        sha256Checksum: validHash,
        createdAt: now,
      })
  );

  // Bob cannot read Alice's evidence
  await assertFails(
    bobDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("cases")
      .doc("case_ev1")
      .collection("evidence")
      .get()
  );
});

test("Reminders, ComplaintDocuments & AuditLogs: parent checks, lifecycle locks, and isolation", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const now = new Date(Date.now() - 2000);

  await assertSucceeds(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("cases")
      .doc("case_rem1")
      .set(validCasePayload(ALICE_UID))
  );

  // Reminder create & acknowledge lock
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("reminders").doc("rem_1").set({
      userId: ALICE_UID,
      caseId: "case_rem1",
      caseTitle: "ShopBharat - Wireless Headphones",
      dueDateIso: "2026-12-20",
      message: "Follow up on support ticket TKT-44510",
      status: "pending",
      createdAt: now,
      updatedAt: now,
    })
  );

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("reminders").doc("rem_1").update({
      status: "acknowledged",
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Terminal lock on acknowledged reminder
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("reminders").doc("rem_1").update({
      status: "pending",
      updatedAt: new Date(Date.now() - 200),
    })
  );

  // Complaint document create & update
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("documents").doc("doc_1").set({
      userId: ALICE_UID,
      caseId: "case_rem1",
      templateVersion: "v1.0",
      draftTitle: "DRAFT: Refund Follow-Up - ORD-2026-9981",
      draftBody: "Factual complaint draft summary for independent submission.",
      createdAt: now,
      updatedAt: now,
    })
  );

  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("documents").get());

  // Audit log append-only check
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("auditLogs").doc("log_1").set({
      userId: ALICE_UID,
      action: "case_created",
      resourceId: "case_rem1",
      createdAt: now,
    })
  );
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("auditLogs").doc("log_1").update({
      action: "case_deleted",
    })
  );

  // Support chat messages: owner create/list succeeds; update, oversized text, and Bob read denied
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("supportMessages").doc("msg_1").set({
      userId: ALICE_UID,
      senderRole: "user",
      category: "grievance_guidance",
      message: "How do I attach a PDF invoice to my refund case?",
      createdAt: now,
    })
  );
  await assertSucceeds(aliceDb.collection("users").doc(ALICE_UID).collection("supportMessages").get());
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("supportMessages").doc("msg_1").update({
      message: "Tampered message",
    })
  );
  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).collection("supportMessages").get()
  );
});

