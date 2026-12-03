/*
 * SPDX-FileCopyrightText: 2024-2026 Anjishnu Nandi <https://github.com/cromaguy>
 * SPDX-License-Identifier: GPL-3.0-or-later
 */

package chromahub.rhythm.app.shared.presentation.components.dialogs

import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.BitmapShader
import android.graphics.Canvas
import android.graphics.Color as AndroidColor
import android.graphics.Matrix
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import android.graphics.Shader
import android.graphics.Typeface
import android.text.TextPaint
import android.text.TextUtils
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.core.content.ContextCompat
import androidx.core.content.FileProvider
import androidx.core.graphics.ColorUtils
import androidx.core.net.toUri
import androidx.graphics.shapes.toPath
import chromahub.rhythm.app.R
import chromahub.rhythm.app.shared.data.model.AppSettings
import chromahub.rhythm.app.shared.data.repository.ListeningRecap
import chromahub.rhythm.app.shared.presentation.components.common.ExpressiveShapeProvider
import chromahub.rhythm.app.util.ImageUtils
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import java.text.NumberFormat
import java.util.concurrent.TimeUnit

object ReplayShareCardRenderer {

    private const val CARD_WIDTH = 1080
    private const val CARD_HEIGHT = 1620
    private const val ART_SIZE = 176f

    private data class CardRow(
        val label: String,
        val title: String,
        val subtitle: String,
        val artwork: Bitmap?,
        val shapeId: String?
    )

    suspend fun renderCard(
        context: Context,
        recap: ListeningRecap,
        accentColor: Color,
        artistArtworkUri: String?
    ): Bitmap? = withContext(Dispatchers.Default) {
        runCatching {
            val accent = accentColor.toArgb()
            val foreground = if (ColorUtils.calculateLuminance(accent) > 0.45) {
                AndroidColor.parseColor("#141414")
            } else {
                AndroidColor.WHITE
            }

            val settings = AppSettings.getInstance(context)
            val shapesEnabled = settings.expressiveShapesEnabled.value
            val songShape = if (shapesEnabled) settings.expressiveShapeSongArt.value else null
            val albumShape = if (shapesEnabled) settings.expressiveShapeAlbumArt.value else null
            val artistShape = if (shapesEnabled) settings.expressiveShapeArtistArt.value else null

            val topSong = recap.topSongs.firstOrNull()
            val topAlbum = recap.topAlbums.firstOrNull()
            val songArt = topSong?.albumArtUri?.let { runCatching { ImageUtils.loadArtworkBitmap(context, it.toUri()) }.getOrNull() }
            val albumArt = topAlbum?.artworkUri?.let { runCatching { ImageUtils.loadArtworkBitmap(context, it.toUri()) }.getOrNull() }
            val artistArt = artistArtworkUri?.let { runCatching { ImageUtils.loadArtworkBitmap(context, it.toUri()) }.getOrNull() }

            val rows = buildList {
                if (topSong != null) {
                    add(CardRow("Top Song", topSong.title, topSong.artist, songArt, songShape))
                }
                recap.topArtist?.let { add(CardRow("Top Artist", it, "", artistArt, artistShape)) }
                if (topAlbum != null) {
                    add(CardRow("Top Album", topAlbum.name, topAlbum.artist, albumArt, albumShape))
                }
            }

            val bitmap = Bitmap.createBitmap(CARD_WIDTH, CARD_HEIGHT, Bitmap.Config.ARGB_8888)
            val canvas = Canvas(bitmap)
            canvas.drawColor(accent)

            val decoPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = foreground
                alpha = 18
            }
            drawShape(
                canvas,
                decoPaint,
                songShape ?: "SUNNY",
                RectF(CARD_WIDTH * 0.52f, -CARD_WIDTH * 0.28f, CARD_WIDTH * 1.32f, CARD_WIDTH * 0.52f)
            )
            decoPaint.alpha = 12
            drawShape(
                canvas,
                decoPaint,
                albumShape ?: "FLOWER",
                RectF(-CARD_WIDTH * 0.30f, CARD_HEIGHT * 0.66f, CARD_WIDTH * 0.62f, CARD_HEIGHT * 1.18f)
            )

            val labelPaint = textPaint(foreground, 40f, Typeface.NORMAL, alpha = 205)
            val titlePaint = textPaint(foreground, 46f, Typeface.BOLD)
            val subtitlePaint = textPaint(foreground, 36f, Typeface.NORMAL, alpha = 205)
            val headerPaint = textPaint(foreground, 82f, Typeface.BOLD)
            val bigPaint = textPaint(foreground, 156f, Typeface.BOLD)
            val subPaint = textPaint(foreground, 36f, Typeface.NORMAL, alpha = 205)

            val logoSize = 152f
            val logo = ContextCompat.getDrawable(context, R.drawable.rhythm_splash_logo)?.let { drawable ->
                val size = logoSize.toInt()
                Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888).also { logoBitmap ->
                    val logoCanvas = Canvas(logoBitmap)
                    drawable.setBounds(0, 0, size, size)
                    drawable.draw(logoCanvas)
                }
            }

            val left = 72f

            canvas.drawText("Replay ${recap.year % 100}", left, 150f, headerPaint)
            logo?.let {
                canvas.drawBitmap(
                    it,
                    CARD_WIDTH - left - logoSize,
                    CARD_HEIGHT - 64f - logoSize,
                    Paint(Paint.ANTI_ALIAS_FLAG)
                )
            }

            val gapArtText = 36f
            val rowHeight = ART_SIZE + 52f
            val contentHeight = 40f + 150f + 40f + 82f + rows.size * rowHeight
            var y = ((CARD_HEIGHT - contentHeight) / 2f) + 40f

            canvas.drawText("Total minutes", left, y, labelPaint)
            y += 150f
            val minutes = TimeUnit.MILLISECONDS.toMinutes(recap.totalListenedMs)
            canvas.drawText(NumberFormat.getIntegerInstance().format(minutes), left, y, bigPaint)
            y += 48f
            canvas.drawText(
                "${NumberFormat.getIntegerInstance().format(recap.totalPlays.toLong())} plays across " +
                    "${NumberFormat.getIntegerInstance().format(recap.activeDays.toLong())} days",
                left,
                y,
                subPaint
            )

            y += 82f
            rows.forEach { row ->
                drawArtwork(
                    canvas = canvas,
                    bitmap = row.artwork,
                    shapeId = row.shapeId,
                    rect = RectF(left, y, left + ART_SIZE, y + ART_SIZE),
                    fallbackColor = foreground
                )

                val textX = left + ART_SIZE + gapArtText
                val textWidth = CARD_WIDTH - textX - left
                canvas.drawText(row.label, textX, y + 54f, labelPaint)
                canvas.drawText(
                    TextUtils.ellipsize(row.title, TextPaint(titlePaint), textWidth, TextUtils.TruncateAt.END).toString(),
                    textX,
                    y + 116f,
                    titlePaint
                )
                if (row.subtitle.isNotBlank()) {
                    canvas.drawText(
                        TextUtils.ellipsize(row.subtitle, TextPaint(subtitlePaint), textWidth, TextUtils.TruncateAt.END).toString(),
                        textX,
                        y + 166f,
                        subtitlePaint
                    )
                }
                y += rowHeight
            }

            bitmap
        }.getOrNull()
    }

    suspend fun shareIntent(context: Context, bitmap: Bitmap): Intent? =
        withContext(Dispatchers.IO) {
            runCatching {
                val shareDir = File(context.cacheDir, "shared_replay").apply { mkdirs() }
                val outFile = File(shareDir, "rhythm_replay_${System.currentTimeMillis()}.png")
                FileOutputStream(outFile).use { stream ->
                    bitmap.compress(Bitmap.CompressFormat.PNG, 96, stream)
                }
                val contentUri = FileProvider.getUriForFile(
                    context,
                    "${context.packageName}.provider",
                    outFile
                )
                Intent(Intent.ACTION_SEND).apply {
                    type = "image/png"
                    putExtra(Intent.EXTRA_STREAM, contentUri)
                    addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                }
            }.getOrNull()
        }

    private fun textPaint(
        color: Int,
        size: Float,
        style: Int,
        alpha: Int = 255,
        centered: Boolean = false
    ): Paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        this.color = color
        this.alpha = alpha
        textSize = size
        typeface = Typeface.create(Typeface.DEFAULT, style)
        textAlign = if (centered) Paint.Align.CENTER else Paint.Align.LEFT
    }

    private fun drawShape(canvas: Canvas, paint: Paint, shapeId: String, rect: RectF) {
        val polygon = ExpressiveShapeProvider.getPolygonById(shapeId) ?: return
        val path = polygon.toPath()
        val bounds = RectF()
        path.computeBounds(bounds, true)
        if (bounds.width() <= 0f || bounds.height() <= 0f) return
        val matrix = Matrix().apply {
            setScale(rect.width() / bounds.width(), rect.height() / bounds.height())
            postTranslate(
                rect.left - bounds.left * (rect.width() / bounds.width()),
                rect.top - bounds.top * (rect.height() / bounds.height())
            )
        }
        path.transform(matrix)
        canvas.drawPath(path, paint)
    }

    private fun drawArtwork(
        canvas: Canvas,
        bitmap: Bitmap?,
        shapeId: String?,
        rect: RectF,
        fallbackColor: Int
    ) {
        val polygon = shapeId?.let { ExpressiveShapeProvider.getPolygonById(it) }
        val clipPath: Path? = polygon?.let { p ->
            val path = p.toPath()
            val bounds = RectF()
            path.computeBounds(bounds, true)
            if (bounds.width() <= 0f || bounds.height() <= 0f) {
                null
            } else {
                val matrix = Matrix().apply {
                    setScale(rect.width() / bounds.width(), rect.height() / bounds.height())
                    postTranslate(
                        rect.left - bounds.left * (rect.width() / bounds.width()),
                        rect.top - bounds.top * (rect.height() / bounds.height())
                    )
                }
                path.transform(matrix)
                path
            }
        }

        canvas.save()
        if (clipPath != null) {
            canvas.clipPath(clipPath)
        } else {
            canvas.clipRect(rect)
        }

        if (bitmap != null) {
            val paint = Paint(Paint.ANTI_ALIAS_FLAG)
            val shader = BitmapShader(bitmap, Shader.TileMode.CLAMP, Shader.TileMode.CLAMP)
            val scale = maxOf(rect.width() / bitmap.width, rect.height() / bitmap.height)
            val matrix = Matrix().apply {
                setScale(scale, scale)
                postTranslate(
                    rect.centerX() - (bitmap.width * scale) / 2f,
                    rect.centerY() - (bitmap.height * scale) / 2f
                )
            }
            shader.setLocalMatrix(matrix)
            paint.shader = shader
            canvas.drawRect(rect, paint)
        } else {
            val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = fallbackColor
                alpha = 40
            }
            canvas.drawRect(rect, paint)
        }
        canvas.restore()
    }
}
