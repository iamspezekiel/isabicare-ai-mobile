package com.example.ui.localization

import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import com.example.domain.model.ActivityType
import com.example.domain.model.AiTool
import com.example.domain.model.AppLanguage
import com.example.domain.model.EmergencyCategory
import com.example.domain.model.FacilityType
import java.util.Locale

@Immutable
data class AppStrings(
    val language: AppLanguage,

    // Bottom Navigation & Top Bar
    val tabHome: String,
    val tabExplore: String,
    val tabAi: String,
    val tabActivities: String,
    val tabYou: String,
    val searchFacilitiesPlaceholder: String,
    val searchAiPlaceholder: String,
    val searchModeFacilities: String,
    val searchModeAi: String,
    val emergencyLabel: String,

    // Home Map
    val offlineMapLabel: String,
    val enableGpsPrompt: String,
    val allowLabel: String,
    val routeActiveLabel: String,
    val navigateLabel: String,
    val clearLabel: String,
    val kmAwaySuffix: String,

    // Auth & You Hub
    val welcomeBack: String,
    val signInDashboardSubtitle: String,
    val signInFeatureSummary: String,
    val signInWithGoogle: String,
    val signingIn: String,
    val byContinuingAgree: String,
    val termsOfUse: String,
    val andWord: String,
    val privacyPolicy: String,
    val signedInAs: String,
    val logOut: String,

    // Profile Menu Cards
    val emergencyWalletTitle: String,
    val emergencyWalletSubtitle: String,
    val accountInfoTitle: String,
    val accountInfoSubtitle: String,
    val emergencySetupTitle: String,
    val emergencySetupSubtitle: String,
    val manageSubscriptionTitle: String,
    val manageSubscriptionSubtitle: String,
    val contributeTitle: String,
    val contributeSubtitle: String,
    val appSettingsTitle: String,
    val appSettingsSubtitle: String,
    val profileWelcomeSubtitle: String,
    val sosReadyLabel: String,
    val setupSosLabel: String,
    val medicalIdLabel: String,

    // App Settings Screen
    val settingsHeaderSubtitle: String,
    val notificationsHeading: String,
    val receiveNotificationsTitle: String,
    val receiveNotificationsSubtitle: String,
    val offlineCacheTitle: String,
    val offlineCacheSubtitle: String,
    val biometricUnlockTitle: String,
    val biometricUnlockSubtitle: String,
    val appearanceHeading: String,
    val themeLabel: String,
    val themeSystem: String,
    val themeLight: String,
    val themeDark: String,
    val themeHelper: String,
    val languageHeading: String,
    val appLanguageLabel: String,
    val languageHelper: String,
    val dataCacheHeading: String,
    val dataCacheDescription: String,
    val clearLocalCache: String,
    val legalComplianceHeading: String,
    val termsSubtitle: String,
    val privacySubtitle: String,
    val disclaimerTitle: String,
    val disclaimerSubtitle: String,
    val cookiesTitle: String,
    val cookiesSubtitle: String,
    val offlineModeActiveStatus: String,
    val connectedSyncReadyStatus: String,

    // Account Information Screen
    val personalDetailsTitle: String,
    val personalDetailsSubtitle: String,
    val fullNameLabel: String,
    val phoneNumberLabel: String,
    val dobLabel: String,
    val genderLabel: String,
    val medicalIdTitle: String,
    val medicalIdSubtitle: String,
    val quickSelectBloodType: String,
    val bloodTypeLabel: String,
    val allergiesLabel: String,
    val conditionsLabel: String,
    val saveAccountInfo: String,
    val savingChanges: String,
    val walletPinSecurityTitle: String,
    val changePin: String,
    val createPin: String,
    val forgotPin: String,

    // Explore & Facility Sheets
    val exploreHeadline: String,
    val exploreSubheadline: String,
    val filterFacilities: String,
    val exploreSearchLabel: String,
    val exploreSearchPlaceholder: String,
    val filterByType: String,
    val allTypes: String,
    val facilitiesNearMe: String,
    val clearAllFilters: String,
    val addMissingFacilityCta: String,
    val facilitySingular: String,
    val facilityPlural: String,
    val foundSuffix: String,
    val sortedByDistance: String,
    val noMatchingFacilitiesTitle: String,
    val noMatchingFacilitiesBody: String,
    val detailsLabel: String,
    val directionsLabel: String,
    val callLabel: String,
    val shareLabel: String,
    val servicesOfferedLabel: String,
    val closeLabel: String,
    val cancelLabel: String,
    val addFacilityTitle: String,
    val addFacilitySubtitle: String,
    val submitFacilityLabel: String,

    // Emergency Dialog
    val emergencyTitle: String,
    val emergencySubtitle: String,
    val call112Directly: String,
    val acquiringLocation: String,
    val callFacilityLabel: String,
    val browseNearbyExplore: String,

    // AI Assistant
    val aiAssistantTitle: String,
    val newChat: String,
    val aiInputPlaceholder: String,
    val aiGreetingSubtitle: String,
    val quickSuggestionsLabel: String,
    val thinkingLabel: String,
    val call112Label: String,
    val startNewChatTitle: String,
    val startNewChatBody: String,
    val clearChatLabel: String,

    // Activities & History
    val activitiesTitle: String,
    val runningLabel: String,
    val walkingLabel: String,
    val cyclingLabel: String,
    val sleepingLabel: String,
    val inProgressSuffix: String,
    val stopLabel: String,
    val aiCoachTitle: String,
    val tipPrefix: String,
    val resetActivitiesTitle: String,
    val resetActivitiesBody: String,
    val resetLabel: String,
    val activityHistoryTitle: String,
    val walkAndCycleLabel: String,
    val sleepLabel: String,
    val noActivityYetTitle: String,
    val noActivityYetBody: String,
    val startAnActivityLabel: String,
    val aiCoachSubtitle: String,
    val generateWeeklyAnalysisLabel: String,
    val refreshAnalysisLabel: String,
    val analyzingActivityLabel: String,
    val noAnalysisYetTitle: String,
    val noAnalysisYetBody: String,
    val weeklySnapshotLabel: String,
    val viewFullHistoryLabel: String,
    val askAiCoachFollowupLabel: String,
    val coachSummaryHeading: String,
    val openAiCoachLabel: String,
    val aiCoachBannerSubtitle: String,

    // Wallet Screen
    val cryptoWalletTab: String,
    val ngnWalletTab: String,
    val currentNgnBalance: String,
    val ngnSpendableSubtitle: String,
    val cryptoBalanceLabel: String,
    val liveOnChainSubtitle: String,
    val depositLabel: String,
    val sendLabel: String,
    val transactionHistoryTitle: String,
    val ngnTransactionHistoryTitle: String,
    val moneyInLabel: String,
    val moneyOutLabel: String,
    val walletOfflineNotice: String,
    val unlockWalletTitle: String,
    val enterPinSubtitle: String,
    val forgotPinQuestion: String,
    val createPinTitle: String,

    // Offline Compatibility Mode
    val offlineBannerNetworkLost: String,
    val offlineBannerManual: String,
    val goOnlineLabel: String,
    val manualOfflineTitle: String,
    val manualOfflineSubtitle: String,
    val offlinePackTitle: String,
    val offlinePackDownloading: String,
    val syncNowLabel: String,
    val syncingOfflineUpdatesLabel: String,
    val offlineAiTitle: String,
    val offlineAiBody: String,
    val offlineFirstAidTitle: String,
    val offlineOpenDirectory: String
) {
    fun profileWelcomeGreeting(name: String): String = when (language) {
        AppLanguage.ENGLISH -> "Welcome, $name!"
        AppLanguage.PIDGIN -> "Welcome, $name!"
        AppLanguage.YORUBA -> "Káàbọ̀, $name!"
        AppLanguage.IGBO -> "Nnọọ, $name!"
        AppLanguage.HAUSA -> "Barka da zuwa, $name!"
    }

    fun activityTypeLabel(type: ActivityType): String = when (type) {
        ActivityType.NONE -> ""
        ActivityType.RUNNING -> runningLabel
        ActivityType.WALKING -> walkingLabel
        ActivityType.CYCLING -> cyclingLabel
        ActivityType.SLEEPING -> sleepingLabel
    }

    fun facilityTypeLabel(type: FacilityType): String = when (language) {
        AppLanguage.ENGLISH -> type.displayName
        AppLanguage.PIDGIN -> when (type) {
            FacilityType.HOSPITAL -> "Hospital"
            FacilityType.CLINIC -> "Clinic"
            FacilityType.PHARMACY -> "Chemist / Pharmacy"
            FacilityType.DIAGNOSTIC_CENTER -> "Lab & Test Center"
            FacilityType.DENTAL_CLINIC -> "Teeth Clinic"
            FacilityType.OPTICAL_CENTER -> "Eye Clinic"
            FacilityType.GYM -> "Gym / Fitness"
            FacilityType.SPA -> "Spa & Body Care"
            FacilityType.SPECIALIST_CENTER -> "Specialist Hospital"
            FacilityType.PHYSIOTHERAPY_CLINIC -> "Physio Clinic"
        }
        AppLanguage.YORUBA -> when (type) {
            FacilityType.HOSPITAL -> "Ilé-Ìwòsàn"
            FacilityType.CLINIC -> "Ilé-Ìtọ́jú Kékeré"
            FacilityType.PHARMACY -> "Ilé-Òògùn"
            FacilityType.DIAGNOSTIC_CENTER -> "Ilé-Àyẹ̀wò"
            FacilityType.DENTAL_CLINIC -> "Ilé-Ìwòsàn Eyín"
            FacilityType.OPTICAL_CENTER -> "Ilé-Ìwòsàn Ojú"
            FacilityType.GYM -> "Ibùdó Eré Ìdárayá"
            FacilityType.SPA -> "Ibùdó Ìtura"
            FacilityType.SPECIALIST_CENTER -> "Ilé-Ìwòsàn Pàtàkì"
            FacilityType.PHYSIOTHERAPY_CLINIC -> "Ilé-Ìtọ́jú Ara"
        }
        AppLanguage.IGBO -> when (type) {
            FacilityType.HOSPITAL -> "Ụlọọgwụ"
            FacilityType.CLINIC -> "Ụlọọgwụ Nta"
            FacilityType.PHARMACY -> "Ụlọ Ahịa Ọgwụ"
            FacilityType.DIAGNOSTIC_CENTER -> "Ebe Nyocha Ahụ"
            FacilityType.DENTAL_CLINIC -> "Ụlọọgwụ Eze"
            FacilityType.OPTICAL_CENTER -> "Ụlọọgwụ Anya"
            FacilityType.GYM -> "Ebe Mmụta Ahụ"
            FacilityType.SPA -> "Ebe Ntụrụndụ"
            FacilityType.SPECIALIST_CENTER -> "Ụlọọgwụ Ọkachamara"
            FacilityType.PHYSIOTHERAPY_CLINIC -> "Ụlọọgwụ Physiotherapy"
        }
        AppLanguage.HAUSA -> when (type) {
            FacilityType.HOSPITAL -> "Asibiti"
            FacilityType.CLINIC -> "Ƙaramin Asibiti"
            FacilityType.PHARMACY -> "Kantin Magani"
            FacilityType.DIAGNOSTIC_CENTER -> "Cibiyar Gwaji"
            FacilityType.DENTAL_CLINIC -> "Asibitin Haƙora"
            FacilityType.OPTICAL_CENTER -> "Asibitin Ido"
            FacilityType.GYM -> "Wurin Motsa Jiki"
            FacilityType.SPA -> "Wurin Hutu"
            FacilityType.SPECIALIST_CENTER -> "Asibitin Ƙwararru"
            FacilityType.PHYSIOTHERAPY_CLINIC -> "Asibitin Jiki"
        }
    }

    fun emergencyCategoryLabel(cat: EmergencyCategory): String = when (language) {
        AppLanguage.ENGLISH -> cat.label
        AppLanguage.PIDGIN -> when (cat) {
            EmergencyCategory.ACCIDENT_INJURY -> "Accident / Wound"
            EmergencyCategory.MATERNITY_LABOUR -> "Belle / Born Pikin Emergency"
            EmergencyCategory.OTHER_MEDICAL -> "Other Serious Sickness"
        }
        AppLanguage.YORUBA -> when (cat) {
            EmergencyCategory.ACCIDENT_INJURY -> "Ìjàmbá / Ọgbẹ́"
            EmergencyCategory.MATERNITY_LABOUR -> "Ìrọbí / Pàjáwìrì Aláboyún"
            EmergencyCategory.OTHER_MEDICAL -> "Pàjáwìrì Ìlera Mìíràn"
        }
        AppLanguage.IGBO -> when (cat) {
            EmergencyCategory.ACCIDENT_INJURY -> "Ihe Mberede / Mmerụ Ahụ"
            EmergencyCategory.MATERNITY_LABOUR -> "Ọmụmụ Nwa Mberede"
            EmergencyCategory.OTHER_MEDICAL -> "Ọrịa Mberede Ndị Ọzọ"
        }
        AppLanguage.HAUSA -> when (cat) {
            EmergencyCategory.ACCIDENT_INJURY -> "Haɗari / Rauni"
            EmergencyCategory.MATERNITY_LABOUR -> "Gaggawar Haihuwa"
            EmergencyCategory.OTHER_MEDICAL -> "Sauran Gaggawar Lafiya"
        }
    }

    fun aiToolTitle(tool: AiTool): String = when (language) {
        AppLanguage.ENGLISH -> tool.title
        AppLanguage.PIDGIN -> when (tool) {
            AiTool.GENERAL_QA -> "General Health Question"
            AiTool.SYMPTOM_CHECKER -> "Check Body Symptoms"
            AiTool.PERSONALIZED_TIPS -> "Health Tips For You"
            AiTool.ACTIVITY_RECOMMENDATION -> "Exercise & Rest Advice"
        }
        AppLanguage.YORUBA -> when (tool) {
            AiTool.GENERAL_QA -> "Ìbéèrè Ìlera Gbogbogbò"
            AiTool.SYMPTOM_CHECKER -> "Àyẹ̀wò Àmì Àìsàn"
            AiTool.PERSONALIZED_TIPS -> "Ìmọ̀ràn Ìlera Rẹ"
            AiTool.ACTIVITY_RECOMMENDATION -> "Ìmọ̀ràn Eré Ìdárayá"
        }
        AppLanguage.IGBO -> when (tool) {
            AiTool.GENERAL_QA -> "Ajụjụ Ahụike Izugbe"
            AiTool.SYMPTOM_CHECKER -> "Nyocha Mgbaàmà Ọrịa"
            AiTool.PERSONALIZED_TIPS -> "Ndụmọdụ Ahụike Gị"
            AiTool.ACTIVITY_RECOMMENDATION -> "Ndụmọdụ Mmegharị Ahụ"
        }
        AppLanguage.HAUSA -> when (tool) {
            AiTool.GENERAL_QA -> "Tambayoyin Lafiya"
            AiTool.SYMPTOM_CHECKER -> "Duba Alamomin Cuta"
            AiTool.PERSONALIZED_TIPS -> "Shawarwarin Lafiya"
            AiTool.ACTIVITY_RECOMMENDATION -> "Shawarar Motsa Jiki"
        }
    }

    fun aiToolDesc(tool: AiTool): String = when (language) {
        AppLanguage.ENGLISH -> tool.description
        AppLanguage.PIDGIN -> when (tool) {
            AiTool.GENERAL_QA -> "Ask any normal question about your body and health."
            AiTool.SYMPTOM_CHECKER -> "Tell us how your body de do you make we check am."
            AiTool.PERSONALIZED_TIPS -> "Get health and chop-well advice tailored to you."
            AiTool.ACTIVITY_RECOMMENDATION -> "Get advice on waka, run, and rest."
        }
        AppLanguage.YORUBA -> when (tool) {
            AiTool.GENERAL_QA -> "Béèrè àwọn ìbéèrè nípa ìlera àti ara rẹ."
            AiTool.SYMPTOM_CHECKER -> "Ṣàlàyé bí ara ṣe ń ṣe ọ́ fún àyẹ̀wò àkọ́kọ́."
            AiTool.PERSONALIZED_TIPS -> "Gba ìmọ̀ràn oúnjẹ, oorun, àti ìlera."
            AiTool.ACTIVITY_RECOMMENDATION -> "Gba ìmọ̀ràn lórí eré ìdárayá àti ìsinmi."
        }
        AppLanguage.IGBO -> when (tool) {
            AiTool.GENERAL_QA -> "Jụọ ajụjụ gbasara ahụike gị."
            AiTool.SYMPTOM_CHECKER -> "Kọwaa otú ahụ na-eme gị maka nyocha mbụ."
            AiTool.PERSONALIZED_TIPS -> "Nweta ndụmọdụ nri na ahụike dabara gị."
            AiTool.ACTIVITY_RECOMMENDATION -> "Nweta ndụmọdụ maka mmega ahụ na izuike."
        }
        AppLanguage.HAUSA -> when (tool) {
            AiTool.GENERAL_QA -> "Yi tambaya game da lafiyar jikinka."
            AiTool.SYMPTOM_CHECKER -> "Bayyana yadda kake ji don binciken farko."
            AiTool.PERSONALIZED_TIPS -> "Samu shawarwarin abinci, barci, da lafiya."
            AiTool.ACTIVITY_RECOMMENDATION -> "Samu shawarar motsa jiki da hutawa."
        }
    }

    fun aiToolPlaceholder(tool: AiTool): String = when (language) {
        AppLanguage.ENGLISH -> tool.placeholder
        AppLanguage.PIDGIN -> when (tool) {
            AiTool.GENERAL_QA -> "Ask any health question..."
            AiTool.SYMPTOM_CHECKER -> "Describe how your body de do you..."
            AiTool.PERSONALIZED_TIPS -> "Ask for food, sleep, or wellness tips..."
            AiTool.ACTIVITY_RECOMMENDATION -> "Ask for safe exercise or rest plan..."
        }
        AppLanguage.YORUBA -> when (tool) {
            AiTool.GENERAL_QA -> "Béèrè ìbéèrè ìlera èyíkéyìí..."
            AiTool.SYMPTOM_CHECKER -> "Ṣàlàyé àmì àìsàn àti bí ó ṣe pẹ́ tó..."
            AiTool.PERSONALIZED_TIPS -> "Béèrè fún oúnjẹ tàbí ìmọ̀ràn oorun..."
            AiTool.ACTIVITY_RECOMMENDATION -> "Béèrè fún ìtọ́sọ́nà eré ìdárayá..."
        }
        AppLanguage.IGBO -> when (tool) {
            AiTool.GENERAL_QA -> "Jụọ ajụjụ ahụike ọ bụla..."
            AiTool.SYMPTOM_CHECKER -> "Kọwaa mgbaàmà gị na ogologo oge ya..."
            AiTool.PERSONALIZED_TIPS -> "Jụọ maka nri, ụra, ma ọ bụ ahụike..."
            AiTool.ACTIVITY_RECOMMENDATION -> "Jụọ maka mmega ahụ dị mma..."
        }
        AppLanguage.HAUSA -> when (tool) {
            AiTool.GENERAL_QA -> "Tambayi kowace tambayar lafiya..."
            AiTool.SYMPTOM_CHECKER -> "Bayyana alamomin rashin lafiyarka..."
            AiTool.PERSONALIZED_TIPS -> "Nemi shawarar abinci ko barci..."
            AiTool.ACTIVITY_RECOMMENDATION -> "Nemi shawarar motsa jiki..."
        }
    }

    fun aiStarterPrompts(tool: AiTool): List<String> = when (language) {
        AppLanguage.ENGLISH -> when (tool) {
            AiTool.GENERAL_QA -> listOf("Normal adult blood pressure range?", "How to tell malaria from typhoid?", "Safe hydration tips in Lagos heat")
            AiTool.SYMPTOM_CHECKER -> listOf("Fever & joint aches for 2 days", "Mild dizziness when standing up", "Persistent dry cough at night")
            AiTool.PERSONALIZED_TIPS -> listOf("7-day heart-healthy Nigerian meals", "Improve deep sleep quality", "Daily stress management routine")
            AiTool.ACTIVITY_RECOMMENDATION -> listOf("Beginner 20-min brisk walk plan", "Safe stretching after a 5km run", "Low-impact cardio for knee health")
        }
        AppLanguage.PIDGIN -> when (tool) {
            AiTool.GENERAL_QA -> listOf("Wetin be normal blood pressure?", "Difference between malaria and typhoid?", "How to drink water well for hot weather")
            AiTool.SYMPTOM_CHECKER -> listOf("Hot body & joint pain for 2 days", "Eye de turn me when I stand up", "Dry cough for night")
            AiTool.PERSONALIZED_TIPS -> listOf("Healthy Nigerian food for heart", "How to sleep deep well", "Ways to reduce daily stress")
            AiTool.ACTIVITY_RECOMMENDATION -> listOf("20-min brisk waka plan", "Body stretch after run", "Soft exercise for knee")
        }
        AppLanguage.YORUBA -> when (tool) {
            AiTool.GENERAL_QA -> listOf("Kí ni ìwọ̀n ẹ̀jẹ̀ ríru tó dára?", "Ìyàtọ̀ láàárín ibà àti typhoid?", "Ìmọ̀ràn mímu omi ní àsìkò ooru")
            AiTool.SYMPTOM_CHECKER -> listOf("Ibà àti ìrora oríkèé fún ọjọ́ méjì", "Òòyì díẹ̀ nígbà tí mo bá dìde", "Ikọ́ gbígbẹ ní alẹ́")
            AiTool.PERSONALIZED_TIPS -> listOf("Oúnjẹ Nàìjíríà tó dára fún ọkàn", "Bí a ṣe lè sùn dáadáa", "Ọ̀nà láti dín wàhálà kù")
            AiTool.ACTIVITY_RECOMMENDATION -> listOf("Ìrìn ìṣẹ́jú 20 fún olùbẹ̀rẹ̀", "Nína ara lẹ́yìn eré", "Eré rírọrùn fún eékún")
        }
        AppLanguage.IGBO -> when (tool) {
            AiTool.GENERAL_QA -> listOf("Gịnị bụ ọ̀tụ̀tụ̀ ọbara mgbali kwesịrị?", "Ọdịiche dị n'etiti ịba na typhoid?", "Ndụmọdụ ịṅụ mmiri n'oge okpomọkụ")
            AiTool.SYMPTOM_CHECKER -> listOf("Ahụ ọkụ na mgbu nkwonkwo ụbọchị 2", "Isi ọwụwa nta mgbe m biliri", "Ụkwara kpọrọ nkụ n'abalị")
            AiTool.PERSONALIZED_TIPS -> listOf("Nri Naịjirịa dị mma maka obi", "Otu esi ehi ụra nke ọma", "Ụzọ ibelata nchegbu kwa ụbọchị")
            AiTool.ACTIVITY_RECOMMENDATION -> listOf("Atụmatụ ije nkeji 20", "Ịgbatị ahụ mgbe agbachara ọsọ", "Mmega ahụ dị nro maka ikpere")
        }
        AppLanguage.HAUSA -> when (tool) {
            AiTool.GENERAL_QA -> listOf("Mene ne daidaitaccen hawan jini?", "Bambancin zazzabin cizon sauro da typhoid?", "Shawarar shan ruwa a lokacin zafi")
            AiTool.SYMPTOM_CHECKER -> listOf("Zazzabi da ciwon gabobi na kwana 2", "Jiri idan na tashi tsaye", "Busasshen tari da dare")
            AiTool.PERSONALIZED_TIPS -> listOf("Abincin Najeriya mai kyau ga zuciya", "Yadda za a sami barci mai kyau", "Hanyoyin rage damuwa")
            AiTool.ACTIVITY_RECOMMENDATION -> listOf("Tsarin tafiya na minti 20", "Miƙe jiki bayan gudu", "Motsa jiki mai sauƙi ga gwiwa")
        }
    }

    fun offlineFirstAidItems(): List<Pair<String, String>> = when (language) {
        AppLanguage.ENGLISH -> listOf(
            "Severe Bleeding" to "Apply firm, direct pressure with a clean cloth for 10+ minutes. Elevate the limb if no fracture is suspected and seek emergency care.",
            "Fever & Malaria Warning" to "Stay hydrated with clean water or ORS. Seek urgent clinic testing if fever lasts >48 hours, or immediately for confusion, seizures, or yellowing eyes.",
            "Choking (Adult / Child)" to "If unable to cough or speak, give 5 firm back blows between shoulder blades followed by 5 abdominal thrusts until cleared.",
            "Unresponsive / Not Breathing" to "Dial 112 immediately, place person flat on a firm surface, and perform steady chest compressions (100–120/min) at the center of the chest.",
            "Minor Burns" to "Cool under clean running water for 15–20 minutes. Do not apply ice, butter, or toothpaste; cover loosely with clean sterile gauze."
        )
        AppLanguage.PIDGIN -> listOf(
            "Plenty Blood De Comot" to "Use clean cloth press the wound tight for 10+ minutes. Raise the hand or leg up if bone no break, then carry person go hospital sharp.",
            "Hot Body & Malaria Sign" to "Drink clean water or ORS well. Go clinic quick if fever pass 2 days, or sharp-sharp if person de faint, shake, or eye yellow.",
            "Food / Thing Choke Person" to "If person no fit cough or talk, beat back 5 times between shoulder, then press belle inward 5 times until e comot.",
            "Person Faint / No De Breathe" to "Call 112 quick, lay person flat for strong ground, press middle of chest steady (100–120 times per min).",
            "Small Fire / Hot Water Burn" to "Pour cool clean water for 15–20 minutes. No put ice, butter, or toothpaste; cover am gently with clean cloth."
        )
        AppLanguage.YORUBA -> listOf(
            "Ẹ̀jẹ̀ Tí Ó Pọ̀" to "Fi aṣọ mímọ́ tẹ ibi ọgbẹ́ dáadáa fún ìṣẹ́jú mẹ́wàá tàbí jù bẹ́ẹ̀ lọ. Gbé apá tàbí ẹsẹ̀ sókè bí egungun kò bá ṣẹ́ kí o sì wá ìtọ́jú pàjáwìrì.",
            "Ibà & Àmì Malaria" to "Mu omi mímọ́ tàbí ORS dáadáa. Lọ sí ilé-ìwòsàn tí ibà bá ju wákàtí 48 lọ, tàbí lẹ́sẹ̀kẹsẹ̀ tí ojú bá pọ́n tàbí gírì bá dé.",
            "Ọ̀fun Tí Ohun Dì" to "Tí kò bá lè wúkọ́ tàbí sọ̀rọ̀, gbá ẹ̀yìn rẹ̀ ní ìgbà 5 láàárín ejìká, kí o sì tẹ ikùn rẹ̀ sí òkè ní ìgbà 5 títí yóò fi jáde.",
            "Àìgbọ́ / Àìmí" to "Pe 112 lẹ́sẹ̀kẹsẹ̀, tẹ́ ẹni náà sílẹ̀ lórí ilẹ̀ líle, kí o sì tẹ àárín àyà rẹ̀ nígbà 100–120 ní ìṣẹ́jú kan.",
            "Ìjóná Kékeré" to "Da omi tútù mímọ́ sí i fún ìṣẹ́jú 15–20. Má ṣe fi yìnyín, bọ́tà, tàbí ọṣẹ eyín sí i; fi aṣọ mímọ́ bò ó rọ̀rùn."
        )
        AppLanguage.IGBO -> listOf(
            "Ọbara Ọgbụgba Dị Ukwuu" to "Jiri akwa dị ọcha pịa ebe ahụ ike maka nkeji 10+. Welie aka ma ọ bụ ụkwụ ma ọ bụrụ na ọkpụkpụ agbajighị ma gaa ụlọọgwụ.",
            "Ahụ Ọkụ & Ịba" to "Ṅụọ mmiri dị ọcha ma ọ bụ ORS. Gaa ụlọọgwụ ngwa ngwa ma ahụ ọkụ gafee awa 48, ma ọ bụ ozugbo ma anya chaa edo edo.",
            "Ihe Kwụchiri n'Akpiri" to "Ọ bụrụ na ọ naghị akwa ụkwara ma ọ bụ kwuo okwu, kụọ ya azụ ugboro 5 ma pịa afọ ugboro 5 ruo mgbe ọ ga-apụta.",
            "Enweghị Iku Ume / Ndakpọ" to "Kpọọ 112 ozugbo, dinara onye ahụ n'ala siri ike, ma pịa etiti obi ugboro 100–120 kwa nkeji.",
            "Ọkụ Mberede Nta" to "Wụsa mmiri oyi dị ọcha nkeji 15–20. Etinyela ice, butter, ma ọ bụ toothpaste; kpuchie ya na gauze dị ọcha."
        )
        AppLanguage.HAUSA -> listOf(
            "Zubar Jini Mai Yawa" to "Yi amfani da tsumma mai tsafta ka danna wurin sosai na tsawon minti 10+. Ɗaga gaɓar sama idan babu karaya sannan a nemi asibiti.",
            "Zazzabi da Alamun Maleriya" to "Sha ruwa mai tsafta ko ORS. Je asibiti da gaggawa idan zazzabi ya wuce sa'o'i 48 ko idan ido ya yi rawaya.",
            "Maƙurewa a Maƙogwaro" to "Idan mutum ba ya iya tari ko magana, buga tsakiyar baya sau 5 sannan ka danna ciki sau 5 har sai abin ya fito.",
            "Sumewa / Rashin Numfashi" to "Kira 112 nan take, kwantar da mutum a ƙasa mai tauri, sannan a danna tsakiyar ƙirji sau 100–120 a minti ɗaya.",
            "Ƙananan Ƙuna" to "Zuba ruwan sanyi mai tsafta na minti 15–20. Kada a sa kankara, man shanu, ko man goge baki; a rufe da kyalle mai tsafta."
        )
    }

    fun sosCenterTitle(): String = when (language) {
        AppLanguage.ENGLISH -> "Emergency SOS"
        AppLanguage.PIDGIN -> "Emergency SOS"
        AppLanguage.YORUBA -> "Ìkìlọ̀ Pàjáwìrì SOS"
        AppLanguage.IGBO -> "Oku Mberede SOS"
        AppLanguage.HAUSA -> "Ceto na Gaggawa SOS"
    }

    fun sosCenterSubtitle(): String = when (language) {
        AppLanguage.ENGLISH -> "Trigger an alert with your GPS coordinates"
        AppLanguage.PIDGIN -> "Send quick SOS alert with your GPS coordinates"
        AppLanguage.YORUBA -> "Fi ìkìlọ̀ ránṣẹ́ pẹ̀lú ibùdó GPS rẹ"
        AppLanguage.IGBO -> "Ziga oku SOS na ebe GPS gị"
        AppLanguage.HAUSA -> "Aika faɗakarwar SOS tare da wurin GPS ɗinka"
    }

    fun sosTapToActivateLabel(): String = when (language) {
        AppLanguage.ENGLISH -> "TAP FOR 5s SOS"
        AppLanguage.PIDGIN -> "PRESS FOR 5s SOS"
        AppLanguage.YORUBA -> "TẸ̀ FÚN SOS"
        AppLanguage.IGBO -> "PỊA MAKA SOS"
        AppLanguage.HAUSA -> "DANNA DON SOS"
    }

    fun sosCountdownText(seconds: Int): String = when (language) {
        AppLanguage.ENGLISH -> "Activating SOS alert in ${seconds}s..."
        AppLanguage.PIDGIN -> "SOS alert go start for ${seconds}s..."
        AppLanguage.YORUBA -> "Ìkìlọ̀ SOS ń bẹ̀rẹ̀ ní ìṣẹ́jú-àáyá ${seconds}..."
        AppLanguage.IGBO -> "Oku SOS ga-amalite na sekọnd ${seconds}..."
        AppLanguage.HAUSA -> "Za a fara faɗakarwar SOS nan da daƙiƙa ${seconds}..."
    }

    fun sosSendNowLabel(): String = when (language) {
        AppLanguage.ENGLISH -> "Send SOS Now"
        AppLanguage.PIDGIN -> "Send SOS Sharp"
        AppLanguage.YORUBA -> "Fi SOS Ránṣẹ́ Lẹ́sẹ̀kẹsẹ̀"
        AppLanguage.IGBO -> "Ziga SOS Ugbu a"
        AppLanguage.HAUSA -> "Aika SOS Yanzu"
    }

    fun sosAlertActiveTitle(): String = when (language) {
        AppLanguage.ENGLISH -> "SOS Alert Ready to Dispatch"
        AppLanguage.PIDGIN -> "SOS Alert Don Ready"
        AppLanguage.YORUBA -> "Ìkìlọ̀ SOS Ti Ṣetán"
        AppLanguage.IGBO -> "Oku SOS Dị Njikere"
        AppLanguage.HAUSA -> "Faɗakarwar SOS Ta Shirya"
    }

    fun sosSendSmsLabel(): String = when (language) {
        AppLanguage.ENGLISH -> "Send SOS SMS"
        AppLanguage.PIDGIN -> "Send SOS SMS"
        AppLanguage.YORUBA -> "Fi SMS SOS Ránṣẹ́"
        AppLanguage.IGBO -> "Ziga SMS SOS"
        AppLanguage.HAUSA -> "Aika Saƙon SMS SOS"
    }

    fun sosShareAlertLabel(): String = when (language) {
        AppLanguage.ENGLISH -> "Share SOS Alert"
        AppLanguage.PIDGIN -> "Share SOS Alert"
        AppLanguage.YORUBA -> "Pín Ìkìlọ̀ SOS"
        AppLanguage.IGBO -> "Kekọrịta Oku SOS"
        AppLanguage.HAUSA -> "Raba Faɗakarwar SOS"
    }

    fun sosResetLabel(): String = when (language) {
        AppLanguage.ENGLISH -> "Stand Down SOS"
        AppLanguage.PIDGIN -> "Stop SOS"
        AppLanguage.YORUBA -> "Dá SOS Dúró"
        AppLanguage.IGBO -> "Kwụsị SOS"
        AppLanguage.HAUSA -> "Tsayar da SOS"
    }

    fun sosHotlinesHeader(): String = when (language) {
        AppLanguage.ENGLISH -> "Emergency Hotlines"
        AppLanguage.PIDGIN -> "Emergency Numbers"
        AppLanguage.YORUBA -> "Àwọn Nọ́ńbà Pàjáwìrì"
        AppLanguage.IGBO -> "Nọmba Mberede"
        AppLanguage.HAUSA -> "Lambobin Gaggawa"
    }

    fun sosTrustedContactHeader(): String = when (language) {
        AppLanguage.ENGLISH -> "Trusted SOS Contact"
        AppLanguage.PIDGIN -> "Your Trusted SOS Person"
        AppLanguage.YORUBA -> "Olùbásọ̀rọ̀ Pàjáwìrì SOS"
        AppLanguage.IGBO -> "Onye Ntukwasi Obi SOS"
        AppLanguage.HAUSA -> "Amintaccen Mai Tuntuɓa na SOS"
    }

    fun sosMedicalCardHeader(): String = when (language) {
        AppLanguage.ENGLISH -> "Responder Medical ID"
        AppLanguage.PIDGIN -> "Doctor Emergency Info"
        AppLanguage.YORUBA -> "Ìwé Ìdánimọ̀ Ìlera"
        AppLanguage.IGBO -> "Kaadị Ahụike Mberede"
        AppLanguage.HAUSA -> "Katin Bayanin Lafiya"
    }

    fun sosOpenCenterLabel(): String = when (language) {
        AppLanguage.ENGLISH -> "Open SOS Alert & Medical ID"
        AppLanguage.PIDGIN -> "Open SOS Alert & Medical ID"
        AppLanguage.YORUBA -> "Ṣí SOS & Ìdánimọ̀ Ìlera"
        AppLanguage.IGBO -> "Mepee SOS & Kaadị Ahụike"
        AppLanguage.HAUSA -> "Buɗe SOS & Katin Lafiya"
    }

    fun connectSolanaWalletLabel(): String = when (language) {
        AppLanguage.ENGLISH -> "Connect Solana Wallet"
        AppLanguage.PIDGIN -> "Connect Solana Wallet"
        AppLanguage.YORUBA -> "So Àpamọ́wọ́ Solana Pọ̀"
        AppLanguage.IGBO -> "Jikọọ Obere Ego Solana"
        AppLanguage.HAUSA -> "Haɗa Jakar Solana"
    }

    fun dynamicConnectSubtitle(): String = when (language) {
        AppLanguage.ENGLISH -> "Connect via Phantom/MWA, encrypted Ed25519 key, or Solana Mainnet address."
        AppLanguage.PIDGIN -> "Connect with Phantom/MWA, secure Solana key, or address for Mainnet SOL & USDC."
        AppLanguage.YORUBA -> "Sopọ̀ pẹ̀lú Phantom/MWA, kọ́kọ́rọ́ Solana Mainnet, tàbí àdírẹ́sì fún SOL àti USDC."
        AppLanguage.IGBO -> "Jikọọ site na Phantom/MWA, igodo Solana Mainnet, ma ọ bụ adreesị maka SOL & USDC."
        AppLanguage.HAUSA -> "Haɗa ta Phantom/MWA, maɓallin Solana Mainnet, ko adireshi don SOL da USDC."
    }

    fun disconnectWalletLabel(): String = when (language) {
        AppLanguage.ENGLISH -> "Disconnect Wallet"
        AppLanguage.PIDGIN -> "Comot Wallet"
        AppLanguage.YORUBA -> "Ge Àpamọ́wọ́ Kúrò"
        AppLanguage.IGBO -> "Kwụpụ Obere Ego"
        AppLanguage.HAUSA -> "Cire Haɗin Jaka"
    }

    fun aboutAppTitle(): String = when (language) {
        AppLanguage.ENGLISH -> "About IsabiCare AI"
        AppLanguage.PIDGIN -> "About IsabiCare AI"
        AppLanguage.YORUBA -> "Nípa IsabiCare AI"
        AppLanguage.IGBO -> "Gbasara IsabiCare AI"
        AppLanguage.HAUSA -> "Game da IsabiCare AI"
    }

    fun aboutAppSubtitle(): String = when (language) {
        AppLanguage.ENGLISH -> "Version, mission, data sources, and support"
        AppLanguage.PIDGIN -> "App version, wetin we do, data sources, and help"
        AppLanguage.YORUBA -> "Ẹ̀dà app, èrò wa, orísun dátà, àti ìrànwọ́"
        AppLanguage.IGBO -> "Ụdị ngwa, ebumnuche, isi mmalite data, na nkwado"
        AppLanguage.HAUSA -> "Sigar manhaja, manufa, tushen bayanai, da tallafi"
    }

    fun aboutHeroTagline(): String = when (language) {
        AppLanguage.ENGLISH -> "Nigeria's offline-ready healthcare directory, emergency SOS companion, AI health guide, and emergency wallet."
        AppLanguage.PIDGIN -> "Nigeria offline-ready hospital finder, quick SOS alert, AI health guide, and emergency wallet."
        AppLanguage.YORUBA -> "Ìtọ́sọ́nà ilé-ìwòsàn Nàìjíríà láìní íntánẹ́ẹ̀tì, SOS pàjáwìrì, olùrànlọ́wọ́ ìlera AI, àti àpamọ́wọ́ pàjáwìrì."
        AppLanguage.IGBO -> "Ndekọ ụlọọgwụ Naịjirịa na-arụ ọrụ n'enweghị ịntanetị, SOS mberede, onye nduzi ahụike AI, na obere ego mberede."
        AppLanguage.HAUSA -> "Jagoran asibitocin Najeriya maras intanet, SOS na gaggawa, jagoran lafiya na AI, da jakar kuɗin gaggawa."
    }

    fun aboutMissionHeading(): String = when (language) {
        AppLanguage.ENGLISH -> "Our Mission"
        AppLanguage.PIDGIN -> "Wetin We Stand For"
        AppLanguage.YORUBA -> "Èrò Àti Ìran Wa"
        AppLanguage.IGBO -> "Ebumnuche Anyị"
        AppLanguage.HAUSA -> "Manufarmu"
    }

    fun aboutMissionBody(): String = when (language) {
        AppLanguage.ENGLISH -> "IsabiCare makes finding trusted hospitals, clinics, pharmacies, diagnostics, and emergency care across Nigeria faster and more reliable—even when mobile data is weak or unavailable."
        AppLanguage.PIDGIN -> "IsabiCare de help people across Nigeria find trusted hospitals, clinics, chemists, lab centers, and urgent care sharp-sharp—even when network no strong."
        AppLanguage.YORUBA -> "IsabiCare ń jẹ́ kí wíwá àwọn ilé-ìwòsàn, ilé-òògùn, ibi àyẹ̀wò, àti ìtọ́jú pàjáwìrì ní Nàìjíríà yára kí ó sì rọrùn—kódà nígbà tí íntánẹ́ẹ̀tì kò bá sí."
        AppLanguage.IGBO -> "IsabiCare na-eme ka ịchọta ụlọọgwụ, ụlọ ahịa ọgwụ, ebe nyocha, na enyemaka mberede na Naịjirịa dị ngwa ma bụrụ nke a pụrụ ịtụkwasị obi—ọbụlagodi mgbe ịntanetị na-adịghị."
        AppLanguage.HAUSA -> "IsabiCare yana sa nemo asibitoci, kantunan magani, cibiyoyin gwaji, da agajin gaggawa a Najeriya ya zama da sauri da sauƙi—ko da babu intanet mai ƙarfi."
    }

    fun aboutCoreCapabilitiesHeading(): String = when (language) {
        AppLanguage.ENGLISH -> "What IsabiCare Includes"
        AppLanguage.PIDGIN -> "Wetin Dey Inside IsabiCare"
        AppLanguage.YORUBA -> "Ohun Tí Ó Wà Nínú IsabiCare"
        AppLanguage.IGBO -> "Ihe Dị n'Ime IsabiCare"
        AppLanguage.HAUSA -> "Abubuwan Da Ke Cikin IsabiCare"
    }

    fun aboutAppDetailsHeading(): String = when (language) {
        AppLanguage.ENGLISH -> "App Information"
        AppLanguage.PIDGIN -> "App Details"
        AppLanguage.YORUBA -> "Ìwífún Nípa App"
        AppLanguage.IGBO -> "Ozi Ngwa"
        AppLanguage.HAUSA -> "Bayanin Manhaja"
    }

    fun aboutDataAttributionHeading(): String = when (language) {
        AppLanguage.ENGLISH -> "Data Sources & Safety Notice"
        AppLanguage.PIDGIN -> "Data Sources & Safety Warning"
        AppLanguage.YORUBA -> "Orísun Dátà & Ìkìlọ̀ Ààbò"
        AppLanguage.IGBO -> "Isi Mmalite Data & Ọkwa Nchekwa"
        AppLanguage.HAUSA -> "Tushen Bayanai & Gargaɗin Tsaro"
    }

    fun aboutDataAttributionBody(): String = when (language) {
        AppLanguage.ENGLISH -> "Facility records combine open public directories (Nigeria Health Facility Registry, OpenStreetMap, Wikidata) and verified community submissions. IsabiCare provides health information only—always dial 112 or visit the nearest hospital in an emergency."
        AppLanguage.PIDGIN -> "Hospital info come from open public records (Nigeria Health Facility Registry, OpenStreetMap, Wikidata) and community updates. IsabiCare na for information only—always call 112 or rush go closest hospital for real emergency."
        AppLanguage.YORUBA -> "Àkọsílẹ̀ ilé-ìwòsàn wá láti inú dátà gbangba (Nigeria Health Facility Registry, OpenStreetMap, Wikidata) àti ìfọwọ́sowọ́pọ̀ àwùjọ. Ìwífún nìkan ni IsabiCare ń pèsè—pe 112 lẹ́sẹ̀kẹsẹ̀ nígbà pàjáwìrì."
        AppLanguage.IGBO -> "Ndekọ ụlọọgwụ sitere na data ọha (Nigeria Health Facility Registry, OpenStreetMap, Wikidata) na ntinye obodo. IsabiCare bụ maka ozi naanị—kpọọ 112 ozugbo ma ọ bụ gaa ụlọọgwụ kacha nso n'oge mberede."
        AppLanguage.HAUSA -> "Bayanan asibitoci sun fito ne daga kundin jama'a (Nigeria Health Facility Registry, OpenStreetMap, Wikidata) da gudummawar al'umma. IsabiCare na bayani ne kawai—kira 112 nan take a lokacin gaggawa."
    }

    fun aboutConnectHeading(): String = when (language) {
        AppLanguage.ENGLISH -> "Support & Website"
        AppLanguage.PIDGIN -> "Contact Us & Website"
        AppLanguage.YORUBA -> "Ìrànwọ́ & Ojú-òpó Wẹ́ẹ̀bù"
        AppLanguage.IGBO -> "Nkwado & Weebụsaịtị"
        AppLanguage.HAUSA -> "Tallafi & Gidan Yanar Gizo"
    }

    fun aboutVisitWebsiteLabel(): String = when (language) {
        AppLanguage.ENGLISH -> "Visit care.isabi.cloud"
        AppLanguage.PIDGIN -> "Open care.isabi.cloud"
        AppLanguage.YORUBA -> "Bẹ care.isabi.cloud wò"
        AppLanguage.IGBO -> "Gaa na care.isabi.cloud"
        AppLanguage.HAUSA -> "Ziyarci care.isabi.cloud"
    }

    fun aboutEmailSupportLabel(): String = when (language) {
        AppLanguage.ENGLISH -> "Email care@isabi.cloud"
        AppLanguage.PIDGIN -> "Email care@isabi.cloud"
        AppLanguage.YORUBA -> "Fi Ímeèlì Ránṣẹ́ sí care@isabi.cloud"
        AppLanguage.IGBO -> "Ziga Email na care@isabi.cloud"
        AppLanguage.HAUSA -> "Aika Imel zuwa care@isabi.cloud"
    }

    fun exitAppDialogTitle(): String = when (language) {
        AppLanguage.ENGLISH -> "Exit IsabiCare AI?"
        AppLanguage.PIDGIN -> "Comot for IsabiCare AI?"
        AppLanguage.YORUBA -> "Jáde ní IsabiCare AI?"
        AppLanguage.IGBO -> "Pụọ na IsabiCare AI?"
        AppLanguage.HAUSA -> "Fita daga IsabiCare AI?"
    }

    fun exitAppDialogBody(): String = when (language) {
        AppLanguage.ENGLISH -> "Are you sure you want to close the app?"
        AppLanguage.PIDGIN -> "You sure say you wan close the app?"
        AppLanguage.YORUBA -> "Ṣé o dá ọ lójú pé o fẹ́ pa app yìí dé?"
        AppLanguage.IGBO -> "Ị ji n'aka na ị chọrọ imechi ngwa a?"
        AppLanguage.HAUSA -> "Ka tabbata kana son rufe wannan manhajar?"
    }

    fun exitAppConfirmLabel(): String = when (language) {
        AppLanguage.ENGLISH -> "Exit"
        AppLanguage.PIDGIN -> "Yes, Exit"
        AppLanguage.YORUBA -> "Jáde"
        AppLanguage.IGBO -> "Pụọ"
        AppLanguage.HAUSA -> "Fita"
    }

    fun exitAppStayLabel(): String = when (language) {
        AppLanguage.ENGLISH -> "Stay"
        AppLanguage.PIDGIN -> "Stay"
        AppLanguage.YORUBA -> "Dúró"
        AppLanguage.IGBO -> "Nọrọ"
        AppLanguage.HAUSA -> "Tsaya"
    }

    fun shareAppTitle(): String = when (language) {
        AppLanguage.ENGLISH -> "Share App"
        AppLanguage.PIDGIN -> "Share App"
        AppLanguage.YORUBA -> "Pín App"
        AppLanguage.IGBO -> "Kekọrịta Ngwa"
        AppLanguage.HAUSA -> "Raba Manhaja"
    }

    fun shareAppSubtitle(): String = when (language) {
        AppLanguage.ENGLISH -> "Send IsabiCare to friends and family"
        AppLanguage.PIDGIN -> "Tell friends and family about IsabiCare"
        AppLanguage.YORUBA -> "Pe àwọn ọ̀rẹ́ àti ẹbí láti lo IsabiCare"
        AppLanguage.IGBO -> "Ziga IsabiCare nye ndị enyi na ezinụlọ"
        AppLanguage.HAUSA -> "Aika IsabiCare ga abokai da iyali"
    }

    fun shareAppMessage(): String = when (language) {
        AppLanguage.ENGLISH -> "Find nearby hospitals, pharmacies, and fast emergency help across Nigeria with IsabiCare: https://care.isabi.cloud"
        AppLanguage.PIDGIN -> "Find nearby hospitals, chemists, and fast emergency help across Nigeria with IsabiCare: https://care.isabi.cloud"
        AppLanguage.YORUBA -> "Wá ilé-ìwòsàn, ilé-òògùn, àti ìrànwọ́ pàjáwìrì ní Nàìjíríà pẹ̀lú IsabiCare: https://care.isabi.cloud"
        AppLanguage.IGBO -> "Chọta ụlọọgwụ, ụlọ ahịa ọgwụ, na enyemaka mberede na Naịjirịa site na IsabiCare: https://care.isabi.cloud"
        AppLanguage.HAUSA -> "Nemo asibitoci, kantunan magani, da taimakon gaggawa a Najeriya tare da IsabiCare: https://care.isabi.cloud"
    }
}

val LocalAppStrings = staticCompositionLocalOf { englishStrings() }

fun speechLocaleFor(language: AppLanguage): Locale = when (language) {
    AppLanguage.ENGLISH -> Locale("en", "NG")
    AppLanguage.PIDGIN -> Locale("en", "NG")
    AppLanguage.YORUBA -> Locale("yo", "NG")
    AppLanguage.IGBO -> Locale("ig", "NG")
    AppLanguage.HAUSA -> Locale("ha", "NG")
}

fun stringsFor(language: AppLanguage): AppStrings = when (language) {
    AppLanguage.ENGLISH -> englishStrings()
    AppLanguage.PIDGIN -> pidginStrings()
    AppLanguage.YORUBA -> yorubaStrings()
    AppLanguage.IGBO -> igboStrings()
    AppLanguage.HAUSA -> hausaStrings()
}

private fun englishStrings() = AppStrings(
    language = AppLanguage.ENGLISH,
    tabHome = "Home",
    tabExplore = "Explore",
    tabAi = "AI",
    tabActivities = "Activities",
    tabYou = "You",
    searchFacilitiesPlaceholder = "Search facilities...",
    searchAiPlaceholder = "Ask IsabiCare AI...",
    searchModeFacilities = "Search Facilities",
    searchModeAi = "Ask IsabiCare AI",
    emergencyLabel = "Emergency",

    offlineMapLabel = "Offline Map",
    enableGpsPrompt = "Enable GPS for nearby care",
    allowLabel = "Allow",
    routeActiveLabel = "Route Active",
    navigateLabel = "Navigate",
    clearLabel = "Clear",
    kmAwaySuffix = "km away",

    welcomeBack = "Welcome Back",
    signInDashboardSubtitle = "Sign in to continue to your dashboard.",
    signInFeatureSummary = "Unlock your PIN-protected NGN & Solana Emergency Wallet, personal medical profile, emergency contacts, and cloud sync.",
    signInWithGoogle = "Sign in with Google",
    signingIn = "Signing in...",
    byContinuingAgree = "By continuing, you agree to our",
    termsOfUse = "Terms of Use",
    andWord = "and",
    privacyPolicy = "Privacy Policy",
    signedInAs = "Signed in as",
    logOut = "Log Out",

    emergencyWalletTitle = "Emergency Wallet",
    emergencyWalletSubtitle = "Manage your emergency medical funds.",
    accountInfoTitle = "Account Information",
    accountInfoSubtitle = "Edit your personal details.",
    emergencySetupTitle = "Emergency Setup",
    emergencySetupSubtitle = "Manage contacts and location.",
    manageSubscriptionTitle = "Manage Subscription",
    manageSubscriptionSubtitle = "View or upgrade your plan.",
    contributeTitle = "Contribute",
    contributeSubtitle = "Donate, report bugs, add a facility.",
    appSettingsTitle = "App Settings",
    appSettingsSubtitle = "Adjust notifications and preferences.",
    profileWelcomeSubtitle = "Manage your health profile, emergency wallet, and settings.",
    sosReadyLabel = "SOS Ready",
    setupSosLabel = "Setup SOS",
    medicalIdLabel = "Medical ID",

    settingsHeaderSubtitle = "Manage your application preferences and notification settings.",
    notificationsHeading = "Notifications",
    receiveNotificationsTitle = "Receive Health & SOS Notifications",
    receiveNotificationsSubtitle = "Allow us to send you important updates, reminders, and SOS alerts.",
    offlineCacheTitle = "Offline Facility Directory Cache",
    offlineCacheSubtitle = "Keep Nigeria healthcare map and facility details searchable offline.",
    biometricUnlockTitle = "Biometric Wallet Quick-Unlock",
    biometricUnlockSubtitle = "Use fingerprint or face unlock alongside your wallet PIN.",
    appearanceHeading = "Appearance",
    themeLabel = "Theme",
    themeSystem = "System",
    themeLight = "Light",
    themeDark = "Dark",
    themeHelper = "Choose how IsabiCare looks on your device.",
    languageHeading = "Language",
    appLanguageLabel = "App Language",
    languageHelper = "Translates the app interface locally on your device (instant & offline-ready).",
    dataCacheHeading = "Data & Cache",
    dataCacheDescription = "Clear cached AI chat history, local activity drafts, offline facilities, and sign out of this device.",
    clearLocalCache = "Clear Local Cache",
    legalComplianceHeading = "Legal & Compliance",
    termsSubtitle = "Eligibility, rules, and service scope",
    privacySubtitle = "How medical and account data is protected",
    disclaimerTitle = "Disclaimer",
    disclaimerSubtitle = "Medical guidance and emergency limits",
    cookiesTitle = "Cookies Policy",
    cookiesSubtitle = "Local storage, session tokens, and preferences",
    offlineModeActiveStatus = "Offline Mode Active",
    connectedSyncReadyStatus = "Connected • Cloud Sync Ready",

    personalDetailsTitle = "Personal Details",
    personalDetailsSubtitle = "Used to identify you on emergency dispatch cards",
    fullNameLabel = "Full Name",
    phoneNumberLabel = "Phone Number",
    dobLabel = "Date of Birth",
    genderLabel = "Gender",
    medicalIdTitle = "Medical ID & Health Profile",
    medicalIdSubtitle = "Critical details for first responders and urgent triage",
    quickSelectBloodType = "Quick-select Blood Type",
    bloodTypeLabel = "Blood Type (e.g. O+)",
    allergiesLabel = "Allergies",
    conditionsLabel = "Medical Conditions",
    saveAccountInfo = "Save Account Info",
    savingChanges = "Saving Changes...",
    walletPinSecurityTitle = "Wallet PIN Security",
    changePin = "Change PIN",
    createPin = "Create PIN",
    forgotPin = "Forgot PIN",

    exploreHeadline = "Explore Your Health &\nWellness Options",
    exploreSubheadline = "Find hospitals, clinics, pharmacies, diagnostic centers, dental and optical clinics, specialist centers, gyms, spas, and more. Use the filters below to narrow your search.",
    filterFacilities = "Filter Facilities",
    exploreSearchLabel = "Search by name, address, service, or type",
    exploreSearchPlaceholder = "e.g., Hospital, Pharmacy, or Ikeja",
    filterByType = "Filter by type",
    allTypes = "All Types",
    facilitiesNearMe = "Facilities Near Me",
    clearAllFilters = "Clear All Filters",
    addMissingFacilityCta = "Missing a hospital or clinic? Add to directory",
    facilitySingular = "facility",
    facilityPlural = "facilities",
    foundSuffix = "found",
    sortedByDistance = "Sorted by distance",
    noMatchingFacilitiesTitle = "No matching facilities found",
    noMatchingFacilitiesBody = "Adjust your search query, type filter, or 10km proximity filter to see more results.",
    detailsLabel = "Details",
    directionsLabel = "Directions",
    callLabel = "Call",
    shareLabel = "Share",
    servicesOfferedLabel = "Services Offered:",
    closeLabel = "Close",
    cancelLabel = "Cancel",
    addFacilityTitle = "Add Healthcare Facility",
    addFacilitySubtitle = "Help keep Nigeria's health directory accurate and up to date.",
    submitFacilityLabel = "Submit Facility",

    emergencyTitle = "Emergency Assistance",
    emergencySubtitle = "For immediate life-threatening situations select your emergency to find nearby facilities.",
    call112Directly = "Call 112 Directly",
    acquiringLocation = "Acquiring your location...",
    callFacilityLabel = "Call Facility",
    browseNearbyExplore = "Browse Nearby in Explore",

    aiAssistantTitle = "IsabiCare AI",
    newChat = "New Chat",
    aiInputPlaceholder = "Ask IsabiCare AI anything...",
    aiGreetingSubtitle = "How can I help you today?",
    quickSuggestionsLabel = "Quick suggestions",
    thinkingLabel = "Thinking...",
    call112Label = "Call 112",
    startNewChatTitle = "Start New Chat?",
    startNewChatBody = "This clears the current AI conversation history on this device.",
    clearChatLabel = "Clear Chat",

    activitiesTitle = "Activities",
    runningLabel = "Running",
    walkingLabel = "Walking",
    cyclingLabel = "Cycling",
    sleepingLabel = "Sleeping",
    inProgressSuffix = "in Progress",
    stopLabel = "Stop",
    aiCoachTitle = "AI Activity Coach",
    tipPrefix = "Tip",
    resetActivitiesTitle = "Reset All Activity Data?",
    resetActivitiesBody = "This clears all recorded running, walking, cycling, and sleep totals across your history.",
    resetLabel = "Reset",
    activityHistoryTitle = "Activity History",
    walkAndCycleLabel = "Walk & Cycle",
    sleepLabel = "Sleep",
    noActivityYetTitle = "No activity recorded yet",
    noActivityYetBody = "Start a run, walk, cycle, or sleep session to unlock 7-day charts and AI coaching.",
    startAnActivityLabel = "Start an activity",
    aiCoachSubtitle = "Personalized weekly fitness, pacing, and sleep guidance based on your 7-day activity logs.",
    generateWeeklyAnalysisLabel = "Generate Weekly Analysis",
    refreshAnalysisLabel = "Refresh Analysis",
    analyzingActivityLabel = "Analyzing your 7-day activity...",
    noAnalysisYetTitle = "Ready to Coach Your Week",
    noAnalysisYetBody = "Track a run, walk, cycle, or sleep session, then tap below for tailored recommendations.",
    weeklySnapshotLabel = "7-Day Snapshot",
    viewFullHistoryLabel = "View 7-Day Charts",
    askAiCoachFollowupLabel = "Ask AI for a Custom Plan",
    coachSummaryHeading = "Weekly Summary",
    openAiCoachLabel = "Open AI Activity Coach",
    aiCoachBannerSubtitle = "Tap for personalized insights on your workouts & sleep",

    cryptoWalletTab = "Crypto Wallet",
    ngnWalletTab = "NGN Wallet",
    currentNgnBalance = "Current NGN Balance",
    ngnSpendableSubtitle = "Money you can spend right now",
    cryptoBalanceLabel = "SOL / USDC Balance (Solana)",
    liveOnChainSubtitle = "Live on-chain balance · updates automatically",
    depositLabel = "Deposit",
    sendLabel = "Send",
    transactionHistoryTitle = "Transaction History",
    ngnTransactionHistoryTitle = "NGN Transaction History",
    moneyInLabel = "Money in",
    moneyOutLabel = "Money out",
    walletOfflineNotice = "Offline Mode • Viewing cached wallet & history. Connect to transact.",
    unlockWalletTitle = "Unlock Emergency Wallet",
    enterPinSubtitle = "Enter your 4-digit PIN",
    forgotPinQuestion = "Forgot PIN?",
    createPinTitle = "Create Transaction PIN",

    offlineBannerNetworkLost = "No internet • Offline mode active",
    offlineBannerManual = "Offline mode enabled • Using device cache",
    goOnlineLabel = "Go Online",
    manualOfflineTitle = "Offline Compatibility Mode",
    manualOfflineSubtitle = "Use cached facilities, map tiles, and local activity tracking without mobile data.",
    offlinePackTitle = "Download Offline Map Pack",
    offlinePackDownloading = "Downloading Offline Tiles...",
    syncNowLabel = "Sync Pending Data",
    syncingOfflineUpdatesLabel = "Syncing offline updates...",
    offlineAiTitle = "Offline Mode • Cloud AI Unavailable",
    offlineAiBody = "Saved chat history stays readable. Use the Offline First-Aid Guide below or dial 112 in an emergency.",
    offlineFirstAidTitle = "Offline First-Aid & Emergency Guide",
    offlineOpenDirectory = "Browse Cached Facilities"
)

private fun pidginStrings() = AppStrings(
    language = AppLanguage.PIDGIN,
    tabHome = "Home",
    tabExplore = "Find Care",
    tabAi = "AI",
    tabActivities = "Waka & Sleep",
    tabYou = "You",
    searchFacilitiesPlaceholder = "Find hospital or pharmacy...",
    searchAiPlaceholder = "Ask IsabiCare AI...",
    searchModeFacilities = "Find Hospital",
    searchModeAi = "Ask IsabiCare AI",
    emergencyLabel = "Emergency",

    offlineMapLabel = "Offline Map",
    enableGpsPrompt = "On GPS make e show hospital near you",
    allowLabel = "Allow",
    routeActiveLabel = "Road Active",
    navigateLabel = "Go Now",
    clearLabel = "Clear",
    kmAwaySuffix = "km from here",

    welcomeBack = "Welcome Back",
    signInDashboardSubtitle = "Sign in make you enter your dashboard.",
    signInFeatureSummary = "Open your PIN-protected NGN & Solana Emergency Wallet, medical profile, emergency contacts, and cloud sync.",
    signInWithGoogle = "Sign in with Google",
    signingIn = "De sign in...",
    byContinuingAgree = "As you de continue, you agree to our",
    termsOfUse = "Terms of Use",
    andWord = "and",
    privacyPolicy = "Privacy Policy",
    signedInAs = "You sign in as",
    logOut = "Comot Account",

    emergencyWalletTitle = "Emergency Wallet",
    emergencyWalletSubtitle = "Manage your emergency health money.",
    accountInfoTitle = "Account Information",
    accountInfoSubtitle = "Change your personal details.",
    emergencySetupTitle = "Emergency Setup",
    emergencySetupSubtitle = "Set emergency contact and location.",
    manageSubscriptionTitle = "Manage Subscription",
    manageSubscriptionSubtitle = "Check or upgrade your plan.",
    contributeTitle = "Contribute",
    contributeSubtitle = "Support, report bug, or add hospital.",
    appSettingsTitle = "App Settings",
    appSettingsSubtitle = "Set alerts, theme, and language.",
    profileWelcomeSubtitle = "Manage your health details, emergency wallet, and app settings.",
    sosReadyLabel = "SOS Ready",
    setupSosLabel = "Set SOS",
    medicalIdLabel = "Medical ID",

    settingsHeaderSubtitle = "Arrange how the app de work and send alerts.",
    notificationsHeading = "Alerts & Updates",
    receiveNotificationsTitle = "Receive Health & SOS Alerts",
    receiveNotificationsSubtitle = "Make we send you important health reminders and SOS updates.",
    offlineCacheTitle = "Save Hospitals for Offline",
    offlineCacheSubtitle = "Keep Nigeria health places searchable even if network no dey.",
    biometricUnlockTitle = "Fingerprint / Face Unlock",
    biometricUnlockSubtitle = "Use fingerprint or face quick-unlock with your wallet PIN.",
    appearanceHeading = "Look & Theme",
    themeLabel = "Theme",
    themeSystem = "Phone Default",
    themeLight = "Bright (Light)",
    themeDark = "Dark Mode",
    themeHelper = "Choose how IsabiCare go look for your phone.",
    languageHeading = "Language",
    appLanguageLabel = "App Language",
    languageHelper = "E de translate app words straight for your phone (no need internet or AI).",
    dataCacheHeading = "Data & Cache",
    dataCacheDescription = "Clear saved AI chats, offline hospital cache, and sign out from this phone.",
    clearLocalCache = "Clear Phone Cache",
    legalComplianceHeading = "Legal & Rules",
    termsSubtitle = "Rules and how the service de work",
    privacySubtitle = "How we de protect your health and account data",
    disclaimerTitle = "Disclaimer",
    disclaimerSubtitle = "Medical advice limits and 112 emergency notice",
    cookiesTitle = "Cookies Policy",
    cookiesSubtitle = "Local storage and login session details",
    offlineModeActiveStatus = "Offline Mode Dey ON",
    connectedSyncReadyStatus = "Network Dey • Cloud Sync Ready",

    personalDetailsTitle = "Personal Details",
    personalDetailsSubtitle = "E de show for emergency dispatch card",
    fullNameLabel = "Full Name",
    phoneNumberLabel = "Phone Number",
    dobLabel = "Date of Birth",
    genderLabel = "Gender",
    medicalIdTitle = "Medical ID & Health Profile",
    medicalIdSubtitle = "Important health info for doctors during emergency",
    quickSelectBloodType = "Quick-pick Blood Group",
    bloodTypeLabel = "Blood Group (e.g. O+)",
    allergiesLabel = "Allergies (Things wey de react)",
    conditionsLabel = "Health Conditions",
    saveAccountInfo = "Save Account Info",
    savingChanges = "De save...",
    walletPinSecurityTitle = "Wallet PIN Security",
    changePin = "Change PIN",
    createPin = "Create PIN",
    forgotPin = "I Forget PIN",

    exploreHeadline = "Find Health & Wellness\nPlaces Near You",
    exploreSubheadline = "Find hospitals, clinics, pharmacies, lab centers, eye & dental clinics, gyms, and more. Filter am below.",
    filterFacilities = "Filter Hospitals & Clinics",
    exploreSearchLabel = "Search by name, area, service, or type",
    exploreSearchPlaceholder = "e.g., Hospital, Pharmacy, or Ikeja",
    filterByType = "Pick type",
    allTypes = "All Types",
    facilitiesNearMe = "Places Near Me",
    clearAllFilters = "Clear Filters",
    addMissingFacilityCta = "Hospital or clinic no dey list? Add am here",
    facilitySingular = "place",
    facilityPlural = "places",
    foundSuffix = "we see",
    sortedByDistance = "Arrange by nearness",
    noMatchingFacilitiesTitle = "We no see any place wey match",
    noMatchingFacilitiesBody = "Change your search words or clear filter make more places show.",
    detailsLabel = "Details",
    directionsLabel = "Directions",
    callLabel = "Call",
    shareLabel = "Share",
    servicesOfferedLabel = "Work Wey Dem De Do:",
    closeLabel = "Close",
    cancelLabel = "Cancel",
    addFacilityTitle = "Add Hospital or Clinic",
    addFacilitySubtitle = "Help make Nigeria health map correct for everybody.",
    submitFacilityLabel = "Submit Hospital",

    emergencyTitle = "Emergency Help",
    emergencySubtitle = "For sharp-sharp emergency matter, pick wetin happen make we find hospital near you.",
    call112Directly = "Call 112 Sharp",
    acquiringLocation = "De find where you dey...",
    callFacilityLabel = "Call Hospital",
    browseNearbyExplore = "Check Places Near You",

    aiAssistantTitle = "IsabiCare AI",
    newChat = "New Chat",
    aiInputPlaceholder = "Ask IsabiCare AI anything...",
    aiGreetingSubtitle = "How I fit help you today?",
    quickSuggestionsLabel = "Quick questions",
    thinkingLabel = "De think...",
    call112Label = "Call 112",
    startNewChatTitle = "Start New Chat?",
    startNewChatBody = "This go clear your current AI chat for this phone.",
    clearChatLabel = "Clear Chat",

    activitiesTitle = "Waka & Sleep",
    runningLabel = "Run",
    walkingLabel = "Waka",
    cyclingLabel = "Bicycle",
    sleepingLabel = "Sleep",
    inProgressSuffix = "De Go On",
    stopLabel = "Stop",
    aiCoachTitle = "AI Fitness Coach",
    tipPrefix = "Advice",
    resetActivitiesTitle = "Clear All Activity Data?",
    resetActivitiesBody = "This go clear all run, waka, bicycle, and sleep numbers wey you don save.",
    resetLabel = "Clear Am",
    activityHistoryTitle = "Activity History",
    walkAndCycleLabel = "Waka & Cycle",
    sleepLabel = "Sleep",
    noActivityYetTitle = "Nothing dey here yet",
    noActivityYetBody = "Start run, waka, bicycle, or sleep session to see your 7-day chart.",
    startAnActivityLabel = "Start One Activity",
    aiCoachSubtitle = "Correct weekly waka, run, and sleep advice from your 7-day record.",
    generateWeeklyAnalysisLabel = "Check Weekly AI Advice",
    refreshAnalysisLabel = "Refresh Advice",
    analyzingActivityLabel = "De check your 7-day record...",
    noAnalysisYetTitle = "Coach Ready For You",
    noAnalysisYetBody = "Start run, waka, bicycle, or sleep session, then press button make AI coach advise you.",
    weeklySnapshotLabel = "7-Day Record",
    viewFullHistoryLabel = "See 7-Day Charts",
    askAiCoachFollowupLabel = "Ask AI For Workout Plan",
    coachSummaryHeading = "Weekly Advice",
    openAiCoachLabel = "Open AI Fitness Coach",
    aiCoachBannerSubtitle = "Press here to see AI advice for your body & sleep",

    cryptoWalletTab = "Crypto Wallet",
    ngnWalletTab = "NGN Wallet",
    currentNgnBalance = "Your NGN Balance",
    ngnSpendableSubtitle = "Money wey you fit spend right now",
    cryptoBalanceLabel = "SOL / USDC Balance (Solana)",
    liveOnChainSubtitle = "Live balance · e de update by itself",
    depositLabel = "Put Money",
    sendLabel = "Send Money",
    transactionHistoryTitle = "Transaction History",
    ngnTransactionHistoryTitle = "NGN Transaction History",
    moneyInLabel = "Money enter",
    moneyOutLabel = "Money comot",
    walletOfflineNotice = "Offline Mode • You de view saved wallet & history. On network to send money.",
    unlockWalletTitle = "Open Emergency Wallet",
    enterPinSubtitle = "Enter your 4-digit PIN",
    forgotPinQuestion = "You forget PIN?",
    createPinTitle = "Create Wallet PIN",

    offlineBannerNetworkLost = "Network no dey • Offline mode de work",
    offlineBannerManual = "Offline mode dey ON • De use phone cache",
    goOnlineLabel = "Go Online",
    manualOfflineTitle = "Offline Compatibility Mode",
    manualOfflineSubtitle = "Use saved hospitals, map tiles, and waka/sleep tracking without using data.",
    offlinePackTitle = "Download Offline Map Pack",
    offlinePackDownloading = "De download map tiles...",
    syncNowLabel = "Sync Pending Data",
    syncingOfflineUpdatesLabel = "De sync offline updates...",
    offlineAiTitle = "Offline Mode • Cloud AI Need Network",
    offlineAiBody = "Your old chats still dey here. Check the Offline First-Aid Guide below or call 112 for emergency.",
    offlineFirstAidTitle = "Offline First-Aid & Emergency Guide",
    offlineOpenDirectory = "Check Saved Hospitals"
)

private fun yorubaStrings() = AppStrings(
    language = AppLanguage.YORUBA,
    tabHome = "Ilé",
    tabExplore = "Ṣàwárí",
    tabAi = "AI",
    tabActivities = "Ìṣeré",
    tabYou = "Ìwọ",
    searchFacilitiesPlaceholder = "Wá ilé-ìwòsàn tàbí ilé-òògùn...",
    searchAiPlaceholder = "Bi IsabiCare AI léèrè...",
    searchModeFacilities = "Wá Ilé-Ìwòsàn",
    searchModeAi = "Bi IsabiCare AI",
    emergencyLabel = "Pàjáwìrì",

    offlineMapLabel = "Máàpù Offline",
    enableGpsPrompt = "Tan GPS fún ilé-ìwòsàn nítòsí",
    allowLabel = "Gbà láyè",
    routeActiveLabel = "Ọ̀nà Ń Ṣiṣẹ́",
    navigateLabel = "Bẹ̀rẹ̀ Ìrìn",
    clearLabel = "Pa rẹ́",
    kmAwaySuffix = "km síbí",

    welcomeBack = "Kú Àbọ̀",
    signInDashboardSubtitle = "Wọlé láti tẹ̀síwájú sí ojú-iṣẹ́ rẹ.",
    signInFeatureSummary = "Ṣí Àpò Owó Pàjáwìrì NGN & Solana, ìwé ìlera rẹ, olùbásọ̀rọ̀ pàjáwìrì, àti ìfipamọ́.",
    signInWithGoogle = "Wọlé pẹ̀lú Google",
    signingIn = "Ń wọlé...",
    byContinuingAgree = "Nípa títẹ̀síwájú, o gbà pẹ̀lú",
    termsOfUse = "Àwọn Òfin Lílò",
    andWord = "àti",
    privacyPolicy = "Ìlànà Àṣírí",
    signedInAs = "O wọlé gẹ́gẹ́ bí",
    logOut = "Jáde",

    emergencyWalletTitle = "Àpò Owó Pàjáwìrì",
    emergencyWalletSubtitle = "Ṣàkóso owó ìlera pàjáwìrì rẹ.",
    accountInfoTitle = "Àlàyé Àkáùntì",
    accountInfoSubtitle = "Ṣàtúnṣe àlàyé ara rẹ.",
    emergencySetupTitle = "Ètò Pàjáwìrì",
    emergencySetupSubtitle = "Ṣàkóso olùbásọ̀rọ̀ àti ibùdó.",
    manageSubscriptionTitle = "Ṣàkóso Ìforúkọsílẹ̀",
    manageSubscriptionSubtitle = "Wo tàbí gbé ètò rẹ sókè.",
    contributeTitle = "Ṣe Ìrànwọ́",
    contributeSubtitle = "Ṣètọrẹ, ròyìn àṣìṣe, fi ilé-ìwòsàn kún un.",
    appSettingsTitle = "Àwọn Ètò Àpù",
    appSettingsSubtitle = "Ṣàtúnṣe ìfitónilétí àti èdè.",
    profileWelcomeSubtitle = "Ṣàkóso àkọsílẹ̀ ìlera, àpò owó pàjáwìrì, àti ètò rẹ.",
    sosReadyLabel = "SOS Ti Ṣetán",
    setupSosLabel = "Ṣètò SOS",
    medicalIdLabel = "Káàdì Ìlera",

    settingsHeaderSubtitle = "Ṣàkóso àwọn àṣàyàn àpù rẹ àti ìfitónilétí.",
    notificationsHeading = "Àwọn Ìfitónilétí",
    receiveNotificationsTitle = "Gba Ìfitónilétí Ìlera & SOS",
    receiveNotificationsSubtitle = "Gbà wá láyè láti fi ìrántí pàtàkì àti ìkìlọ̀ SOS ránṣẹ́.",
    offlineCacheTitle = "Ìfipamọ́ Ilé-Ìwòsàn Láìsí Íńtánẹ́ẹ̀tì",
    offlineCacheSubtitle = "Jẹ́ kí máàpù ilé-ìwòsàn Nàìjíríà ṣeé wá láìsí íńtánẹ́ẹ̀tì.",
    biometricUnlockTitle = "Ìṣí Àpò Owó pẹ̀lú Ìka/Ojú",
    biometricUnlockSubtitle = "Lo ìka tàbí ojú láti ṣí àpò owó pẹ̀lú PIN rẹ.",
    appearanceHeading = "Ìrísí",
    themeLabel = "Àwọ̀ Àpù",
    themeSystem = "Ètò Ẹ̀rọ",
    themeLight = "Ìmọ́lẹ̀ (Light)",
    themeDark = "Òkùnkùn (Dark)",
    themeHelper = "Yan bí IsabiCare ṣe máa hàn lórí ẹ̀rọ rẹ.",
    languageHeading = "Èdè",
    appLanguageLabel = "Èdè Àpù",
    languageHelper = "Ó ń túmọ̀ gbogbo ọ̀rọ̀ àpù lórí ẹ̀rọ rẹ láìlo AI tàbí íńtánẹ́ẹ̀tì.",
    dataCacheHeading = "Dátà & Ìfipamọ́",
    dataCacheDescription = "Pa ìtàn ìfọ̀rọ̀wérọ̀ AI, àwọn àkọsílẹ̀ orí ẹ̀rọ rẹ́ kí o sì jáde.",
    clearLocalCache = "Pa Ìfipamọ́ Rẹ́",
    legalComplianceHeading = "Òfin & Ìlànà",
    termsSubtitle = "Àwọn òfin àti ààlà iṣẹ́",
    privacySubtitle = "Bí a ṣe ń dáàbò bo dátà ìlera rẹ",
    disclaimerTitle = "Ìkìlọ̀ Ààlà",
    disclaimerSubtitle = "Ààlà ìmọ̀ràn ìlera àti pàjáwìrì",
    cookiesTitle = "Ìlànà Cookies",
    cookiesSubtitle = "Ìfipamọ́ orí ẹ̀rọ àti àṣàyàn",
    offlineModeActiveStatus = "Ipo Offline Ń Ṣiṣẹ́",
    connectedSyncReadyStatus = "Ó Sopọ̀ • Ìfipamọ́ Ṣetán",

    personalDetailsTitle = "Àlàyé Ara Rẹ",
    personalDetailsSubtitle = "A ń lò ó láti dá ọ mọ̀ nígbà pàjáwìrì",
    fullNameLabel = "Orúkọ Kíkún",
    phoneNumberLabel = "Nọ́mbà Fóònù",
    dobLabel = "Ọjọ́ Ìbí",
    genderLabel = "Akọ tàbí Abo",
    medicalIdTitle = "Ìdánimọ̀ Ìlera",
    medicalIdSubtitle = "Àlàyé pàtàkì fún àwọn olùgbàlà",
    quickSelectBloodType = "Yan Irú Ẹ̀jẹ̀ Kíákíá",
    bloodTypeLabel = "Irú Ẹ̀jẹ̀ (f.a. O+)",
    allergiesLabel = "Àwọn Ohun Tó Ń Fa Àìlera",
    conditionsLabel = "Àìsàn Tí Ó Wà",
    saveAccountInfo = "Fipamọ́ Àlàyé",
    savingChanges = "Ń fipamọ́...",
    walletPinSecurityTitle = "Ààbò PIN Àpò Owó",
    changePin = "Yí PIN Padà",
    createPin = "Ṣẹ̀dá PIN",
    forgotPin = "Mo Gbàgbé PIN",

    exploreHeadline = "Ṣàwárí Àwọn Ibùdó\nÌlera & Àlàáfíà",
    exploreSubheadline = "Wá ilé-ìwòsàn, ilé-òògùn, ilé-àyẹ̀wò, ilé-ìwòsàn eyín àti ojú, àti bẹ́ẹ̀ bẹ́ẹ̀ lọ.",
    filterFacilities = "Ṣe Àṣàyàn Ilé-Ìwòsàn",
    exploreSearchLabel = "Wá pẹ̀lú orúkọ, àdírẹ́sì, tàbí irú",
    exploreSearchPlaceholder = "f.a., Hospital, Pharmacy, tàbí Ikeja",
    filterByType = "Yan irú rẹ̀",
    allTypes = "Gbogbo Irú",
    facilitiesNearMe = "Àwọn Ibùdó Nítòsí Mi",
    clearAllFilters = "Pa Àṣàyàn Rẹ́",
    addMissingFacilityCta = "Ṣé ilé-ìwòsàn kan kù? Fi kún àkójọpọ̀",
    facilitySingular = "ibùdó",
    facilityPlural = "àwọn ibùdó",
    foundSuffix = "rí",
    sortedByDistance = "Tò nípa ìjìnnà",
    noMatchingFacilitiesTitle = "Kò sí ibùdó tó bá a mu",
    noMatchingFacilitiesBody = "Ṣàtúnṣe ọ̀rọ̀ ìwádìí tàbí pa àṣàyàn rẹ́ láti rí àwọn mìíràn.",
    detailsLabel = "Àlàyé",
    directionsLabel = "Ọ̀nà",
    callLabel = "Pè",
    shareLabel = "Pín",
    servicesOfferedLabel = "Àwọn Iṣẹ́ Ìtọ́jú:",
    closeLabel = "Tì í",
    cancelLabel = "Fagilé",
    addFacilityTitle = "Fi Ilé-Ìwòsàn Kún Un",
    addFacilitySubtitle = "Ran àkójọ ilé-ìwòsàn Nàìjíríà lọ́wọ́ láti péye.",
    submitFacilityLabel = "Fi Ilé-Ìwòsàn Ránṣẹ́",

    emergencyTitle = "Ìrànwọ́ Pàjáwìrì",
    emergencySubtitle = "Fún pàjáwìrì kíákíá, yan irú ìṣẹ̀lẹ̀ láti rí ilé-ìwòsàn nítòsí.",
    call112Directly = "Pe 112 Tààrà",
    acquiringLocation = "Ń wá ibùdó rẹ...",
    callFacilityLabel = "Pe Ilé-Ìwòsàn",
    browseNearbyExplore = "Wo Àwọn Tó Wà Nítòsí",

    aiAssistantTitle = "IsabiCare AI",
    newChat = "Ìfọ̀rọ̀wérọ̀ Tuntun",
    aiInputPlaceholder = "Bi IsabiCare AI ohunkóhun...",
    aiGreetingSubtitle = "Báwo ni mo ṣe lè ràn ọ́ lọ́wọ́ lónìí?",
    quickSuggestionsLabel = "Àwọn àbá kíákíá",
    thinkingLabel = "Ń ronú...",
    call112Label = "Pe 112",
    startNewChatTitle = "Bẹ̀rẹ̀ Ìfọ̀rọ̀wérọ̀ Tuntun?",
    startNewChatBody = "Èyí yóò pa ìtàn ìfọ̀rọ̀wérọ̀ AI lórí ẹ̀rọ yìí rẹ́.",
    clearChatLabel = "Pa Ìfọ̀rọ̀wérọ̀ Rẹ́",

    activitiesTitle = "Ìṣeré & Oorun",
    runningLabel = "Eré",
    walkingLabel = "Ìrìn",
    cyclingLabel = "Kẹ̀kẹ́",
    sleepingLabel = "Oorun",
    inProgressSuffix = "Ń Lọ Lọ́wọ́",
    stopLabel = "Dúró",
    aiCoachTitle = "Olùkọ́ni Eré AI",
    tipPrefix = "Ìmọ̀ràn",
    resetActivitiesTitle = "Pa Gbogbo Dátà Ìṣeré Rẹ́?",
    resetActivitiesBody = "Èyí yóò pa gbogbo àkọsílẹ̀ eré, ìrìn, kẹ̀kẹ́, àti oorun rẹ́.",
    resetLabel = "Pa Rẹ́",
    activityHistoryTitle = "Ìtàn Ìṣeré",
    walkAndCycleLabel = "Ìrìn & Kẹ̀kẹ́",
    sleepLabel = "Oorun",
    noActivityYetTitle = "Kò sí ìṣeré kankan tí a tíì kọ",
    noActivityYetBody = "Bẹ̀rẹ̀ eré, ìrìn, kẹ̀kẹ́, tàbí oorun láti rí àtẹ ọjọ́ méje.",
    startAnActivityLabel = "Bẹ̀rẹ̀ Ìṣeré Kan",
    aiCoachSubtitle = "Ìtọ́sọ́nà ọ̀sẹ̀ lórí eré ìdárayá àti oorun láti inú àkọsílẹ̀ ọjọ́ méje rẹ.",
    generateWeeklyAnalysisLabel = "Ṣẹ̀dá Ìmọ̀ràn Ọ̀sẹ̀",
    refreshAnalysisLabel = "Sọ Ìmọ̀ràn Dọ̀tun",
    analyzingActivityLabel = "Ń ṣàyẹ̀wò ìṣeré ọjọ́ méje rẹ...",
    noAnalysisYetTitle = "Olùkọ́ni Ti Ṣetán",
    noAnalysisYetBody = "Ṣàkọsílẹ̀ eré, ìrìn, kẹ̀kẹ́, tàbí oorun, lẹ́yìn náà tẹ ìsàlẹ̀ fún ìmọ̀ràn.",
    weeklySnapshotLabel = "Àkótán Ọjọ́ Méje",
    viewFullHistoryLabel = "Wo Àtẹ Ọjọ́ Méje",
    askAiCoachFollowupLabel = "Bi AI Fún Ètò Eré",
    coachSummaryHeading = "Àkótán Ọ̀sẹ̀",
    openAiCoachLabel = "Ṣí Olùkọ́ni Eré AI",
    aiCoachBannerSubtitle = "Tẹ̀ ẹ́ fún ìmọ̀ràn lórí eré ìdárayá àti oorun rẹ",

    cryptoWalletTab = "Àpò Crypto",
    ngnWalletTab = "Àpò NGN",
    currentNgnBalance = "Ìdókòwò NGN Lọ́wọ́lọ́wọ́",
    ngnSpendableSubtitle = "Owó tí o lè ná lọ́wọ́lọ́wọ́",
    cryptoBalanceLabel = "SOL / USDC (Solana)",
    liveOnChainSubtitle = "Ìdókòwò gidi · ó ń sọdọ̀tun fúnra rẹ̀",
    depositLabel = "Fi Owó Sí",
    sendLabel = "Fi Owó Ránṣẹ́",
    transactionHistoryTitle = "Ìtàn Ìṣòwò",
    ngnTransactionHistoryTitle = "Ìtàn Ìṣòwò NGN",
    moneyInLabel = "Owó Wọlé",
    moneyOutLabel = "Owó Jáde",
    walletOfflineNotice = "Ipo Offline • O ń wo àkọsílẹ̀ àpò owó. Sopọ̀ sí íńtánẹ́ẹ̀tì láti fi owó ránṣẹ́.",
    unlockWalletTitle = "Ṣí Àpò Owó Pàjáwìrì",
    enterPinSubtitle = "Tẹ PIN oní-nọ́mbà 4 rẹ",
    forgotPinQuestion = "Ṣé o gbàgbé PIN?",
    createPinTitle = "Ṣẹ̀dá PIN Àpò Owó",

    offlineBannerNetworkLost = "Kò sí íńtánẹ́ẹ̀tì • Ipo àìlórí-ẹ̀rọ ń ṣiṣẹ́",
    offlineBannerManual = "Ipo Offline wà ní títàn • Ó ń lo ìfipamọ́",
    goOnlineLabel = "Lọ sí Orí Íńtánẹ́ẹ̀tì",
    manualOfflineTitle = "Ipo Ìbámu Láìsí Íńtánẹ́ẹ̀tì",
    manualOfflineSubtitle = "Lo àwọn ilé-ìwòsàn tí a fipamọ́, máàpù, àti ìṣeré láìlo dátà.",
    offlinePackTitle = "Ṣe Ìgbasílẹ̀ Máàpù Offline",
    offlinePackDownloading = "Ń gba máàpù sílẹ̀...",
    syncNowLabel = "Ṣe Àmúṣiṣẹ́pọ̀ Dátà",
    syncingOfflineUpdatesLabel = "Ń ṣàfikún dátà offline...",
    offlineAiTitle = "Ipo Offline • AI Orí Íńtánẹ́ẹ̀tì Kò Sí",
    offlineAiBody = "Ìtàn ìfọ̀rọ̀wérọ̀ rẹ wà níbẹ̀. Lo Ìtọ́sọ́nà Ìrànwọ́ Àkọ́kọ́ tàbí pe 112 fún pàjáwìrì.",
    offlineFirstAidTitle = "Ìtọ́sọ́nà Ìrànwọ́ Àkọ́kọ́ & Pàjáwìrì",
    offlineOpenDirectory = "Wo Àwọn Ilé-Ìwòsàn Offline"
)

private fun igboStrings() = AppStrings(
    language = AppLanguage.IGBO,
    tabHome = "Ụlọ",
    tabExplore = "Chọpụta",
    tabAi = "AI",
    tabActivities = "Mmegharị",
    tabYou = "Gị",
    searchFacilitiesPlaceholder = "Chọọ ụlọọgwụ ma ọ bụ kemist...",
    searchAiPlaceholder = "Jụọ IsabiCare AI...",
    searchModeFacilities = "Chọọ Ụlọọgwụ",
    searchModeAi = "Jụọ IsabiCare AI",
    emergencyLabel = "Mberede",

    offlineMapLabel = "Map Offline",
    enableGpsPrompt = "Gbanye GPS maka nlekọta dị nso",
    allowLabel = "Kwe",
    routeActiveLabel = "Ụzọ Na-arụ Ọrụ",
    navigateLabel = "Gaa Ugbu A",
    clearLabel = "Kpochapụ",
    kmAwaySuffix = "km site ebe a",

    welcomeBack = "Nnọọ",
    signInDashboardSubtitle = "Banye ka ị gaa n'ihu na dashboard gị.",
    signInFeatureSummary = "Mepee Obere Akpa Mberede NGN & Solana nwere PIN, profaịlụ ahụike gị, na kọntaktị mberede.",
    signInWithGoogle = "Banye na Google",
    signingIn = "Na-abanye...",
    byContinuingAgree = "Site n'ịga n'ihu, ị kwenyere na",
    termsOfUse = "Usoro Ojiji",
    andWord = "na",
    privacyPolicy = "Iwu Nzuzo",
    signedInAs = "Banyere dị ka",
    logOut = "Pụọ",

    emergencyWalletTitle = "Obere Akpa Mberede",
    emergencyWalletSubtitle = "Jikwaa ego ahụike mberede gị.",
    accountInfoTitle = "Ozi Akaụntụ",
    accountInfoSubtitle = "Dezie nkọwa gị.",
    emergencySetupTitle = "Ntọala Mberede",
    emergencySetupSubtitle = "Jikwaa kọntaktị na ebe ị nọ.",
    manageSubscriptionTitle = "Jikwaa Ndebanye Aha",
    manageSubscriptionSubtitle = "Lelee ma ọ bụ bulie atụmatụ gị.",
    contributeTitle = "Nye Aka",
    contributeSubtitle = "Nye onyinye, kọọ mperi, tinye ụlọọgwụ.",
    appSettingsTitle = "Ntọala Ngwa",
    appSettingsSubtitle = "Dozie ọkwa na mmasị gị.",
    profileWelcomeSubtitle = "Jikwaa profaịlụ ahụike, akpa ego mberede, na ntọala gị.",
    sosReadyLabel = "SOS Dị Njikere",
    setupSosLabel = "Hazie SOS",
    medicalIdLabel = "NJ Ahụike",

    settingsHeaderSubtitle = "Jikwaa mmasị ngwa gị na ntọala ọkwa.",
    notificationsHeading = "Ọkwa",
    receiveNotificationsTitle = "Nata Ọkwa Ahụike & SOS",
    receiveNotificationsSubtitle = "Kwe ka anyị zipụrụ gị mmelite dị mkpa na ọkwa SOS.",
    offlineCacheTitle = "Nchekwa Ụlọọgwụ Na-enweghị Ịntanetị",
    offlineCacheSubtitle = "Mee ka map ahụike Naịjirịa nwee ike ịchọ na-enweghị ịntanetị.",
    biometricUnlockTitle = "Mkpịsị Aka / Ihu Maka Akpa Ego",
    biometricUnlockSubtitle = "Jiri mkpịsị aka ma ọ bụ ihu mepee akpa ego gị yana PIN.",
    appearanceHeading = "Ọdịdị",
    themeLabel = "Ụdị Agba",
    themeSystem = "Sistemụ",
    themeLight = "Ìhè (Light)",
    themeDark = "Ọchịchịrị (Dark)",
    themeHelper = "Họrọ ka IsabiCare ga-adị na ngwaọrụ gị.",
    languageHeading = "Asụsụ",
    appLanguageLabel = "Asụsụ Ngwa",
    languageHelper = "Ọ na-asụgharị okwu ngwa niile na ngwaọrụ gị n'enweghị AI ma ọ bụ ịntanetị.",
    dataCacheHeading = "Data & Nchekwa",
    dataCacheDescription = "Kpochapụ akụkọ nkata AI, nchekwa ngwaọrụ, ma pụọ na ngwaọrụ a.",
    clearLocalCache = "Kpochapụ Nchekwa",
    legalComplianceHeading = "Iwu & Nkwenye",
    termsSubtitle = "Usoro, iwu, na oke ọrụ",
    privacySubtitle = "Otu esi echebe data ahụike na akaụntụ gị",
    disclaimerTitle = "Nkwupụta",
    disclaimerSubtitle = "Oke ndụmọdụ ahụike na mberede",
    cookiesTitle = "Iwu Cookies",
    cookiesSubtitle = "Nchekwa ngwaọrụ na nhọrọ nnọkọ",
    offlineModeActiveStatus = "Ọnọdụ Offline Na-arụ Ọrụ",
    connectedSyncReadyStatus = "Ejikọrọ • Nchekwa Igwe Ojii Dị Njikere",

    personalDetailsTitle = "Nkọwa Gị",
    personalDetailsSubtitle = "A na-eji amata gị na kaadị mberede",
    fullNameLabel = "Aha Zuru Ezu",
    phoneNumberLabel = "Nọmba Ekwentị",
    dobLabel = "Ụbọchị Ọmụmụ",
    genderLabel = "Okike",
    medicalIdTitle = "NJ Ahụike & Profaịlụ",
    medicalIdSubtitle = "Nkọwa dị mkpa maka ndị enyemaka mbụ",
    quickSelectBloodType = "Họrọ Ụdị Ọbara",
    bloodTypeLabel = "Ụdị Ọbara (dịka O+)",
    allergiesLabel = "Ihe Na-akpata Nfụkasị",
    conditionsLabel = "Ọnọdụ Ahụike",
    saveAccountInfo = "Chekwaa Ozi",
    savingChanges = "Na-echekwa...",
    walletPinSecurityTitle = "Nchekwa PIN Akpa Ego",
    changePin = "Gbanwee PIN",
    createPin = "Mepụta PIN",
    forgotPin = "Chefuru PIN",

    exploreHeadline = "Chọpụta Nhọrọ Ahụike\nna Ọdịmma Gị",
    exploreSubheadline = "Chọta ụlọọgwụ, ụlọ ọgwụ nta, kemist, ebe nyocha, na ndị ọzọ. Jiri nzacha dị n'okpuru.",
    filterFacilities = "Nzacha Ụlọọgwụ",
    exploreSearchLabel = "Chọọ site n'aha, adreesị, ma ọ bụ ụdị",
    exploreSearchPlaceholder = "dịka, Hospital, Pharmacy, ma ọ bụ Ikeja",
    filterByType = "Họrọ ụdị",
    allTypes = "Ụdị Niile",
    facilitiesNearMe = "Ebe Dị M Nso",
    clearAllFilters = "Hichapụ Nzacha",
    addMissingFacilityCta = "Ụlọọgwụ adịghị ebe a? Tinye ya",
    facilitySingular = "ebe",
    facilityPlural = "ebe",
    foundSuffix = "hụrụ",
    sortedByDistance = "Haziri site n'ebe dị nso",
    noMatchingFacilitiesTitle = "Ọ dịghị ụlọọgwụ dabara",
    noMatchingFacilitiesBody = "Gbanwee okwu ọchụchọ gị ma ọ bụ wepụ nzacha ka ị hụ ndị ọzọ.",
    detailsLabel = "Nkọwa",
    directionsLabel = "Ntụziaka",
    callLabel = "Kpọọ",
    shareLabel = "Kekọrịta",
    servicesOfferedLabel = "Ọrụ Ha Na-enye:",
    closeLabel = "Mechie",
    cancelLabel = "Kagbuo",
    addFacilityTitle = "Tinye Ụlọọgwụ",
    addFacilitySubtitle = "Nyere aka mee ka ndekọ ahụike Naịjirịa zuo oke.",
    submitFacilityLabel = "Ziga Ụlọọgwụ",

    emergencyTitle = "Enyemaka Mberede",
    emergencySubtitle = "Maka ọnọdụ mberede, họrọ ihe mere iji chọta ụlọọgwụ dị nso.",
    call112Directly = "Kpọọ 112 Ozugbo",
    acquiringLocation = "Na-achọ ebe ị nọ...",
    callFacilityLabel = "Kpọọ Ụlọọgwụ",
    browseNearbyExplore = "Lelee Ndị Dị Nso",

    aiAssistantTitle = "IsabiCare AI",
    newChat = "Nkata Ọhụrụ",
    aiInputPlaceholder = "Jụọ IsabiCare AI ihe ọ bụla...",
    aiGreetingSubtitle = "Kedu ka m ga-esi nyere gị aka taa?",
    quickSuggestionsLabel = "Ntụnye ngwa ngwa",
    thinkingLabel = "Na-eche...",
    call112Label = "Kpọọ 112",
    startNewChatTitle = "Malite Nkata Ọhụrụ?",
    startNewChatBody = "Nke a ga-ehichapụ akụkọ nkata AI ugbu a na ngwaọrụ a.",
    clearChatLabel = "Hichapụ Nkata",

    activitiesTitle = "Mmegharị",
    runningLabel = "Ọsọ",
    walkingLabel = "Ije",
    cyclingLabel = "Ịnya Ígwè",
    sleepingLabel = "Ụra",
    inProgressSuffix = "Na-aga n'ihu",
    stopLabel = "Kwụsị",
    aiCoachTitle = "Onye Nduzi Mmegharị AI",
    tipPrefix = "Ndụmọdụ",
    resetActivitiesTitle = "Hichapụ Data Mmegharị Niile?",
    resetActivitiesBody = "Nke a na-ehichapụ ndekọ ọsọ, ije, ígwè, na ụra gị niile.",
    resetLabel = "Hichapụ",
    activityHistoryTitle = "Akụkọ Mmegharị",
    walkAndCycleLabel = "Ije & Ígwè",
    sleepLabel = "Ụra",
    noActivityYetTitle = "Ọ dịghị mmegharị edere",
    noActivityYetBody = "Malite ọsọ, ije, ígwè, ma ọ bụ ụra iji hụ chaatị ụbọchị 7.",
    startAnActivityLabel = "Malite Mmegharị",
    aiCoachSubtitle = "Ndụmọdụ ahụike na ụra dabere na ndekọ ụbọchị 7 gị.",
    generateWeeklyAnalysisLabel = "Nweta Nyocha Izu",
    refreshAnalysisLabel = "Megharịa Nyocha",
    analyzingActivityLabel = "Na-enyocha mmegharị ụbọchị 7 gị...",
    noAnalysisYetTitle = "Onye Nduzi Dị Njikere",
    noAnalysisYetBody = "Dekọọ ọsọ, ije, ígwè, ma ọ bụ ụra, wee pịa n'okpuru maka ndụmọdụ.",
    weeklySnapshotLabel = "Nchịkọta Ụbọchị 7",
    viewFullHistoryLabel = "Lee Chaatị Ụbọchị 7",
    askAiCoachFollowupLabel = "Jụọ AI Maka Atụmatụ",
    coachSummaryHeading = "Nchịkọta Izu",
    openAiCoachLabel = "Mepee Onye Nduzi AI",
    aiCoachBannerSubtitle = "Pịa ebe a maka ndụmọdụ mmega ahụ na ụra",

    cryptoWalletTab = "Akpa Crypto",
    ngnWalletTab = "Akpa NGN",
    currentNgnBalance = "Ego NGN Dị Ugbu A",
    ngnSpendableSubtitle = "Ego ị nwere ike imefu ugbu a",
    cryptoBalanceLabel = "SOL / USDC (Solana)",
    liveOnChainSubtitle = "Ego dị n'ụdọ · na-emelite onwe ya",
    depositLabel = "Tinye Ego",
    sendLabel = "Ziga",
    transactionHistoryTitle = "Akụkọ Azụmahịa",
    ngnTransactionHistoryTitle = "Akụkọ Azụmahịa NGN",
    moneyInLabel = "Ego Batara",
    moneyOutLabel = "Ego Pụtara",
    walletOfflineNotice = "Ọnọdụ Offline • Na-ele akpa ego echekwara. Jikọọ na ịntanetị iji ziga ego.",
    unlockWalletTitle = "Mepee Obere Akpa Mberede",
    enterPinSubtitle = "Tinye PIN nọmba 4 gị",
    forgotPinQuestion = "Chefuru PIN?",
    createPinTitle = "Mepụta PIN Akpa Ego",

    offlineBannerNetworkLost = "Enweghị ịntanetị • Ọnọdụ Offline na-arụ ọrụ",
    offlineBannerManual = "Ọnọdụ Offline dị njikere • Na-eji nchekwa ngwaọrụ",
    goOnlineLabel = "Gaa n'Ịntanetị",
    manualOfflineTitle = "Ọnọdụ Nkwado Offline",
    manualOfflineSubtitle = "Jiri ụlọọgwụ echekwara, map, na nsoro mmegharị na-enweghị data.",
    offlinePackTitle = "Budata Map Offline",
    offlinePackDownloading = "Na-ebudata map...",
    syncNowLabel = "Mekọrịta Data",
    syncingOfflineUpdatesLabel = "Na-emekọrịta data offline...",
    offlineAiTitle = "Ọnọdụ Offline • Cloud AI Achọrọ Ịntanetị",
    offlineAiBody = "Akụkọ nkata gị ka dị. Jiri Ntuziaka Enyemaka Mbụ Offline ma ọ bụ kpọọ 112 maka mberede.",
    offlineFirstAidTitle = "Ntuziaka Enyemaka Mbụ & Mberede Offline",
    offlineOpenDirectory = "Lelee Ụlọọgwụ Echekwara"
)

private fun hausaStrings() = AppStrings(
    language = AppLanguage.HAUSA,
    tabHome = "Gida",
    tabExplore = "Bincika",
    tabAi = "AI",
    tabActivities = "Motsa Jiki",
    tabYou = "Kai",
    searchFacilitiesPlaceholder = "Nemo asibiti ko kantin magani...",
    searchAiPlaceholder = "Tambayi IsabiCare AI...",
    searchModeFacilities = "Nemo Asibiti",
    searchModeAi = "Tambayi IsabiCare AI",
    emergencyLabel = "Gaggawa",

    offlineMapLabel = "Taswirar Offline",
    enableGpsPrompt = "Kunna GPS don asibiti kusa da kai",
    allowLabel = "Amince",
    routeActiveLabel = "Hanya Tana Aiki",
    navigateLabel = "Tafi Yanzu",
    clearLabel = "Share",
    kmAwaySuffix = "km daga nan",

    welcomeBack = "Barka da Dawowa",
    signInDashboardSubtitle = "Shiga don ci gaba zuwa shafinka.",
    signInFeatureSummary = "Buɗe Jakar Kuɗin Gaggawa ta NGN & Solana mai PIN, bayanan lafiyarka, da lambobin gaggawa.",
    signInWithGoogle = "Shiga da Google",
    signingIn = "Ana shiga...",
    byContinuingAgree = "Ta ci gaba, kun amince da",
    termsOfUse = "Sharuddan Amfani",
    andWord = "da",
    privacyPolicy = "Manufar Sirri",
    signedInAs = "An shiga a matsayin",
    logOut = "Fita",

    emergencyWalletTitle = "Jakar Kuɗin Gaggawa",
    emergencyWalletSubtitle = "Sarrafa kuɗin lafiyarka na gaggawa.",
    accountInfoTitle = "Bayanin Asusu",
    accountInfoSubtitle = "Gyara bayananka na sirri.",
    emergencySetupTitle = "Saitin Gaggawa",
    emergencySetupSubtitle = "Sarrafa lambobin tuntuɓa da wuri.",
    manageSubscriptionTitle = "Sarrafa Biyan Kuɗi",
    manageSubscriptionSubtitle = "Duba ko haɓaka tsarinka.",
    contributeTitle = "Ba da Gudummawa",
    contributeSubtitle = "Ba da tallafi, rahoton matsala, ƙara asibiti.",
    appSettingsTitle = "Saitunan Manhaja",
    appSettingsSubtitle = "Daidaita sanarwa da zaɓuɓɓuka.",
    profileWelcomeSubtitle = "Sarrafa bayanan lafiyarka, jakar gaggawa, da saituna.",
    sosReadyLabel = "SOS A Shirye",
    setupSosLabel = "Saita SOS",
    medicalIdLabel = "Katin Lafiya",

    settingsHeaderSubtitle = "Sarrafa zaɓuɓɓukan manhaja da saitunan sanarwa.",
    notificationsHeading = "Sanarwa",
    receiveNotificationsTitle = "Karɓi Sanarwar Lafiya & SOS",
    receiveNotificationsSubtitle = "Ba mu damar aiko maka da muhimman sanarwa da faɗakarwar SOS.",
    offlineCacheTitle = "Ajiyar Asibitoci Ba Tare da Yanar Gizo Ba",
    offlineCacheSubtitle = "Ajiye taswirar lafiya ta Najeriya don bincike ba tare da intanet ba.",
    biometricUnlockTitle = "Buɗe Jaka da Yatsa / Fuska",
    biometricUnlockSubtitle = "Yi amfani da yatsa ko fuska tare da PIN ɗin jakarka.",
    appearanceHeading = "Kamanni",
    themeLabel = "Jigo (Theme)",
    themeSystem = "Na'ura",
    themeLight = "Haske (Light)",
    themeDark = "Duhu (Dark)",
    themeHelper = "Zaɓi yadda IsabiCare zai bayyana a na'urarka.",
    languageHeading = "Harshe",
    appLanguageLabel = "Harshen Manhaja",
    languageHelper = "Yana fassara kalmomin manhaja kai tsaye a na'urarka ba tare da AI ko intanet ba.",
    dataCacheHeading = "Bayanan Ajiya",
    dataCacheDescription = "Share tarihin tattaunawar AI, ajiyar na'ura, sannan ka fita daga wannan na'urar.",
    clearLocalCache = "Share Ajiyar Na'ura",
    legalComplianceHeading = "Doka & Biyayya",
    termsSubtitle = "Sharudda, dokoki, da iyakokin sabis",
    privacySubtitle = "Yadda ake kare bayanan lafiya da asusu",
    disclaimerTitle = "Sanarwar Iyaka",
    disclaimerSubtitle = "Iyakokin shawarar lafiya da gaggawa",
    cookiesTitle = "Manufar Cookies",
    cookiesSubtitle = "Ajiyar na'ura da zaɓuɓɓukan shiga",
    offlineModeActiveStatus = "Yanayin Offline Yana Aiki",
    connectedSyncReadyStatus = "An Haɗa • Daidaita Girgije A Shirye",

    personalDetailsTitle = "Bayanin Kai",
    personalDetailsSubtitle = "Ana amfani da shi don gane ka yayin gaggawa",
    fullNameLabel = "Cikakken Suna",
    phoneNumberLabel = "Lambar Waya",
    dobLabel = "Ranar Haihuwa",
    genderLabel = "Jinsi",
    medicalIdTitle = "Katin Lafiya",
    medicalIdSubtitle = "Muhimman bayanai ga masu agajin gaggawa",
    quickSelectBloodType = "Zaɓi Nau'in Jini",
    bloodTypeLabel = "Nau'in Jini (misali O+)",
    allergiesLabel = "Abubuwan da Ke Kawo Rashin Lafiya",
    conditionsLabel = "Yanayin Lafiya",
    saveAccountInfo = "Ajiye Bayanai",
    savingChanges = "Ana ajiyewa...",
    walletPinSecurityTitle = "Tsaron PIN na Jaka",
    changePin = "Canza PIN",
    createPin = "Ƙirƙiri PIN",
    forgotPin = "Na Manta PIN",

    exploreHeadline = "Binciko Zaɓuɓɓukan\nLafiya da Jin Daɗi",
    exploreSubheadline = "Nemo asibitoci, dakunan shan magani, kantunan magani, dakunan gwaji, da sauransu.",
    filterFacilities = "Tace Asibitoci",
    exploreSearchLabel = "Nemo ta suna, adireshi, ko nau'i",
    exploreSearchPlaceholder = "misali, Hospital, Pharmacy, ko Ikeja",
    filterByType = "Zaɓi nau'i",
    allTypes = "Duk Nau'o'i",
    facilitiesNearMe = "Wurare Kusa da Ni",
    clearAllFilters = "Share Tacewa",
    addMissingFacilityCta = "Babu asibiti a jerin? Ƙara shi nan",
    facilitySingular = "wuri",
    facilityPlural = "wurare",
    foundSuffix = "an samu",
    sortedByDistance = "An jera ta kusanci",
    noMatchingFacilitiesTitle = "Ba a sami wani wuri ba",
    noMatchingFacilitiesBody = "Gyara kalmar bincike ko share tacewa don ganin ƙarin sakamako.",
    detailsLabel = "Cikakken Bayani",
    directionsLabel = "Kwatance",
    callLabel = "Kira",
    shareLabel = "Raba",
    servicesOfferedLabel = "Ayyukan da Ake Bayarwa:",
    closeLabel = "Rufe",
    cancelLabel = "Soke",
    addFacilityTitle = "Ƙara Asibiti",
    addFacilitySubtitle = "Taimaka wajen sabunta taswirar lafiyar Najeriya.",
    submitFacilityLabel = "Aika Asibiti",

    emergencyTitle = "Taimakon Gaggawa",
    emergencySubtitle = "Don yanayin gaggawa, zaɓi matsalar don nemo asibiti mafi kusa.",
    call112Directly = "Kira 112 Kai Tsaye",
    acquiringLocation = "Ana neman wurinka...",
    callFacilityLabel = "Kira Asibiti",
    browseNearbyExplore = "Duba Waɗanda Ke Kusa",

    aiAssistantTitle = "IsabiCare AI",
    newChat = "Sabuwar Tattaunawa",
    aiInputPlaceholder = "Tambayi IsabiCare AI komai...",
    aiGreetingSubtitle = "Yaya zan iya taimaka maka yau?",
    quickSuggestionsLabel = "Shawarwari masu sauri",
    thinkingLabel = "Ana tunani...",
    call112Label = "Kira 112",
    startNewChatTitle = "Fara Sabuwar Tattaunawa?",
    startNewChatBody = "Wannan zai share tarihin tattaunawar AI na yanzu a wannan na'urar.",
    clearChatLabel = "Share Tattaunawa",

    activitiesTitle = "Motsa Jiki",
    runningLabel = "Gudu",
    walkingLabel = "Tafiya",
    cyclingLabel = "Keke",
    sleepingLabel = "Barci",
    inProgressSuffix = "Yana Gudana",
    stopLabel = "Tsaya",
    aiCoachTitle = "Mai Koyarwar Motsa Jiki na AI",
    tipPrefix = "Shawara",
    resetActivitiesTitle = "Share Duk Bayanan Motsa Jiki?",
    resetActivitiesBody = "Wannan yana share duk bayanan gudu, tafiya, keke, da barci.",
    resetLabel = "Share",
    activityHistoryTitle = "Tarihin Motsa Jiki",
    walkAndCycleLabel = "Tafiya & Keke",
    sleepLabel = "Barci",
    noActivityYetTitle = "Ba a yi rikodin komai ba tukuna",
    noActivityYetBody = "Fara gudu, tafiya, keke, ko barci don buɗe jadawalin kwanaki 7.",
    startAnActivityLabel = "Fara Motsa Jiki",
    aiCoachSubtitle = "Shawarar motsa jiki da barci ta mako-mako daga bayanan kwanaki 7.",
    generateWeeklyAnalysisLabel = "Samar da Binciken Mako",
    refreshAnalysisLabel = "Sabunta Bincike",
    analyzingActivityLabel = "Ana nazarin motsa jiki na kwanaki 7...",
    noAnalysisYetTitle = "Mai Koyarwa A Shirye Yake",
    noAnalysisYetBody = "Yi rikodin gudu, tafiya, keke, ko barci, sannan danna ƙasa don shawara.",
    weeklySnapshotLabel = "Taƙaitaccen Kwanaki 7",
    viewFullHistoryLabel = "Duba Jadawalin Kwanaki 7",
    askAiCoachFollowupLabel = "Tambayi AI Tsarin Motsa Jiki",
    coachSummaryHeading = "Taƙaitaccen Mako",
    openAiCoachLabel = "Buɗe Mai Koyarwar AI",
    aiCoachBannerSubtitle = "Danna don shawarwarin motsa jiki da barci",

    cryptoWalletTab = "Jakar Crypto",
    ngnWalletTab = "Jakar NGN",
    currentNgnBalance = "Kuɗin NGN na Yanzu",
    ngnSpendableSubtitle = "Kuɗin da za ka iya kashewa yanzu",
    cryptoBalanceLabel = "SOL / USDC (Solana)",
    liveOnChainSubtitle = "Kuɗi a kai tsaye · yana sabuntawa da kansa",
    depositLabel = "Saka Kuɗi",
    sendLabel = "Aika",
    transactionHistoryTitle = "Tarihin Ciniki",
    ngnTransactionHistoryTitle = "Tarihin Cinikin NGN",
    moneyInLabel = "Kuɗin Shiga",
    moneyOutLabel = "Kuɗin Fita",
    walletOfflineNotice = "Yanayin Offline • Kana kallon bayanan jaka da aka ajiye. Haɗa intanet don tura kuɗi.",
    unlockWalletTitle = "Buɗe Jakar Kuɗin Gaggawa",
    enterPinSubtitle = "Shigar da PIN mai lambobi 4",
    forgotPinQuestion = "Ka manta PIN?",
    createPinTitle = "Ƙirƙiri PIN na Jaka",

    offlineBannerNetworkLost = "Babu intanet • Yanayin Offline yana aiki",
    offlineBannerManual = "An kunna Yanayin Offline • Ana amfani da ajiya",
    goOnlineLabel = "Koma Kan Intanet",
    manualOfflineTitle = "Yanayin Daidaitawar Offline",
    manualOfflineSubtitle = "Yi amfani da asibitoci da aka ajiye, taswira, da motsa jiki ba tare da data ba.",
    offlinePackTitle = "Sauke Taswirar Offline",
    offlinePackDownloading = "Ana sauke taswira...",
    syncNowLabel = "Daidaita Bayanai",
    syncingOfflineUpdatesLabel = "Ana daidaita bayanan offline...",
    offlineAiTitle = "Yanayin Offline • Cloud AI Yana Bukatar Intanet",
    offlineAiBody = "Tsofaffin tattaunawarka suna nan. Yi amfani da Jagorar Taimakon Farko ko kira 112.",
    offlineFirstAidTitle = "Jagorar Taimakon Farko & Gaggawa Offline",
    offlineOpenDirectory = "Duba Asibitocin da Aka Ajiye"
)
