package br.usp.aces;

import br.usp.aces.config.UdpIngestionProperties;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.scheduling.annotation.EnableScheduling;

@SpringBootApplication
@EnableConfigurationProperties(UdpIngestionProperties.class)
@EnableScheduling
public class AcesBackendApplication {

	public static void main(String[] args) {
		SpringApplication.run(AcesBackendApplication.class, args);
	}

}
