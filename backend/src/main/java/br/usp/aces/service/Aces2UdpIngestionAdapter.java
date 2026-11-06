package br.usp.aces.service;

import java.io.IOException;
import java.net.DatagramPacket;
import java.net.DatagramSocket;
import java.net.InetSocketAddress;
import java.net.SocketException;
import java.net.SocketTimeoutException;
import java.time.Instant;

import br.usp.aces.config.UdpIngestionProperties;
import br.usp.aces.model.MeasurementQuality;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.context.SmartLifecycle;
import org.springframework.stereotype.Component;

/**
 * Ponte entre o UDP de áudio validado no ACES2 e a pipeline PCM do backend.
 * O ESP32 continua enviando datagramas de 256 frames estéreo; esta classe
 * seleciona um canal e agrupa 4.800 amostras mono (100 ms em 48 kHz).
 */
@Component
public class Aces2UdpIngestionAdapter implements SmartLifecycle {
    private static final Logger logger = LoggerFactory.getLogger(Aces2UdpIngestionAdapter.class);
    private static final int SAMPLE_RATE_HZ = 48_000;
    private static final int WINDOW_SAMPLES = 4_800;
    private static final int MAX_DATAGRAM_BYTES = 65_535;
    private static final int FRAMES_PER_ACES2_DATAGRAM = 256;
    private static final long MAX_CONSECUTIVE_MISSING_DATAGRAMS = 16;

    private final UdpIngestionProperties properties;
    private final MeasurementIngestionService ingestionService;
    private final Aces2UdpPacketDecoder decoder = new Aces2UdpPacketDecoder();
    private final byte[] windowPcm = new byte[WINDOW_SAMPLES * Short.BYTES];

    private volatile boolean running;
    private volatile DatagramSocket socket;
    private Thread receiverThread;

    private Long activeSessionId;
    private Instant sessionStartedAt;
    private Instant lastPacketAt;
    private Long lastPacketSequence;
    private long processedSamples;
    private long nextWindowSequence = 1;
    private int windowSamples;
    private boolean windowHasMissingAudio;

    public Aces2UdpIngestionAdapter(UdpIngestionProperties properties, MeasurementIngestionService ingestionService) {
        this.properties = properties;
        this.ingestionService = ingestionService;
    }

    @Override
    public synchronized void start() {
        if (running || !properties.isEnabled()) return;
        if (properties.getDeviceId() == null) {
            logger.error("ACES2 UDP não iniciado: configure ACES_UDP_DEVICE_ID junto de ACES_UDP_INGESTION_ENABLED=true.");
            return;
        }
        if (properties.getPort() < 1 || properties.getPort() > 65_535) {
            logger.error("ACES2 UDP não iniciado: porta UDP inválida {}.", properties.getPort());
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
            logger.info("Adaptador UDP ACES2 escutando na porta {} para o dispositivo {} (canal {}).",
                    properties.getPort(), properties.getDeviceId(), properties.getChannel());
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
                    completeIdleSession();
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
            completeActiveSession();
            socket = null;
            running = false;
        }
    }

    private void handleDatagram(DatagramPacket datagram, Instant receivedAt) {
        if (!isAllowedSource(datagram)) return;
        Aces2UdpPacket packet = decoder.decode(datagram);
        ensureActiveSession(receivedAt);
        if (!acceptPacketSequence(packet.sequence(), receivedAt)) return;
        appendSamples(decoder.selectMonoChannel(packet, properties.getChannel()), false);
        lastPacketSequence = packet.sequence();
        lastPacketAt = receivedAt;
    }

    private boolean isAllowedSource(DatagramPacket datagram) {
        String configuredAddress = properties.getSourceAddress();
        if (configuredAddress == null || configuredAddress.isBlank()) return true;
        boolean allowed = configuredAddress.trim().equals(datagram.getAddress().getHostAddress());
        if (!allowed) logger.warn("Datagrama UDP ACES2 ignorado: origem {} não corresponde ao dispositivo configurado.",
                datagram.getAddress().getHostAddress());
        return allowed;
    }

    private void ensureActiveSession(Instant receivedAt) {
        if (activeSessionId != null) return;
        sessionStartedAt = receivedAt;
        int recoveredSessions = ingestionService.completeActiveSessionsForDevice(properties.getDeviceId(), sessionStartedAt);
        if (recoveredSessions > 0) {
            logger.warn("{} sessão(ões) UDP ativa(s) sem receptor foram encerradas para o dispositivo {}.",
                    recoveredSessions, properties.getDeviceId());
        }
        activeSessionId = ingestionService.createSession(properties.getDeviceId(), sessionStartedAt).sessionId();
        lastPacketSequence = null;
        lastPacketAt = receivedAt;
        processedSamples = 0;
        nextWindowSequence = 1;
        windowSamples = 0;
        windowHasMissingAudio = false;
        logger.info("Sessão {} aberta automaticamente para o fluxo UDP ACES2 do dispositivo {}.", activeSessionId,
                properties.getDeviceId());
    }

    private boolean acceptPacketSequence(long receivedSequence, Instant receivedAt) {
        if (lastPacketSequence == null) return true;
        long expectedSequence = (lastPacketSequence + 1) & 0xffff_ffffL;
        if (receivedSequence == expectedSequence) return true;

        if (receivedSequence == 0 && expectedSequence != 0 && lastPacketSequence > 1_024) {
            logger.info("Sequência UDP ACES2 reiniciada; abrindo nova sessão para o dispositivo {}.", properties.getDeviceId());
            completeActiveSession();
            ensureActiveSession(receivedAt);
            return true;
        }
        if (Integer.compareUnsigned((int) receivedSequence, (int) expectedSequence) < 0) {
            logger.warn("Datagrama UDP ACES2 duplicado ou fora de ordem descartado: esperado={}, recebido={}.",
                    expectedSequence, receivedSequence);
            return false;
        }

        long missingDatagrams = receivedSequence - expectedSequence;
        if (missingDatagrams > MAX_CONSECUTIVE_MISSING_DATAGRAMS) {
            logger.warn("Lacuna UDP ACES2 de {} datagramas; iniciando nova sessão para não fabricar lacuna longa.",
                    missingDatagrams);
            completeActiveSession();
            ensureActiveSession(receivedAt);
            return true;
        }
        logger.warn("Lacuna de {} datagrama(s) UDP ACES2; inserindo silêncio e marcando a janela como MISSING.",
                missingDatagrams);
        for (long packet = 0; packet < missingDatagrams; packet++) appendSilence(FRAMES_PER_ACES2_DATAGRAM);
        return true;
    }

    private void appendSilence(int samples) {
        appendSamples(new byte[samples * Short.BYTES], true);
    }

    private void appendSamples(byte[] pcm, boolean missingAudio) {
        int inputOffset = 0;
        int inputSamples = pcm.length / Short.BYTES;
        while (inputSamples > 0) {
            int copiedSamples = Math.min(inputSamples, WINDOW_SAMPLES - windowSamples);
            System.arraycopy(pcm, inputOffset, windowPcm, windowSamples * Short.BYTES, copiedSamples * Short.BYTES);
            windowSamples += copiedSamples;
            inputOffset += copiedSamples * Short.BYTES;
            inputSamples -= copiedSamples;
            if (missingAudio) windowHasMissingAudio = true;
            if (windowSamples == WINDOW_SAMPLES) persistWindow();
        }
    }

    private void persistWindow() {
        Instant capturedAt = sessionStartedAt.plusNanos(processedSamples * 1_000_000_000L / SAMPLE_RATE_HZ);
        MeasurementQuality quality = windowHasMissingAudio ? MeasurementQuality.MISSING : MeasurementQuality.VALID;
        ingestionService.ingestPcmWindow(activeSessionId, nextWindowSequence++, capturedAt, windowPcm.clone(), quality, false, false);
        processedSamples += WINDOW_SAMPLES;
        windowSamples = 0;
        windowHasMissingAudio = false;
    }

    private void completeIdleSession() {
        if (activeSessionId == null || lastPacketAt == null) return;
        if (Instant.now().isAfter(lastPacketAt.plus(properties.getSessionIdleTimeout()))) {
            logger.info("Fluxo UDP ACES2 inativo; encerrando a sessão {}.", activeSessionId);
            completeActiveSession();
        }
    }

    private void completeActiveSession() {
        if (activeSessionId == null) return;
        Long sessionId = activeSessionId;
        activeSessionId = null;
        try {
            ingestionService.completeSession(sessionId, Instant.now());
        } catch (RuntimeException exception) {
            logger.warn("Não foi possível encerrar a sessão UDP ACES2 {}.", sessionId, exception);
        } finally {
            sessionStartedAt = null;
            lastPacketAt = null;
            lastPacketSequence = null;
            processedSamples = 0;
            nextWindowSequence = 1;
            windowSamples = 0;
            windowHasMissingAudio = false;
        }
    }
}
