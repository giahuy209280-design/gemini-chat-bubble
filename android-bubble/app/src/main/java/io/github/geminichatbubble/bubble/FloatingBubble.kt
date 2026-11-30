package io.github.geminichatbubble.bubble

import android.animation.Animator
import android.animation.AnimatorListenerAdapter
import android.animation.ValueAnimator
import android.content.Context
import android.graphics.PixelFormat
import android.graphics.Point
import android.os.Handler
import android.os.Looper
import android.view.ContextThemeWrapper
import android.view.Gravity
import android.view.LayoutInflater
import android.view.View
import android.view.WindowManager
import android.view.animation.OvershootInterpolator
import io.github.geminichatbubble.R
import io.github.geminichatbubble.data.SettingsStore

/**
 * Manages the floating circular Gemini bubble view, edge-snapping physics,
 * and automatic idle opacity dimming (0.6f after 3 seconds).
 */
class FloatingBubble(
    private val context: Context,
    private val windowManager: WindowManager,
    private val settingsStore: SettingsStore,
    onTap: () -> Unit,
    onDragStart: () -> Unit,
    onDragMove: (WindowManager.LayoutParams) -> Unit,
    onDragEnd: () -> Unit
) {
    private val themedContext = ContextThemeWrapper(context, R.style.Theme_GeminiChatBubble)
    val view: View = LayoutInflater.from(themedContext).inflate(R.layout.overlay_bubble, null)

    private val bubbleSizePx = ScreenUtils.dp(context, 58)
    private val edgeMarginPx = ScreenUtils.dp(context, 8)
    private val handler = Handler(Looper.getMainLooper())
    private var snapAnimator: ValueAnimator? = null
    private var dismissAnimator: ValueAnimator? = null
    private var fadeSuspended = false

    private val idleFadeRunnable = Runnable {
        if (!fadeSuspended && view.isAttachedToWindow) {
            view.animate().alpha(IDLE_ALPHA).setDuration(FADE_OUT_MS).start()
        }
    }

    val layoutParams: WindowManager.LayoutParams = WindowManager.LayoutParams(
        WindowManager.LayoutParams.WRAP_CONTENT,
        WindowManager.LayoutParams.WRAP_CONTENT,
        ScreenUtils.overlayType(),
        WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
            WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS,
        PixelFormat.TRANSLUCENT
    ).apply {
        gravity = Gravity.TOP or Gravity.START
        val screen = ScreenUtils.screenSize(context, windowManager)
        val insets = ScreenUtils.systemBarInsets(context, windowManager)
        x = if (settingsStore.bubbleOnRightSide) {
            screen.x - bubbleSizePx - edgeMarginPx
        } else {
            edgeMarginPx
        }
        val savedY = settingsStore.bubbleY
        val defaultY = (screen.y * 0.30f).toInt()
        val maxY = (screen.y - bubbleSizePx - insets.bottom).coerceAtLeast(insets.top)
        y = (if (savedY >= 0) savedY else defaultY).coerceIn(insets.top, maxY)
    }

    init {
        val touchHandler = BubbleTouchHandler(
            context = context,
            windowManager = windowManager,
            bubbleView = view,
            layoutParams = layoutParams,
            onTouchActive = { markActive() },
            onTap = {
                markActive()
                onTap()
            },
            onDragStart = {
                snapAnimator?.cancel()
                setFadeSuspended(true)
                onDragStart()
            },
            onDragMove = onDragMove,
            onDragEnd = {
                setFadeSuspended(false)
                onDragEnd()
            }
        )
        view.setOnTouchListener(touchHandler)
    }

    fun attach() {
        if (!view.isAttachedToWindow) {
            windowManager.addView(view, layoutParams)
            markActive()
        }
    }

    fun markActive() {
        handler.removeCallbacks(idleFadeRunnable)
        view.animate().cancel()
        view.animate().alpha(1f).setDuration(FADE_IN_MS).start()
        if (!fadeSuspended) {
            handler.postDelayed(idleFadeRunnable, IDLE_TIMEOUT_MS)
        }
    }

    fun setFadeSuspended(suspended: Boolean) {
        fadeSuspended = suspended
        if (suspended) {
            handler.removeCallbacks(idleFadeRunnable)
            view.animate().cancel()
            view.animate().alpha(1f).setDuration(FADE_IN_MS).start()
        } else {
            markActive()
        }
    }

    fun snapToEdge() {
        snapAnimator?.cancel()
        val screen = ScreenUtils.screenSize(context, windowManager)
        val insets = ScreenUtils.systemBarInsets(context, windowManager)
        val width = view.width.takeIf { it > 0 } ?: bubbleSizePx
        val height = view.height.takeIf { it > 0 } ?: bubbleSizePx

        val minY = insets.top
        val maxY = (screen.y - height - insets.bottom).coerceAtLeast(minY)
        val clampedY = layoutParams.y.coerceIn(minY, maxY)
        val onRight = layoutParams.x + width / 2 >= screen.x / 2
        val targetX = if (onRight) {
            (screen.x - width - edgeMarginPx).coerceAtLeast(edgeMarginPx)
        } else {
            edgeMarginPx
        }

        val startX = layoutParams.x
        val startY = layoutParams.y

        snapAnimator = ValueAnimator.ofFloat(0f, 1f).apply {
            duration = SNAP_DURATION_MS
            interpolator = OvershootInterpolator(0.8f)
            addUpdateListener { anim ->
                val f = anim.animatedValue as Float
                layoutParams.x = (startX + (targetX - startX) * f).toInt()
                layoutParams.y = (startY + (clampedY - startY) * f).toInt()
                if (view.isAttachedToWindow) {
                    windowManager.updateViewLayout(view, layoutParams)
                }
            }
            addListener(object : AnimatorListenerAdapter() {
                override fun onAnimationEnd(animation: Animator) {
                    settingsStore.bubbleOnRightSide = onRight
                    settingsStore.bubbleY = clampedY
                    markActive()
                }
            })
            start()
        }
    }

    fun onConfigurationChanged() {
        val screen = ScreenUtils.screenSize(context, windowManager)
        val insets = ScreenUtils.systemBarInsets(context, windowManager)
        val width = view.width.takeIf { it > 0 } ?: bubbleSizePx
        val height = view.height.takeIf { it > 0 } ?: bubbleSizePx
        val minY = insets.top
        val maxY = (screen.y - height - insets.bottom).coerceAtLeast(minY)

        layoutParams.x = if (settingsStore.bubbleOnRightSide) {
            (screen.x - width - edgeMarginPx).coerceAtLeast(edgeMarginPx)
        } else {
            edgeMarginPx
        }
        layoutParams.y = layoutParams.y.coerceIn(minY, maxY)
        if (view.isAttachedToWindow) {
            windowManager.updateViewLayout(view, layoutParams)
        }
    }

    fun centerOnScreen(): Point {
        val loc = IntArray(2)
        view.getLocationOnScreen(loc)
        val w = view.width.takeIf { it > 0 } ?: bubbleSizePx
        val h = view.height.takeIf { it > 0 } ?: bubbleSizePx
        return Point(loc[0] + w / 2, loc[1] + h / 2)
    }

    fun animateIntoTarget(targetCenterX: Int, targetCenterY: Int, onDone: () -> Unit) {
        snapAnimator?.cancel()
        dismissAnimator?.cancel()
        val w = view.width.takeIf { it > 0 } ?: bubbleSizePx
        val h = view.height.takeIf { it > 0 } ?: bubbleSizePx
        val startX = layoutParams.x
        val startY = layoutParams.y
        val endX = targetCenterX - w / 2
        val endY = targetCenterY - h / 2

        view.animate().scaleX(0.35f).scaleY(0.35f).alpha(0f).setDuration(180L).start()
        dismissAnimator = ValueAnimator.ofFloat(0f, 1f).apply {
            duration = 180L
            addUpdateListener { anim ->
                val f = anim.animatedValue as Float
                layoutParams.x = (startX + (endX - startX) * f).toInt()
                layoutParams.y = (startY + (endY - startY) * f).toInt()
                if (view.isAttachedToWindow) {
                    windowManager.updateViewLayout(view, layoutParams)
                }
            }
            addListener(object : AnimatorListenerAdapter() {
                override fun onAnimationEnd(animation: Animator) {
                    onDone()
                }
            })
            start()
        }
    }

    fun remove() {
        handler.removeCallbacks(idleFadeRunnable)
        snapAnimator?.cancel()
        dismissAnimator?.cancel()
        view.animate().cancel()
        if (view.isAttachedToWindow) {
            windowManager.removeView(view)
        }
    }

    companion object {
        private const val IDLE_TIMEOUT_MS = 3000L
        private const val IDLE_ALPHA = 0.6f
        private const val FADE_IN_MS = 150L
        private const val FADE_OUT_MS = 300L
        private const val SNAP_DURATION_MS = 250L
    }
}
