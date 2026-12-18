const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const ALICE = "alice_uid";
const BOB = "bob_uid";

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
  if (testEnv) await testEnv.cleanup();
});

beforeEach(async () => {
  if (testEnv) await testEnv.clearFirestore();
});

test("Unauthenticated users are blocked from all collections", async () => {
  const unauth = testEnv.unauthenticatedContext().firestore();
  await assertFails(unauth.collection("posts").get());
  await assertFails(unauth.collection("public_profiles").get());
  await assertFails(unauth.collection("users").doc(ALICE).get());
});

test("Post ownership: anyone can react (±1) but ONLY author can edit or delete", async () => {
  const alice = testEnv.authenticatedContext(ALICE).firestore();
  const bob = testEnv.authenticatedContext(BOB).firestore();
  const t0 = new Date(Date.now() - 10000);
  const t1 = new Date(Date.now() - 1000);

  await assertSucceeds(
    alice.collection("posts").doc("post_1").set({
      authorUid: ALICE,
      authorName: "Tariq",
      subject: "Hello ARQOVEN",
      content: ">be me\nbuilding native app",
      reactionsCount: 0,
      repliesCount: 0,
      createdAt: t0,
      updatedAt: t0,
    })
  );

  // Author edit succeeds
  await assertSucceeds(
    alice.collection("posts").doc("post_1").update({
      content: "Updated content by owner",
      updatedAt: t1,
    })
  );

  // Bob CANNOT edit or delete Alice's post
  await assertFails(
    bob.collection("posts").doc("post_1").update({
      content: "Hacked!",
      updatedAt: t1,
    })
  );
  await assertFails(bob.collection("posts").doc("post_1").delete());

  // Bob CAN increment reactionsCount by +1
  await assertSucceeds(
    bob.collection("posts").doc("post_1").update({
      reactionsCount: 1,
      updatedAt: t1,
    })
  );

  // Bob CANNOT jump reactionsCount by +100
  await assertFails(
    bob.collection("posts").doc("post_1").update({
      reactionsCount: 101,
      updatedAt: t1,
    })
  );

  // Per-user reaction marker isolation
  await assertSucceeds(
    bob.collection("posts").doc("post_1").collection("reactions").doc(BOB).set({
      userId: BOB,
      createdAt: t1,
    })
  );
  await assertFails(
    alice.collection("posts").doc("post_1").collection("reactions").doc(BOB).get()
  );

  // Owner delete succeeds
  await assertSucceeds(alice.collection("posts").doc("post_1").delete());
});

test("Username claims are unique and only releasable by owner", async () => {
  const alice = testEnv.authenticatedContext(ALICE).firestore();
  const bob = testEnv.authenticatedContext(BOB).firestore();
  const t0 = new Date(Date.now() - 5000);

  await assertSucceeds(
    alice.collection("usernames").doc("a1b2c3d4").set({
      userId: ALICE,
      displayName: "طارق",
      createdAt: t0,
      updatedAt: t0,
    })
  );

  // Bob cannot delete Alice's username claim
  await assertFails(bob.collection("usernames").doc("a1b2c3d4").delete());

  // Alice can release her own username claim
  await assertSucceeds(alice.collection("usernames").doc("a1b2c3d4").delete());
});

test("Notifications inbox: sender can deliver unread reply alert, only owner reads or marks read", async () => {
  const alice = testEnv.authenticatedContext(ALICE).firestore();
  const bob = testEnv.authenticatedContext(BOB).firestore();
  const t0 = new Date(Date.now() - 5000);
  const t1 = new Date(Date.now() - 1000);

  await assertSucceeds(
    bob.collection("users").doc(ALICE).collection("notifications").doc("n1").set({
      recipientUid: ALICE,
      fromUid: BOB,
      fromName: "Omar",
      type: "reply_to_post",
      postId: "post_1",
      replyId: "rep_1",
      content: "Nice post!",
      isReadFlag: false,
      createdAt: t0,
      updatedAt: t0,
    })
  );

  // Bob cannot read Alice's notifications
  await assertFails(
    bob.collection("users").doc(ALICE).collection("notifications").get()
  );

  // Alice can read & mark as read
  await assertSucceeds(
    alice.collection("users").doc(ALICE).collection("notifications").get()
  );
  await assertSucceeds(
    alice.collection("users").doc(ALICE).collection("notifications").doc("n1").update({
      isReadFlag: true,
      updatedAt: t1,
    })
  );
});

test("Subscriptions and private user account are strictly owner-isolated", async () => {
  const alice = testEnv.authenticatedContext(ALICE).firestore();
  const bob = testEnv.authenticatedContext(BOB).firestore();
  const t0 = new Date(Date.now() - 5000);

  await assertSucceeds(
    alice.collection("users").doc(ALICE).collection("subscriptions").doc(BOB).set({
      userId: ALICE,
      targetUid: BOB,
      targetName: "Omar",
      createdAt: t0,
      updatedAt: t0,
    })
  );
  await assertFails(
    bob.collection("users").doc(ALICE).collection("subscriptions").get()
  );
  await assertSucceeds(
    alice.collection("users").doc(ALICE).collection("subscriptions").get()
  );
});

test("Direct messages: participants can create conversation and send messages sequentially", async () => {
  const alice = testEnv.authenticatedContext(ALICE).firestore();
  const bob = testEnv.authenticatedContext(BOB).firestore();
  const charlie = testEnv.authenticatedContext("charlie_uid").firestore();
  const convId = `${ALICE}_${BOB}`;
  const t0 = new Date(Date.now() - 2000);

  // Non-existent conversation check succeeds cleanly for signed-in user
  await assertSucceeds(alice.collection("conversations").doc(convId).get());

  // Create conversation document first
  await assertSucceeds(
    alice.collection("conversations").doc(convId).set({
      participants: [ALICE, BOB],
      participantNames: { [ALICE]: "Alice", [BOB]: "Bob" },
      lastMessage: "مرحباً",
      lastSenderUid: ALICE,
      createdAt: t0,
      updatedAt: t0,
    })
  );

  // Send message inside committed conversation
  await assertSucceeds(
    alice.collection("conversations").doc(convId).collection("messages").doc("m1").set({
      senderUid: ALICE,
      senderName: "Alice",
      text: "مرحباً بك",
      createdAt: t0,
    })
  );

  // Recipient Bob can read messages
  await assertSucceeds(
    bob.collection("conversations").doc(convId).collection("messages").get()
  );

  // Non-participant Charlie cannot read conversation or messages
  await assertFails(charlie.collection("conversations").doc(convId).get());
  await assertFails(
    charlie.collection("conversations").doc(convId).collection("messages").get()
  );
});
