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

test("Unauthenticated users cannot read or write any collection", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  const now = new Date(Date.now() - 1000);

  await assertFails(unauthDb.collection("users").doc(ALICE_UID).collection("products").get());
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).collection("faqs").get());
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).collection("conversations").get());
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).collection("supportTickets").get());
  await assertFails(
    unauthDb.collection("users").doc(ALICE_UID).collection("products").doc("p1").set({
      name: "Test",
      price: 100,
      currency: "INR",
      available: true,
      createdAt: now,
      updatedAt: now,
    })
  );
});

test("Business profile CRUD and cross-user isolation", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const now = new Date(Date.now() - 2000);

  const profileRef = aliceDb.collection("users").doc(ALICE_UID).collection("settings").doc("business");
  await assertSucceeds(
    profileRef.set({
      businessName: "Malabar Roasters",
      tagline: "Fresh coffee delivered across Kerala",
      supportPhone: "+91 9876543210",
      supportEmail: "hello@malabar.example",
      defaultLanguage: "ENGLISH",
      createdAt: now,
      updatedAt: now,
    })
  );

  await assertSucceeds(
    profileRef.update({
      tagline: "Serving Kochi & Calicut daily",
      defaultLanguage: "MANGLISH",
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Reject invalid settingId
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("settings").doc("other").set({
      businessName: "Test",
      defaultLanguage: "ENGLISH",
      createdAt: now,
      updatedAt: now,
    })
  );

  // Cross-user denied
  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).collection("settings").doc("business").get()
  );
});

test("Products CRUD, partial update, shadow field & bounds checks", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const created = new Date(Date.now() - 5000);

  const products = aliceDb.collection("users").doc(ALICE_UID).collection("products");
  // Empty list allowed
  await assertSucceeds(products.get());

  // Valid create (no @DocumentId `id` field)
  await assertSucceeds(
    products.doc("prod_1").set({
      name: "Filter Coffee Powder",
      price: 349.5,
      currency: "INR",
      category: "Beverages",
      description: "Rich Wayanad Arabica blend",
      available: true,
      createdAt: created,
      updatedAt: created,
    })
  );

  // Partial update
  await assertSucceeds(
    products.doc("prod_1").update({
      price: 399.0,
      available: false,
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Reject ghost field / @DocumentId `id`
  await assertFails(
    products.doc("prod_2").set({
      id: "prod_2",
      name: "Bad Item",
      price: 100,
      currency: "INR",
      available: true,
      createdAt: created,
      updatedAt: created,
    })
  );

  // Reject negative price & future timestamp
  await assertFails(
    products.doc("prod_3").set({
      name: "Negative Price",
      price: -10,
      currency: "INR",
      available: true,
      createdAt: created,
      updatedAt: created,
    })
  );
  await assertFails(
    products.doc("prod_4").set({
      name: "Future Time",
      price: 10,
      currency: "INR",
      available: true,
      createdAt: new Date(Date.now() + 60000),
      updatedAt: created,
    })
  );

  // Reject createdAt mutation
  await assertFails(
    products.doc("prod_1").update({
      createdAt: new Date(Date.now() - 1000),
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Cross-user access denied
  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("products").get());
  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("products").doc("prod_1").delete());
});

test("FAQs CRUD and language enum validation", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const now = new Date(Date.now() - 3000);
  const faqs = aliceDb.collection("users").doc(ALICE_UID).collection("faqs");

  await assertSucceeds(
    faqs.doc("faq_1").set({
      question: "Delivery ethra divasam edukum?",
      answer: "Kerala-il 2-3 working daysil delivery cheyyum.",
      language: "MANGLISH",
      createdAt: now,
      updatedAt: now,
    })
  );

  await assertSucceeds(
    faqs.doc("faq_1").update({
      answer: "Kochi-il same day delivery undu.",
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Invalid language rejected
  await assertFails(
    faqs.doc("faq_2").set({
      question: "Q",
      answer: "A",
      language: "SPANISH",
      createdAt: now,
      updatedAt: now,
    })
  );
});

test("Conversations and messages subcollection rules", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const now = new Date(Date.now() - 3000);

  const convRef = aliceDb.collection("users").doc(ALICE_UID).collection("conversations").doc("conv_1");
  await assertSucceeds(
    convRef.set({
      title: "Delivery inquiry",
      lastMessage: "Namaskaram! How can I help?",
      language: "MALAYALAM",
      messageCount: 1,
      createdAt: now,
      updatedAt: now,
    })
  );

  const msgRef = convRef.collection("messages").doc("msg_1");
  await assertSucceeds(
    msgRef.set({
      sender: "USER",
      text: "ഡെലിവറി എത്ര ദിവസം എടുക്കും?",
      language: "MALAYALAM",
      createdAt: now,
    })
  );

  // Messages are immutable (update denied)
  await assertFails(msgRef.update({ text: "Tampered" }));

  // Cross-user list denied
  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).collection("conversations").doc("conv_1").collection("messages").get()
  );

  await assertSucceeds(convRef.collection("messages").get());
  await assertSucceeds(convRef.update({ lastMessage: "2-3 days delivery", messageCount: 2, updatedAt: new Date(Date.now() - 500) }));
});

test("Human support tickets enforce OPEN initial status and terminal RESOLVED locking", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const now = new Date(Date.now() - 4000);

  const tickets = aliceDb.collection("users").doc(ALICE_UID).collection("supportTickets");

  // Cannot create directly as RESOLVED
  await assertFails(
    tickets.doc("t_bad").set({
      subject: "Skipped state",
      message: "Need help",
      customerName: "Anand",
      contactInfo: "9999999999",
      preferredLanguage: "ENGLISH",
      status: "RESOLVED",
      createdAt: now,
      updatedAt: now,
    })
  );

  await assertSucceeds(
    tickets.doc("t_1").set({
      subject: "Order #102 delayed",
      message: "Ente order ithuvare vannilla.",
      customerName: "Nadeem",
      contactInfo: "+91 9876543210",
      preferredLanguage: "MANGLISH",
      status: "OPEN",
      conversationId: "conv_1",
      createdAt: now,
      updatedAt: now,
    })
  );

  // Advance OPEN -> IN_PROGRESS -> RESOLVED
  await assertSucceeds(
    tickets.doc("t_1").update({
      status: "IN_PROGRESS",
      agentNote: "Checking with courier partner",
      updatedAt: new Date(Date.now() - 1000),
    })
  );
  await assertSucceeds(
    tickets.doc("t_1").update({
      status: "RESOLVED",
      agentNote: "Delivered and confirmed with customer",
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Terminal RESOLVED state rejects further updates
  await assertFails(
    tickets.doc("t_1").update({
      status: "OPEN",
      updatedAt: new Date(Date.now() - 100),
    })
  );

  // Cross-user denied
  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("supportTickets").get());
});
