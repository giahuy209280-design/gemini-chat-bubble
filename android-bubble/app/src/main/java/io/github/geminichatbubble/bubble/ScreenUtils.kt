package io.github.geminichatbubble.bubble

import android.annotation.SuppressLint
import android.content.Context
import android.graphics.Point
import android.os.Build
import android.view.WindowInsets
import android.view.WindowManager

data class BarInsets(val top: Int, val bottom: Int)

/**
 * Display metrics and overlay type helpers supporting API 26 through API 36.
 */
object ScreenUtils {

    fun screenSize(context: Context, windowManager: WindowManager): Point {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            val bounds = windowManager.currentWindowMetrics.bounds
            return Point(bounds.width(), bounds.height())
        }
        val size = Point()
        @Suppress("DEPRECATION")
        windowManager.defaultDisplay.getRealSize(size)
        return size
    }

    @SuppressLint("InternalInsetResource", "DiscouragedApi")
    fun systemBarInsets(context: Context, windowManager: WindowManager): BarInsets {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            val insets = windowManager.currentWindowMetrics.windowInsets
                .getInsetsIgnoringVisibility(WindowInsets.Type.systemBars())
            return BarInsets(insets.top, insets.bottom)
        }
        val statusResId = context.resources.getIdentifier("status_bar_height", "dimen", "android")
        val statusHeight = if (statusResId > 0) {
            context.resources.getDimensionPixelSize(statusResId)
        } else {
            dp(context, 24)
        }
        return BarInsets(statusHeight, dp(context, 48))
    }

    fun dp(context: Context, value: Int): Int {
        return (value * context.resources.displayMetrics.density).toInt()
    }

    fun overlayType(): Int = WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY
}
