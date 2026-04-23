package cat.oscar.plantyourday.utils

import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

fun Modifier.simpleVerticalScrollbar(
    state: LazyListState,
    width: Dp = 4.dp
): Modifier {
    return this.drawWithContent {
        drawContent()

        val firstVisibleElementIndex = state.layoutInfo.visibleItemsInfo.firstOrNull()?.index
        if (firstVisibleElementIndex != null) {
            val elementCount = state.layoutInfo.totalItemsCount
            val viewPortHeight = size.height
            val scrollbarHeight = viewPortHeight / elementCount * state.layoutInfo.visibleItemsInfo.size
            val scrollbarOffsetY = viewPortHeight / elementCount * state.firstVisibleItemIndex

            drawRect(
                color = Color.Gray.copy(alpha = 0.5f),
                topLeft = Offset(size.width - width.toPx(), scrollbarOffsetY),
                size = Size(width.toPx(), scrollbarHeight)
            )
        }
    }
}