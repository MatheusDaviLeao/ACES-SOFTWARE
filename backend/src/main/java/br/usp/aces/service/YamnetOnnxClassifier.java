package br.usp.aces.service;

import java.io.IOException;
import java.nio.FloatBuffer;
import java.nio.file.Files;
import java.util.List;
import java.util.Map;

import br.usp.aces.config.YamnetProperties;
import ai.onnxruntime.OnnxTensor;
import ai.onnxruntime.OrtEnvironment;
import ai.onnxruntime.OrtException;
import ai.onnxruntime.OrtSession;
import jakarta.annotation.PreDestroy;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

/** Adaptador opcional do YAMNet. O modelo recebe somente waveform mono float32 a 16 kHz. */
@Component
public class YamnetOnnxClassifier {
    private static final Logger logger = LoggerFactory.getLogger(YamnetOnnxClassifier.class);
    private final YamnetProperties properties;
    private OrtEnvironment environment;
    private OrtSession session;
    private String inputName;
    private volatile String status = "CLASSIFIER_UNAVAILABLE";

    public YamnetOnnxClassifier(YamnetProperties properties) {
        this.properties = properties;
        initialize();
    }

    private synchronized void initialize() {
        if (!properties.isEnabled()) return;
        if (!Files.isRegularFile(properties.getModelPath())) {
            logger.warn("YAMNet desabilitado: modelo não encontrado em {}.", properties.getModelPath());
            return;
        }
        try {
            environment = OrtEnvironment.getEnvironment();
            OrtSession.SessionOptions options = new OrtSession.SessionOptions();
            options.setIntraOpNumThreads(Math.max(1, properties.getWorkerThreads()));
            session = environment.createSession(properties.getModelPath().toString(), options);
            inputName = session.getInputNames().iterator().next();
            if (session.getInputNames().size() != 1 || session.getOutputNames().isEmpty()) {
                throw new IllegalStateException("Grafo YAMNet inesperado: entradas=" + session.getInputNames() + ", saídas=" + session.getOutputNames());
            }
            status = "AVAILABLE";
            logger.info("YAMNet ONNX carregado: entrada={}, saídas={}", inputName, session.getOutputNames());
        } catch (OrtException | RuntimeException exception) {
            closeSession();
            logger.error("YAMNet indisponível; os dashboards acústicos existentes continuarão ativos.", exception);
        }
    }

    public boolean isAvailable() { return "AVAILABLE".equals(status); }
    public String status() { return status; }

    public synchronized float[][] classify(float[] waveform) {
        if (!isAvailable()) throw new IllegalStateException("CLASSIFIER_UNAVAILABLE");
        try (OnnxTensor input = OnnxTensor.createTensor(environment, FloatBuffer.wrap(waveform), new long[] { waveform.length });
                OrtSession.Result result = session.run(Map.of(inputName, input))) {
            Object scores = result.get(0).getValue();
            if (!(scores instanceof float[][] matrix) || matrix.length == 0 || matrix[0].length != 521) {
                throw new IllegalStateException("Saída YAMNet inválida; esperada matriz [quadros,521].");
            }
            return matrix;
        } catch (OrtException exception) {
            throw new IllegalStateException("Falha na inferência YAMNet.", exception);
        }
    }

    @PreDestroy
    synchronized void closeSession() {
        status = "CLASSIFIER_UNAVAILABLE";
        if (session != null) try { session.close(); } catch (OrtException ignored) { } finally { session = null; }
    }
}
