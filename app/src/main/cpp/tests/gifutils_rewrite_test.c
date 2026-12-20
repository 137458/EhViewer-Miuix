#include <assert.h>
#include <stdint.h>
#include <stdio.h>
#include <string.h>
#include <windows.h>

#include "../gifutils_rewrite.h"

static void test_seven_byte_gif_does_not_read_past_end(void) {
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

int main(void) {
    test_seven_byte_gif_does_not_read_past_end();
    test_null_address_is_ignored();
    test_eight_and_nine_byte_gifs_remain_unchanged();
    test_rewrite_only_when_complete_candidate_is_available();
    puts("gifutils rewrite tests passed");
    return 0;
}
