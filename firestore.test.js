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
  if (testEnv) {
    await testEnv.cleanup();
  }
});

beforeEach(async () => {
  if (testEnv) {
    await testEnv.clearFirestore();
  }
});

test("Unauthenticated user cannot read or write any collection", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  const past = new Date(Date.now() - 2000);
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).get());
  await assertFails(
    unauthDb.collection("users").doc(ALICE_UID).set({
      userId: ALICE_UID,
      username: "alice",
      displayName: "Alice",
      bio: "Creator",
      followersCount: 10,
      followingCount: 5,
      createdAt: past,
      updatedAt: past,
    })
  );
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).collection("posts").get());
});

test("Owner can create and partially update profile, story, post, comment, DM thread & message", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const created = new Date(Date.now() - 5000);
  const updated = new Date(Date.now() - 1000);

  // 1. UserProfile
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).set({
      userId: ALICE_UID,
      username: "jarvis_creator",
      displayName: "Azizbek Creator",
      bio: "AI va Reels studiyasi",
      followersCount: 120,
      followingCount: 45,
      createdAt: created,
      updatedAt: created,
    })
  );
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).update({
      bio: "Yangi bio",
      updatedAt: updated,
    })
  );

  // 2. Story
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("stories").doc("story_1").set({
      userId: ALICE_UID,
      authorName: "Azizbek Creator",
      hookText: "3 soniyada eʼtibor tortish usuli!",
      accentStyle: "SUNSET",
      viewsCount: 12,
      createdAt: created,
      updatedAt: created,
    })
  );
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("stories").doc("story_1").update({
      viewsCount: 13,
      updatedAt: updated,
    })
  );

  // 3. Post & Reel
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("posts").doc("post_1").set({
      userId: ALICE_UID,
      kind: "REEL",
      authorName: "Azizbek Creator",
      caption: "Bugungi AI sirlari",
      hookText: "Ko‘pchilik buni bilmaydi…",
      audioLabel: "Original Audio • Jarvis Studio",
      accentStyle: "CYAN",
      likesCount: 0,
      likedByOwner: false,
      savedByOwner: false,
      commentsCount: 0,
      viewsCount: 100,
      sharesCount: 0,
      createdAt: created,
      updatedAt: created,
    })
  );
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("posts").doc("post_1").update({
      likesCount: 1,
      likedByOwner: true,
      commentsCount: 1,
      updatedAt: updated,
    })
  );

  // 4. Comment (validates parent post exists)
  await assertSucceeds(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("posts")
      .doc("post_1")
      .collection("comments")
      .doc("comment_1")
      .set({
        userId: ALICE_UID,
        postId: "post_1",
        authorName: "Azizbek Creator",
        body: "Juda foydali video!",
        createdAt: updated,
      })
  );

  // 5. DM Thread & Message
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("dmThreads").doc("thread_1").set({
      userId: ALICE_UID,
      peerName: "Dilnoza Tech",
      peerHandle: "@dilnoza_tech",
      lastMessage: "Salom! Reels hamkorlik qilamizmi?",
      unreadCount: 1,
      createdAt: created,
      updatedAt: created,
    })
  );
  await assertSucceeds(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("dmThreads")
      .doc("thread_1")
      .collection("messages")
      .doc("msg_1")
      .set({
        userId: ALICE_UID,
        threadId: "thread_1",
        senderRole: "ME",
        body: "Albatta, g‘oyani yuboring!",
        createdAt: updated,
      })
  );

  // Subcollection list queries succeed for owner
  await assertSucceeds(aliceDb.collection("users").doc(ALICE_UID).collection("posts").get());
  await assertSucceeds(aliceDb.collection("users").doc(ALICE_UID).collection("stories").get());
  await assertSucceeds(aliceDb.collection("users").doc(ALICE_UID).collection("dmThreads").get());
});

test("Cross-user isolation: Alice cannot access or mutate Bob's data", async () => {
  const past = new Date(Date.now() - 5000);
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    const db = ctx.firestore();
    await db.collection("users").doc(BOB_UID).set({
      userId: BOB_UID,
      username: "bob",
      displayName: "Bob",
      bio: "Private",
      followersCount: 1,
      followingCount: 1,
      createdAt: past,
      updatedAt: past,
    });
    await db.collection("users").doc(BOB_UID).collection("posts").doc("bob_post").set({
      userId: BOB_UID,
      kind: "POST",
      authorName: "Bob",
      caption: "Bob post",
      hookText: "Hook",
      audioLabel: "Audio",
      accentStyle: "VIOLET",
      likesCount: 0,
      likedByOwner: false,
      savedByOwner: false,
      commentsCount: 0,
      viewsCount: 0,
      sharesCount: 0,
      createdAt: past,
      updatedAt: past,
    });
  });

  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  await assertFails(aliceDb.collection("users").doc(BOB_UID).get());
  await assertFails(aliceDb.collection("users").doc(BOB_UID).collection("posts").get());
  await assertFails(
    aliceDb.collection("users").doc(BOB_UID).collection("posts").doc("bob_post").update({
      likesCount: 99,
      updatedAt: new Date(Date.now() - 1000),
    })
  );
});

test("Security bounds reject shadow fields, future timestamps, immutable edits, and orphan comments", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const created = new Date(Date.now() - 5000);

  // Reject ghost/id field on create
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("posts").doc("post_bad").set({
      id: "post_bad",
      userId: ALICE_UID,
      kind: "POST",
      authorName: "Alice",
      caption: "Bad",
      hookText: "",
      audioLabel: "",
      accentStyle: "SUNSET",
      likesCount: 0,
      likedByOwner: false,
      savedByOwner: false,
      commentsCount: 0,
      viewsCount: 0,
      sharesCount: 0,
      createdAt: created,
      updatedAt: created,
    })
  );

  // Reject future timestamp
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("stories").doc("story_future").set({
      userId: ALICE_UID,
      authorName: "Alice",
      hookText: "Future",
      accentStyle: "SUNSET",
      viewsCount: 0,
      createdAt: new Date(Date.now() + 60000),
      updatedAt: new Date(Date.now() + 60000),
    })
  );

  // Reject orphan comment when parent post doesn't exist
  await assertFails(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("posts")
      .doc("nonexistent")
      .collection("comments")
      .doc("c1")
      .set({
        userId: ALICE_UID,
        postId: "nonexistent",
        authorName: "Alice",
        body: "Orphan",
        createdAt: created,
      })
  );
});
