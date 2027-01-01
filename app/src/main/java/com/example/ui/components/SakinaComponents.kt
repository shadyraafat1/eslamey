package com.example.ui.components

import android.content.Context
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Login
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.DeleteForever
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.Policy
import androidx.compose.material.icons.rounded.Spa
import androidx.compose.material.icons.rounded.Widgets
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.content.AuthenticContent
import com.example.data.model.MoodType
import com.example.data.model.UserPersona
import com.example.data.model.UserProfile
import com.example.ui.theme.AmiriFontFamily
import kotlin.random.Random

@Composable
fun InAppReminderBanner(
    message: String?,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier
) {
    AnimatedVisibility(
        visible = message != null,
        enter = slideInVertically(initialOffsetY = { -it }) + fadeIn(),
        exit = slideOutVertically(targetOffsetY = { -it }) + fadeOut(),
        modifier = modifier
    ) {
        if (message != null) {
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 8.dp)
                    .testTag("in_app_reminder_banner"),
                shape = RoundedCornerShape(18.dp),
                color = MaterialTheme.colorScheme.secondaryContainer,
                tonalElevation = 6.dp,
                shadowElevation = 4.dp,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.secondary.copy(alpha = 0.35f))
            ) {
                Row(
                    modifier = Modifier.padding(start = 14.dp, top = 8.dp, bottom = 8.dp, end = 4.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Rounded.AutoAwesome,
                        contentDescription = "تذكير لطيف",
                        tint = MaterialTheme.colorScheme.secondary,
                        modifier = Modifier.size(22.dp)
                    )
                    Spacer(Modifier.width(10.dp))
                    Text(
                        text = message,
                        style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium),
                        color = MaterialTheme.colorScheme.onSecondaryContainer,
                        modifier = Modifier.weight(1f)
                    )
                    IconButton(
                        onClick = onDismiss,
                        modifier = Modifier.testTag("dismiss_reminder_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Close,
                            contentDescription = "إغلاق التذكير",
                            tint = MaterialTheme.colorScheme.onSecondaryContainer,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
            }
        }
    }
}

private const val PARENTAL_PREFS = "sakina_parental_lock"
private const val KEY_PARENTAL_PIN = "parent_pin"

@Composable
fun ParentalLockDialog(
    onUnlocked: () -> Unit,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val prefs = remember(context) {
        context.applicationContext.getSharedPreferences(PARENTAL_PREFS, Context.MODE_PRIVATE)
    }
    var savedPin by remember { mutableStateOf(prefs.getString(KEY_PARENTAL_PIN, null)) }
    var isSettingPin by remember { mutableStateOf(false) }
    var newPinInput by remember { mutableStateOf("") }

    // Harder 2-digit × 1-digit challenge (e.g., 14 × 7) when no custom PIN is set
    var numA by remember { mutableIntStateOf(Random.nextInt(12, 20)) }
    var numB by remember { mutableIntStateOf(Random.nextInt(6, 10)) }
    var answerInput by remember { mutableStateOf("") }
    var errorMsg by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        icon = {
            Icon(
                imageVector = Icons.Rounded.Lock,
                contentDescription = "قفل أبوي",
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(28.dp)
            )
        },
        title = {
            Text(
                text = if (isSettingPin) "تعيين رمز قفل أبوي (4 أرقام)" else "القفل الأبوي للوالدين",
                style = MaterialTheme.typography.titleLarge,
                textAlign = TextAlign.Center
            )
        },
        text = {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                if (isSettingPin) {
                    Text(
                        text = "أدخل رمزاً من 4 أرقام يحفظه الوالدان للخروج من وضع الأطفال لاحقاً:",
                        style = MaterialTheme.typography.bodyMedium,
                        textAlign = TextAlign.Center,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    OutlinedTextField(
                        value = newPinInput,
                        onValueChange = {
                            if (it.length <= 4) newPinInput = it.filter { ch -> ch.isDigit() }
                            errorMsg = null
                        },
                        label = { Text("رمز من 4 أرقام") },
                        singleLine = true,
                        visualTransformation = PasswordVisualTransformation(),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                        isError = errorMsg != null,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("parental_pin_setup_input")
                    )
                } else if (!savedPin.isNullOrBlank()) {
                    Text(
                        text = "أدخل الرمز الأبوي المكون من 4 أرقام للخروج من وضع الأطفال أو فتح الإعدادات:",
                        style = MaterialTheme.typography.bodyMedium,
                        textAlign = TextAlign.Center,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    OutlinedTextField(
                        value = answerInput,
                        onValueChange = {
                            if (it.length <= 4) answerInput = it.filter { ch -> ch.isDigit() }
                            errorMsg = null
                        },
                        label = { Text("الرمز الأبوي (4 أرقام)") },
                        singleLine = true,
                        visualTransformation = PasswordVisualTransformation(),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                        isError = errorMsg != null,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("parental_lock_input")
                    )
                } else {
                    Text(
                        text = "لحماية وضع الأطفال، يرجى حل المسألة الحسابية التالية للخروج أو فتح الإعدادات:",
                        style = MaterialTheme.typography.bodyMedium,
                        textAlign = TextAlign.Center,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = MaterialTheme.colorScheme.primaryContainer
                    ) {
                        Text(
                            text = "$numA × $numB = ؟",
                            style = MaterialTheme.typography.headlineMedium,
                            color = MaterialTheme.colorScheme.onPrimaryContainer,
                            modifier = Modifier.padding(horizontal = 24.dp, vertical = 12.dp)
                        )
                    }
                    OutlinedTextField(
                        value = answerInput,
                        onValueChange = {
                            answerInput = it.filter { ch -> ch.isDigit() }
                            errorMsg = null
                        },
                        label = { Text("اكتب الناتج هنا") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        isError = errorMsg != null,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("parental_lock_input")
                    )
                }
                errorMsg?.let { msg ->
                    Text(
                        text = msg,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    if (isSettingPin) {
                        if (newPinInput.length == 4) {
                            prefs.edit().putString(KEY_PARENTAL_PIN, newPinInput).apply()
                            savedPin = newPinInput
                            isSettingPin = false
                            onUnlocked()
                        } else {
                            errorMsg = "يرجى إدخال 4 أرقام بالضبط."
                        }
                    } else if (!savedPin.isNullOrBlank()) {
                        if (answerInput == savedPin) {
                            onUnlocked()
                        } else {
                            errorMsg = "الرمز الأبوي غير صحيح."
                            answerInput = ""
                        }
                    } else {
                        val parsed = answerInput.toIntOrNull()
                        if (parsed == numA * numB) {
                            onUnlocked()
                        } else {
                            errorMsg = "إجابة غير صحيحة، جرّب المسألة الجديدة."
                            numA = Random.nextInt(12, 20)
                            numB = Random.nextInt(6, 10)
                            answerInput = ""
                        }
                    }
                },
                modifier = Modifier.testTag("parental_lock_confirm")
            ) {
                Text(if (isSettingPin) "حفظ الرمز وفتح" else "تأكيد")
            }
        },
        dismissButton = {
            Row {
                if (!isSettingPin && savedPin.isNullOrBlank()) {
                    TextButton(
                        onClick = {
                            val parsed = answerInput.toIntOrNull()
                            if (parsed == numA * numB) {
                                isSettingPin = true
                                errorMsg = null
                            } else {
                                errorMsg = "أجب المسألة أولاً لتعيين رمز خاص للوالدين."
                            }
                        }
                    ) {
                        Text("تعيين رمز PIN")
                    }
                }
                TextButton(onClick = onDismiss) {
                    Text("إلغاء")
                }
            }
        }
    )
}

@Composable
fun PrivacyPolicyDialog(
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        icon = {
            Icon(
                imageVector = Icons.Rounded.Policy,
                contentDescription = "سياسة الخصوصية",
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(28.dp)
            )
        },
        title = {
            Text(
                text = "سياسة الخصوصية وحماية البيانات",
                style = MaterialTheme.typography.titleLarge,
                textAlign = TextAlign.Center
            )
        },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = "تطبيق «سكينة» مجاني بالكامل (صدقة جارية) دون إعلانات أو بيع للبيانات. إليك كيف نحمي خصوصيتك بشفافية:",
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.SemiBold
                )
                Text(
                    text = "١. الاستخدام بدون حساب أو بحساب Google:\nيمكنك استخدام القرآن والأذكار ومواقيت الصلاة والأذان والقبلة ورمضانيات بدون تسجيل دخول. وعند تسجيل الدخول بـ Google تُحفظ صلواتك ووردك وخطتك في حسابك السحابي للمزامنة فقط.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text(
                    text = "٢. الموقع الجغرافي (GPS):\nإذن الموقع اختياري ويُستخدم محلياً على جهازك فقط لحساب مواقيت الصلاة بدقة واتجاه القبلة، ولا يُخزَّن على خوادمنا ولا يُشارك مع أي طرف ثالث.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text(
                    text = "٣. غرفة الفضفضة الموحّدة وحائط الدعوات:\nالمشاركة بهوية مجهولة تماماً دون إظهار اسمك أو بريدك الإلكتروني. وتُخضع المنشورات لفلتر آلي مع إمكانية الإبلاغ والإخفاء الفوري. كما يُمنع وضع الأطفال من الوصول لغرف المجتمع.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text(
                    text = "٤. الملفات الصوتية والتخزين المحلي:\nالتلاوات والأذكار والأذان المحمّلة للاستماع أوفلاين تُحفظ في مساحة جهازك المحلية فقط ولا تُرفع للنسخ الاحتياطي السحابي.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text(
                    text = "٥. حذف حسابك وبياناتك بالكامل:\nيمكنك في أي وقت الضغط على «حذف حسابي وبياناتي نهائياً» من الإعدادات لحذف ملفك وسجل صلواتك ومشاركاتك السحابية وبياناتك المحلية بالكامل.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        },
        confirmButton = {
            Button(onClick = onDismiss) {
                Text("فهمت")
            }
        }
    )
}

@Composable
fun MoodResponseDialog(
    mood: MoodType,
    persona: UserPersona,
    onDismiss: () -> Unit
) {
    val guidance = remember(mood, persona) { AuthenticContent.moodGuidance(mood, persona) }

    AlertDialog(
        onDismissRequest = onDismiss,
        icon = {
            Icon(
                imageVector = Icons.Rounded.Spa,
                contentDescription = "رسالة طمأنينة",
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(30.dp)
            )
        },
        title = {
            Text(
                text = "رسالة لقلبك • ${mood.labelAr}",
                style = MaterialTheme.typography.titleLarge,
                textAlign = TextAlign.Center
            )
        },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(
                    text = guidance.comfortingMessage,
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onSurface
                )

                Card(
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.65f)
                    ),
                    shape = RoundedCornerShape(16.dp)
                ) {
                    Column(modifier = Modifier.padding(14.dp)) {
                        Text(
                            text = guidance.quranVerse,
                            fontFamily = AmiriFontFamily,
                            fontSize = 20.sp,
                            lineHeight = 34.sp,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onPrimaryContainer,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.fillMaxWidth()
                        )
                        Spacer(Modifier.height(6.dp))
                        Text(
                            text = guidance.verseReference,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.8f),
                            textAlign = TextAlign.Center,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }

                Card(
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.surfaceVariant
                    ),
                    shape = RoundedCornerShape(16.dp)
                ) {
                    Column(modifier = Modifier.padding(14.dp)) {
                        Text(
                            text = guidance.sahihHadith,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Spacer(Modifier.height(6.dp))
                        Text(
                            text = guidance.hadithReference,
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                }

                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.6f)
                ) {
                    Column(modifier = Modifier.padding(12.dp)) {
                        Text(
                            text = "خطوة عملية الآن:",
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.onSecondaryContainer
                        )
                        Spacer(Modifier.height(4.dp))
                        Text(
                            text = guidance.gentleStep,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSecondaryContainer
                        )
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = onDismiss,
                modifier = Modifier.testTag("mood_dialog_close")
            ) {
                Text("الحمد لله، اطمأن قلبي")
            }
        }
    )
}

@Composable
fun SettingsDialog(
    profile: UserProfile,
    onSelectPersona: (UserPersona) -> Unit,
    onToggleDarkMode: (Boolean) -> Unit,
    onToggleReminders: (Boolean) -> Unit,
    onOpenPrayerAdhan: () -> Unit,
    onOpenWidgetThemes: () -> Unit,
    onSignOut: () -> Unit,
    onDismiss: () -> Unit,
    isGuestMode: Boolean = false,
    onSignInFromGuest: () -> Unit = {},
    onDeleteAccount: () -> Unit = {}
) {
    val activePersona = profile.personaEnum()
    var showPrivacyDialog by remember { mutableStateOf(false) }
    var showDeleteConfirm by remember { mutableStateOf(false) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = "الإعدادات وتخصيص سكينة",
                style = MaterialTheme.typography.titleLarge
            )
        },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Text(
                    text = "اختر شخصيتك ونظام الألوان:",
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.primary
                )

                UserPersona.entries.forEach { persona ->
                    val selected = persona == activePersona
                    Surface(
                        onClick = { onSelectPersona(persona) },
                        shape = RoundedCornerShape(16.dp),
                        color = if (selected) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceVariant,
                        border = if (selected) BorderStroke(1.5.dp, MaterialTheme.colorScheme.primary) else null,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("settings_persona_${persona.name.lowercase()}")
                    ) {
                        Column(modifier = Modifier.padding(12.dp)) {
                            Text(
                                text = persona.labelAr,
                                style = MaterialTheme.typography.titleMedium,
                                color = if (selected) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = persona.subtitleAr,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }

                HorizontalDivider()

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Rounded.DarkMode,
                            contentDescription = "الوضع الليلي",
                            tint = MaterialTheme.colorScheme.primary
                        )
                        Spacer(Modifier.width(10.dp))
                        Text("الوضع الليلي (Dark Mode)", style = MaterialTheme.typography.bodyLarge)
                    }
                    Switch(
                        checked = profile.darkMode,
                        onCheckedChange = onToggleDarkMode,
                        modifier = Modifier.testTag("settings_dark_mode_switch")
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.NotificationsActive,
                            contentDescription = "التنبيهات اللطيفة",
                            tint = MaterialTheme.colorScheme.primary
                        )
                        Spacer(Modifier.width(10.dp))
                        Text("تنبيهات الاستغفار داخل التطبيق", style = MaterialTheme.typography.bodyMedium)
                    }
                    Switch(
                        checked = profile.remindersEnabled,
                        onCheckedChange = onToggleReminders,
                        modifier = Modifier.testTag("settings_reminders_switch")
                    )
                }

                Button(
                    onClick = onOpenPrayerAdhan,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("settings_open_prayer_adhan")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.NotificationsActive,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(Modifier.width(8.dp))
                    Text("إعدادات الأذان والمؤذن وتنبيه «صلِّ على محمد»")
                }

                OutlinedButton(
                    onClick = onOpenWidgetThemes,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("settings_open_widget_themes")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Widgets,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(Modifier.width(8.dp))
                    Text("ويدجت الشاشة الرئيسية (ليكود وأويل جلاس)")
                }

                OutlinedButton(
                    onClick = { showPrivacyDialog = true },
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("settings_privacy_policy_button")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Policy,
                        contentDescription = "سياسة الخصوصية",
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(Modifier.width(8.dp))
                    Text("سياسة الخصوصية وحماية البيانات")
                }

                HorizontalDivider()

                if (isGuestMode) {
                    Button(
                        onClick = onSignInFromGuest,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("settings_guest_sign_in_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.Login,
                            contentDescription = "تسجيل الدخول",
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(Modifier.width(8.dp))
                        Text("تسجيل الدخول بـ Google للمزامنة والمجتمع")
                    }
                } else {
                    OutlinedButton(
                        onClick = onSignOut,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("settings_sign_out_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.Logout,
                            contentDescription = "تسجيل الخروج",
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(Modifier.width(8.dp))
                        Text("تسجيل الخروج من الحساب")
                    }

                    TextButton(
                        onClick = { showDeleteConfirm = true },
                        colors = ButtonDefaults.textButtonColors(
                            contentColor = MaterialTheme.colorScheme.error
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("settings_delete_account_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.DeleteForever,
                            contentDescription = "حذف الحساب",
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(Modifier.width(6.dp))
                        Text("حذف حسابي وبياناتي نهائياً")
                    }
                }
            }
        },
        confirmButton = {
            Button(onClick = onDismiss) {
                Text("تم")
            }
        }
    )

    if (showPrivacyDialog) {
        PrivacyPolicyDialog(onDismiss = { showPrivacyDialog = false })
    }

    if (showDeleteConfirm) {
        AlertDialog(
            onDismissRequest = { showDeleteConfirm = false },
            icon = {
                Icon(
                    imageVector = Icons.Rounded.DeleteForever,
                    contentDescription = "تأكيد حذف الحساب",
                    tint = MaterialTheme.colorScheme.error
                )
            },
            title = { Text("تأكيد حذف الحساب نهائياً") },
            text = {
                Text(
                    text = "سيتم حذف ملفك الشخصي وسجل صلواتك ومشاركاتك السحابية وبياناتك المحلية على هذا الجهاز نهائياً دون إمكانية التراجع. هل أنت متأكد؟",
                    style = MaterialTheme.typography.bodyMedium
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        showDeleteConfirm = false
                        onDeleteAccount()
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.error,
                        contentColor = MaterialTheme.colorScheme.onError
                    ),
                    modifier = Modifier.testTag("confirm_delete_account_button")
                ) {
                    Text("نعم، احذف نهائياً")
                }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteConfirm = false }) {
                    Text("تراجع")
                }
            }
        )
    }
}
