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

function pastDate(msOffset = 2000) {
  return new Date(Date.now() - msOffset);
}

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

test("Unauthenticated user: denied across all study mission collections", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).collection("plans").get());
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).collection("subjects").get());
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).collection("dailyTasks").get());
  await assertFails(
    unauthDb.collection("users").doc(ALICE_UID).collection("plans").doc("plan_1").set({
      userId: ALICE_UID,
      examGoal: "UPSC",
      title: "UPSC 2027",
      durationType: "ONE_YEAR",
      durationDays: 365,
      startDate: "2026-11-28",
      examDate: "2027-11-28",
      dailyStudyHoursTarget: 8,
      active: true,
      createdAt: pastDate(),
      updatedAt: pastDate(),
    })
  );
});

test("Cross-user isolation: Alice cannot read, list, update, or delete Bob's study data", async () => {
  const created = pastDate(10000);
  await testEnv.withSecurityRulesDisabled(async (context) => {
    const db = context.firestore();
    await db.collection("users").doc(BOB_UID).collection("plans").doc("bob_plan").set({
      userId: BOB_UID,
      examGoal: "MPPSC",
      title: "MPPSC Plan",
      durationType: "ONE_YEAR",
      durationDays: 365,
      startDate: "2026-11-28",
      examDate: "2027-11-28",
      dailyStudyHoursTarget: 6,
      active: true,
      createdAt: created,
      updatedAt: created,
    });
    await db.collection("users").doc(BOB_UID).collection("dailyTasks").doc("bob_task").set({
      userId: BOB_UID,
      date: "2026-11-28",
      startTime: "06:00",
      endTime: "08:00",
      title: "Polity",
      subjectName: "Polity",
      taskType: "STUDY",
      priority: "HIGH",
      plannedMinutes: 120,
      completed: false,
      reschedulesCount: 0,
      createdAt: created,
      updatedAt: created,
    });
  });

  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  await assertFails(aliceDb.collection("users").doc(BOB_UID).collection("plans").get());
  await assertFails(aliceDb.collection("users").doc(BOB_UID).collection("plans").doc("bob_plan").get());
  await assertFails(
    aliceDb.collection("users").doc(BOB_UID).collection("dailyTasks").doc("bob_task").update({
      completed: true,
      updatedAt: pastDate(),
    })
  );
  await assertFails(aliceDb.collection("users").doc(BOB_UID).collection("dailyTasks").doc("bob_task").delete());
});

test("StudyPlan: valid create, list, partial update, and security rejections", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const created = pastDate(10000);
  const plansCol = aliceDb.collection("users").doc(ALICE_UID).collection("plans");

  await assertSucceeds(
    plansCol.doc("plan_1").set({
      userId: ALICE_UID,
      examGoal: "UPSC",
      title: "UPSC CSE Mission",
      durationType: "TWO_YEARS",
      durationDays: 730,
      startDate: "2026-11-28",
      examDate: "2028-11-28",
      dailyStudyHoursTarget: 8.5,
      active: true,
      aiRoadmapSummary: "Balanced 2-year roadmap",
      weeklyTargets: ["Week 1: NCERT Polity"],
      monthlyTargets: ["Month 1: Foundation"],
      yearlyTargets: ["Year 1: Core GS"],
      createdAt: created,
      updatedAt: created,
    })
  );

  await assertSucceeds(plansCol.get());

  await assertSucceeds(
    plansCol.doc("plan_1").update({
      dailyStudyHoursTarget: 9.0,
      updatedAt: pastDate(),
    })
  );

  // Reject ghost field, future timestamp, and createdAt mutation
  await assertFails(
    plansCol.doc("plan_2").set({
      id: "plan_2",
      userId: ALICE_UID,
      examGoal: "SSC",
      title: "SSC",
      durationType: "SIX_MONTHS",
      durationDays: 180,
      startDate: "2026-11-28",
      examDate: "2027-05-28",
      dailyStudyHoursTarget: 6,
      active: true,
      createdAt: created,
      updatedAt: created,
    })
  );

  await assertFails(
    plansCol.doc("plan_1").update({
      createdAt: pastDate(500),
      updatedAt: pastDate(),
    })
  );

  await assertFails(
    plansCol.doc("plan_1").update({
      updatedAt: new Date(Date.now() + 60000),
    })
  );
});

test("Subjects & Chapters: valid create, update, delete, and bounded validation", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const created = pastDate(10000);
  const subjectsCol = aliceDb.collection("users").doc(ALICE_UID).collection("subjects");
  const chaptersCol = aliceDb.collection("users").doc(ALICE_UID).collection("chapters");

  await assertSucceeds(
    subjectsCol.doc("sub_1").set({
      userId: ALICE_UID,
      planId: "plan_1",
      name: "Physics",
      colorHex: 0xFF38BDF8,
      targetDays: 30,
      dailyHoursAllocated: 2.5,
      deadlineDate: "2026-12-28",
      priority: "HIGH",
      createdAt: created,
      updatedAt: created,
    })
  );

  await assertSucceeds(
    chaptersCol.doc("chap_1").set({
      userId: ALICE_UID,
      subjectId: "sub_1",
      subjectName: "Physics",
      title: "Chapter 1: Mechanics",
      topicsCount: 6,
      topicsCompleted: 2,
      topicNames: ["Kinematics", "Laws of Motion"],
      estimatedDays: 7,
      dailyHours: 2.0,
      deadlineDate: "2026-12-05",
      revisionDate: "2026-12-06",
      testDate: "2026-12-08",
      status: "IN_PROGRESS",
      revisionStage: 1,
      createdAt: created,
      updatedAt: created,
    })
  );

  await assertSucceeds(
    chaptersCol.doc("chap_1").update({
      topicsCompleted: 6,
      status: "COMPLETED",
      updatedAt: pastDate(),
    })
  );

  // topicsCompleted > topicsCount must fail
  await assertFails(
    chaptersCol.doc("chap_1").update({
      topicsCompleted: 10,
      updatedAt: pastDate(),
    })
  );

  await assertSucceeds(chaptersCol.doc("chap_1").delete());
});

test("DailyTasks, StudyLogs, Goals, Revisions, TestResults: valid Kotlin-mirrored writes and checks", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const created = pastDate(10000);
  const userDoc = aliceDb.collection("users").doc(ALICE_UID);

  await assertSucceeds(
    userDoc.collection("dailyTasks").doc("task_1").set({
      userId: ALICE_UID,
      date: "2026-11-28",
      startTime: "06:00",
      endTime: "08:00",
      title: "Physics - Mechanics",
      subjectId: "sub_1",
      subjectName: "Physics",
      chapterId: "chap_1",
      taskType: "STUDY",
      priority: "HIGH",
      plannedMinutes: 120,
      completed: false,
      reschedulesCount: 0,
      createdAt: created,
      updatedAt: created,
    })
  );

  await assertSucceeds(
    userDoc.collection("dailyTasks").doc("task_1").update({
      completed: true,
      updatedAt: pastDate(),
    })
  );

  await assertSucceeds(
    userDoc.collection("studyLogs").doc("log_1").set({
      userId: ALICE_UID,
      date: "2026-11-28",
      subjectId: "sub_1",
      subjectName: "Physics",
      durationMinutes: 95,
      notes: "Completed Kinematics problems",
      createdAt: created,
      updatedAt: created,
    })
  );

  await assertSucceeds(
    userDoc.collection("goals").doc("goal_1").set({
      userId: ALICE_UID,
      title: "Complete Physics in 30 days",
      category: "SUBJECT",
      subjectId: "sub_1",
      targetDays: 30,
      deadlineDate: "2026-12-28",
      progressPercent: 45,
      completed: false,
      createdAt: created,
      updatedAt: created,
    })
  );

  await assertSucceeds(
    userDoc.collection("revisions").doc("rev_1").set({
      userId: ALICE_UID,
      chapterId: "chap_1",
      chapterTitle: "Mechanics",
      subjectName: "Physics",
      stage: "FIRST",
      scheduledDate: "2026-11-29",
      completed: false,
      createdAt: created,
      updatedAt: created,
    })
  );

  await assertSucceeds(
    userDoc.collection("testResults").doc("test_1").set({
      userId: ALICE_UID,
      subjectId: "sub_1",
      subjectName: "Physics",
      testTitle: "Mechanics Unit Test 1",
      testDate: "2026-11-28",
      scoredMarks: 82.5,
      totalMarks: 100.0,
      percentage: 82.5,
      notes: "Strong in kinematics",
      createdAt: created,
      updatedAt: created,
    })
  );

  // Reject scoredMarks > totalMarks
  await assertFails(
    userDoc.collection("testResults").doc("test_bad").set({
      userId: ALICE_UID,
      subjectName: "Physics",
      testTitle: "Bad Score",
      testDate: "2026-11-28",
      scoredMarks: 110,
      totalMarks: 100,
      percentage: 100,
      createdAt: created,
      updatedAt: created,
    })
  );
});
