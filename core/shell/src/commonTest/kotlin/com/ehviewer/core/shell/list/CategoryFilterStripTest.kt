package com.ehviewer.core.shell.list

import kotlin.test.Test
import kotlin.test.assertEquals

class CategoryFilterStripTest {
    @Test
    fun clickingACategoryFromAllSelectsOnlyThatCategory() {
        val checked = categoryPillIsChecked(CategoryChipFlags.ALL, 0x2)
        assertEquals(false, checked)
        assertEquals(0x2, categorySelectionAfterToggle(CategoryChipFlags.ALL, 0x2, checked = !checked))
    }

    @Test
    fun allStateDoesNotMarkIndividualCategoryChecked() {
        assertEquals(false, categoryPillIsChecked(CategoryChipFlags.ALL, 0x2))
    }

    @Test
    fun selectedCategoriesOnlyMarkTheirOwnPillsChecked() {
        assertEquals(true, categoryPillIsChecked(0x6, 0x2))
        assertEquals(true, categoryPillIsChecked(0x6, 0x4))
        assertEquals(false, categoryPillIsChecked(0x6, 0x8))
    }

    @Test
    fun selectingAnotherCategoryAddsItsFlagToTheCurrentSelection() {
        assertEquals(0x6, categorySelectionAfterToggle(0x2, 0x4, checked = true))
    }

    @Test
    fun deselectingOneOfSeveralCategoriesKeepsTheOthersSelected() {
        assertEquals(0x4, categorySelectionAfterToggle(0x6, 0x2, checked = false))
    }

    @Test
    fun deselectingTheLastCategoryRestoresAllCategories() {
        assertEquals(CategoryChipFlags.ALL, categorySelectionAfterToggle(0x4, 0x4, checked = false))
    }
}
