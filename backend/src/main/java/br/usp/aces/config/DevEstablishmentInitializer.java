package br.usp.aces.config;

import br.usp.aces.model.Establishment;
import br.usp.aces.repository.EstablishmentRepository;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.core.annotation.Order;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Component;

/** Locais de demonstração somente para tornar o fluxo de produto explorável em desenvolvimento. */
@Component
@Profile("dev")
@Order(1)
public class DevEstablishmentInitializer implements ApplicationRunner {
    private final EstablishmentRepository establishmentRepository;

    public DevEstablishmentInitializer(EstablishmentRepository establishmentRepository) {
        this.establishmentRepository = establishmentRepository;
    }

    @Override
    public void run(ApplicationArguments args) {
        createIfMissing("Padaria Pão da Vila", "Padaria de bairro com balcão e mesas para consumo no local.",
                "Rua das Acácias, 81", "Alimentação");
        createIfMissing("Biblioteca Municipal", "Espaço público de leitura, estudo e atividades culturais.",
                "Rua das Palmeiras, 45", "Cultura");
        createIfMissing("Teatro Municipal", "Teatro com programação cultural e apresentações abertas à comunidade.",
                "Avenida das Artes, 210", "Cultura");
        createIfMissing("Praça Central", "Praça pública com área de convivência e eventos comunitários.",
                "Praça Central, s/n", "Espaço público");
        createIfMissing("Prefeitura Municipal", "Prédio de atendimento ao público e serviços administrativos.",
                "Avenida Principal, 1000", "Serviço público");
        createIfMissing("Sala de Aula de Demonstração", "Ambiente de aula usado exclusivamente para demonstrações do ACES.",
                "Campus de Demonstração, bloco A", "Educação");
    }

    private void createIfMissing(String name, String description, String address, String category) {
        establishmentRepository.findFirstByName(name)
                .orElseGet(() -> establishmentRepository.save(new Establishment(name, description, address, category)));
    }
}
