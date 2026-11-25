package br.usp.aces.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.nio.ByteBuffer;
import java.nio.ByteOrder;

import br.usp.aces.config.UdpIngestionProperties.Channel;
import org.junit.jupiter.api.Test;

class Aces2UdpPacketDecoderTest {
    private final Aces2UdpPacketDecoder decoder = new Aces2UdpPacketDecoder();

    @Test
    void decodesDeviceCodeAndExtractsEitherLittleEndianChannel() {
        ByteBuffer packet = ByteBuffer.allocate(12 + 8).order(ByteOrder.BIG_ENDIAN);
        packet.putInt(42);
        packet.putInt(42);
        packet.putShort((short) 2);
        packet.putShort((short) 3);
        packet.order(ByteOrder.LITTLE_ENDIAN);
        packet.putShort((short) -100); // left, frame 1
        packet.putShort((short) 200);  // right, frame 1
        packet.putShort((short) 300);  // left, frame 2
        packet.putShort((short) -400); // right, frame 2

        Aces2UdpPacket decoded = decoder.decode(packet.array(), 0, packet.capacity());

        assertThat(decoded.deviceCode()).isEqualTo("0000002A");
        assertThat(decoded.sequence()).isEqualTo(42);
        assertThat(decoded.frameCount()).isEqualTo(2);
        assertThat(decoded.flags()).isEqualTo(3);
        assertThat(readShorts(decoder.selectMonoChannel(decoded, Channel.LEFT)))
                .containsExactly((short) -100, (short) 300);
        assertThat(readShorts(decoder.selectMonoChannel(decoded, Channel.RIGHT)))
                .containsExactly((short) 200, (short) -400);
    }

    @Test
    void normalizesTheEntireUnsigned32BitMagicRange() {
        ByteBuffer packet = ByteBuffer.allocate(12 + 4).order(ByteOrder.BIG_ENDIAN);
        packet.putInt(0xffff_ffff);
        packet.putInt(0);
        packet.putShort((short) 1);
        packet.putShort((short) 0);
        packet.order(ByteOrder.LITTLE_ENDIAN).putInt(0);

        Aces2UdpPacket decoded = decoder.decode(packet.array(), 0, packet.capacity());

        assertThat(decoded.deviceCode()).isEqualTo("FFFFFFFF");
    }

    @Test
    void rejectsMalformedDatagrams() {
        assertThatThrownBy(() -> decoder.decode(new byte[11], 0, 11))
                .isInstanceOf(IllegalArgumentException.class);

        ByteBuffer invalidLength = ByteBuffer.allocate(12).order(ByteOrder.BIG_ENDIAN);
        invalidLength.putInt(42).putInt(1).putShort((short) 1).putShort((short) 0);
        assertThatThrownBy(() -> decoder.decode(invalidLength.array(), 0, invalidLength.capacity()))
                .isInstanceOf(IllegalArgumentException.class);

        ByteBuffer invalidDeviceCode = ByteBuffer.allocate(12).order(ByteOrder.BIG_ENDIAN);
        invalidDeviceCode.putInt(0).putInt(1).putShort((short) 0).putShort((short) 0);
        assertThatThrownBy(() -> decoder.decode(invalidDeviceCode.array(), 0, invalidDeviceCode.capacity()))
                .isInstanceOf(IllegalArgumentException.class);
    }

    private short[] readShorts(byte[] pcm) {
        ByteBuffer buffer = ByteBuffer.wrap(pcm).order(ByteOrder.LITTLE_ENDIAN);
        short[] samples = new short[pcm.length / Short.BYTES];
        for (int index = 0; index < samples.length; index++) samples[index] = buffer.getShort();
        return samples;
    }
}
