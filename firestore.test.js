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

const pastDate = (ms = 2000) => new Date(Date.now() - ms);

test("Unauthenticated users cannot read or write any user profile or subcollection", async () => {
  const db = testEnv.unauthenticatedContext().firestore();
  await assertFails(db.collection("users").doc(ALICE_UID).get());
  await assertFails(db.collection("users").doc(ALICE_UID).collection("savedVideos").get());
  await assertFails(db.collection("users").doc(ALICE_UID).collection("playlists").get());
  await assertFails(db.collection("users").doc(ALICE_UID).collection("subscriptions").get());
  await assertFails(db.collection("users").doc(ALICE_UID).collection("comments").get());
  await assertFails(
    db.collection("users").doc(ALICE_UID).set({
      userId: ALICE_UID,
      displayName: "Alice",
      handle: "@alice",
      themePreference: "DARK",
      notificationsEnabled: true,
      autoplayEnabled: true,
      createdAt: pastDate(),
      updatedAt: pastDate(),
    })
  );
});

test("UserProfile: owner create, partial update, cross-user denial, and immutable guards", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const created = pastDate(10000);

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).set({
      userId: ALICE_UID,
      displayName: "Alice Creator",
      handle: "@alice",
      email: "alice@example.com",
      themePreference: "SYSTEM",
      notificationsEnabled: true,
      autoplayEnabled: true,
      createdAt: created,
      updatedAt: created,
    })
  );

  // Valid partial update
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).update({
      displayName: "Alice Studio",
      bio: "Making Android videos",
      themePreference: "DARK",
      updatedAt: pastDate(1000),
    })
  );

  // Cross-user read & write denied (PII email isolation)
  await assertFails(bobDb.collection("users").doc(ALICE_UID).get());
  await assertFails(bobDb.collection("users").doc(ALICE_UID).update({ displayName: "Hacked", updatedAt: pastDate(500) }));

  // Listing /users collection denied
  await assertFails(aliceDb.collection("users").get());

  // Ghost field & future timestamp & immutable createdAt denied
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      isAdmin: true,
      updatedAt: pastDate(500),
    })
  );
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      createdAt: pastDate(500),
      updatedAt: pastDate(500),
    })
  );
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      themePreference: "NEON",
      updatedAt: pastDate(500),
    })
  );
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      bio: "Future update",
      updatedAt: new Date(Date.now() + 60000),
    })
  );
});

test("SavedVideos: Kotlin-mirrored create, update, empty list, and bounds enforcement", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const created = pastDate(10000);

  // Empty list succeeds for owner, fails for other user
  await assertSucceeds(aliceDb.collection("users").doc(ALICE_UID).collection("savedVideos").get());
  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("savedVideos").get());

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("savedVideos").doc("vid_01").set({
      userId: ALICE_UID,
      videoId: "vid_01",
      title: "Building Modern Android UI",
      channelName: "Android Developers",
      channelHandle: "@androiddev",
      duration: "18:42",
      viewsLabel: "412K views",
      category: "Tech",
      liked: true,
      disliked: false,
      watchLater: true,
      watched: true,
      progressPercent: 45,
      createdAt: created,
      updatedAt: created,
    })
  );

  // Valid partial update
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("savedVideos").doc("vid_01").update({
      progressPercent: 80,
      liked: false,
      updatedAt: pastDate(1000),
    })
  );

  // Reject out-of-range progressPercent
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("savedVideos").doc("vid_01").update({
      progressPercent: 150,
      updatedAt: pastDate(500),
    })
  );

  // Reject @DocumentId `id` field leaking into create payload
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("savedVideos").doc("vid_02").set({
      id: "vid_02",
      userId: ALICE_UID,
      videoId: "vid_02",
      title: "Invalid",
      channelName: "Dev",
      channelHandle: "@dev",
      duration: "05:00",
      viewsLabel: "1K views",
      category: "Tech",
      liked: false,
      disliked: false,
      watchLater: false,
      watched: false,
      progressPercent: 0,
      createdAt: created,
      updatedAt: created,
    })
  );
});

test("Subscriptions, Playlists, and Comments: owner access, updates, and cross-user isolation", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const created = pastDate(8000);

  // Subscription
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("subscriptions").doc("ch_tech").set({
      userId: ALICE_UID,
      channelId: "ch_tech",
      channelName: "Pixel Craft",
      channelHandle: "@pixelcraft",
      subscribersLabel: "2.4M subscribers",
      bellEnabled: true,
      createdAt: created,
      updatedAt: created,
    })
  );
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("subscriptions").doc("ch_tech").update({
      bellEnabled: false,
      updatedAt: pastDate(1000),
    })
  );
  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("subscriptions").doc("ch_tech").get());

  // Playlist
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("playlists").doc("pl_01").set({
      userId: ALICE_UID,
      name: "Weekend Watch",
      description: "Design and coding deep dives",
      visibility: "PRIVATE",
      videoIds: ["vid_01", "vid_02"],
      createdAt: created,
      updatedAt: created,
    })
  );
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("playlists").doc("pl_01").update({
      videoIds: ["vid_01"],
      visibility: "PUBLIC",
      updatedAt: pastDate(1000),
    })
  );
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("playlists").doc("pl_02").set({
      userId: ALICE_UID,
      name: "Bad Visibility",
      visibility: "EVERYONE",
      videoIds: [],
      createdAt: created,
      updatedAt: created,
    })
  );
  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("playlists").doc("pl_01").delete());

  // Comment
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("comments").doc("cmt_01").set({
      userId: ALICE_UID,
      videoId: "vid_01",
      authorName: "Alice",
      authorHandle: "@alice",
      text: "Super crisp tutorial!",
      likesCount: 0,
      createdAt: created,
      updatedAt: created,
    })
  );
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("comments").doc("cmt_01").update({
      likesCount: 1,
      updatedAt: pastDate(1000),
    })
  );
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("comments").doc("cmt_02").set({
      userId: BOB_UID, // Spoofed userId
      videoId: "vid_01",
      authorName: "Bob",
      authorHandle: "@bob",
      text: "Spoof",
      likesCount: 0,
      createdAt: created,
      updatedAt: created,
    })
  );
  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("comments").get());
});

test("UploadedVideos and UserPosts: owner CRUD, 100-item carousel cap, and cross-user isolation", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  const created = pastDate(9000);

  // Empty list allowed for owner, denied for others
  await assertSucceeds(aliceDb.collection("users").doc(ALICE_UID).collection("uploadedVideos").get());
  await assertSucceeds(aliceDb.collection("users").doc(ALICE_UID).collection("posts").get());
  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("uploadedVideos").get());
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).collection("posts").get());

  // Valid uploaded video
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("uploadedVideos").doc("up_01").set({
      userId: ALICE_UID,
      title: "My First Studio Vlog",
      description: "Behind the scenes setup and editing workflow.",
      videoUri: "content://media/picker/0/video/101",
      durationLabel: "03:45",
      fileName: "studio_vlog.mp4",
      sizeLabel: "42.3 MB",
      category: "Tech",
      visibility: "PUBLIC",
      createdAt: created,
      updatedAt: created,
    })
  );
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("uploadedVideos").doc("up_01").update({
      title: "My Updated Studio Vlog",
      visibility: "UNLISTED",
      updatedAt: pastDate(1000),
    })
  );
  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("uploadedVideos").doc("up_01").get());
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("uploadedVideos").doc("up_02").set({
      userId: ALICE_UID,
      title: "",
      description: "Invalid blank title",
      videoUri: "content://media/picker/0/video/102",
      durationLabel: "01:00",
      category: "Tech",
      visibility: "PUBLIC",
      createdAt: created,
      updatedAt: created,
    })
  );

  // Valid 100-item carousel post
  const uris100 = Array.from({ length: 100 }, (_, i) => `content://media/picker/0/img/${i}`);
  const types100 = Array.from({ length: 100 }, (_, i) => (i % 5 === 0 ? "VIDEO" : "IMAGE"));
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("posts").doc("post_100").set({
      userId: ALICE_UID,
      caption: "Full 100-slide trip carousel!",
      mediaUris: uris100,
      mediaTypes: types100,
      visibility: "PUBLIC",
      createdAt: created,
      updatedAt: created,
    })
  );

  // Reject 101 items
  const uris101 = Array.from({ length: 101 }, (_, i) => `content://media/picker/0/img/${i}`);
  const types101 = Array.from({ length: 101 }, () => "IMAGE");
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("posts").doc("post_101").set({
      userId: ALICE_UID,
      caption: "Too many items",
      mediaUris: uris101,
      mediaTypes: types101,
      visibility: "PUBLIC",
      createdAt: created,
      updatedAt: created,
    })
  );

  // Reject empty post (blank caption AND empty media)
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("posts").doc("post_empty").set({
      userId: ALICE_UID,
      caption: "",
      mediaUris: [],
      mediaTypes: [],
      visibility: "PUBLIC",
      createdAt: created,
      updatedAt: created,
    })
  );

  // Reject mismatched mediaUris / mediaTypes length
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("posts").doc("post_mismatch").set({
      userId: ALICE_UID,
      caption: "Mismatch",
      mediaUris: ["content://a"],
      mediaTypes: [],
      visibility: "PUBLIC",
      createdAt: created,
      updatedAt: created,
    })
  );

  // Valid update & cross-user delete denial
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("posts").doc("post_100").update({
      caption: "Updated trip caption",
      visibility: "PRIVATE",
      updatedAt: pastDate(1000),
    })
  );
  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("posts").doc("post_100").delete());
});

test("Channel setup and edit: name, handle, URL, description, profile & banner URIs", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const created = pastDate(10000);

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).set({
      userId: ALICE_UID,
      displayName: "Alice",
      handle: "@alice",
      themePreference: "DARK",
      notificationsEnabled: true,
      autoplayEnabled: true,
      createdAt: created,
      updatedAt: created,
    })
  );

  // Create channel update
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).update({
      channelCreated: true,
      channelName: "Alice Creates",
      channelHandle: "@alicecreates",
      channelUrl: "https://youtube.com/@alicecreates",
      channelDescription: "Tutorials, vlogs, and design breakdowns every week.",
      profileImageUri: "content://media/picker/0/img/avatar_1",
      bannerImageUri: "content://media/picker/0/img/banner_1",
      updatedAt: pastDate(2000),
    })
  );

  // Clear banner & edit description
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).update({
      bannerImageUri: "",
      channelDescription: "Updated channel bio",
      updatedAt: pastDate(1000),
    })
  );

  // Reject blank channelName
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      channelName: "",
      updatedAt: pastDate(500),
    })
  );

  // Reject oversized channelDescription (> 1000 chars)
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      channelDescription: "x".repeat(1001),
      updatedAt: pastDate(500),
    })
  );

  // Reject cross-user edit
  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).update({
      channelName: "Hijacked",
      updatedAt: pastDate(500),
    })
  );
});

test("Stories and StoryComments: 60s max cap, likes, comments, and cross-user isolation", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const created = pastDate(10000);

  // Empty list allowed for owner, denied for other user
  await assertSucceeds(aliceDb.collection("users").doc(ALICE_UID).collection("stories").get());
  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("stories").get());

  // Valid 60s video story
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("stories").doc("st_60").set({
      userId: ALICE_UID,
      mediaUri: "content://media/picker/0/video/200",
      mediaType: "VIDEO",
      caption: "Behind the scenes clip",
      durationSeconds: 60,
      likesCount: 0,
      liked: false,
      createdAt: created,
      updatedAt: created,
    })
  );

  // Reject 61s video story
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("stories").doc("st_61").set({
      userId: ALICE_UID,
      mediaUri: "content://media/picker/0/video/201",
      mediaType: "VIDEO",
      caption: "Too long",
      durationSeconds: 61,
      likesCount: 0,
      liked: false,
      createdAt: created,
      updatedAt: created,
    })
  );

  // Valid like update
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("stories").doc("st_60").update({
      liked: true,
      likesCount: 1,
      updatedAt: pastDate(1000),
    })
  );

  // Cross-user read & delete denied
  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("stories").doc("st_60").get());
  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("stories").doc("st_60").delete());

  // Story comments CRUD
  const commentsRef = aliceDb.collection("users").doc(ALICE_UID).collection("stories").doc("st_60").collection("comments");
  await assertSucceeds(
    commentsRef.doc("sc_01").set({
      userId: ALICE_UID,
      storyId: "st_60",
      authorName: "Alice Creates",
      authorHandle: "@alicecreates",
      text: "Love this shot!",
      createdAt: created,
      updatedAt: created,
    })
  );
  await assertFails(
    commentsRef.doc("sc_bad").set({
      userId: ALICE_UID,
      storyId: "wrong_story",
      authorName: "Alice Creates",
      authorHandle: "@alicecreates",
      text: "Mismatch",
      createdAt: created,
      updatedAt: created,
    })
  );
  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).collection("stories").doc("st_60").collection("comments").get()
  );
  await assertSucceeds(commentsRef.doc("sc_01").delete());
});


