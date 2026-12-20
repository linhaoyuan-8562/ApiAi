package com.apiai.client.ui

import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.unit.dp

@Composable
internal fun ScrollingList(
    modifier: Modifier = Modifier,
    state: LazyListState = rememberLazyListState(),
    reverseLayout: Boolean = false,
    contentPadding: PaddingValues = PaddingValues(0.dp),
    verticalArrangement: Arrangement.Vertical = Arrangement.Top,
    horizontalAlignment: Alignment.Horizontal = Alignment.Start,
    content: LazyListScope.() -> Unit,
) {
    val dark = MaterialTheme.colorScheme.background.luminance() < 0.5f
    val color = if (dark) Color(0x999CA5B0) else Color(0x8876818F)
    LazyColumn(
        modifier.drawWithContent {
            drawContent()
            if (!state.canScrollForward && !state.canScrollBackward) return@drawWithContent
            val info = state.layoutInfo
            val visible = info.visibleItemsInfo
            if (visible.isEmpty() || size.height == 0f) return@drawWithContent
            val avg = visible.sumOf { it.size }.toFloat().coerceAtLeast(1f) / visible.size
            val total = (avg + info.mainAxisItemSpacing) * info.totalItemsCount +
                info.beforeContentPadding + info.afterContentPadding
            val height = (size.height * size.height / total).coerceAtLeast(24.dp.toPx()).coerceAtMost(size.height * .9f)
            val position = state.firstVisibleItemIndex * avg + state.firstVisibleItemScrollOffset
            val fraction = when {
                !state.canScrollBackward -> 0f
                !state.canScrollForward -> 1f
                else -> (position / (total - size.height).coerceAtLeast(1f)).coerceIn(0f, 1f)
            }
            val y = (size.height - height) * if (reverseLayout) 1 - fraction else fraction
            val width = 4.dp.toPx()
            drawRoundRect(color, Offset(size.width - width, y), Size(width, height), CornerRadius(width / 2))
        },
        state = state,
        reverseLayout = reverseLayout,
        contentPadding = contentPadding,
        verticalArrangement = verticalArrangement,
        horizontalAlignment = horizontalAlignment,
        content = content,
    )
}
