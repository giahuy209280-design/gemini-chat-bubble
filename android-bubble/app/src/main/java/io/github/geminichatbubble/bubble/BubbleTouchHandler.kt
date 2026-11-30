package io.github.geminichatbubble.bubble

import android.content.Context
import android.view.MotionEvent
import android.view.View
import android.view.ViewConfiguration
import android.view.WindowManager
import kotlin.math.abs

/**
 * Distinguishes tap from drag using [ViewConfiguration.getScaledTouchSlop] and updates
 * overlay [WindowManager.LayoutParams] coordinates smoothly during drags.
 */
class BubbleTouchHandler(
    context: Context,
    private val windowManager: WindowManager,
    private val bubbleView: View,
    private val layoutParams: WindowManager.LayoutParams,
    private val onTouchActive: () -> Unit,
    private val onTap: () -> Unit,
    private val onDragStart: () -> Unit,
    private val onDragMove: (WindowManager.LayoutParams) -> Unit,
    private val onDragEnd: () -> Unit
) : View.OnTouchListener {

    private val touchSlop = ViewConfiguration.get(context).scaledTouchSlop
    private var initialX = 0
    private var initialY = 0
    private var initialTouchX = 0f
    private var initialTouchY = 0f
    private var isDragging = false

    override fun onTouch(v: View, event: MotionEvent): Boolean {
        when (event.actionMasked) {
            MotionEvent.ACTION_DOWN -> {
                onTouchActive()
                initialX = layoutParams.x
                initialY = layoutParams.y
                initialTouchX = event.rawX
                initialTouchY = event.rawY
                isDragging = false
                return true
            }

            MotionEvent.ACTION_MOVE -> {
                val dx = (event.rawX - initialTouchX).toInt()
                val dy = (event.rawY - initialTouchY).toInt()

                if (!isDragging && (abs(dx) > touchSlop || abs(dy) > touchSlop)) {
                    isDragging = true
                    onDragStart()
                }

                if (isDragging) {
                    layoutParams.x = initialX + dx
                    layoutParams.y = initialY + dy
                    if (bubbleView.isAttachedToWindow) {
                        windowManager.updateViewLayout(bubbleView, layoutParams)
                    }
                    onDragMove(layoutParams)
                }
                return true
            }

            MotionEvent.ACTION_UP -> {
                if (!isDragging) {
                    v.performClick()
                    onTap()
                } else {
                    isDragging = false
                    onDragEnd()
                }
                return true
            }

            MotionEvent.ACTION_CANCEL -> {
                if (isDragging) {
                    isDragging = false
                    onDragEnd()
                }
                return true
            }
        }
        return false
    }
}
