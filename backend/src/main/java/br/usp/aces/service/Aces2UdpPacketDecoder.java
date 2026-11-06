package br.usp.aces.service;

import java.net.DatagramPacket;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.util.Arrays;

import br.usp.aces.config.UdpIngestionProperties.Channel;

/** Decodifica o protocolo emitido em ACES2/software/esp32/main/main.c. */
final class Aces2UdpPacketDecoder {
    static final int MAGIC = 0x41434553; // ASCII "ACES"
    static final int HEADER_SIZE_BYTES = 12;
    static final int STEREO_FRAME_SIZE_BYTES = 4;

    Aces2UdpPacket decode(DatagramPacket datagram) {
        return decode(datagram.getData(), datagram.getOffset(), datagram.getLength());
    }

    Aces2UdpPacket decode(byte[] data, int offset, int length) {
        if (length < HEADER_SIZE_BYTES) {
            throw new IllegalArgumentException("Datagrama ACES2 menor que o cabeçalho UDP.");
        }
        ByteBuffer header = ByteBuffer.wrap(data, offset, HEADER_SIZE_BYTES).order(ByteOrder.BIG_ENDIAN);
        int magic = header.getInt();
        long sequence = Integer.toUnsignedLong(header.getInt());
        int frameCount = Short.toUnsignedInt(header.getShort());
        int flags = Short.toUnsignedInt(header.getShort());
        int expectedLength = HEADER_SIZE_BYTES + frameCount * STEREO_FRAME_SIZE_BYTES;
        if (magic != MAGIC || frameCount == 0 || length != expectedLength) {
            throw new IllegalArgumentException("Datagrama ACES2 inválido: cabeçalho, quantidade de frames ou tamanho divergente.");
        }
        return new Aces2UdpPacket(sequence, frameCount, flags,
                Arrays.copyOfRange(data, offset + HEADER_SIZE_BYTES, offset + length));
    }

    byte[] selectMonoChannel(Aces2UdpPacket packet, Channel channel) {
        int channelOffset = channel == Channel.LEFT ? 0 : 2;
        byte[] mono = new byte[packet.frameCount() * Short.BYTES];
        byte[] stereo = packet.stereoFrames();
        for (int frame = 0; frame < packet.frameCount(); frame++) {
            System.arraycopy(stereo, frame * STEREO_FRAME_SIZE_BYTES + channelOffset, mono, frame * Short.BYTES,
                    Short.BYTES);
        }
        return mono;
    }
}
