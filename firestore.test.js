const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const ALICE_UID = "alice_matn_123";
const BOB_UID = "bob_matn_456";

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

test("Unauthenticated user cannot read or write any Matn collection", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  await assertFails(unauthDb.collection("novels").where("published", "==", true).get());
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).get());
  await assertFails(
    unauthDb.collection("users").doc(ALICE_UID).collection("reader_notes").doc("n1").set({
      userId: ALICE_UID,
      novelId: "novel_1",
      novelTitle: "مخطوطة",
      chapterNumber: 1,
      tag: "نظرية",
      content: "ملاحظة",
      createdAt: new Date(Date.now() - 1000),
      updatedAt: new Date(Date.now() - 1000),
    })
  );
});

test("User profile, reader notes, and QuickDraft writer ideas enforce owner isolation", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const ts = new Date(Date.now() - 5000);

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).set({
      userId: ALICE_UID,
      penName: "كرم الشيخ",
      role: "both",
      darkMode: true,
      bio: "روائي وقارئ",
      minorSafetyMode: false,
      birthYear: 1998,
      wordsWritten: 0,
      chaptersRead: 0,
      points: 0,
      reputation: 0,
      createdAt: ts,
      updatedAt: ts,
    })
  );

  await assertFails(bobDb.collection("users").doc(ALICE_UID).get());

  await assertFails(aliceDb.collection("users").doc(ALICE_UID).update({
    points: 9999,
    wordsWritten: 50000,
    updatedAt: new Date(Date.now() - 1000),
  }));

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("writer_ideas").doc("idea_1").set({
      userId: ALICE_UID,
      title: "مشهد البوابة",
      content: "مسودة سريعة لمشهد الافتتاح",
      folder: "أفكار",
      tags: "غموض",
      converted: false,
      createdAt: ts,
      updatedAt: ts,
    })
  );

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("reading_progress").doc("novel_1").set({
      userId: ALICE_UID,
      novelId: "novel_1",
      chapterNumber: 3,
      updatedAt: ts,
    })
  );

  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("reading_progress").get());
  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("writer_ideas").get());

  await assertSucceeds(aliceDb.collection("leaderboard").doc(ALICE_UID).set({
    userId: ALICE_UID, penName: "كرم الشيخ", role: "both", wordsWritten: 0,
    chaptersRead: 0, points: 0, publicVisible: true, createdAt: ts, updatedAt: ts,
  }));
  await assertFails(aliceDb.collection("leaderboard").doc(ALICE_UID).update({
    points: 100000, updatedAt: new Date(Date.now() - 1000),
  }));
});

test("Novels, reviews (no self-rating), and anti-shadow checks work properly", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const ts = new Date(Date.now() - 5000);

  await assertSucceeds(
    aliceDb.collection("novels").doc("novel_1").set({
      authorId: ALICE_UID,
      authorName: "كرم",
      title: "ظلال الأندلس",
      synopsis: "رحلة بحث عن مخطوطة نادرة",
      workType: "رواية",
      genre: "تاريخي",
      genres: ["تاريخي", "غموض وتحقيق"],
      customTags: "الأندلس، مخطوطات",
      ageRating: "teen",
      status: "مستمرة",
      coverKey: "andalus_night",
      downloadPolicy: "both",
      published: true,
      antiCopyProtected: true,
      wordCount: 500,
      chapterCount: 1,
      likesCount: 0,
      ratingSum: 0,
      ratingCount: 0,
      hasAudioNarration: false,
      createdAt: ts,
      updatedAt: ts,
    })
  );

  // A published chapter must remain hidden while its parent novel is unpublished.
  await aliceDb.collection("novels").doc("novel_private").set({
    authorId: ALICE_UID, authorName: "كرم", title: "مخطوطة خاصة", synopsis: "",
    genre: "أدب", coverKey: "private_cover", published: false,
    antiCopyProtected: false, wordCount: 20, chapterCount: 1, likesCount: 0,
    createdAt: ts, updatedAt: ts,
  });
  await aliceDb.collection("novels").doc("novel_private").collection("chapters").doc("chapter_1").set({
    novelId: "novel_private", authorId: ALICE_UID, chapterNumber: 1,
    title: "الفصل الأول", content: "نص الفصل الخاص", published: true,
    antiCopyProtected: false, wordCount: 20, createdAt: ts, updatedAt: ts,
  });
  await assertSucceeds(aliceDb.collection("novels").doc("novel_private").collection("chapters").doc("chapter_1").get());
  await assertFails(bobDb.collection("novels").doc("novel_private").collection("chapters").doc("chapter_1").get());

  // A like and its counter increment must be one atomic operation.
  const likeBatch = bobDb.batch();
  const novelRef = bobDb.collection("novels").doc("novel_1");
  likeBatch.set(novelRef.collection("likes").doc(BOB_UID), {
    userId: BOB_UID,
    novelId: "novel_1",
    createdAt: new Date(Date.now() - 1000),
  });
  likeBatch.update(novelRef, {
    likesCount: 1,
    updatedAt: new Date(Date.now() - 1000),
  });
  await assertSucceeds(likeBatch.commit());

  // A second like from the same user, or a naked counter increment, is rejected.
  const repeatedLikeBatch = bobDb.batch();
  repeatedLikeBatch.set(novelRef.collection("likes").doc(BOB_UID), {
    userId: BOB_UID,
    novelId: "novel_1",
    createdAt: new Date(Date.now() - 500),
  });
  repeatedLikeBatch.update(novelRef, {
    likesCount: 2,
    updatedAt: new Date(Date.now() - 500),
  });
  await assertFails(repeatedLikeBatch.commit());

  await assertFails(novelRef.update({
    likesCount: 2,
    updatedAt: new Date(Date.now() - 500),
  }));

  // The author cannot like their own work.
  const authorLikeBatch = aliceDb.batch();
  const authorNovelRef = aliceDb.collection("novels").doc("novel_1");
  authorLikeBatch.set(authorNovelRef.collection("likes").doc(ALICE_UID), {
    userId: ALICE_UID,
    novelId: "novel_1",
    createdAt: new Date(Date.now() - 500),
  });
  authorLikeBatch.update(authorNovelRef, {
    likesCount: 2,
    updatedAt: new Date(Date.now() - 500),
  });
  await assertFails(authorLikeBatch.commit());

  // Author cannot review own novel (anti-cheat)
  await assertFails(
    aliceDb.collection("novels").doc("novel_1").collection("reviews").doc(ALICE_UID).set({
      novelId: "novel_1",
      reviewerId: ALICE_UID,
      reviewerName: "كرم",
      stars: 5,
      reviewText: "تقييم ذاتي",
      createdAt: ts,
      updatedAt: ts,
    })
  );

  // A review and its aggregate update must be committed atomically.
  const reviewBatch = bobDb.batch();
  reviewBatch.set(novelRef.collection("reviews").doc(BOB_UID), {
    novelId: "novel_1",
    reviewerId: BOB_UID,
    reviewerName: "سليم",
    stars: 5,
    reviewText: "عمل أدبي بديع متماسك الحبكة.",
    createdAt: ts,
    updatedAt: ts,
  });
  reviewBatch.update(novelRef, {
    ratingSum: 5,
    ratingCount: 1,
    updatedAt: ts,
  });
  await assertSucceeds(reviewBatch.commit());

  // A direct rating-counter change without a matching review is rejected.
  await assertFails(novelRef.update({
    ratingSum: 10,
    ratingCount: 2,
    updatedAt: new Date(Date.now() - 1000),
  }));

  const reviewRef = novelRef.collection("reviews").doc(BOB_UID);
  await assertFails(reviewRef.delete());
  const deleteReviewBatch = bobDb.batch();
  deleteReviewBatch.delete(reviewRef);
  deleteReviewBatch.update(novelRef, {
    ratingSum: 0, ratingCount: 0, updatedAt: new Date(Date.now() - 1000),
  });
  await assertSucceeds(deleteReviewBatch.commit());

  // Re-creating a deleted review is allowed only with a fresh matching aggregate.
  const recreateReviewBatch = bobDb.batch();
  recreateReviewBatch.set(reviewRef, {
    novelId: "novel_1", reviewerId: BOB_UID, reviewerName: "سليم", stars: 3,
    reviewText: "تقييم محدث بعد الحذف.", createdAt: ts, updatedAt: ts,
  });
  recreateReviewBatch.update(novelRef, {
    ratingSum: 3, ratingCount: 1, updatedAt: new Date(Date.now() - 500),
  });
  await assertSucceeds(recreateReviewBatch.commit());

  // Reject ghost field `id`
  await assertFails(
    aliceDb.collection("novels").doc("novel_2").set({
      id: "novel_2",
      authorId: ALICE_UID,
      authorName: "كرم",
      title: "مرفوضة",
      synopsis: "نص",
      genre: "أدب",
      coverKey: "desert_ink",
      published: false,
      antiCopyProtected: false,
      wordCount: 0,
      chapterCount: 0,
      likesCount: 0,
      createdAt: ts,
      updatedAt: ts,
    })
  );
});

test("Direct messages isolate participants and live chat + raise-hand obey session scope", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const charlieDb = testEnv.authenticatedContext("charlie_789").firestore();
  const ts = new Date(Date.now() - 2000);
  const threadId = `${ALICE_UID}_${BOB_UID}`;

  await assertSucceeds(
    aliceDb.collection("dm_threads").doc(threadId).collection("messages").doc("dm_1").set({
      threadId,
      participantIds: [ALICE_UID, BOB_UID],
      senderId: ALICE_UID,
      senderName: "كرم",
      recipientId: BOB_UID,
      body: "مرحباً، أعجبتني مراجعتك!",
      createdAt: ts,
    })
  );

  await assertSucceeds(
    bobDb.collection("dm_threads").doc(threadId).collection("messages").where("participantIds", "array-contains", BOB_UID).get()
  );

  await assertFails(
    charlieDb.collection("dm_threads").doc(threadId).collection("messages").doc("dm_1").get()
  );
  await assertFails(
    charlieDb.collection("dm_threads").doc(threadId).collection("messages").get()
  );
  await assertFails(
    aliceDb.collection("dm_threads").doc("wrong_thread").collection("messages").doc("dm_bad").set({
      threadId: "wrong_thread",
      participantIds: [ALICE_UID, BOB_UID],
      senderId: ALICE_UID,
      senderName: "كرم",
      recipientId: BOB_UID,
      body: "معرّف محادثة غير مشتق من الطرفين",
      createdAt: ts,
    })
  );

  await assertFails(
    charlieDb.collection("dm_threads").doc(threadId).collection("messages").doc("dm_2").set({
      threadId,
      participantIds: [ALICE_UID, BOB_UID],
      senderId: "charlie_789",
      senderName: "شارلي",
      recipientId: BOB_UID,
      body: "تسلل",
      createdAt: ts,
    })
  );

  await assertFails(
    aliceDb.collection("communities").doc("community_1").collection("messages").doc("pinned_by_member").set({
      communityId: "community_1", senderId: ALICE_UID, senderName: "كرم",
      body: "محاولة تثبيت ذاتي", pinned: true, visibility: "public", createdAt: ts,
    })
  );

  await assertSucceeds(
    aliceDb.collection("live_tuner_sessions").doc("live_1").collection("chat").doc("c1").set({
      sessionId: "live_1",
      senderId: ALICE_UID,
      senderName: "كرم",
      body: "رفع اليد للمشاركة",
      raiseHandSignal: true,
      createdAt: ts,
    })
  );

  // Live counters must be tied to one immutable per-user record.
  await assertSucceeds(
    aliceDb.collection("live_tuner_sessions").doc("live_1").set({
      hostId: ALICE_UID,
      hostName: "كرم",
      novelTitle: "جلسة مباشرة",
      frequencyLabel: "LIVE",
      ambientPreset: "rain",
      listenersCount: 0,
      raisedHandsCount: 0,
      ratingSum: 0,
      ratingCount: 0,
      liveActive: true,
      createdAt: ts,
      updatedAt: ts,
    })
  );
  const liveRef = bobDb.collection("live_tuner_sessions").doc("live_1");

  const listenerBatch = bobDb.batch();
  listenerBatch.set(liveRef.collection("listeners").doc(BOB_UID), {
    userId: BOB_UID, sessionId: "live_1", createdAt: ts,
  });
  listenerBatch.update(liveRef, { listenersCount: 1, updatedAt: ts });
  await assertSucceeds(listenerBatch.commit());

  const duplicateListenerBatch = bobDb.batch();
  duplicateListenerBatch.set(liveRef.collection("listeners").doc(BOB_UID), {
    userId: BOB_UID, sessionId: "live_1", createdAt: ts,
  });
  duplicateListenerBatch.update(liveRef, { listenersCount: 2, updatedAt: ts });
  await assertFails(duplicateListenerBatch.commit());

  const handBatch = bobDb.batch();
  handBatch.set(liveRef.collection("raised_hands").doc(BOB_UID), {
    userId: BOB_UID, sessionId: "live_1", createdAt: ts,
  });
  handBatch.update(liveRef, { raisedHandsCount: 1, updatedAt: ts });
  await assertSucceeds(handBatch.commit());

  const ratingBatch = bobDb.batch();
  ratingBatch.set(liveRef.collection("ratings").doc(BOB_UID), {
    userId: BOB_UID, sessionId: "live_1", stars: 4, createdAt: ts,
  });
  ratingBatch.update(liveRef, { ratingSum: 4, ratingCount: 1, updatedAt: ts });
  await assertSucceeds(ratingBatch.commit());

  await assertFails(liveRef.update({
    ratingSum: 8, ratingCount: 2, updatedAt: ts,
  }));

  await assertSucceeds(
    aliceDb.collection("live_tuner_sessions").doc("sched_1").set({
      hostId: ALICE_UID,
      hostName: "كرم",
      novelTitle: "أمسية مجدولة",
      frequencyLabel: "LIVE",
      ambientPreset: "rain",
      listenersCount: 0,
      liveActive: false,
      scheduledAtMillis: Date.now() + 3600000,
      createdAt: ts,
      updatedAt: ts,
    })
  );

  await assertSucceeds(
    bobDb.collection("live_tuner_sessions").where("scheduledAtMillis", ">", 0).get()
  );
});
