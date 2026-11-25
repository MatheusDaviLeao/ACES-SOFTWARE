package br.usp.aces;

import br.usp.aces.config.UdpIngestionProperties;
import br.usp.aces.config.YamnetProperties;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.scheduling.annotation.EnableScheduling;

@SpringBootApplication
@EnableConfigurationProperties({UdpIngestionProperties.class, YamnetProperties.class})
@EnableScheduling
public class AcesBackendApplication {

	public static void main(String[] args) {
		SpringApplication.run(AcesBackendApplication.class, args);
	}

}
