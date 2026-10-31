package br.usp.aces.controller;

import static org.springframework.security.test.web.servlet.setup.SecurityMockMvcConfigurers.springSecurity;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import br.usp.aces.dto.AuthResponse;
import br.usp.aces.model.AppUser;
import br.usp.aces.model.Establishment;
import br.usp.aces.model.UserRole;
import br.usp.aces.model.UserStatus;
import br.usp.aces.repository.AppUserRepository;
import br.usp.aces.repository.EstablishmentRepository;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.context.WebApplicationContext;

@SpringBootTest
@ActiveProfiles("test")
class EstablishmentControllerSecurityTest {
    @Autowired private WebApplicationContext context;
    @Autowired private ObjectMapper objectMapper;
    @Autowired private EstablishmentRepository establishmentRepository;
    @Autowired private AppUserRepository userRepository;
    @Autowired private PasswordEncoder passwordEncoder;

    private MockMvc mockMvc;
    private Establishment establishment;

    @BeforeEach
    void setUp() {
        mockMvc = MockMvcBuilders.webAppContextSetup(context).apply(springSecurity()).build();
        establishment = establishmentRepository.save(new Establishment("Local de teste " + System.nanoTime(),
                "Descrição", "Rua de teste, 1", "Teste"));
    }

    @Test
    void exposesOnlyPublishedReviewsAndRestrictsWritingAndModeration() throws Exception {
        mockMvc.perform(get("/api/establishments/" + establishment.getId()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.reviewCount").value(0));
        mockMvc.perform(put("/api/establishments/" + establishment.getId() + "/review")
                        .contentType(MediaType.APPLICATION_JSON).content("{\"rating\":5}"))
                .andExpect(status().isUnauthorized());

        String userToken = registerAndReadToken("reviewer-" + System.nanoTime() + "@aces.local", "Avaliador");
        String reviewContent = mockMvc.perform(put("/api/establishments/" + establishment.getId() + "/review")
                        .header("Authorization", "Bearer " + userToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"rating\":5,\"comment\":\"Ambiente tranquilo\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("PUBLISHED"))
                .andReturn().getResponse().getContentAsString();
        long reviewId = objectMapper.readTree(reviewContent).get("id").asLong();

        mockMvc.perform(get("/api/establishments/" + establishment.getId()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.reviewCount").value(1))
                .andExpect(jsonPath("$.averageRating").value(5.0));
        mockMvc.perform(get("/api/moderation/reviews").header("Authorization", "Bearer " + userToken))
                .andExpect(status().isForbidden());

        String analystEmail = "review-analyst-" + System.nanoTime() + "@aces.local";
        userRepository.save(new AppUser(analystEmail, "Analista", passwordEncoder.encode("senha-segura-123"),
                UserRole.ANALYST, UserStatus.ACTIVE));
        String analystToken = loginAndReadToken(analystEmail, "senha-segura-123");
        mockMvc.perform(get("/api/moderation/reviews").header("Authorization", "Bearer " + analystToken))
                .andExpect(status().isForbidden());

        String moderatorEmail = "review-moderator-" + System.nanoTime() + "@aces.local";
        userRepository.save(new AppUser(moderatorEmail, "Moderador", passwordEncoder.encode("senha-segura-123"),
                UserRole.MODERATOR, UserStatus.ACTIVE));
        String moderatorToken = loginAndReadToken(moderatorEmail, "senha-segura-123");
        mockMvc.perform(patch("/api/moderation/reviews/" + reviewId)
                        .header("Authorization", "Bearer " + moderatorToken)
                        .contentType(MediaType.APPLICATION_JSON).content("{\"status\":\"HIDDEN\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("HIDDEN"));
        mockMvc.perform(get("/api/establishments/" + establishment.getId()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.reviewCount").value(0));
    }

    @Test
    void storesPerceptualResponsesSeparatelyAndExposesOnlySafeAggregates() throws Exception {
        String firstToken = registerAndReadToken("perception-0-" + System.nanoTime() + "@aces.local", "Pessoa 0");
        String assessment = "{\"rating\":4,\"perception\":{\"intensityComfortRating\":4,"
                + "\"soundPredictabilityRating\":3,\"repetitiveSoundComfortRating\":4,"
                + "\"conversationEaseRating\":5,\"visitDate\":\"2026-10-20\",\"researchConsent\":true}}";
        mockMvc.perform(put("/api/establishments/" + establishment.getId() + "/review")
                        .header("Authorization", "Bearer " + firstToken).contentType(MediaType.APPLICATION_JSON).content(assessment))
                .andExpect(status().isOk());
        mockMvc.perform(get("/api/establishments/" + establishment.getId() + "/my-review")
                        .header("Authorization", "Bearer " + firstToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.perception.intensityComfortRating").value(4))
                .andExpect(jsonPath("$.perception.researchConsent").value(true));
        mockMvc.perform(get("/api/establishments/" + establishment.getId()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.perceptualSummary.available").value(false));

        for (int index = 1; index < 5; index++) {
            String token = registerAndReadToken("perception-" + index + "-" + System.nanoTime() + "@aces.local", "Pessoa " + index);
            mockMvc.perform(put("/api/establishments/" + establishment.getId() + "/review")
                            .header("Authorization", "Bearer " + token).contentType(MediaType.APPLICATION_JSON).content(assessment))
                    .andExpect(status().isOk());
        }
        mockMvc.perform(get("/api/establishments/" + establishment.getId()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.perceptualSummary.available").value(true))
                .andExpect(jsonPath("$.perceptualSummary.responseCount").value(5))
                .andExpect(jsonPath("$.perceptualSummary.conversationEase.averageRating").value(5.0));
        mockMvc.perform(get("/api/internal/establishments/" + establishment.getId() + "/perceptual-analysis")
                        .header("Authorization", "Bearer " + firstToken))
                .andExpect(status().isForbidden());

        String analystEmail = "perception-analyst-" + System.nanoTime() + "@aces.local";
        userRepository.save(new AppUser(analystEmail, "Analista", passwordEncoder.encode("senha-segura-123"),
                UserRole.ANALYST, UserStatus.ACTIVE));
        String analystToken = loginAndReadToken(analystEmail, "senha-segura-123");
        mockMvc.perform(get("/api/internal/establishments/" + establishment.getId() + "/perceptual-analysis")
                        .header("Authorization", "Bearer " + analystToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.consentedResponses.available").value(true))
                .andExpect(jsonPath("$.consentedResponses.responseCount").value(5));
    }

    @Test
    void rejectsAnIncompletePerceptualQuestionnaire() throws Exception {
        String token = registerAndReadToken("perception-incomplete-" + System.nanoTime() + "@aces.local", "Pessoa");
        mockMvc.perform(put("/api/establishments/" + establishment.getId() + "/review")
                        .header("Authorization", "Bearer " + token).contentType(MediaType.APPLICATION_JSON)
                        .content("{\"rating\":4,\"perception\":{\"intensityComfortRating\":4}}"))
                .andExpect(status().isBadRequest());
    }

    private String registerAndReadToken(String email, String displayName) throws Exception {
        String content = mockMvc.perform(post("/api/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\":\"" + email + "\",\"displayName\":\"" + displayName + "\",\"password\":\"senha-segura-123\"}"))
                .andExpect(status().isCreated()).andReturn().getResponse().getContentAsString();
        return objectMapper.readValue(content, AuthResponse.class).accessToken();
    }

    private String loginAndReadToken(String email, String password) throws Exception {
        String content = mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\":\"" + email + "\",\"password\":\"" + password + "\"}"))
                .andExpect(status().isOk()).andReturn().getResponse().getContentAsString();
        return objectMapper.readValue(content, AuthResponse.class).accessToken();
    }
}
