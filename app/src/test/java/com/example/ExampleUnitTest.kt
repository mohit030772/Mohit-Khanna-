package com.example

import org.junit.Assert.*
import org.junit.Test

class ExampleUnitTest {
  @Test
  fun addition_isCorrect() {
    assertEquals(4, 2 + 2)
  }

  @Test
  fun testViewModelUnitRanges() {
    val viewModel = AmmoniaViewModel()
    
    // Check range strings for different units
    val metricRange = viewModel.getTempRangeString("°C")
    val imperialRange = viewModel.getTempRangeString("°F")
    
    assertTrue(metricRange.contains("-50.0"))
    assertTrue(imperialRange.contains("-58.0"))
    
    val metricPressRange = viewModel.getPressRangeString("bar(g)")
    val imperialPressRange = viewModel.getPressRangeString("psi(g)")
    
    assertTrue(metricPressRange.contains("115.0"))
    assertTrue(imperialPressRange.contains("1660.0"))
  }

  @Test
  fun testUnitConversions() {
    val viewModel = AmmoniaViewModel()
    
    // Test default °C conversion
    val tempInC = viewModel.convertTempToCelsius(68.0, "°F")
    assertEquals(20.0, tempInC, 0.01)
  }
}
