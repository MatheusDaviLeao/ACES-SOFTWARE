package br.usp.aces.config;

import java.time.Duration;

import org.springframework.boot.context.properties.ConfigurationProperties;

/** Configuração do adaptador que recebe o protocolo UDP do firmware ACES2. */
@ConfigurationProperties(prefix = "aces.udp-ingestion")
public class UdpIngestionProperties {
    private boolean enabled;
    private int port = 5000;
    private String sourceAddress;
    private Channel channel = Channel.LEFT;
    private Duration sessionIdleTimeout = Duration.ofMinutes(10);
    private Duration maxSessionDuration = Duration.ofDays(1);

    public enum Channel { LEFT, RIGHT }

    public boolean isEnabled() { return enabled; }
    public void setEnabled(boolean enabled) { this.enabled = enabled; }
    public int getPort() { return port; }
    public void setPort(int port) { this.port = port; }
    public String getSourceAddress() { return sourceAddress; }
    public void setSourceAddress(String sourceAddress) { this.sourceAddress = sourceAddress; }
    public Channel getChannel() { return channel; }
    public void setChannel(Channel channel) { this.channel = channel; }
    public Duration getSessionIdleTimeout() { return sessionIdleTimeout; }
    public void setSessionIdleTimeout(Duration sessionIdleTimeout) { this.sessionIdleTimeout = sessionIdleTimeout; }
    public Duration getMaxSessionDuration() { return maxSessionDuration; }
    public void setMaxSessionDuration(Duration maxSessionDuration) { this.maxSessionDuration = maxSessionDuration; }
}
