package com.example.ui.screens

import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Cookie
import androidx.compose.material.icons.rounded.Email
import androidx.compose.material.icons.rounded.Gavel
import androidx.compose.material.icons.rounded.PrivacyTip
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.ui.components.SubScreenTopBar

enum class LegalPageType(
    val routeKey: String,
    val title: String,
    val shortLabel: String,
    val lastUpdated: String,
    val icon: ImageVector
) {
    TERMS("terms", "Terms of Use", "Terms", "Last updated: 30 September 2026", Icons.Rounded.Gavel),
    PRIVACY("privacy", "Privacy Policy", "Privacy", "Last updated: 30 September 2026", Icons.Rounded.PrivacyTip),
    DISCLAIMER("disclaimer", "Disclaimer", "Disclaimer", "Last updated: 30 September 2026", Icons.Rounded.WarningAmber),
    COOKIES("cookies", "Cookies Policy", "Cookies", "Last updated: 30 September 2026", Icons.Rounded.Cookie);

    companion object {
        fun fromRouteKey(raw: String?): LegalPageType =
            entries.firstOrNull { it.routeKey.equals(raw, ignoreCase = true) } ?: TERMS
    }
}

private data class LegalSection(
    val heading: String,
    val paragraphs: List<String> = emptyList(),
    val bullets: List<String> = emptyList()
)

private data class LegalDocument(
    val intro: String,
    val sections: List<LegalSection>
)

@Composable
fun LegalScreen(
    initialType: LegalPageType,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    var selectedType by remember(initialType) { mutableStateOf(initialType) }
    val listState = rememberLazyListState()

    LaunchedEffect(selectedType) {
        listState.scrollToItem(0)
    }

    val document = remember(selectedType) { legalDocumentFor(selectedType) }

    Scaffold(
        topBar = { SubScreenTopBar(selectedType.title, onBack = onBack) },
        containerColor = MaterialTheme.colorScheme.background
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
        ) {
            // Switch cleanly across all 4 legal documents (Terms, Privacy, Disclaimer, Cookies)
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .background(MaterialTheme.colorScheme.surface)
                    .horizontalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp, vertical = 10.dp)
            ) {
                LegalPageType.entries.forEach { page ->
                    val selected = selectedType == page
                    FilterChip(
                        selected = selected,
                        onClick = { selectedType = page },
                        leadingIcon = {
                            Icon(
                                imageVector = page.icon,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp)
                            )
                        },
                        label = { Text(page.shortLabel) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = MaterialTheme.colorScheme.primary,
                            selectedLabelColor = MaterialTheme.colorScheme.onPrimary,
                            selectedLeadingIconColor = MaterialTheme.colorScheme.onPrimary
                        ),
                        modifier = Modifier.testTag("legal_tab_${page.routeKey}")
                    )
                }
            }

            LazyColumn(
                state = listState,
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier.fillMaxSize()
            ) {
                item {
                    Card(
                        shape = RoundedCornerShape(18.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.5f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            verticalArrangement = Arrangement.spacedBy(10.dp),
                            modifier = Modifier.padding(18.dp)
                        ) {
                            Text(
                                text = selectedType.title,
                                style = MaterialTheme.typography.headlineSmall,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.primary
                            )
                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = MaterialTheme.colorScheme.secondaryContainer
                            ) {
                                Text(
                                    text = selectedType.lastUpdated,
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onSecondaryContainer,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                )
                            }
                            Text(
                                text = document.intro,
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }
                }

                items(document.sections) { section ->
                    Card(
                        shape = RoundedCornerShape(16.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.45f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.padding(16.dp)
                        ) {
                            Text(
                                text = section.heading,
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            section.paragraphs.forEach { para ->
                                Text(
                                    text = para,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            if (section.bullets.isNotEmpty()) {
                                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                    section.bullets.forEach { bullet ->
                                        Row(verticalAlignment = Alignment.Top) {
                                            Text(
                                                text = "•",
                                                style = MaterialTheme.typography.bodyMedium,
                                                fontWeight = FontWeight.Bold,
                                                color = MaterialTheme.colorScheme.primary,
                                                modifier = Modifier.padding(end = 8.dp)
                                            )
                                            Text(
                                                text = bullet,
                                                style = MaterialTheme.typography.bodyMedium,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                modifier = Modifier.weight(1f)
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                item {
                    OutlinedButton(
                        onClick = {
                            val emailIntent = Intent(Intent.ACTION_SENDTO, Uri.parse("mailto:care@isabi.cloud"))
                            try {
                                context.startActivity(emailIntent)
                            } catch (_: Exception) {
                                Toast.makeText(context, "Email app unavailable. Contact care@isabi.cloud.", Toast.LENGTH_LONG).show()
                            }
                        },
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("legal_contact_email_button")
                    ) {
                        Icon(Icons.Rounded.Email, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Contact Legal & Support: care@isabi.cloud")
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                }
            }
        }
    }
}

private fun legalDocumentFor(type: LegalPageType): LegalDocument = when (type) {
    LegalPageType.TERMS -> LegalDocument(
        intro = "These Terms of Use (“Terms”) govern your access to and use of IsabiCare — the app, website (care.isabi.cloud) and related services. By creating an account or using the app, you agree to be bound by these Terms and our Privacy Policy. If you do not agree, please do not use IsabiCare.",
        sections = listOf(
            LegalSection(
                heading = "1. Eligibility",
                paragraphs = listOf(
                    "You must be at least 18 years old, or the age of majority in your jurisdiction, to accept these Terms and create an account. If you are under that age, you may use IsabiCare only with the involvement and consent of a parent or legal guardian."
                )
            ),
            LegalSection(
                heading = "2. Your account",
                paragraphs = listOf(
                    "Provide accurate information and keep it up to date. Keep your password and wallet PIN confidential — you are responsible for activity under your account. Notify us promptly at care@isabi.cloud if you suspect unauthorised access. One person may not share an account or transfer it to another person."
                )
            ),
            LegalSection(
                heading = "3. The service",
                paragraphs = listOf(
                    "IsabiCare provides health and wellness tools including: a directory and map of healthcare facilities, AI-generated health information, emergency preparedness and contact features, activity tracking, news, and a wallet for payments, transfers and subscriptions. Features may change, be added or be withdrawn at any time."
                )
            ),
            LegalSection(
                heading = "4. Not medical advice",
                paragraphs = listOf(
                    "IsabiCare — including any AI-generated content — is for general information and educational purposes only. It is not a substitute for professional medical advice, diagnosis or treatment. Always seek the advice of a qualified healthcare provider with questions about a medical condition. In an emergency, call your local emergency number (112 in Nigeria) or go to the nearest hospital. See our full Disclaimer."
                )
            ),
            LegalSection(
                heading = "5. Acceptable use",
                paragraphs = listOf("You agree not to:"),
                bullets = listOf(
                    "Use the app for any unlawful, fraudulent or harmful purpose.",
                    "Impersonate any person or misrepresent your identity or affiliation.",
                    "Attempt to gain unauthorised access to other accounts, our systems or other users’ data.",
                    "Interfere with or disrupt the app (including by introducing malware or overloading systems).",
                    "Scrape, resell or commercially exploit app content without our written permission.",
                    "Use the wallet for money laundering, terrorism financing or any prohibited transaction."
                )
            ),
            LegalSection(
                heading = "6. Wallet, payments and third-party processors",
                paragraphs = listOf(
                    "Payments, deposits and transfers are processed by licensed third-party providers (such as Flutterwave and Paystack) and are subject to their terms as well as ours. Transfers between users are normally final once confirmed — double-check recipient details before sending.",
                    "Any applicable fees will be shown before you confirm a transaction. Network, banking or processor charges may apply. We may suspend or reverse transactions where required by law, by a payment provider, or where fraud or error is suspected."
                )
            ),
            LegalSection(
                heading = "7. Your content and intellectual property",
                paragraphs = listOf(
                    "You retain ownership of content you submit (profile details, notes, feedback). You grant us a worldwide, non-exclusive licence to host, process and use that content as needed to operate and improve the service.",
                    "The IsabiCare name, logo, design, code and app content belong to us or our licensors and may not be used without permission."
                )
            ),
            LegalSection(
                heading = "8. Third-party services and links",
                paragraphs = listOf(
                    "The app links to or integrates third-party services (maps, payment gateways, external websites). Those services are governed by their own terms and privacy policies; we are not responsible for their content or practices."
                )
            ),
            LegalSection(
                heading = "9. Suspension and termination",
                paragraphs = listOf(
                    "You may stop using IsabiCare at any time and request account deletion. We may suspend or terminate your access if you breach these Terms, if required by law, or to protect users and the service. Sections that by their nature should survive termination (including disclaimers and liability limits) will survive."
                )
            ),
            LegalSection(
                heading = "10. Disclaimer and limitation of liability",
                paragraphs = listOf(
                    "The service is provided “as is” and “as available” without warranties of any kind, express or implied. To the maximum extent permitted by law, we are not liable for indirect, incidental, special or consequential damages, or for loss of data, profits, goodwill or opportunities arising from your use of the app.",
                    "Our total liability for any claim relating to the service will not exceed the amount you paid us in the 12 months before the claim (or ₦10,000 if you have paid nothing). Nothing in these Terms limits liability that cannot be limited by law."
                )
            ),
            LegalSection(
                heading = "11. Indemnity",
                paragraphs = listOf(
                    "You agree to indemnify and hold us harmless from claims, losses and expenses (including reasonable legal fees) arising from your misuse of the service, your violation of these Terms, or your violation of any law or third-party right."
                )
            ),
            LegalSection(
                heading = "12. Changes to these Terms",
                paragraphs = listOf(
                    "We may update these Terms from time to time. The “Last updated” date at the top shows the latest revision. Continued use of the app after changes take effect means you accept the updated Terms."
                )
            ),
            LegalSection(
                heading = "13. Governing law",
                paragraphs = listOf(
                    "These Terms are governed by the laws of the Federal Republic of Nigeria, without regard to conflict-of-law rules. Courts located in Lagos State, Nigeria shall have exclusive jurisdiction over disputes arising from these Terms, subject to applicable consumer protections."
                )
            ),
            LegalSection(
                heading = "14. Contact",
                paragraphs = listOf("Questions about these Terms? Email care@isabi.cloud.")
            )
        )
    )

    LegalPageType.PRIVACY -> LegalDocument(
        intro = "IsabiCare (“we”, “us”, “our”) is a health and wellness companion app that helps you find healthcare facilities, access AI-powered health information, manage emergency contacts and make wallet payments. This Privacy Policy explains what personal information we collect, how we use it, and the choices you have. It applies to the IsabiCare app and website at care.isabi.cloud.",
        sections = listOf(
            LegalSection(
                heading = "1. Information we collect",
                bullets = listOf(
                    "Account information: your name, email address and password when you sign up (passwords are hashed by our authentication provider and never stored in plain text).",
                    "Profile and health information: details you choose to add — date of birth, gender, blood type, allergies, medical conditions, emergency contacts and medical information.",
                    "Wallet and transaction information: balances, transaction history, your wallet PIN (stored only as a salted one-way hash on our servers), and payment references from our licensed payment processors.",
                    "Location: your device location when you enable it — used only to show nearby facilities, directions and emergency services. You can deny location permission at any time.",
                    "Usage and device information: pages visited, features used, device type, browser and approximate region, which we use to keep the service reliable and improve it.",
                    "Communications: messages you send us (support requests, feedback) and transactional emails we send you (verifications, receipts, security codes)."
                )
            ),
            LegalSection(
                heading = "2. How we use your information",
                bullets = listOf(
                    "To provide and operate the app: accounts, profiles, facility search, maps, AI health information, emergency tools and the wallet.",
                    "To process payments, transfers and verify transactions.",
                    "To send transactional messages — security codes, password resets, payment receipts and service notices.",
                    "To protect the service: prevent fraud, secure accounts (including PIN and OTP verification) and enforce our Terms of Use.",
                    "To analyse usage in aggregate so we can improve features and performance."
                )
            ),
            LegalSection(
                heading = "3. Legal bases for processing",
                paragraphs = listOf(
                    "We process personal data on the basis of your consent (for example, location access and optional communications), to perform our contract with you (providing the account, wallet and core features), and for legitimate interests such as keeping the service secure and improving it — consistent with the Nigeria Data Protection Regulation (NDPR) and other applicable data protection laws."
                )
            ),
            LegalSection(
                heading = "4. Sharing of information",
                paragraphs = listOf("We do not sell your personal information. We share it only with:"),
                bullets = listOf(
                    "Payment processors (such as Flutterwave and Paystack) to complete deposits, transfers and subscriptions you initiate.",
                    "Cloud and infrastructure providers (such as Google Firebase) for authentication, database hosting and storage.",
                    "Email and mapping providers to deliver transactional emails and power facility maps/directions.",
                    "AI service providers to generate the health information you explicitly request in the app.",
                    "Authorities, when required by law or to protect the safety of users or the public."
                )
            ),
            LegalSection(
                heading = "5. Data security",
                paragraphs = listOf(
                    "We protect your information with industry-standard measures: encrypted transport (HTTPS), hashed passwords, server-only storage for your wallet PIN and one-time codes, verified API access with Firebase ID tokens, and access controls on our cloud resources. No method of transmission or storage is completely secure, so we cannot guarantee absolute security."
                )
            ),
            LegalSection(
                heading = "6. Retention and deletion",
                paragraphs = listOf(
                    "We keep personal information for as long as your account is active and as needed to provide the service, and afterwards only where required for legal, accounting or security purposes. You may request deletion of your account and associated data at any time by contacting us — we will act on verified requests within a reasonable period."
                )
            ),
            LegalSection(
                heading = "7. Your rights",
                paragraphs = listOf(
                    "Subject to applicable law, you may request access to, correction of, or deletion of your personal information; withdraw consent where processing is based on consent (for example, by disabling location access in your device settings); and request a copy of your data. To exercise any of these rights, contact us at care@isabi.cloud."
                )
            ),
            LegalSection(
                heading = "8. Children",
                paragraphs = listOf(
                    "IsabiCare is not directed at children under 13 (or the applicable minimum age in your jurisdiction). If you believe a child has provided us with personal information, contact us and we will remove it."
                )
            ),
            LegalSection(
                heading = "9. Changes to this policy",
                paragraphs = listOf(
                    "We may update this Privacy Policy from time to time. The “Last updated” date at the top shows when it was last revised. Material changes will be announced in the app or by email."
                )
            ),
            LegalSection(
                heading = "10. Contact us",
                paragraphs = listOf("Questions about this Privacy Policy or your data? Email care@isabi.cloud — we’re happy to help.")
            )
        )
    )

    LegalPageType.DISCLAIMER -> LegalDocument(
        intro = "IsabiCare provides health, wellness, facility-finding and payment tools for general information purposes. Please read this Disclaimer carefully — it forms part of your use of the app alongside our Terms of Use and Privacy Policy.",
        sections = listOf(
            LegalSection(
                heading = "1. No medical advice or diagnosis",
                paragraphs = listOf(
                    "Nothing in IsabiCare — including responses from the AI assistant, symptom information, first-aid tips, health articles or news — is medical advice, diagnosis or treatment, and no doctor-patient relationship is created by using the app. Always consult a qualified healthcare professional for medical concerns. Never delay or disregard professional advice because of something you read in the app."
                )
            ),
            LegalSection(
                heading = "2. AI-generated information",
                paragraphs = listOf(
                    "Health information produced by our AI features is generated automatically and may be incomplete, outdated or incorrect. It is an informational aid only — you are responsible for checking anything important with a qualified professional before acting on it."
                )
            ),
            LegalSection(
                heading = "3. Emergencies",
                paragraphs = listOf(
                    "IsabiCare is not an emergency service and does not contact responders on your behalf unless explicitly configured to do so. If you or someone else is having a medical emergency, call your local emergency number immediately — 112 in Nigeria — or go to the nearest hospital. Do not rely on the app in an emergency."
                )
            ),
            LegalSection(
                heading = "4. Wallet, payments and financial transactions",
                paragraphs = listOf(
                    "Payment processing is handled by licensed third parties (Flutterwave, Paystack and similar); we do not hold or guarantee your funds. Verify recipient details, amounts and account information before confirming any transfer — most transfers cannot be reversed once completed. Digital asset (crypto) features involve market risk; values can fluctuate and you may lose value. Nothing in the app is financial or investment advice."
                )
            ),
            LegalSection(
                heading = "5. Facility data, maps and directions",
                paragraphs = listOf(
                    "Facility listings are compiled from open and third-party data sources and may be outdated, incomplete or inaccurate — always confirm hours, services and availability with the facility directly. Directions open external mapping services (Google Maps or Apple Maps) as a convenience; route and travel-time information is provided “as is” and road, traffic and safety conditions may change. Google Maps and Apple Maps are trademarks of their respective owners; IsabiCare is not affiliated with them."
                )
            ),
            LegalSection(
                heading = "6. External links",
                paragraphs = listOf(
                    "The app may link to third-party websites or services we do not control. We are not responsible for their content, accuracy, policies or practices, and linking to them does not imply endorsement."
                )
            ),
            LegalSection(
                heading = "7. Availability and liability",
                paragraphs = listOf(
                    "The app is provided “as is” and “as available” without warranties of any kind. To the maximum extent permitted by law, IsabiCare and its team are not liable for any loss or damage — direct, indirect, incidental or consequential — arising from your reliance on the app’s content, use of the wallet or payment features, or inability to access the service. Nothing here limits liability that cannot be limited under applicable law."
                )
            ),
            LegalSection(
                heading = "8. Contact",
                paragraphs = listOf("If you have questions about this Disclaimer, email care@isabi.cloud.")
            )
        )
    )

    LegalPageType.COOKIES -> LegalDocument(
        intro = "This Cookies Policy explains how IsabiCare uses cookies and similar technologies (such as browser local storage and session storage) when you use the app and website at care.isabi.cloud. It should be read together with our Privacy Policy.",
        sections = listOf(
            LegalSection(
                heading = "1. What cookies and similar technologies are",
                paragraphs = listOf(
                    "Cookies are small text files placed on your device by a website. Similar technologies include local storage and session storage, which keep information in your browser so a site can remember you between visits. Some are deleted when you close the browser; others stay until they expire or you delete them."
                )
            ),
            LegalSection(
                heading = "2. Strictly necessary technologies",
                paragraphs = listOf("These are required for the service to work and cannot be switched off:"),
                bullets = listOf(
                    "Sign-in session: Firebase Authentication stores your sign-in session so you stay logged in and your requests can be securely authenticated.",
                    "Security: tokens used to verify your identity for API calls, wallet PIN checks and one-time codes.",
                    "Balancing and fraud prevention: basic technical data that keeps the app available and secure."
                )
            ),
            LegalSection(
                heading = "3. Preference and functionality storage",
                bullets = listOf(
                    "Your theme (light/dark/system), app language and data-saving preference.",
                    "Local demo wallet data used when you are browsing without an account.",
                    "Dismissed banners and similar interface state.",
                    "You can clear these at any time from Settings → Clear local cache. Clearing them signs you out and resets preferences."
                )
            ),
            LegalSection(
                heading = "4. Analytics",
                paragraphs = listOf(
                    "Where enabled, we use privacy-friendly analytics (such as Google Analytics) to understand aggregate usage — which pages are visited and which features are used — so we can improve the app. Analytics cookies are optional; where consent is required they are only set if you agree."
                )
            ),
            LegalSection(
                heading = "5. Third-party cookies",
                paragraphs = listOf(
                    "When you start a payment, you are handed to our payment processors (Flutterwave, Paystack), whose sites may set their own cookies under their own policies. Map and direction providers (Google Maps, Apple Maps) may also set cookies when you use them. We do not control these cookies."
                )
            ),
            LegalSection(
                heading = "6. Managing your preferences",
                bullets = listOf(
                    "Use your browser’s settings to block or delete cookies (note: blocking strictly-necessary storage will break sign-in and other core features).",
                    "Use in-app Settings → Clear local cache to remove locally stored preferences.",
                    "Withdraw optional consent at any time — optional cookies will stop being set."
                )
            ),
            LegalSection(
                heading = "7. Changes and contact",
                paragraphs = listOf(
                    "We may update this Cookies Policy from time to time; the “Last updated” date shows the latest revision. Questions? Email care@isabi.cloud."
                )
            )
        )
    )
}
