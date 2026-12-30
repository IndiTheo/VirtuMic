package com.indidevs.virtumic.media3

import android.media.AudioFormat
import android.os.Build
import androidx.annotation.OptIn
import androidx.media3.common.C
import androidx.media3.common.Format
import androidx.media3.common.MimeTypes
import androidx.media3.common.util.UnstableApi
import androidx.media3.common.util.Util

/**
 * Converts an Android platform [AudioFormat] to a Media3 [Format].
 */
@OptIn(UnstableApi::class)
fun AudioFormat.toMedia3Format(): Format {
    val channels = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M && channelCount > 0) {
        channelCount
    } else if (channelMask != AudioFormat.CHANNEL_INVALID && channelMask != 0) {
        Integer.bitCount(channelMask)
    } else {
        2
    }

    val pcmEncoding = Util.getPcmEncoding(encoding)

    return if (pcmEncoding != C.ENCODING_INVALID) {
        Util.getPcmFormat(pcmEncoding, channels, sampleRate)
    } else {
        Format.Builder()
            .setSampleRate(sampleRate)
            .setChannelCount(channels)
            .setSampleMimeType(MimeTypes.AUDIO_RAW)
            .setPcmEncoding(C.ENCODING_PCM_16BIT)
            .build()
    }
}
