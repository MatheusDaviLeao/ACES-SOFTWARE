package br.usp.aces.service;

/** Conversão compartilhada do PCM que será usado pela importação de vídeo e pela futura captura ACES2. */
public final class AudioClassifierPipeline {
    private static final int DECIMATION = 3;
    private static final int HALF_TAPS = 31;
    private static final double[] FILTER = lowPassFilter();
    private static final double[][] FILTER_32K = make32kFilters();

    private AudioClassifierPipeline() { }

    /** PCM signed 16-bit little-endian, estéreo, 48 kHz -> waveform mono float32, 16 kHz. */
    public static float[] stereo48kToMono16k(byte[] pcm) {
        if (pcm.length == 0 || pcm.length % 4 != 0) throw new IllegalArgumentException("PCM estéreo 16-bit inválido.");
        int frames = pcm.length / 4;
        double[] mono = new double[frames];
        for (int frame = 0; frame < frames; frame++) {
            int offset = frame * 4;
            mono[frame] = (sampleAt(pcm, offset) + sampleAt(pcm, offset + 2)) / 65_536.0;
        }
        float[] output = new float[frames / DECIMATION];
        for (int index = 0; index < output.length; index++) {
            int center = index * DECIMATION;
            double sum = 0.0;
            for (int tap = -HALF_TAPS; tap <= HALF_TAPS; tap++) {
                int source = Math.max(0, Math.min(mono.length - 1, center + tap));
                sum += mono[source] * FILTER[tap + HALF_TAPS];
            }
            output[index] = (float) Math.max(-1.0, Math.min(0.9999695, sum));
        }
        return output;
    }

    /** PCM estéreo 48 kHz para PCM mono 48 kHz: usado para alimentar o mesmo DSP do vídeo simulado. */
    public static byte[] stereo48kToMonoPcm(byte[] pcm) {
        if (pcm.length == 0 || pcm.length % 4 != 0) throw new IllegalArgumentException("PCM estéreo 16-bit inválido.");
        byte[] mono = new byte[pcm.length / 2];
        for (int frame = 0; frame < pcm.length / 4; frame++) {
            int mixed = (sampleAt(pcm, frame * 4) + sampleAt(pcm, frame * 4 + 2)) / 2;
            int offset = frame * 2;
            mono[offset] = (byte) mixed;
            mono[offset + 1] = (byte) (mixed >>> 8);
        }
        return mono;
    }

    /** Uma janela mono PCM de 48 kHz para 32 kHz, com filtro antialias. */
    public static float[] mono48kToMono32k(byte[] pcm) {
        if (pcm.length == 0 || pcm.length % 2 != 0) throw new IllegalArgumentException("PCM mono 16-bit inválido.");
        int samples = pcm.length / 2;
        float[] output = new float[(int) ((long) samples * 2 / 3)];
        // Sinc janelado: corte a 15 kHz, abaixo do Nyquist de 16 kHz.
        for (int out = 0; out < output.length; out++) {
            int center = out * 3 / 2;
            double[] coefficients = FILTER_32K[out % 2];
            double sum = 0;
            for (int tap = -23; tap <= 24; tap++) {
                int index = Math.max(0, Math.min(samples - 1, center + tap));
                sum += sampleAt(pcm, index * 2) * coefficients[tap + 23];
            }
            output[out] = (float) Math.max(-1.0, Math.min(1.0, sum / 32768.0));
        }
        return output;
    }

    private static double[][] make32kFilters() {
        double[][] filters = new double[2][48];
        for (int phase = 0; phase < 2; phase++) {
            double total = 0;
            for (int tap = -23; tap <= 24; tap++) {
                double distance = tap - phase * 0.5;
                double sinc = Math.abs(distance) < 1e-9 ? 0.625 : Math.sin(Math.PI * 0.625 * distance) / (Math.PI * distance);
                double value = sinc * (0.5 + 0.5 * Math.cos(Math.PI * distance / 24.5));
                filters[phase][tap + 23] = value; total += value;
            }
            for (int tap = 0; tap < 48; tap++) filters[phase][tap] /= total;
        }
        return filters;
    }

    private static short sampleAt(byte[] pcm, int offset) {
        return (short) ((Byte.toUnsignedInt(pcm[offset + 1]) << 8) | Byte.toUnsignedInt(pcm[offset]));
    }

    private static double[] lowPassFilter() {
        int taps = HALF_TAPS * 2 + 1;
        double cutoff = 7_000.0 / 48_000.0;
        double[] coefficients = new double[taps];
        double sum = 0.0;
        for (int index = 0; index < taps; index++) {
            int n = index - HALF_TAPS;
            double sinc = n == 0 ? 2.0 * cutoff : Math.sin(2.0 * Math.PI * cutoff * n) / (Math.PI * n);
            double hamming = 0.54 - 0.46 * Math.cos(2.0 * Math.PI * index / (taps - 1));
            coefficients[index] = sinc * hamming;
            sum += coefficients[index];
        }
        for (int index = 0; index < taps; index++) coefficients[index] /= sum;
        return coefficients;
    }
}
