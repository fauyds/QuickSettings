package com.example

import com.example.model.LargeTileCustomStyle
import com.example.model.LargeTileStylePreset
import com.example.model.TileCategory
import com.example.model.icon
import org.junit.Assert.*
import org.junit.Test

/**
 * Example local unit test, which will execute on the development machine (host).
 */
class ExampleUnitTest {
  @Test
  fun addition_isCorrect() {
    assertEquals(4, 2 + 2)
  }

  @Test
  fun testLargeTileCustomStyle_removeBackground() {
    val defaultStyle = LargeTileCustomStyle()
    assertTrue(defaultStyle.isDefault)
    assertNull(defaultStyle.removeBackground)

    val noBgStyle = LargeTileCustomStyle(removeBackground = true)
    assertFalse(noBgStyle.isDefault)
    assertEquals(true, noBgStyle.removeBackground)

    val customAccentStyle = LargeTileCustomStyle(customAccentArgb = 0xFF55AA)
    assertFalse(customAccentStyle.isDefault)
    assertEquals(0xFF55AA, customAccentStyle.customAccentArgb)
  }

  @Test
  fun testTileCategory_icons() {
    for (category in TileCategory.entries) {
      assertNotNull("Icon should be defined for category $category", category.icon)
    }
  }
}

