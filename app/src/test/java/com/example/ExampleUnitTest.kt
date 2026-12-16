package com.example

import com.example.data.billing.PlayBillingManager
import com.example.data.billing.PlayBillingUiState
import com.example.data.remote.FacilityRepository
import com.example.data.remote.FlutterwaveClient
import com.example.data.remote.FlutterwaveConfig
import com.example.data.remote.SolanaMainnetRpcClient
import com.example.data.remote.SolanaSecretsConfig
import com.example.data.remote.WalletRepository
import com.example.domain.model.ActivityConfirmationStatus
import com.example.domain.model.ActivityType
import com.example.domain.model.AiTool
import com.example.domain.model.AppLanguage
import com.example.domain.model.BodyMetricsHelper
import com.example.domain.model.EmergencyCategory
import com.example.domain.model.Facility
import com.example.domain.model.FacilityType
import com.example.domain.model.RoutePoint
import com.example.domain.model.SubscriptionTier
import com.example.domain.model.UserProfile
import com.example.domain.model.WalletSegment
import com.example.domain.model.WalletTransaction
import com.example.service.AutoActivityEngine
import com.example.service.AutoTrackingPrompt
import com.example.service.AutoTrackingStateHolder
import com.example.service.LocationPowerProfile
import com.example.service.SleepChimePlayer
import com.example.service.SleepSignalSnapshot
import com.example.ui.components.GoogleMapsConfig
import com.example.ui.localization.stringsFor
import com.example.ui.screens.buildGooglePlayMarketUri
import com.example.ui.screens.buildGooglePlayWebUri
import com.example.ui.screens.buildSosAlertMessage
import com.example.ui.screens.buildSupportEmailBody
import com.example.ui.screens.computeCryptoQuickAmount
import com.example.ui.screens.filterSegmentTransactions
import com.example.ui.screens.formatTransactionDayHeader
import com.example.ui.viewmodel.MainUiState
import okio.ByteString.Companion.toByteString
import org.sol4k.Keypair
import org.sol4k.TransactionMessage
import org.sol4k.VersionedTransaction
import org.sol4k.instruction.TransferInstruction
import com.example.util.GeoUtils
import com.example.util.InputSanitizers
import com.example.util.NigerianBanks
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File
import java.util.Calendar
import java.util.TimeZone

class ExampleUnitTest {

    @Test
    fun ngnToKobo_roundsFloatingPointAccurately() {
        assertEquals(1999L, InputSanitizers.ngnToKobo(19.99))
        assertEquals(123817L, InputSanitizers.ngnToKobo(1238.17))
        assertEquals(500000L, InputSanitizers.ngnToKobo(5000.0))
    }

    @Test(expected = IllegalArgumentException::class)
    fun ngnToKobo_rejectsZeroOrNegativeOrNonFinite() {
        InputSanitizers.ngnToKobo(Double.NaN)
    }

    @Test
    fun sanitizeDecimalInput_preventsMultipleDotsAndLimitsDecimals() {
        assertEquals("123.45", InputSanitizers.sanitizeDecimalInput("12a3.4.56", maxDecimalPlaces = 2))
        assertEquals("0.50", InputSanitizers.sanitizeDecimalInput(".509", maxDecimalPlaces = 2))
        assertEquals("1.260377", InputSanitizers.sanitizeDecimalInput("1.2603779", maxDecimalPlaces = 6))
        assertEquals("", InputSanitizers.sanitizeDecimalInput("abc", maxDecimalPlaces = 2))
    }

    @Test
    fun isValidPin_checksExactFourDigits() {
        assertTrue(InputSanitizers.isValidPin("0429"))
        assertFalse(InputSanitizers.isValidPin("123"))
        assertFalse(InputSanitizers.isValidPin("12345"))
        assertFalse(InputSanitizers.isValidPin("12a4"))
    }

    @Test
    fun geoUtils_computesDistanceAndDuration() {
        val lagosToAbujaKm = GeoUtils.haversineKm(6.5244, 3.3792, 9.0765, 7.3986)
        assertTrue(lagosToAbujaKm in 500.0..560.0)
        assertEquals("01:02:05", GeoUtils.formatDurationHms(3725L))
    }

    @Test
    fun mainUiState_isOfflineModeCombinesNetworkAndManualToggle() {
        assertFalse(MainUiState(isNetworkConnected = true, manualOfflineMode = false).isOfflineMode)
        assertTrue(MainUiState(isNetworkConnected = false, manualOfflineMode = false).isOfflineMode)
        assertTrue(MainUiState(isNetworkConnected = true, manualOfflineMode = true).isOfflineMode)
        assertTrue(MainUiState(isNetworkConnected = false, manualOfflineMode = true).isOfflineMode)
    }

    @Test
    fun offlineStrings_populatedAcrossAllSupportedLanguages() {
        val english = stringsFor(AppLanguage.ENGLISH)
        AppLanguage.entries.forEach { lang ->
            val s = stringsFor(lang)
            assertEquals(lang, s.language)
            assertTrue(s.offlineBannerNetworkLost.isNotBlank())
            assertTrue(s.offlineBannerManual.isNotBlank())
            assertTrue(s.manualOfflineTitle.isNotBlank())
            assertTrue(s.offlineFirstAidTitle.isNotBlank())
            assertTrue(s.offlineAiTitle.isNotBlank())
            assertTrue(s.tabHome.isNotBlank())
            assertTrue(s.tabExplore.isNotBlank())
            assertTrue(s.tabActivities.isNotBlank())
            assertTrue(s.tabYou.isNotBlank())
            assertTrue(s.emergencyWalletTitle.isNotBlank())
            assertTrue(s.appSettingsTitle.isNotBlank())
            assertTrue(s.profileWelcomeSubtitle.isNotBlank())
            assertTrue(s.profileWelcomeGreeting("Ada").contains("Ada"))
            assertTrue(s.aiCoachTitle.isNotBlank())
            assertTrue(s.aiCoachSubtitle.isNotBlank())
            assertTrue(s.openAiCoachLabel.isNotBlank())
            assertTrue(s.offlineFirstAidItems().isNotEmpty())

            FacilityType.entries.forEach { type ->
                assertTrue(s.facilityTypeLabel(type).isNotBlank())
            }
            AiTool.entries.forEach { tool ->
                assertTrue(s.aiToolTitle(tool).isNotBlank())
                assertTrue(s.aiToolDesc(tool).isNotBlank())
                assertTrue(s.aiToolPlaceholder(tool).isNotBlank())
                assertTrue(s.aiStarterPrompts(tool).isNotEmpty())
            }
            EmergencyCategory.entries.forEach { category ->
                assertTrue(s.emergencyCategoryLabel(category).isNotBlank())
            }
            ActivityType.entries.filter { it != ActivityType.NONE }.forEach { act ->
                assertTrue(s.activityTypeLabel(act).isNotBlank())
            }

            assertTrue(s.sosCenterTitle().isNotBlank())
            assertTrue(s.sosCenterSubtitle().isNotBlank())
            assertTrue(s.sosTapToActivateLabel().isNotBlank())
            assertTrue(s.sosCountdownText(5).contains("5"))
            assertTrue(s.sosSendNowLabel().isNotBlank())
            assertTrue(s.sosAlertActiveTitle().isNotBlank())
            assertTrue(s.sosSendSmsLabel().isNotBlank())
            assertTrue(s.sosShareAlertLabel().isNotBlank())
            assertTrue(s.sosResetLabel().isNotBlank())
            assertTrue(s.sosHotlinesHeader().isNotBlank())
            assertTrue(s.sosTrustedContactHeader().isNotBlank())
            assertTrue(s.sosMedicalCardHeader().isNotBlank())
            assertTrue(s.sosOpenCenterLabel().isNotBlank())
            assertTrue(s.connectSolanaWalletLabel().isNotBlank())
            assertTrue(s.dynamicConnectSubtitle().isNotBlank())
            assertTrue(s.disconnectWalletLabel().isNotBlank())
            assertTrue(s.aboutAppTitle().isNotBlank())
            assertTrue(s.aboutAppSubtitle().isNotBlank())
            assertTrue(s.aboutHeroTagline().isNotBlank())
            assertTrue(s.aboutMissionHeading().isNotBlank())
            assertTrue(s.aboutMissionBody().isNotBlank())
            assertTrue(s.aboutCoreCapabilitiesHeading().isNotBlank())
            assertTrue(s.aboutAppDetailsHeading().isNotBlank())
            assertTrue(s.aboutDataAttributionHeading().isNotBlank())
            assertTrue(s.aboutDataAttributionBody().isNotBlank())
            assertTrue(s.aboutConnectHeading().isNotBlank())
            assertTrue(s.aboutVisitWebsiteLabel().isNotBlank())
            assertTrue(s.aboutEmailSupportLabel().isNotBlank())
            assertTrue(s.exitAppDialogTitle().isNotBlank())
            assertTrue(s.exitAppDialogBody().isNotBlank())
            assertTrue(s.exitAppConfirmLabel().isNotBlank())
            assertTrue(s.exitAppStayLabel().isNotBlank())
            assertTrue(s.shareAppTitle().isNotBlank())
            assertTrue(s.shareAppSubtitle().isNotBlank())
            assertTrue(s.shareAppMessage().contains("https://care.isabi.cloud"))

            if (lang != AppLanguage.ENGLISH) {
                assertNotEquals(english.signInDashboardSubtitle, s.signInDashboardSubtitle)
                assertNotEquals(english.languageHelper, s.languageHelper)
                assertNotEquals(english.aiGreetingSubtitle, s.aiGreetingSubtitle)
            }
        }
    }

    @Test
    fun buildSosAlertMessage_includesLocationMedicalIdAndNearestFacility() {
        val profile = UserProfile(
            id = "u1",
            userId = "u1",
            fullName = "Ada Okafor",
            bloodType = "O+",
            genotype = "AA",
            height = "175 cm",
            weight = "70 kg",
            organDonor = "Yes",
            allergies = "Penicillin",
            medicalConditions = "Asthma",
            currentMedications = "Salbutamol inhaler",
            primaryHospitalName = "Lagoon Hospital",
            primaryHospitalNumber = "+23414484500",
            shareLocationInSos = true
        )
        val facility = Facility(
            id = "f1",
            name = "Lagos General Hospital",
            type = FacilityType.HOSPITAL,
            state = "Lagos",
            address = "Broad St, Lagos",
            latitude = 6.4531,
            longitude = 3.3958,
            phone = "+2348099441122"
        )
        val msg = buildSosAlertMessage(
            senderName = "Ada Okafor",
            userLat = 6.5244,
            userLng = 3.3792,
            shareLocation = true,
            profile = profile,
            nearestFacility = facility
        )
        assertTrue(msg.contains("Ada Okafor"))
        assertTrue(msg.contains("6.52440, 3.37920"))
        assertTrue(msg.contains("https://maps.google.com/?q=6.52440,3.37920"))
        assertTrue(msg.contains("Blood O+"))
        assertTrue(msg.contains("Genotype: AA"))
        assertTrue(msg.contains("Height: 175 cm"))
        assertTrue(msg.contains("Weight: 70 kg"))
        assertTrue(msg.contains("Organ Donor: Yes"))
        assertTrue(msg.contains("Penicillin"))
        assertTrue(msg.contains("Salbutamol inhaler"))
        assertTrue(msg.contains("Lagoon Hospital"))
        assertTrue(msg.contains("Lagos General Hospital"))
    }

    @Test
    fun solanaSecretsConfig_validatesAndRedactsSecrets() {
        assertFalse(SolanaSecretsConfig.isValidRpcUrl("YOUR_SOLANA_RPC_URL"))
        assertFalse(SolanaSecretsConfig.isValidRpcUrl("http://insecure-rpc.example"))
        assertTrue(SolanaSecretsConfig.isValidRpcUrl("https://mainnet.helius-rpc.com/?api-key=sample-123"))

        val sanitized = SolanaSecretsConfig.sanitizeUrlForLogs("https://mainnet.helius-rpc.com/?api-key=sample-secret-key")
        assertEquals("https://mainnet.helius-rpc.com/?[redacted]", sanitized)
        assertFalse(sanitized.contains("sample-secret-key"))

        val redactedMsg = SolanaSecretsConfig.redactSecretsFromMessage("Failed calling https://rpc.test/?api-key=abc123 with Bearer xyz.jwt.token")
        assertFalse(redactedMsg.contains("abc123"))
        assertFalse(redactedMsg.contains("xyz.jwt.token"))
    }

    @Test
    fun solanaUnitConversions_andKeypairGenerationAreAccurate() {
        assertEquals(1_500_000_000L, SolanaSecretsConfig.solToLamports(1.5))
        assertEquals(25_250_000L, SolanaSecretsConfig.usdcToMicroUnits(25.25))
        assertEquals(0.5, SolanaSecretsConfig.lamportsToSol(500_000_000L), 1e-9)
        assertEquals(12.34, SolanaSecretsConfig.microUnitsToUsdc(12_340_000L), 1e-9)

        val rpcClient = SolanaMainnetRpcClient()
        val kp = rpcClient.generateNewKeypair()
        assertTrue(rpcClient.isValidSolanaAddress(kp.publicKeyBase58))
        val reimported = rpcClient.importKeypair(kp.secretKeyBase58)
        assertTrue(reimported.isSuccess)
        assertEquals(kp.publicKeyBase58, reimported.getOrNull()?.publicKeyBase58)
        assertFalse(rpcClient.isValidSolanaAddress("not-a-valid-solana-key"))
    }

    @Test
    fun googleMapsConfig_validatesApiKeys() {
        assertFalse(GoogleMapsConfig.isValidApiKey(null))
        assertFalse(GoogleMapsConfig.isValidApiKey(""))
        assertFalse(GoogleMapsConfig.isValidApiKey("YOUR_GOOGLE_MAPS_API_KEY"))
        assertFalse(GoogleMapsConfig.isValidApiKey("placeholder-key-1234567890"))
        assertFalse(GoogleMapsConfig.isValidApiKey("AIzaSyShort"))
        assertFalse(GoogleMapsConfig.isValidApiKey("AIzaSyKey With Spaces 123456789"))
        assertTrue(GoogleMapsConfig.isValidApiKey("AIzaSyD-ExampleValidKey1234567890abcd"))
    }

    @Test
    fun playBilling_mapsProductIdsResolvesHighestTierAndFormatsPeriod() {
        assertEquals(listOf("isabicare_plus_monthly"), SubscriptionTier.paidProductIds)
        assertEquals(SubscriptionTier.PLUS, SubscriptionTier.fromPlayProductId("isabicare_plus_monthly"))
        assertEquals(null, SubscriptionTier.fromPlayProductId("isabicare_family_monthly"))
        assertEquals(null, SubscriptionTier.fromPlayProductId("unknown_sku"))
        assertEquals(null, SubscriptionTier.fromPlayProductId(null))

        assertEquals(SubscriptionTier.FREE, PlayBillingManager.resolveHighestTier(emptyList()))
        assertEquals(SubscriptionTier.PLUS, PlayBillingManager.resolveHighestTier(listOf("isabicare_plus_monthly")))
        assertEquals(
            SubscriptionTier.FREE,
            PlayBillingManager.resolveHighestTier(listOf("isabicare_family_monthly"))
        )

        assertEquals("week", PlayBillingUiState.formatIsoBillingPeriod("P1W"))
        assertEquals("month", PlayBillingUiState.formatIsoBillingPeriod("P1M"))
        assertEquals("3 months", PlayBillingUiState.formatIsoBillingPeriod("P3M"))
        assertEquals("6 months", PlayBillingUiState.formatIsoBillingPeriod("P6M"))
        assertEquals("year", PlayBillingUiState.formatIsoBillingPeriod("P1Y"))
        assertEquals("", PlayBillingUiState.formatIsoBillingPeriod(null))
    }

    @Test
    fun flutterwaveConfig_validatesKeysUrlsInputsAndRedactsSecrets() {
        assertFalse(FlutterwaveConfig.isValidPublicKey(null))
        assertFalse(FlutterwaveConfig.isValidPublicKey("YOUR_FLUTTERWAVE_PUBLIC_KEY"))
        assertFalse(FlutterwaveConfig.isValidPublicKey("FLWSECK_TEST-wrongprefix1234567890"))
        assertTrue(FlutterwaveConfig.isValidPublicKey("FLWPUBK_TEST-1234567890abcdef12345678-X"))
        assertTrue(FlutterwaveConfig.isValidPublicKey("FLWPUBK-1234567890abcdef12345678-X"))

        assertFalse(FlutterwaveConfig.isValidSecretKey(""))
        assertFalse(FlutterwaveConfig.isValidSecretKey("YOUR_FLUTTERWAVE_SECRET_KEY"))
        assertFalse(FlutterwaveConfig.isValidSecretKey("FLWSECK_TEST-short"))
        assertTrue(FlutterwaveConfig.isValidSecretKey("FLWSECK_TEST-1234567890abcdef12345678-X"))
        assertTrue(FlutterwaveConfig.isValidSecretKey("FLWSECK-1234567890abcdef12345678-X"))

        assertTrue(FlutterwaveConfig.isAllowedCheckoutUrl("https://checkout.flutterwave.com/v3/hosted/pay/abc123"))
        assertTrue(FlutterwaveConfig.isAllowedCheckoutUrl("https://checkout-v3-ui-prod.f4b-flutterwave.com/pay/xyz"))
        assertFalse(FlutterwaveConfig.isAllowedCheckoutUrl("http://checkout.flutterwave.com/pay"))
        assertFalse(FlutterwaveConfig.isAllowedCheckoutUrl("javascript:alert(1)"))
        assertFalse(FlutterwaveConfig.isAllowedCheckoutUrl("https://checkout.flutterwave.com.evil.example/pay"))

        assertEquals("FLW-ISABI-12345", FlutterwaveConfig.sanitizeTxRef("  FLW-ISABI-12345 "))
        assertEquals(null, FlutterwaveConfig.sanitizeTxRef("bad ref with spaces"))
        assertEquals(null, FlutterwaveConfig.sanitizeTxRef("ab"))
        assertEquals("9876543", FlutterwaveConfig.sanitizeTransactionId("9876543"))
        assertEquals(null, FlutterwaveConfig.sanitizeTransactionId("98765abc"))

        val redacted = FlutterwaveConfig.redactSecretsFromMessage(
            "Auth failed with Bearer FLWSECK_TEST-supersecretvalue123456 and FLWPUBK_TEST-publicvalue123456"
        )
        assertFalse(redacted.contains("supersecretvalue"))
        assertFalse(redacted.contains("publicvalue"))
    }

    @Test
    fun flutterwaveClient_parsesValidVerificationAndRejectsInvalidPayloads() {
        val client = FlutterwaveClient()
        val okJson = """
            {
              "status": "success",
              "message": "Transaction fetched successfully",
              "data": {
                "id": 4912345,
                "tx_ref": "FLW-ISABI-1700000000000-1234",
                "flw_ref": "FLW-MOCK-REF",
                "amount": 5000,
                "currency": "NGN",
                "status": "successful",
                "payment_type": "bank_transfer"
              }
            }
        """.trimIndent()
        val okRes = client.parseVerificationResponse(okJson)
        assertTrue(okRes.isSuccess)
        val verified = okRes.getOrThrow()
        assertEquals("4912345", verified.transactionId)
        assertEquals("FLW-ISABI-1700000000000-1234", verified.txRef)
        assertEquals(5000.0, verified.amountNgn, 0.001)
        assertEquals("NGN", verified.currency)

        val failedStatusJson = okJson.replace("\"successful\"", "\"failed\"")
        assertTrue(client.parseVerificationResponse(failedStatusJson).isFailure)

        val usdJson = okJson.replace("\"NGN\"", "\"USD\"")
        assertTrue(client.parseVerificationResponse(usdJson).isFailure)

        val tinyAmountJson = okJson.replace("\"amount\": 5000", "\"amount\": 10")
        assertTrue(client.parseVerificationResponse(tinyAmountJson).isFailure)
    }

    @Test
    fun flutterwaveClient_parsesVirtualAccountAndCustomerTransfers() {
        val client = FlutterwaveClient()
        val staticVaJson = """
            {
              "status": "success",
              "message": "Virtual account created",
              "data": {
                "response_code": "02",
                "order_ref": "URF_1700000000_1234",
                "account_number": "7824829104",
                "bank_name": "WEMA BANK",
                "flw_ref": "FLW-VA-999111",
                "amount": 0,
                "expiry_date": "N/A"
              }
            }
        """.trimIndent()
        val staticRes = client.parseVirtualAccountResponse(
            jsonBody = staticVaJson,
            fallbackAccountName = "IsabiCare - Ada Okafor",
            isPermanent = true,
            expectedAmountNgn = 0.0
        )
        assertTrue(staticRes.isSuccess)
        val va = staticRes.getOrThrow()
        assertEquals("WEMA BANK", va.bankName)
        assertEquals("7824829104", va.accountNumber)
        assertEquals("URF_1700000000_1234", va.orderRef)
        assertTrue(va.isPermanent)

        val badVaJson = staticVaJson.replace("7824829104", "123")
        assertTrue(
            client.parseVirtualAccountResponse(badVaJson, "IsabiCare", true, 0.0).isFailure
        )

        val listJson = """
            {
              "status": "success",
              "data": [
                {
                  "id": 9001001,
                  "tx_ref": "FLW-VA-TX-001",
                  "flw_ref": "FLW-REF-001",
                  "amount": 15000,
                  "currency": "NGN",
                  "status": "successful",
                  "payment_type": "bank_transfer"
                },
                {
                  "id": 9001002,
                  "tx_ref": "FLW-VA-TX-002",
                  "flw_ref": "FLW-REF-002",
                  "amount": 5000,
                  "currency": "NGN",
                  "status": "failed",
                  "payment_type": "bank_transfer"
                },
                {
                  "id": 9001003,
                  "tx_ref": "FLW-VA-TX-003",
                  "flw_ref": "FLW-REF-003",
                  "amount": 200,
                  "currency": "USD",
                  "status": "successful",
                  "payment_type": "card"
                }
              ]
            }
        """.trimIndent()
        val listRes = client.parseCustomerTransactionsResponse(listJson)
        assertTrue(listRes.isSuccess)
        val txs = listRes.getOrThrow()
        assertEquals(1, txs.size)
        assertEquals("9001001", txs.first().transactionId)
        assertEquals(15000.0, txs.first().amountNgn, 0.001)
    }

    @Test
    fun solanaRpcClient_parsesIncomingAndOutgoingSolAndUsdcTransfers() {
        val owner = "OwnerWallet1111111111111111111111111111111"
        val sender = "SenderWallet222222222222222222222222222222"
        val recipient = "RecipWallet3333333333333333333333333333333"
        val ownerUsdcAta = "OwnerUsdcAta444444444444444444444444444444"
        val senderUsdcAta = "SenderUsdcAta55555555555555555555555555555"

        // 1. Incoming SOL deposit to connected MWA wallet
        val solDepositJson = """
            {
              "blockTime": 1733500000,
              "transaction": {
                "message": {
                  "accountKeys": [
                    {"pubkey": "$sender", "signer": true, "writable": true},
                    {"pubkey": "$owner", "signer": false, "writable": true},
                    {"pubkey": "11111111111111111111111111111111", "signer": false, "writable": false}
                  ]
                }
              },
              "meta": {
                "err": null,
                "fee": 5000,
                "preBalances": [2000000000, 100000000, 1],
                "postBalances": [1499995000, 600000000, 1],
                "preTokenBalances": [],
                "postTokenBalances": []
              }
            }
        """.trimIndent()
        val parsedSolDeposit = SolanaMainnetRpcClient.parseSolanaTransferFromRpcResult(
            resultJson = solDepositJson,
            signature = "5SolDepositSig111111111111111111111111111111111",
            fallbackBlockTimeSec = null,
            ownerAddress = owner
        )
        assertNotNull(parsedSolDeposit)
        assertEquals("crypto_receive", parsedSolDeposit!!.txType)
        assertEquals("SOL", parsedSolDeposit.currency)
        assertEquals(0.5, parsedSolDeposit.amount, 1e-9)
        assertEquals(sender, parsedSolDeposit.counterparty)
        assertEquals(1733500000L, parsedSolDeposit.blockTimeSec)

        // 2. Incoming USDC deposit via Associated Token Account (owner not directly in accountKeys)
        val usdcDepositJson = """
            {
              "blockTime": 1733500500,
              "transaction": {
                "message": {
                  "accountKeys": [
                    {"pubkey": "$sender", "signer": true, "writable": true},
                    {"pubkey": "$senderUsdcAta", "signer": false, "writable": true},
                    {"pubkey": "$ownerUsdcAta", "signer": false, "writable": true}
                  ]
                }
              },
              "meta": {
                "err": null,
                "fee": 5000,
                "preBalances": [1000000000, 2039280, 2039280],
                "postBalances": [999995000, 2039280, 2039280],
                "preTokenBalances": [
                  {
                    "accountIndex": 1,
                    "mint": "${SolanaSecretsConfig.USDC_MAINNET_MINT}",
                    "owner": "$sender",
                    "uiTokenAmount": {"amount": "50000000"}
                  },
                  {
                    "accountIndex": 2,
                    "mint": "${SolanaSecretsConfig.USDC_MAINNET_MINT}",
                    "owner": "$owner",
                    "uiTokenAmount": {"amount": "10000000"}
                  }
                ],
                "postTokenBalances": [
                  {
                    "accountIndex": 1,
                    "mint": "${SolanaSecretsConfig.USDC_MAINNET_MINT}",
                    "owner": "$sender",
                    "uiTokenAmount": {"amount": "25000000"}
                  },
                  {
                    "accountIndex": 2,
                    "mint": "${SolanaSecretsConfig.USDC_MAINNET_MINT}",
                    "owner": "$owner",
                    "uiTokenAmount": {"amount": "35000000"}
                  }
                ]
              }
            }
        """.trimIndent()
        val parsedUsdcDeposit = SolanaMainnetRpcClient.parseSolanaTransferFromRpcResult(
            resultJson = usdcDepositJson,
            signature = "5UsdcDepositSig22222222222222222222222222222222",
            fallbackBlockTimeSec = null,
            ownerAddress = owner,
            usdcTokenAccounts = setOf(ownerUsdcAta)
        )
        assertNotNull(parsedUsdcDeposit)
        assertEquals("crypto_receive", parsedUsdcDeposit!!.txType)
        assertEquals("USDC", parsedUsdcDeposit.currency)
        assertEquals(25.0, parsedUsdcDeposit.amount, 1e-9)
        assertEquals(sender, parsedUsdcDeposit.counterparty)

        // 3. Outgoing SOL send from MWA wallet (fee deducted cleanly)
        val solSendJson = """
            {
              "blockTime": 1733500900,
              "transaction": {
                "message": {
                  "accountKeys": [
                    {"pubkey": "$owner", "signer": true, "writable": true},
                    {"pubkey": "$recipient", "signer": false, "writable": true}
                  ]
                }
              },
              "meta": {
                "err": null,
                "fee": 5000,
                "preBalances": [1000000000, 500000000],
                "postBalances": [749995000, 750000000],
                "preTokenBalances": [],
                "postTokenBalances": []
              }
            }
        """.trimIndent()
        val parsedSolSend = SolanaMainnetRpcClient.parseSolanaTransferFromRpcResult(
            resultJson = solSendJson,
            signature = "5SolSendSig333333333333333333333333333333333333",
            fallbackBlockTimeSec = null,
            ownerAddress = owner
        )
        assertNotNull(parsedSolSend)
        assertEquals("crypto_send", parsedSolSend!!.txType)
        assertEquals("SOL", parsedSolSend.currency)
        assertEquals(0.25, parsedSolSend.amount, 1e-9)
        assertEquals(recipient, parsedSolSend.counterparty)

        // 4. Failed transaction is ignored
        val failedTxJson = solDepositJson.replace("\"err\": null", "\"err\": {\"InstructionError\": \"Failed\"}")
        assertNull(
            SolanaMainnetRpcClient.parseSolanaTransferFromRpcResult(
                resultJson = failedTxJson,
                signature = "5FailedSig4444444444444444444444444444444444444",
                fallbackBlockTimeSec = null,
                ownerAddress = owner
            )
        )
    }

    @Test
    fun flutterwaveConfig_parsesDynamicVirtualAccountExpiryAndFormatsCountdown() {
        val nowMs = 1_765_000_000_000L // 2025-12-06 05:46:40 UTC
        val fallbackTtl = 60L * 60L * 1000L

        // Blank and "N/A" fall back to 1-hour TTL
        assertEquals(nowMs + fallbackTtl, FlutterwaveConfig.parseVirtualAccountExpiryMs("", nowMs, fallbackTtl))
        assertEquals(nowMs + fallbackTtl, FlutterwaveConfig.parseVirtualAccountExpiryMs("N/A", nowMs, fallbackTtl))
        assertEquals(nowMs + fallbackTtl, FlutterwaveConfig.parseVirtualAccountExpiryMs(null, nowMs, fallbackTtl))

        // Valid future UTC expiry string within 24h is parsed accurately
        val parsedFuture = FlutterwaveConfig.parseVirtualAccountExpiryMs(
            expiryDate = "2025-12-06 06:16:40",
            nowMs = nowMs,
            fallbackTtlMs = fallbackTtl
        )
        assertEquals(nowMs + 30L * 60L * 1000L, parsedFuture)

        // Past expiry string falls back safely to default TTL
        val parsedPast = FlutterwaveConfig.parseVirtualAccountExpiryMs(
            expiryDate = "2025-12-06 04:00:00",
            nowMs = nowMs,
            fallbackTtlMs = fallbackTtl
        )
        assertEquals(nowMs + fallbackTtl, parsedPast)

        // Countdown formatter
        assertEquals("00:00", FlutterwaveConfig.formatVirtualAccountCountdown(0L))
        assertEquals("00:01", FlutterwaveConfig.formatVirtualAccountCountdown(500L))
        assertEquals("04:59", FlutterwaveConfig.formatVirtualAccountCountdown(299_000L))
        assertEquals("01:00:00", FlutterwaveConfig.formatVirtualAccountCountdown(3_600_000L))
        assertEquals("01:05:09", FlutterwaveConfig.formatVirtualAccountCountdown(3_909_000L))
    }

    @Test
    fun flutterwaveConfig_normalizesVpsProxyUrlAndValidatesProxySecret() {
        assertNull(FlutterwaveConfig.normalizeProxyBaseUrl(null))
        assertNull(FlutterwaveConfig.normalizeProxyBaseUrl(""))
        assertNull(FlutterwaveConfig.normalizeProxyBaseUrl("YOUR_FLUTTERWAVE_PROXY_URL"))
        assertNull(FlutterwaveConfig.normalizeProxyBaseUrl("http://flw.example.com"))
        assertNull(FlutterwaveConfig.normalizeProxyBaseUrl("https://flw.example.com?foo=bar"))

        assertEquals(
            "https://flw.isabi.cloud/v3",
            FlutterwaveConfig.normalizeProxyBaseUrl("https://flw.isabi.cloud")
        )
        assertEquals(
            "https://flw.isabi.cloud/v3",
            FlutterwaveConfig.normalizeProxyBaseUrl("https://flw.isabi.cloud/")
        )
        assertEquals(
            "https://flw.isabi.cloud/v3",
            FlutterwaveConfig.normalizeProxyBaseUrl("https://flw.isabi.cloud/v3/")
        )
        assertEquals(
            "https://flw.isabi.cloud/api/v3",
            FlutterwaveConfig.normalizeProxyBaseUrl("https://flw.isabi.cloud/api")
        )
        assertEquals(
            "https://care.isabi.cloud/flw-proxy.php",
            FlutterwaveConfig.normalizeProxyBaseUrl("https://care.isabi.cloud/flw-proxy.php")
        )
        assertTrue(FlutterwaveConfig.isPhpProxyUrl("https://care.isabi.cloud/flw-proxy.php"))
        assertFalse(FlutterwaveConfig.isPhpProxyUrl("https://flw.isabi.cloud/v3"))

        assertEquals(
            "https://care.isabi.cloud/flw-proxy.php?endpoint=%2Ftransfers",
            FlutterwaveConfig.buildRequestUrl("https://care.isabi.cloud/flw-proxy.php", "/transfers")
        )
        assertEquals(
            "https://care.isabi.cloud/flw-proxy.php?endpoint=%2Ftransactions&currency=NGN&status=successful",
            FlutterwaveConfig.buildRequestUrl(
                "https://care.isabi.cloud/flw-proxy.php",
                "/transactions?currency=NGN&status=successful"
            )
        )
        assertEquals(
            "https://flw.isabi.cloud/v3/transfers",
            FlutterwaveConfig.buildRequestUrl("https://flw.isabi.cloud/v3", "/transfers")
        )
        assertEquals(
            "https://api.flutterwave.com/v3/banks/NG",
            FlutterwaveConfig.buildRequestUrl(null, "/banks/NG")
        )

        assertFalse(FlutterwaveConfig.isValidProxySecret(null))
        assertFalse(FlutterwaveConfig.isValidProxySecret("YOUR_FLUTTERWAVE_PROXY_SECRET"))
        assertFalse(FlutterwaveConfig.isValidProxySecret("short"))
        assertFalse(FlutterwaveConfig.isValidProxySecret("has space inside"))
        assertTrue(FlutterwaveConfig.isValidProxySecret("isabi_vps_secret_9a8b7c6d"))
    }

    @Test
    fun walletRepository_filtersDonationReferencesAndResolvesP2pLookupKeys() {
        assertTrue(WalletRepository.isDonationReference("FLW-DON-1700000000-9912"))
        assertTrue(WalletRepository.isDonationReference("  flw-don-abc123 "))
        assertFalse(WalletRepository.isDonationReference("FLW-ISABI-1700000000-1234"))
        assertFalse(WalletRepository.isDonationReference("VA-1700000000-1234"))
        assertFalse(WalletRepository.isDonationReference(null))

        assertEquals("handle_adaokafor", WalletRepository.resolveRecipientLookupKey("@AdaOkafor"))
        assertEquals("handle_ada_01", WalletRepository.resolveRecipientLookupKey("ada_01"))
        val emailKey = WalletRepository.resolveRecipientLookupKey("Ada@Example.com")
        assertNotNull(emailKey)
        assertTrue(emailKey!!.startsWith("email_"))
        assertEquals(emailKey, WalletRepository.resolveRecipientLookupKey("  ada@example.com "))
        assertNull(WalletRepository.resolveRecipientLookupKey("   "))
    }

    @Test
    fun flutterwaveClient_returnsProxyAwareHttp401ErrorMessage() {
        val client = FlutterwaveClient()
        val proxyMsg = client.extractErrorMessage(null, 401, proxyConfigured = true)
        assertTrue(proxyMsg.contains("FLUTTERWAVE_PROXY_SECRET"))

        val directMsg = client.extractErrorMessage(null, 401, proxyConfigured = false)
        assertTrue(directMsg.contains("FLUTTERWAVE_SECRET_KEY"))
        assertFalse(directMsg.contains("FLUTTERWAVE_PROXY_SECRET"))
    }

    @Test
    fun transactionDayHeader_handlesNewYearsDayYesterdayBoundary() {
        val utc = TimeZone.getTimeZone("UTC")
        val jan1 = Calendar.getInstance(utc).apply {
            set(2026, Calendar.JANUARY, 1, 10, 0, 0)
            set(Calendar.MILLISECOND, 0)
        }
        val dec31 = Calendar.getInstance(utc).apply {
            set(2025, Calendar.DECEMBER, 31, 22, 30, 0)
            set(Calendar.MILLISECOND, 0)
        }
        val dec30 = Calendar.getInstance(utc).apply {
            set(2025, Calendar.DECEMBER, 30, 14, 0, 0)
            set(Calendar.MILLISECOND, 0)
        }

        assertEquals("Today", formatTransactionDayHeader(jan1.time, jan1))
        assertEquals("Yesterday", formatTransactionDayHeader(dec31.time, jan1))
        assertTrue(formatTransactionDayHeader(dec30.time, jan1).contains("2025"))
    }

    @Test
    fun bodyMetricsHelper_parsesNormalizesAndComputesBmiAccurately() {
        assertEquals(175.0, BodyMetricsHelper.parseHeightCm("175 cm")!!, 0.01)
        assertEquals(175.0, BodyMetricsHelper.parseHeightCm("1.75 m")!!, 0.01)
        assertEquals(175.26, BodyMetricsHelper.parseHeightCm("5'9\"")!!, 0.1)
        assertNull(BodyMetricsHelper.parseHeightCm("10 cm"))

        assertEquals(70.0, BodyMetricsHelper.parseWeightKg("70 kg")!!, 0.01)
        assertEquals(69.85, BodyMetricsHelper.parseWeightKg("154 lbs")!!, 0.1)
        assertNull(BodyMetricsHelper.parseWeightKg("0 kg"))

        assertEquals("175 cm", BodyMetricsHelper.normalizeHeightInput("175"))
        assertEquals("70 kg", BodyMetricsHelper.normalizeWeightInput("70"))
        assertEquals("5'9\"", BodyMetricsHelper.normalizeHeightInput("5'9\""))

        val healthy = BodyMetricsHelper.computeBmiSummary("175 cm", "70 kg")
        assertNotNull(healthy)
        assertEquals("22.9", healthy!!.formattedBmi)
        assertEquals("Healthy", healthy.category)

        val underweight = BodyMetricsHelper.computeBmiSummary("180 cm", "55 kg")
        assertEquals("Underweight", underweight?.category)

        val overweight = BodyMetricsHelper.computeBmiSummary("170 cm", "80 kg")
        assertEquals("Overweight", overweight?.category)

        val obese = BodyMetricsHelper.computeBmiSummary("170 cm", "95 kg")
        assertEquals("Obese", obese?.category)
    }

    @Test
    fun playStoreAndSupportHelpers_buildExpectedUrisAndDiagnostics() {
        assertEquals("market://details?id=com.isabi.care.app", buildGooglePlayMarketUri("com.isabi.care.app"))
        assertEquals(
            "https://play.google.com/store/apps/details?id=com.isabi.care.app",
            buildGooglePlayWebUri("com.isabi.care.app")
        )

        val body = buildSupportEmailBody(
            message = "Need help updating my hospital contact.",
            userEmail = "ada@example.com",
            appVersion = "v1.0 (1)",
            deviceLabel = "Google Pixel 9",
            androidRelease = "15"
        )
        assertTrue(body.contains("Need help updating my hospital contact."))
        assertTrue(body.contains("IsabiCare AI v1.0 (1)"))
        assertTrue(body.contains("Google Pixel 9"))
        assertTrue(body.contains("Android 15"))
        assertTrue(body.contains("ada@example.com"))
    }

    @Test
    fun filterSegmentTransactions_hidesCryptoHistoryWhenDisconnected() {
        val ngnTx = WalletTransaction(
            id = "tx_ngn_1",
            userId = "u1",
            txType = "deposit",
            displayAmount = 5000.0,
            currency = "NGN",
            description = "NGN Wallet Deposit"
        )
        val solTx = WalletTransaction(
            id = "tx_sol_1",
            userId = "u1",
            txType = "crypto_receive",
            displayAmount = 0.5,
            currency = "SOL",
            description = "SOL Received"
        )
        val usdcTx = WalletTransaction(
            id = "tx_usdc_1",
            userId = "u1",
            txType = "crypto_send",
            displayAmount = 25.0,
            currency = "USDC",
            description = "USDC Sent"
        )
        val allTxs = listOf(ngnTx, solTx, usdcTx)

        // Crypto tab when disconnected must hide all crypto transactions
        assertTrue(
            filterSegmentTransactions(allTxs, WalletSegment.CRYPTO, isCryptoConnected = false).isEmpty()
        )

        // Crypto tab when connected shows only non-NGN crypto transactions
        val connectedCrypto = filterSegmentTransactions(allTxs, WalletSegment.CRYPTO, isCryptoConnected = true)
        assertEquals(listOf("tx_sol_1", "tx_usdc_1"), connectedCrypto.map { it.id })

        // NGN tab always shows NGN transactions regardless of crypto wallet connection status
        val ngnWhileDisconnected = filterSegmentTransactions(allTxs, WalletSegment.NGN, isCryptoConnected = false)
        assertEquals(listOf("tx_ngn_1"), ngnWhileDisconnected.map { it.id })
        val ngnWhileConnected = filterSegmentTransactions(allTxs, WalletSegment.NGN, isCryptoConnected = true)
        assertEquals(listOf("tx_ngn_1"), ngnWhileConnected.map { it.id })
    }

    @Test
    fun flutterwaveClient_parsesTransferResponsesStatusChecksAndBankCodes() {
        val client = FlutterwaveClient()

        // 1. Queued transfer (status = NEW) parses as pending with transferId preserved
        val newTransferJson = """
            {
              "status": "success",
              "message": "Transfer Queued Successfully",
              "data": {
                "id": 778899,
                "account_number": "0690000040",
                "bank_name": "ACCESS BANK NIGERIA",
                "full_name": "ADA OKAFOR",
                "amount": 5000,
                "status": "NEW",
                "reference": "FLW-WD-1700000000-123"
              }
            }
        """.trimIndent()
        val queuedRes = client.parseTransferResponse(
            jsonBody = newTransferJson,
            fallbackRef = "FLW-WD-1700000000-123",
            fallbackAmountNgn = 5000.0,
            fallbackBankName = "Access Bank",
            fallbackAccountNumber = "0690000040"
        )
        assertTrue(queuedRes.isSuccess)
        val queued = queuedRes.getOrThrow()
        assertEquals("778899", queued.transferId)
        assertEquals("pending", queued.status)
        assertEquals("ADA OKAFOR", queued.accountName)

        // 2. Immediately FAILED transfer inside data must return failure so wallet refunds user
        val failedTransferJson = newTransferJson
            .replace("\"status\": \"NEW\"", "\"status\": \"FAILED\", \"complete_message\": \"Insufficient funds in wallet\"")
        val failedRes = client.parseTransferResponse(
            jsonBody = failedTransferJson,
            fallbackRef = "FLW-WD-1700000000-123",
            fallbackAmountNgn = 5000.0,
            fallbackBankName = "Access Bank",
            fallbackAccountNumber = "0690000040"
        )
        assertTrue(failedRes.isFailure)
        assertTrue(failedRes.exceptionOrNull()?.message?.contains("Insufficient funds") == true)

        // 3. Status check endpoint parses SUCCESSFUL and FAILED accurately
        val settledJson = newTransferJson.replace("\"status\": \"NEW\"", "\"status\": \"SUCCESSFUL\"")
        val settledRes = client.parseTransferStatusResponse(settledJson)
        assertTrue(settledRes.isSuccess)
        assertEquals("completed", settledRes.getOrThrow().status)

        val asyncFailStatus = client.parseTransferStatusResponse(failedTransferJson)
        assertTrue(asyncFailStatus.isSuccess)
        assertEquals("failed", asyncFailStatus.getOrThrow().status)
        assertTrue(asyncFailStatus.getOrThrow().completeMessage.contains("Insufficient funds"))

        // 4. Error message extraction surfaces proxy error field, data.complete_message, and endpoint-aware 403/404
        val proxyErr = client.extractErrorMessage(mapOf("error" to "Invalid proxy secret"), 401, proxyConfigured = true)
        assertEquals("Invalid proxy secret", proxyErr)

        val detailErr = client.extractErrorMessage(
            mapOf("message" to "Transfer creation failed", "data" to mapOf("complete_message" to "IP Whitelisting required")),
            400,
            proxyConfigured = true
        )
        assertTrue(detailErr.contains("IP Whitelisting required"))

        val proxy404 = client.extractErrorMessage(null, 404, proxyConfigured = true, isTransactionLookup = false)
        assertTrue(proxy404.contains("FLUTTERWAVE_PROXY_URL"))

        val lookup404 = client.extractErrorMessage(null, 404, proxyConfigured = true, isTransactionLookup = true)
        assertTrue(lookup404.contains("transaction not found"))

        val block403 = client.extractErrorMessage(null, 403, proxyConfigured = true)
        assertTrue(block403.contains("IP whitelisting"))

        // 5. Moniepoint MFB bank code is 50515 (not OPay's 100004)
        val moniepoint = NigerianBanks.all.firstOrNull { it.name.contains("Moniepoint", ignoreCase = true) }
        assertNotNull(moniepoint)
        assertEquals("50515", moniepoint!!.code)
    }

    @Test
    fun solanaWithdrawal_serializesUnsignedTxForMwaValidatesRentGasAndParsesRpcErrors() {
        // 1. Unsigned single-signer transaction wire format includes 1x64-byte placeholder signature slot for MWA
        val senderKp = Keypair.generate()
        val recipientKp = Keypair.generate()
        val dummyBlockhash = Keypair.generate().publicKey.toBase58()
        val message = TransactionMessage.newMessage(
            senderKp.publicKey,
            dummyBlockhash,
            listOf(TransferInstruction(senderKp.publicKey, recipientKp.publicKey, 1_000_000L))
        )
        val wireBytes = SolanaMainnetRpcClient.serializeUnsignedSingleSignerTransaction(message)
        assertEquals(1.toByte(), wireBytes[0])
        assertTrue((1..64).all { wireBytes[it] == 0.toByte() })
        val parsedBack = VersionedTransaction.from(wireBytes.toByteString().base64())
        assertTrue(parsedBack.serialize().contentEquals(wireBytes))

        // 2. SOL transfer validation catches rent violations and insufficient fees
        val rentFailSender = runCatching {
            // Leaves 100_000 lamports (< 890_880 rent-exempt minimum)
            SolanaMainnetRpcClient.validateSolTransferBalances(
                senderBalanceLamports = 2_000_000L,
                sendLamports = 1_895_000L,
                recipientCurrentLamports = 5_000_000L
            )
        }
        assertTrue(rentFailSender.isFailure)
        assertTrue(rentFailSender.exceptionOrNull()?.message?.contains("rent-exempt", ignoreCase = true) == true)

        val rentFailNewRecipient = runCatching {
            SolanaMainnetRpcClient.validateSolTransferBalances(
                senderBalanceLamports = 10_000_000L,
                sendLamports = 100_000L,
                recipientCurrentLamports = 0L
            )
        }
        assertTrue(rentFailNewRecipient.isFailure)
        assertTrue(rentFailNewRecipient.exceptionOrNull()?.message?.contains("brand new", ignoreCase = true) == true)

        // Exact sweep leaving 0 lamports on sender to an existing recipient succeeds
        SolanaMainnetRpcClient.validateSolTransferBalances(
            senderBalanceLamports = 2_000_000L,
            sendLamports = 1_995_000L,
            recipientCurrentLamports = 5_000_000L
        )

        // 3. USDC SOL gas validation requires ATA rent when recipient ATA does not exist
        val missingAtaSol = runCatching {
            SolanaMainnetRpcClient.validateUsdcSolGasBalance(
                senderSolLamports = 500_000L,
                recipientAtaExists = false
            )
        }
        assertTrue(missingAtaSol.isFailure)
        assertTrue(missingAtaSol.exceptionOrNull()?.message?.contains("0.00205 SOL", ignoreCase = true) == true)

        SolanaMainnetRpcClient.validateUsdcSolGasBalance(
            senderSolLamports = 5_000_000L,
            recipientAtaExists = false
        )

        // 4. RPC simulation error parsing surfaces rent/lamports/rate-limit causes and redacts secrets
        val rentRpcJson = """
            {
              "jsonrpc": "2.0",
              "error": {
                "code": -32002,
                "message": "Transaction simulation failed: Transaction results in an account (0) with insufficient funds for rent",
                "data": {
                  "err": {"InsufficientFundsForRent": {"account_index": 0}},
                  "logs": ["Program 11111111111111111111111111111111 invoke [1]"]
                }
              }
            }
        """.trimIndent()
        val rentErr = SolanaMainnetRpcClient.parseRpcErrorMessage(rentRpcJson, 200)
        assertTrue(rentErr.contains("rent", ignoreCase = true))

        val lamportsRpcJson = """
            {
              "jsonrpc": "2.0",
              "error": {
                "code": -32002,
                "message": "Transaction simulation failed",
                "data": {
                  "logs": ["Transfer: insufficient lamports 1000, need 5000000"]
                }
              }
            }
        """.trimIndent()
        val lamportsErr = SolanaMainnetRpcClient.parseRpcErrorMessage(lamportsRpcJson, 200)
        assertTrue(lamportsErr.contains("Insufficient SOL", ignoreCase = true))

        val authErr = SolanaMainnetRpcClient.parseRpcErrorMessage("Unauthorized https://rpc.example/?api-key=secret999", 401)
        assertTrue(authErr.contains("SOLANA_RPC_URL"))
        assertFalse(authErr.contains("secret999"))

        // 5. Crypto quick-amount Max chip reserves SOL fee/rent buffer and floors USDC cleanly
        assertEquals(0.499, computeCryptoQuickAmount(0.5, "SOL", 1.0), 1e-9)
        assertEquals(0.000495, computeCryptoQuickAmount(0.0005, "SOL", 1.0), 1e-9)
        assertEquals(12.345678, computeCryptoQuickAmount(12.3456789, "USDC", 1.0), 1e-9)
    }

    @Test
    fun autoActivityEngine_triggersSleepPromptAfterOneMinuteOfInactivity() {
        val base = 1_700_000_000_000L

        // Not triggered at 59s
        assertFalse(
            AutoActivityEngine.shouldTriggerSleepPrompt(
                nowMs = base + 59_000L,
                lastInteractionOrMotionMs = base,
                sleepCooldownUntilMs = 0L,
                activeType = ActivityType.NONE,
                hasPendingPrompt = false
            )
        )

        // Triggered at 60s when idle and no prompt/cooldown
        assertTrue(
            AutoActivityEngine.shouldTriggerSleepPrompt(
                nowMs = base + 60_000L,
                lastInteractionOrMotionMs = base,
                sleepCooldownUntilMs = 0L,
                activeType = ActivityType.NONE,
                hasPendingPrompt = false
            )
        )

        // Suppressed during Reject cooldown
        assertFalse(
            AutoActivityEngine.shouldTriggerSleepPrompt(
                nowMs = base + 60_000L,
                lastInteractionOrMotionMs = base,
                sleepCooldownUntilMs = base + 15 * 60_000L,
                activeType = ActivityType.NONE,
                hasPendingPrompt = false
            )
        )

        // Suppressed if already tracking an activity or prompt is open
        assertFalse(
            AutoActivityEngine.shouldTriggerSleepPrompt(
                nowMs = base + 120_000L,
                lastInteractionOrMotionMs = base,
                sleepCooldownUntilMs = 0L,
                activeType = ActivityType.SLEEPING,
                hasPendingPrompt = false
            )
        )
        assertFalse(
            AutoActivityEngine.shouldTriggerSleepPrompt(
                nowMs = base + 120_000L,
                lastInteractionOrMotionMs = base,
                sleepCooldownUntilMs = 0L,
                activeType = ActivityType.NONE,
                hasPendingPrompt = true
            )
        )

        // Custom 5-minute threshold: false at 4m59s, true at 5m00s
        assertFalse(
            AutoActivityEngine.shouldTriggerSleepPrompt(
                nowMs = base + 299_000L,
                lastInteractionOrMotionMs = base,
                sleepCooldownUntilMs = 0L,
                activeType = ActivityType.NONE,
                hasPendingPrompt = false,
                thresholdMs = 300_000L
            )
        )
        assertTrue(
            AutoActivityEngine.shouldTriggerSleepPrompt(
                nowMs = base + 300_000L,
                lastInteractionOrMotionMs = base,
                sleepCooldownUntilMs = 0L,
                activeType = ActivityType.NONE,
                hasPendingPrompt = false,
                thresholdMs = 300_000L
            )
        )

        // Duration formatting
        assertEquals("30s", AutoActivityEngine.formatInactivityDuration(30L))
        assertEquals("1 min", AutoActivityEngine.formatInactivityDuration(60L))
        assertEquals("5 mins", AutoActivityEngine.formatInactivityDuration(300L))
        assertEquals("1m 30s", AutoActivityEngine.formatInactivityDuration(90L))
    }

    @Test
    fun autoActivityEngine_classifiesWalkingRunningAndCyclingAccurately() {
        assertEquals(
            ActivityType.WALKING,
            AutoActivityEngine.classifyMovementActivity(speedMps = 1.4, avgAccelDelta = 1.4f, stepsPerMinute = 105.0)
        )
        assertEquals(
            ActivityType.RUNNING,
            AutoActivityEngine.classifyMovementActivity(speedMps = 3.0, avgAccelDelta = 3.4f, stepsPerMinute = 165.0)
        )
        assertEquals(
            ActivityType.CYCLING,
            AutoActivityEngine.classifyMovementActivity(speedMps = 6.5, avgAccelDelta = 1.1f, stepsPerMinute = 0.0)
        )
        assertEquals(
            ActivityType.CYCLING,
            AutoActivityEngine.classifyMovementActivity(speedMps = 4.2, avgAccelDelta = 1.2f, stepsPerMinute = 10.0)
        )
    }

    @Test
    fun autoActivityEngine_detectsStillnessAutoPauseAndComputesActiveDurationAndRoute() {
        val base = 1_700_000_000_000L

        // Stillness auto-pause: false at 29s, true at 30s for active movement activities
        assertFalse(
            AutoActivityEngine.shouldTriggerStillnessPause(
                nowMs = base + 29_000L,
                lastSignificantMovementMs = base,
                activeType = ActivityType.WALKING,
                isPaused = false,
                hasPendingPrompt = false
            )
        )
        assertTrue(
            AutoActivityEngine.shouldTriggerStillnessPause(
                nowMs = base + 30_000L,
                lastSignificantMovementMs = base,
                activeType = ActivityType.RUNNING,
                isPaused = false,
                hasPendingPrompt = false
            )
        )
        // Never auto-pauses SLEEPING or already-paused workouts
        assertFalse(
            AutoActivityEngine.shouldTriggerStillnessPause(
                nowMs = base + 120_000L,
                lastSignificantMovementMs = base,
                activeType = ActivityType.SLEEPING,
                isPaused = false,
                hasPendingPrompt = false
            )
        )
        assertFalse(
            AutoActivityEngine.shouldTriggerStillnessPause(
                nowMs = base + 120_000L,
                lastSignificantMovementMs = base,
                activeType = ActivityType.CYCLING,
                isPaused = true,
                hasPendingPrompt = false
            )
        )

        // Active duration accurately excludes completed and ongoing pauses
        assertEquals(
            75L,
            AutoActivityEngine.computeActiveDurationSeconds(
                startedAtMs = base,
                nowMs = base + 100_000L,
                isPaused = false,
                pausedAtMs = 0L,
                totalPausedMs = 25_000L
            )
        )
        assertEquals(
            40L,
            AutoActivityEngine.computeActiveDurationSeconds(
                startedAtMs = base,
                nowMs = base + 120_000L,
                isPaused = true,
                pausedAtMs = base + 50_000L,
                totalPausedMs = 10_000L
            )
        )

        // GPS route JSON serialization round-trips without losing coordinates or speed
        val route = listOf(
            RoutePoint(lat = 6.5244, lng = 3.3792, timestampMs = base, speedMps = 1.5),
            RoutePoint(lat = 6.5250, lng = 3.3801, timestampMs = base + 5_000L, speedMps = 2.8)
        )
        val json = AutoActivityEngine.serializeRoutePoints(route)
        val parsed = AutoActivityEngine.parseRoutePoints(json)
        assertEquals(2, parsed.size)
        assertEquals(6.5244, parsed[0].lat, 1e-6)
        assertEquals(3.3792, parsed[0].lng, 1e-6)
        assertEquals(base, parsed[0].timestampMs)
        assertEquals(2.8, parsed[1].speedMps, 1e-6)

        // Route capping preserves start and newest points cleanly
        var capped = emptyList<RoutePoint>()
        for (i in 0..420) {
            capped = AutoActivityEngine.appendRoutePoint(
                capped,
                RoutePoint(lat = 6.5 + i * 0.0001, lng = 3.3 + i * 0.0001, timestampMs = base + i * 1000L, speedMps = 1.5)
            )
        }
        assertTrue(capped.size <= AutoActivityEngine.MAX_ROUTE_POINTS)
        assertEquals(6.5, capped.first().lat, 1e-6)
        assertEquals(6.5 + 420 * 0.0001, capped.last().lat, 1e-6)

        // State holder clearPrompt clears prompt & alarm without wiping service running status; reset clears everything
        AutoTrackingStateHolder.reset()
        AutoTrackingStateHolder.update {
            it.copy(
                isServiceRunning = true,
                isAutoMonitorActive = true,
                isAlarmRinging = true,
                activePrompt = AutoTrackingPrompt.SleepDetectedRecording(inactiveSeconds = 60L)
            )
        }
        AutoTrackingStateHolder.clearPrompt()
        assertTrue(AutoTrackingStateHolder.state.value.isServiceRunning)
        assertNull(AutoTrackingStateHolder.state.value.activePrompt)
        assertFalse(AutoTrackingStateHolder.state.value.isAlarmRinging)

        AutoTrackingStateHolder.reset()
        assertFalse(AutoTrackingStateHolder.state.value.isServiceRunning)
        assertFalse(AutoTrackingStateHolder.state.value.isAutoMonitorActive)
    }

    @Test
    fun sleepChimePlayer_generatesDistinctNonSilentTwilightChimePcmAndRemainingSleepCheck() {
        val pcm = SleepChimePlayer.generateTwilightChimePcm()
        assertTrue(pcm.size > 40_000)
        val peak = pcm.maxOf { kotlin.math.abs(it.toInt()) }
        assertTrue("Expected audible non-silent PCM chime peak", peak in 10_000..Short.MAX_VALUE.toInt())

        // Verify remaining sleep-check scheduling honors threshold, elapsed stillness, and reject cooldown
        val base = 1_700_000_000_000L
        assertEquals(
            45_000L,
            AutoActivityEngine.computeRemainingSleepCheckMs(
                nowMs = base + 15_000L,
                lastInteractionOrMotionMs = base,
                sleepCooldownUntilMs = 0L,
                thresholdMs = 60_000L
            )
        )
        assertEquals(
            0L,
            AutoActivityEngine.computeRemainingSleepCheckMs(
                nowMs = base + 65_000L,
                lastInteractionOrMotionMs = base,
                sleepCooldownUntilMs = 0L,
                thresholdMs = 60_000L
            )
        )
        assertEquals(
            900_000L,
            AutoActivityEngine.computeRemainingSleepCheckMs(
                nowMs = base + 60_000L,
                lastInteractionOrMotionMs = base,
                sleepCooldownUntilMs = base + 960_000L,
                thresholdMs = 60_000L
            )
        )
    }

    @Test
    fun facilityRepository_parsesFlatAndNestedCoordinatesAndBundledAssets() {
        val sampleJson = """
            [
              {
                "id": "flat-1",
                "name": "  Test Flat Hospital  ",
                "type": "Hospital",
                "address": "12 Broad St, Lagos ",
                "state": "Lagos",
                "latitude": 6.4531,
                "longitude": 3.3958,
                "phone": "08012345678",
                "openingHours": "24/7",
                "services": ["Emergency", " Maternity ", ""]
              },
              {
                "id": "nested-2",
                "name": "Test Nested Clinic",
                "type": "Clinic",
                "address": "44 Aba Rd, Port Harcourt",
                "state": "Rivers",
                "coordinates": { "lat": 4.8156, "lng": 7.0498 },
                "phone": "08099998888",
                "openingHours": "",
                "services": ["General Consultation"]
              },
              {
                "id": "invalid-3",
                "name": "Broken Coord Clinic",
                "type": "Clinic",
                "address": "Missing coords"
              }
            ]
        """.trimIndent()

        val parsedSample = FacilityRepository.parseFacilitiesJson(sampleJson)
        assertEquals(2, parsedSample.size)
        assertEquals("Test Flat Hospital", parsedSample[0].name)
        assertEquals("12 Broad St, Lagos", parsedSample[0].address)
        assertEquals(6.4531, parsedSample[0].latitude, 1e-6)
        assertEquals(3.3958, parsedSample[0].longitude, 1e-6)
        assertEquals("Emergency,Maternity", parsedSample[0].servicesCsv)

        assertEquals("nested-2", parsedSample[1].id)
        assertEquals(4.8156, parsedSample[1].latitude, 1e-6)
        assertEquals(7.0498, parsedSample[1].longitude, 1e-6)
        assertEquals("24/7", parsedSample[1].openingHours)

        val assetsDir = listOf(File("src/main/assets"), File("app/src/main/assets")).first { it.isDirectory }
        val assetFiles = listOf(
            "LagosFacilities.json",
            "CrossRiverFacilities.json",
            "AkwaIbomFacilities.json",
            "RiversFacilities.json"
        )
        val allBundled = assetFiles.flatMap { fileName ->
            FacilityRepository.parseFacilitiesJson(File(assetsDir, fileName).readText())
        }
        assertEquals(523, allBundled.size)
        assertEquals(allBundled.size, allBundled.map { it.id }.toSet().size)
        val byId = allBundled.associateBy { it.id }
        assertNotNull(byId["real-15"])
        assertNotNull(byId["cr-calabar-1"])
        assertNotNull(byId["cr-calabar-86"])
        assertNotNull(byId["ak-1"])
        assertNotNull(byId["rs-217"])
        assertNotNull(byId["rs-260"])
        assertNotNull(byId["lagos_luth"])
    }

    @Test
    fun autoActivityEngine_evaluatesMultiSensorSleepAndMovementAndAutoEndAndBatteryProfiles() {
        val base = 1_700_000_000_000L

        // 1. Multi-sensor sleep detection: below threshold -> false; at threshold with sleep signals -> high confidence
        val tooEarlySleep = AutoActivityEngine.evaluateSleepDetection(
            nowMs = base + 59_000L,
            lastInteractionOrMotionMs = base,
            sleepCooldownUntilMs = 0L,
            activeType = ActivityType.NONE,
            thresholdMs = 60_000L,
            snapshot = SleepSignalSnapshot(
                inactiveMs = 59_000L,
                phoneInSleepMode = true,
                ambientLux = 4f,
                isProximityNear = true,
                avgAccelDelta = 0.05f,
                recentStepCount = 0,
                hourOfDay = 23
            )
        )
        assertFalse(tooEarlySleep.shouldStartSleep)

        val highConfidenceSleep = AutoActivityEngine.evaluateSleepDetection(
            nowMs = base + 65_000L,
            lastInteractionOrMotionMs = base,
            sleepCooldownUntilMs = 0L,
            activeType = ActivityType.NONE,
            thresholdMs = 60_000L,
            snapshot = SleepSignalSnapshot(
                inactiveMs = 65_000L,
                phoneInSleepMode = true,
                ambientLux = 3f,
                isProximityNear = true,
                avgAccelDelta = 0.06f,
                recentStepCount = 0,
                hourOfDay = 23
            )
        )
        assertTrue(highConfidenceSleep.shouldStartSleep)
        assertTrue(highConfidenceSleep.confidenceScore >= 0.90)
        assertTrue(highConfidenceSleep.signalSummary.contains("Screen off"))
        assertTrue(highConfidenceSleep.signalSummary.contains("Dim light"))
        assertTrue(highConfidenceSleep.signalSummary.contains("Night hours"))

        val cooledDownSleep = AutoActivityEngine.evaluateSleepDetection(
            nowMs = base + 65_000L,
            lastInteractionOrMotionMs = base,
            sleepCooldownUntilMs = base + 300_000L,
            activeType = ActivityType.NONE,
            thresholdMs = 60_000L,
            snapshot = SleepSignalSnapshot(inactiveMs = 65_000L, phoneInSleepMode = true)
        )
        assertFalse(cooledDownSleep.shouldStartSleep)

        // 2. Movement detection via GPS displacement >= 25m and via indoor cadence >= 55 spm
        val idleMove = AutoActivityEngine.evaluateMovementDetection(
            displacementMeters = 10.0,
            speedMps = 0.2,
            avgAccelDelta = 0.2f,
            stepsPerMinute = 10.0,
            nowMs = base,
            dismissCooldownUntilMs = 0L,
            activeType = ActivityType.NONE
        )
        assertFalse(idleMove.shouldStartMovement)

        val gpsCycling = AutoActivityEngine.evaluateMovementDetection(
            displacementMeters = 38.0,
            speedMps = 5.8,
            avgAccelDelta = 1.1f,
            stepsPerMinute = 0.0,
            nowMs = base,
            dismissCooldownUntilMs = 0L,
            activeType = ActivityType.NONE
        )
        assertTrue(gpsCycling.shouldStartMovement)
        assertEquals(ActivityType.CYCLING, gpsCycling.detectedType)
        assertTrue(gpsCycling.signalSummary.contains("GPS 38m"))

        val indoorRunning = AutoActivityEngine.evaluateMovementDetection(
            displacementMeters = 0.0,
            speedMps = 0.0,
            avgAccelDelta = 3.2f,
            stepsPerMinute = 160.0,
            nowMs = base,
            dismissCooldownUntilMs = 0L,
            activeType = ActivityType.NONE
        )
        assertTrue(indoorRunning.shouldStartMovement)
        assertEquals(ActivityType.RUNNING, indoorRunning.detectedType)

        val cooldownMove = AutoActivityEngine.evaluateMovementDetection(
            displacementMeters = 45.0,
            speedMps = 1.5,
            avgAccelDelta = 1.6f,
            stepsPerMinute = 100.0,
            nowMs = base,
            dismissCooldownUntilMs = base + 60_000L,
            activeType = ActivityType.NONE
        )
        assertFalse(cooldownMove.shouldStartMovement)

        // 3. Configurable stationary auto-end for movement sessions
        assertFalse(
            AutoActivityEngine.shouldAutoEndMovementSession(
                nowMs = base + 119_000L,
                lastSignificantMovementMs = base,
                activeType = ActivityType.WALKING,
                isPaused = false,
                stationaryThresholdMs = 120_000L
            )
        )
        assertTrue(
            AutoActivityEngine.shouldAutoEndMovementSession(
                nowMs = base + 120_000L,
                lastSignificantMovementMs = base,
                activeType = ActivityType.WALKING,
                isPaused = false,
                stationaryThresholdMs = 120_000L
            )
        )
        assertFalse(
            AutoActivityEngine.shouldAutoEndMovementSession(
                nowMs = base + 300_000L,
                lastSignificantMovementMs = base,
                activeType = ActivityType.WALKING,
                isPaused = true,
                stationaryThresholdMs = 120_000L
            )
        )

        // 4. Wake-up auto-end for sleep sessions
        assertFalse(
            AutoActivityEngine.shouldAutoEndSleepSession(
                nowMs = base + 15_000L,
                sleepStartedAtMs = base,
                sustainedActiveMotionMs = 20_000L,
                recentSteps = 20,
                phoneAwake = true
            )
        )
        assertTrue(
            AutoActivityEngine.shouldAutoEndSleepSession(
                nowMs = base + 45_000L,
                sleepStartedAtMs = base,
                sustainedActiveMotionMs = 0L,
                recentSteps = 12,
                phoneAwake = false
            )
        )
        assertTrue(
            AutoActivityEngine.shouldAutoEndSleepSession(
                nowMs = base + 60_000L,
                sleepStartedAtMs = base,
                sustainedActiveMotionMs = 15_000L,
                recentSteps = 2,
                phoneAwake = true
            )
        )

        // 5. Adaptive battery location profiles (zero GPS during sleep or pause)
        assertEquals(
            LocationPowerProfile.NONE,
            AutoActivityEngine.computeAdaptiveLocationProfile(
                activeType = ActivityType.SLEEPING,
                isPaused = false,
                isPhoneInSleepMode = true,
                batterySaverEnabled = false
            )
        )
        assertEquals(
            LocationPowerProfile.NONE,
            AutoActivityEngine.computeAdaptiveLocationProfile(
                activeType = ActivityType.WALKING,
                isPaused = true,
                isPhoneInSleepMode = false,
                batterySaverEnabled = false
            )
        )
        assertEquals(
            LocationPowerProfile.ACTIVE_BATTERY_SAVER,
            AutoActivityEngine.computeAdaptiveLocationProfile(
                activeType = ActivityType.RUNNING,
                isPaused = false,
                isPhoneInSleepMode = false,
                batterySaverEnabled = true
            )
        )
        assertEquals(
            LocationPowerProfile.ACTIVE_HIGH_ACCURACY,
            AutoActivityEngine.computeAdaptiveLocationProfile(
                activeType = ActivityType.CYCLING,
                isPaused = false,
                isPhoneInSleepMode = false,
                batterySaverEnabled = false
            )
        )
        assertEquals(
            LocationPowerProfile.BATTERY_SAVER_MONITOR,
            AutoActivityEngine.computeAdaptiveLocationProfile(
                activeType = ActivityType.NONE,
                isPaused = false,
                isPhoneInSleepMode = true,
                batterySaverEnabled = false
            )
        )

        // 6. Confirmation status parsing fallback
        assertEquals(ActivityConfirmationStatus.UNCONFIRMED, ActivityConfirmationStatus.fromRaw("UNCONFIRMED"))
        assertEquals(ActivityConfirmationStatus.DISMISSED, ActivityConfirmationStatus.fromRaw("dismissed"))
        assertEquals(ActivityConfirmationStatus.CONFIRMED, ActivityConfirmationStatus.fromRaw("unknown_value"))
    }
}


