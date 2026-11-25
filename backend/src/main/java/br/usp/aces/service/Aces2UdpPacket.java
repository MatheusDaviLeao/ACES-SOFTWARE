package br.usp.aces.service;

/** Um datagrama ACES2 já validado, antes de ser agregado em uma janela analítica. */
record Aces2UdpPacket(String deviceCode, long sequence, int frameCount, int flags, byte[] stereoFrames) { }
