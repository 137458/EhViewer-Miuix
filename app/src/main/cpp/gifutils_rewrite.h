#ifndef EHVIEWER_GIFUTILS_REWRITE_H
#define EHVIEWER_GIFUTILS_REWRITE_H

#include <stdbool.h>
#include <stddef.h>
#include <string.h>

#define GIF_HEADER_87A "GIF87a"
#define GIF_HEADER_89A "GIF89a"
#define GIF_HEADER_LENGTH 6

static const int FRAME_DELAY_START_MARKER = 0x0021F904;
typedef signed char GifByte;

#define FRAME_DELAY_START_MARKER_BYTES ((GifByte *)(&FRAME_DELAY_START_MARKER))
#define MINIMUM_FRAME_DELAY 2
#define DEFAULT_FRAME_DELAY 10

static inline bool isGif(void *addr) {
    return !memcmp(addr, GIF_HEADER_87A, GIF_HEADER_LENGTH) ||
           !memcmp(addr, GIF_HEADER_89A, GIF_HEADER_LENGTH);
}

static inline void doRewrite(GifByte *addr, size_t size) {
    if (addr == NULL || size < 9 || !isGif(addr)) return;
    for (size_t i = 0; i < size - 8; i++) {
        if (addr[i] == FRAME_DELAY_START_MARKER_BYTES[3] && addr[i + 1] == FRAME_DELAY_START_MARKER_BYTES[2] &&
            addr[i + 2] == FRAME_DELAY_START_MARKER_BYTES[1] &&
            addr[i + 3] == FRAME_DELAY_START_MARKER_BYTES[0]) {
            GifByte *end = addr + i + 4;
            if (end[4] != 0) continue;
            int frameDelay = ((unsigned char) end[2] << 8) | (unsigned char) end[1];
            if (frameDelay >= MINIMUM_FRAME_DELAY)
                break;
            end[1] = DEFAULT_FRAME_DELAY;
            end[2] = 0;
        }
    }
}

#endif
