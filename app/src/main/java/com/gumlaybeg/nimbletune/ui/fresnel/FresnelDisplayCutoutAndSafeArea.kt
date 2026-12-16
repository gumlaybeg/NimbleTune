package com.gumlaybeg.nimbletune.ui.fresnel

import android.graphics.Insets
import android.os.Build
import android.view.DisplayCutout
import android.view.View
import android.view.WindowInsets
import android.view.WindowInsetsAnimation
import android.view.WindowManager
import androidx.annotation.RequiresApi
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.WindowInsets as ComposeWindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.boundsInWindow
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalView
import java.util.WeakHashMap

/** Controls horizontal hardware-safe spacing without changing vertical insets or sidebar space. */
val LocalFresnelHorizontalSafeAreaEnabled = compositionLocalOf { true }

/**
 * Drawing-safe insets that follow [LocalFresnelHorizontalSafeAreaEnabled].
 */
val ComposeWindowInsets.Companion.fresnelSafeDrawing: ComposeWindowInsets
    @Composable
    get() = if (LocalFresnelHorizontalSafeAreaEnabled.current) {
        safeDrawing
    } else {
        safeDrawing.only(WindowInsetsSides.Vertical)
    }

fun Modifier.fresnelHorizontalEdgeToEdgeImpl(): Modifier = this

fun fresnelHorizontalContentPaddingImpl(padding: PaddingValues): PaddingValues = padding

/**
 * Repairs missing display-cutout insets on Android OEM builds.
 */
@Composable
fun ProvideFresnelDisplayCutoutFix() {
    if (Build.VERSION.SDK_INT < Build.VERSION_CODES.R || !LocalFresnelDisplayCutoutFixEnabled.current) {
        return
    }

    val view = LocalView.current
    DisposableEffect(view) {
        val targetView = (view.parent as? View) ?: view.rootView
        synchronized(cutoutFixRegistrations) {
            val registration = cutoutFixRegistrations[targetView] ?: CutoutFixRegistration(targetView).also {
                cutoutFixRegistrations[targetView] = it
                it.install()
            }
            registration.refCount++
        }

        onDispose {
            synchronized(cutoutFixRegistrations) {
                val registration = cutoutFixRegistrations[targetView] ?: return@synchronized
                if (--registration.refCount <= 0) {
                    cutoutFixRegistrations.remove(targetView)
                    registration.uninstall()
                }
            }
        }
    }
}

val LocalFresnelDisplayCutoutFixEnabled = staticCompositionLocalOf { true }

private val cutoutFixRegistrations = WeakHashMap<View, CutoutFixRegistration>()

@RequiresApi(Build.VERSION_CODES.R)
private class CutoutFixRegistration(private val view: View) {
    var refCount: Int = 0

    private var resolved = false
    private var cutout: DisplayCutout? = null
    private var cutoutInsets: Insets = Insets.of(0, 0, 0, 0)

    private val insetsListener = View.OnApplyWindowInsetsListener { v, insets ->
        resolve()
        v.onApplyWindowInsets(fix(insets))
    }

    private val animationCallback = object : WindowInsetsAnimation.Callback(
        DISPATCH_MODE_CONTINUE_ON_SUBTREE,
    ) {
        override fun onProgress(
            insets: WindowInsets,
            runningAnimations: MutableList<WindowInsetsAnimation>,
        ): WindowInsets {
            if (!resolved) resolve()
            return fix(insets)
        }
    }

    private val attachListener = object : View.OnAttachStateChangeListener {
        override fun onViewAttachedToWindow(v: View) {
            v.requestApplyInsets()
        }

        override fun onViewDetachedFromWindow(v: View) = Unit
    }

    fun install() {
        view.setOnApplyWindowInsetsListener(insetsListener)
        view.setWindowInsetsAnimationCallback(animationCallback)
        view.addOnAttachStateChangeListener(attachListener)
        if (view.isAttachedToWindow) view.requestApplyInsets()
    }

    fun uninstall() {
        view.setOnApplyWindowInsetsListener(null)
        view.setWindowInsetsAnimationCallback(null)
        view.removeOnAttachStateChangeListener(attachListener)
    }

    private fun resolve() {
        resolved = true
        val currentCutout = view.context.getSystemService(WindowManager::class.java)
            ?.currentWindowMetrics?.windowInsets?.displayCutout
        cutout = currentCutout
        cutoutInsets = if (currentCutout == null) {
            Insets.of(0, 0, 0, 0)
        } else {
            Insets.of(
                currentCutout.safeInsetLeft,
                currentCutout.safeInsetTop,
                currentCutout.safeInsetRight,
                currentCutout.safeInsetBottom,
            )
        }
    }

    private fun fix(insets: WindowInsets): WindowInsets {
        val systemCutout = insets.getInsets(WindowInsets.Type.displayCutout())
        val left = maxOf(systemCutout.left, cutoutInsets.left)
        val top = maxOf(systemCutout.top, cutoutInsets.top)
        val right = maxOf(systemCutout.right, cutoutInsets.right)
        val bottom = maxOf(systemCutout.bottom, cutoutInsets.bottom)
        val currentCutout = cutout ?: return insets
        if (left == systemCutout.left && top == systemCutout.top &&
            right == systemCutout.right && bottom == systemCutout.bottom
        ) {
            return insets
        }
        return WindowInsets.Builder(insets)
            .setDisplayCutout(currentCutout)
            .setInsets(WindowInsets.Type.displayCutout(), Insets.of(left, top, right, bottom))
            .build()
    }
}

/** Window-local regions whose own gestures take priority over a full-page swipe back. */
@Stable
class FresnelSwipeBackExclusionRegistry {
    private val regions = mutableMapOf<Any, LayoutCoordinates>()

    fun hitTest(windowPosition: Offset): Boolean {
        var hit = false
        val iterator = regions.values.iterator()
        while (iterator.hasNext()) {
            val coordinates = iterator.next()
            if (!coordinates.isAttached) {
                iterator.remove()
            } else if (coordinates.boundsInWindow().contains(windowPosition)) {
                hit = true
            }
        }
        return hit
    }

    internal fun register(key: Any, coordinates: LayoutCoordinates) {
        regions[key] = coordinates
    }

    internal fun unregister(key: Any) {
        regions.remove(key)
    }
}

val LocalFresnelSwipeBackExclusions = staticCompositionLocalOf<FresnelSwipeBackExclusionRegistry?> { null }

fun Modifier.swipeBackExcluded(enabled: Boolean = true): Modifier = composed {
    val registry = LocalFresnelSwipeBackExclusions.current
    if (!enabled || registry == null) this else {
        val key = remember { Any() }
        DisposableEffect(registry) {
            onDispose { registry.unregister(key) }
        }
        onGloballyPositioned { coordinates -> registry.register(key, coordinates) }
    }
}
