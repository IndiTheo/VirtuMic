package com.indidevs.virtumic.media3

import android.media.AudioFormat
import androidx.media3.exoplayer.audio.AudioSink
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class AudioTrackRenderersFactoryTest {

    @Test
    fun `provideAudioTrack throws InitializationException when trackProvider returns null`() {
        val context = ApplicationProvider.getApplicationContext<android.content.Context>()
        val audioFormat = AudioFormat.Builder()
            .setSampleRate(48000)
            .setChannelMask(AudioFormat.CHANNEL_OUT_STEREO)
            .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
            .build()

        val factory = AudioTrackRenderersFactory(
            context = context,
            targetFormatProvider = { audioFormat },
            trackProvider = { null }
        )

        val exception = assertThrows(AudioSink.InitializationException::class.java) {
            factory.provideAudioTrack()
        }

        assertEquals(48000, exception.format.sampleRate)
        assertEquals(2, exception.format.channelCount)
    }
}
