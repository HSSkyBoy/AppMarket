package top.app.market.ui.screen

import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.ui.unit.dp
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class TodayGridColumnsTest {
    @Test
    fun phonePortraitStaysSingleColumn() {
        assertEquals(1, todayGridColumns(308.dp).fixedCount())
        assertEquals(1, todayGridColumns(364.dp).fixedCount())
    }

    @Test
    fun foldableInnerScreenUsesTwoColumns() {
        // 折叠屏展开（竖屏）扣除侧边导航栏与页面边距后的典型可用宽度
        assertEquals(2, todayGridColumns(400.dp).fixedCount())
        assertEquals(2, todayGridColumns(516.dp).fixedCount())
        assertEquals(2, todayGridColumns(680.dp).fixedCount())
    }

    @Test
    fun wideScreenKeepsAdaptiveColumnCount() {
        assertTrue(todayGridColumns(960.dp) is GridCells.Adaptive)
        assertTrue(todayGridColumns(1050.dp) is GridCells.Adaptive)
        assertTrue(todayGridColumns(1400.dp) is GridCells.Adaptive)
    }
}

private fun GridCells.fixedCount(): Int = when (this) {
    is GridCells.Fixed -> count
    else -> error("expected a fixed column count, got $this")
}
