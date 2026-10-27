package br.usp.aces.dsp;

/** Decodifica PCM em amostras normalizadas, sem conhecer o transporte de origem. */
public interface PcmDecoder {
    double[] decode(byte[] payload, PcmFormat format);
}
