package com.example

import com.example.model.PageBlock
import com.example.model.SampleBooks
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ExampleUnitTest {
  @Test
  fun sampleBookMetadataIsConsistent() {
    val sample = SampleBooks.interactivePhysicsSample
    assertEquals(3, sample.pages.size)
    assertEquals(sample.pages.size, sample.meta.totalPages)
    assertEquals(3, sample.meta.lawsCount)
    assertEquals(3, sample.meta.mediaCount)
    assertTrue(sample.pages.first().blocks.any { it is PageBlock.Law })
  }
}
