package com.bisheed.nexuana.widget

import android.content.ComponentName
import android.content.Context
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.glance.GlanceId
import androidx.glance.GlanceModifier
import androidx.glance.GlanceTheme
import androidx.glance.Image
import androidx.glance.ImageProvider
import androidx.glance.action.ActionParameters
import androidx.glance.action.actionParametersOf
import androidx.glance.action.actionStartActivity
import androidx.glance.action.clickable
import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.GlanceAppWidgetManager
import androidx.glance.appwidget.action.ActionCallback
import androidx.glance.appwidget.action.actionRunCallback
import androidx.glance.appwidget.cornerRadius
import androidx.glance.appwidget.provideContent
import androidx.glance.appwidget.state.updateAppWidgetState
import androidx.glance.background
import androidx.glance.currentState
import androidx.glance.layout.Alignment
import androidx.glance.layout.Row
import androidx.glance.layout.fillMaxSize
import androidx.glance.layout.padding
import androidx.glance.layout.size
import androidx.glance.text.FontWeight
import androidx.glance.text.Text
import androidx.glance.text.TextStyle
import androidx.media3.session.MediaController
import androidx.media3.session.SessionToken
import com.bisheed.nexuana.MainActivity
import com.bisheed.nexuana.playback.PlaybackService
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import kotlin.coroutines.resume

private val titleKey = stringPreferencesKey("title")
private val playingKey = booleanPreferencesKey("playing")
private val commandKey = ActionParameters.Key<String>("command")

class NexuanaWidget : GlanceAppWidget() {
    override suspend fun provideGlance(context: Context, id: GlanceId) {
        provideContent {
            GlanceTheme {
                Content()
            }
        }
    }

    @Composable
    private fun Content() {
        val state = currentState<Preferences>()
        val playing = state[playingKey] ?: false

        Row(
            modifier = GlanceModifier
                .fillMaxSize()
                .background(GlanceTheme.colors.widgetBackground)
                .cornerRadius(24.dp)
                .padding(horizontal = 16.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = state[titleKey] ?: "Nexuana",
                maxLines = 1,
                style = TextStyle(
                    color = GlanceTheme.colors.onSurface,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Medium,
                ),
                modifier = GlanceModifier.defaultWeight().clickable(actionStartActivity<MainActivity>()),
            )
            Control(android.R.drawable.ic_media_previous, "Previous", "previous")
            Control(
                if (playing) android.R.drawable.ic_media_pause else android.R.drawable.ic_media_play,
                if (playing) "Pause" else "Play",
                "toggle",
            )
            Control(android.R.drawable.ic_media_next, "Next", "next")
        }
    }

    @Composable
    private fun Control(icon: Int, label: String, command: String) {
        Image(
            provider = ImageProvider(icon),
            contentDescription = label,
            colorFilter = androidx.glance.ColorFilter.tint(GlanceTheme.colors.primary),
            modifier = GlanceModifier
                .size(44.dp)
                .padding(8.dp)
                .clickable(actionRunCallback<WidgetCommand>(actionParametersOf(commandKey to command))),
        )
    }

    companion object {
        suspend fun update(context: Context, title: String?, playing: Boolean) {
            val widget = NexuanaWidget()
            GlanceAppWidgetManager(context).getGlanceIds(NexuanaWidget::class.java).forEach { id ->
                updateAppWidgetState(context, id) { prefs ->
                    if (title == null) prefs.remove(titleKey) else prefs[titleKey] = title
                    prefs[playingKey] = playing
                }
                widget.update(context, id)
            }
        }
    }
}

class WidgetCommand : ActionCallback {
    override suspend fun onAction(context: Context, glanceId: GlanceId, parameters: ActionParameters) {
        val command = parameters[commandKey] ?: return
        withContext(Dispatchers.Main) {
            val token = SessionToken(context, ComponentName(context, PlaybackService::class.java))
            val future = MediaController.Builder(context, token).buildAsync()
            try {
                val controller = suspendCancellableCoroutine<MediaController?> { continuation ->
                    future.addListener(
                        { continuation.resume(runCatching { future.get() }.getOrNull()) },
                        ContextCompat.getMainExecutor(context),
                    )
                } ?: return@withContext

                // A freshly started service needs a moment to reload the saved queue.
                withTimeoutOrNull(3_000) {
                    while (controller.mediaItemCount == 0) delay(50)
                } ?: return@withContext

                when (command) {
                    "previous" -> controller.seekToPrevious()
                    "next" -> controller.seekToNext()
                    "toggle" -> if (controller.playWhenReady) {
                        controller.pause()
                    } else {
                        controller.prepare()
                        controller.play()
                    }
                }
                delay(500)
            } finally {
                MediaController.releaseFuture(future)
            }
        }
    }
}
