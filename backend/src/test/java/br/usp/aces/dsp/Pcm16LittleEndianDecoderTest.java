package br.usp.aces.dsp;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import org.junit.jupiter.api.Test;

class Pcm16LittleEndianDecoderTest {

    private final PcmDecoder decoder = new Pcm16LittleEndianDecoder();

    @Test
    void decodesSignedLittleEndianSamplesAndNormalizesThem() {
        byte[] payload = {0x00, (byte) 0x80, 0x00, 0x00, (byte) 0xFF, 0x7F};

        double[] samples = decoder.decode(payload, PcmFormat.PCM_SIGNED_16_LE_MONO_48_KHZ);

        assertThat(samples).containsExactly(-1.0, 0.0, 32_767.0 / 32_768.0);
    }

    @Test
    void rejectsOddOrEmptyPayloads() {
        assertThatThrownBy(() -> decoder.decode(new byte[0], PcmFormat.PCM_SIGNED_16_LE_MONO_48_KHZ))
                .isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> decoder.decode(new byte[] {0x01}, PcmFormat.PCM_SIGNED_16_LE_MONO_48_KHZ))
                .isInstanceOf(IllegalArgumentException.class);
    }
}
