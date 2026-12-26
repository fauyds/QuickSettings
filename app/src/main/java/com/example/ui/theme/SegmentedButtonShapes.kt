package com.example.ui.theme

import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.CornerSize
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/**
 * Segmented Button Shapes for selector button rows.
 *
 * Requirements:
 * - Selected buttons: round corners (CircleShape / pill shape).
 * - Non-selected buttons: 8dp corners for both outer and inner corners.
 */
object SegmentedButtonShapes {
    val InnerCorner: Dp = 4.dp
    val OuterCorner: Dp = 50.dp

    fun getShape(
        index: Int,
        count: Int,
        isSelected: Boolean,
        hasUnselectedNeighborLeft: Boolean = false,
        hasUnselectedNeighborRight: Boolean = false,
        innerCorner: Dp = InnerCorner,
        outerCorner: Dp = OuterCorner
    ): Shape {
        if (isSelected || count <= 1) {
            return CircleShape
        }

        val isFirst = (index == 0)
        val isLast = (index == count - 1)

        return when {
            isFirst -> RoundedCornerShape(
                topStart = outerCorner,
                bottomStart = outerCorner,
                topEnd = innerCorner,
                bottomEnd = innerCorner
            )
            isLast -> RoundedCornerShape(
                topStart = innerCorner,
                bottomStart = innerCorner,
                topEnd = outerCorner,
                bottomEnd = outerCorner
            )
            else -> RoundedCornerShape(innerCorner)
        }
    }

    fun <T> getShape(
        item: T,
        items: List<T>,
        selectedItem: T?,
        innerCorner: Dp = InnerCorner,
        outerCorner: Dp = OuterCorner
    ): Shape {
        val isSelected = (item == selectedItem)
        if (isSelected || items.size <= 1) return CircleShape

        val index = items.indexOf(item)
        val count = items.size
        if (index == -1) return CircleShape

        val isFirst = (index == 0)
        val isLast = (index == count - 1)

        return when {
            isFirst -> RoundedCornerShape(
                topStart = outerCorner,
                bottomStart = outerCorner,
                topEnd = innerCorner,
                bottomEnd = innerCorner
            )
            isLast -> RoundedCornerShape(
                topStart = innerCorner,
                bottomStart = innerCorner,
                topEnd = outerCorner,
                bottomEnd = outerCorner
            )
            else -> RoundedCornerShape(innerCorner)
        }
    }

    @androidx.compose.runtime.Composable
    fun animateShape(
        index: Int,
        count: Int,
        isSelected: Boolean,
        pressProgress: Float = 0f,
        innerCorner: Dp = InnerCorner,
        outerCorner: Dp = OuterCorner,
        pressedCorner: Dp = 12.dp
    ): Shape {
        if (LocalIsMaterial2Settings.current) {
            return RoundedCornerShape(4.dp)
        }
        val isFirst = (index == 0)
        val isLast = (index == count - 1)
        val ts: Dp
        val te: Dp
        val be: Dp
        val bs: Dp
        if (isSelected || count <= 1) {
            ts = outerCorner
            te = outerCorner
            be = outerCorner
            bs = outerCorner
        } else {
            ts = if (isFirst) outerCorner else innerCorner
            bs = if (isFirst) outerCorner else innerCorner
            te = if (isLast) outerCorner else innerCorner
            be = if (isLast) outerCorner else innerCorner
        }
        return animateExpressiveFourCornerShape(
            topStart = ts,
            topEnd = te,
            bottomEnd = be,
            bottomStart = bs,
            pressProgress = pressProgress,
            pressedCorner = pressedCorner
        )
    }

    @androidx.compose.runtime.Composable
    fun <T> animateShape(
        item: T,
        items: List<T>,
        selectedItem: T?,
        pressProgress: Float = 0f,
        innerCorner: Dp = InnerCorner,
        outerCorner: Dp = OuterCorner,
        pressedCorner: Dp = 12.dp
    ): Shape {
        val isSelected = (item == selectedItem)
        val index = items.indexOf(item).coerceAtLeast(0)
        return animateShape(
            index = index,
            count = items.size,
            isSelected = isSelected,
            pressProgress = pressProgress,
            innerCorner = innerCorner,
            outerCorner = outerCorner,
            pressedCorner = pressedCorner
        )
    }
}
