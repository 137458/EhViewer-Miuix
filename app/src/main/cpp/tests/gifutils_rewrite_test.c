#include <assert.h>
#include <stdint.h>
#include <stdio.h>
#include <string.h>
#ifdef _WIN32
#include <windows.h>
#else
#include <sys/mman.h>
#include <unistd.h>
#endif

#include "../gifutils_rewrite.h"

static void test_seven_byte_gif_does_not_read_past_end(void) {
#ifdef _WIN32
    SYSTEM_INFO systemInfo;
    GetSystemInfo(&systemInfo);
    size_t pageSize = systemInfo.dwPageSize;
    GifByte *allocation = VirtualAlloc(NULL, pageSize * 2, MEM_RESERVE | MEM_COMMIT, PAGE_READWRITE);
    assert(allocation != NULL);

    DWORD previousProtection;
    assert(VirtualProtect(allocation + pageSize, pageSize, PAGE_NOACCESS, &previousProtection));

    GifByte *gif = allocation + pageSize - 7;
    memcpy(gif, GIF_HEADER_89A, GIF_HEADER_LENGTH);
    gif[6] = 0;
    doRewrite(gif, 7);

    assert(VirtualFree(allocation, 0, MEM_RELEASE));
#else
    long pageSizeRaw = sysconf(_SC_PAGESIZE);
    assert(pageSizeRaw > 0);
    size_t pageSize = (size_t) pageSizeRaw;
    GifByte *allocation = mmap(NULL, pageSize * 2, PROT_READ | PROT_WRITE, MAP_PRIVATE | MAP_ANONYMOUS, -1, 0);
    assert(allocation != MAP_FAILED);
    assert(mprotect(allocation + pageSize, pageSize, PROT_NONE) == 0);

    GifByte *gif = allocation + pageSize - 7;
    memcpy(gif, GIF_HEADER_89A, GIF_HEADER_LENGTH);
    gif[6] = 0;
    doRewrite(gif, 7);

    assert(munmap(allocation, pageSize * 2) == 0);
#endif
}

static void test_null_address_is_ignored(void) {
    doRewrite(NULL, SIZE_MAX);
}

static void test_eight_and_nine_byte_gifs_remain_unchanged(void) {
    GifByte eightByteGif[] = {'G', 'I', 'F', '8', '9', 'a', 0, 0};
    GifByte nineByteGif[] = {'G', 'I', 'F', '8', '9', 'a', 0, 0, 0};
    GifByte eightByteOriginal[sizeof(eightByteGif)];
    GifByte nineByteOriginal[sizeof(nineByteGif)];
    memcpy(eightByteOriginal, eightByteGif, sizeof(eightByteGif));
    memcpy(nineByteOriginal, nineByteGif, sizeof(nineByteGif));

    doRewrite(eightByteGif, sizeof(eightByteGif));
    doRewrite(nineByteGif, sizeof(nineByteGif));

    assert(memcmp(eightByteGif, eightByteOriginal, sizeof(eightByteGif)) == 0);
    assert(memcmp(nineByteGif, nineByteOriginal, sizeof(nineByteGif)) == 0);
}

static void test_rewrite_only_when_complete_candidate_is_available(void) {
    GifByte truncatedGif[] = {'G', 'I', 'F', '8', '9', 'a', 0, 0x21, (GifByte) 0xf9, 0x04, 0, 0, 0, 0};
    GifByte completeGif[] = {'G', 'I', 'F', '8', '9', 'a', 0, 0x21, (GifByte) 0xf9, 0x04, 0, 0, 0, 0, 0};

    doRewrite(truncatedGif, sizeof(truncatedGif));
    doRewrite(completeGif, sizeof(completeGif));

    assert(truncatedGif[11] == 0);
    assert(completeGif[11] == DEFAULT_FRAME_DELAY);
}

static void test_high_delay_low_byte_is_not_sign_extended(void) {
    // 延迟低字节 0x80 (= 1280ms) 高位为 1，不得因有符号 char 扩展成负数而被误覆写
    GifByte highDelayGif[] = {
        'G', 'I', 'F', '8', '9', 'a', 0,
        0x21, (GifByte) 0xf9, 0x04, 0, (GifByte) 0x80, 0x00, 0, 0,
    };

    doRewrite(highDelayGif, sizeof(highDelayGif));

    assert((unsigned char) highDelayGif[11] == 0x80);
    assert((unsigned char) highDelayGif[12] == 0x00);
}

int main(void) {
    test_seven_byte_gif_does_not_read_past_end();
    test_null_address_is_ignored();
    test_eight_and_nine_byte_gifs_remain_unchanged();
    test_rewrite_only_when_complete_candidate_is_available();
    test_high_delay_low_byte_is_not_sign_extended();
    puts("gifutils rewrite tests passed");
    return 0;
}
