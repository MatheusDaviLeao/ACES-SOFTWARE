package br.usp.aces.config;

import java.util.List;

import br.usp.aces.model.AppUser;
import br.usp.aces.model.Establishment;
import br.usp.aces.model.PlaceReview;
import br.usp.aces.model.UserRole;
import br.usp.aces.model.UserStatus;
import br.usp.aces.repository.AppUserRepository;
import br.usp.aces.repository.EstablishmentRepository;
import br.usp.aces.repository.PlaceReviewRepository;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.context.annotation.Profile;
import org.springframework.core.annotation.Order;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

/** Dados fictícios e idempotentes para explorar o catálogo público localmente. */
@Component
@Profile("dev")
@Order(2)
public class DevCommunityInitializer implements ApplicationRunner {

    private static final String DEMO_PASSWORD = "aces-demo-user-only";

    private final EstablishmentRepository establishmentRepository;
    private final AppUserRepository userRepository;
    private final PlaceReviewRepository reviewRepository;
    private final PasswordEncoder passwordEncoder;

    public DevCommunityInitializer(EstablishmentRepository establishmentRepository, AppUserRepository userRepository,
            PlaceReviewRepository reviewRepository, PasswordEncoder passwordEncoder) {
        this.establishmentRepository = establishmentRepository;
        this.userRepository = userRepository;
        this.reviewRepository = reviewRepository;
        this.passwordEncoder = passwordEncoder;
    }

    @Override
    public void run(ApplicationArguments args) {
        List<AppUser> users = List.of(
                getOrCreateUser("ana.demo@aces.local", "Ana (demonstração)"),
                getOrCreateUser("bruno.demo@aces.local", "Bruno (demonstração)"),
                getOrCreateUser("clara.demo@aces.local", "Clara (demonstração)"),
                getOrCreateUser("diego.demo@aces.local", "Diego (demonstração)"));

        seedReviews("Padaria Pão da Vila", users, new int[] {5, 4, 4});
        seedReviews("Biblioteca Municipal", users, new int[] {5, 5, 4});
        seedReviews("Teatro Municipal", users, new int[] {4, 5, 3});
        seedReviews("Praça Central", users, new int[] {4, 3, 4});
        seedReviews("Prefeitura Municipal", users, new int[] {3, 4, 3});
        seedReviews("Sala de Aula de Demonstração", users, new int[] {5, 4, 5});
    }

    private AppUser getOrCreateUser(String email, String displayName) {
        return userRepository.findByEmail(email).orElseGet(() -> userRepository.save(new AppUser(
                email, displayName, passwordEncoder.encode(DEMO_PASSWORD), UserRole.USER, UserStatus.ACTIVE)));
    }

    private void seedReviews(String establishmentName, List<AppUser> users, int[] ratings) {
        Establishment establishment = establishmentRepository.findFirstByName(establishmentName)
                .orElseThrow(() -> new IllegalStateException("Local de demonstração ausente: " + establishmentName));
        for (int index = 0; index < ratings.length; index++) {
            AppUser user = users.get(index);
            if (reviewRepository.findByEstablishmentIdAndAuthorId(establishment.getId(), user.getId()).isEmpty()) {
                reviewRepository.save(new PlaceReview(establishment, user, ratings[index], commentFor(ratings[index])));
            }
        }
    }

    private String commentFor(int rating) {
        return switch (rating) {
            case 5 -> "Avaliação fictícia para demonstrar o catálogo local.";
            case 4 -> "Dados de demonstração: experiência geral positiva.";
            default -> "Dados de demonstração: há pontos a melhorar.";
        };
    }
}
