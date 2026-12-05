const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const ALICE_UID = "alice_uid_001";
const BOB_UID = "bob_uid_002";
const ADMIN_UID = "admin_uid_999";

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

function buildUserProfilePayload(uid, createdDate) {
  return {
    userId: uid,
    displayName: "Nova Collector",
    username: "novacollector",
    email: "collector@novanft.io",
    countryCode: "India (+91)",
    phoneNumber: "9876543210",
    walletAddress: "0x71C7656EC7ab88b098defB751B7401B5f6d8976F",
    connectedProvider: "NovaVault",
    ethBalance: 4.25,
    maticBalance: 1850.0,
    bnbBalance: 6.4,
    solBalance: 24.5,
    usdcBalance: 3200.0,
    novaPoints: 1200,
    referralCode: "NOVAALICE1",
    invitedCount: 0,
    activeTradersCount: 0,
    commissionEarnedEth: 0.0,
    checkInStreak: 1,
    lastCheckInDay: 20426,
    biometricEnabled: false,
    createdAt: createdDate,
    updatedAt: createdDate,
  };
}

function buildNftPayload(uid, createdDate, overrides = {}) {
  return {
    creatorId: uid,
    creatorName: "Nova Collector",
    originCreator: "Nova Collector",
    ownerId: uid,
    ownerName: "Nova Collector",
    title: "Cosmic Prism #01",
    description: "Iridescent Web3 digital collectible minted on NovaNFT.",
    collectionName: "Genesis Nebula",
    category: "Digital Art",
    rarity: "Legendary",
    mediaType: "Image",
    mediaResKey: "img_nft_cyber_oni",
    ipfsCid: "ipfs://bafybeigdyrzt5sfp7udm7hu76uh7y26nf3efuylqabf3oclgtqy55fbzdi",
    blockchain: "Polygon",
    listingType: "BUY_NOW",
    priceCrypto: 1.45,
    currencySymbol: "ETH",
    highestBid: 0.0,
    royaltyPercent: 7,
    listed: true,
    verified: false,
    featured: false,
    visibility: "PUBLIC",
    traits: ["Edition:1/1", "Aura:Cyan"],
    createdAt: createdDate,
    updatedAt: createdDate,
    ...overrides,
  };
}

test("Unauthenticated user cannot read or write users, nfts, or transactions", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  const past = new Date(Date.now() - 2000);
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).get());
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).set(buildUserProfilePayload(ALICE_UID, past)));
  await assertFails(unauthDb.collection("nfts").where("visibility", "==", "PUBLIC").get());
  await assertFails(unauthDb.collection("nfts").doc("nft_1").set(buildNftPayload(ALICE_UID, past)));
});

test("User profile isolation, shadow update guard, and partial update parity", async () => {
  const past = new Date(Date.now() - 5000);
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).set(buildUserProfilePayload(ALICE_UID, past))
  );

  // Cross-user read/write denied
  await assertFails(bobDb.collection("users").doc(ALICE_UID).get());
  await assertFails(bobDb.collection("users").doc(ALICE_UID).update({ displayName: "Hijacked", updatedAt: new Date(Date.now() - 1000) }));

  // Owner partial update succeeds including long international countryCode
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).update({
      novaPoints: 1350,
      checkInStreak: 2,
      countryCode: "United Arab Emirates (+971)",
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).update({
      countryCode: "Saint Kitts and Nevis (+1-869)",
      updatedAt: new Date(Date.now() - 800),
    })
  );

  // Immutable createdAt or userId change rejected
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      createdAt: new Date(Date.now() - 500),
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Future timestamp rejected
  await assertFails(
    aliceDb.collection("users").doc(BOB_UID).set(buildUserProfilePayload(BOB_UID, new Date(Date.now() + 60000)))
  );
});

test("NFT marketplace create, shadow privilege block, buy now, bid, and query alignment", async () => {
  const past = new Date(Date.now() - 5000);
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();

  // Reject self-verified or @DocumentId 'id' field on create
  await assertFails(
    aliceDb.collection("nfts").doc("nft_bad_1").set({
      ...buildNftPayload(ALICE_UID, past),
      verified: true,
    })
  );
  await assertFails(
    aliceDb.collection("nfts").doc("nft_bad_2").set({
      ...buildNftPayload(ALICE_UID, past),
      id: "nft_bad_2",
    })
  );

  // Valid BUY_NOW NFT create succeeds (USDT-only LunaNFT standard)
  await assertSucceeds(
    aliceDb.collection("nfts").doc("nft_buy_1").set(buildNftPayload(ALICE_UID, past, { currencySymbol: "USDT", priceCrypto: 250.0 }))
  );

  // Valid AUCTION NFT create succeeds
  await assertSucceeds(
    aliceDb.collection("nfts").doc("nft_auc_1").set(
      buildNftPayload(ALICE_UID, past, { listingType: "AUCTION", currencySymbol: "USDT", priceCrypto: 300.0, highestBid: 0.8 })
    )
  );

  // Private NFT created by Alice cannot be fetched or listed by Bob
  await assertSucceeds(
    aliceDb.collection("nfts").doc("nft_priv_1").set(
      buildNftPayload(ALICE_UID, past, { visibility: "PRIVATE", listed: false })
    )
  );
  await assertFails(bobDb.collection("nfts").doc("nft_priv_1").get());

  // Unfiltered list on /nfts fails; aligned PUBLIC query succeeds
  await assertFails(bobDb.collection("nfts").get());
  await assertSucceeds(bobDb.collection("nfts").where("visibility", "==", "PUBLIC").get());
  await assertSucceeds(aliceDb.collection("nfts").where("ownerId", "==", ALICE_UID).get());

  // Bob places valid higher bid on auction
  await assertSucceeds(
    bobDb.collection("nfts").doc("nft_auc_1").update({
      highestBid: 1.2,
      highestBidderId: BOB_UID,
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Lower bid fails
  await assertFails(
    bobDb.collection("nfts").doc("nft_auc_1").update({
      highestBid: 0.9,
      highestBidderId: BOB_UID,
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Bob buys BUY_NOW NFT
  await assertSucceeds(
    bobDb.collection("nfts").doc("nft_buy_1").update({
      ownerId: BOB_UID,
      ownerName: "Bob Trader",
      listed: false,
      updatedAt: new Date(Date.now() - 500),
    })
  );
});

test("User subcollections: transactions, price alerts, redemptions, and admin controls", async () => {
  const past = new Date(Date.now() - 5000);
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("transactions").doc("tx_1").set({
      userId: ALICE_UID,
      txType: "MINT",
      title: "Minted Cosmic Prism #01",
      amount: 0.012,
      currency: "MATIC",
      gasFee: 0.002,
      chain: "Polygon",
      counterpartyAddress: "0xNovaMintContract",
      txHash: "0xabc123def456",
      nftId: "nft_buy_1",
      status: "CONFIRMED",
      createdAt: past,
    })
  );
  await assertSucceeds(aliceDb.collection("users").doc(ALICE_UID).collection("transactions").get());
  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("transactions").get());

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("price_alerts").doc("alert_1").set({
      userId: ALICE_UID,
      collectionName: "Genesis Nebula",
      targetFloorEth: 1.2,
      condition: "BELOW",
      active: true,
      createdAt: past,
      updatedAt: past,
    })
  );
  await assertSucceeds(aliceDb.collection("users").doc(ALICE_UID).collection("price_alerts").get());

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("redemptions").doc("red_1").set({
      userId: ALICE_UID,
      rewardId: "fee_discount_50",
      rewardTitle: "50% Marketplace Fee Pass",
      pointsSpent: 500,
      voucherCode: "NOVA-FEE-9912",
      status: "ACTIVE",
      createdAt: past,
    })
  );

  // Non-admin cannot modify platform_config or announcements; verified email admin succeeds
  await assertFails(
    aliceDb.collection("platform_config").doc("marketplace").set({
      publicConfig: true,
      commissionPercent: 2.5,
      referralBonusPoints: 250,
      dailyCheckInPoints: 50,
      featuredBannerTitle: "Genesis Drop",
      updatedAt: past,
    })
  );

  // Email spoofing check: unverified email with admin email must FAIL
  const spoofAdminDb = testEnv.authenticatedContext(ADMIN_UID, {
    email: "rinkuk5383@gmail.com",
    email_verified: false,
  }).firestore();
  await assertFails(
    spoofAdminDb.collection("platform_config").doc("marketplace").set({
      publicConfig: true,
      commissionPercent: 2.5,
      referralBonusPoints: 250,
      dailyCheckInPoints: 50,
      featuredBannerTitle: "Spoofed",
      updatedAt: past,
    })
  );

  // Verified admin succeeds
  const realAdminDb = testEnv.authenticatedContext(ADMIN_UID, {
    email: "rinkuk5383@gmail.com",
    email_verified: true,
  }).firestore();
  await assertSucceeds(
    realAdminDb.collection("platform_config").doc("marketplace").set({
      publicConfig: true,
      commissionPercent: 2.0,
      referralBonusPoints: 300,
      dailyCheckInPoints: 75,
      featuredBannerTitle: "Genesis Drop Live",
      updatedAt: past,
    })
  );
});

test("Admin panel permissions: list users, adjust points, monitor collectionGroup transactions, moderate NFTs & announcements", async () => {
  const past = new Date(Date.now() - 5000);
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const realAdminDb = testEnv.authenticatedContext(ADMIN_UID, {
    email: "rinkuk5383@gmail.com",
    email_verified: true,
  }).firestore();

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).set(buildUserProfilePayload(ALICE_UID, past))
  );
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("transactions").doc("tx_admin_1").set({
      userId: ALICE_UID,
      txType: "PURCHASE",
      title: "Purchased Cyber Oni",
      amount: 1.5,
      currency: "ETH",
      gasFee: 0.002,
      chain: "Polygon",
      counterpartyAddress: "0xSeller",
      txHash: "0xdeadbeef1234",
      nftId: "nft_mod_1",
      status: "CONFIRMED",
      createdAt: past,
    })
  );
  await assertSucceeds(
    aliceDb.collection("nfts").doc("nft_mod_1").set(buildNftPayload(ALICE_UID, past))
  );

  // Non-admin blocked from listing all users or collectionGroup transactions
  await assertFails(aliceDb.collection("users").get());
  await assertFails(aliceDb.collectionGroup("transactions").get());

  // Admin can list users & update user NOVA points
  await assertSucceeds(realAdminDb.collection("users").get());
  await assertSucceeds(
    realAdminDb.collection("users").doc(ALICE_UID).update({
      novaPoints: 2500,
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Admin can monitor all transactions via collectionGroup
  await assertSucceeds(realAdminDb.collectionGroup("transactions").get());

  // Admin can verify, feature, unlist/hide, and delete NFTs
  await assertSucceeds(realAdminDb.collection("nfts").get());
  await assertSucceeds(
    realAdminDb.collection("nfts").doc("nft_mod_1").update({
      verified: true,
      featured: true,
      listed: false,
      visibility: "PRIVATE",
      updatedAt: new Date(Date.now() - 400),
    })
  );
  await assertSucceeds(realAdminDb.collection("nfts").doc("nft_mod_1").delete());

  // Admin can publish, toggle, and delete announcements
  await assertSucceeds(
    realAdminDb.collection("announcements").doc("ann_1").set({
      title: "Maintenance Window",
      message: "Zero gas fee weekend is live.",
      published: true,
      createdBy: ADMIN_UID,
      createdAt: past,
    })
  );
  await assertSucceeds(
    realAdminDb.collection("announcements").doc("ann_1").update({
      published: false,
    })
  );
  await assertSucceeds(realAdminDb.collection("announcements").doc("ann_1").delete());

  // Customer deposit & withdrawal transactions + app_installs tracking
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).update({
      usdcBalance: 3700.0,
      totalDepositedUsd: 500.0,
      depositCount: 1,
      totalWithdrawnUsd: 150.0,
      withdrawalCount: 1,
      updatedAt: new Date(Date.now() - 300),
    })
  );
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("transactions").doc("tx_dep_1").set({
      userId: ALICE_UID,
      txType: "DEPOSIT",
      title: "Added 500.00 USDC via UPI",
      amount: 500.0,
      currency: "USDC",
      gasFee: 0.0,
      chain: "Multi-Chain",
      counterpartyAddress: "UPI / Bank Transfer",
      txHash: "0xdep12345678",
      status: "CONFIRMED",
      createdAt: past,
    })
  );
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("transactions").doc("tx_wd_1").set({
      userId: ALICE_UID,
      txType: "WITHDRAW",
      title: "Withdrew 150.00 USDC",
      amount: 150.0,
      currency: "USDC",
      gasFee: 0.5,
      chain: "Multi-Chain",
      counterpartyAddress: "user@upi",
      txHash: "0xwd12345678",
      status: "CONFIRMED",
      createdAt: past,
    })
  );
  await assertSucceeds(
    aliceDb.collection("app_installs").doc(ALICE_UID).set({
      installId: "inst_alice_device_01",
      userId: ALICE_UID,
      deviceModel: "Pixel 9",
      countryLocale: "IN",
      registered: true,
      installedAt: past,
      updatedAt: past,
    })
  );
  // Non-admin cannot list all app_installs; admin can
  await assertFails(aliceDb.collection("app_installs").get());
  await assertSucceeds(realAdminDb.collection("app_installs").get());

  // admin_controls: unauthenticated denied, non-admin cannot write, admin can write, signed-in customer can read
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  await assertFails(unauthDb.collection("admin_controls").doc("master_settings").get());
  await assertFails(
    aliceDb.collection("admin_controls").doc("master_settings").set({
      payloadJson: "{\"maintenanceMode\":true}",
      updatedAt: past,
    })
  );
  await assertSucceeds(
    realAdminDb.collection("admin_controls").doc("master_settings").set({
      payloadJson: "{\"maintenanceMode\":false,\"reserve24hSellProfitPercent\":8.0}",
      updatedAt: past,
    })
  );
  await assertSucceeds(aliceDb.collection("admin_controls").doc("master_settings").get());
  await assertSucceeds(realAdminDb.collection("admin_controls").doc("master_settings").delete());

  // Security: customer cannot tamper with owned NFT priceCrypto, while admin can
  await assertSucceeds(
    aliceDb.collection("nfts").doc("nft_price_lock_1").set(
      buildNftPayload(ALICE_UID, past, { currencySymbol: "USDT", priceCrypto: 700.0 })
    )
  );
  await assertFails(
    aliceDb.collection("nfts").doc("nft_price_lock_1").update({
      priceCrypto: 99999.0,
      updatedAt: new Date(Date.now() - 200),
    })
  );
  await assertSucceeds(
    realAdminDb.collection("nfts").doc("nft_price_lock_1").update({
      priceCrypto: 750.0,
      listingType: "BUY_NOW",
      updatedAt: new Date(Date.now() - 150),
    })
  );

  // Security: customer creates PENDING deposit; customer cannot self-approve; admin can approve/reject
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("transactions").doc("tx_dep_pending_1").set({
      userId: ALICE_UID,
      txType: "DEPOSIT",
      title: "Deposit Request: 250.00 USDT (TRC20)",
      amount: 250.0,
      currency: "USDT",
      gasFee: 0.0,
      chain: "TRC20 (Tron)",
      counterpartyAddress: "TX9a8b7c6d5e4f3a2b1c",
      txHash: "0xdeppend1234",
      status: "PENDING",
      createdAt: past,
    })
  );
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("transactions").doc("tx_dep_pending_1").update({
      status: "CONFIRMED",
    })
  );
  await assertSucceeds(
    realAdminDb.collection("users").doc(ALICE_UID).collection("transactions").doc("tx_dep_pending_1").update({
      status: "CONFIRMED",
    })
  );
});
