package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Block
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.FiberManualRecord
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.domain.model.CallixLocalizedStrings
import com.example.domain.model.SubscriptionPlan
import com.example.ui.components.IosGroupedCard
import com.example.ui.theme.CallixAmber
import com.example.ui.theme.CallixBlack
import com.example.ui.theme.CallixCard
import com.example.ui.theme.CallixGreen
import com.example.ui.theme.CallixPurple
import com.example.ui.theme.CallixSeparator
import com.example.ui.theme.CallixTextPrimary
import com.example.ui.theme.CallixTextSecondary
import com.example.ui.theme.CyanGlow
import com.example.ui.theme.ElectricBlue
import com.example.ui.theme.ElectricBlueSoft

@Composable
fun PaywallScreen(
    strings: CallixLocalizedStrings,
    currentTier: String,
    onClose: () -> Unit,
    onSubscribe: (SubscriptionPlan) -> Unit,
    onRestorePurchases: () -> Unit,
) {
    BackHandler(onBack = onClose)
    var selectedPlan by remember(currentTier) {
        mutableStateOf(
            if (currentTier == "monthly") SubscriptionPlan.MONTHLY else SubscriptionPlan.YEARLY
        )
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    listOf(Color(0xFF061B38), CallixBlack, CallixBlack)
                )
            )
            .safeDrawingPadding(),
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 12.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.End,
            ) {
                IconButton(onClick = onClose, modifier = Modifier.testTag("paywall_close_button")) {
                    Icon(Icons.Filled.Close, contentDescription = "Close Paywall", tint = CallixTextSecondary)
                }
            }

            Box(
                modifier = Modifier
                    .size(72.dp)
                    .clip(CircleShape)
                    .background(ElectricBlueSoft)
                    .border(1.5.dp, ElectricBlue, CircleShape),
                contentAlignment = Alignment.Center,
            ) {
                Icon(Icons.Filled.Star, contentDescription = null, tint = ElectricBlue, modifier = Modifier.size(36.dp))
            }

            Spacer(Modifier.height(14.dp))
            Text(
                text = "Callix Pro",
                style = MaterialTheme.typography.displayLarge,
                color = CallixTextPrimary,
            )
            Spacer(Modifier.height(6.dp))
            Text(
                text = "Total call control, live voice changer, AI call summaries, and zero ads.",
                style = MaterialTheme.typography.bodyLarge,
                color = CallixTextSecondary,
                textAlign = TextAlign.Center,
            )

            Spacer(Modifier.height(22.dp))
            IosGroupedCard(contentPadding = PaddingValues(16.dp)) {
                Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                    ProBenefitRow(Icons.Filled.Block, CallixGreen, "Ad-Free Experience", "Pure uninterrupted dialer & SMS inbox")
                    ProBenefitRow(Icons.Filled.Shield, ElectricBlue, "Advanced Spam & Fraud Shield", "Real-time AI + community robocall blocking")
                    ProBenefitRow(Icons.Filled.GraphicEq, CallixPurple, "Live Voice Changer DSP", "All 7 voice effects + real-time pitch slider")
                    ProBenefitRow(Icons.Filled.FiberManualRecord, Color(0xFFFF453A), "Call Recording & AI Summaries", "Record where allowed & summarize with Gemini AI")
                    ProBenefitRow(Icons.Filled.Visibility, CallixAmber, "Who Viewed My Profile", "See everyone who searched or checked your number")
                }
            }

            Spacer(Modifier.height(20.dp))

            // Plan Cards
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                PlanOptionCard(
                    plan = SubscriptionPlan.MONTHLY,
                    selected = selectedPlan == SubscriptionPlan.MONTHLY,
                    onClick = { selectedPlan = SubscriptionPlan.MONTHLY },
                    modifier = Modifier.weight(1f),
                )
                PlanOptionCard(
                    plan = SubscriptionPlan.YEARLY,
                    selected = selectedPlan == SubscriptionPlan.YEARLY,
                    onClick = { selectedPlan = SubscriptionPlan.YEARLY },
                    modifier = Modifier.weight(1f),
                )
            }

            Spacer(Modifier.height(22.dp))

            Button(
                onClick = {
                    onSubscribe(selectedPlan)
                    onClose()
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(56.dp)
                    .testTag("paywall_subscribe_button"),
                shape = RoundedCornerShape(18.dp),
                colors = ButtonDefaults.buttonColors(containerColor = ElectricBlue),
            ) {
                Text(
                    text = if (currentTier == selectedPlan.tierId) "Current Active Plan" else "Continue via Google Play · ${selectedPlan.priceLabel}",
                    style = MaterialTheme.typography.titleMedium,
                )
            }

            Spacer(Modifier.height(10.dp))
            TextButton(
                onClick = {
                    onRestorePurchases()
                    onClose()
                },
                modifier = Modifier.testTag("paywall_restore_button"),
            ) {
                Text(strings.restorePurchases, color = CyanGlow, style = MaterialTheme.typography.labelLarge)
            }

            Text(
                text = "Billed through Google Play Billing. Cancel anytime in Play Store subscriptions.",
                style = MaterialTheme.typography.labelSmall,
                color = CallixTextSecondary,
                textAlign = TextAlign.Center,
            )
            Spacer(Modifier.height(20.dp))
        }
    }
}

@Composable
private fun ProBenefitRow(
    icon: ImageVector,
    tint: Color,
    title: String,
    subtitle: String,
) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Box(
            modifier = Modifier
                .size(34.dp)
                .clip(RoundedCornerShape(10.dp))
                .background(tint.copy(alpha = 0.18f)),
            contentAlignment = Alignment.Center,
        ) {
            Icon(icon, contentDescription = null, tint = tint, modifier = Modifier.size(18.dp))
        }
        Spacer(Modifier.width(12.dp))
        Column {
            Text(title, style = MaterialTheme.typography.labelLarge, color = CallixTextPrimary)
            Text(subtitle, style = MaterialTheme.typography.bodyMedium, color = CallixTextSecondary)
        }
    }
}

@Composable
private fun PlanOptionCard(
    plan: SubscriptionPlan,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(20.dp))
            .background(if (selected) ElectricBlueSoft else CallixCard)
            .border(
                width = if (selected) 1.5.dp else 0.7.dp,
                color = if (selected) ElectricBlue else CallixSeparator,
                shape = RoundedCornerShape(20.dp),
            )
            .clickable(onClick = onClick)
            .padding(14.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            if (plan.badge != null) {
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(50))
                        .background(if (selected) ElectricBlue else Color(0xFF2C2C32))
                        .padding(horizontal = 8.dp, vertical = 3.dp),
                ) {
                    Text(plan.badge, style = MaterialTheme.typography.labelSmall, color = Color.White, fontWeight = FontWeight.Bold)
                }
            }
            if (selected) {
                Icon(Icons.Filled.CheckCircle, contentDescription = null, tint = ElectricBlue, modifier = Modifier.size(18.dp))
            }
        }
        Spacer(Modifier.height(10.dp))
        Text(
            text = if (plan == SubscriptionPlan.YEARLY) "Yearly" else "Monthly",
            style = MaterialTheme.typography.titleMedium,
            color = CallixTextPrimary,
        )
        Spacer(Modifier.height(4.dp))
        Text(
            text = plan.priceLabel,
            style = MaterialTheme.typography.titleLarge,
            color = ElectricBlue,
            fontWeight = FontWeight.Bold,
        )
    }
}
