package br.usp.aces.config;

import java.nio.file.Path;

import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties(prefix = "aces.yamnet")
public class YamnetProperties {
    private boolean enabled;
    private Path modelPath = Path.of("models/yamnet.onnx");
    private Path classMapPath = Path.of("models/yamnet_class_map.csv");
    private String ffmpegBinary = "ffmpeg";
    private double threshold = 0.15;
    private int maxVideoSeconds = 180;
    private int workerThreads = 1;

    public boolean isEnabled() { return enabled; }
    public void setEnabled(boolean enabled) { this.enabled = enabled; }
    public Path getModelPath() { return modelPath; }
    public void setModelPath(Path modelPath) { this.modelPath = modelPath; }
    public Path getClassMapPath() { return classMapPath; }
    public void setClassMapPath(Path classMapPath) { this.classMapPath = classMapPath; }
    public String getFfmpegBinary() { return ffmpegBinary; }
    public void setFfmpegBinary(String ffmpegBinary) { this.ffmpegBinary = ffmpegBinary; }
    public double getThreshold() { return threshold; }
    public void setThreshold(double threshold) { this.threshold = threshold; }
    public int getMaxVideoSeconds() { return maxVideoSeconds; }
    public void setMaxVideoSeconds(int maxVideoSeconds) { this.maxVideoSeconds = maxVideoSeconds; }
    public int getWorkerThreads() { return workerThreads; }
    public void setWorkerThreads(int workerThreads) { this.workerThreads = workerThreads; }
}
