package com.ehviewer.desktop

import java.io.ByteArrayInputStream
import java.io.IOException
import java.util.UUID
import java.util.zip.CRC32
import javax.imageio.ImageIO
import okio.FileSystem
import okio.Path

internal object DesktopDownloadFiles {
    private val IMAGE_EXTENSIONS = setOf("avif", "bmp", "gif", "jpeg", "jpg", "png", "webp")

    fun galleryDirectoryName(gid: Long, title: String?): String {
        val safeTitle = DesktopImageSaver.sanitizeFileName(title?.takeIf { it.isNotBlank() } ?: "gallery")
        return "$gid-$safeTitle"
    }

    fun isSafeDirectoryName(name: String): Boolean = name.isNotBlank() &&
        name != "." &&
        name != ".." &&
        '/' !in name &&
        '\\' !in name

    fun pageFileName(page: Int, imageUrl: String): String {
        require(page > 0) { "Page number must be positive" }
        val segment = imageUrl.substringBefore('#').substringBefore('?').substringAfterLast('/')
        val extension = segment.substringAfterLast('.', missingDelimiterValue = "")
            .lowercase()
            .takeIf { it in IMAGE_EXTENSIONS }
            ?: "jpg"
        return page.toString().padStart(8, '0') + ".$extension"
    }

    fun isPageDownloaded(
        directory: Path,
        page: Int,
        fileSystem: FileSystem = FileSystem.SYSTEM,
    ): Boolean = existingPagePath(directory, page, fileSystem) != null

    fun savePageBytes(
        bytes: ByteArray,
        directory: Path,
        page: Int,
        imageUrl: String,
        fileSystem: FileSystem = FileSystem.SYSTEM,
    ): Path {
        if (bytes.isEmpty()) throw IOException("Image response was empty")
        val extension = pageFileName(page, imageUrl).substringAfterLast('.')
        if (!isValidImageBytes(bytes, extension)) throw IOException("Image response was not a valid $extension image")
        existingPagePath(directory, page, fileSystem)?.let { return it }

        fileSystem.createDirectories(directory)
        val target = directory / pageFileName(page, imageUrl)
        val temporary = directory / ".${target.name}.${UUID.randomUUID()}.tmp"
        try {
            fileSystem.write(temporary) { write(bytes) }
            fileSystem.atomicMove(temporary, target)
        } finally {
            fileSystem.delete(temporary, mustExist = false)
        }
        return target
    }

    fun pageFiles(directory: Path, fileSystem: FileSystem = FileSystem.SYSTEM): List<Path> {
        if (!fileSystem.exists(directory)) return emptyList()
        return fileSystem.list(directory)
            .filter { PAGE_FILE_NAME.matches(it.name) && isValidImageFile(it, fileSystem) }
            .sortedBy { it.name }
    }

    fun pageNumber(path: Path): Int? = PAGE_FILE_NAME.matchEntire(path.name)?.groupValues?.get(1)?.toIntOrNull()

    fun removeTemporaryFiles(directory: Path, fileSystem: FileSystem = FileSystem.SYSTEM): Int {
        if (!fileSystem.exists(directory)) return 0
        val temporaryFiles = fileSystem.list(directory).filter { TEMPORARY_PAGE_FILE_NAME.matches(it.name) }
        temporaryFiles.forEach { fileSystem.delete(it, mustExist = false) }
        return temporaryFiles.size
    }

    private fun existingPagePath(directory: Path, page: Int, fileSystem: FileSystem): Path? {
        if (page <= 0 || !fileSystem.exists(directory)) return null
        val prefix = page.toString().padStart(8, '0') + "."
        return fileSystem.list(directory).firstOrNull { path ->
            path.name.startsWith(prefix) &&
                path.name.substringAfter('.', "").lowercase() in IMAGE_EXTENSIONS &&
                isValidImageFile(path, fileSystem)
        }
    }

    private fun isValidImageFile(path: Path, fileSystem: FileSystem): Boolean {
        val extension = path.name.substringAfterLast('.', "").lowercase()
        val bytes = runCatching { fileSystem.read(path) { readByteArray() } }.getOrNull() ?: return false
        return isValidImageBytes(bytes, extension)
    }

    private fun isValidImageBytes(bytes: ByteArray, extension: String): Boolean {
        if (extension !in IMAGE_EXTENSIONS || bytes.isEmpty()) return false
        return when (extension) {
            "avif" -> isValidAvif(bytes)
            "webp" -> isValidWebp(bytes)
            "bmp",
            "gif",
            "jpeg",
            "jpg",
            -> runCatching {
                ImageIO.read(ByteArrayInputStream(bytes)) != null
            }.getOrDefault(false)
            "png" -> isCompletePng(bytes) &&
                runCatching {
                    ImageIO.read(ByteArrayInputStream(bytes)) != null
                }.getOrDefault(false)
            else -> false
        }
    }

    private fun isCompletePng(bytes: ByteArray): Boolean {
        val signature = byteArrayOf(0x89.toByte(), 0x50, 0x4E, 0x47, 0x0D, 0x0A, 0x1A, 0x0A)
        if (bytes.size < signature.size || !bytes.copyOfRange(0, signature.size).contentEquals(signature)) {
            return false
        }

        var offset = signature.size
        var hasHeader = false
        var hasImageData = false
        while (offset < bytes.size) {
            if (bytes.size - offset < 12) return false
            val length = bytes.readUInt32Be(offset)
            if (length > Int.MAX_VALUE) return false
            val dataStart = offset + 8
            val dataEndLong = dataStart.toLong() + length
            val chunkEndLong = dataEndLong + 4L
            if (chunkEndLong > bytes.size) return false
            val dataEnd = dataEndLong.toInt()
            val chunkEnd = chunkEndLong.toInt()
            val type = bytes.readAscii(offset + 4, 4)
            val crc = CRC32().apply {
                update(bytes, offset + 4, dataEnd - offset - 4)
            }.value
            if (crc != bytes.readUInt32Be(dataEnd)) return false

            when (type) {
                "IHDR" -> {
                    if (hasHeader || offset != signature.size || length != 13L) return false
                    hasHeader = true
                }
                "IDAT" -> {
                    if (!hasHeader || length == 0L) return false
                    hasImageData = true
                }
                "IEND" -> return hasHeader && hasImageData && length == 0L && chunkEnd == bytes.size
            }
            offset = chunkEnd
        }
        return false
    }

    private fun isValidWebp(bytes: ByteArray): Boolean {
        if (bytes.size < 20 || bytes.readAscii(0, 4) != "RIFF" || bytes.readAscii(8, 4) != "WEBP") return false
        if (bytes.readUInt32Le(4) != bytes.size.toLong() - 8L) return false
        return hasWebpImageChunk(bytes, 12, bytes.size)
    }

    private fun hasWebpImageChunk(bytes: ByteArray, start: Int, end: Int): Boolean {
        var offset = start
        var hasImage = false
        while (offset < end) {
            if (end - offset < 8) return false
            val type = bytes.readAscii(offset, 4)
            val size = bytes.readUInt32Le(offset + 4)
            val dataStart = offset + 8
            val dataEndLong = dataStart.toLong() + size
            val paddedEndLong = dataEndLong + (size and 1L)
            if (size > Int.MAX_VALUE || dataEndLong > end || paddedEndLong > end) return false
            val dataEnd = dataEndLong.toInt()
            val chunkValid = when (type) {
                "VP8 " ->
                    size >= 10L &&
                        (bytes[dataStart].toInt() and 1) == 0 &&
                        bytes.copyOfRange(dataStart + 3, dataStart + 6).contentEquals(
                            byteArrayOf(0x9D.toByte(), 0x01, 0x2A),
                        )
                "VP8L" -> size >= 5L && bytes[dataStart] == 0x2F.toByte()
                "VP8X" -> size == 10L
                "ANMF" -> size >= 24L && hasWebpImageChunk(bytes, dataStart + 16, dataEnd)
                else -> true
            }
            if (!chunkValid) return false
            if (type == "VP8 " || type == "VP8L" || type == "ANMF" && size >= 24L) hasImage = true
            offset = paddedEndLong.toInt()
        }
        return offset == end && hasImage
    }

    private fun isValidAvif(bytes: ByteArray): Boolean {
        if (bytes.size < 24) return false
        var offset = 0
        var hasAvifBrand = false
        var hasMeta = false
        var hasImageData = false
        while (offset < bytes.size) {
            if (bytes.size - offset < 8) return false
            val boxSize32 = bytes.readUInt32Be(offset)
            val type = bytes.readAscii(offset + 4, 4)
            val headerSize: Int
            val boxSize: Long
            when (boxSize32) {
                0L -> {
                    boxSize = (bytes.size - offset).toLong()
                    headerSize = 8
                }
                1L -> {
                    if (bytes.size - offset < 16) return false
                    boxSize = bytes.readUInt64Be(offset + 8)
                    headerSize = 16
                }
                else -> {
                    boxSize = boxSize32
                    headerSize = 8
                }
            }
            val boxEndLong = offset.toLong() + boxSize
            if (boxSize < headerSize || boxEndLong > bytes.size || boxSize > Int.MAX_VALUE) return false
            val boxEnd = boxEndLong.toInt()
            when (type) {
                "ftyp" -> {
                    if (boxSize < 16L || (boxSize - 16L) % 4L != 0L) return false
                    val brandsStart = offset + headerSize
                    val brandsEnd = boxEnd
                    hasAvifBrand = hasAvifBrand || (brandsStart until brandsEnd step 4).any { brandOffset ->
                        bytes.readAscii(brandOffset, 4).lowercase() in AVIF_BRANDS
                    }
                }
                "meta" -> {
                    if (boxSize < headerSize + 4L) return false
                    hasMeta = true
                    hasImageData = hasImageData || containsAvifImageData(bytes, offset + headerSize + 4, boxEnd)
                }
                "mdat" -> if (boxSize > headerSize) hasImageData = true
            }
            offset = boxEnd
        }
        return offset == bytes.size && hasAvifBrand && hasMeta && hasImageData
    }

    private fun containsAvifImageData(bytes: ByteArray, start: Int, end: Int): Boolean {
        var offset = start
        var hasImageData = false
        while (offset < end) {
            if (end - offset < 8) return false
            val boxSize32 = bytes.readUInt32Be(offset)
            val type = bytes.readAscii(offset + 4, 4)
            val headerSize: Int
            val boxSize: Long
            when (boxSize32) {
                0L -> {
                    boxSize = (end - offset).toLong()
                    headerSize = 8
                }
                1L -> {
                    if (end - offset < 16) return false
                    boxSize = bytes.readUInt64Be(offset + 8)
                    headerSize = 16
                }
                else -> {
                    boxSize = boxSize32
                    headerSize = 8
                }
            }
            val boxEndLong = offset.toLong() + boxSize
            if (boxSize < headerSize || boxEndLong > end || boxSize > Int.MAX_VALUE) return false
            if (type == "idat" && boxSize > headerSize) hasImageData = true
            offset = boxEndLong.toInt()
        }
        return offset == end && hasImageData
    }

    private fun ByteArray.readAscii(offset: Int, length: Int): String = if (offset < 0 || length < 0 || offset > size - length) "" else copyOfRange(offset, offset + length).decodeToString()

    private fun ByteArray.readUInt32Le(offset: Int): Long {
        if (offset < 0 || offset > size - 4) return -1
        return (this[offset].toLong() and 0xFF) or
            ((this[offset + 1].toLong() and 0xFF) shl 8) or
            ((this[offset + 2].toLong() and 0xFF) shl 16) or
            ((this[offset + 3].toLong() and 0xFF) shl 24)
    }

    private fun ByteArray.readUInt32Be(offset: Int): Long {
        if (offset < 0 || offset > size - 4) return -1
        return ((this[offset].toLong() and 0xFF) shl 24) or
            ((this[offset + 1].toLong() and 0xFF) shl 16) or
            ((this[offset + 2].toLong() and 0xFF) shl 8) or
            (this[offset + 3].toLong() and 0xFF)
    }

    private fun ByteArray.readUInt64Be(offset: Int): Long {
        if (offset < 0 || offset > size - 8) return -1
        var value = 0L
        repeat(8) { index ->
            value = (value shl 8) or (this[offset + index].toLong() and 0xFF)
        }
        return value
    }

    private val AVIF_BRANDS = setOf("avif", "avis")
    private val PAGE_FILE_NAME = Regex("^(\\d{8})\\.(?:avif|bmp|gif|jpe?g|png|webp)$", RegexOption.IGNORE_CASE)
    private val TEMPORARY_PAGE_FILE_NAME =
        Regex("^\\.\\d{8}\\.(?:avif|bmp|gif|jpe?g|png|webp)\\.[0-9a-f-]{36}\\.tmp$", RegexOption.IGNORE_CASE)
}
