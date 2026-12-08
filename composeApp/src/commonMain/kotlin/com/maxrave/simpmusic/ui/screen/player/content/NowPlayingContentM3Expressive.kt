package com.maxrave.simpmusic.ui.screen.player.content

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.Crossfade
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.MarqueeAnimationMode
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.basicMarquee
import androidx.compose.foundation.clickable
import androidx.compose.foundation.focusable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.wrapContentHeight
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.FilledIconToggleButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialExpressiveTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.TileMode
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import coil3.compose.AsyncImage
import coil3.compose.LocalPlatformContext
import coil3.request.CachePolicy
import coil3.request.ImageRequest
import coil3.request.crossfade
import com.materialkolor.PaletteStyle
import com.materialkolor.rememberDynamicColorScheme
import com.maxrave.domain.mediaservice.handler.RepeatState
import com.maxrave.simpmusic.Platform
import com.maxrave.simpmusic.expect.ui.PlatformCastButton
import com.maxrave.simpmusic.expect.ui.isPlatformCastAvailable
import com.maxrave.simpmusic.extension.formatDuration
import com.maxrave.simpmusic.extension.getScreenSizeInfo
import com.maxrave.simpmusic.extension.isElementVisible
import com.maxrave.simpmusic.extension.smoothScrimBrush
import com.maxrave.simpmusic.getPlatform
import com.maxrave.simpmusic.ui.component.ExplicitBadge
import com.maxrave.simpmusic.ui.component.heartBurst
import com.maxrave.simpmusic.ui.component.rememberHeartBurstState
import com.maxrave.simpmusic.ui.component.rememberHolderPainter
import com.maxrave.simpmusic.ui.component.LyricsView
import com.maxrave.simpmusic.ui.icon.AddCircleOutline
import com.maxrave.simpmusic.ui.icon.CheckCircle
import com.maxrave.simpmusic.ui.icon.Favorite
import com.maxrave.simpmusic.ui.icon.FavoriteBorder
import com.maxrave.simpmusic.ui.icon.Info
import com.maxrave.simpmusic.ui.icon.MoreVert
import com.maxrave.simpmusic.ui.icon.PlaylistAdd
import com.maxrave.simpmusic.ui.icon.QueueMusic
import com.maxrave.simpmusic.ui.icon.Lyrics
import com.maxrave.simpmusic.ui.icon.Repeat
import com.maxrave.simpmusic.ui.icon.RepeatOne
import com.maxrave.simpmusic.ui.icon.Shuffle
import com.maxrave.simpmusic.ui.icon.SimpIcons
import com.maxrave.simpmusic.ui.screen.player.content.expressive.ExpressiveTransportRow
import com.maxrave.simpmusic.ui.screen.player.content.expressive.WavySeekBar
import com.maxrave.simpmusic.ui.theme.seed
import com.maxrave.simpmusic.ui.theme.typo
import com.maxrave.simpmusic.viewModel.UIEvent
import kotlin.math.roundToLong
import kotlinx.coroutines.delay
import org.jetbrains.compose.resources.stringResource
import simpmusic.composeapp.generated.resources.Res
import simpmusic.composeapp.generated.resources.crossfading
import simpmusic.composeapp.generated.resources.now_playing_upper

/**
 * The Material 3 Expressive ("Tonal pills") Now Playing style.
 *
 * A full dark tonal scheme is derived from the artwork palette (materialKolor Vibrant) and
 * everything renders through Material color roles — no black gradient, no hardcoded whites
 * on semantic surfaces. Layout skeleton (scroll, artwork pager sync, vertical rhythm,
 * below-the-fold cards, sticky toolbar) mirrors [NowPlayingContentSpotify] one-to-one so
 * both styles behave identically; only the presentation differs.
 *
 * Canvas mode behaves exactly like Classic: when canvas data exists the page goes flat
 * black, the canvas plays fullscreen as the bottom layer of the current pager page and the
 * artwork card hides while keeping its layout slot. The info block fades with
 * [NowPlayingContentState.controlLayoutAlpha], a tap on the page toggles it via
 * [NowPlayingContentActions.onToggleControls], and while hidden
 * ([NowPlayingContentState.showControlLayout] false) the Classic "unfocused" metadata
 * overlay renders over the info area. The shell owns the auto-hide state machine.
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
fun NowPlayingContentM3Expressive(
    state: NowPlayingContentState,
    actions: NowPlayingContentActions,
) {
    // === 1. Earix neutral glass color system ===
    // Keep controls and surfaces consistently silver/white instead of recoloring the
    // player from each album cover. The artwork remains the visual focus.
    val seedColor = Color(0xFFA855F7)
    // Track changes must GLIDE between palettes: the shell's startColor spring is quick, and a
    // whole tonal scheme snapping at once reads as a flash. 800ms matches the palette crossfade
    // feel of the other immersive screens.
    val animatedSeedColor by animateColorAsState(
        targetValue = seedColor,
        animationSpec = tween(durationMillis = 800),
        label = "m3eSeedColor",
    )
    val derivedScheme =
        rememberDynamicColorScheme(
            seedColor = animatedSeedColor,
            isDark = true,
            isAmoled = true,
            style = PaletteStyle.TonalSpot,
        )
    MaterialExpressiveTheme(colorScheme = derivedScheme) {
        NowPlayingM3ExpressiveLayout(state = state, actions = actions)
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun NowPlayingM3ExpressiveLayout(
    state: NowPlayingContentState,
    actions: NowPlayingContentActions,
) {
    val screenInfo = getScreenSizeInfo()
    val localDensity = LocalDensity.current
    val colorScheme = MaterialTheme.colorScheme
    var showLyricsWindow by rememberSaveable { mutableStateOf(false) }
    var showMoreOptions by rememberSaveable { mutableStateOf(false) }

    val isRepeatOne = state.controllerState.repeatState is RepeatState.One

    // Canvas mode fades the info block in and out. The shell's shared 500ms linear alpha exposes
    // a long half-blended phase in which container-backed buttons pick up the bright canvas
    // behind them and read lighter than the header's (which never fades, like Classic) — the
    // "top bar buttons are darker" report. Fading IN fast makes that frame effectively
    // invisible; fading OUT keeps Classic's relaxed 500ms feel. Steady states are untouched.
    val m3eControlsAlpha by animateFloatAsState(
        targetValue = if (state.showControlLayout) 1f else 0f,
        animationSpec =
            tween(
                durationMillis = if (state.showControlLayout) 180 else 500,
                easing = LinearEasing,
            ),
        label = "m3eControlsAlpha",
    )

    // === 2. Vertical rhythm — identical mechanism to NowPlayingContentSpotify ===
    // The pre-fold section fills exactly one screen: measured header/artwork/info heights,
    // and the artwork sits between two equal gaps of `middleLayoutPaddingDp`.
    var topAppBarHeightDp by rememberSaveable {
        mutableIntStateOf(0)
    }
    var middleLayoutHeightDp by rememberSaveable {
        mutableIntStateOf(0)
    }
    var infoLayoutHeightDp by rememberSaveable {
        mutableIntStateOf(0)
    }
    var middleLayoutPaddingDp by rememberSaveable {
        mutableIntStateOf(0)
    }
    val minimumPaddingDp by rememberSaveable {
        mutableIntStateOf(
            30,
        )
    }
    LaunchedEffect(
        topAppBarHeightDp,
        // Unlike Classic, the M3E artwork frame CHANGES height (square ↔ 16:9 while a video
        // plays), so the fold math must re-run when the measured middle height moves too —
        // without this key the gap keeps the previous track's numbers and the layout drifts.
        middleLayoutHeightDp,
        screenInfo,
        infoLayoutHeightDp,
        minimumPaddingDp,
    ) {
        if (topAppBarHeightDp > 0 && middleLayoutHeightDp > 0 && infoLayoutHeightDp > 0 && screenInfo.hDP > 0) {
            val result = (screenInfo.hDP - topAppBarHeightDp - middleLayoutHeightDp - infoLayoutHeightDp - minimumPaddingDp) / 2
            middleLayoutPaddingDp =
                if (result > minimumPaddingDp) {
                    result
                } else {
                    minimumPaddingDp
                }
        }
    }

    // Video overlay controls (fullscreen / ±5s / subtitles) auto-hide after 3s.
    var showHideFullscreenOverlay by rememberSaveable {
        mutableStateOf(false)
    }
    LaunchedEffect(key1 = showHideFullscreenOverlay) {
        if (showHideFullscreenOverlay) {
            delay(3000)
            showHideFullscreenOverlay = false
        }
    }

    Box {
        // Fixed, softly blurred artwork backdrop. The album cover colours remain in the
        // photograph only; all controls and glass surfaces use a neutral silver palette.
        AsyncImage(
            model =
                ImageRequest.Builder(LocalPlatformContext.current)
                    .data(state.screenData.thumbnailURL)
                    .diskCachePolicy(CachePolicy.ENABLED)
                    .diskCacheKey(state.screenData.thumbnailURL)
                    .crossfade(500)
                    .build(),
            contentDescription = null,
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxSize().blur(58.dp).alpha(0.66f),
        )
        Box(
            Modifier.fillMaxSize().background(Color(0x660D0618)),
        )
        Column(
            Modifier
                // Fixed-height compact player; no below-the-fold scrolling.
                .background(if (state.showHideMiddleLayout) Color.Transparent else Color.Black),
        ) {
            Box(modifier = Modifier.fillMaxWidth()) {
                // === 4. Artwork pager — same state/sync as Classic, card presentation ===
                HorizontalPager(
                    state = state.artworkPagerState,
                    modifier =
                        Modifier
                            .height(screenInfo.hDP.dp)
                            .fillMaxWidth(),
                    beyondViewportPageCount = 1,
                    userScrollEnabled = !isRepeatOne && state.artworkQueue.isNotEmpty(),
                    key = { idx ->
                        val vid = state.artworkQueue.getOrNull(idx)?.videoId.orEmpty()
                        "artwork_${vid}_$idx"
                    },
                ) { page ->
                    ExpressiveArtworkCardPage(
                        state = state,
                        actions = actions,
                        page = page,
                        topAppBarHeightDp = topAppBarHeightDp,
                        middleLayoutPaddingDp = middleLayoutPaddingDp,
                        showHideFullscreenOverlay = showHideFullscreenOverlay,
                        onToggleFullscreenOverlay = {
                            showHideFullscreenOverlay = !showHideFullscreenOverlay
                        },
                    )
                }

                // === 3. Header row ===
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier =
                        Modifier
                            .fillMaxWidth()
                            .align(Alignment.TopCenter)
                            .onGloballyPositioned {
                                topAppBarHeightDp =
                                    with(localDensity) {
                                        it.size.height
                                            .toDp()
                                            .value
                                            .toInt()
                                    }
                            }.padding(
                                top = with(localDensity) { WindowInsets.statusBars.getTop(localDensity).toDp() },
                            ).padding(top = 8.dp, start = 20.dp, end = 20.dp),
                ) {
                    IconButton(
                        onClick = { actions.onDismiss() },
                        shape = CircleShape,
                        colors =
                            IconButtonDefaults.iconButtonColors(
                                containerColor = Color(0x553A1C55),
                                contentColor = Color.White,
                            ),
                        modifier = Modifier.size(40.dp).border(1.dp, Color(0x99C084FC), CircleShape),
                    ) {
                        Icon(
                            imageVector = state.dismissIcon,
                            contentDescription = "",
                        )
                    }
                    Column(
                        modifier =
                            Modifier
                                .weight(1f)
                                .padding(horizontal = 8.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center,
                    ) {
                        Text(
                            text = stringResource(Res.string.now_playing_upper),
                            style = typo().bodyMedium,
                            color = Color.White,
                        )
                        Text(
                            text = state.screenData.playlistName,
                            style = typo().labelMedium,
                            color = Color.White,
                            textAlign = TextAlign.Center,
                            maxLines = 1,
                            modifier =
                                Modifier
                                    .fillMaxWidth()
                                    .wrapContentHeight(align = Alignment.CenterVertically)
                                    .basicMarquee(
                                        iterations = Int.MAX_VALUE,
                                        animationMode = MarqueeAnimationMode.Immediately,
                                    ).focusable(),
                        )
                    }
                    IconButton(
                        onClick = { showMoreOptions = true },
                        shape = CircleShape,
                        colors =
                            IconButtonDefaults.iconButtonColors(
                                containerColor = Color(0x553A1C55),
                                contentColor = Color.White,
                            ),
                        modifier = Modifier.size(40.dp).border(1.dp, Color(0x99C084FC), CircleShape),
                    ) {
                        Icon(
                            imageVector = SimpIcons.MoreVert,
                            contentDescription = "",
                        )
                    }
                }

                Column {
                    Spacer(
                        modifier =
                            Modifier.height(
                                topAppBarHeightDp.dp,
                            ),
                    )
                    Column(
                        Modifier
                            .fillMaxWidth(),
                    ) {
                        Spacer(
                            modifier =
                                Modifier
                                    .animateContentSize()
                                    .height(
                                        middleLayoutPaddingDp.dp,
                                    ).fillMaxWidth(),
                        )

                        // The artwork card is rendered by the pager above; reserve the same
                        // vertical space so the info layout keeps its Y position. Spacer has
                        // no pointer input so pager swipes fall through. Its ratio MUST match
                        // the card's (16:9 while a video plays, else square) or the fold math
                        // drifts from what the pager actually draws.
                        Spacer(
                            modifier =
                                Modifier
                                    .widthIn(max = 200.dp)
                                    .fillMaxWidth()
                                    .align(Alignment.CenterHorizontally)
                                    .onGloballyPositioned { coords ->
                                        middleLayoutHeightDp =
                                            with(localDensity) {
                                                coords.size.height
                                                    .toDp()
                                                    .value
                                                    .toInt()
                                            }
                                    }.aspectRatio(
                                        if (state.screenData.isVideo && state.shouldShowVideo) 16f / 9 else 1f,
                                    ),
                        )

                        // === 5. Inline current-lyric line, centered in the lower gap ===
                        Spacer(
                            modifier = Modifier
                                .height(middleLayoutPaddingDp.dp)
                                .fillMaxWidth(),
                        )

                        // === 6. Info block ===
                        Box {
                            Column(
                                Modifier
                                    .alpha(m3eControlsAlpha)
                                    .onGloballyPositioned {
                                        infoLayoutHeightDp =
                                            with(localDensity) {
                                                it.size.height
                                                    .toDp()
                                                    .value
                                                    .toInt()
                                            }
                                    },
                            ) {
                                ExpressiveTrackInfoRow(state = state, actions = actions, onOpenLyrics = { showLyricsWindow = true })
                                if (getPlatform() == Platform.Android) {
                                    Box(
                                        Modifier
                                            .padding(
                                                top = 15.dp,
                                            ).padding(horizontal = 20.dp)
                                            .isElementVisible {
                                                actions.onToolbarVisibilityChange(!it && state.isExpanded && state.mainScrollState.value > 0)
                                            },
                                    ) {
                                        WavySeekBar(
                                            progressFraction = state.sliderValue / 100f,
                                            isPlaying = state.controllerState.isPlaying,
                                            // Classic swaps the slider color to the rainbow while
                                            // crossfading (state.sliderTrackColor); tonal primary
                                            // otherwise.
                                            activeColor = Color(0xFFA855F7),
                                            trackColor = Color(0x66A855F7),
                                            thumbColor = Color.White,
                                            onSliderChange = actions.onSliderChange,
                                            onSliderChangeFinished = actions.onSliderChangeFinished,
                                        )
                                    }
                                    // Time row — same math and negative guard as Classic
                                    // (formatDuration renders any negative as NA:NA).
                                    Row(
                                        Modifier
                                            .fillMaxWidth()
                                            // Drawn 8dp closer to the wave without shrinking the
                                            // seekbar's 40dp touch target or moving the layout slot:
                                            // the same 8dp visually opens the gap to the transport
                                            // row below (owner: times sat too far from the slider,
                                            // too close to the controls).
                                            .offset(y = (-8).dp)
                                            .padding(horizontal = 20.dp),
                                    ) {
                                        Text(
                                            text = formatDuration((state.timelineState.total * (state.sliderValue / 100f)).roundToLong()),
                                            style = typo().bodyMedium,
                                            modifier = Modifier.weight(1f),
                                            textAlign = TextAlign.Left,
                                        )
                                        // Sweep head for the "Crossfading" shimmer, 0..1. Runs
                                        // unconditionally: behind the crossfade check it would
                                        // restart from zero each time the label appears (same
                                        // rationale as the desktop MiniPlayer's crossfadeSweep).
                                        val sweepTransition = rememberInfiniteTransition(label = "m3eCrossfadeSweep")
                                        val crossfadeSweep by sweepTransition.animateFloat(
                                            initialValue = 0f,
                                            targetValue = 1f,
                                            animationSpec =
                                                infiniteRepeatable(
                                                    animation = tween(3200, easing = LinearEasing),
                                                    repeatMode = RepeatMode.Restart,
                                                ),
                                            label = "m3eSweepHead",
                                        )
                                        AnimatedVisibility(
                                            enter = fadeIn(),
                                            exit = fadeOut(),
                                            visible = state.timelineState.isCrossfading,
                                        ) {
                                            // Same effect as the desktop MiniPlayer label: a
                                            // highlight sweeping through the glyphs via a text
                                            // brush — no overlay, no clipping.
                                            val shimmerSpan = 140f
                                            val shimmerHead = crossfadeSweep * (shimmerSpan * 3f) - shimmerSpan
                                            val labelColor = typo().bodyMedium.color
                                            Text(
                                                text = stringResource(Res.string.crossfading),
                                                style =
                                                    typo().bodyMedium.copy(
                                                        brush =
                                                            Brush.horizontalGradient(
                                                                0f to labelColor.copy(alpha = 0.45f),
                                                                // The sweep head is PURE white, not the resting label colour — the label
                                                                // colour is an adaptive grey, and a grey gleam reads as no gleam at all.
                                                                0.5f to Color.White,
                                                                1f to labelColor.copy(alpha = 0.45f),
                                                                startX = shimmerHead,
                                                                endX = shimmerHead + shimmerSpan,
                                                                tileMode = TileMode.Clamp,
                                                            ),
                                                    ),
                                                textAlign = TextAlign.Center,
                                            )
                                        }
                                        Text(
                                            text = formatDuration(state.timelineState.total),
                                            style = typo().bodyMedium,
                                            modifier = Modifier.weight(1f),
                                            textAlign = TextAlign.Right,
                                        )
                                    }
                                    Spacer(
                                        modifier =
                                            Modifier
                                                .fillMaxWidth()
                                                .height(8.dp),
                                    )
                                    ExpressiveTransportRow(
                                        controllerState = state.controllerState,
                                        loading = state.timelineState.loading,
                                        onUIEvent = actions.onUIEvent,
                                        modifier = Modifier.padding(horizontal = 20.dp),
                                    )
                                } else {
                                    Spacer(Modifier.height(16.dp))
                                }
                                Spacer(Modifier.height(12.dp))
                                ExpressiveConnectedGroup(state = state, actions = actions)
                            }
                            // Canvas-unfocused overlay — Classic verbatim: covers the info
                            // area, a tap re-shows the controls, and the metadata row (plus
                            // the current lyric line) sits over a black-fading scrim.
                            this@Column.AnimatedVisibility(
                                visible = !state.showControlLayout,
                                enter = fadeIn(),
                                exit = fadeOut(),
                            ) {
                                Box(
                                    modifier =
                                        Modifier
                                            .height(
                                                infoLayoutHeightDp.dp,
                                            ).fillMaxWidth()
                                            .clickable(
                                                onClick = {
                                                    if (state.mainScrollState.value == 0) {
                                                        actions.onToggleControls()
                                                    }
                                                },
                                                indication = null,
                                                interactionSource =
                                                    remember {
                                                        MutableInteractionSource()
                                                    },
                                            ),
                                    contentAlignment = Alignment.BottomStart,
                                ) {
                                    // Gradient backdrop — transparent at top so the canvas
                                    // shows through, fading to dark under the metadata row.
                                    Box(
                                        modifier =
                                            Modifier
                                                .fillMaxSize()
                                                .background(
                                                    smoothScrimBrush(
                                                        from = Color.Black.copy(alpha = 0f),
                                                        to = Color.Black.copy(alpha = 0.85f),
                                                    ),
                                                ),
                                    )

                                    Column(
                                        modifier =
                                            Modifier
                                                .fillMaxWidth()
                                                .animateContentSize(),
                                    ) {
                                        ExpressiveTrackInfoRow(state = state, actions = actions, onOpenLyrics = { showLyricsWindow = true })
                                    }
                                }
                            }
                        }
                    }
                    // No below-the-fold cards in the compact player.
                }
            }
        }
        if (showMoreOptions) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black.copy(alpha = 0.22f))
                    .clickable(
                        onClick = { showMoreOptions = false },
                        indication = null,
                        interactionSource = remember { MutableInteractionSource() },
                    ),
            ) {
                Surface(
                    shape = RoundedCornerShape(24.dp),
                    color = Color(0xDD1A0B2E),
                    shadowElevation = 16.dp,
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(
                            top = with(localDensity) { WindowInsets.statusBars.getTop(localDensity).toDp() } + 56.dp,
                            end = 16.dp,
                        )
                        .width(232.dp)
                        .border(1.dp, Color(0x99C084FC), RoundedCornerShape(24.dp)),
                ) {
                    Column(Modifier.padding(9.dp), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                        Text(
                            text = "Player options",
                            style = typo().labelMedium,
                            color = Color(0xFFD8B4FE),
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                        )
                        ExpressiveOverflowRow(SimpIcons.QueueMusic, "Queue") {
                            showMoreOptions = false
                            actions.onShowQueue()
                        }
                        ExpressiveOverflowRow(SimpIcons.PlaylistAdd, "Add to playlist") {
                            showMoreOptions = false
                            actions.onShowAddToPlaylist()
                        }
                        ExpressiveOverflowRow(SimpIcons.Info, "Song information") {
                            showMoreOptions = false
                            actions.onShowInfo()
                        }
                        if (state.isUserLoggedIn) {
                            ExpressiveOverflowRow(SimpIcons.AddCircleOutline, "Add to YouTube liked") {
                                showMoreOptions = false
                                actions.onAddToYouTubeLiked()
                            }
                        }
                        if (isPlatformCastAvailable()) {
                            Row(
                                modifier = Modifier.fillMaxWidth().height(44.dp).padding(horizontal = 12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                PlatformCastButton(
                                    modifier = Modifier.size(21.dp),
                                    tint = Color.White,
                                )
                                Spacer(Modifier.width(12.dp))
                                Text("Cast", style = typo().bodyMedium, color = Color.White)
                            }
                        }
                        ExpressiveOverflowRow(SimpIcons.MoreVert, "More settings") {
                            showMoreOptions = false
                            actions.onShowMoreSheet()
                        }
                    }
                }
            }
        }
        if (showLyricsWindow) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black.copy(alpha = 0.58f))
                    .clickable(
                        onClick = { showLyricsWindow = false },
                        indication = null,
                        interactionSource = remember { MutableInteractionSource() },
                    ),
                contentAlignment = Alignment.Center,
            ) {
                Surface(
                    shape = RoundedCornerShape(28.dp),
                    color = Color(0xCC1A0B2E),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp)
                        .heightIn(max = (screenInfo.hDP * 0.76f).dp)
                        .border(1.dp, Color(0xBFC084FC), RoundedCornerShape(28.dp))
                        .clickable(
                            onClick = {},
                            indication = null,
                            interactionSource = remember { MutableInteractionSource() },
                        ),
                ) {
                    Column(Modifier.padding(16.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                text = "Lyrics",
                                style = typo().titleMedium,
                                color = Color.White,
                                modifier = Modifier.weight(1f),
                            )
                            IconButton(onClick = { showLyricsWindow = false }, modifier = Modifier.size(36.dp)) {
                                Icon(state.dismissIcon, contentDescription = "Close lyrics", tint = Color.White)
                            }
                        }
                        Spacer(Modifier.height(10.dp))
                        Box(
                            Modifier
                                .fillMaxWidth()
                                .height((screenInfo.hDP * 0.56f).dp)
                                .clip(RoundedCornerShape(20.dp))
                                .background(Color(0x443A1C55)),
                        ) {
                            val lyricsData = state.screenData.lyricsData
                            if (lyricsData != null) {
                                LyricsView(
                                    lyricsData = lyricsData,
                                    timeLine = state.timelineFlow,
                                    onLineClick = { fraction ->
                                        actions.onUIEvent(UIEvent.UpdateProgress(fraction))
                                    },
                                    backgroundColor = Color.Transparent,
                                )
                            } else {
                                Text(
                                    text = "Lyrics are not available for this track.",
                                    color = Color.White.copy(alpha = 0.75f),
                                    modifier = Modifier.align(Alignment.Center),
                                )
                            }
                        }
                    }
                }
            }
        }
        // No collapsed toolbar in the compact player.
    }
}

/**
 * Title + artist + the two 48dp tonal circles (YouTube liked, favourite heart).
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun ExpressiveTrackInfoRow(
    state: NowPlayingContentState,
    actions: NowPlayingContentActions,
    onOpenLyrics: () -> Unit,
) {
    val colorScheme = MaterialTheme.colorScheme
    Row(
        modifier =
            Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        // While a canvas hides the big artwork, a small thumbnail joins the row — Classic
        // verbatim (its shared NowPlayingTrackInfoRow does exactly this).
        AnimatedVisibility(state.screenData.canvasData != null) {
            AsyncImage(
                model =
                    ImageRequest
                        .Builder(LocalPlatformContext.current)
                        .data(state.screenData.thumbnailURL)
                        .diskCachePolicy(CachePolicy.ENABLED)
                        .diskCacheKey(state.screenData.thumbnailURL + "BIGGER")
                        .crossfade(true)
                        .build(),
                placeholder = rememberHolderPainter(),
                error = rememberHolderPainter(),
                contentDescription = null,
                contentScale = ContentScale.FillWidth,
                modifier =
                    Modifier
                        .heightIn(0.dp, 55.dp)
                        .width(55.dp)
                        .padding(end = 10.dp)
                        .clip(
                            RoundedCornerShape(4.dp),
                        ).align(Alignment.CenterVertically),
            )
        }

        Column(Modifier.weight(1f)) {
            Text(
                text = state.screenData.nowPlayingTitle,
                style = typo().titleMedium,
                color = Color.White,
                maxLines = 1,
                modifier =
                    Modifier
                        .fillMaxWidth()
                        .wrapContentHeight(align = Alignment.CenterVertically)
                        .basicMarquee(
                            iterations = Int.MAX_VALUE,
                            animationMode = MarqueeAnimationMode.Immediately,
                        ).focusable(),
            )
            Spacer(modifier = Modifier.height(3.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                AnimatedVisibility(visible = state.screenData.isExplicit) {
                    ExplicitBadge(
                        modifier =
                            Modifier
                                .size(20.dp)
                                .padding(end = 4.dp),
                    )
                }
                Text(
                    text = state.screenData.artistName,
                    style = typo().bodyMedium,
                    maxLines = 1,
                    modifier =
                        Modifier
                            .weight(1f)
                            .wrapContentHeight(align = Alignment.CenterVertically)
                            .basicMarquee(
                                iterations = Int.MAX_VALUE,
                                animationMode = MarqueeAnimationMode.Immediately,
                            ).focusable()
                            .clickable {
                                actions.onNavigateToArtist()
                            },
                )
            }
        }
        IconButton(
            onClick = onOpenLyrics,
            shape = CircleShape,
            colors = IconButtonDefaults.iconButtonColors(
                containerColor = Color(0x553A1C55),
                contentColor = Color.White,
            ),
            modifier = Modifier.size(38.dp).border(1.dp, Color(0x99C084FC), CircleShape),
        ) {
            Icon(
                imageVector = SimpIcons.Lyrics,
                contentDescription = "Open lyrics",
                modifier = Modifier.size(18.dp),
            )
        }
        Spacer(modifier = Modifier.size(6.dp))
        val likeBurst = rememberHeartBurstState()
        FilledIconToggleButton(
            checked = state.controllerState.isLiked,
            onCheckedChange = {
                // Fire on the TAP that likes, never on the state — see HeartBurstState's doc.
                if (!state.controllerState.isLiked) likeBurst.fire()
                actions.onUIEvent(UIEvent.ToggleLike)
            },
            shape = CircleShape,
            colors =
                IconButtonDefaults.filledIconToggleButtonColors(
                    containerColor = Color(0x553A1C55),
                    contentColor = Color.White.copy(alpha = 0.88f),
                    checkedContainerColor = Color(0x995E2B86),
                    checkedContentColor = Color.White,
                ),
            // The burst draws outside the 48dp bounds; the button's own shape clip is internal
            // (on its Surface), so sparks fired from this outer modifier are not trimmed.
            modifier = Modifier.size(38.dp).border(1.dp, Color(0x99C084FC), CircleShape).heartBurst(likeBurst),
        ) {
            Crossfade(targetState = state.controllerState.isLiked) { liked ->
                Icon(
                    imageVector = if (liked) SimpIcons.Favorite else SimpIcons.FavoriteBorder,
                    contentDescription = "",
                )
            }
        }
    }
}

/**
 * Connected button group: six 48dp slots with 3dp gaps and rounded end caps —
 * Info | Cast | Shuffle | Repeat | Add-to-playlist | Queue.
 */
@Composable
private fun ExpressiveConnectedGroup(
    state: NowPlayingContentState,
    actions: NowPlayingContentActions,
) {
    Row(
        horizontalArrangement = Arrangement.spacedBy(12.dp, Alignment.CenterHorizontally),
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier.fillMaxWidth().height(40.dp),
    ) {
        ExpressiveConnectedSlot(
            shape = CircleShape,
            onClick = { actions.onUIEvent(UIEvent.Shuffle) },
            active = state.controllerState.isShuffle,
        ) {
            Icon(
                imageVector = SimpIcons.Shuffle,
                contentDescription = "Shuffle",
                tint = Color.White.copy(alpha = if (state.controllerState.isShuffle) 1f else 0.78f),
                modifier = Modifier.size(18.dp),
            )
        }
        ExpressiveConnectedSlot(
            shape = CircleShape,
            onClick = { actions.onUIEvent(UIEvent.Repeat) },
            active = state.controllerState.repeatState !is RepeatState.None,
        ) {
            Crossfade(targetState = state.controllerState.repeatState, label = "expressiveRepeat") { repeatState ->
                Icon(
                    imageVector = if (repeatState is RepeatState.One) SimpIcons.RepeatOne else SimpIcons.Repeat,
                    contentDescription = "Repeat",
                    tint = Color.White.copy(alpha = if (repeatState is RepeatState.None) 0.78f else 1f),
                    modifier = Modifier.size(18.dp),
                )
            }
        }
    }
}

@Composable
private fun ExpressiveConnectedSlot(
    shape: Shape,
    onClick: (() -> Unit)?,
    active: Boolean = false,
    content: @Composable () -> Unit,
) {
    val fill = if (active) Color(0x995E2B86) else Color(0x553A1C55)
    val surfaceModifier = Modifier.size(38.dp).border(1.dp, Color(0x99C084FC), CircleShape)
    if (onClick != null) {
        Surface(onClick = onClick, shape = CircleShape, color = fill, modifier = surfaceModifier) {
            Box(contentAlignment = Alignment.Center, modifier = Modifier.fillMaxSize()) { content() }
        }
    } else {
        Surface(shape = CircleShape, color = fill, modifier = surfaceModifier) {
            Box(contentAlignment = Alignment.Center, modifier = Modifier.fillMaxSize()) { content() }
        }
    }
}

@Composable
private fun ExpressiveOverflowRow(
    icon: ImageVector,
    label: String,
    onClick: () -> Unit,
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(14.dp),
        color = Color(0x333A1C55),
        modifier = Modifier.fillMaxWidth().height(44.dp),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(icon, contentDescription = null, tint = Color.White, modifier = Modifier.size(19.dp))
            Spacer(Modifier.width(12.dp))
            Text(label, style = typo().bodyMedium, color = Color.White)
        }
    }
}
