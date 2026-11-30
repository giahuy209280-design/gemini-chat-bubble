package io.github.geminichatbubble.bubble

import android.content.Context
import android.content.res.ColorStateList
import android.graphics.PixelFormat
import android.graphics.Point
import android.view.ContextThemeWrapper
import android.view.Gravity
import android.view.HapticFeedbackConstants
import android.view.LayoutInflater
import android.view.View
import android.view.WindowManager
import android.widget.FrameLayout
import androidx.core.content.ContextCompat
import io.github.geminichatbubble.R
import kotlin.math.hypot

/**
 * Bottom drag-to-dismiss target (✕) attached only while dragging the floating bubble
 * so it never triggers Android 12+ untrusted-touch blocking when idle.
 */
class DismissZone(
    private val context: Context,
    private val windowManager: WindowManager
) {
    private val themedContext = ContextThemeWrapper(context, R.style.Theme_GeminiChatBubble)
    private val rootView: View =
        LayoutInflater.from(themedContext).inflate(R.layout.overlay_dismiss_zone, null)
    private val targetView: FrameLayout = rootView.findViewById(R.id.dismissTargetCircle)

    private val captureRadiusPx = ScreenUtils.dp(context, 72).toDouble()
    private var highlighted = false

    private val layoutParams = WindowManager.LayoutParams(
        WindowManager.LayoutParams.MATCH_PARENT,
        WindowManager.LayoutParams.WRAP_CONTENT,
        ScreenUtils.overlayType(),
        WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
            WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE or
            WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS,
        PixelFormat.TRANSLUCENT
    ).apply {
        gravity = Gravity.BOTTOM or Gravity.CENTER_HORIZONTAL
    }

    fun show() {
        val insets = ScreenUtils.systemBarInsets(context, windowManager)
        val bottomMargin = insets.bottom + ScreenUtils.dp(context, 32)
        val targetLp = targetView.layoutParams as FrameLayout.LayoutParams
        targetLp.bottomMargin = bottomMargin
        targetView.layoutParams = targetLp

        setHighlighted(false, hapticView = null)

        if (!rootView.isAttachedToWindow) {
            rootView.alpha = 0f
            rootView.translationY = ScreenUtils.dp(context, 36).toFloat()
            windowManager.addView(rootView, layoutParams)
            rootView.animate()
                .alpha(1f)
                .translationY(0f)
                .setDuration(180L)
                .start()
        }
    }

    fun hide() {
        rootView.animate().cancel()
        targetView.animate().cancel()
        highlighted = false
        if (rootView.isAttachedToWindow) {
            windowManager.removeView(rootView)
        }
    }

    fun isBubbleInside(bubbleCenter: Point): Boolean {
        if (!rootView.isAttachedToWindow) return false
        val targetCenter = targetCenterOnScreen()
        val distance = hypot(
            (bubbleCenter.x - targetCenter.x).toDouble(),
            (bubbleCenter.y - targetCenter.y).toDouble()
        )
        return distance < captureRadiusPx
    }

    fun targetCenterOnScreen(): Point {
        val loc = IntArray(2)
        targetView.getLocationOnScreen(loc)
        val w = targetView.width.takeIf { it > 0 } ?: ScreenUtils.dp(context, 64)
        val h = targetView.height.takeIf { it > 0 } ?: ScreenUtils.dp(context, 64)
        return Point(loc[0] + w / 2, loc[1] + h / 2)
    }

    fun setHighlighted(active: Boolean, hapticView: View?) {
        if (highlighted == active) return
        highlighted = active

        if (active) {
            hapticView?.performHapticFeedback(HapticFeedbackConstants.VIRTUAL_KEY)
            targetView.animate().scaleX(1.25f).scaleY(1.25f).setDuration(140L).start()
            targetView.backgroundTintList = ColorStateList.valueOf(
                ContextCompat.getColor(context, R.color.error)
            )
        } else {
            targetView.animate().scaleX(1f).scaleY(1f).setDuration(140L).start()
            targetView.backgroundTintList = null
        }
    }
}
