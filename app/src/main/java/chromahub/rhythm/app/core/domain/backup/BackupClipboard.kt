/*
 * SPDX-FileCopyrightText: 2025-2027 Anjishnu Nandi <https://github.com/cromaguy>
 * SPDX-License-Identifier: GPL-3.0-or-later
 */

package chromahub.rhythm.app.core.domain.backup

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.util.Log
import chromahub.rhythm.app.R

/** Copies small backup payloads to the clipboard, for "Restore from Clipboard". */
object BackupClipboard {

    private const val TAG = "BackupClipboard"

    /** Binder transactions share a 1 MB buffer and clip text takes two bytes per character. */
    private const val MAX_CLIPBOARD_CHARS = 200_000

    fun fits(backupJson: String): Boolean = backupJson.length <= MAX_CLIPBOARD_CHARS

    /** Returns whether the payload was copied. The backup file is already written, so this never throws. */
    fun copyIfSmall(context: Context, backupJson: String): Boolean {
        if (!fits(backupJson)) return false
        return try {
            val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
            clipboard.setPrimaryClip(
                ClipData.newPlainText(context.getString(R.string.backup_clip_label), backupJson)
            )
            true
        } catch (e: Exception) {
            Log.w(TAG, "Could not copy backup to clipboard", e)
            false
        }
    }
}
