package com.example

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.example.model.MusicLocation
import com.example.model.MusicTrack
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class ExampleRobolectricTest {

    @Test
    fun `read string from context`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val appName = context.getString(R.string.app_name)
        assertEquals("AURORA", appName)
    }

    @Test
    fun `music track formatting handles duration and size correctly`() {
        val track = MusicTrack(
            id = "test_1",
            title = "Test Song",
            artist = "Test Artist",
            album = "Test Album",
            durationMs = 185000,
            sizeBytes = 25 * 1024 * 1024,
            format = "m4a",
            uriString = "content://test",
            fileName = "song.m4a",
            locationId = "loc_1",
            isAlac = true
        )
        assertEquals("3:05", track.durationFormatted)
        assertEquals("25.0 MB", track.sizeFormatted)
        assertTrue(track.isAlac)
    }

    @Test
    fun `music location initializes with zero count`() {
        val loc = MusicLocation(
            id = "loc_test",
            name = "My Lossless Music",
            uriString = "content://loc_test",
            trackCount = 0
        )
        assertEquals(0, loc.trackCount)
        assertEquals("My Lossless Music", loc.name)
    }
}
