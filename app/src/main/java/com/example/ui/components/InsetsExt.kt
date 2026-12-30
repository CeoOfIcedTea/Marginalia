package com.example.ui.components

import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.displayCutout
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsIgnoringVisibility
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.LocalViewConfiguration
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat

/**
 * Reserves dedicated breathing room at the top of fullscreen screens so toolbars
 * and headers sit cleanly below the hidden notification-bar / display-cutout zone
 * rather than sliding up to the very edge of the screen.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun immersiveTopInsetDp(minTop: Dp = 28.dp): Dp {
    val density = LocalDensity.current
    val statusIgnoringPx = WindowInsets.statusBarsIgnoringVisibility.getTop(density)
    val cutoutPx = WindowInsets.displayCutout.getTop(density)
    val resolvedDp = with(density) { maxOf(statusIgnoringPx, cutoutPx).toDp() }
    return resolvedDp.coerceAtLeast(minTop)
}

fun Modifier.immersiveTopPadding(minTop: Dp = 28.dp): Modifier = composed {
    this.padding(top = immersiveTopInsetDp(minTop))
}

/**
 * Dismisses the software keyboard and clears focus whenever the user taps outside a text input
 * while the IME is open. Uses [PointerEventPass.Final] and tracks whether any pointer event
 * was consumed so tapping inside text fields (for cursor placement or selection) keeps the
 * keyboard open, and scrolling/dragging never dismisses it mid-gesture.
 */
fun Modifier.dismissKeyboardOnTapOutside(): Modifier = composed {
    val focusManager = LocalFocusManager.current
    val keyboardController = LocalSoftwareKeyboardController.current
    val view = LocalView.current
    val touchSlop = LocalViewConfiguration.current.touchSlop

    this.pointerInput(focusManager, keyboardController, view, touchSlop) {
        awaitEachGesture {
            val down = awaitFirstDown(
                requireUnconsumed = false,
                pass = PointerEventPass.Final
            )
            val isImeOpen = ViewCompat.getRootWindowInsets(view)
                ?.isVisible(WindowInsetsCompat.Type.ime()) == true
            if (!isImeOpen) return@awaitEachGesture

            val startPos = down.position
            var isTap = true
            var anyConsumed = down.isConsumed
            while (true) {
                val event = awaitPointerEvent(pass = PointerEventPass.Final)
                val change = event.changes.firstOrNull { it.id == down.id }
                    ?: event.changes.firstOrNull()
                    ?: break
                if (change.isConsumed) {
                    anyConsumed = true
                }
                if ((change.position - startPos).getDistance() > touchSlop) {
                    isTap = false
                }
                if (!change.pressed) {
                    break
                }
            }
            if (isTap && !anyConsumed) {
                focusManager.clearFocus(force = false)
                keyboardController?.hide()
            }
        }
    }
}

/**
 * Dismisses the software keyboard and clears focus whenever the user taps outside
 * [excludeBoundsInRoot] while the IME is visible or [isInputFocused] is true.
 * Uses [PointerEventPass.Initial] without consuming pointer events so child buttons,
 * chips, cards, and scrollable lists keep responding normally even as the keyboard hides.
 */
fun Modifier.dismissKeyboardOnTapOutsideOf(
    isInputFocused: Boolean,
    excludeBoundsInRoot: () -> Rect?
): Modifier = composed {
    val focusManager = LocalFocusManager.current
    val keyboardController = LocalSoftwareKeyboardController.current
    val view = LocalView.current
    val touchSlop = LocalViewConfiguration.current.touchSlop
    var containerOriginInRoot by remember { mutableStateOf(Offset.Zero) }

    this
        .onGloballyPositioned { coords ->
            containerOriginInRoot = coords.positionInRoot()
        }
        .pointerInput(focusManager, keyboardController, view, touchSlop, isInputFocused) {
            awaitEachGesture {
                val down = awaitFirstDown(
                    requireUnconsumed = false,
                    pass = PointerEventPass.Initial
                )
                val isImeOpen = ViewCompat.getRootWindowInsets(view)
                    ?.isVisible(WindowInsetsCompat.Type.ime()) == true
                if (!isImeOpen && !isInputFocused) return@awaitEachGesture

                val startPos = down.position
                val tapPosInRoot = containerOriginInRoot + startPos
                if (excludeBoundsInRoot()?.contains(tapPosInRoot) == true) {
                    return@awaitEachGesture
                }

                var isTap = true
                while (true) {
                    val event = awaitPointerEvent(pass = PointerEventPass.Initial)
                    val change = event.changes.firstOrNull { it.id == down.id }
                        ?: event.changes.firstOrNull()
                        ?: break
                    if ((change.position - startPos).getDistance() > touchSlop) {
                        isTap = false
                    }
                    if (!change.pressed) {
                        break
                    }
                }
                if (isTap) {
                    focusManager.clearFocus(force = true)
                    keyboardController?.hide()
                }
            }
        }
}

