package com.example.ui.screens

import androidx.activity.compose.BackHandler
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ArrowBack
import androidx.compose.material.icons.rounded.AutoStories
import androidx.compose.material.icons.rounded.Create
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.Forum
import androidx.compose.material.icons.rounded.RateReview
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.model.UserProfile
import kotlin.math.max

@Composable
fun AchievementsScreen(
    profile: UserProfile?,
    isGuestMode: Boolean,
    onBack: () -> Unit
) {
    BackHandler(onBack = onBack)
    val points = max(0L, profile?.points ?: 0L)
    val level = (points / 100L) + 1L
    val currentLevelPoints = points % 100L
    val nextLevelAt = 100L
    val progress = currentLevelPoints.toFloat() / nextLevelAt.toFloat()
    val milestones = listOf(100L, 250L, 500L, 1000L)

    Column(
        modifier = Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = onBack) {
                Icon(Icons.Rounded.ArrowBack, contentDescription = "رجوع")
            }
            Column(modifier = Modifier.weight(1f)) {
                Text("إنجازاتي", style = MaterialTheme.typography.headlineSmall, color = MaterialTheme.colorScheme.primary)
                Text("مسارك في القراءة والكتابة داخل متن", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            Icon(Icons.Rounded.EmojiEvents, contentDescription = null, tint = MaterialTheme.colorScheme.tertiary)
        }
        HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.35f))
        androidx.compose.foundation.lazy.LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = androidx.compose.foundation.layout.PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(18.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                ) {
                    Column(modifier = Modifier.fillMaxWidth().padding(20.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text("رصيد الخبرة", style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.secondary)
                        Row(verticalAlignment = Alignment.Bottom, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text(points.toString(), style = MaterialTheme.typography.displayMedium, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
                            Text("XP", style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.tertiary, modifier = Modifier.padding(bottom = 8.dp))
                        }
                        Text("المستوى $level", style = MaterialTheme.typography.titleLarge)
                        androidx.compose.material3.LinearProgressIndicator(
                            progress = { progress },
                            modifier = Modifier.fillMaxWidth().height(8.dp),
                            color = MaterialTheme.colorScheme.tertiary,
                            trackColor = MaterialTheme.colorScheme.surfaceVariant
                        )
                        Text("$currentLevelPoints من 100 XP نحو المستوى التالي", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        if (isGuestMode) {
                            Text("أنت في وضع الضيف؛ لا تُحفظ نقاطك في قائمة الصدارة السحابية.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.secondary)
                        }
                    }
                }
            }
            item {
                Text("أثر نشاطك", style = MaterialTheme.typography.titleLarge, color = MaterialTheme.colorScheme.primary)
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    StatTile("الفصول المقروءة", (profile?.chaptersRead ?: 0L).toString(), Modifier.weight(1f))
                    StatTile("الكلمات المكتوبة", (profile?.wordsWritten ?: 0L).toString(), Modifier.weight(1f))
                }
            }
            item {
                Text("كيف تجمع نقاط الخبرة؟", style = MaterialTheme.typography.titleLarge, color = MaterialTheme.colorScheme.primary)
            }
            item { RewardRule(Icons.Rounded.AutoStories, "القراءة الواعية", "10 XP عند إكمال قراءة فصل واحتساب تقدّمك.") }
            item { RewardRule(Icons.Rounded.Create, "الكتابة", "تُحتسب نقاط عند حفظ نص جديد؛ المعدّل الحالي نقطة تقريباً لكل 12 كلمة.") }
            item { RewardRule(Icons.Rounded.RateReview, "المراجعات", "1 XP عند نشر مراجعة جديدة.") }
            item { RewardRule(Icons.Rounded.Forum, "المشاركة المجتمعية", "1 XP عند إرسال رسالة في مجتمع.") }
            item {
                Text("محطات الإنجاز", style = MaterialTheme.typography.titleLarge, color = MaterialTheme.colorScheme.primary)
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    milestones.forEachIndexed { index, threshold ->
                        val reached = points >= threshold
                        Row(
                            modifier = Modifier.fillMaxWidth().background(MaterialTheme.colorScheme.surface, RoundedCornerShape(12.dp)).padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(Icons.Rounded.EmojiEvents, contentDescription = null, tint = if (reached) MaterialTheme.colorScheme.tertiary else MaterialTheme.colorScheme.onSurfaceVariant)
                            Column(modifier = Modifier.weight(1f).padding(start = 10.dp)) {
                                Text(listOf("بداية الرحلة", "قارئ مواظب", "صاحب أثر", "قلم راسخ")[index], fontWeight = FontWeight.SemiBold)
                                Text("$threshold XP", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            Text(if (reached) "مكتمل" else "لم يُفتح بعد", style = MaterialTheme.typography.labelSmall, color = if (reached) MaterialTheme.colorScheme.tertiary else MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                }
            }
            item {
                Text("ملاحظة: الرصيد المعروض هو إجمالي النقاط المسجّلة حالياً. لا يتوفر بعد سجلّ تفصيلي لكل عملية كسب، كما أن اعتماد النقاط يحتاج إلى نقل الاحتساب النهائي إلى الخادم قبل إطلاق المنافسة العامة.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
    }
}

@Composable
private fun StatTile(label: String, value: String, modifier: Modifier = Modifier) {
    Card(modifier = modifier, colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)) {
        Column(modifier = Modifier.fillMaxWidth().padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(value, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
            Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

@Composable
private fun RewardRule(icon: androidx.compose.ui.graphics.vector.ImageVector, title: String, description: String) {
    Row(modifier = Modifier.fillMaxWidth().background(MaterialTheme.colorScheme.surface, RoundedCornerShape(12.dp)).padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
        Icon(icon, contentDescription = null, tint = MaterialTheme.colorScheme.tertiary)
        Spacer(Modifier.padding(4.dp))
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
            Text(title, fontWeight = FontWeight.SemiBold)
            Text(description, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}
