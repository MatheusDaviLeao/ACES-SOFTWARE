package br.usp.aces.config;

import java.util.Locale;

import br.usp.aces.model.AppUser;
import br.usp.aces.model.UserRole;
import br.usp.aces.model.UserStatus;
import br.usp.aces.repository.AppUserRepository;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.context.annotation.Profile;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

@Component
@Profile("dev")
public class DevAdminInitializer implements ApplicationRunner {
    private final AppUserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final SecurityProperties properties;

    public DevAdminInitializer(AppUserRepository userRepository, PasswordEncoder passwordEncoder, SecurityProperties properties) {
        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
        this.properties = properties;
    }

    @Override
    public void run(ApplicationArguments args) {
        String email = properties.devAdminEmail().trim().toLowerCase(Locale.ROOT);
        userRepository.findByEmail(email).orElseGet(() -> userRepository.save(new AppUser(email, "Administrador local",
                passwordEncoder.encode(properties.devAdminPassword()), UserRole.ADMIN, UserStatus.ACTIVE)));
    }
}
