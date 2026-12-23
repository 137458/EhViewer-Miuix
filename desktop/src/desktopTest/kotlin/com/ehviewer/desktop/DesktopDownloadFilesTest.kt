package com.ehviewer.desktop

import java.awt.image.BufferedImage
import java.io.ByteArrayOutputStream
import java.io.IOException
import java.nio.file.Files
import javax.imageio.ImageIO
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertFalse
import kotlin.test.assertTrue
import okio.FileSystem
import okio.Path.Companion.toPath

class DesktopDownloadFilesTest {
    @Test
    fun galleryDirectoryNameIsUniqueAndStaysWithinOnePathSegment() {
        val name = DesktopDownloadFiles.galleryDirectoryName(42L, "../bad:name\\title")

        assertTrue(name.startsWith("42-"))
        assertFalse(name.contains('/'))
        assertFalse(name.contains('\\'))
        assertFalse(name == "." || name == "..")
    }

    @Test
    fun pageFileNameUsesStableIndexAndOnlyKnownImageExtensions() {
        assertEquals(
            "00000012.webp",
            DesktopDownloadFiles.pageFileName(12, "https://img.example/a/page.webp?token=x"),
        )
        assertEquals(
            "00000013.jpg",
            DesktopDownloadFiles.pageFileName(13, "https://img.example/page?token=x"),
        )
        assertEquals(
            "00000014.jpg",
            DesktopDownloadFiles.pageFileName(14, "https://img.example/page.exe"),
        )
    }

    @Test
    fun existingPageRequiresACompleteImageFile() {
        val root = Files.createTempDirectory("eh_download_files").toFile().absolutePath.toPath()
        try {
            val fs = FileSystem.SYSTEM
            assertFalse(DesktopDownloadFiles.isPageDownloaded(root, 1, fs))

            fs.createDirectories(root)
            fs.write(root / "00000001.png") { write(validPng()) }
            assertTrue(DesktopDownloadFiles.isPageDownloaded(root, 1, fs))

            fs.write(root / "00000002.jpg") { }
            assertFalse(DesktopDownloadFiles.isPageDownloaded(root, 2, fs))

            fs.write(root / "00000003.jpg") { write("<html>temporary error page</html>".encodeToByteArray()) }
            assertFalse(DesktopDownloadFiles.isPageDownloaded(root, 3, fs))

            fs.write(root / "00000004.png") { write(validPng().dropLast(8).toByteArray()) }
            assertFalse(DesktopDownloadFiles.isPageDownloaded(root, 4, fs))

            val corruptedPng = validPng().also { bytes ->
                val crcIndex = bytes.size - 13
                bytes[crcIndex] = (bytes[crcIndex].toInt() xor 0x01).toByte()
            }
            fs.write(root / "00000005.png") { write(corruptedPng) }
            assertFalse(DesktopDownloadFiles.isPageDownloaded(root, 5, fs))
        } finally {
            root.toFile().deleteRecursively()
        }
    }

    @Test
    fun invalidResponseBytesAreRejectedBeforeTheyCanBeCommitted() {
        val root = Files.createTempDirectory("eh_download_invalid_image").toFile().absolutePath.toPath()
        try {
            val failure = kotlin.runCatching {
                DesktopDownloadFiles.savePageBytes(
                    "<html>rate limited</html>".encodeToByteArray(),
                    root,
                    1,
                    "https://img.example/page.jpg",
                )
            }.exceptionOrNull()

            assertTrue(failure is java.io.IOException)
            assertEquals(emptyList(), FileSystem.SYSTEM.list(root))
        } finally {
            root.toFile().deleteRecursively()
        }
    }

    @Test
    fun truncatedImageHeadersAreRejectedForJpegBmpAndWebp() {
        val root = Files.createTempDirectory("eh_download_truncated_images").toFile().absolutePath.toPath()
        try {
            val fs = FileSystem.SYSTEM
            fs.createDirectories(root)

            assertFailsWith<IOException> {
                DesktopDownloadFiles.savePageBytes(
                    byteArrayOf(0xFF.toByte(), 0xD8.toByte(), 0xFF.toByte(), 0xD9.toByte()),
                    root,
                    1,
                    "https://img.example/page.jpg",
                    fs,
                )
            }
            assertFailsWith<IOException> {
                DesktopDownloadFiles.savePageBytes(
                    "BM".encodeToByteArray(),
                    root,
                    2,
                    "https://img.example/page.bmp",
                    fs,
                )
            }
            assertFailsWith<IOException> {
                DesktopDownloadFiles.savePageBytes(
                    "RIFF0000WEBP".encodeToByteArray(),
                    root,
                    3,
                    "https://img.example/page.webp",
                    fs,
                )
            }
            assertEquals(emptyList(), fs.list(root))
        } finally {
            root.toFile().deleteRecursively()
        }
    }

    @Test
    fun webpAndAvifRequireCompleteContainerStructures() {
        val root = Files.createTempDirectory("eh_download_container_images").toFile().absolutePath.toPath()
        try {
            val fs = FileSystem.SYSTEM
            fs.createDirectories(root)

            assertFailsWith<IOException> {
                DesktopDownloadFiles.savePageBytes(
                    "RIFF\u0004\u0000\u0000\u0000WEBP".encodeToByteArray(),
                    root,
                    1,
                    "https://img.example/page.webp",
                    fs,
                )
            }
            assertFailsWith<IOException> {
                DesktopDownloadFiles.savePageBytes(
                    "00000018ftypavif".encodeToByteArray(),
                    root,
                    2,
                    "https://img.example/page.avif",
                    fs,
                )
            }

            DesktopDownloadFiles.savePageBytes(
                minimalWebpContainer(),
                root,
                3,
                "https://img.example/page.webp",
                fs,
            )
            DesktopDownloadFiles.savePageBytes(
                minimalAvifContainer(),
                root,
                4,
                "https://img.example/page.avif",
                fs,
            )

            assertTrue(DesktopDownloadFiles.isPageDownloaded(root, 3, fs))
            assertTrue(DesktopDownloadFiles.isPageDownloaded(root, 4, fs))
        } finally {
            root.toFile().deleteRecursively()
        }
    }

    @Test
    fun retryReplacesAnInvalidCommittedPathAtomically() {
        val root = Files.createTempDirectory("eh_download_replace_invalid").toFile().absolutePath.toPath()
        try {
            val fs = FileSystem.SYSTEM
            fs.createDirectories(root)
            fs.write(root / "00000001.jpg") { write("<html>partial response</html>".encodeToByteArray()) }

            DesktopDownloadFiles.savePageBytes(
                validJpeg(),
                root,
                1,
                "https://img.example/page.jpg",
                fs,
            )

            assertTrue(DesktopDownloadFiles.isPageDownloaded(root, 1, fs))
            assertEquals(validJpeg().toList(), fs.read(root / "00000001.jpg") { readByteArray() }.toList())
            assertEquals(listOf("00000001.jpg"), fs.list(root).map { it.name })
        } finally {
            root.toFile().deleteRecursively()
        }
    }

    @Test
    fun staleTemporaryPageFilesAreRemovedWithoutTouchingUnrelatedFiles() {
        val root = Files.createTempDirectory("eh_download_temp_files").toFile().absolutePath.toPath()
        try {
            val fs = FileSystem.SYSTEM
            fs.createDirectories(root)
            fs.write(root / ".00000001.jpg.123e4567-e89b-12d3-a456-426614174000.tmp") { write(byteArrayOf(1)) }
            fs.write(root / "notes.tmp") { write(byteArrayOf(2)) }

            assertEquals(1, DesktopDownloadFiles.removeTemporaryFiles(root, fs))
            assertEquals(listOf("notes.tmp"), fs.list(root).map { it.name })
        } finally {
            root.toFile().deleteRecursively()
        }
    }

    private fun validPng(): ByteArray = encodedImage("png")

    private fun validJpeg(): ByteArray = encodedImage("jpeg")

    private fun encodedImage(format: String): ByteArray {
        val image = BufferedImage(2, 2, BufferedImage.TYPE_INT_RGB)
        return ByteArrayOutputStream().use { output ->
            assertTrue(ImageIO.write(image, format, output))
            output.toByteArray()
        }
    }

    private fun minimalWebpContainer(): ByteArray {
        val imageChunk = byteArrayOf(
            *"VP8L".encodeToByteArray(),
            6,
            0,
            0,
            0,
            0x2F,
            0,
            0,
            0,
            0,
            0,
        )
        return byteArrayOf(
            *"RIFF".encodeToByteArray(),
            18,
            0,
            0,
            0,
            *"WEBP".encodeToByteArray(),
            *imageChunk,
        )
    }

    private fun minimalAvifContainer(): ByteArray {
        val ftyp = byteArrayOf(
            0,
            0,
            0,
            20,
            *"ftyp".encodeToByteArray(),
            *"avif".encodeToByteArray(),
            0,
            0,
            0,
            0,
            *"avif".encodeToByteArray(),
        )
        val meta = byteArrayOf(
            0,
            0,
            0,
            21,
            *"meta".encodeToByteArray(),
            0,
            0,
            0,
            0,
            0,
            0,
            0,
            9,
            *"idat".encodeToByteArray(),
            0,
        )
        return ftyp + meta
    }
}
