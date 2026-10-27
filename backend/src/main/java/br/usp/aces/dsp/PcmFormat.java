package br.usp.aces.dsp;

/** Formato PCM confirmado para a primeira integração de aquisição. */
public record PcmFormat(int sampleRateHz, int bitsPerSample, int channels, ByteOrder byteOrder) {

    public static final PcmFormat PCM_SIGNED_16_LE_MONO_48_KHZ =
            new PcmFormat(48_000, 16, 1, ByteOrder.LITTLE_ENDIAN);

    public PcmFormat {
        if (sampleRateHz <= 0 || bitsPerSample != 16 || channels != 1) {
            throw new IllegalArgumentException("O MVP suporta somente PCM signed 16-bit, mono e taxa positiva.");
        }
    }

    public enum ByteOrder {
        LITTLE_ENDIAN
    }
}
