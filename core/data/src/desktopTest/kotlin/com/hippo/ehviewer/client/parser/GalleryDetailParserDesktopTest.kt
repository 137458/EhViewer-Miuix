package com.hippo.ehviewer.client.parser

import com.ehviewer.core.desktop.testing.clearIsolatedDataDir
import com.ehviewer.core.desktop.testing.newIsolatedDataDir
import java.nio.ByteBuffer
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertNotNull
import kotlin.test.assertTrue
import org.junit.Assume

// Rust 详情页解析的桌面端冒烟：加载真实详情页 HTML 样本（资源文件），
// 经 nativeParse → CBOR unmarshal 还原 GalleryDetail。
// 前提：测试环境可加载 ehviewer_rust 库（Windows 本地）；无 dll 的环境（CI/Linux）经 Assume 跳过。
class GalleryDetailParserDesktopTest {

    @BeforeTest
    fun loadBindings() {
        newIsolatedDataDir()
        ensureRustLoaded()
        if (!System.getenv("EHVIEWER_RUST_DLL").isNullOrBlank()) {
            assertTrue(rustGalleryBindingsAvailable, rustLoadError() ?: "指定的 Rust 库未加载")
        }
    }

    @AfterTest
    fun clearTestDirectory() = clearIsolatedDataDir()

    private fun assumeRustOrSkip() = Assume.assumeTrue(rustGalleryBindingsAvailable)

    private fun sampleBody(): ByteBuffer {
        val stream = javaClass.classLoader.getResourceAsStream("gdetail_sample.html")
            ?: error("gdetail_sample.html resource missing")
        val html = stream.use { it.readBytes() }
        return ByteBuffer.allocateDirect(html.size).put(html).flip()
    }

    @Test
    fun nativeParseExtractsGalleryDetailFromRealSample() {
        assumeRustOrSkip()
        val result = GalleryDetailParser.parse(sampleBody())
        assertNotNull(result)
        assertNotNull(result.detail.galleryInfo)
        assertEquals(4224563L, result.detail.galleryInfo.gid)
        assertEquals(11, result.detail.galleryInfo.pages)
        // 真实样本：标题必然非空（详情页核心字段）
        assertTrue(result.detail.galleryInfo.title?.isNotEmpty() == true)
    }

    // 绑定不可用时必须抛受控 IllegalStateException（而不是 UnsatisfiedLinkError 等 Error），
    // 否则调用方无法按「解析器不可用」处理
    @Test
    fun unavailableBindingsThrowControlledIllegalStateException() {
        Assume.assumeFalse(rustGalleryBindingsAvailable)
        val failure = assertFailsWith<IllegalStateException> {
            GalleryDetailParser.parse(ByteBuffer.allocateDirect(16))
        }
        assertTrue(failure.message?.contains("Rust bindings unavailable") == true)
    }

    @Test
    fun commentsAndPreviewsSmoke() {
        assumeRustOrSkip()
        val buffer = sampleBody()
        val comments = GalleryDetailParser.parseComments(buffer)
        assertNotNull(comments)
        assertEquals(2, comments.comments.size)
        val previews = GalleryDetailParser.parsePreviews(sampleBody())
        assertNotNull(previews)
        assertEquals(11, previews.total)
        assertEquals((0..10).toList(), previews.previews.map { it.position })
    }
}
