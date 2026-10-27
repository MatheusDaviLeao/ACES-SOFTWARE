package br.usp.aces.dsp;

/** Decodificador para PCM signed 16-bit little-endian mono. */
public final class Pcm16LittleEndianDecoder implements PcmDecoder {

    private static final double NORMALIZATION_FACTOR = 32_768.0;

    @Override
    public double[] decode(byte[] payload, PcmFormat format) {
        if (format.bitsPerSample() != 16 || format.byteOrder() != PcmFormat.ByteOrder.LITTLE_ENDIAN
                || format.channels() != 1) {
            throw new IllegalArgumentException("Formato PCM não suportado pelo decodificador de 16-bit little-endian mono.");
        }
        if (payload.length == 0 || payload.length % 2 != 0) {
            throw new IllegalArgumentException("Um bloco PCM 16-bit deve conter uma quantidade par e não nula de bytes.");
        }

        double[] samples = new double[payload.length / 2];
        for (int index = 0; index < samples.length; index++) {
            int offset = index * 2;
            int leastSignificantByte = Byte.toUnsignedInt(payload[offset]);
            int mostSignificantByte = payload[offset + 1];
            short pcmValue = (short) ((mostSignificantByte << 8) | leastSignificantByte);
            samples[index] = pcmValue / NORMALIZATION_FACTOR;
        }
        return samples;
    }
}
