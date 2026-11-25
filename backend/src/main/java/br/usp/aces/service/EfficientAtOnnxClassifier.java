package br.usp.aces.service;

import java.nio.FloatBuffer;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Map;

import ai.onnxruntime.OnnxTensor;
import ai.onnxruntime.OrtEnvironment;
import ai.onnxruntime.OrtException;
import ai.onnxruntime.OrtSession;
import jakarta.annotation.PreDestroy;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

/** MN04 exportado para ONNX: áudio mono a 32 kHz, janelas de três segundos. */
@Component
public class EfficientAtOnnxClassifier {
    public static final int WINDOW_SAMPLES = 96_000;
    public static final String MODEL_VERSION = "efficientat-mn04-as-3s-db3ae00d";
    private static final Logger logger = LoggerFactory.getLogger(EfficientAtOnnxClassifier.class);
    private final OrtEnvironment environment = OrtEnvironment.getEnvironment();
    private OrtSession session;
    private String inputName;

    public EfficientAtOnnxClassifier(@Value("${aces.efficientat.enabled:false}") boolean enabled,
            @Value("${aces.efficientat.model-path:models/efficientat-mn04-3s.onnx}") String modelPath) {
        if (!enabled) return;
        if (!Files.isRegularFile(Path.of(modelPath))) {
            logger.warn("EfficientAT indisponível: modelo não encontrado em {}", modelPath);
            return;
        }
        try (OrtSession.SessionOptions options = new OrtSession.SessionOptions()) {
            options.setIntraOpNumThreads(1);
            session = environment.createSession(modelPath, options);
            if (session.getInputNames().size() != 1 || session.getOutputNames().size() != 1) {
                throw new IllegalStateException("Entradas ou saídas EfficientAT inesperadas");
            }
            inputName = session.getInputNames().iterator().next();
            logger.info("EfficientAT MN04 carregado: entrada={}, saídas={}", inputName, session.getOutputNames());
        } catch (OrtException | RuntimeException ex) {
            close();
            logger.error("Não foi possível carregar EfficientAT MN04", ex);
        }
    }

    public synchronized boolean isAvailable() { return session != null; }

    public synchronized float[] classify(float[] waveform) {
        if (session == null) throw new IllegalStateException("EfficientAT indisponível");
        if (waveform.length != WINDOW_SAMPLES) throw new IllegalArgumentException("Janela EfficientAT deve ter 96000 amostras");
        try (OnnxTensor input = OnnxTensor.createTensor(environment, FloatBuffer.wrap(waveform), new long[] {1, WINDOW_SAMPLES});
             OrtSession.Result result = session.run(Map.of(inputName, input))) {
            Object output = result.get(0).getValue();
            if (!(output instanceof float[][] scores) || scores.length != 1 || scores[0].length != 527)
                throw new IllegalStateException("Saída EfficientAT inválida: esperada [1, 527]");
            return scores[0];
        } catch (OrtException ex) {
            throw new IllegalStateException("Falha na inferência EfficientAT", ex);
        }
    }

    @PreDestroy
    public synchronized void close() {
        if (session != null) try { session.close(); } catch (OrtException ignored) { } finally { session = null; }
    }
}
