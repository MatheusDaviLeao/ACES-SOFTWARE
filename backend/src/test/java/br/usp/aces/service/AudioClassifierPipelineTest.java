package br.usp.aces.service;

import static org.assertj.core.api.Assertions.assertThat;

import java.nio.ByteBuffer;
import java.nio.ByteOrder;

import org.junit.jupiter.api.Test;

class AudioClassifierPipelineTest {

    @Test
    void downmixesStereoPcmAndResamplesFrom48KhzTo16Khz() {
        ByteBuffer pcm = ByteBuffer.allocate(48 * 4).order(ByteOrder.LITTLE_ENDIAN);
        for (int index = 0; index < 48; index++) {
            pcm.putShort((short) 16_000);
            pcm.putShort((short) 16_000);
        }

        float[] waveform = AudioClassifierPipeline.stereo48kToMono16k(pcm.array());

        assertThat(waveform).hasSize(16);
        // A borda do filtro é suavizada; no centro, a onda constante deve preservar a amplitude.
        assertThat(waveform[8]).isCloseTo((float) (16_000.0 / 32_768.0), org.assertj.core.data.Offset.offset(0.002f));
    }
}
