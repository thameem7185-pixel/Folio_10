const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const ALICE_UID = "alice_student_10";
const BOB_UID = "bob_student_10";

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

test("Unauthenticated user cannot read or write notes or testResults", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).collection("notes").get());
  await assertFails(
    unauthDb.collection("users").doc(ALICE_UID).collection("notes").doc("note_1").set({
      userId: ALICE_UID,
      title: "Ohm's Law",
      subject: "Science",
      chapter: "Electricity",
      formula: "V = I * R",
      content: "Potential difference is directly proportional to current.",
      aiGenerated: false,
      createdAt: new Date(Date.now() - 1000),
      updatedAt: new Date(Date.now() - 1000),
    })
  );
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).collection("testResults").get());
});

test("Authenticated owner: valid Kotlin StudyNote create, update, list, and delete succeed", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const created = new Date(Date.now() - 10000);

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("notes").doc("note_1").set({
      userId: ALICE_UID,
      title: "Quadratic Formula",
      subject: "Mathematics",
      chapter: "Quadratic Equations",
      formula: "x = (-b ± √(b² - 4ac)) / 2a",
      content: "Used to find roots of ax^2 + bx + c = 0.",
      aiGenerated: true,
      createdAt: created,
      updatedAt: created,
    })
  );

  // List matches repository observeNotes()
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("notes").get()
  );

  // Partial update preserving createdAt and userId
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("notes").doc("note_1").update({
      title: "Quadratic Formula & Discriminant",
      subject: "Mathematics",
      chapter: "Quadratic Equations",
      formula: "D = b² - 4ac",
      content: "If D > 0, two distinct real roots exist.",
      aiGenerated: false,
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Delete note
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("notes").doc("note_1").delete()
  );
});

test("StudyNote rejects ghost fields, @DocumentId id field, immutable createdAt change, and invalid subject", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const created = new Date(Date.now() - 10000);

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("notes").doc("note_1").set({
      userId: ALICE_UID,
      title: "Acids & Bases",
      subject: "Science",
      chapter: "Acids, Bases and Salts",
      formula: "HCl + NaOH -> NaCl + H2O",
      content: "Neutralization reaction.",
      aiGenerated: false,
      createdAt: created,
      updatedAt: created,
    })
  );

  // Reject @DocumentId 'id' inside payload
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("notes").doc("note_2").set({
      id: "note_2",
      userId: ALICE_UID,
      title: "Bad Note",
      subject: "Science",
      chapter: "Metals",
      formula: "",
      content: "Body",
      aiGenerated: false,
      createdAt: created,
      updatedAt: created,
    })
  );

  // Reject ghost field
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("notes").doc("note_3").set({
      userId: ALICE_UID,
      title: "Ghost",
      subject: "Science",
      chapter: "Metals",
      formula: "",
      content: "Body",
      aiGenerated: false,
      isAdmin: true,
      createdAt: created,
      updatedAt: created,
    })
  );

  // Reject immutable createdAt modification
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("notes").doc("note_1").update({
      createdAt: new Date(Date.now() - 500),
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Reject invalid subject enum
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("notes").doc("note_4").set({
      userId: ALICE_UID,
      title: "Invalid",
      subject: "Astrophysics",
      chapter: "Space",
      formula: "",
      content: "Body",
      aiGenerated: false,
      createdAt: created,
      updatedAt: created,
    })
  );

  // Reject future timestamp
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("notes").doc("note_5").set({
      userId: ALICE_UID,
      title: "Future",
      subject: "Science",
      chapter: "Light",
      formula: "1/f = 1/v + 1/u",
      content: "Mirror formula",
      aiGenerated: false,
      createdAt: new Date(Date.now() + 60000),
      updatedAt: new Date(Date.now() + 60000),
    })
  );
});

test("Cross-user isolation: Bob cannot read, list, update, or delete Alice's notes or testResults", async () => {
  await testEnv.withSecurityRulesDisabled(async (context) => {
    const adminDb = context.firestore();
    await adminDb.collection("users").doc(ALICE_UID).collection("notes").doc("alice_note").set({
      userId: ALICE_UID,
      title: "Alice's Secret Note",
      subject: "Science",
      chapter: "Electricity",
      formula: "P = V * I",
      content: "Electric power.",
      aiGenerated: false,
      createdAt: new Date(Date.now() - 10000),
      updatedAt: new Date(Date.now() - 10000),
    });
    await adminDb.collection("users").doc(ALICE_UID).collection("testResults").doc("alice_res").set({
      userId: ALICE_UID,
      subject: "Mathematics",
      topic: "Trigonometry",
      difficulty: "Board Standard",
      score: 8,
      totalQuestions: 10,
      percentage: 80,
      createdAt: new Date(Date.now() - 10000),
    });
  });

  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("notes").get());
  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("notes").doc("alice_note").get());
  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).collection("notes").doc("alice_note").update({ title: "Hijacked" })
  );
  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("notes").doc("alice_note").delete());
  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("testResults").get());
  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("testResults").doc("alice_res").get());
});

test("TestResult create, list, immutability, and bounds enforcement", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const created = new Date(Date.now() - 1000);

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("testResults").doc("res_1").set({
      userId: ALICE_UID,
      subject: "Science",
      topic: "Chemical Reactions and Equations",
      difficulty: "Board Standard",
      score: 9,
      totalQuestions: 10,
      percentage: 90,
      createdAt: created,
    })
  );

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("testResults").get()
  );

  // Updates to testResults are forbidden (immutable score log)
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("testResults").doc("res_1").update({
      score: 10,
      percentage: 100,
    })
  );

  // Score cannot exceed totalQuestions
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("testResults").doc("res_2").set({
      userId: ALICE_UID,
      subject: "Science",
      topic: "Light",
      difficulty: "Basics",
      score: 11,
      totalQuestions: 10,
      percentage: 110,
      createdAt: created,
    })
  );
});
