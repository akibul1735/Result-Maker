package com.kgps.result.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Fingerprint
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.LockOpen
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.kgps.result.AcademicYearEngine
import com.kgps.result.bn
import com.kgps.result.security.BiometricAvailability
import com.kgps.result.security.BiometricResetAuthenticator
import com.kgps.result.security.BiometricVerificationResult
import com.kgps.result.ui.theme.AmberBg
import com.kgps.result.ui.theme.AmberBorder
import com.kgps.result.ui.theme.AmberNotice
import com.kgps.result.ui.theme.EmeraldGrade
import com.kgps.result.ui.theme.EmeraldSoft
import com.kgps.result.ui.theme.RoseBg
import com.kgps.result.ui.theme.RoseDanger
import com.kgps.result.ui.theme.SlateBg
import com.kgps.result.ui.theme.SlateMuted
import com.kgps.result.ui.theme.SlateOutline
import com.kgps.result.ui.theme.SlateText
import com.kgps.result.ui.theme.TealContainer
import com.kgps.result.ui.theme.TealDark
import com.kgps.result.ui.theme.TealPrimary

@Composable
fun TwoTierYearUnlockDialog(
    targetYear: String,
    onDismiss: () -> Unit,
    onUnlocked: (String) -> Unit
) {
    val ctx = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current

    var biometricAvailability by remember {
        mutableStateOf(BiometricResetAuthenticator.checkFingerprintAvailability(ctx))
    }
    var hasDeviceLockFallback by remember {
        mutableStateOf(BiometricResetAuthenticator.canUseDeviceCredentialFallback(ctx))
    }
    var step1Verified by remember(targetYear) { mutableStateOf(false) }
    var authStatusMsg by remember(targetYear) { mutableStateOf<String?>(null) }
    var authStatusIsError by remember(targetYear) { mutableStateOf(false) }
    var typedPhrase by remember(targetYear) { mutableStateOf("") }

    DisposableEffect(lifecycleOwner, ctx) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                biometricAvailability = BiometricResetAuthenticator.checkFingerprintAvailability(ctx)
                hasDeviceLockFallback = BiometricResetAuthenticator.canUseDeviceCredentialFallback(ctx)
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    val expectedPrompt = remember(targetYear) {
        AcademicYearEngine.canonicalUnlockPhrasePrompt(targetYear)
    }
    val phraseMatched = remember(typedPhrase, targetYear) {
        AcademicYearEngine.matchesUnlockPhrase(typedPhrase, targetYear)
    }
    val deviceHasAnyLock = biometricAvailability == BiometricAvailability.READY || hasDeviceLockFallback
    val canConfirmUnlock = phraseMatched && (step1Verified || !deviceHasAnyLock)

    AlertDialog(
        onDismissRequest = onDismiss,
        icon = {
            Surface(
                shape = CircleShape,
                color = AmberBg,
                modifier = Modifier.size(48.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = Icons.Rounded.Lock,
                        contentDescription = "আর্কাইভ শিক্ষাবর্ষ সুরক্ষা",
                        tint = AmberNotice,
                        modifier = Modifier.size(26.dp)
                    )
                }
            }
        },
        title = {
            Text(
                text = "পুরোনো শিক্ষাবর্ষ (${bn(targetYear)}) আনলক",
                fontWeight = FontWeight.Bold,
                fontSize = 16.5.sp,
                color = SlateText
            )
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = "পুরোনো শিক্ষাবর্ষের ফলাফল ও নথিপত্র সুরক্ষিত। সম্পাদনা খুলতে নিচের ২ স্তরের নিরাপত্তা যাচাই সম্পন্ন করুন (অ্যাপ ছাড়লে বা লক করলে আবার লক হয়ে যাবে):",
                    fontSize = 12.5.sp,
                    color = SlateText,
                    lineHeight = 17.sp
                )

                // Step 1: Biometric / Device Lock
                Surface(
                    color = if (step1Verified) EmeraldSoft else SlateBg,
                    border = BorderStroke(
                        1.dp,
                        if (step1Verified) EmeraldGrade.copy(alpha = 0.55f) else TealPrimary.copy(alpha = 0.35f)
                    ),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(11.dp),
                        verticalArrangement = Arrangement.spacedBy(7.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Surface(
                                shape = CircleShape,
                                color = if (step1Verified) EmeraldGrade.copy(alpha = 0.18f) else TealContainer,
                                modifier = Modifier.size(32.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = if (step1Verified) Icons.Rounded.CheckCircle else Icons.Rounded.Fingerprint,
                                        contentDescription = null,
                                        tint = if (step1Verified) EmeraldGrade else TealDark,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "ধাপ ১: ফিঙ্গারপ্রিন্ট যাচাই",
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 12.5.sp,
                                    color = SlateText
                                )
                                Text(
                                    text = if (step1Verified) "ফিঙ্গারপ্রিন্ট / ডিভাইস যাচাই সম্পন্ন"
                                    else "প্রথমে ফিঙ্গারপ্রিন্ট দিয়ে পরিচয় নিশ্চিত করুন",
                                    fontSize = 11.sp,
                                    color = if (step1Verified) EmeraldGrade else SlateMuted
                                )
                            }
                        }

                        if (!step1Verified) {
                            authStatusMsg?.let { msg ->
                                Surface(
                                    color = if (authStatusIsError) RoseBg else AmberBg,
                                    border = BorderStroke(
                                        1.dp,
                                        if (authStatusIsError) RoseDanger.copy(alpha = 0.45f) else AmberBorder
                                    ),
                                    shape = RoundedCornerShape(8.dp),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Text(
                                        text = msg,
                                        fontSize = 11.sp,
                                        color = if (authStatusIsError) RoseDanger else AmberNotice,
                                        modifier = Modifier.padding(8.dp),
                                        lineHeight = 15.sp
                                    )
                                }
                            }

                            if (deviceHasAnyLock) {
                                val useFallback = biometricAvailability != BiometricAvailability.READY && hasDeviceLockFallback
                                Button(
                                    onClick = {
                                        authStatusMsg = null
                                        BiometricResetAuthenticator.authenticateWithFingerprint(
                                            context = ctx,
                                            titleBn = "পুরোনো শিক্ষাবর্ষ আনলক (${bn(targetYear)})",
                                            subtitleBn = "ধাপ ১: ফিঙ্গারপ্রিন্ট যাচাই",
                                            warningDescriptionBn = "সাবধান: আপনি একটি আর্কাইভ করা শিক্ষাবর্ষ সম্পাদনার অনুমতি খুলছেন।",
                                            useDeviceCredentialFallback = useFallback
                                        ) { res ->
                                            when (res) {
                                                BiometricVerificationResult.Verified -> {
                                                    step1Verified = true
                                                    authStatusMsg = null
                                                    authStatusIsError = false
                                                }
                                                BiometricVerificationResult.Cancelled -> {
                                                    authStatusIsError = false
                                                    authStatusMsg = "যাচাই বাতিল করা হয়েছে — আবার চেষ্টা করুন।"
                                                }
                                                is BiometricVerificationResult.FailedAttempt -> {
                                                    authStatusIsError = true
                                                    authStatusMsg = res.messageBn
                                                }
                                                is BiometricVerificationResult.Error -> {
                                                    authStatusIsError = true
                                                    authStatusMsg = res.messageBn
                                                }
                                                is BiometricVerificationResult.Unavailable -> {
                                                    biometricAvailability = res.availability
                                                    authStatusIsError = true
                                                    authStatusMsg = res.messageBn
                                                }
                                            }
                                        }
                                    },
                                    colors = ButtonDefaults.buttonColors(containerColor = TealPrimary),
                                    shape = RoundedCornerShape(10.dp),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .heightIn(min = 48.dp)
                                        .testTag("two_tier_unlock_biometric_btn")
                                ) {
                                    Icon(Icons.Rounded.Fingerprint, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(Modifier.size(6.dp))
                                    Text(
                                        text = if (useFallback) "ডিভাইস লক দিয়ে যাচাই করুন" else "ফিঙ্গারপ্রিন্ট দিন",
                                        fontWeight = FontWeight.SemiBold,
                                        fontSize = 12.5.sp
                                    )
                                }
                            } else {
                                Text(
                                    text = "এই ডিভাইসে ফিঙ্গারপ্রিন্ট বা স্ক্রিন-লক সেট করা নেই। ফিঙ্গারপ্রিন্ট যোগ করতে পারেন অথবা ধাপ ২ টাইপ করে আনলক করুন।",
                                    fontSize = 11.sp,
                                    color = AmberNotice,
                                    lineHeight = 15.sp
                                )
                                if (biometricAvailability == BiometricAvailability.NONE_ENROLLED) {
                                    OutlinedButton(
                                        onClick = { BiometricResetAuthenticator.openBiometricEnrollSettings(ctx) },
                                        shape = RoundedCornerShape(10.dp),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .heightIn(min = 48.dp)
                                    ) {
                                        Icon(Icons.Rounded.Settings, contentDescription = null, modifier = Modifier.size(16.dp))
                                        Spacer(Modifier.size(6.dp))
                                        Text("সেটিংস থেকে ফিঙ্গারপ্রিন্ট যোগ করুন", fontSize = 11.5.sp)
                                    }
                                }
                            }
                        }
                    }
                }

                // Step 2: Typed confirmation phrase
                val step2Active = step1Verified || !deviceHasAnyLock
                Surface(
                    color = if (phraseMatched && step2Active) TealContainer.copy(alpha = 0.25f) else SlateBg,
                    border = BorderStroke(
                        1.dp,
                        if (phraseMatched && step2Active) TealPrimary else SlateOutline
                    ),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(11.dp),
                        verticalArrangement = Arrangement.spacedBy(7.dp)
                    ) {
                        Text(
                            text = "ধাপ ২: নিশ্চিতকরণ বাক্য টাইপ করুন",
                            fontWeight = FontWeight.Bold,
                            fontSize = 12.5.sp,
                            color = if (step2Active) SlateText else SlateMuted
                        )
                        Text(
                            text = "নিচের বক্সে ঠিক এইভাবে লিখুন: $expectedPrompt",
                            fontSize = 11.5.sp,
                            color = if (step2Active) TealDark else SlateMuted,
                            fontWeight = FontWeight.SemiBold
                        )
                        OutlinedTextField(
                            value = typedPhrase,
                            onValueChange = { typedPhrase = it },
                            enabled = step2Active,
                            singleLine = true,
                            label = { Text(expectedPrompt, fontSize = 12.sp) },
                            placeholder = { Text(expectedPrompt, fontSize = 12.sp) },
                            isError = typedPhrase.isNotBlank() && !phraseMatched,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("two_tier_unlock_phrase_input")
                        )
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = { onUnlocked(targetYear) },
                enabled = canConfirmUnlock,
                colors = ButtonDefaults.buttonColors(
                    containerColor = AmberNotice,
                    contentColor = com.kgps.result.ui.theme.OnSoftAccentContent
                ),
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .testTag("two_tier_unlock_confirm_btn")
            ) {
                Icon(Icons.Rounded.LockOpen, contentDescription = null, modifier = Modifier.size(17.dp))
                Spacer(Modifier.size(5.dp))
                Text("আনলক খুলুন", fontWeight = FontWeight.Bold, fontSize = 12.5.sp)
            }
        },
        dismissButton = {
            TextButton(
                onClick = onDismiss,
                modifier = Modifier.heightIn(min = 48.dp)
            ) {
                Text("বাতিল")
            }
        }
    )
}
