package br.usp.aces.service;

import java.security.SecureRandom;

import br.usp.aces.repository.DeviceRepository;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

@Service
public class DeviceCodeService {
    private static final int MAX_GENERATION_ATTEMPTS = 100;
    private final SecureRandom random = new SecureRandom();
    private final DeviceRepository deviceRepository;

    public DeviceCodeService(DeviceRepository deviceRepository) {
        this.deviceRepository = deviceRepository;
    }

    public String generateAvailableCode() {
        for (int attempt = 0; attempt < MAX_GENERATION_ATTEMPTS; attempt++) {
            long value = Integer.toUnsignedLong(random.nextInt());
            if (value == 0) continue;
            String code = String.format("%08X", value);
            if (!deviceRepository.existsByDeviceCode(code)) return code;
        }
        throw new ResponseStatusException(HttpStatus.CONFLICT,
                "Não foi possível gerar um código livre para o dispositivo. Tente novamente.");
    }
}
