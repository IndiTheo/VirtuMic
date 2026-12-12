package com.indidevs.virtumic

import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Assert.assertNotNull
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config

@RunWith(AndroidJUnit4::class)
@Config(application = MicApplication::class)
class MicApplicationTest {

    @Test
    fun `application onCreate initializes security providers without crashing`() {
        val application = ApplicationProvider.getApplicationContext<MicApplication>()
        assertNotNull(application)
    }
}
