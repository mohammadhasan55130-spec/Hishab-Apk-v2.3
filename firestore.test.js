const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const ALICE_UID = "alice_student_1";
const BOB_UID = "bob_student_2";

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

test("Unauthenticated user cannot read or write any user ledger collection", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  const past = new Date(Date.now() - 1000);

  await assertFails(
    unauthDb.collection("users").doc(ALICE_UID).collection("personal_transactions").get()
  );
  await assertFails(
    unauthDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("personal_transactions")
      .doc("tx_1")
      .set({
        userId: ALICE_UID,
        type: "EXPENSE",
        category: "FOOD_TEA",
        amount: 60.0,
        note: "Tea and snacks",
        monthKey: "2026-11",
        dateMillis: 1764060000000,
        createdAt: past,
        updatedAt: past,
      })
  );
  await assertFails(
    unauthDb.collection("users").doc(ALICE_UID).collection("mess_entries").get()
  );
});

test("Cross-user isolation: Bob cannot read, list, create, update, or delete Alice's records", async () => {
  const past = new Date(Date.now() - 5000);
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    const db = ctx.firestore();
    await db
      .collection("users")
      .doc(ALICE_UID)
      .collection("personal_transactions")
      .doc("tx_alice")
      .set({
        userId: ALICE_UID,
        type: "INCOME",
        category: "ALLOWANCE",
        amount: 8000.0,
        note: "Monthly allowance",
        monthKey: "2026-11",
        dateMillis: 1764060000000,
        createdAt: past,
        updatedAt: past,
      });
  });

  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).collection("personal_transactions").get()
  );
  await assertFails(
    bobDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("personal_transactions")
      .doc("tx_alice")
      .get()
  );
  await assertFails(
    bobDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("personal_transactions")
      .doc("tx_alice")
      .update({ amount: 1.0, updatedAt: new Date(Date.now() - 1000) })
  );
  await assertFails(
    bobDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("personal_transactions")
      .doc("tx_alice")
      .delete()
  );
  await assertFails(
    bobDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("mess_members")
      .doc("mem_1")
      .set({
        userId: BOB_UID,
        name: "Intruder",
        selfMember: false,
        active: true,
        createdAt: past,
        updatedAt: past,
      })
  );
});

test("PersonalTransaction: valid Kotlin create, filtered list, partial update, delete succeed; invalid payloads fail", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const created = new Date(Date.now() - 10000);
  const txRef = aliceDb
    .collection("users")
    .doc(ALICE_UID)
    .collection("personal_transactions")
    .doc("tx_001");

  await assertSucceeds(
    txRef.set({
      userId: ALICE_UID,
      type: "EXPENSE",
      category: "TRANSPORT",
      amount: 45.0,
      note: "Rickshaw to campus",
      monthKey: "2026-11",
      dateMillis: 1764060000000,
      createdAt: created,
      updatedAt: created,
    })
  );

  // List query matching Kotlin repository
  await assertSucceeds(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("personal_transactions")
      .get()
  );

  // Partial update preserving createdAt (exercising RENT category)
  await assertSucceeds(
    txRef.update({
      type: "EXPENSE",
      category: "RENT",
      amount: 3500.0,
      note: "Hostel seat rent",
      monthKey: "2026-11",
      dateMillis: 1764060000000,
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Reject ghost field / @DocumentId 'id' in payload
  await assertFails(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("personal_transactions")
      .doc("tx_ghost")
      .set({
        id: "tx_ghost",
        userId: ALICE_UID,
        type: "EXPENSE",
        category: "OTHER",
        amount: 20.0,
        note: "",
        monthKey: "2026-11",
        dateMillis: 1764060000000,
        createdAt: created,
        updatedAt: created,
      })
  );

  // Reject createdAt mutation
  await assertFails(
    txRef.update({
      createdAt: new Date(Date.now() - 500),
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Reject non-positive amount or future timestamp
  await assertFails(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("personal_transactions")
      .doc("tx_bad_amt")
      .set({
        userId: ALICE_UID,
        type: "EXPENSE",
        category: "OTHER",
        amount: 0.0,
        note: "",
        monthKey: "2026-11",
        dateMillis: 1764060000000,
        createdAt: created,
        updatedAt: created,
      })
  );
  await assertFails(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("personal_transactions")
      .doc("tx_future")
      .set({
        userId: ALICE_UID,
        type: "EXPENSE",
        category: "OTHER",
        amount: 10.0,
        note: "",
        monthKey: "2026-11",
        dateMillis: 1764060000000,
        createdAt: new Date(Date.now() + 60000),
        updatedAt: created,
      })
  );

  await assertSucceeds(txRef.delete());
});

test("MessMember, MessMealEntry, and MessLedgerEntry: valid Kotlin CRUD and validation bounds", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const created = new Date(Date.now() - 10000);

  // 1. MessMember
  const memberRef = aliceDb
    .collection("users")
    .doc(ALICE_UID)
    .collection("mess_members")
    .doc("self");

  await assertSucceeds(
    memberRef.set({
      userId: ALICE_UID,
      name: "Me",
      selfMember: true,
      active: true,
      createdAt: created,
      updatedAt: created,
    })
  );
  await assertSucceeds(
    memberRef.update({
      name: "Hasan",
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // 2. MessMealEntry
  const mealRef = aliceDb
    .collection("users")
    .doc(ALICE_UID)
    .collection("mess_meals")
    .doc("2026-11_2026-11-25_self");

  await assertSucceeds(
    mealRef.set({
      userId: ALICE_UID,
      memberId: "self",
      monthKey: "2026-11",
      dateKey: "2026-11-25",
      breakfast: 0.5,
      lunch: 1.0,
      dinner: 1.0,
      createdAt: created,
      updatedAt: created,
    })
  );
  await assertSucceeds(
    mealRef.update({
      breakfast: 1.0,
      lunch: 1.0,
      dinner: 1.0,
      updatedAt: new Date(Date.now() - 1000),
    })
  );
  // Reject negative meal count or immutable dateKey change
  await assertFails(
    mealRef.update({
      breakfast: -0.5,
      updatedAt: new Date(Date.now() - 500),
    })
  );
  await assertFails(
    mealRef.update({
      dateKey: "2026-11-26",
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // 3. MessLedgerEntry (BAZAR, FIXED_BILL, DEPOSIT)
  const entryRef = aliceDb
    .collection("users")
    .doc(ALICE_UID)
    .collection("mess_entries")
    .doc("entry_bazar_1");

  await assertSucceeds(
    entryRef.set({
      userId: ALICE_UID,
      monthKey: "2026-11",
      entryType: "BAZAR",
      title: "Chicken, rice, and vegetables",
      memberId: "self",
      amount: 640.0,
      dateMillis: 1764060000000,
      createdAt: created,
      updatedAt: created,
    })
  );
  await assertSucceeds(
    entryRef.update({
      title: "Chicken, rice, oil, and vegetables",
      amount: 720.0,
      updatedAt: new Date(Date.now() - 1000),
    })
  );
  await assertFails(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("mess_entries")
      .doc("entry_bad")
      .set({
        userId: ALICE_UID,
        monthKey: "2026-11",
        entryType: "INVALID_TYPE",
        title: "Bad entry",
        memberId: "self",
        amount: 100.0,
        dateMillis: 1764060000000,
        createdAt: created,
        updatedAt: created,
      })
  );

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("mess_members").get()
  );
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("mess_meals").get()
  );
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("mess_entries").get()
  );

  // 4. bKash & Loan dueDateMillis / loanSettled rules
  const loanRef = aliceDb
    .collection("users")
    .doc(ALICE_UID)
    .collection("personal_transactions")
    .doc("tx_loan_1");
  await assertSucceeds(
    loanRef.set({
      userId: ALICE_UID,
      type: "EXPENSE",
      category: "LOAN_GIVEN",
      amount: 500.0,
      note: "Rahim",
      monthKey: "2026-11",
      dateMillis: 1764060000000,
      wallet: "BKASH",
      dueDateMillis: 1764319200000,
      loanSettled: false,
      settledDateMillis: 0,
      createdAt: created,
      updatedAt: created,
    })
  );
  await assertSucceeds(
    loanRef.update({
      loanSettled: true,
      settledDateMillis: 1764405600000,
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Bidirectional loan: LOAN_TAKEN + settledDateMillis + LOAN_REPAID
  const borrowedRef = aliceDb
    .collection("users")
    .doc(ALICE_UID)
    .collection("personal_transactions")
    .doc("tx_borrowed_1");
  await assertSucceeds(
    borrowedRef.set({
      userId: ALICE_UID,
      type: "INCOME",
      category: "LOAN_TAKEN",
      amount: 1200.0,
      note: "Karim",
      monthKey: "2026-11",
      dateMillis: 1764060000000,
      wallet: "BKASH",
      dueDateMillis: 1764319200000,
      loanSettled: false,
      settledDateMillis: 0,
      createdAt: created,
      updatedAt: created,
    })
  );
  await assertSucceeds(
    borrowedRef.update({
      loanSettled: true,
      settledDateMillis: 1764500000000,
      updatedAt: new Date(Date.now() - 1000),
    })
  );
  await assertSucceeds(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("personal_transactions")
      .doc("tx_repaid_1")
      .set({
        userId: ALICE_UID,
        type: "EXPENSE",
        category: "LOAN_REPAID",
        amount: 1200.0,
        note: "Karim",
        monthKey: "2026-12",
        dateMillis: 1764500000000,
        wallet: "CASH",
        dueDateMillis: 0,
        loanSettled: true,
        settledDateMillis: 1764500000000,
        createdAt: created,
        updatedAt: created,
      })
  );
  await assertSucceeds(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("personal_transactions")
      .doc("tx_cashout_1")
      .set({
        userId: ALICE_UID,
        type: "EXPENSE",
        category: "BKASH_CASHOUT",
        amount: 1000.0,
        note: "Cash out to hand",
        monthKey: "2026-11",
        dateMillis: 1764060000000,
        wallet: "BKASH",
        dueDateMillis: 0,
        loanSettled: false,
        createdAt: created,
        updatedAt: created,
      })
  );
  await assertSucceeds(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("personal_transactions")
      .doc("tx_cashin_1")
      .set({
        userId: ALICE_UID,
        type: "EXPENSE",
        category: "BKASH_CASHIN",
        amount: 500.0,
        note: "Cash in to bKash",
        monthKey: "2026-11",
        dateMillis: 1764060000000,
        wallet: "BKASH",
        dueDateMillis: 0,
        loanSettled: false,
        createdAt: created,
        updatedAt: created,
      })
  );
  await assertSucceeds(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("personal_transactions")
      .doc("tx_bkash_send_1")
      .set({
        userId: ALICE_UID,
        type: "EXPENSE",
        category: "BKASH_SEND_MONEY",
        amount: 350.0,
        note: "Send money to friend",
        monthKey: "2026-11",
        dateMillis: 1764060000000,
        wallet: "BKASH",
        dueDateMillis: 0,
        loanSettled: false,
        createdAt: created,
        updatedAt: created,
      })
  );
  await assertSucceeds(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("personal_transactions")
      .doc("tx_bkash_recharge_1")
      .set({
        userId: ALICE_UID,
        type: "EXPENSE",
        category: "BKASH_RECHARGE",
        amount: 100.0,
        note: "GP recharge",
        monthKey: "2026-11",
        dateMillis: 1764060000000,
        wallet: "BKASH",
        dueDateMillis: 0,
        loanSettled: false,
        createdAt: created,
        updatedAt: created,
      })
  );
  await assertSucceeds(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("personal_transactions")
      .doc("tx_bkash_payment_1")
      .set({
        userId: ALICE_UID,
        type: "EXPENSE",
        category: "BKASH_PAYMENT",
        amount: 450.0,
        note: "Bookstore bKash payment",
        monthKey: "2026-11",
        dateMillis: 1764060000000,
        wallet: "BKASH",
        dueDateMillis: 0,
        loanSettled: false,
        createdAt: created,
        updatedAt: created,
      })
  );
  await assertSucceeds(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("meal_rates")
      .doc("month_2026-11")
      .set({
        userId: ALICE_UID,
        scope: "MONTH",
        targetKey: "2026-11",
        rate: 55.0,
        createdAt: created,
        updatedAt: created,
      })
  );
  await assertSucceeds(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("meal_cycles")
      .doc("cycle_1")
      .set({
        userId: ALICE_UID,
        label: "1st Bazar",
        startDateKey: "2026-11-01",
        endDateKey: "2026-11-27",
        rate: 52.0,
        createdAt: created,
        updatedAt: created,
      })
  );
});

