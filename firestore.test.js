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
  if (testEnv) await testEnv.cleanup();
});

beforeEach(async () => {
  if (testEnv) await testEnv.clearFirestore();
});

test("Unauthenticated user cannot access notes, tasks, clipboard, sync_profiles, or shared_workspaces", async () => {
  const db = testEnv.unauthenticatedContext().firestore();
  await assertFails(db.collection("users").doc(ALICE_UID).collection("notes").get());
  await assertFails(db.collection("users").doc(ALICE_UID).collection("tasks").get());
  await assertFails(db.collection("users").doc(ALICE_UID).collection("cloud_clipboard").get());
  await assertFails(db.collection("users").doc(ALICE_UID).collection("sync_profiles").get());
  await assertFails(db.collection("shared_workspaces").get());
});

test("Owner can create, update, and list notes and tasks with Kotlin-mirrored payloads; cross-user blocked", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const ts = new Date(Date.now() - 2000);

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("notes").doc("note_1").set({
      userId: ALICE_UID,
      title: "Ringkasan Riset",
      body: "# Catatan\n- Poin penting",
      linkedUrl: "https://example.org",
      pinned: true,
      createdAt: ts,
      updatedAt: ts,
    })
  );

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("notes").doc("note_1").update({
      title: "Ringkasan Riset Final",
      updatedAt: new Date(Date.now() - 500),
    })
  );

  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("notes").doc("note_2").set({
      id: "note_2",
      userId: ALICE_UID,
      title: "Shadow ID",
      body: "Fail",
      pinned: false,
      createdAt: ts,
      updatedAt: ts,
    })
  );

  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).collection("notes").doc("note_1").get()
  );

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("tasks").doc("task_1").set({
      userId: ALICE_UID,
      title: "Review PR",
      details: "Cek modul produktivitas",
      columnStatus: "DOING",
      completed: false,
      priority: 2,
      dueDateMs: 1735000000000,
      createdAt: ts,
      updatedAt: ts,
    })
  );
});

test("Shared workspaces enforce membership list filter and owner privileges", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const ts = new Date(Date.now() - 2000);

  await assertSucceeds(
    aliceDb.collection("shared_workspaces").doc("ws_team_1").set({
      ownerId: ALICE_UID,
      memberUids: [ALICE_UID, BOB_UID],
      name: "Tim Desain",
      description: "Tab riset produk",
      tabsSummary: "Figma|https://figma.com",
      bookmarksSummary: "MDN|https://developer.mozilla.org",
      createdAt: ts,
      updatedAt: ts,
    })
  );

  await assertSucceeds(
    bobDb.collection("shared_workspaces").where("memberUids", "array-contains", BOB_UID).get()
  );
  await assertFails(bobDb.collection("shared_workspaces").get());
  await assertFails(
    bobDb.collection("shared_workspaces").doc("ws_team_1").update({
      name: "Renamed by non-owner",
      updatedAt: new Date(Date.now() - 500),
    })
  );
});
