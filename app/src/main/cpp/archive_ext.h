#ifndef EHVIEWER_ARCHIVE_EXT_H
#define EHVIEWER_ARCHIVE_EXT_H

#include <stdbool.h>
#include <string.h>

#define SUPPORT_EXT_COUNT 11

static const char supportExt[SUPPORT_EXT_COUNT][5] = {
        "jpeg",
        "jpg",
        "png",
        "gif",
        "webp",
        "bmp",
        "ico",
        "wbmp",
        "heic",
        "heif",
        "avif"
};

static inline int archive_filename_is_playable_file(const char *name) {
    if (!name)
        return false;
    const char *dotptr = strrchr(name, '.');
    if (dotptr == NULL || dotptr[1] == '\0')
        return false;
    dotptr++;
    for (int i = 0; i < SUPPORT_EXT_COUNT; i++) {
        const unsigned char *candidate = (const unsigned char *) dotptr;
        const unsigned char *supported = (const unsigned char *) supportExt[i];
        bool matches = true;
        while (*candidate && *supported) {
            unsigned char actual = *candidate++;
            unsigned char expected = *supported++;
            if (actual >= 'A' && actual <= 'Z')
                actual += 'a' - 'A';
            if (expected >= 'A' && expected <= 'Z')
                expected += 'a' - 'A';
            if (actual != expected) {
                matches = false;
                break;
            }
        }
        if (matches && *candidate == '\0' && *supported == '\0')
            return true;
    }
    return false;
}

#endif
