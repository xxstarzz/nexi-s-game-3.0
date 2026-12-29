package com.example.desktop

import androidx.compose.ui.graphics.painter.BitmapPainter
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.graphics.toComposeImageBitmap
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.platform.Font
import org.jetbrains.skia.Image as SkiaImage

/**
 * Loads bundled TTF fonts and raster artwork from classpath resources inside pc-desktop.
 */
object DesktopResources {
    private fun loadBytes(path: String): ByteArray? = runCatching {
        val stream = DesktopResources::class.java.classLoader.getResourceAsStream(path)
            ?: Thread.currentThread().contextClassLoader.getResourceAsStream(path)
            ?: return null
        stream.use { it.readBytes() }
    }.getOrNull()

    fun loadDisplayFont(): FontFamily {
        val bytes = loadBytes("fonts/chakra_petch.ttf") ?: return FontFamily.SansSerif
        return runCatching {
            FontFamily(
                Font(identity = "chakra_petch_normal", data = bytes, weight = FontWeight.Normal),
                Font(identity = "chakra_petch_medium", data = bytes, weight = FontWeight.Medium),
                Font(identity = "chakra_petch_semibold", data = bytes, weight = FontWeight.SemiBold),
                Font(identity = "chakra_petch_bold", data = bytes, weight = FontWeight.Bold),
            )
        }.getOrDefault(FontFamily.SansSerif)
    }

    fun loadBodyFont(): FontFamily {
        val bytes = loadBytes("fonts/nunito.ttf") ?: return FontFamily.SansSerif
        return runCatching {
            FontFamily(
                Font(identity = "nunito_normal", data = bytes, weight = FontWeight.Normal),
                Font(identity = "nunito_medium", data = bytes, weight = FontWeight.Medium),
                Font(identity = "nunito_semibold", data = bytes, weight = FontWeight.SemiBold),
                Font(identity = "nunito_bold", data = bytes, weight = FontWeight.Bold),
                Font(identity = "nunito_extrabold", data = bytes, weight = FontWeight.ExtraBold),
            )
        }.getOrDefault(FontFamily.SansSerif)
    }

    fun loadPainter(path: String): Painter? {
        val bytes = loadBytes(path) ?: return null
        return runCatching {
            BitmapPainter(SkiaImage.makeFromEncoded(bytes).toComposeImageBitmap())
        }.getOrNull()
    }
}
