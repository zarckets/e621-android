package com.e621.net.ui.components

import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.annotation.OptIn
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.AnimationVector1D
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.VolumeOff
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Fullscreen
import androidx.compose.material.icons.filled.FullscreenExit
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Replay10
import androidx.compose.material.icons.filled.Forward10
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.compose.ui.window.DialogWindowProvider
import androidx.core.view.ViewCompat
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.media3.common.AudioAttributes
import androidx.media3.common.C
import androidx.media3.common.MediaItem
import androidx.media3.common.PlaybackException
import androidx.media3.common.Player
import androidx.media3.common.util.UnstableApi
import androidx.media3.exoplayer.DefaultLoadControl
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.exoplayer.source.DefaultMediaSourceFactory
import androidx.media3.exoplayer.util.EventLogger
import androidx.media3.ui.AspectRatioFrameLayout
import androidx.media3.ui.PlayerView
import com.e621.net.E6Application
import com.e621.net.diagnostics.DiagnosticLogger
import com.e621.net.ui.theme.LocalE6Motion
import com.e621.net.ui.theme.RadiusFullPercent
import com.e621.net.ui.theme.Space
import com.e621.net.ui.theme.badge
import com.e621.net.ui.theme.currentHaptics
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive

const val SKIP_SECONDS = 10

fun formatPlaybackTime(ms: Long): String {
    if (ms <= 0L) return "0:00"
    val totalSeconds = ms / 1000
    val hours = totalSeconds / 3600
    val minutes = (totalSeconds % 3600) / 60
    val seconds = totalSeconds % 60
    return if (hours > 0) {
        "$hours:${minutes.toString().padStart(2, '0')}:${seconds.toString().padStart(2, '0')}"
    } else {
        "$minutes:${if (seconds < 10) "0" else ""}$seconds"
    }
}

fun resolveSeekTarget(position: Long, duration: Long, delta: Long): Long {
    val target = position + delta
    val lowerBound = 0L
    val upperBound = if (duration <= 0L || duration == C.TIME_UNSET) Long.MAX_VALUE else duration
    return target.coerceIn(lowerBound, upperBound)
}

@OptIn(UnstableApi::class)
@Composable
fun VideoPlayer(
    videoUrl: String,
    modifier: Modifier = Modifier,
    autoPlay: Boolean = false,
    loop: Boolean = true,
    shouldPlay: Boolean = true
) {
    val context = LocalContext.current
    val motion = LocalE6Motion.current
    val haptics = currentHaptics

    var playerGeneration by remember(videoUrl) { mutableIntStateOf(0) }
    var showControls by remember(videoUrl) { mutableStateOf(true) }
    var isFullscreen by rememberSaveable(videoUrl) { mutableStateOf(false) }

    val isMuted = VideoPreferences.isMuted

    var isPlaying by remember(videoUrl, playerGeneration) { mutableStateOf(autoPlay && shouldPlay) }
    var isBuffering by remember(videoUrl, playerGeneration) { mutableStateOf(true) }
    var currentPosition by remember(videoUrl, playerGeneration) { mutableLongStateOf(0L) }
    var duration by remember(videoUrl, playerGeneration) { mutableLongStateOf(0L) }
    var sliderPosition by remember(videoUrl, playerGeneration) { mutableFloatStateOf(0f) }
    var bufferedFraction by remember(videoUrl, playerGeneration) { mutableFloatStateOf(0f) }
    var isScrubbing by remember(videoUrl, playerGeneration) { mutableStateOf(false) }
    var playRequested by remember(videoUrl, playerGeneration) { mutableStateOf(autoPlay) }

    val app = context.applicationContext as E6Application
    val safeVideoUrl = remember(videoUrl) { DiagnosticLogger.safeUrl(videoUrl) }
    var playbackError by remember(videoUrl, playerGeneration) { mutableStateOf<String?>(null) }
    var playerResult by remember(videoUrl, playerGeneration) { mutableStateOf<Result<ExoPlayer>?>(null) }

    DisposableEffect(videoUrl, playerGeneration, context, app) {
        var candidate: ExoPlayer? = null
        try {
            DiagnosticLogger.i(
                "VideoPlayer",
                "Creating player url=$safeVideoUrl autoPlay=$autoPlay loop=$loop"
            )
            DiagnosticLogger.setCrashContext("video-create $safeVideoUrl")

            val loadControl = DefaultLoadControl.Builder()
                .setBufferDurationsMs(2_500, 60_000, 300, 1_000)
                .setPrioritizeTimeOverSizeThresholds(true)
                .build()

            val createdPlayer = ExoPlayer.Builder(context)
                .setMediaSourceFactory(DefaultMediaSourceFactory(app.videoDataSourceFactory))
                .setLoadControl(loadControl)
                .setAudioAttributes(AudioAttributes.DEFAULT, true)
                .build()
            candidate = createdPlayer
            createdPlayer.apply {
                addAnalyticsListener(EventLogger("E621Video"))
                setMediaItem(MediaItem.fromUri(Uri.parse(videoUrl)))
                repeatMode = if (loop) Player.REPEAT_MODE_ALL else Player.REPEAT_MODE_OFF
                playWhenReady = autoPlay && shouldPlay
                volume = if (isMuted) 0f else 1f
                prepare()
            }
            playerResult = Result.success(createdPlayer)
            playbackError = null
        } catch (throwable: Throwable) {
            try {
                candidate?.release()
                candidate = null
            } catch (_: Throwable) {

            }
            DiagnosticLogger.e(
                "VideoPlayer",
                "Player construction failed url=$safeVideoUrl",
                throwable
            )
            playerResult = Result.failure(throwable)
            playbackError = "The video player could not start. Details were saved to the log."
        }
        onDispose {
            DiagnosticLogger.i("VideoPlayer", "Releasing player url=$safeVideoUrl")
            try {
                candidate?.stop()
                candidate?.release()
            } catch (throwable: Throwable) {
                DiagnosticLogger.w(
                    "VideoPlayer",
                    "Player release failed url=$safeVideoUrl",
                    throwable
                )
            }
        }
    }
    val player = playerResult?.getOrNull()

    DisposableEffect(player, videoUrl) {
        if (player == null) return@DisposableEffect onDispose { }

        val listener = object : Player.Listener {
            override fun onIsPlayingChanged(isPlayingNew: Boolean) {
                isPlaying = isPlayingNew
                if (isPlayingNew) {
                    isBuffering = false
                    DiagnosticLogger.setCrashContext("video-playing $safeVideoUrl")
                }
                DiagnosticLogger.d("VideoPlayer", "isPlaying=$isPlayingNew url=$safeVideoUrl")
            }

            override fun onPlaybackStateChanged(state: Int) {
                when (state) {
                    Player.STATE_BUFFERING -> isBuffering = true
                    Player.STATE_READY -> isBuffering = false
                    Player.STATE_ENDED, Player.STATE_IDLE -> Unit
                }
                DiagnosticLogger.i(
                    "VideoPlayer",
                    "state=${playbackStateName(state)} position=${player.currentPosition} url=$safeVideoUrl"
                )
            }

            override fun onPlayerError(error: PlaybackException) {
                isBuffering = false
                playbackError = "Video playback failed (${error.errorCodeName}). " +
                    "Share the diagnostic log from Settings if this keeps happening."
                DiagnosticLogger.e(
                    "VideoPlayer",
                    "Playback error code=${error.errorCode} name=${error.errorCodeName} url=$safeVideoUrl",
                    error
                )
            }
        }
        player.addListener(listener)
        onDispose { player.removeListener(listener) }
    }

    val lifecycleOwner = LocalLifecycleOwner.current
    DisposableEffect(lifecycleOwner, player, shouldPlay, playRequested) {
        if (player == null) return@DisposableEffect onDispose { }

        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_PAUSE, Lifecycle.Event.ON_STOP -> player.pause()
                Lifecycle.Event.ON_RESUME -> if (shouldPlay && playRequested) player.play()
                else -> Unit
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    LaunchedEffect(player, shouldPlay, playRequested) {
        if (player == null) return@LaunchedEffect
        if (shouldPlay && playRequested) player.play() else player.pause()
    }

    LaunchedEffect(player, loop) {
        player?.repeatMode = if (loop) Player.REPEAT_MODE_ALL else Player.REPEAT_MODE_OFF
    }

    LaunchedEffect(player, isMuted) {
        player?.volume = if (isMuted) 0f else 1f
    }

    LaunchedEffect(player) {
        if (player == null) return@LaunchedEffect
        while (isActive) {

            delay(if (isPlaying || isScrubbing || isBuffering) 200L else 600L)
            val playerDuration = player.duration
            if (playerDuration > 0 && playerDuration != C.TIME_UNSET) {
                if (!isScrubbing) {
                    currentPosition = player.currentPosition.coerceAtLeast(0L)
                    duration = playerDuration
                    sliderPosition = (currentPosition.toFloat() / duration.toFloat()).coerceIn(0f, 1f)
                }
                val bufferedPosition = player.bufferedPosition.coerceAtLeast(0L)
                bufferedFraction = (bufferedPosition.toFloat() / duration.toFloat()).coerceIn(0f, 1f)
            } else {
                duration = 0L
                sliderPosition = 0f
                bufferedFraction = 0f
            }
        }
    }

    LaunchedEffect(showControls, isPlaying, isScrubbing, playbackError, playerGeneration) {
        if (showControls && isPlaying && !isScrubbing && playbackError == null) {
            delay(2_800L)
            showControls = false
        }
    }

    BackHandler(enabled = isFullscreen) {
        isFullscreen = false
    }

    val showPauseIcon = isPlaying || playRequested

    val togglePlayback: () -> Unit = {
        player?.let { active ->
            if (active.isPlaying || playRequested) {
                playRequested = false
                active.pause()
            } else {
                playRequested = true
                if (shouldPlay) active.play()
            }
        }
    }

    val skip: (Long) -> Unit = { deltaMs ->
        player?.let { active ->
            active.seekTo(resolveSeekTarget(active.currentPosition, active.duration, deltaMs))
            haptics.tick()
        }
    }

    val playerContent: @Composable (Modifier) -> Unit = { containerModifier ->
        Box(
            modifier = containerModifier
                .background(Color.Black)
                .pointerInput(playerGeneration, videoUrl) {
                    detectTapGestures(
                        onTap = { showControls = !showControls },
                        onDoubleTap = { position ->

                            val active = playerResult?.getOrNull() ?: return@detectTapGestures
                            val knownDuration = active.duration
                            if (knownDuration <= 0 || knownDuration == C.TIME_UNSET) {
                                return@detectTapGestures
                            }
                            val fraction = position.x / size.width.toFloat()
                            when {
                                fraction < 0.4f ->
                                    active.seekTo(resolveSeekTarget(active.currentPosition, knownDuration, -10_000L))

                                fraction > 0.6f ->
                                    active.seekTo(resolveSeekTarget(active.currentPosition, knownDuration, 10_000L))

                                else -> togglePlayback()
                            }
                        }
                    )
                }
        ) {
            AndroidView(
                factory = { ctx ->
                    PlayerView(ctx).apply {
                        this.player = player
                        useController = false

                        resizeMode = AspectRatioFrameLayout.RESIZE_MODE_FIT
                        keepScreenOn = isPlaying
                    }
                },
                update = { playerView ->
                    playerView.player = player
                    playerView.keepScreenOn = isPlaying
                },
                onRelease = { playerView -> playerView.player = null },
                modifier = Modifier.fillMaxSize()
            )

            AnimatedVisibility(
                visible = player != null && playbackError == null && isBuffering,
                enter = fadeIn(motion.phaseFade),
                exit = fadeOut(motion.phaseFade)
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(Color.Black.copy(alpha = 0.4f)),
                    contentAlignment = Alignment.Center
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        MorphingLoader(color = Color.White)
                        Text(
                            text = "Buffering…",
                            color = Color.White,
                            style = MaterialTheme.typography.labelMedium,
                            modifier = Modifier.padding(top = Space.md)
                        )
                    }
                }
            }

            playbackError?.let { error ->
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(Color.Black.copy(alpha = 0.82f)),
                    contentAlignment = Alignment.Center
                ) {
                    Column(
                        modifier = Modifier.padding(Space.xxl),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(
                            text = "Video unavailable",
                            color = Color.White,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = error,
                            color = Color.White.copy(alpha = 0.85f),
                            style = MaterialTheme.typography.bodySmall,
                            modifier = Modifier.padding(top = Space.sm)
                        )
                        ExpressiveFilterChip(
                            label = "Retry",
                            selected = false,
                            accent = Color.White,
                            modifier = Modifier.padding(top = Space.lg),
                            onClick = {
                                haptics.thump()
                                DiagnosticLogger.i("VideoPlayer", "Retry requested url=$safeVideoUrl")
                                playerGeneration += 1
                            }
                        )
                    }
                }
            }

            AnimatedVisibility(
                visible = showControls && player != null && playbackError == null,
                enter = fadeIn(motion.phaseFade) + slideInVertically(motion.spatial()) { height -> height / 4 },
                exit = fadeOut(motion.phaseFadeOut) + slideOutVertically(motion.spatial()) { height -> height / 4 },
                modifier = Modifier.align(Alignment.BottomCenter)
            ) {
                val active = player ?: return@AnimatedVisibility
                Box(modifier = Modifier.fillMaxWidth()) {
                    Box(
                        modifier = Modifier
                            .matchParentSize()
                            .background(
                                Brush.verticalGradient(
                                    0f to Color.Transparent,
                                    0.3f to Color.Black.copy(alpha = 0.55f),
                                    1f to Color.Black.copy(alpha = 0.86f)
                                )
                            )
                    )
                    VideoControlBar(
                        positionMs = currentPosition,
                        durationMs = duration,
                        bufferedFraction = bufferedFraction,
                        sliderPosition = sliderPosition,
                        isScrubbing = isScrubbing,
                        showPauseIcon = showPauseIcon,
                        isMuted = isMuted,
                        isFullscreen = isFullscreen,
                        onTogglePlayback = {
                            haptics.tick()
                            togglePlayback()
                        },
                        onSkip = skip,
                        onScrub = { fraction ->
                            isScrubbing = true
                            sliderPosition = fraction
                        },
                        onScrubFinished = { fraction ->
                            isScrubbing = false
                            if (duration > 0 && duration != C.TIME_UNSET) {
                                active.seekTo((fraction * duration).toLong())
                            }
                        },
                        onToggleMute = {
                            haptics.tick()
                            VideoPreferences.isMuted = !VideoPreferences.isMuted
                        },
                        onDownload = {
                            haptics.tick()
                            downloadFile(context, videoUrl)
                        },
                        onToggleFullscreen = {
                            haptics.detent()
                            isFullscreen = !isFullscreen
                        }
                    )
                }
            }

            AnimatedVisibility(
                visible = showControls && player != null && playbackError == null && !showPauseIcon,
                enter = fadeIn(motion.phaseFade) +
                    scaleIn(motion.pressBouncy, initialScale = 0.8f),
                exit = fadeOut(motion.phaseFadeOut) +
                    scaleOut(motion.pressBouncy, targetScale = 0.8f),
                modifier = Modifier.align(Alignment.Center)
            ) {
                CenterPlayIndicator(
                    showPauseIcon = false,
                    onClick = {
                        haptics.tick()
                        togglePlayback()
                    }
                )
            }
        }
    }

    if (isFullscreen) {
        FullscreenVideoDialog(
            onDismissRequest = { isFullscreen = false },
            content = { playerContent(Modifier.fillMaxSize()) }
        )
        Box(modifier = modifier.background(Color.Black))
    } else {
        playerContent(modifier)
    }
}

@Composable
private fun VideoControlBar(
    positionMs: Long,
    durationMs: Long,
    bufferedFraction: Float,
    sliderPosition: Float,
    isScrubbing: Boolean,
    showPauseIcon: Boolean,
    isMuted: Boolean,
    isFullscreen: Boolean,
    onTogglePlayback: () -> Unit,
    onSkip: (Long) -> Unit,
    onScrub: (Float) -> Unit,
    onScrubFinished: (Float) -> Unit,
    onToggleMute: () -> Unit,
    onDownload: () -> Unit,
    onToggleFullscreen: () -> Unit,
    modifier: Modifier = Modifier
) {
    val scrubWidth = remember { Animatable(1f) }
    val motion = LocalE6Motion.current

    LaunchedEffect(isScrubbing) {
        scrubWidth.animateTo(
            targetValue = if (isScrubbing) 1.35f else 1f,
            animationSpec = motion.pressBouncy
        )
    }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = Space.md, vertical = Space.sm)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                text = formatPlaybackTime(positionMs),
                color = Color.White,
                style = MaterialTheme.typography.badge
            )
            ExpressiveScrubber(
                position = sliderPosition.coerceIn(0f, 1f),
                buffered = bufferedFraction.coerceIn(0f, 1f),
                thumbScale = scrubWidth.value,
                onScrub = onScrub,
                onScrubFinished = onScrubFinished,
                modifier = Modifier
                    .weight(1f)
                    .padding(horizontal = Space.sm)
            )
            Text(
                text = formatPlaybackTime(durationMs),
                color = Color.White,
                style = MaterialTheme.typography.badge
            )
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = Space.xs),
            horizontalArrangement = Arrangement.SpaceEvenly,
            verticalAlignment = Alignment.CenterVertically
        ) {
            PillIconAction(
                icon = Icons.Filled.Replay10,
                contentDescription = "Back $SKIP_SECONDS seconds",
                onClick = { onSkip(-SKIP_SECONDS * 1_000L) }
            )
            PillIconAction(
                icon = if (showPauseIcon) Icons.Filled.Pause else Icons.Filled.PlayArrow,
                contentDescription = if (showPauseIcon) "Pause" else "Play",
                emphasized = true,
                onClick = onTogglePlayback
            )
            PillIconAction(
                icon = Icons.Filled.Forward10,
                contentDescription = "Forward $SKIP_SECONDS seconds",
                onClick = { onSkip(SKIP_SECONDS * 1_000L) }
            )
            PillIconAction(
                icon = if (isMuted) {
                    Icons.AutoMirrored.Filled.VolumeOff
                } else {
                    Icons.AutoMirrored.Filled.VolumeUp
                },
                contentDescription = if (isMuted) "Unmute video" else "Mute video",
                onClick = onToggleMute
            )
            PillIconAction(
                icon = Icons.Filled.Download,
                contentDescription = "Download video",
                onClick = onDownload
            )
            PillIconAction(
                icon = if (isFullscreen) Icons.Filled.FullscreenExit else Icons.Filled.Fullscreen,
                contentDescription = if (isFullscreen) "Exit fullscreen" else "Fullscreen",
                onClick = onToggleFullscreen
            )
        }
    }
}

@Composable
private fun PillIconAction(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    contentDescription: String,
    onClick: () -> Unit,
    emphasized: Boolean = false
) {
    val pressState = rememberPressScaleState(pressedScale = 0.86f)
    Box(
        modifier = Modifier
            .size(if (emphasized) 44.dp else 38.dp)
            .clip(CircleShape)
            .background(
                if (emphasized) {
                    Color.White.copy(alpha = 0.18f)
                } else {
                    Color.Transparent
                }
            )
            .expressiveClickable(pressState, onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = icon,
            contentDescription = contentDescription,
            tint = Color.White,
            modifier = Modifier.size(if (emphasized) 26.dp else 22.dp)
        )
    }
}

@Composable
private fun ExpressiveScrubber(
    position: Float,
    buffered: Float,
    thumbScale: Float,
    onScrub: (Float) -> Unit,
    onScrubFinished: (Float) -> Unit,
    modifier: Modifier = Modifier
) {
    val trackHeight = 6.dp
    val thumbSize = 16.dp
    var trackWidthPx by remember { mutableIntStateOf(1) }
    var dragPosition by remember { mutableFloatStateOf(0f) }
    val drawnPosition = if (dragPosition > 0f) dragPosition else position

    Box(
        modifier = modifier
            .height(thumbSize + 6.dp)
            .pointerInput(Unit) {
                detectHorizontalDragGestures(
                    onDragStart = { start ->
                        dragPosition = (start.x / size.width.toFloat().coerceAtLeast(1f)).coerceIn(0f, 1f)
                        onScrub(dragPosition)
                    },
                    onDragEnd = {
                        onScrubFinished(dragPosition)
                        dragPosition = 0f
                    },
                    onDragCancel = {
                        onScrubFinished(dragPosition)
                        dragPosition = 0f
                    },
                    onHorizontalDrag = { change, dragAmount ->
                        change.consume()
                        val width = size.width.toFloat().coerceAtLeast(1f)
                        dragPosition = (dragPosition + dragAmount / width).coerceIn(0f, 1f)
                        onScrub(dragPosition)
                    }
                )
            }
            .pointerInput(Unit) {
                detectTapGestures { tap ->
                    val fraction = (tap.x / size.width.toFloat().coerceAtLeast(1f)).coerceIn(0f, 1f)
                    onScrub(fraction)
                    onScrubFinished(fraction)
                }
            },
        contentAlignment = Alignment.CenterStart
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(trackHeight)
                .clip(RoundedCornerShape(RadiusFullPercent))
                .background(Color.White.copy(alpha = 0.22f))
                .onSizeChanged { trackWidthPx = it.width }
        ) {

            Box(
                modifier = Modifier
                    .fillMaxWidth(buffered.coerceIn(0f, 1f))
                    .height(trackHeight)
                    .clip(RoundedCornerShape(RadiusFullPercent))
                    .background(Color.White.copy(alpha = 0.30f))
            )

            Box(
                modifier = Modifier
                    .fillMaxWidth(drawnPosition.coerceIn(0f, 1f))
                    .height(trackHeight)
                    .clip(RoundedCornerShape(RadiusFullPercent))
                    .background(Color.White)
            )

            Box(
                modifier = Modifier
                    .offset {
                        val half = thumbSize.roundToPx() / 2
                        val maxOffset = (trackWidthPx - thumbSize.roundToPx()).coerceAtLeast(0)
                        IntOffset(
                            x = ((drawnPosition.coerceIn(0f, 1f) * trackWidthPx) - half)
                                .toInt()
                                .coerceIn(0, maxOffset),
                            y = 0
                        )
                    }
                    .size(thumbSize)
                    .graphicalScale(thumbScale)
                    .clip(CircleShape)
                    .background(Color.White)
            )
        }
    }
}

@Composable
private fun CenterPlayIndicator(
    showPauseIcon: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val pulse = remember { Animatable(1f) }
    val pressState = rememberPressScaleState(pressedScale = 0.9f)
    val motion = LocalE6Motion.current

    LaunchedEffect(showPauseIcon) {
        pulse.snapTo(1.18f)
        pulse.animateTo(1f, motion.pressBouncy)
    }

    Box(
        modifier = modifier
            .size(76.dp)
            .clip(CircleShape)
            .background(Color.Black.copy(alpha = 0.55f))
            .expressiveClickable(pressState, onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Box(
            modifier = Modifier
                .graphicalScale(pulse.value)
                .size(64.dp)
                .clip(CircleShape)
                .background(Color.Black.copy(alpha = 0.45f)),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = if (showPauseIcon) Icons.Filled.Pause else Icons.Filled.PlayArrow,
                contentDescription = if (showPauseIcon) "Pause" else "Play",
                tint = Color.White,
                modifier = Modifier.size(40.dp)
            )
        }
    }
}

@Composable
private fun FullscreenVideoDialog(
    onDismissRequest: () -> Unit,
    content: @Composable () -> Unit
) {
    Dialog(
        onDismissRequest = onDismissRequest,
        properties = DialogProperties(
            usePlatformDefaultWidth = false,
            decorFitsSystemWindows = false
        )
    ) {
        val dialogView = LocalView.current
        DisposableEffect(dialogView) {
            val window = (dialogView.parent as? DialogWindowProvider)?.window
            val barsWereVisible = ViewCompat.getRootWindowInsets(dialogView)
                ?.isVisible(WindowInsetsCompat.Type.systemBars()) != false
            if (window != null) {
                WindowCompat.setDecorFitsSystemWindows(window, false)
                WindowInsetsControllerCompat(window, dialogView).apply {
                    hide(WindowInsetsCompat.Type.systemBars())
                    systemBarsBehavior =
                        WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
                }
            }
            onDispose {
                if (window != null && barsWereVisible) {
                    WindowInsetsControllerCompat(window, dialogView)
                        .show(WindowInsetsCompat.Type.systemBars())
                }
            }
        }
        Box(modifier = Modifier.fillMaxSize().background(Color.Black)) {
            content()
        }
    }
}

private fun playbackStateName(state: Int): String = when (state) {
    Player.STATE_IDLE -> "IDLE"
    Player.STATE_BUFFERING -> "BUFFERING"
    Player.STATE_READY -> "READY"
    Player.STATE_ENDED -> "ENDED"
    else -> "UNKNOWN($state)"
}

@Composable
fun VideoPlayOverlay(modifier: Modifier = Modifier) {
    Box(
        modifier = modifier
            .size(44.dp)
            .clip(CircleShape)
            .background(Color.Black.copy(alpha = 0.5f)),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = Icons.Filled.PlayArrow,
            contentDescription = "Video",
            tint = Color.White,
            modifier = Modifier.size(26.dp)
        )
    }
}
