package br.usp.aces.repository;

import static org.assertj.core.api.Assertions.assertThat;

import br.usp.aces.model.Establishment;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.test.context.ActiveProfiles;

@DataJpaTest
@ActiveProfiles("test")
class EstablishmentRepositoryTest {
    @Autowired
    private EstablishmentRepository establishmentRepository;

    @Test
    void savesAndFindsAnEstablishment() {
        Establishment saved = establishmentRepository.save(new Establishment("Café ACES"));
        Establishment found = establishmentRepository.findById(saved.getId()).orElseThrow();
        assertThat(found.getName()).isEqualTo("Café ACES");
    }
}
