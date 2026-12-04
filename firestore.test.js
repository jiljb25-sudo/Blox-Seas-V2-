const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const ALICE_UID = "alice_pirate_1";
const BOB_UID = "bob_pirate_2";

const [emulatorHost, emulatorPortStr] = (process.env.FIRESTORE_EMULATOR_HOST || "127.0.0.1:8085").split(":");
const emulatorPort = parseInt(emulatorPortStr, 10);

function validSavePayload(uid, createdAt, updatedAt) {
  return {
    userId: uid,
    displayName: "Monkey D. Rookie",
    level: 1,
    xp: 0,
    beli: 2500,
    health: 120.0,
    energy: 100.0,
    statPoints: 0,
    meleeStat: 1,
    defenseStat: 1,
    swordStat: 1,
    fruitStat: 1,
    ownedFruits: [],
    ownedSwords: [],
    ownedStyles: ["style_brawler"],
    equippedStyleId: "style_brawler",
    ownedBoats: [],
    activeQuestProgress: 0,
    posX: 0.0,
    posY: 3.6,
    posZ: 3.5,
    yawDeg: 180.0,
    skinColorArgb: -801115,
    hairStyleName: "STRAW_HAT",
    hairColorArgb: -14736336,
    coatColorArgb: -2541510,
    pantsColorArgb: -14136464,
    graphicsQualityName: "HIGH",
    cameraSensitivity: 1.0,
    invertY: false,
    showFps: true,
    createdAt,
    updatedAt,
  };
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
  if (testEnv) await testEnv.cleanup();
});

beforeEach(async () => {
  if (testEnv) await testEnv.clearFirestore();
});

test("Unauthenticated user cannot read or write any player save", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  const now = new Date(Date.now() - 1000);
  await assertFails(unauthDb.collection("players").doc(ALICE_UID).get());
  await assertFails(unauthDb.collection("players").get());
  await assertFails(
    unauthDb.collection("players").doc(ALICE_UID).set(validSavePayload(ALICE_UID, now, now))
  );
});

test("Owner can create, read, and update their own CloudPlayerSave", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const created = new Date(Date.now() - 10000);
  await assertSucceeds(
    aliceDb.collection("players").doc(ALICE_UID).set(validSavePayload(ALICE_UID, created, created))
  );

  await assertSucceeds(aliceDb.collection("players").doc(ALICE_UID).get());

  // Partial update mirroring Kotlin CloudSaveRepository
  await assertSucceeds(
    aliceDb.collection("players").doc(ALICE_UID).update({
      level: 2,
      xp: 45,
      beli: 3000,
      ownedFruits: ["fruit_flame"],
      equippedFruitId: "fruit_flame",
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Unequip optional fields via FieldValue.delete() mirroring Android CloudSaveRepository
  const firebase = require("/usr/local/lib/node_modules/@firebase/rules-unit-testing/node_modules/firebase/compat/app").default;
  require("/usr/local/lib/node_modules/@firebase/rules-unit-testing/node_modules/firebase/compat/firestore");
  await assertSucceeds(
    aliceDb.collection("players").doc(ALICE_UID).update({
      equippedFruitId: firebase.firestore.FieldValue.delete(),
      equippedSwordId: firebase.firestore.FieldValue.delete(),
      activeBoatId: firebase.firestore.FieldValue.delete(),
      activeQuestId: firebase.firestore.FieldValue.delete(),
      updatedAt: new Date(Date.now() - 500),
    })
  );
});

test("Cross-user access, list scraping, shadow fields, and immutable mutations are rejected", async () => {
  const created = new Date(Date.now() - 10000);
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    await ctx.firestore().collection("players").doc(BOB_UID).set(validSavePayload(BOB_UID, created, created));
  });

  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  await assertFails(aliceDb.collection("players").doc(BOB_UID).get());
  await assertFails(aliceDb.collection("players").doc(BOB_UID).update({ beli: 999999 }));
  await assertFails(aliceDb.collection("players").get());

  // Create Alice's own doc, then test shadow fields & createdAt tampering
  await assertSucceeds(
    aliceDb.collection("players").doc(ALICE_UID).set(validSavePayload(ALICE_UID, created, created))
  );

  // Reject ghost field
  await assertFails(
    aliceDb.collection("players").doc(ALICE_UID).update({
      isAdmin: true,
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Reject immutable createdAt overwrite
  await assertFails(
    aliceDb.collection("players").doc(ALICE_UID).update({
      createdAt: new Date(Date.now() - 500),
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Reject invalid future timestamp
  await assertFails(
    aliceDb.collection("players").doc(ALICE_UID).update({
      beli: 5000,
      updatedAt: new Date(Date.now() + 60000),
    })
  );

  // Reject invalid graphics enum
  await assertFails(
    aliceDb.collection("players").doc(ALICE_UID).update({
      graphicsQualityName: "ULTRA_HACKED",
      updatedAt: new Date(Date.now() - 500),
    })
  );
});
