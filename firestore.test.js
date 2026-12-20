const { test, before, after, beforeEach } = require("node:test");
const assert = require("node:assert/strict");
const fs = require("node:fs");
const {
  initializeTestEnvironment,
  assertSucceeds,
  assertFails,
} = require("@firebase/rules-unit-testing");
const {
  doc,
  getDoc,
  getDocs,
  setDoc,
  addDoc,
  updateDoc,
  deleteDoc,
  collection,
  query,
  where,
  serverTimestamp,
  arrayUnion,
  arrayRemove,
  increment,
} = require("firebase/firestore");

const PROJECT_ID = "lubaga-school-rules-test";
const DB_ID = "ai-studio-android-campushu-30787daf-54f9-4d64-a539-defe672c24c0";
const HEAD_UID = "head_uid_1";
const HEAD_EMAIL = "mwaisangoami@gmail.com";
const STUDENT_UID = "student_uid_1";
const STUDENT_EMAIL = "student@lubaga.org";
const OTHER_STUDENT_UID = "student_uid_2";
const OTHER_STUDENT_EMAIL = "other@lubaga.org";
const PARENT_UID = "parent_uid_1";
const PARENT_EMAIL = "parent@lubaga.org";

let testEnv;

function ctx(uid, email, emailVerified = true) {
  return testEnv
    .authenticatedContext(uid, { email, email_verified: emailVerified })
    .firestore(DB_ID);
}

before(async () => {
  testEnv = await initializeTestEnvironment({
    projectId: PROJECT_ID,
    firestore: {
      databaseId: DB_ID,
      rules: fs.readFileSync("firestore.rules", "utf8"),
      host: "127.0.0.1",
      port: 8085,
    },
  });
});

after(async () => {
  if (testEnv) await testEnv.cleanup();
});

beforeEach(async () => {
  await testEnv.clearFirestore();
});

test("unauthenticated users cannot read or write school collections", async () => {
  const unauth = testEnv.unauthenticatedContext().firestore(DB_ID);
  await assertFails(getDocs(collection(unauth, "school_news")));
  await assertFails(getDocs(collection(unauth, "feedback")));
  await assertFails(getDoc(doc(unauth, "learners", "LUB-S01")));
  await assertFails(
    setDoc(doc(unauth, "users", "anon"), {
      ownerUid: "anon",
      schoolId: "LUB-99",
      email: "a@b.com",
      fullName: "Anon",
      role: "STUDENT",
      className: "Form 1",
      createdAt: serverTimestamp(),
      updatedAt: serverTimestamp(),
    })
  );
});

test("non-head cannot escalate role to HEAD on user create", async () => {
  const studentDb = ctx(STUDENT_UID, STUDENT_EMAIL);
  await assertFails(
    setDoc(doc(studentDb, "users", STUDENT_UID), {
      ownerUid: STUDENT_UID,
      schoolId: "HEAD-999",
      email: STUDENT_EMAIL,
      fullName: "Fake Head",
      role: "HEAD",
      className: "Office",
      createdAt: serverTimestamp(),
      updatedAt: serverTimestamp(),
    })
  );

  // Legitimate student profile succeeds
  await assertSucceeds(
    setDoc(doc(studentDb, "users", STUDENT_UID), {
      ownerUid: STUDENT_UID,
      schoolId: "LUB-S01",
      email: STUDENT_EMAIL,
      fullName: "Asha John",
      role: "STUDENT",
      className: "Form 1A",
      createdAt: serverTimestamp(),
      updatedAt: serverTimestamp(),
    })
  );

  // Cross-user PII read denied
  const otherDb = ctx(OTHER_STUDENT_UID, OTHER_STUDENT_EMAIL);
  await assertFails(getDoc(doc(otherDb, "users", STUDENT_UID)));
  await assertFails(getDocs(collection(otherDb, "users")));

  // Self role escalation on update denied
  await assertFails(
    updateDoc(doc(studentDb, "users", STUDENT_UID), {
      role: "HEAD",
      updatedAt: serverTimestamp(),
    })
  );
});

test("Head of School controls learners, timetables, results, and news; others are read-only scoped by email", async () => {
  const headDb = ctx(HEAD_UID, HEAD_EMAIL);
  const studentDb = ctx(STUDENT_UID, STUDENT_EMAIL);
  const parentDb = ctx(PARENT_UID, PARENT_EMAIL);
  const otherDb = ctx(OTHER_STUDENT_UID, OTHER_STUDENT_EMAIL);

  // Student cannot create learner, timetable, result, or news
  await assertFails(
    setDoc(doc(studentDb, "learners", "LUB-S01"), {
      schoolId: "LUB-S01",
      fullName: "Asha John",
      role: "STUDENT",
      className: "Form 1A",
      attendancePercent: 95,
      classRank: "1st",
      learnerEmail: STUDENT_EMAIL,
      parentEmails: [PARENT_EMAIL],
      createdAt: serverTimestamp(),
      updatedAt: serverTimestamp(),
    })
  );

  // Head creates learner
  await assertSucceeds(
    setDoc(doc(headDb, "learners", "LUB-S01"), {
      schoolId: "LUB-S01",
      fullName: "Asha John",
      role: "STUDENT",
      className: "Form 1A",
      attendancePercent: 95,
      classRank: "1st",
      learnerEmail: STUDENT_EMAIL,
      parentEmails: [PARENT_EMAIL],
      createdAt: serverTimestamp(),
      updatedAt: serverTimestamp(),
    })
  );

  // Student & linked parent can read their learner record; unrelated student cannot
  await assertSucceeds(getDoc(doc(studentDb, "learners", "LUB-S01")));
  await assertSucceeds(getDoc(doc(parentDb, "learners", "LUB-S01")));
  await assertSucceeds(
    getDocs(query(collection(parentDb, "learners"), where("parentEmails", "array-contains", PARENT_EMAIL)))
  );
  await assertFails(getDoc(doc(otherDb, "learners", "LUB-S01")));
  await assertFails(getDocs(collection(otherDb, "learners")));

  // Head publishes timetable entry & exam result
  const ttRef = await assertSucceeds(
    addDoc(collection(headDb, "timetables"), {
      ownerSchoolId: "LUB-S01",
      viewerEmails: [STUDENT_EMAIL, PARENT_EMAIL],
      dayOfWeek: 1,
      periodNumber: 1,
      startTime: "08:00",
      endTime: "08:45",
      subject: "Mathematics",
      teacher: "Mr. Musa",
      room: "Room 4",
      entryType: "LESSON",
      accentKey: "blue",
      createdAt: serverTimestamp(),
      updatedAt: serverTimestamp(),
    })
  );

  const resRef = await assertSucceeds(
    addDoc(collection(headDb, "exam_results"), {
      ownerSchoolId: "LUB-S01",
      viewerEmails: [STUDENT_EMAIL, PARENT_EMAIL],
      term: "Term 3",
      subject: "Mathematics",
      subjectCode: "MTH-10",
      score: 86,
      courseworkScore: 26,
      examScore: 60,
      teacher: "Mr. Musa",
      remark: "Excellent analytical work.",
      accentKey: "teal",
      createdAt: serverTimestamp(),
      updatedAt: serverTimestamp(),
    })
  );

  // Scoped reads succeed for student/parent, denied for unrelated student
  await assertSucceeds(
    getDocs(query(collection(studentDb, "timetables"), where("viewerEmails", "array-contains", STUDENT_EMAIL)))
  );
  await assertSucceeds(
    getDocs(query(collection(parentDb, "exam_results"), where("viewerEmails", "array-contains", PARENT_EMAIL)))
  );
  await assertFails(getDoc(doc(otherDb, "timetables", ttRef.id)));
  await assertFails(getDoc(doc(otherDb, "exam_results", resRef.id)));

  // Student/parent cannot modify or delete official records
  await assertFails(updateDoc(doc(studentDb, "timetables", ttRef.id), { subject: "Free Time", updatedAt: serverTimestamp() }));
  await assertFails(deleteDoc(doc(parentDb, "exam_results", resRef.id)));

  // Official news: Head writes, everyone signed in reads
  const newsRef = await assertSucceeds(
    addDoc(collection(headDb, "school_news"), {
      title: "Opening Assembly",
      summary: "Welcome back to Term 3 at Lubaga School.",
      body: "Full assembly begins Monday at 07:30.",
      category: "CIRCULARS",
      audience: "ALL",
      author: "Head of School",
      publishedDate: "Dec 20, 2026",
      eventDate: "Jan 12, 2027",
      venue: "Main Hall",
      imageKey: "",
      pinned: true,
      createdAt: serverTimestamp(),
      updatedAt: serverTimestamp(),
    })
  );
  await assertSucceeds(getDocs(collection(studentDb, "school_news")));
  await assertFails(deleteDoc(doc(studentDb, "school_news", newsRef.id)));
});

test("students and parents can post feedback, upvote, and only Head can moderate status/reply", async () => {
  const headDb = ctx(HEAD_UID, HEAD_EMAIL);
  const studentDb = ctx(STUDENT_UID, STUDENT_EMAIL);
  const parentDb = ctx(PARENT_UID, PARENT_EMAIL);

  // Student posts an idea with OPEN status
  const fbRef = await assertSucceeds(
    addDoc(collection(studentDb, "feedback"), {
      authorUid: STUDENT_UID,
      authorSchoolId: "LUB-S01",
      authorName: "Asha John",
      authorRole: "STUDENT",
      targetType: "BOARD",
      targetId: "",
      feedbackType: "IDEA",
      title: "Science Club",
      message: "Let us start a Friday robotics club.",
      supportCount: 0,
      supporterUids: [],
      status: "OPEN",
      headReply: "",
      createdAt: serverTimestamp(),
      updatedAt: serverTimestamp(),
    })
  );

  // Non-head cannot spoof authorUid or pre-set status/headReply
  await assertFails(
    addDoc(collection(parentDb, "feedback"), {
      authorUid: STUDENT_UID,
      authorSchoolId: "LUB-P01",
      authorName: "Parent",
      authorRole: "PARENT",
      targetType: "BOARD",
      targetId: "",
      feedbackType: "COMMENT",
      title: "",
      message: "Spoofed",
      supportCount: 0,
      supporterUids: [],
      status: "OPEN",
      headReply: "",
      createdAt: serverTimestamp(),
      updatedAt: serverTimestamp(),
    })
  );

  // Parent can upvote once and remove upvote
  await assertSucceeds(
    updateDoc(doc(parentDb, "feedback", fbRef.id), {
      supporterUids: arrayUnion(PARENT_UID),
      supportCount: increment(1),
      updatedAt: serverTimestamp(),
    })
  );
  await assertSucceeds(
    updateDoc(doc(parentDb, "feedback", fbRef.id), {
      supporterUids: arrayRemove(PARENT_UID),
      supportCount: increment(-1),
      updatedAt: serverTimestamp(),
    })
  );

  // Parent cannot moderate status or reply
  await assertFails(
    updateDoc(doc(parentDb, "feedback", fbRef.id), {
      status: "PLANNED",
      headReply: "Approved!",
      updatedAt: serverTimestamp(),
    })
  );

  // Parent cannot delete student's feedback
  await assertFails(deleteDoc(doc(parentDb, "feedback", fbRef.id)));

  // Head can respond & change status
  await assertSucceeds(
    updateDoc(doc(headDb, "feedback", fbRef.id), {
      status: "PLANNED",
      headReply: "Starting next term with Mr. Musa.",
      updatedAt: serverTimestamp(),
    })
  );

  // Author can delete own feedback
  await assertSucceeds(deleteDoc(doc(studentDb, "feedback", fbRef.id)));
});

test("designer can appoint and revoke the real Head of School by Google email", async () => {
  const designerDb = ctx(HEAD_UID, HEAD_EMAIL);
  const realHeadEmail = "mkuu@lubagaschool.org";
  const realHeadDb = ctx("real_head_uid", realHeadEmail);
  const studentDb = ctx(STUDENT_UID, STUDENT_EMAIL);

  // Student cannot appoint themselves as Head
  await assertFails(
    setDoc(doc(studentDb, "head_emails", STUDENT_EMAIL), {
      email: STUDENT_EMAIL,
      label: "Fake Head",
      addedByUid: STUDENT_UID,
      createdAt: serverTimestamp(),
    })
  );

  // Real Head cannot manage school before being appointed
  await assertFails(
    addDoc(collection(realHeadDb, "school_news"), {
      title: "Unauthorized Notice",
      summary: "Should fail",
      body: "Body",
      category: "CIRCULARS",
      audience: "ALL",
      author: "Someone",
      publishedDate: "Dec 20, 2026",
      eventDate: "",
      venue: "",
      imageKey: "",
      pinned: false,
      createdAt: serverTimestamp(),
      updatedAt: serverTimestamp(),
    })
  );

  // Designer appoints real Head of School by lowercase email
  await assertSucceeds(
    setDoc(doc(designerDb, "head_emails", realHeadEmail), {
      email: realHeadEmail,
      label: "Head of School",
      addedByUid: HEAD_UID,
      createdAt: serverTimestamp(),
    })
  );

  // Appointed Head can read own head_emails entry and publish official school news
  await assertSucceeds(getDoc(doc(realHeadDb, "head_emails", realHeadEmail)));
  await assertSucceeds(
    addDoc(collection(realHeadDb, "school_news"), {
      title: "Official Welcome from Mkuu",
      summary: "Real Head now has full control.",
      body: "Published by the appointed Head of School.",
      category: "CIRCULARS",
      audience: "ALL",
      author: "Head of School",
      publishedDate: "Dec 20, 2026",
      eventDate: "",
      venue: "",
      imageKey: "",
      pinned: true,
      createdAt: serverTimestamp(),
      updatedAt: serverTimestamp(),
    })
  );

  // Removing the email immediately revokes Head privileges
  await assertSucceeds(deleteDoc(doc(designerDb, "head_emails", realHeadEmail)));
  await assertFails(
    addDoc(collection(realHeadDb, "school_news"), {
      title: "After Removal",
      summary: "Should fail",
      body: "Body",
      category: "CIRCULARS",
      audience: "ALL",
      author: "Former Head",
      publishedDate: "Dec 20, 2026",
      eventDate: "",
      venue: "",
      imageKey: "",
      pinned: false,
      createdAt: serverTimestamp(),
      updatedAt: serverTimestamp(),
    })
  );
});
