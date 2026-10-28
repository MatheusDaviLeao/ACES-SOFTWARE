package br.usp.aces.dsp;

/** Potência digital agregada em uma banda, já limitada pela frequência de Nyquist. */
public record FrequencyBandEnergy(String name, double lowerHz, double upperHz, double power) {
}
