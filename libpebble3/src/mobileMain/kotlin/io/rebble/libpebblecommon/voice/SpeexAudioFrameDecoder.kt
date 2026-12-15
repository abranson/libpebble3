package io.rebble.libpebblecommon.voice

import coredevices.speex.SpeexCodec
import coredevices.speex.SpeexDecodeResult

@OptIn(ExperimentalUnsignedTypes::class)
public actual class SpeexAudioFrameDecoder actual constructor() : AudioFrameDecoder {
    override fun open(encoderInfo: VoiceEncoderInfo): AudioPcmDecoder? {
        val speex = encoderInfo as? VoiceEncoderInfo.Speex ?: return null
        val codec = SpeexCodec(
            sampleRate = speex.sampleRate,
            bitRate = speex.bitRate,
            frameSize = speex.frameSize,
        )
        val pcm = ByteArray(speex.frameSize * Short.SIZE_BYTES)
        return object : AudioPcmDecoder {
            override fun decode(frame: UByteArray): ByteArray? {
                val result = codec.decodeFrame(frame.asByteArray(), pcm, hasHeaderByte = true)
                return if (result == SpeexDecodeResult.Success) pcm.copyOf() else null
            }

            override fun close() {
                codec.close()
            }
        }
    }
}
