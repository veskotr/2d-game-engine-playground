package sle.editor.project.assets

import sle.editor.project.OpenedProject
import java.awt.image.BufferedImage
import javax.imageio.ImageIO

internal fun readTileAtlasImage(project: OpenedProject, atlas: String): BufferedImage =
    ImageIO.createImageInputStream(assetPath(project.root, project.assets, atlas).toFile()).use { stream ->
        requireNotNull(stream) { "Could not open atlas image" }
        val reader = ImageIO.getImageReaders(stream).asSequence().firstOrNull() ?: error("Unsupported atlas image")
        try {
            reader.input = stream
            require(reader.getWidth(0).toLong() * reader.getHeight(0) <= 64L * 1024 * 1024) { "Atlas exceeds 64 million pixels" }
            reader.read(0)
        } finally { reader.dispose() }
    }
