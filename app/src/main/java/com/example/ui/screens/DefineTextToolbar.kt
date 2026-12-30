package com.example.ui.screens

import android.content.ClipboardManager
import android.content.Context
import android.os.Build
import android.view.ActionMode
import android.view.Menu
import android.view.MenuItem
import android.view.View
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.platform.TextToolbar
import androidx.compose.ui.platform.TextToolbarStatus

internal fun cleanSelectedWordForLookup(raw: String): String {
    val firstLine = com.example.reader.LanguageDetector.normalizeUnicode(raw)
        .trim()
        .lineSequence()
        .firstOrNull()
        .orEmpty()
    val collapsed = firstLine.replace(Regex("\\s+"), " ").trim()
    val stripped = collapsed.trim { ch ->
        !ch.isLetterOrDigit() &&
            !com.example.reader.LanguageDetector.isCombiningMark(ch) &&
            ch != '\'' && ch != '’' && ch != '-'
    }
    return stripped.take(64).trim()
}

/**
 * Custom Compose [TextToolbar] that keeps the native floating text selection popup
 * (Copy / Select all / Cut / Paste) and adds a "Define" option to look up the selected word
 * directly inside the in-app Reader Dictionary sheet.
 */
class DefineTextToolbar(
    private val view: View,
    private val onDefineWord: (String) -> Unit,
    private val defineLabel: String = "Define"
) : TextToolbar {

    private var actionMode: ActionMode? = null
    private var contentRect: Rect = Rect.Zero
    private var currentCopy: (() -> Unit)? = null
    private var currentPaste: (() -> Unit)? = null
    private var currentCut: (() -> Unit)? = null
    private var currentSelectAll: (() -> Unit)? = null

    override val status: TextToolbarStatus
        get() = if (actionMode != null) TextToolbarStatus.Shown else TextToolbarStatus.Hidden

    override fun showMenu(
        rect: Rect,
        onCopyRequested: (() -> Unit)?,
        onPasteRequested: (() -> Unit)?,
        onCutRequested: (() -> Unit)?,
        onSelectAllRequested: (() -> Unit)?
    ) {
        contentRect = rect
        currentCopy = onCopyRequested
        currentPaste = onPasteRequested
        currentCut = onCutRequested
        currentSelectAll = onSelectAllRequested

        val mode = actionMode
        if (mode != null) {
            mode.invalidate()
            mode.invalidateContentRect()
            return
        }

        val callback = object : ActionMode.Callback2() {
            override fun onCreateActionMode(mode: ActionMode, menu: Menu): Boolean {
                populateMenu(menu)
                return menu.size() > 0
            }

            override fun onPrepareActionMode(mode: ActionMode, menu: Menu): Boolean {
                menu.clear()
                populateMenu(menu)
                return menu.size() > 0
            }

            override fun onActionItemClicked(mode: ActionMode, item: MenuItem): Boolean {
                when (item.itemId) {
                    MENU_ITEM_COPY -> {
                        currentCopy?.invoke()
                        mode.finish()
                        return true
                    }
                    MENU_ITEM_PASTE -> {
                        currentPaste?.invoke()
                        mode.finish()
                        return true
                    }
                    MENU_ITEM_CUT -> {
                        currentCut?.invoke()
                        mode.finish()
                        return true
                    }
                    MENU_ITEM_SELECT_ALL -> {
                        currentSelectAll?.invoke()
                        mode.finish()
                        return true
                    }
                    MENU_ITEM_DEFINE -> {
                        val copyAction = currentCopy
                        val ctx = view.context
                        val cm = ctx.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
                        val previousClip = if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) {
                            runCatching { cm?.primaryClip }.getOrNull()
                        } else {
                            null
                        }
                        // Trigger Compose SelectionContainer copy synchronously to read exact selection
                        copyAction?.invoke()
                        val rawSelected = runCatching {
                            cm?.primaryClip?.getItemAt(0)?.coerceToText(ctx)?.toString()
                        }.getOrNull().orEmpty()
                        if (previousClip != null) {
                            runCatching { cm?.setPrimaryClip(previousClip) }
                        }
                        mode.finish()
                        val cleaned = cleanSelectedWordForLookup(rawSelected)
                        if (cleaned.isNotBlank()) {
                            onDefineWord(cleaned)
                        }
                        return true
                    }
                }
                return false
            }

            override fun onDestroyActionMode(mode: ActionMode) {
                actionMode = null
            }

            override fun onGetContentRect(mode: ActionMode, view: View, outRect: android.graphics.Rect) {
                outRect.set(
                    contentRect.left.toInt(),
                    contentRect.top.toInt(),
                    contentRect.right.toInt(),
                    contentRect.bottom.toInt()
                )
            }
        }

        actionMode = view.startActionMode(callback, ActionMode.TYPE_FLOATING)
    }

    override fun hide() {
        actionMode?.finish()
        actionMode = null
    }

    private fun populateMenu(menu: Menu) {
        if (currentSelectAll != null) {
            menu.add(Menu.NONE, MENU_ITEM_SELECT_ALL, 0, android.R.string.selectAll)
                .setShowAsAction(MenuItem.SHOW_AS_ACTION_ALWAYS)
        }
        if (currentCopy != null) {
            menu.add(Menu.NONE, MENU_ITEM_COPY, 1, android.R.string.copy)
                .setShowAsAction(MenuItem.SHOW_AS_ACTION_ALWAYS)
        }
        if (currentPaste != null) {
            menu.add(Menu.NONE, MENU_ITEM_PASTE, 2, android.R.string.paste)
                .setShowAsAction(MenuItem.SHOW_AS_ACTION_IF_ROOM)
        }
        if (currentCut != null) {
            menu.add(Menu.NONE, MENU_ITEM_CUT, 3, android.R.string.cut)
                .setShowAsAction(MenuItem.SHOW_AS_ACTION_IF_ROOM)
        }
        if (currentCopy != null) {
            menu.add(Menu.NONE, MENU_ITEM_DEFINE, 4, defineLabel)
                .setShowAsAction(MenuItem.SHOW_AS_ACTION_ALWAYS)
        }
    }

    private companion object {
        const val MENU_ITEM_COPY = 1
        const val MENU_ITEM_PASTE = 2
        const val MENU_ITEM_CUT = 3
        const val MENU_ITEM_SELECT_ALL = 4
        const val MENU_ITEM_DEFINE = 5
    }
}
