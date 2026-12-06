/*
 * SPDX-FileCopyrightText: 2024-2026 Anjishnu Nandi <https://github.com/cromaguy>
 * SPDX-License-Identifier: GPL-3.0-or-later
 */

@file:OptIn(
    androidx.compose.material3.ExperimentalMaterial3Api::class,
    androidx.compose.material3.ExperimentalMaterial3ExpressiveApi::class,
    androidx.compose.ui.graphics.ExperimentalGraphicsApi::class
)

package chromahub.rhythm.app.shared.presentation.screens.rerhythm

import android.content.ContentValues
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.media.MediaScannerConnection
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.BottomSheetDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SheetValue
import androidx.compose.material3.Surface
import androidx.compose.material3.rememberBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.layer.drawLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.rememberGraphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.core.content.FileProvider
import androidx.core.net.toUri
import chromahub.rhythm.app.R
import chromahub.rhythm.app.shared.data.repository.ReRhythm
import chromahub.rhythm.app.shared.presentation.components.bottomsheets.RhythmAdaptiveModalSheet
import chromahub.rhythm.app.shared.presentation.components.bottomsheets.SheetAdaptiveType
import chromahub.rhythm.app.shared.presentation.components.bottomsheets.StandardBottomSheetHeader
import chromahub.rhythm.app.shared.presentation.components.common.RhythmButtonSize
import chromahub.rhythm.app.shared.presentation.components.common.RhythmButtonType
import chromahub.rhythm.app.shared.presentation.components.common.RhythmButtonWeighted
import chromahub.rhythm.app.shared.presentation.components.common.RhythmGroupedButton
import chromahub.rhythm.app.shared.presentation.components.icons.MaterialSymbolIcon
import chromahub.rhythm.app.shared.presentation.components.lyrics.LyricsShareCardRenderer
import chromahub.rhythm.app.shared.presentation.components.lyrics.ShareColorSwatch
import chromahub.rhythm.app.util.HapticType
import chromahub.rhythm.app.util.HapticUtils
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream

/**
 * ReRhythm share sheet, built on the same adaptive sheet, header, swatch pipeline and
 * grouped-button footer as the lyrics share card sheet. The preview card is the real summary
 * composition captured through a graphics layer, so what is saved and shared matches what is shown.
 */
@Composable
internal fun ReRhythmShareSheet(
    reRhythm: ReRhythm,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val haptic = LocalHapticFeedback.current
    val scope = rememberCoroutineScope()
    val sheetState = rememberBottomSheetState(
        initialValue = SheetValue.Hidden,
        enabledValues = setOf(SheetValue.Hidden, SheetValue.Expanded)
    )
    val graphicsLayer = rememberGraphicsLayer()

    LaunchedEffect(Unit) { sheetState.expand() }

    val heroArtUri = reRhythm.topSongs.firstOrNull()?.albumArtUri
        ?: reRhythm.topAlbums.firstOrNull()?.artworkUri
    var coverBitmap by remember { mutableStateOf<Bitmap?>(null) }
    LaunchedEffect(heroArtUri) {
        coverBitmap = withContext(Dispatchers.IO) {
            val uri = heroArtUri?.let { runCatching { it.toUri() }.getOrNull() }
            LyricsShareCardRenderer.loadCoverBitmap(context, uri)
        }
    }

    val scheme = MaterialTheme.colorScheme
    val swatches = remember(coverBitmap, scheme) {
        LyricsShareCardRenderer.buildSwatches(coverBitmap, scheme).map { it.toReRhythmPalette() }
    }
    var swatchIndex by remember(swatches) { mutableIntStateOf(0) }
    val activeSwatch = swatches.getOrElse(swatchIndex) { swatches.first() }
    var ready by remember { mutableStateOf(false) }
    var saving by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        withFrameNanos { }
        withFrameNanos { }
        ready = true
    }

    RhythmAdaptiveModalSheet(
        adaptiveType = SheetAdaptiveType.BOTTOM_SHEET_ONLY,
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        dragHandle = {
            BottomSheetDefaults.DragHandle(color = MaterialTheme.colorScheme.primary)
        },
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
        containerColor = MaterialTheme.colorScheme.surfaceContainer,
        modifier = Modifier
            .widthIn(max = 640.dp)
            .fillMaxWidth()
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            StandardBottomSheetHeader(
                title = stringResource(R.string.recap_share_title),
                subtitle = stringResource(R.string.recap_brand_short, shortYearNumber(reRhythm.year)),
                visible = true
            )

            BoxWithConstraints(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .padding(horizontal = 24.dp, vertical = 8.dp),
                contentAlignment = Alignment.Center
            ) {
                val scale = if (maxHeight < 460.dp) {
                    (maxHeight / 460.dp).coerceIn(0.6f, 1f)
                } else {
                    1f
                }

                Box(
                    modifier = Modifier
                        .widthIn(max = 330.dp)
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(28.dp))
                        .drawWithContent {
                            graphicsLayer.record {
                                this@drawWithContent.drawContent()
                            }
                            drawLayer(graphicsLayer)
                        }
                        .background(activeSwatch.background)
                        .padding(18.dp)
                        .then(
                            if (scale < 1f) {
                                Modifier.graphicsLayer {
                                    scaleX = scale
                                    scaleY = scale
                                }
                            } else {
                                Modifier
                            }
                        )
                ) {
                    SummaryBody(
                        reRhythm = reRhythm,
                        animated = false,
                        forExport = true,
                        palette = activeSwatch
                    )
                }
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 4.dp)
                    .horizontalScroll(rememberScrollState())
                    .padding(horizontal = 24.dp, vertical = 10.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                swatches.forEachIndexed { index, swatch ->
                    val isPicked = index == swatchIndex
                    Box(
                        modifier = Modifier
                            .size(32.dp)
                            .clip(CircleShape)
                            .background(swatch.background)
                            .border(
                                width = if (isPicked) 3.dp else 1.dp,
                                color = if (isPicked) MaterialTheme.colorScheme.primary
                                else MaterialTheme.colorScheme.outlineVariant,
                                shape = CircleShape
                            )
                            .clickable {
                                HapticUtils.performHapticFeedback(context, haptic, HapticType.LIGHT)
                                swatchIndex = index
                            }
                    )
                }
            }

            Surface(
                modifier = Modifier.fillMaxWidth(),
                color = MaterialTheme.colorScheme.surfaceContainer
            ) {
                Box(modifier = Modifier.padding(horizontal = 24.dp, vertical = 16.dp)) {
                    RhythmGroupedButton(
                        modifier = Modifier.fillMaxWidth(),
                        size = RhythmButtonSize.Large
                    ) {
                        RhythmButtonWeighted(
                            onClick = {
                                if (!ready || saving) return@RhythmButtonWeighted
                                HapticUtils.performHapticFeedback(context, haptic, HapticType.MEDIUM)
                                saving = true
                                scope.launch {
                                    val bitmap = graphicsLayer.toImageBitmap().asAndroidBitmap()
                                    val saved = saveReRhythmBitmap(context, bitmap, reRhythm.year)
                                    saving = false
                                    Toast.makeText(
                                        context,
                                        if (saved) R.string.recap_share_saved
                                        else R.string.recap_share_failed,
                                        Toast.LENGTH_SHORT
                                    ).show()
                                }
                            },
                            type = RhythmButtonType.Tonal,
                            size = RhythmButtonSize.Large,
                            text = stringResource(R.string.recap_share_save),
                            icon = MaterialSymbolIcon("download"),
                            enabled = ready && !saving,
                            isFirst = true,
                            isLast = false
                        )
                        RhythmButtonWeighted(
                            onClick = {
                                if (!ready) return@RhythmButtonWeighted
                                HapticUtils.performHapticFeedback(context, haptic, HapticType.MEDIUM)
                                scope.launch {
                                    val bitmap = graphicsLayer.toImageBitmap().asAndroidBitmap()
                                    val intent = reRhythmShareIntent(context, bitmap, reRhythm.year)
                                    if (intent != null) {
                                        context.startActivity(Intent.createChooser(intent, null))
                                        onDismiss()
                                    } else {
                                        Toast.makeText(
                                            context,
                                            R.string.recap_share_failed,
                                            Toast.LENGTH_SHORT
                                        ).show()
                                    }
                                }
                            },
                            type = RhythmButtonType.Filled,
                            size = RhythmButtonSize.Large,
                            text = stringResource(R.string.recap_share_share),
                            icon = MaterialSymbolIcon("share"),
                            enabled = ready,
                            isFirst = false,
                            isLast = true
                        )
                    }
                }
            }
        }
    }
}

/**
 * Maps a [ShareColorSwatch] from the Lyrics Share Card palette engine directly to a cohesive
 * [ShareCardPalette], keeping ornaments, stat panels, and muted labels contrasted on every swatch.
 */
private fun ShareColorSwatch.toReRhythmPalette(): ShareCardPalette {
    val bg = Color(backgroundArgb)
    val accentColor = Color(accentArgb)
    val inkColor = Color(textArgb)
    val mutedColor = inkColor.copy(alpha = 0.72f)
    return ShareCardPalette(
        background = bg,
        ink = inkColor,
        muted = mutedColor,
        accent = accentColor,
        shapeTint = accentColor.copy(alpha = 0.16f),
        hero = inkColor.copy(alpha = 0.14f),
        onHero = inkColor,
        panel = lerp(bg, accentColor, 0.20f),
        panelInk = inkColor,
        panelMuted = mutedColor
    )
}

private suspend fun saveReRhythmBitmap(context: Context, bitmap: Bitmap, year: Int): Boolean =
    withContext(Dispatchers.IO) {
        runCatching {
            val name = "rerhythm-$year-${System.currentTimeMillis()}.png"
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                val values = ContentValues().apply {
                    put(MediaStore.Images.Media.DISPLAY_NAME, name)
                    put(MediaStore.Images.Media.MIME_TYPE, "image/png")
                    put(
                        MediaStore.Images.Media.RELATIVE_PATH,
                        Environment.DIRECTORY_PICTURES + "/Rhythm"
                    )
                    put(MediaStore.Images.Media.IS_PENDING, 1)
                }
                val resolver = context.contentResolver
                val uri = resolver.insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, values)
                    ?: return@runCatching false
                resolver.openOutputStream(uri)?.use { output ->
                    bitmap.compress(Bitmap.CompressFormat.PNG, 100, output)
                }
                values.clear()
                values.put(MediaStore.Images.Media.IS_PENDING, 0)
                resolver.update(uri, values, null, null)
                true
            } else {
                val dir = File(
                    Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_PICTURES),
                    "Rhythm"
                )
                if (!dir.exists()) dir.mkdirs()
                val file = File(dir, name)
                FileOutputStream(file).use { output ->
                    bitmap.compress(Bitmap.CompressFormat.PNG, 100, output)
                }
                MediaScannerConnection.scanFile(
                    context,
                    arrayOf(file.absolutePath),
                    arrayOf("image/png"),
                    null
                )
                true
            }
        }.getOrDefault(false)
    }

private suspend fun reRhythmShareIntent(context: Context, bitmap: Bitmap, year: Int): Intent? =
    withContext(Dispatchers.IO) {
        runCatching {
            val dir = File(context.cacheDir, "shared_rerhythm").apply { mkdirs() }
            val file = File(dir, "rerhythm-$year-${System.currentTimeMillis()}.png")
            FileOutputStream(file).use { output ->
                bitmap.compress(Bitmap.CompressFormat.PNG, 100, output)
            }
            val uri = FileProvider.getUriForFile(
                context,
                "${context.packageName}.provider",
                file
            )
            Intent(Intent.ACTION_SEND).apply {
                type = "image/png"
                putExtra(Intent.EXTRA_STREAM, uri)
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
        }.getOrNull()
    }
