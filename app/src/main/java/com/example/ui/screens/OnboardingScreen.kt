package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.ChildCare
import androidx.compose.material.icons.rounded.Mosque
import androidx.compose.material.icons.rounded.Spa
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.data.model.UserPersona
import com.example.ui.theme.AmiriFontFamily
import com.example.ui.theme.EmeraldDeep
import com.example.ui.theme.GoldChampagne
import com.example.ui.theme.KidsAmber
import com.example.ui.theme.KidsTeal
import com.example.ui.theme.PeachChampagne
import com.example.ui.theme.RoseDusty
import com.example.ui.theme.SakinaTheme

@Composable
fun OnboardingScreen(
    onComplete: (UserPersona) -> Unit
) {
    var selectedPersona by remember { mutableStateOf(UserPersona.YOUTH) }

    SakinaTheme(persona = selectedPersona, darkTheme = false) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(MaterialTheme.colorScheme.background)
                .safeDrawingPadding(),
            contentAlignment = Alignment.Center
        ) {
            Column(
                modifier = Modifier
                    .widthIn(max = 540.dp)
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 22.dp, vertical = 24.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    text = "أهلاً بك في سكينة",
                    fontFamily = AmiriFontFamily,
                    style = MaterialTheme.typography.displayMedium,
                    color = MaterialTheme.colorScheme.primary
                )
                Spacer(Modifier.height(6.dp))
                Text(
                    text = "اختر فئتك ليُصمم التطبيق بالكامل بالألوان وأسلوب الخطاب والمحتوى المناسب لك (يمكنك التغيير لاحقاً من الإعدادات)",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center
                )

                Spacer(Modifier.height(24.dp))

                PersonaChoiceCard(
                    persona = UserPersona.YOUTH,
                    icon = Icons.Rounded.Mosque,
                    accentPrimary = EmeraldDeep,
                    accentSecondary = GoldChampagne,
                    description = "ثيم زمردي داكن مع لمسات ذهبية، خطاب شبابي محفّز، نصائح عملية وتشجيع على صلاة الجماعة، وغرفة فضفضة موحّدة بهوية مجهولة تماماً.",
                    selected = selectedPersona == UserPersona.YOUTH,
                    onClick = { selectedPersona = UserPersona.YOUTH }
                )

                Spacer(Modifier.height(14.dp))

                PersonaChoiceCard(
                    persona = UserPersona.GIRL,
                    icon = Icons.Rounded.Spa,
                    accentPrimary = RoseDusty,
                    accentSecondary = PeachChampagne,
                    description = "ثيم باستيل دافئ وراقٍ، خطاب لطيف ومحبب بأسلوب السُنة النبوية والترغيب في الحياء والحجاب، وغرفة فضفضة موحّدة بهوية مجهولة تماماً.",
                    selected = selectedPersona == UserPersona.GIRL,
                    onClick = { selectedPersona = UserPersona.GIRL }
                )

                Spacer(Modifier.height(14.dp))

                PersonaChoiceCard(
                    persona = UserPersona.KIDS,
                    icon = Icons.Rounded.ChildCare,
                    accentPrimary = KidsTeal,
                    accentSecondary = KidsAmber,
                    description = "ثيم مبهج ورسومات لطيفة، قصص الأنبياء المبسطة، شجرة الحسنات التفاعلية التي تكبر وتزهر بالصلاة والذكر، مع قفل أبوي لحماية الأطفال.",
                    selected = selectedPersona == UserPersona.KIDS,
                    onClick = { selectedPersona = UserPersona.KIDS }
                )

                Spacer(Modifier.height(28.dp))

                Button(
                    onClick = { onComplete(selectedPersona) },
                    shape = RoundedCornerShape(18.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(54.dp)
                        .testTag("onboarding_continue_button")
                ) {
                    Text(
                        text = "ابدأ رحلتك بوضع «${selectedPersona.labelAr}»",
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
                    )
                }
            }
        }
    }
}

@Composable
private fun PersonaChoiceCard(
    persona: UserPersona,
    icon: ImageVector,
    accentPrimary: Color,
    accentSecondary: Color,
    description: String,
    selected: Boolean,
    onClick: () -> Unit
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(22.dp),
        color = if (selected) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f) else MaterialTheme.colorScheme.surface,
        tonalElevation = if (selected) 4.dp else 1.dp,
        border = BorderStroke(
            width = if (selected) 2.dp else 1.dp,
            color = if (selected) accentPrimary else MaterialTheme.colorScheme.outline.copy(alpha = 0.5f)
        ),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("onboarding_persona_${persona.name.lowercase()}")
    ) {
        Column(modifier = Modifier.padding(18.dp)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth()
            ) {
                Box(
                    modifier = Modifier
                        .size(48.dp)
                        .clip(CircleShape)
                        .background(accentPrimary.copy(alpha = 0.14f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = icon,
                        contentDescription = persona.labelAr,
                        tint = accentPrimary,
                        modifier = Modifier.size(26.dp)
                    )
                }
                Spacer(Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = persona.labelAr,
                        style = MaterialTheme.typography.titleLarge,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(12.dp)
                                .clip(CircleShape)
                                .background(accentPrimary)
                        )
                        Box(
                            modifier = Modifier
                                .size(12.dp)
                                .clip(CircleShape)
                                .background(accentSecondary)
                        )
                    }
                }
                if (selected) {
                    Icon(
                        imageVector = Icons.Rounded.CheckCircle,
                        contentDescription = "محدد",
                        tint = accentPrimary,
                        modifier = Modifier.size(26.dp)
                    )
                }
            }
            Spacer(Modifier.height(10.dp))
            Text(
                text = description,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}
