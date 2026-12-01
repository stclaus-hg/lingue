package lingue.ui

import androidx.compose.ui.Modifier
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.changedToUpIgnoreConsumed
import androidx.compose.ui.input.pointer.pointerInput
import java.awt.KeyboardFocusManager
import java.awt.event.KeyEvent
import javax.swing.SwingUtilities

/**
 * Copies a mouse selection inside this area the moment the button is released.
 *
 * On X11 selecting text is copying it: native programs publish the selection,
 * and a clipboard manager such as Parcellite picks it up. Compose publishes
 * nothing until Ctrl+C, and its SelectionContainer exposes no selected text to
 * act on, so the release presses Ctrl+C for the user. A copy with nothing
 * selected is a no-op in Compose, so a plain click leaves the clipboard alone.
 *
 * The Final pass runs after the selection gestures have handled the release;
 * posting the key press to the event queue keeps it out of the pointer dispatch
 * that is still in progress.
 */
internal fun Modifier.copySelectionOnRelease(): Modifier = pointerInput(Unit) {
    awaitPointerEventScope {
        while (true) {
            val event = awaitPointerEvent(PointerEventPass.Final)
            // The release that ends a selection is consumed by the selection
            // gesture itself, so consumed releases have to count here.
            if (event.changes.any { it.changedToUpIgnoreConsumed() }) SwingUtilities.invokeLater(::pressCopyShortcut)
        }
    }
}

private fun pressCopyShortcut() {
    val target = KeyboardFocusManager.getCurrentKeyboardFocusManager().focusOwner ?: return
    val now = System.currentTimeMillis()
    for (id in intArrayOf(KeyEvent.KEY_PRESSED, KeyEvent.KEY_RELEASED)) {
        target.dispatchEvent(KeyEvent(target, id, now, KeyEvent.CTRL_DOWN_MASK, KeyEvent.VK_C, KeyEvent.CHAR_UNDEFINED))
    }
}
