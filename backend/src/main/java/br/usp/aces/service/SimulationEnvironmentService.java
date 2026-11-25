package br.usp.aces.service;

import br.usp.aces.model.Establishment;
import br.usp.aces.repository.EstablishmentRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Mantém o armazenamento técnico de vídeos separado de qualquer local real. */
@Service
public class SimulationEnvironmentService {
    private static final String NAME = "[interno] Simulação de vídeo ACES";
    private final EstablishmentRepository establishmentRepository;

    public SimulationEnvironmentService(EstablishmentRepository establishmentRepository) {
        this.establishmentRepository = establishmentRepository;
    }

    @Transactional
    public Establishment environment() {
        return establishmentRepository.findFirstBySimulationEnvironmentTrue()
                .orElseGet(() -> establishmentRepository.save(Establishment.simulationEnvironment(NAME)));
    }
}
