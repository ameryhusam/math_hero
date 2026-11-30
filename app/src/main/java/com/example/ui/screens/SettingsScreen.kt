package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.EditNote
import androidx.compose.material.icons.rounded.GridView
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.School
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.domain.AppUserMode
import com.example.ui.HomeUiState
import com.example.ui.theme.EmeraldFast
import com.example.ui.theme.AppContentWidth
import java.util.Locale
import kotlin.math.roundToInt

@Composable
fun SettingsScreen(
    state: HomeUiState,
    onUpdateUserMode: (AppUserMode) -> Unit,
    onUpdatePassThreshold: (Int) -> Unit,
    onUpdateDelayThresholdMs: (Long) -> Unit,
    onUpdateHandwritingMarginMs: (Long) -> Unit,
    onUpdateAutoSubmit: (Boolean) -> Unit,
    onUpdateArabicNumerals: (Boolean) -> Unit,
    onUpdateContinuousVoice: (Boolean) -> Unit,
    onUpdateExcludeTableOne: (Boolean) -> Unit,
    onUpdateTenPerPage: (Boolean) -> Unit,
    onUpdateBalloonMaxCount: (Int) -> Unit,
    onUpdateStageConfig: (Int, Int, Int) -> Unit,
    onBack: () -> Unit,
) {

    val marginSec = state.handwritingMarginMs / 1000f
    val oralTarget3 = (state.stage3Seconds.toFloat() - state.stage3Questions * marginSec)
        .roundToInt().coerceAtLeast(10)
    val oralPerQ3 = oralTarget3.toFloat() / state.stage3Questions.coerceAtLeast(1)

    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(MaterialTheme.colorScheme.background)
                .windowInsetsPadding(WindowInsets.statusBars)
                .windowInsetsPadding(WindowInsets.navigationBars),
            contentAlignment = Alignment.TopCenter,
        ) {
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .widthIn(max = AppContentWidth.standard),
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                item {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        IconButton(
                            onClick = onBack,
                            modifier = Modifier.testTag("settings_back_button"),
                        ) {
                            Icon(
                                Icons.AutoMirrored.Rounded.ArrowBack,
                                contentDescription = stringResource(R.string.btn_back),
                            )
                        }
                        Spacer(Modifier.width(4.dp))
                        Text(
                            text = stringResource(R.string.nav_settings),
                            style = MaterialTheme.typography.titleLarge,
                        )
                    }
                }

                // Dual Operating Mode Switcher (Student vs Teacher/Supervisor)
                item {
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(20.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.35f)),
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Text(
                                text = "وضع استخدام التطبيق",
                                style = MaterialTheme.typography.titleMedium,
                            )
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                FilterChip(
                                    selected = state.userMode == AppUserMode.STUDENT,
                                    onClick = { onUpdateUserMode(AppUserMode.STUDENT) },
                                    leadingIcon = { Icon(Icons.Rounded.Person, contentDescription = null) },
                                    label = { Text(AppUserMode.STUDENT.arabicTitle) },
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("settings_mode_student"),
                                )
                                FilterChip(
                                    selected = state.userMode == AppUserMode.TEACHER,
                                    onClick = { onUpdateUserMode(AppUserMode.TEACHER) },
                                    leadingIcon = { Icon(Icons.Rounded.School, contentDescription = null) },
                                    label = { Text(AppUserMode.TEACHER.arabicTitle) },
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("settings_mode_teacher"),
                                )
                            }
                            Text(
                                text = state.userMode.arabicSubtitle,
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                }

                // Customizable Question Count & Duration per Stage (Teacher Mode) or Banner (Student Mode)
                if (state.userMode == AppUserMode.TEACHER) {
                    item {
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(20.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.35f)),
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Rounded.Timer, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                                Spacer(Modifier.width(6.dp))
                                Text(
                                    text = "تخصيص عدد المسائل والتوقيت لكل مرحلة",
                                    style = MaterialTheme.typography.titleMedium,
                                )
                            }

                            StageConfigBlock(
                                title = "المرحلة الأولى",
                                questions = state.stage1Questions,
                                seconds = state.stage1Seconds,
                                qRange = 5f..30f,
                                onUpdate = { q, s -> onUpdateStageConfig(1, q, s) },
                            )
                            HorizontalDivider()
                            StageConfigBlock(
                                title = "المرحلة الثانية",
                                questions = state.stage2Questions,
                                seconds = state.stage2Seconds,
                                qRange = 10f..40f,
                                onUpdate = { q, s -> onUpdateStageConfig(2, q, s) },
                            )
                            HorizontalDivider()
                            StageConfigBlock(
                                title = "المرحلة الثالثة",
                                questions = state.stage3Questions,
                                seconds = state.stage3Seconds,
                                qRange = 15f..60f,
                                onUpdate = { q, s -> onUpdateStageConfig(3, q, s) },
                            )
                        }
                    }
                }
                } else {
                    item {
                        Card(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(18.dp),
                            colors = CardDefaults.cardColors(
                                containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f),
                            ),
                        ) {
                            Column(
                                modifier = Modifier.padding(14.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                Text(
                                    text = "إعدادات المسابقة محمية في وضع الطالب",
                                    style = MaterialTheme.typography.titleMedium,
                                )
                                Text(
                                    text = "تغيير عدد الأسئلة، التوقيت، وحد التأهل متاح في وضع المعلم / المشرف.",
                                    style = MaterialTheme.typography.bodyMedium,
                                )
                                Button(
                                    onClick = { onUpdateUserMode(AppUserMode.TEACHER) },
                                    modifier = Modifier.testTag("settings_unlock_teacher_button"),
                                ) {
                                    Text("التبديل إلى وضع المعلم / المشرف")
                                }
                            }
                        }
                    }
                }

                // Paper-vs-Oral Handwriting Margin Calibration Card
                item {
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(20.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Rounded.EditNote, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                                Spacer(Modifier.width(6.dp))
                                Text(
                                    text = "معايرة فارق وقت الكتابة الورقية",
                                    style = MaterialTheme.typography.titleMedium,
                                )
                            }
                            Text(
                                text = String.format(
                                    Locale.US,
                                    "هامش كتابة الإجابة على الورق: %.1f ثانية لكل مسألة",
                                    marginSec,
                                ),
                                style = MaterialTheme.typography.bodyLarge,
                                fontWeight = FontWeight.SemiBold,
                            )
                            Slider(
                                value = marginSec,
                                onValueChange = { value ->
                                    onUpdateHandwritingMarginMs((value * 1000f).roundToInt().toLong())
                                },
                                valueRange = 0.4f..1.5f,
                                steps = 10,
                                modifier = Modifier.testTag("handwriting_margin_slider"),
                            )
                            Surface(
                                color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f),
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                Text(
                                    text = String.format(
                                        Locale.US,
                                        "بناءً على هذا الهامش: لإنجاز %d مسألة كتابية في %dث، يجب حلّها شفهياً خلال %dث (%.2f ث/مسألة)!",
                                        state.stage3Questions,
                                        state.stage3Seconds,
                                        oralTarget3,
                                        oralPerQ3,
                                    ),
                                    style = MaterialTheme.typography.bodyMedium,
                                    modifier = Modifier.padding(10.dp),
                                )
                            }
                        }
                    }
                }

                // Layout & Training Scope
                item {
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(20.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Rounded.GridView, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                                Spacer(Modifier.width(6.dp))
                                Text(
                                    text = "طريقة العرض ونطاق الجداول",
                                    style = MaterialTheme.typography.titleMedium,
                                )
                            }

                            SettingsSwitchRow(
                                title = "عرض 10 مسائل في كل صفحة",
                                subtitle = "يعرض ورقة من 10 مسائل معاً لتوفير وقت الانتقال وحل الاختبار بسرعة",
                                checked = state.tenPerPageEnabled,
                                testTag = "switch_ten_per_page",
                                onCheckedChange = onUpdateTenPerPage,
                            )

                            HorizontalDivider()

                            SettingsSwitchRow(
                                title = "إهمال جدول 1 والبدء من جدول 2",
                                subtitle = "يركز التدريب والاختبارات على جداول 2 إلى 12 دون إضاعة الوقت في جدول 1",
                                checked = state.excludeTableOneInTraining,
                                testTag = "switch_exclude_table_one",
                                onCheckedChange = onUpdateExcludeTableOne,
                            )

                            HorizontalDivider()

                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("balloon_count_setting_section"),
                                verticalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                Text(
                                    text = "عدد البالونات الظاهرة دفعة واحدة",
                                    style = MaterialTheme.typography.titleMedium,
                                )
                                Text(
                                    text = "حدّد عدد البالونات التي تنطلق معاً في سماء اللعبة (${state.balloonMaxCount} بالونات حالياً)",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                ) {
                                    (com.example.data.PythagorasRepository.MIN_BALLOON_MAX_COUNT..
                                        com.example.data.PythagorasRepository.MAX_BALLOON_MAX_COUNT).forEach { count ->
                                        FilterChip(
                                            selected = state.balloonMaxCount == count,
                                            onClick = { onUpdateBalloonMaxCount(count) },
                                            label = {
                                                Text(
                                                    text = if (state.arabicNumeralsEnabled) {
                                                        com.example.domain.toArabicDigits(count.toString())
                                                    } else {
                                                        count.toString()
                                                    },
                                                    fontWeight = FontWeight.Bold,
                                                )
                                            },
                                            modifier = Modifier
                                                .weight(1f)
                                                .testTag("balloon_count_chip_$count"),
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                // Qualification & Delay Thresholds
                item {
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(20.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Rounded.Speed, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                                Spacer(Modifier.width(6.dp))
                                Text(
                                    text = "معايير التأهل ورصد البطء",
                                    style = MaterialTheme.typography.titleMedium,
                                )
                            }

                            Column {
                                Text(
                                    text = "حد التأهل للمرحلة: ${state.passThresholdPercent}%",
                                    style = MaterialTheme.typography.bodyLarge,
                                )
                                Slider(
                                    value = state.passThresholdPercent.toFloat(),
                                    onValueChange = { onUpdatePassThreshold(it.roundToInt()) },
                                    valueRange = 70f..100f,
                                    steps = 5,
                                    modifier = Modifier.testTag("pass_threshold_slider"),
                                )
                            }

                            HorizontalDivider()

                            Column {
                                val delaySec = state.delayThresholdMs / 1000f
                                Text(
                                    text = String.format(Locale.US, "حد البطء في التذكر: %.1f ثانية", delaySec),
                                    style = MaterialTheme.typography.bodyLarge,
                                )
                                Slider(
                                    value = delaySec,
                                    onValueChange = { onUpdateDelayThresholdMs((it * 1000f).roundToInt().toLong()) },
                                    valueRange = 2.0f..6.0f,
                                    steps = 7,
                                    modifier = Modifier.testTag("delay_threshold_slider"),
                                )
                            }
                        }
                    }
                }

                // Input & Voice Preferences
                item {
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(20.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Rounded.Mic, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                                Spacer(Modifier.width(6.dp))
                                Text(
                                    text = "تفضيلات الإدخال والصوت",
                                    style = MaterialTheme.typography.titleMedium,
                                )
                            }

                            SettingsSwitchRow(
                                title = "لوحة أرقام عربية (٠ ١ ٢ ٣ ...)",
                                subtitle = "عرض الأرقام العربية على لوحة الاختبار الكتابي بدلاً من لوحة الهاتف",
                                checked = state.arabicNumeralsEnabled,
                                testTag = "switch_arabic_numerals",
                                onCheckedChange = onUpdateArabicNumerals,
                            )

                            HorizontalDivider()

                            SettingsSwitchRow(
                                title = "تأكيد تلقائي عند اكتمال الرقم",
                                subtitle = "يرسل الإجابة فوراً بمجرد كتابة عدد خانات الناتج لتسريع الحل",
                                checked = state.autoSubmitEnabled,
                                testTag = "switch_auto_submit",
                                onCheckedChange = onUpdateAutoSubmit,
                            )

                            HorizontalDivider()

                            SettingsSwitchRow(
                                title = "استماع صوتي متواصل في الاختبار الشفهي",
                                subtitle = "ينتقل للاستماع للسؤال التالي تلقائياً فور الإجابة",
                                checked = state.continuousVoiceEnabled,
                                testTag = "switch_continuous_voice",
                                onCheckedChange = onUpdateContinuousVoice,
                            )
                        }
                    }
                }

                // Permanent Student Evaluation Record Protection
                item {
                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("student_records_protected_card"),
                        shape = RoundedCornerShape(18.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        border = BorderStroke(1.dp, EmeraldFast.copy(alpha = 0.45f)),
                    ) {
                        Row(
                            modifier = Modifier.padding(14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Icon(Icons.Rounded.Lock, contentDescription = null, tint = EmeraldFast)
                            Spacer(Modifier.width(10.dp))
                            Text(
                                text = "سجلات تقييم الطالب محفوظة بشكل دائم ولا يمكن مسحها أو حذفها.",
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.SemiBold,
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun StageConfigBlock(
    title: String,
    questions: Int,
    seconds: Int,
    qRange: ClosedFloatingPointRange<Float>,
    onUpdate: (Int, Int) -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Text(title, style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.primary)
            Text("$questions مسألة • $seconds ثانية", style = MaterialTheme.typography.labelLarge)
        }
        Text("عدد المسائل: $questions", style = MaterialTheme.typography.bodyMedium)
        Slider(
            value = questions.toFloat(),
            onValueChange = { onUpdate(it.roundToInt(), seconds) },
            valueRange = qRange,
        )
        Text("التوقيت: $seconds ثانية", style = MaterialTheme.typography.bodyMedium)
        Slider(
            value = seconds.toFloat(),
            onValueChange = { onUpdate(questions, it.roundToInt()) },
            valueRange = 20f..180f,
            steps = 15,
        )
    }
}

@Composable
private fun SettingsSwitchRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    testTag: String,
    onCheckedChange: (Boolean) -> Unit,
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
            Text(text = title, style = MaterialTheme.typography.titleMedium)
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            modifier = Modifier.testTag(testTag),
        )
    }
}
