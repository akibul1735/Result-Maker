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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.DeleteForever
import androidx.compose.material.icons.rounded.Fingerprint
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.DialogProperties
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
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
fun BiometricDeleteConfirmDialog(
    title: String,
    description: String,
    warningDescription: String = description,
    confirmActionLabel: String = "ডাবল ফিঙ্গারপ্রিন্ট দিয়ে মুছুন",
    confirmButtonTestTag: String = "biometric_confirm_delete_btn",
    requiredSteps: Int = 2,
    onDismiss: () -> Unit,
    onConfirmedDelete: () -> Unit
) {
    val ctx = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val totalSteps = requiredSteps.coerceIn(1, 2)
    val isSingleStep = totalSteps == 1

    var biometricAvailability by remember {
        mutableStateOf(BiometricResetAuthenticator.checkFingerprintAvailability(ctx))
    }
    var hasDeviceLockFallback by remember {
        mutableStateOf(BiometricResetAuthenticator.canUseDeviceCredentialFallback(ctx))
    }
    // ফিঙ্গারপ্রিন্ট যাচাইয়ের ধাপ: ০ = ১ম ধাপ বাকি, ১ = ১ম ধাপ সম্পন্ন (ডাবল মোডে ২য় ধাপ বাকি)
    var verifiedStepsCount by remember { mutableIntStateOf(0) }
    var authStatusMsg by remember { mutableStateOf<String?>(null) }
    var authStatusIsError by remember { mutableStateOf(false) }
    var fallbackTypedConfirm by remember { mutableStateOf("") }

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

    AlertDialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false),
        modifier = Modifier
            .fillMaxWidth(0.95f)
            .widthIn(max = 700.dp),
        icon = {
            Surface(
                shape = CircleShape,
                color = if (verifiedStepsCount == 1) EmeraldSoft else RoseBg,
                modifier = Modifier.size(48.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = Icons.Rounded.Fingerprint,
                        contentDescription = if (isSingleStep) "ফিঙ্গারপ্রিন্ট অনুমতি" else "ডাবল ফিঙ্গারপ্রিন্ট অনুমতি",
                        tint = if (verifiedStepsCount == 1) EmeraldGrade else RoseDanger,
                        modifier = Modifier.size(28.dp)
                    )
                }
            }
        },
        title = {
            Text(
                text = title,
                fontWeight = FontWeight.Bold,
                fontSize = 17.sp,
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
                    text = description,
                    fontSize = 13.sp,
                    color = SlateText,
                    lineHeight = 18.sp
                )

                Surface(
                    color = SlateBg,
                    border = BorderStroke(
                        1.dp,
                        if (verifiedStepsCount == 1) EmeraldGrade.copy(alpha = 0.55f) else TealPrimary.copy(alpha = 0.35f)
                    ),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(11.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Surface(
                                shape = CircleShape,
                                color = TealContainer,
                                modifier = Modifier.size(32.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = Icons.Rounded.Fingerprint,
                                        contentDescription = null,
                                        tint = TealDark,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = if (isSingleStep) "ফিঙ্গারপ্রিন্ট নিরাপত্তা যাচাই" else "ডাবল ফিঙ্গারপ্রিন্ট নিরাপত্তা যাচাই",
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 12.5.sp,
                                    color = SlateText
                                )
                                Text(
                                    text = if (isSingleStep) {
                                        "মুছে ফেলার আগে ১ বার ফিঙ্গারপ্রিন্ট যাচাই করুন।"
                                    } else {
                                        "যেকোনো তথ্য বা প্রোফাইল মুছে ফেলার আগে ২ বার ফিঙ্গারপ্রিন্ট যাচাই বাধ্যতামূলক।"
                                    },
                                    fontSize = 11.sp,
                                    color = SlateMuted,
                                    lineHeight = 14.5.sp
                                )
                            }
                        }

                        // ২-ধাপ অগ্রগতি নির্দেশক (শুধু ডাবল ফিঙ্গারপ্রিন্ট মোডে)
                        if (!isSingleStep) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                val step1Done = verifiedStepsCount >= 1
                                Surface(
                                    color = if (step1Done) EmeraldSoft else MaterialTheme.colorScheme.surface,
                                    border = BorderStroke(
                                        1.dp,
                                        if (step1Done) EmeraldGrade else TealPrimary.copy(alpha = 0.5f)
                                    ),
                                    shape = RoundedCornerShape(8.dp),
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                                    ) {
                                        Icon(
                                            imageVector = if (step1Done) Icons.Rounded.CheckCircle else Icons.Rounded.Fingerprint,
                                            contentDescription = null,
                                            tint = if (step1Done) EmeraldGrade else TealPrimary,
                                            modifier = Modifier.size(15.dp)
                                        )
                                        Text(
                                            text = if (step1Done) "১ম ধাপ সম্পন্ন" else "১ম ফিঙ্গারপ্রিন্ট",
                                            fontSize = 11.sp,
                                            fontWeight = FontWeight.SemiBold,
                                            color = if (step1Done) EmeraldGrade else TealDark
                                        )
                                    }
                                }
                                Surface(
                                    color = if (step1Done) RoseBg else MaterialTheme.colorScheme.surface,
                                    border = BorderStroke(
                                        1.dp,
                                        if (step1Done) RoseDanger.copy(alpha = 0.65f) else SlateOutline
                                    ),
                                    shape = RoundedCornerShape(8.dp),
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.Fingerprint,
                                            contentDescription = null,
                                            tint = if (step1Done) RoseDanger else SlateMuted,
                                            modifier = Modifier.size(15.dp)
                                        )
                                        Text(
                                            text = "২য় ফিঙ্গারপ্রিন্ট",
                                            fontSize = 11.sp,
                                            fontWeight = if (step1Done) FontWeight.Bold else FontWeight.Medium,
                                            color = if (step1Done) RoseDanger else SlateMuted
                                        )
                                    }
                                }
                            }
                        }

                        if (verifiedStepsCount == 1) {
                            Surface(
                                color = EmeraldSoft,
                                border = BorderStroke(1.dp, EmeraldGrade.copy(alpha = 0.45f)),
                                shape = RoundedCornerShape(8.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(
                                    text = "১ম যাচাই সম্পন্ন হয়েছে — মুছে ফেলা নিশ্চিত করতে এখন ২য় বার ফিঙ্গারপ্রিন্ট দিন।",
                                    fontSize = 11.5.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = EmeraldGrade,
                                    modifier = Modifier.padding(9.dp),
                                    lineHeight = 15.sp
                                )
                            }
                        } else {
                            Text(
                                text = BiometricResetAuthenticator.deleteAvailabilityHintBn(biometricAvailability),
                                fontSize = 11.5.sp,
                                color = if (biometricAvailability == BiometricAvailability.READY) TealDark else AmberNotice,
                                lineHeight = 16.sp
                            )
                        }

                        authStatusMsg?.let { msg ->
                            Surface(
                                color = if (authStatusIsError) RoseBg else AmberBg,
                                border = BorderStroke(
                                    1.dp,
                                    if (authStatusIsError) RoseDanger.copy(alpha = 0.5f) else AmberBorder
                                ),
                                shape = RoundedCornerShape(8.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(
                                    text = msg,
                                    fontSize = 11.5.sp,
                                    color = if (authStatusIsError) RoseDanger else AmberNotice,
                                    modifier = Modifier.padding(9.dp),
                                    lineHeight = 15.sp
                                )
                            }
                        }

                        if (biometricAvailability == BiometricAvailability.READY) {
                            val currentStepTitle = when {
                                isSingleStep -> "ফিঙ্গারপ্রিন্ট যাচাই"
                                verifiedStepsCount == 0 -> "১ম ফিঙ্গারপ্রিন্ট যাচাই (১/২)"
                                else -> "২য় ফিঙ্গারপ্রিন্ট যাচাই (২/২)"
                            }
                            val btnText = when {
                                isSingleStep -> confirmActionLabel
                                verifiedStepsCount == 0 -> "১ম ফিঙ্গারপ্রিন্ট দিন (১/২)"
                                else -> "২য় ফিঙ্গারপ্রিন্ট দিয়ে মুছুন (২/২)"
                            }
                            Button(
                                onClick = {
                                    authStatusMsg = null
                                    BiometricResetAuthenticator.authenticateWithFingerprint(
                                        context = ctx,
                                        titleBn = currentStepTitle,
                                        subtitleBn = title,
                                        warningDescriptionBn = warningDescription,
                                        useDeviceCredentialFallback = false
                                    ) { res ->
                                        when (res) {
                                            BiometricVerificationResult.Verified -> {
                                                if (!isSingleStep && verifiedStepsCount == 0) {
                                                    verifiedStepsCount = 1
                                                    authStatusMsg = null
                                                    authStatusIsError = false
                                                } else {
                                                    onConfirmedDelete()
                                                    onDismiss()
                                                }
                                            }
                                            BiometricVerificationResult.Cancelled -> {
                                                authStatusIsError = false
                                                authStatusMsg = if (verifiedStepsCount == 1) {
                                                    "২য় ফিঙ্গারপ্রিন্ট বাতিল করা হয়েছে। কোনো তথ্য মুছে ফেলা হয়নি।"
                                                } else {
                                                    "ফিঙ্গারপ্রিন্ট অনুমতি বাতিল করা হয়েছে। কোনো তথ্য মুছে ফেলা হয়নি।"
                                                }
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
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = if (verifiedStepsCount == 1) RoseDanger else TealPrimary
                                ),
                                shape = RoundedCornerShape(10.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(min = 48.dp)
                                    .testTag(confirmButtonTestTag)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Fingerprint,
                                    contentDescription = null,
                                    tint = Color.White,
                                    modifier = Modifier.size(19.dp)
                                )
                                Spacer(Modifier.size(7.dp))
                                Text(
                                    text = btnText,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 12.5.sp,
                                    color = Color.White
                                )
                            }
                        } else {
                            if (biometricAvailability == BiometricAvailability.NONE_ENROLLED) {
                                OutlinedButton(
                                    onClick = {
                                        BiometricResetAuthenticator.openBiometricEnrollSettings(ctx)
                                    },
                                    shape = RoundedCornerShape(10.dp),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .heightIn(min = 48.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Settings,
                                        contentDescription = null,
                                        modifier = Modifier.size(17.dp)
                                    )
                                    Spacer(Modifier.size(6.dp))
                                    Text("সেটিংস থেকে ফিঙ্গারপ্রিন্ট যোগ করুন", fontSize = 12.sp)
                                }
                            }

                            if (hasDeviceLockFallback) {
                                val currentStepTitle = when {
                                    isSingleStep -> "নিরাপত্তা যাচাই"
                                    verifiedStepsCount == 0 -> "১ম নিরাপত্তা যাচাই (১/২)"
                                    else -> "২য় নিরাপত্তা যাচাই (২/২)"
                                }
                                val btnText = when {
                                    isSingleStep -> "ডিভাইস লক দিয়ে মুছুন"
                                    verifiedStepsCount == 0 -> "১ম ডিভাইস লক যাচাই (১/২)"
                                    else -> "২য় যাচাই দিয়ে মুছুন (২/২)"
                                }
                                Button(
                                    onClick = {
                                        authStatusMsg = null
                                        BiometricResetAuthenticator.authenticateWithFingerprint(
                                            context = ctx,
                                            titleBn = currentStepTitle,
                                            subtitleBn = title,
                                            warningDescriptionBn = warningDescription,
                                            useDeviceCredentialFallback = true
                                        ) { res ->
                                            when (res) {
                                                BiometricVerificationResult.Verified -> {
                                                    if (!isSingleStep && verifiedStepsCount == 0) {
                                                        verifiedStepsCount = 1
                                                        authStatusMsg = null
                                                        authStatusIsError = false
                                                    } else {
                                                        onConfirmedDelete()
                                                        onDismiss()
                                                    }
                                                }
                                                BiometricVerificationResult.Cancelled -> {
                                                    authStatusIsError = false
                                                    authStatusMsg = "যাচাই বাতিল করা হয়েছে।"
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
                                                    authStatusIsError = true
                                                    authStatusMsg = res.messageBn
                                                }
                                            }
                                        }
                                    },
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = if (verifiedStepsCount == 1) RoseDanger else TealPrimary
                                    ),
                                    shape = RoundedCornerShape(10.dp),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .heightIn(min = 48.dp)
                                        .testTag(confirmButtonTestTag)
                                ) {
                                    Icon(Icons.Rounded.Lock, contentDescription = null, modifier = Modifier.size(17.dp))
                                    Spacer(Modifier.size(7.dp))
                                    Text(btnText, fontWeight = FontWeight.Bold, fontSize = 12.5.sp)
                                }
                            } else {
                                Surface(
                                    color = AmberBg,
                                    border = BorderStroke(1.dp, AmberBorder),
                                    shape = RoundedCornerShape(10.dp),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Column(
                                        modifier = Modifier.padding(10.dp),
                                        verticalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                                        ) {
                                            Icon(
                                                imageVector = Icons.Rounded.Shield,
                                                contentDescription = null,
                                                tint = AmberNotice,
                                                modifier = Modifier.size(16.dp)
                                            )
                                            Text(
                                                text = when {
                                                    isSingleStep -> "বিকল্প নিরাপত্তা যাচাই"
                                                    verifiedStepsCount == 0 -> "বিকল্প ২-ধাপ নিরাপত্তা যাচাই (১/২)"
                                                    else -> "চূড়ান্ত নিশ্চিতকরণ (২/২)"
                                                },
                                                fontWeight = FontWeight.Bold,
                                                fontSize = 12.sp,
                                                color = AmberNotice
                                            )
                                        }
                                        Text(
                                            text = when {
                                                isSingleStep -> "ডিভাইসে ফিঙ্গারপ্রিন্ট বা স্ক্রিন-লক না থাকায় ইংরেজিতে DELETE লিখুন:"
                                                verifiedStepsCount == 0 -> "ডিভাইসে ফিঙ্গারপ্রিন্ট বা স্ক্রিন-লক না থাকায় ১ম ধাপে ইংরেজিতে DELETE লিখুন:"
                                                else -> "১ম ধাপ সম্পন্ন হয়েছে। স্থায়ীভাবে মুছে ফেলতে নিচের বোতামে ট্যাপ করুন।"
                                            },
                                            fontSize = 11.5.sp,
                                            color = SlateText,
                                            lineHeight = 15.sp
                                        )
                                        if (verifiedStepsCount == 0) {
                                            OutlinedTextField(
                                                value = fallbackTypedConfirm,
                                                onValueChange = { fallbackTypedConfirm = it.trim().uppercase() },
                                                label = { Text("DELETE লিখুন") },
                                                singleLine = true,
                                                modifier = Modifier.fillMaxWidth()
                                            )
                                        }
                                        Button(
                                            onClick = {
                                                if (!isSingleStep && verifiedStepsCount == 0) {
                                                    verifiedStepsCount = 1
                                                } else {
                                                    onConfirmedDelete()
                                                    onDismiss()
                                                }
                                            },
                                            enabled = verifiedStepsCount == 1 || fallbackTypedConfirm == "DELETE",
                                            colors = ButtonDefaults.buttonColors(
                                                containerColor = if (isSingleStep || verifiedStepsCount == 1) RoseDanger else TealPrimary
                                            ),
                                            shape = RoundedCornerShape(10.dp),
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .heightIn(min = 48.dp)
                                                .testTag(confirmButtonTestTag)
                                        ) {
                                            Icon(Icons.Rounded.DeleteForever, contentDescription = null, modifier = Modifier.size(18.dp))
                                            Spacer(Modifier.size(6.dp))
                                            Text(
                                                text = when {
                                                    isSingleStep -> "স্থায়ীভাবে মুছুন"
                                                    verifiedStepsCount == 0 -> "১ম ধাপ নিশ্চিত করুন (১/২)"
                                                    else -> "২য় ধাপে স্থায়ীভাবে মুছুন (২/২)"
                                                },
                                                fontWeight = FontWeight.Bold,
                                                fontSize = 12.5.sp
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {},
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("বাতিল করুন")
            }
        }
    )
}
