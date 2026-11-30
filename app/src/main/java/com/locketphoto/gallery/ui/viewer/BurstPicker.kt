package com.locketphoto.gallery.ui.viewer

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.itemsIndexed
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.OpenInFull
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil3.compose.AsyncImage
import coil3.request.ImageRequest
import com.locketphoto.gallery.data.MediaItem
import com.locketphoto.gallery.thumbs.Thumb
import com.locketphoto.gallery.ui.components.TrashRed
import com.locketphoto.gallery.ui.theme.Gold
import kotlin.math.roundToInt

private val PickerBg = Color(0xFF0F0E12)

/**
 * Photos taken in quick succession, side by side: tap the ones to get rid of,
 * then trash them in one go (they stay in the trash for 30 days).
 */
@Composable
fun BurstPicker(
    burst: List<MediaItem>,
    thumbPx: Int,
    onTrash: (List<MediaItem>) -> Unit,
    onClose: () -> Unit,
) {
    // Oldest first, so it reads in the order they were taken.
    val shots = remember(burst) { burst.sortedBy { it.takenAt } }
    var marked by remember(burst) { mutableStateOf(emptySet<Long>()) }
    var peekAt by remember(burst) { mutableStateOf<Int?>(null) }
    val haptics = LocalHapticFeedback.current
    fun toggle(id: Long) {
        haptics.performHapticFeedback(HapticFeedbackType.SegmentTick)
        marked = if (id in marked) marked - id else marked + id
    }

    BackHandler { if (peekAt != null) peekAt = null else onClose() }

    Box(Modifier.fillMaxSize().background(PickerBg).clickable(enabled = false) {}) {
        Column(Modifier.fillMaxSize()) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .fillMaxWidth()
                    .windowInsetsPadding(WindowInsets.statusBars)
                    .padding(horizontal = 4.dp, vertical = 6.dp),
            ) {
                IconButton(onClick = onClose) { Icon(Icons.Rounded.Close, "Close", tint = Color.White) }
                Column(Modifier.weight(1f).padding(start = 4.dp)) {
                    Text("${shots.size} photos taken together", color = Color.White, fontSize = 16.sp, fontWeight = FontWeight.SemiBold)
                    Text("Tap the ones you don't want", color = Color.White.copy(alpha = 0.7f), fontSize = 12.sp)
                }
                // Common case: keep the best one. Mark everything, then tap the keeper.
                TextButton(onClick = {
                    haptics.performHapticFeedback(HapticFeedbackType.SegmentTick)
                    marked = if (marked.size == shots.size) emptySet() else shots.map { it.id }.toSet()
                }) { Text(if (marked.size == shots.size) "Keep all" else "Mark all", color = Gold) }
            }

            LazyVerticalGrid(
                columns = GridCells.Fixed(if (shots.size <= 4) 2 else 3),
                contentPadding = PaddingValues(10.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.weight(1f),
            ) {
                // Same camera, same moment: one shape fits all, so the rows line up.
                val ratio = shots.first().aspect.takeIf { it > 0f }?.coerceIn(0.5f, 1.6f) ?: 0.75f
                itemsIndexed(shots, key = { _, it -> it.id }) { i, item ->
                    BurstCell(
                        item = item,
                        number = i + 1,
                        ratio = ratio,
                        thumbPx = thumbPx * 2,
                        trash = item.id in marked,
                        onToggle = { toggle(item.id) },
                        onPeek = { peekAt = i },
                    )
                }
            }

            val keep = shots.size - marked.size
            Row(
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .fillMaxWidth()
                    .windowInsetsPadding(WindowInsets.navigationBars)
                    .padding(horizontal = 16.dp, vertical = 12.dp),
            ) {
                Text(
                    if (marked.isEmpty()) "Keeping all ${shots.size}" else "Keeping $keep of ${shots.size}",
                    color = Color.White.copy(alpha = 0.8f),
                    modifier = Modifier.weight(1f),
                )
                if (marked.isEmpty()) {
                    OutlinedButton(onClick = onClose, border = BorderStroke(1.dp, Color.White.copy(alpha = 0.4f))) {
                        Text("Done", color = Color.White)
                    }
                } else {
                    Button(
                        onClick = { onTrash(shots.filter { it.id in marked }) },
                        colors = ButtonDefaults.buttonColors(containerColor = TrashRed, contentColor = Color.White),
                    ) {
                        Icon(Icons.Outlined.Delete, null, Modifier.size(18.dp))
                        Text("  Trash ${marked.size}")
                    }
                }
            }
        }

        AnimatedVisibility(
            visible = peekAt != null,
            enter = fadeIn() + scaleIn(initialScale = 0.92f),
            exit = fadeOut() + scaleOut(targetScale = 0.92f),
        ) {
            BurstPeek(
                shots = shots,
                start = peekAt ?: 0,
                marked = marked,
                onToggle = ::toggle,
                onClose = { peekAt = null },
            )
        }
    }
}

@Composable
private fun BurstCell(
    item: MediaItem,
    number: Int,
    ratio: Float,
    thumbPx: Int,
    trash: Boolean,
    onToggle: () -> Unit,
    onPeek: () -> Unit,
) {
    val bouncy = spring<Float>(dampingRatio = 0.45f, stiffness = Spring.StiffnessMedium)
    val scale by animateFloatAsState(if (trash) 0.9f else 1f, bouncy, label = "cellScale")
    val dim by animateFloatAsState(if (trash) 0.55f else 0f, label = "cellDim")
    val shape = RoundedCornerShape(14.dp)
    Box(
        Modifier
            .aspectRatio(ratio)
            .graphicsLayer { scaleX = scale; scaleY = scale }
            .clip(shape)
            .border(if (trash) 2.dp else 0.dp, if (trash) TrashRed else Color.Transparent, shape)
            .clickable(onClick = onToggle),
    ) {
        AsyncImage(
            model = Thumb(item.uri, thumbPx, item.modifiedAt),
            contentDescription = "Photo $number",
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxSize(),
        )
        Box(Modifier.fillMaxSize().background(Color.Black.copy(alpha = dim)))
        Text(
            "$number",
            color = Color.White,
            fontSize = 11.sp,
            fontWeight = FontWeight.Bold,
            modifier = Modifier
                .align(Alignment.TopStart)
                .padding(6.dp)
                .background(Color.Black.copy(alpha = 0.45f), CircleShape)
                .padding(horizontal = 7.dp, vertical = 2.dp),
        )
        Icon(
            Icons.Rounded.OpenInFull,
            "View larger",
            tint = Color.White,
            modifier = Modifier
                .align(Alignment.TopEnd)
                .padding(4.dp)
                .size(32.dp)
                .clip(CircleShape)
                .clickable(onClick = onPeek)
                .background(Color.Black.copy(alpha = 0.45f), CircleShape)
                .padding(8.dp),
        )
        AnimatedVisibility(
            visible = trash,
            enter = scaleIn(spring(dampingRatio = 0.4f, stiffness = Spring.StiffnessMedium), initialScale = 0.3f) + fadeIn(),
            exit = scaleOut() + fadeOut(),
            modifier = Modifier.align(Alignment.Center),
        ) {
            Icon(
                Icons.Rounded.Delete,
                "Will be trashed",
                tint = Color.White,
                modifier = Modifier.size(44.dp).background(TrashRed, CircleShape).padding(10.dp),
            )
        }
        AnimatedVisibility(
            visible = !trash,
            enter = scaleIn(spring(dampingRatio = 0.4f, stiffness = Spring.StiffnessMedium), initialScale = 0.3f) + fadeIn(),
            exit = scaleOut() + fadeOut(),
            modifier = Modifier.align(Alignment.BottomEnd).padding(6.dp),
        ) {
            Icon(
                Icons.Rounded.Check,
                "Keeping",
                tint = Color(0xFF231A06),
                modifier = Modifier.size(22.dp).background(Gold, CircleShape).padding(3.dp),
            )
        }
    }
}

/** Full-size, swipeable view of the burst, to compare details before choosing. */
@Composable
private fun BurstPeek(
    shots: List<MediaItem>,
    start: Int,
    marked: Set<Long>,
    onToggle: (Long) -> Unit,
    onClose: () -> Unit,
) {
    val pager = rememberPagerState(initialPage = start.coerceIn(0, shots.lastIndex)) { shots.size }
    val context = LocalContext.current
    val density = LocalDensity.current
    Box(Modifier.fillMaxSize().background(Color.Black).clickable(enabled = false) {}) {
        BoxWithConstraints(Modifier.fillMaxSize()) {
            val wPx = with(density) { maxWidth.toPx() }.roundToInt().coerceIn(1, 4096)
            val hPx = with(density) { maxHeight.toPx() }.roundToInt().coerceIn(1, 4096)
            HorizontalPager(state = pager, pageSpacing = 16.dp, key = { shots[it].id }, modifier = Modifier.fillMaxSize()) { page ->
                val item = shots[page]
                AsyncImage(
                    model = remember(item.id) {
                        ImageRequest.Builder(context)
                            .data(item.uri)
                            .size(wPx, hPx)
                            .memoryCacheKeyExtra("v", item.modifiedAt.toString())
                            .build()
                    },
                    contentDescription = "Photo ${page + 1}",
                    contentScale = ContentScale.Fit,
                    modifier = Modifier.fillMaxSize(),
                )
            }
        }
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier
                .fillMaxWidth()
                .windowInsetsPadding(WindowInsets.statusBars)
                .padding(horizontal = 4.dp, vertical = 6.dp),
        ) {
            IconButton(onClick = onClose) { Icon(Icons.Rounded.Close, "Back to all", tint = Color.White) }
            Text("${pager.currentPage + 1} of ${shots.size}", color = Color.White, fontSize = 16.sp, fontWeight = FontWeight.SemiBold)
        }
        val current = shots.getOrNull(pager.currentPage)
        if (current != null) {
            val trash = current.id in marked
            Row(
                horizontalArrangement = Arrangement.Center,
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .fillMaxWidth()
                    .windowInsetsPadding(WindowInsets.navigationBars)
                    .padding(16.dp),
            ) {
                Button(
                    onClick = { onToggle(current.id) },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = if (trash) TrashRed else Gold,
                        contentColor = if (trash) Color.White else Color(0xFF231A06),
                    ),
                ) {
                    Icon(if (trash) Icons.Rounded.Delete else Icons.Rounded.Check, null, Modifier.size(18.dp))
                    Spacer(Modifier.size(8.dp))
                    Text(if (trash) "Trashing — tap to keep" else "Keeping — tap to trash")
                }
            }
        }
    }
}
