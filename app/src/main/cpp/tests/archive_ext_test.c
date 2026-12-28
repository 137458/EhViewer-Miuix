#include <assert.h>
#include <stdio.h>

#include "../archive_ext.h"

static void test_supported_extensions_are_recognized_case_insensitively(void) {
    assert(archive_filename_is_playable_file("page.jpg"));
    assert(archive_filename_is_playable_file("page.JPG"));
    assert(archive_filename_is_playable_file("nested/CHAPTER.AvIf"));
    assert(archive_filename_is_playable_file("nested/image.PnG"));
}

static void test_unsupported_or_missing_extensions_are_rejected(void) {
    assert(!archive_filename_is_playable_file(NULL));
    assert(!archive_filename_is_playable_file("page"));
    assert(!archive_filename_is_playable_file("page."));
    assert(!archive_filename_is_playable_file("page.jpeg.tmp"));
    assert(!archive_filename_is_playable_file("page.txt"));
}

int main(void) {
    test_supported_extensions_are_recognized_case_insensitively();
    test_unsupported_or_missing_extensions_are_rejected();
    puts("archive extension tests passed");
    return 0;
}
