package br.usp.aces.config;

import java.time.LocalDate;
import java.util.List;

import br.usp.aces.model.AppUser;
import br.usp.aces.model.Establishment;
import br.usp.aces.model.PerceptualAssessment;
import br.usp.aces.model.PlaceReview;
import br.usp.aces.model.UserRole;
import br.usp.aces.model.UserStatus;
import br.usp.aces.repository.AppUserRepository;
import br.usp.aces.repository.EstablishmentRepository;
import br.usp.aces.repository.PerceptualAssessmentRepository;
import br.usp.aces.repository.PlaceReviewRepository;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.context.annotation.Profile;
import org.springframework.core.annotation.Order;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

/** Quinze participantes fictícios para a demonstração do catálogo e questionários. */
@Component
@Profile("dev")
@Order(3)
public class DevDemoAudienceInitializer implements ApplicationRunner {
    private static final String PASSWORD = "aces-demo-user-only";
    private static final List<String> PLACES = List.of("Padaria Pão da Vila", "Biblioteca Municipal", "Teatro Municipal",
            "Praça Central", "Prefeitura Municipal", "Sala de Aula de Demonstração");
    private static final List<Person> PEOPLE = List.of(
            p("luana.alves", "Luana Alves"), p("rafael.nogueira", "Rafael Nogueira"), p("camila.rocha", "Camila Rocha"),
            p("joao.lima", "João Pedro Lima"), p("beatriz.martins", "Beatriz Martins"), p("gabriel.costa", "Gabriel Costa"),
            p("marina.freitas", "Marina Freitas"), p("thiago.ribeiro", "Thiago Ribeiro"), p("isabela.santos", "Isabela Santos"),
            p("felipe.azevedo", "Felipe Azevedo"), p("julia.mendes", "Júlia Mendes"), p("caio.barros", "Caio Barros"),
            p("renata.oliveira", "Renata Oliveira"), p("vinicius.moraes", "Vinícius Moraes"), p("larissa.teixeira", "Larissa Teixeira"));
    private static final int[][] RATINGS = {{5,4,3},{4,2,5},{3,4,4},{5,3,2},{2,4,5},{4,5,3},{3,2,4},{5,4,5},{1,3,4},{4,5,2},{5,3,4},{2,4,3},{4,5,4},{3,1,5},{5,4,2}};

    private final EstablishmentRepository establishments;
    private final AppUserRepository users;
    private final PlaceReviewRepository reviews;
    private final PerceptualAssessmentRepository perceptions;
    private final PasswordEncoder encoder;

    DevDemoAudienceInitializer(EstablishmentRepository establishments, AppUserRepository users, PlaceReviewRepository reviews,
            PerceptualAssessmentRepository perceptions, PasswordEncoder encoder) {
        this.establishments = establishments; this.users = users; this.reviews = reviews; this.perceptions = perceptions; this.encoder = encoder;
    }

    @Override @Transactional
    public void run(ApplicationArguments args) {
        for (int personIndex = 0; personIndex < PEOPLE.size(); personIndex++) {
            Person person = PEOPLE.get(personIndex);
            AppUser user = users.findByEmail(person.email()).orElseGet(() -> users.save(new AppUser(person.email(), person.name(),
                    encoder.encode(PASSWORD), UserRole.USER, UserStatus.ACTIVE)));
            for (int reviewIndex = 0; reviewIndex < 3; reviewIndex++) seed(user, personIndex, reviewIndex);
        }
    }

    private void seed(AppUser user, int personIndex, int reviewIndex) {
        String placeName = PLACES.get((personIndex + reviewIndex * 2) % PLACES.size());
        Establishment place = establishments.findFirstByName(placeName).orElseThrow();
        int rating = RATINGS[personIndex][reviewIndex];
        PlaceReview review = reviews.findByEstablishmentIdAndAuthorId(place.getId(), user.getId())
                .orElseGet(() -> reviews.save(new PlaceReview(place, user, rating, comment(placeName, rating, personIndex))));
        if (perceptions.findByReviewId(review.getId()).isEmpty()) {
            int base = rating >= 4 ? 5 : rating == 3 ? 3 : rating == 2 ? 2 : 1;
            perceptions.save(new PerceptualAssessment(review, base, vary(base, personIndex), vary(base, personIndex + 1),
                    vary(base, personIndex + 2), LocalDate.now().minusDays(2L + personIndex * 3L + reviewIndex), true));
        }
    }

    private static String comment(String place, int rating, int index) {
        String[] good = {"Fui em um horário tranquilo e consegui permanecer bem. Voltaria.", "O ambiente estava organizado e os sons não me atrapalharam.", "Consegui conversar e aproveitar o local com conforto."};
        String[] neutral = {"A experiência foi normal, mas o movimento aumentou em alguns momentos.", "No geral foi bom, embora eu prefira horários menos cheios.", "Tive uma visita razoável; alguns sons chamaram atenção."};
        String[] difficult = {"O volume e os ruídos repetitivos me cansaram um pouco.", "Para mim o ambiente ficou intenso e preferi encurtar a visita.", "Houve sons inesperados que tornaram a permanência mais difícil."};
        String detail = rating >= 4 ? good[index % good.length] : rating == 3 ? neutral[index % neutral.length] : difficult[index % difficult.length];
        return place + ": " + detail;
    }

    private static int vary(int base, int index) { return Math.max(1, Math.min(5, base + index % 3 - 1)); }
    private static Person p(String email, String name) { return new Person(email + ".demo@aces.local", name); }
    private record Person(String email, String name) { }
}
