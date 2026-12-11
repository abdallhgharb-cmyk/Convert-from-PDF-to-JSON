package com.example

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class ExampleRobolectricTest {

  @Test
  fun `read string from context`() {
    val context = ApplicationProvider.getApplicationContext<Context>()
    val appName = context.getString(R.string.app_name)
    assertEquals("كتاب 3D", appName)
  }

  @Test
  fun `sample book round trips through json codec`() {
    val sample = com.example.model.SampleBooks.interactivePhysicsSample
    val json = com.example.model.BookJsonCodec.serializeBookDocument(sample)
    val parsed = com.example.model.BookJsonCodec.parseBookDocument(json)
    assertEquals(sample.pages.size, parsed.pages.size)
    assertEquals(sample.meta.title, parsed.meta.title)
  }
}
