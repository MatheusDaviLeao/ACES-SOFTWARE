package br.usp.aces.config;

import br.usp.aces.model.Establishment;
import br.usp.aces.repository.EstablishmentRepository;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Component;

/** Locais de demonstração somente para tornar o fluxo de produto explorável em desenvolvimento. */
@Component
@Profile("dev")
public class DevEstablishmentInitializer implements ApplicationRunner {
    private final EstablishmentRepository establishmentRepository;

    public DevEstablishmentInitializer(EstablishmentRepository establishmentRepository) {
        this.establishmentRepository = establishmentRepository;
    }

    @Override
    public void run(ApplicationArguments args) {
        createIfMissing("Café da Praça", "Cafeteria com mesas internas e externas.", "Praça Central, 120", "Cafeteria");
        createIfMissing("Biblioteca Comunitária", "Espaço de leitura e estudo aberto à comunidade.", "Rua das Palmeiras, 45", "Cultura");
        createIfMissing("Mercado do Bairro", "Mercado de conveniência com atendimento diário.", "Avenida Norte, 350", "Comércio");
    }

    private void createIfMissing(String name, String description, String address, String category) {
        establishmentRepository.findFirstByName(name)
                .orElseGet(() -> establishmentRepository.save(new Establishment(name, description, address, category)));
    }
}
