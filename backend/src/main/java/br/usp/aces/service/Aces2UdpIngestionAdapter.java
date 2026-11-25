package br.usp.aces.service;

import java.io.IOException;
import java.net.DatagramPacket;
import java.net.DatagramSocket;
import java.net.InetSocketAddress;
import java.net.SocketException;
import java.net.SocketTimeoutException;
import java.time.Instant;
import java.util.HashMap;
import java.util.Map;

import br.usp.aces.config.UdpIngestionProperties;
import br.usp.aces.model.Device;
import br.usp.aces.model.MeasurementQuality;
import br.usp.aces.repository.DeviceRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.context.SmartLifecycle;
import org.springframework.stereotype.Component;

/**
 * Ponte entre o UDP de áudio do ACES2 e a pipeline PCM do backend.
 * Cada datagrama inicia com o MAGIC de 32 bits do dispositivo,
 * permitindo que vários dispositivos compartilhem a mesma porta UDP.
 */
@Component
public class Aces2UdpIngestionAdapter implements SmartLifecycle {
    private static final Logger logger = LoggerFactory.getLogger(Aces2UdpIngestionAdapter.class);
    private static final int SAMPLE_RATE_HZ = 48_000;
    private static final int WINDOW_SAMPLES = 4_800;
    private static final int MAX_DATAGRAM_BYTES = 65_535;
    private static final int FRAMES_PER_ACES2_DATAGRAM = 256;
    private static final long MAX_SYNTHESIZED_MISSING_DATAGRAMS = 16;

    private final UdpIngestionProperties properties;
    private final MeasurementIngestionService ingestionService;
    private final RealtimeSoundEventService realtimeSoundEventService;
    private final DeviceRepository deviceRepository;
    private final Aces2UdpPacketDecoder decoder = new Aces2UdpPacketDecoder();
    private final Map<String, DeviceStreamState> streamsByDeviceCode = new HashMap<>();

    private volatile boolean running;
    private volatile DatagramSocket socket;
    private Thread receiverThread;

    public Aces2UdpIngestionAdapter(UdpIngestionProperties properties, MeasurementIngestionService ingestionService,
            RealtimeSoundEventService realtimeSoundEventService, DeviceRepository deviceRepository) {
        this.properties = properties;
        this.ingestionService = ingestionService;
        this.realtimeSoundEventService = realtimeSoundEventService;
        this.deviceRepository = deviceRepository;
    }

    @Override
    public synchronized void start() {
        if (running || !properties.isEnabled()) return;
        if (properties.getPort() < 1 || properties.getPort() > 65_535) {
            logger.error("ACES2 UDP não iniciado: porta UDP inválida {}.", properties.getPort());
            return;
        }
        if (properties.getSessionIdleTimeout().isZero() || properties.getSessionIdleTimeout().isNegative()
                || properties.getMaxSessionDuration().isZero() || properties.getMaxSessionDuration().isNegative()) {
            logger.error("ACES2 UDP não iniciado: os tempos de inatividade e duração máxima devem ser positivos.");
            return;
        }
        try {
            DatagramSocket openedSocket = new DatagramSocket(null);
            openedSocket.setReuseAddress(true);
            openedSocket.bind(new InetSocketAddress(properties.getPort()));
            openedSocket.setSoTimeout(1_000);
            socket = openedSocket;
            running = true;
            receiverThread = new Thread(this::receiveLoop, "aces2-udp-ingestion");
            receiverThread.setDaemon(true);
            receiverThread.start();
            logger.info("Adaptador UDP ACES2 escutando na porta {} para dispositivos identificados pelo MAGIC UDP de 32 bits (canal {}).",
                    properties.getPort(), properties.getChannel());
        } catch (IOException exception) {
            logger.error("Não foi possível abrir a porta UDP {} para o ACES2.", properties.getPort(), exception);
        }
    }

    @Override
    public synchronized void stop() {
        running = false;
        if (socket != null) socket.close();
    }

    @Override
    public void stop(Runnable callback) {
        stop();
        callback.run();
    }

    @Override
    public boolean isRunning() { return running; }

    @Override
    public boolean isAutoStartup() { return true; }

    private void receiveLoop() {
        byte[] buffer = new byte[MAX_DATAGRAM_BYTES];
        try {
            while (running) {
                DatagramPacket datagram = new DatagramPacket(buffer, buffer.length);
                try {
                    socket.receive(datagram);
                    handleDatagram(datagram, Instant.now());
                } catch (SocketTimeoutException ignored) {
                    completeIdleSessions();
                } catch (SocketException exception) {
                    if (running) logger.warn("Socket UDP do ACES2 interrompido.", exception);
                    break;
                } catch (IOException exception) {
                    logger.warn("Falha ao receber datagrama UDP do ACES2.", exception);
                } catch (RuntimeException exception) {
                    logger.warn("Datagrama ACES2 descartado sem interromper a recepção: {}", exception.getMessage());
                }
            }
        } finally {
            completeAllActiveSessions();
            socket = null;
            running = false;
        }
    }

    private void handleDatagram(DatagramPacket datagram, Instant receivedAt) {
        if (!isAllowedSource(datagram)) return;
        Aces2UdpPacket packet = decoder.decode(datagram);
        DeviceStreamState stream = streamFor(packet.deviceCode());
        rotateExpiredSession(packet.deviceCode(), stream, receivedAt);
        ensureActiveSession(packet.deviceCode(), stream, receivedAt);
        if (!acceptPacketSequence(packet.deviceCode(), stream, packet.sequence(), receivedAt)) return;
        appendSamples(packet.deviceCode(), stream, decoder.selectMonoChannel(packet, properties.getChannel()), false);
        stream.lastPacketSequence = packet.sequence();
        stream.lastPacketAt = receivedAt;
    }

    private boolean isAllowedSource(DatagramPacket datagram) {
        String configuredAddress = properties.getSourceAddress();
        if (configuredAddress == null || configuredAddress.isBlank()) return true;
        boolean allowed = configuredAddress.trim().equals(datagram.getAddress().getHostAddress());
        if (!allowed) logger.warn("Datagrama UDP ACES2 ignorado: origem {} não corresponde ao endereço configurado.",
                datagram.getAddress().getHostAddress());
        return allowed;
    }

    private DeviceStreamState streamFor(String deviceCode) {
        DeviceStreamState existing = streamsByDeviceCode.get(deviceCode);
        if (existing != null) return existing;
        Device device = deviceRepository.findByDeviceCode(deviceCode)
                .orElseThrow(() -> new IllegalArgumentException("Código de dispositivo UDP desconhecido: " + deviceCode + "."));
        DeviceStreamState stream = new DeviceStreamState(device.getId(), device.getEstablishment().getId());
        streamsByDeviceCode.put(deviceCode, stream);
        return stream;
    }

    private void ensureActiveSession(String deviceCode, DeviceStreamState stream, Instant receivedAt) {
        if (stream.activeSessionId != null) return;
        stream.sessionStartedAt = receivedAt;
        int recoveredSessions = ingestionService.completeActiveSessionsForDevice(stream.deviceId, stream.sessionStartedAt);
        if (recoveredSessions > 0) {
            logger.warn("{} sessão(ões) UDP ativa(s) sem receptor foram encerradas para o dispositivo {} ({}).",
                    recoveredSessions, stream.deviceId, deviceCode);
        }
        stream.activeSessionId = ingestionService.createSession(stream.deviceId, stream.sessionStartedAt).sessionId();
        realtimeSoundEventService.openSession(stream.deviceId, stream.establishmentId, stream.activeSessionId);
        stream.resetWindowState();
        stream.lastPacketAt = receivedAt;
        logger.info("Sessão {} aberta automaticamente para o fluxo UDP ACES2 do dispositivo {} ({}).",
                stream.activeSessionId, stream.deviceId, deviceCode);
    }

    private void rotateExpiredSession(String deviceCode, DeviceStreamState stream, Instant receivedAt) {
        if (stream.activeSessionId == null || stream.sessionStartedAt == null
                || !receivedAt.isAfter(stream.sessionStartedAt.plus(properties.getMaxSessionDuration()))) return;
        logger.info("Sessão UDP ACES2 {} do dispositivo {} atingiu a duração máxima de {}; iniciando uma nova sessão.",
                stream.activeSessionId, deviceCode, properties.getMaxSessionDuration());
        completeActiveSession(deviceCode, stream);
    }

    private boolean acceptPacketSequence(String deviceCode, DeviceStreamState stream, long receivedSequence, Instant receivedAt) {
        if (stream.lastPacketSequence == null) return true;
        long expectedSequence = (stream.lastPacketSequence + 1) & 0xffff_ffffL;
        if (receivedSequence == expectedSequence) return true;

        if (receivedSequence == 0 && expectedSequence != 0 && stream.lastPacketSequence > 1_024) {
            logger.info("Sequência UDP ACES2 reiniciada para o dispositivo {} ({}); abrindo nova sessão.", stream.deviceId, deviceCode);
            completeActiveSession(deviceCode, stream);
            ensureActiveSession(deviceCode, stream, receivedAt);
            return true;
        }
        if (Integer.compareUnsigned((int) receivedSequence, (int) expectedSequence) < 0) {
            logger.warn("Datagrama UDP ACES2 duplicado ou fora de ordem do dispositivo {}: esperado={}, recebido={}.",
                    deviceCode, expectedSequence, receivedSequence);
            return false;
        }

        long missingDatagrams = receivedSequence - expectedSequence;
        if (missingDatagrams <= MAX_SYNTHESIZED_MISSING_DATAGRAMS) {
            logger.warn("Lacuna de {} datagrama(s) UDP ACES2 para o dispositivo {}; inserindo silêncio e marcando a janela como MISSING.",
                    missingDatagrams, deviceCode);
            for (long packet = 0; packet < missingDatagrams; packet++) {
                appendSilence(deviceCode, stream, FRAMES_PER_ACES2_DATAGRAM);
            }
            return true;
        }
        logger.warn("Lacuna longa de {} datagramas UDP ACES2 para o dispositivo {}; mantendo a sessão e registrando descontinuidade.",
                missingDatagrams, deviceCode);
        skipLongGap(stream, missingDatagrams);
        return true;
    }

    private void skipLongGap(DeviceStreamState stream, long missingDatagrams) {
        stream.processedSamples += stream.windowSamples + missingDatagrams * FRAMES_PER_ACES2_DATAGRAM;
        stream.windowSamples = 0;
        stream.windowHasMissingAudio = true;
    }

    private void appendSilence(String deviceCode, DeviceStreamState stream, int samples) {
        appendSamples(deviceCode, stream, new byte[samples * Short.BYTES], true);
    }

    private void appendSamples(String deviceCode, DeviceStreamState stream, byte[] pcm, boolean missingAudio) {
        int inputOffset = 0;
        int inputSamples = pcm.length / Short.BYTES;
        while (inputSamples > 0) {
            int copiedSamples = Math.min(inputSamples, WINDOW_SAMPLES - stream.windowSamples);
            System.arraycopy(pcm, inputOffset, stream.windowPcm, stream.windowSamples * Short.BYTES, copiedSamples * Short.BYTES);
            stream.windowSamples += copiedSamples;
            inputOffset += copiedSamples * Short.BYTES;
            inputSamples -= copiedSamples;
            if (missingAudio) stream.windowHasMissingAudio = true;
            if (stream.windowSamples == WINDOW_SAMPLES) persistWindow(deviceCode, stream);
        }
    }

    private void persistWindow(String deviceCode, DeviceStreamState stream) {
        Instant capturedAt = stream.sessionStartedAt.plusNanos(stream.processedSamples * 1_000_000_000L / SAMPLE_RATE_HZ);
        MeasurementQuality quality = stream.windowHasMissingAudio ? MeasurementQuality.MISSING : MeasurementQuality.VALID;
        byte[] pcmWindow = stream.windowPcm.clone();
        ingestionService.ingestPcmWindow(stream.activeSessionId, stream.nextWindowSequence++, capturedAt, pcmWindow, quality,
                false, false);
        realtimeSoundEventService.acceptPcmWindow(stream.deviceId, stream.activeSessionId, capturedAt, pcmWindow, quality);
        stream.processedSamples += WINDOW_SAMPLES;
        stream.windowSamples = 0;
        stream.windowHasMissingAudio = false;
        logger.trace("Janela PCM persistida para o dispositivo {}.", deviceCode);
    }

    private void completeIdleSessions() {
        Instant now = Instant.now();
        streamsByDeviceCode.forEach((deviceCode, stream) -> {
            if (stream.activeSessionId != null && stream.lastPacketAt != null
                    && now.isAfter(stream.lastPacketAt.plus(properties.getSessionIdleTimeout()))) {
                logger.info("Fluxo UDP ACES2 do dispositivo {} inativo; encerrando a sessão {}.", deviceCode, stream.activeSessionId);
                completeActiveSession(deviceCode, stream);
            }
        });
    }

    private void completeAllActiveSessions() {
        streamsByDeviceCode.forEach(this::completeActiveSession);
    }

    private void completeActiveSession(String deviceCode, DeviceStreamState stream) {
        if (stream.activeSessionId == null) return;
        Long sessionId = stream.activeSessionId;
        stream.activeSessionId = null;
        try {
            realtimeSoundEventService.completeSession(stream.deviceId, sessionId, Instant.now());
            ingestionService.completeSession(sessionId, Instant.now());
        } catch (RuntimeException exception) {
            logger.warn("Não foi possível encerrar a sessão UDP ACES2 {} do dispositivo {}.", sessionId, deviceCode, exception);
        } finally {
            stream.sessionStartedAt = null;
            stream.lastPacketAt = null;
            stream.lastPacketSequence = null;
            stream.resetWindowState();
        }
    }

    private static final class DeviceStreamState {
        private final long deviceId;
        private final long establishmentId;
        private final byte[] windowPcm = new byte[WINDOW_SAMPLES * Short.BYTES];
        private Long activeSessionId;
        private Instant sessionStartedAt;
        private Instant lastPacketAt;
        private Long lastPacketSequence;
        private long processedSamples;
        private long nextWindowSequence = 1;
        private int windowSamples;
        private boolean windowHasMissingAudio;

        private DeviceStreamState(long deviceId, long establishmentId) {
            this.deviceId = deviceId;
            this.establishmentId = establishmentId;
        }

        private void resetWindowState() {
            processedSamples = 0;
            nextWindowSequence = 1;
            windowSamples = 0;
            windowHasMissingAudio = false;
        }
    }
}
