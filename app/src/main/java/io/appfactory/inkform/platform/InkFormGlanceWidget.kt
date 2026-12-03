package io.appfactory.inkform.platform

import android.content.Context
import android.content.Intent
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.glance.GlanceId
import androidx.glance.GlanceModifier
import androidx.glance.GlanceTheme
import androidx.glance.action.clickable
import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.GlanceAppWidgetReceiver
import androidx.glance.appwidget.action.actionStartActivity
import androidx.glance.appwidget.cornerRadius
import androidx.glance.appwidget.provideContent
import androidx.glance.background
import androidx.glance.color.ColorProvider
import androidx.glance.layout.Alignment
import androidx.glance.layout.Column
import androidx.glance.layout.Row
import androidx.glance.layout.Spacer
import androidx.glance.layout.fillMaxSize
import androidx.glance.layout.fillMaxWidth
import androidx.glance.layout.height
import androidx.glance.layout.padding
import androidx.glance.layout.width
import androidx.glance.text.FontWeight
import androidx.glance.text.Text
import androidx.glance.text.TextStyle
import io.appfactory.inkform.InkFormApplication
import io.appfactory.inkform.MainActivity
import io.appfactory.inkform.R
import io.appfactory.inkform.domain.model.FormStatus
import kotlinx.coroutines.flow.first

private data class WidgetDeskSummary(
    val totalDocs: Int = 0,
    val signedDocs: Int = 0,
    val latestTitle: String? = null,
)

class InkFormWidgetReceiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = InkFormGlanceWidget()
}

class InkFormGlanceWidget : GlanceAppWidget() {
    override suspend fun provideGlance(
        context: Context,
        id: GlanceId,
    ) {
        val summary = loadDeskSummary(context)
        provideContent {
            GlanceTheme {
                InkFormWidgetContent(context = context, summary = summary)
            }
        }
    }

    private suspend fun loadDeskSummary(context: Context): WidgetDeskSummary {
        val docs =
            runCatching {
                val app = context.applicationContext as? InkFormApplication
                app?.container?.database?.formDocumentDao()?.observeAll()?.first().orEmpty()
            }.getOrDefault(emptyList())
        return WidgetDeskSummary(
            totalDocs = docs.size,
            signedDocs = docs.count { it.status == FormStatus.SIGNED.name },
            latestTitle = docs.firstOrNull()?.title,
        )
    }
}

@Composable
private fun InkFormWidgetContent(
    context: Context,
    summary: WidgetDeskSummary,
) {
    val bgColor = ColorProvider(day = Color(0xFFFBF9F4), night = Color(0xFF171C24))
    val titleColor = ColorProvider(day = Color(0xFF1D3557), night = Color(0xFF8EB4E6))
    val bodyColor = ColorProvider(day = Color(0xFF4E5561), night = Color(0xFFB7BFC9))
    val primaryBg = ColorProvider(day = Color(0xFF1D3557), night = Color(0xFF8EB4E6))
    val primaryFg = ColorProvider(day = Color(0xFFFFFFFF), night = Color(0xFF0A1D36))
    val accentBg = ColorProvider(day = Color(0xFFF7E8C8), night = Color(0xFF4A3309))
    val accentFg = ColorProvider(day = Color(0xFF3D2703), night = Color(0xFFFCE8BC))

    val subtitleText =
        when {
            summary.totalDocs > 0 && summary.latestTitle != null ->
                context.getString(
                    R.string.widget_subtitle_count_format,
                    summary.signedDocs,
                    summary.totalDocs,
                    summary.latestTitle,
                )
            else -> context.getString(R.string.widget_subtitle_empty)
        }

    Column(
        modifier =
        GlanceModifier
            .fillMaxSize()
            .background(bgColor)
            .padding(14.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = context.getString(R.string.widget_title),
            style =
            TextStyle(
                color = titleColor,
                fontSize = 16.sp,
                fontWeight = FontWeight.Bold,
            ),
        )
        Spacer(modifier = GlanceModifier.height(4.dp))
        Text(
            text = subtitleText,
            maxLines = 1,
            style = TextStyle(color = bodyColor, fontSize = 11.sp),
        )
        Spacer(modifier = GlanceModifier.height(10.dp))
        Row(modifier = GlanceModifier.fillMaxWidth()) {
            WidgetLaunchButton(
                label = context.getString(R.string.widget_btn_snap),
                bg = primaryBg,
                fg = primaryFg,
                intent = buildLaunchIntent(context, ACTION_SNAP_FORM),
                modifier = GlanceModifier.defaultWeight(),
            )
            Spacer(modifier = GlanceModifier.width(8.dp))
            WidgetLaunchButton(
                label = context.getString(R.string.widget_btn_sign_last),
                bg = accentBg,
                fg = accentFg,
                intent = buildLaunchIntent(context, ACTION_SIGN_LAST),
                modifier = GlanceModifier.defaultWeight(),
            )
        }
    }
}

@Composable
private fun WidgetLaunchButton(
    label: String,
    bg: androidx.glance.unit.ColorProvider,
    fg: androidx.glance.unit.ColorProvider,
    intent: Intent,
    modifier: GlanceModifier = GlanceModifier,
) {
    Column(
        modifier =
        modifier
            .height(48.dp)
            .cornerRadius(12.dp)
            .background(bg)
            .clickable(actionStartActivity(intent))
            .padding(horizontal = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(
            text = label,
            style = TextStyle(color = fg, fontSize = 12.sp, fontWeight = FontWeight.Medium),
        )
    }
}

private fun buildLaunchIntent(
    context: Context,
    actionName: String,
): Intent = Intent(context, MainActivity::class.java).apply {
    action = actionName
    flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
}

const val ACTION_SNAP_FORM = "io.appfactory.inkform.action.SNAP_FORM"
const val ACTION_SIGN_LAST = "io.appfactory.inkform.action.SIGN_LAST"
const val ACTION_PROFILES = "io.appfactory.inkform.action.PROFILES"
