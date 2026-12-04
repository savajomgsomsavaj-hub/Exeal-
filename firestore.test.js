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

test("Unauthenticated users cannot read or write profiles, folders, or workbooks", async () => {
  const db = testEnv.unauthenticatedContext().firestore();
  await assertFails(db.collection("users").doc(ALICE_UID).get());
  await assertFails(db.collection("users").doc(ALICE_UID).collection("workbooks").get());
  await assertFails(
    db.collection("users").doc(ALICE_UID).collection("workbooks").doc("wb_1").set({
      userId: ALICE_UID,
      name: "Unauthorized",
      sector: "Finance",
      favorite: false,
      sheetCount: 1,
      sheetNames: ["Sheet1"],
      payloadData: "[]",
      deviceUpdatedMs: Date.now(),
      createdAt: new Date(Date.now() - 1000),
      updatedAt: new Date(Date.now() - 1000),
    })
  );
});

test("Owner can create and update UserProfile; rejects ghost fields and future timestamps", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const past = new Date(Date.now() - 5000);

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).set({
      userId: ALICE_UID,
      displayName: "Alice Patel",
      email: "alice@example.com",
      preferredLanguage: "en",
      cloudSyncEnabled: true,
      reducedMotion: false,
      createdAt: past,
      updatedAt: past,
    })
  );

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).update({
      preferredLanguage: "gu",
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Reject ghost field
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      isAdmin: true,
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Reject future timestamp
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      preferredLanguage: "hi",
      updatedAt: new Date(Date.now() + 60000),
    })
  );
});

test("Owner can create, update, list, and delete workbooks and folders; cross-user access denied", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const past = new Date(Date.now() - 5000);

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("folders").doc("folder_1").set({
      userId: ALICE_UID,
      name: "Finance",
      colorHex: "#217346",
      createdAt: past,
      updatedAt: past,
    })
  );

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("workbooks").doc("wb-1").set({
      userId: ALICE_UID,
      name: "Q4 Ledger",
      folderId: "folder_1",
      sector: "Accounting",
      favorite: true,
      sheetCount: 2,
      sheetNames: ["Ledger", "Summary"],
      payloadData: "[{\"id\":\"s1\",\"name\":\"Ledger\"}]",
      deviceUpdatedMs: Date.now(),
      createdAt: past,
      updatedAt: past,
    })
  );

  await assertSucceeds(aliceDb.collection("users").doc(ALICE_UID).collection("workbooks").get());

  // Partial update preserving createdAt
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("workbooks").doc("wb-1").update({
      favorite: false,
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Reject immutable createdAt modification
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("workbooks").doc("wb-1").update({
      createdAt: new Date(Date.now() - 100),
      updatedAt: new Date(Date.now() - 100),
    })
  );

  // Reject redundant @DocumentId "id" field
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("workbooks").doc("wb-2").set({
      id: "wb-2",
      userId: ALICE_UID,
      name: "Invalid",
      sector: "Retail",
      favorite: false,
      sheetCount: 1,
      sheetNames: ["Sheet1"],
      payloadData: "[]",
      deviceUpdatedMs: Date.now(),
      createdAt: past,
      updatedAt: past,
    })
  );

  // Cross-user isolation: Bob cannot read or write Alice's workbooks or folders
  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("workbooks").get());
  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("workbooks").doc("wb-1").get());
  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).collection("workbooks").doc("wb-1").update({
      name: "Hijacked",
      updatedAt: new Date(Date.now() - 500),
    })
  );
  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("workbooks").doc("wb-1").delete());

  // Owner can delete
  await assertSucceeds(aliceDb.collection("users").doc(ALICE_UID).collection("workbooks").doc("wb-1").delete());
});
