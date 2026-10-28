package br.usp.aces.dsp;

/** Converte amostras normalizadas para PCM de teste no mesmo formato aceito pela ingestão. */
public final class Pcm16LittleEndianEncoder {
    public byte[] encode(double[] samples) {
        byte[] payload = new byte[samples.length * 2];
        for (int index = 0; index < samples.length; index++) {
            double sample = Math.clamp(samples[index], -1.0, 32767.0 / 32768.0);
            short value = (short) Math.round(sample * 32768.0);
            payload[index * 2] = (byte) value;
            payload[index * 2 + 1] = (byte) (value >>> 8);
        }
        return payload;
    }
}
