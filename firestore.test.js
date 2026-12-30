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

async function seedAdmin(uid = ADMIN_UID) {
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    await ctx.firestore().collection("admins").doc(uid).set({
      role: "admin",
      grantedAt: new Date(),
    });
  });
}

function buildUserProfilePayload(uid, createdDate, overrides = {}) {
  return {
    userId: uid,
    displayName: "Nova Collector",
    username: "novacollector",
    email: "collector@novanft.io",
    countryCode: "India (+91)",
    phoneNumber: "9876543210",
    walletAddress: "0x71C7656EC7ab88b098defB751B7401B5f6d8976F",
    walletNumber: "482917305",
    connectedProvider: "LunaVault",
    ethBalance: 0.0,
    maticBalance: 0.0,
    bnbBalance: 0.0,
    solBalance: 0.0,
    usdcBalance: 0.0,
    novaPoints: 1000,
    referralCode: "NOVAALICE1",
    invitedCount: 0,
    activeTradersCount: 0,
    commissionEarnedEth: 0.0,
    checkInStreak: 0,
    lastCheckInDay: 0,
    biometricEnabled: false,
    totalDepositedUsd: 0.0,
    depositCount: 0,
    totalWithdrawnUsd: 0.0,
    withdrawalCount: 0,
    referralEarningsUsdt: 0.0,
    nftSalesEarningsUsdt: 0.0,
    lastWithdrawalDay: 0,
    lastWithdrawalAtMillis: 0,
    createdAt: createdDate,
    updatedAt: createdDate,
    ...overrides,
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

  // Unlisted admin check: user NOT in /admins/{uid} must FAIL even with verified email
  const unlistedAdminDb = testEnv.authenticatedContext(ADMIN_UID, {
    email: "owner@example.com",
    email_verified: true,
  }).firestore();
  await assertFails(
    unlistedAdminDb.collection("platform_config").doc("marketplace").set({
      publicConfig: true,
      commissionPercent: 2.5,
      referralBonusPoints: 250,
      dailyCheckInPoints: 50,
      featuredBannerTitle: "Unauthorized",
      updatedAt: past,
    })
  );

  // Unverified spoof of authorized admin email must FAIL
  const unverifiedClientAdminDb = testEnv.authenticatedContext("client_admin_unverified", {
    email: "Hinamittal648@gmail.com",
    email_verified: false,
  }).firestore();
  await assertFails(
    unverifiedClientAdminDb.collection("platform_config").doc("marketplace").set({
      publicConfig: true,
      commissionPercent: 2.5,
      referralBonusPoints: 250,
      dailyCheckInPoints: 50,
      featuredBannerTitle: "Spoofed",
      updatedAt: past,
    })
  );

  // Legacy /admins/{uid} document alone MUST NOT grant admin access to unauthorized emails
  await seedAdmin(ADMIN_UID);
  const revokedLegacyAdminDb = testEnv.authenticatedContext(ADMIN_UID, {
    email: "owner@example.com",
    email_verified: true,
  }).firestore();
  await assertFails(
    revokedLegacyAdminDb.collection("platform_config").doc("marketplace").set({
      publicConfig: true,
      commissionPercent: 2.0,
      referralBonusPoints: 300,
      dailyCheckInPoints: 75,
      featuredBannerTitle: "Revoked Legacy Admin",
      updatedAt: past,
    })
  );

  // Verified primary admin email (hinamittal648@gmail.com) succeeds
  const verifiedPrimaryAdminDb = testEnv.authenticatedContext("client_admin_hina", {
    email: "Hinamittal648@gmail.com",
    email_verified: true,
  }).firestore();
  await assertSucceeds(
    verifiedPrimaryAdminDb.collection("platform_config").doc("marketplace").set({
      publicConfig: true,
      commissionPercent: 2.2,
      referralBonusPoints: 260,
      dailyCheckInPoints: 60,
      featuredBannerTitle: "Hina Admin Live",
      updatedAt: past,
    })
  );

  // Verified secondary client admin email (sonamnft648@gmail.com) succeeds
  const verifiedClientAdminDb = testEnv.authenticatedContext("client_admin_verified", {
    email: "Sonamnft648@gmail.com",
    email_verified: true,
  }).firestore();
  await assertSucceeds(
    verifiedClientAdminDb.collection("platform_config").doc("marketplace").set({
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
    email: "hinamittal648@gmail.com",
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

  // Security: customer CANNOT self-credit balance or inflate deposit counters; only Admin can
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      usdcBalance: 3700.0,
      totalDepositedUsd: 500.0,
      depositCount: 1,
      updatedAt: new Date(Date.now() - 300),
    })
  );
  // Admin CAN credit verified customer deposits
  await assertSucceeds(
    realAdminDb.collection("users").doc(ALICE_UID).update({
      usdcBalance: 3000.0,
      totalDepositedUsd: 500.0,
      depositCount: 1,
      updatedAt: new Date(Date.now() - 300),
    })
  );
  // Customer CAN withdraw from deposit + earnings and set lastWithdrawalAtMillis, but CANNOT roll it back
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).update({
      usdcBalance: 2400.0,
      lastWithdrawalDay: 20261210,
      lastWithdrawalAtMillis: 1765350000000,
      updatedAt: new Date(Date.now() - 250),
    })
  );
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      lastWithdrawalDay: 0,
      updatedAt: new Date(Date.now() - 240),
    })
  );
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      lastWithdrawalAtMillis: 0,
      updatedAt: new Date(Date.now() - 235),
    })
  );
  // Security: customer CANNOT forge a CONFIRMED DEPOSIT or CONFIRMED WITHDRAW transaction
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("transactions").doc("tx_dep_fake_confirmed").set({
      userId: ALICE_UID,
      txType: "DEPOSIT",
      title: "Fake Confirmed Deposit",
      amount: 500.0,
      currency: "USDT",
      gasFee: 0.0,
      chain: "BEP20 (BNB)",
      counterpartyAddress: "0xFakeTxHash",
      txHash: "0xdep12345678",
      status: "CONFIRMED",
      createdAt: past,
    })
  );
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("transactions").doc("tx_wd_fake_confirmed").set({
      userId: ALICE_UID,
      txType: "WITHDRAW",
      title: "Fake Confirmed Withdraw",
      amount: 100.0,
      currency: "USDT",
      gasFee: 0.0,
      chain: "BEP20 (BNB)",
      counterpartyAddress: "0xWithdrawWallet1234",
      txHash: "0xwd12345678",
      status: "CONFIRMED",
      createdAt: past,
    })
  );
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("transactions").doc("tx_wd_1").set({
      userId: ALICE_UID,
      txType: "WITHDRAW",
      title: "Withdrawal Request: 100.00 USDT",
      amount: 100.0,
      currency: "USDT",
      gasFee: 0.0,
      chain: "BEP20 (BNB)",
      counterpartyAddress: "0xWithdrawWallet1234",
      txHash: "0xwd12345678",
      status: "PENDING",
      createdAt: past,
    })
  );
  // Admin CAN refund balance and reset 24h withdrawal cooldown when rejecting a withdrawal
  await assertSucceeds(
    realAdminDb.collection("users").doc(ALICE_UID).update({
      usdcBalance: 2500.0,
      lastWithdrawalDay: 0,
      lastWithdrawalAtMillis: 0,
      updatedAt: new Date(Date.now() - 220),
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

  // Security: customer submits PENDING withdrawal; customer cannot self-approve; admin can Approve, Mark Pending, or Reject
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("transactions").doc("tx_wd_pending_1").set({
      userId: ALICE_UID,
      txType: "WITHDRAW",
      title: "Withdrawal Request: 120.00 USDT (TRC20)",
      amount: 120.0,
      currency: "USDT",
      gasFee: 1.0,
      chain: "TRC20 (Tron)",
      counterpartyAddress: "TX9WithdrawWallet1234567890",
      txHash: "0xwdpend1234",
      status: "PENDING",
      createdAt: past,
    })
  );
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("transactions").doc("tx_wd_pending_1").update({
      status: "CONFIRMED",
    })
  );
  await assertSucceeds(
    realAdminDb.collection("users").doc(ALICE_UID).collection("transactions").doc("tx_wd_pending_1").update({
      status: "CONFIRMED",
    })
  );
  await assertSucceeds(
    realAdminDb.collection("users").doc(ALICE_UID).collection("transactions").doc("tx_wd_pending_1").update({
      status: "PENDING",
    })
  );
  await assertSucceeds(
    realAdminDb.collection("users").doc(ALICE_UID).collection("transactions").doc("tx_wd_pending_1").update({
      status: "REJECTED",
    })
  );

  // Security: customer P2P internal USDT transfer must be PENDING; customer cannot self-approve or write to recipient; Admin can approve & credit recipient receipt
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("transactions").doc("tx_p2p_fake_confirmed").set({
      userId: ALICE_UID,
      txType: "SEND",
      title: "Transfer to Bob (50.00 USDT)",
      amount: 50.0,
      currency: "USDT",
      gasFee: 0.0,
      chain: "Internal Transfer",
      counterpartyAddress: "NOVABOB01",
      txHash: "0xp2pfake1234",
      status: "CONFIRMED",
      createdAt: past,
    })
  );
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("transactions").doc("tx_p2p_pending_1").set({
      userId: ALICE_UID,
      txType: "SEND",
      title: "P2P Transfer Request: 50.00 USDT",
      amount: 50.0,
      currency: "USDT",
      gasFee: 0.0,
      chain: "Internal Transfer",
      counterpartyAddress: "NOVABOB01",
      txHash: "0xp2ppend1234",
      status: "PENDING",
      createdAt: past,
    })
  );
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("transactions").doc("tx_p2p_pending_1").update({
      status: "CONFIRMED",
    })
  );
  // Customer cannot write receipt directly into another user's transactions
  await assertFails(
    aliceDb.collection("users").doc(BOB_UID).collection("transactions").doc("tx_p2p_receipt_spoof").set({
      userId: BOB_UID,
      txType: "REWARD",
      title: "Received USDT from Alice",
      amount: 50.0,
      currency: "USDT",
      gasFee: 0.0,
      chain: "Internal Transfer",
      counterpartyAddress: "NOVAALICE1",
      txHash: "0xp2preceipt1",
      status: "CONFIRMED",
      createdAt: past,
    })
  );
  // Admin CAN approve the P2P transfer and record the CONFIRMED receipt in recipient's subcollection
  await assertSucceeds(
    realAdminDb.collection("users").doc(ALICE_UID).collection("transactions").doc("tx_p2p_pending_1").update({
      status: "CONFIRMED",
    })
  );
  await assertSucceeds(
    realAdminDb.collection("users").doc(BOB_UID).collection("transactions").doc("tx_p2p_receipt_1").set({
      userId: BOB_UID,
      txType: "REWARD",
      title: "Received USDT from Nova Collector",
      amount: 50.0,
      currency: "USDT",
      gasFee: 0.0,
      chain: "Internal Transfer",
      counterpartyAddress: "NOVAALICE1",
      txHash: "0xp2preceipt1",
      status: "CONFIRMED",
      createdAt: past,
    })
  );
});

test("Hardened server defenses: anti-self-mint, email binding, referral lock, audit preservation, device ID lock", async () => {
  const past = new Date(Date.now() - 5000);
  const aliceVerifiedDb = testEnv.authenticatedContext(ALICE_UID, {
    email: "alice@gmail.com",
    email_verified: true,
  }).firestore();
  const realAdminDb = testEnv.authenticatedContext(ADMIN_UID, {
    email: "hinamittal648@gmail.com",
    email_verified: true,
  }).firestore();

  // 1. Self-minting inflated or old testing ($2,500) balances on registration must FAIL
  await assertFails(
    aliceVerifiedDb.collection("users").doc(ALICE_UID).set(
      buildUserProfilePayload(ALICE_UID, past, {
        email: "alice@gmail.com",
        usdcBalance: 2500.0,
      })
    )
  );

  // 2. Spoofing a different email than verified Google token must FAIL
  await assertFails(
    aliceVerifiedDb.collection("users").doc(ALICE_UID).set(
      buildUserProfilePayload(ALICE_UID, past, {
        email: "victim@gmail.com",
      })
    )
  );

  // 3. Legitimate registration with matching Gmail succeeds
  await assertSucceeds(
    aliceVerifiedDb.collection("users").doc(ALICE_UID).set(
      buildUserProfilePayload(ALICE_UID, past, {
        email: "alice@gmail.com",
      })
    )
  );

  // 4. Customer cannot delete their own user audit record; Admin can
  await assertFails(aliceVerifiedDb.collection("users").doc(ALICE_UID).delete());

  // 5. Self-referral and referralCode overwrite must FAIL
  await assertFails(
    aliceVerifiedDb.collection("users").doc(ALICE_UID).update({
      referredByCode: "NOVAALICE1",
      updatedAt: new Date(Date.now() - 400),
    })
  );
  await assertFails(
    aliceVerifiedDb.collection("users").doc(ALICE_UID).update({
      referralCode: "HACKED99",
      updatedAt: new Date(Date.now() - 350),
    })
  );
  await assertFails(
    aliceVerifiedDb.collection("users").doc(ALICE_UID).update({
      walletNumber: "999999999",
      updatedAt: new Date(Date.now() - 340),
    })
  );

  // 6. One-time valid $20 referral claim succeeds; second overwrite attempt fails
  await assertSucceeds(
    aliceVerifiedDb.collection("users").doc(ALICE_UID).update({
      referredByCode: "FRIEND2026",
      referralEarningsUsdt: 20.0,
      commissionEarnedEth: 20.0,
      novaPoints: 1250,
      updatedAt: new Date(Date.now() - 300),
    })
  );
  await assertFails(
    aliceVerifiedDb.collection("users").doc(ALICE_UID).update({
      referredByCode: "SECOND999",
      referralEarningsUsdt: 40.0,
      updatedAt: new Date(Date.now() - 250),
    })
  );

  // 7. Customer cannot inflate referralEarningsUsdt without first-time referral claim
  await assertFails(
    aliceVerifiedDb.collection("users").doc(ALICE_UID).update({
      referralEarningsUsdt: 5000.0,
      updatedAt: new Date(Date.now() - 200),
    })
  );

  // 8. Device fingerprint lock: inst_* can upgrade to dev_* once, then dev_* is locked against customer spoofing
  await assertSucceeds(
    aliceVerifiedDb.collection("app_installs").doc(ALICE_UID).set({
      installId: "inst_legacy_001",
      userId: ALICE_UID,
      deviceModel: "Samsung S24",
      countryLocale: "IN",
      registered: true,
      installedAt: past,
      updatedAt: past,
    })
  );
  await assertSucceeds(
    aliceVerifiedDb.collection("app_installs").doc(ALICE_UID).update({
      installId: "dev_abc1234567890fedcba",
      updatedAt: new Date(Date.now() - 180),
    })
  );
  await assertFails(
    aliceVerifiedDb.collection("app_installs").doc(ALICE_UID).update({
      installId: "dev_spoofed_new_phone_999",
      updatedAt: new Date(Date.now() - 150),
    })
  );
  // Admin can still update/delete app_installs and user accounts
  await assertSucceeds(
    realAdminDb.collection("app_installs").doc(ALICE_UID).update({
      installId: "dev_admin_corrected_id",
      updatedAt: new Date(Date.now() - 100),
    })
  );
  await assertSucceeds(realAdminDb.collection("users").doc(ALICE_UID).delete());
});

test("Atomic NFT sell returns principal to Main Wallet (usdcBalance) and credits 3% profit to Earnings Wallet", async () => {
  const past = new Date(Date.now() - 5000);
  const aliceDb = testEnv.authenticatedContext(ALICE_UID, {
    email: "alice@gmail.com",
    email_verified: true,
  }).firestore();

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).set(
      buildUserProfilePayload(ALICE_UID, past, { email: "alice@gmail.com", usdcBalance: 0.0 })
    )
  );
  await assertSucceeds(
    aliceDb.collection("nfts").doc("nft_sell_split_1").set(
      buildNftPayload(ALICE_UID, past, { currencySymbol: "USDT", priceCrypto: 100.0, listed: false })
    )
  );

  // 1. Standalone usdcBalance self-credit without selling NFT must FAIL
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      usdcBalance: 100.0,
      lastSoldNftId: "nft_sell_split_1",
      updatedAt: new Date(Date.now() - 400),
    })
  );

  // 2. Atomic batch trying to inflate usdcBalance beyond NFT priceCrypto (150 > 100) must FAIL
  const badBatch = aliceDb.batch();
  badBatch.update(aliceDb.collection("nfts").doc("nft_sell_split_1"), {
    ownerId: "luna_liquidity_pool",
    ownerName: "LunaNFT Marketplace",
    listed: true,
    updatedAt: new Date(Date.now() - 300),
  });
  badBatch.update(aliceDb.collection("users").doc(ALICE_UID), {
    usdcBalance: 150.0,
    nftSalesEarningsUsdt: 3.0,
    lastSoldNftId: "nft_sell_split_1",
    updatedAt: new Date(Date.now() - 300),
  });
  await assertFails(badBatch.commit());

  // 3. Valid atomic batch returning 100 USDT principal to Main Wallet and crediting 3 USDT (3%) to Earnings Wallet must SUCCEED
  const goodBatch = aliceDb.batch();
  goodBatch.update(aliceDb.collection("nfts").doc("nft_sell_split_1"), {
    ownerId: "luna_liquidity_pool",
    ownerName: "LunaNFT Marketplace",
    listed: true,
    updatedAt: new Date(Date.now() - 200),
  });
  goodBatch.update(aliceDb.collection("users").doc(ALICE_UID), {
    usdcBalance: 100.0,
    nftSalesEarningsUsdt: 3.0,
    lastSoldNftId: "nft_sell_split_1",
    updatedAt: new Date(Date.now() - 200),
  });
  await assertSucceeds(goodBatch.commit());

  // 4. Reusing already-sold lastSoldNftId to mint more usdcBalance must FAIL
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      usdcBalance: 200.0,
      lastSoldNftId: "nft_sell_split_1",
      updatedAt: new Date(Date.now() - 100),
    })
  );
});

test("4-Level Referral Chain: node creation, anti-spoofing, upline arrayContains query, and Admin sync", async () => {
  const past = new Date(Date.now() - 5000);
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const adminDb = testEnv.authenticatedContext("client_admin_chain", {
    email: "Sonamnft648@gmail.com",
    email_verified: true,
  }).firestore();

  // 1. Customer attempting to spoof activeDepositor=true or totalDepositedUsd=500 on create must FAIL
  await assertFails(
    bobDb.collection("referral_chain").doc(BOB_UID).set({
      userId: BOB_UID,
      displayName: "Bob Spoofer",
      referralCode: "LUNABOB1",
      walletNumber: "1000222233",
      level1UplineCode: "LUNAALICE",
      level2UplineCode: "",
      level3UplineCode: "",
      level4UplineCode: "",
      uplineCodes: ["LUNAALICE"],
      activeDepositor: true,
      totalDepositedUsd: 500,
      joinedAt: past,
      updatedAt: past,
    })
  );

  // 2. Valid customer creation with activeDepositor=false and totalDepositedUsd=0 SUCCEEDS
  await assertSucceeds(
    bobDb.collection("referral_chain").doc(BOB_UID).set({
      userId: BOB_UID,
      displayName: "Bob Trader",
      referralCode: "LUNABOB1",
      walletNumber: "1000222233",
      level1UplineCode: "LUNAALICE",
      level2UplineCode: "LUNAUP2",
      level3UplineCode: "LUNAUP3",
      level4UplineCode: "LUNAUP4",
      uplineCodes: ["LUNAALICE", "LUNAUP2", "LUNAUP3", "LUNAUP4"],
      activeDepositor: false,
      totalDepositedUsd: 0,
      joinedAt: past,
      updatedAt: past,
    })
  );

  // 3. Customer trying to self-promote activeDepositor=true on update must FAIL
  await assertFails(
    bobDb.collection("referral_chain").doc(BOB_UID).update({
      activeDepositor: true,
      totalDepositedUsd: 100,
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // 4. Customer trying to switch upline after already bound must FAIL
  await assertFails(
    bobDb.collection("referral_chain").doc(BOB_UID).update({
      level1UplineCode: "LUNAFK99",
      uplineCodes: ["LUNAFK99"],
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // 5. Admin updating activeDepositor & totalDepositedUsd after 100+ USDT deposit approval SUCCEEDS
  await assertSucceeds(
    adminDb.collection("referral_chain").doc(BOB_UID).update({
      activeDepositor: true,
      totalDepositedUsd: 150,
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // 6. Upline querying their 4-level chain via whereArrayContains("uplineCodes", code) SUCCEEDS
  await assertSucceeds(
    aliceDb
      .collection("referral_chain")
      .where("uplineCodes", "array-contains", "LUNAALICE")
      .limit(200)
      .get()
  );
});

test("Verified On-Chain USDT Auto-Credit: atomic credit succeeds once and blocks replay or fake credit", async () => {
  const past = new Date(Date.now() - 5000);
  const txHash = "a1b2c3d4e5f60718293a4b5c6d7e8f90a1b2c3d4e5f60718293a4b5c6d7e8f90";
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();

  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    const db = ctx.firestore();
    await db.collection("users").doc(ALICE_UID).set(buildUserProfilePayload(ALICE_UID, past, { displayName: "AliceAuto" }));
    await db.collection("referral_chain").doc(ALICE_UID).set({
      userId: ALICE_UID,
      displayName: "AliceAuto",
      referralCode: "NOVA7777",
      walletNumber: "1000111222",
      level1UplineCode: "LUNAUP1",
      level2UplineCode: "",
      level3UplineCode: "",
      level4UplineCode: "",
      uplineCodes: ["LUNAUP1"],
      activeDepositor: false,
      totalDepositedUsd: 0,
      joinedAt: past,
      updatedAt: past,
    });
  });

  // 1. Standalone user balance credit without atomic /verified_deposits lock must FAIL
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      usdcBalance: 120.0,
      totalDepositedUsd: 120.0,
      depositCount: 1,
      lastVerifiedDepositHash: txHash,
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // 2. Valid atomic batch creating /verified_deposits/{txHash}, crediting 120 USDT, confirming tx, and activating chain node SUCCEEDS
  const goodBatch = aliceDb.batch();
  goodBatch.set(aliceDb.collection("verified_deposits").doc(txHash), {
    userId: ALICE_UID,
    txHash,
    amount: 120.0,
    recipientAddress: "TR7NHqjeKQxGTCi8q8ZY4pL8otSzgjLj6t",
    chain: "USDT (TRC20)",
    verifiedOnChain: true,
    createdAt: new Date(Date.now() - 800),
  });
  goodBatch.update(aliceDb.collection("users").doc(ALICE_UID), {
    usdcBalance: 120.0,
    totalDepositedUsd: 120.0,
    depositCount: 1,
    lastVerifiedDepositHash: txHash,
    updatedAt: new Date(Date.now() - 800),
  });
  goodBatch.set(aliceDb.collection("users").doc(ALICE_UID).collection("transactions").doc("tx_auto_1"), {
    userId: ALICE_UID,
    txType: "DEPOSIT",
    title: "Auto-Verified Deposit: 120.00 USDT (USDT (TRC20))",
    amount: 120.0,
    currency: "USDT",
    gasFee: 0.0,
    chain: "USDT (TRC20)",
    counterpartyAddress: "TR7NHqjeKQxGTCi8q8ZY4pL8otSzgjLj6t",
    txHash,
    status: "CONFIRMED",
    createdAt: new Date(Date.now() - 800),
  });
  goodBatch.update(aliceDb.collection("referral_chain").doc(ALICE_UID), {
    totalDepositedUsd: 120.0,
    activeDepositor: true,
    updatedAt: new Date(Date.now() - 800),
  });
  await assertSucceeds(goodBatch.commit());

  // 3. Replaying the exact same txHash a second time must FAIL
  const replayBatch = aliceDb.batch();
  replayBatch.set(aliceDb.collection("verified_deposits").doc(txHash), {
    userId: ALICE_UID,
    txHash,
    amount: 120.0,
    recipientAddress: "TR7NHqjeKQxGTCi8q8ZY4pL8otSzgjLj6t",
    chain: "USDT (TRC20)",
    verifiedOnChain: true,
    createdAt: new Date(Date.now() - 300),
  });
  replayBatch.update(aliceDb.collection("users").doc(ALICE_UID), {
    usdcBalance: 240.0,
    totalDepositedUsd: 240.0,
    depositCount: 2,
    lastVerifiedDepositHash: txHash,
    updatedAt: new Date(Date.now() - 300),
  });
  await assertFails(replayBatch.commit());
});



