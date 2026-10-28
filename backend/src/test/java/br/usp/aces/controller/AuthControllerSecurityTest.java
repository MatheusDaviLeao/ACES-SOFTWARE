package br.usp.aces.controller;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.security.test.web.servlet.setup.SecurityMockMvcConfigurers.springSecurity;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import br.usp.aces.dto.AuthResponse;
import br.usp.aces.model.AppUser;
import br.usp.aces.model.UserRole;
import br.usp.aces.model.UserStatus;
import br.usp.aces.repository.AppUserRepository;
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
class AuthControllerSecurityTest {

    @Autowired
    private WebApplicationContext context;

    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private AppUserRepository userRepository;

    @Autowired
    private PasswordEncoder passwordEncoder;

    @BeforeEach
    void configureMockMvc() {
        mockMvc = MockMvcBuilders.webAppContextSetup(context).apply(springSecurity()).build();
    }

    @Test
    void registersAUserWithHashedPasswordAndReturnsAToken() throws Exception {
        String email = "register-security-test@aces.local";
        String password = "senha-segura-123";

        mockMvc.perform(post("/api/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\":\"" + email + "\",\"displayName\":\"Pessoa de teste\",\"password\":\"" + password + "\"}"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.accessToken").isNotEmpty())
                .andExpect(jsonPath("$.user.role").value("USER"));

        AppUser saved = userRepository.findByEmail(email).orElseThrow();
        assertThat(saved.getPasswordHash()).isNotEqualTo(password);
        assertThat(passwordEncoder.matches(password, saved.getPasswordHash())).isTrue();
    }

    @Test
    void protectsTechnicalRoutesByAuthenticationAndRole() throws Exception {
        String userToken = registerAndReadToken("ordinary-security-test@aces.local", "Usuário comum");

        mockMvc.perform(get("/api/internal/sessions/1/measurements"))
                .andExpect(status().isUnauthorized());
        mockMvc.perform(get("/api/internal/sessions/1/measurements")
                        .header("Authorization", "Bearer " + userToken))
                .andExpect(status().isForbidden());

        String analystEmail = "analyst-security-test@aces.local";
        userRepository.save(new AppUser(analystEmail, "Analista de teste", passwordEncoder.encode("senha-segura-123"),
                UserRole.ANALYST, UserStatus.ACTIVE));
        String analystToken = loginAndReadToken(analystEmail, "senha-segura-123");

        mockMvc.perform(get("/api/internal/sessions/1/measurements")
                        .header("Authorization", "Bearer " + analystToken))
                .andExpect(status().isNotFound());
    }

    @Test
    void rejectsInvalidCredentials() throws Exception {
        mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\":\"missing-security-test@aces.local\",\"password\":\"senha-segura-123\"}"))
                .andExpect(status().isUnauthorized());
    }

    private String registerAndReadToken(String email, String displayName) throws Exception {
        String content = mockMvc.perform(post("/api/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\":\"" + email + "\",\"displayName\":\"" + displayName + "\",\"password\":\"senha-segura-123\"}"))
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString();
        return objectMapper.readValue(content, AuthResponse.class).accessToken();
    }

    private String loginAndReadToken(String email, String password) throws Exception {
        String content = mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\":\"" + email + "\",\"password\":\"" + password + "\"}"))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();
        return objectMapper.readValue(content, AuthResponse.class).accessToken();
    }
}
