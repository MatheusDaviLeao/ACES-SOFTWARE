package br.usp.aces.controller;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.security.test.web.servlet.setup.SecurityMockMvcConfigurers.springSecurity;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import br.usp.aces.dto.AuthResponse;
import br.usp.aces.model.AppUser;
import br.usp.aces.model.Device;
import br.usp.aces.model.DeviceStatus;
import br.usp.aces.model.Establishment;
import br.usp.aces.model.UserRole;
import br.usp.aces.model.UserStatus;
import br.usp.aces.repository.AppUserRepository;
import br.usp.aces.repository.DeviceRepository;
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

    @Autowired
    private EstablishmentRepository establishmentRepository;

    @Autowired
    private DeviceRepository deviceRepository;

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

    @Test
    void exposesTechnicalCatalogOnlyToAnalystsAndAdmins() throws Exception {
        Establishment establishment = establishmentRepository.save(new Establishment("Local técnico " + System.nanoTime()));
        deviceRepository.save(new Device(establishment, "Sensor principal", "hardware-test", DeviceStatus.ACTIVE));

        mockMvc.perform(get("/api/internal/establishments"))
                .andExpect(status().isUnauthorized());

        String analystEmail = "catalog-analyst-" + System.nanoTime() + "@aces.local";
        userRepository.save(new AppUser(analystEmail, "Analista de catálogo", passwordEncoder.encode("senha-segura-123"),
                UserRole.ANALYST, UserStatus.ACTIVE));
        String analystToken = loginAndReadToken(analystEmail, "senha-segura-123");

        mockMvc.perform(get("/api/internal/establishments")
                        .header("Authorization", "Bearer " + analystToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[?(@.id == " + establishment.getId() + ")].deviceCount")
                        .value(org.hamcrest.Matchers.contains(1)));
        mockMvc.perform(get("/api/internal/establishments/" + establishment.getId() + "/devices")
                        .header("Authorization", "Bearer " + analystToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].displayName").value("Sensor principal"));
    }

    @Test
    void letsOnlyAdministratorsCreateAndUpdateDevices() throws Exception {
        Establishment establishment = establishmentRepository.save(new Establishment("Local administrativo " + System.nanoTime()));
        String ordinaryToken = registerAndReadToken("device-user-" + System.nanoTime() + "@aces.local", "Usuário comum");
        String request = "{\"establishmentId\":" + establishment.getId()
                + ",\"displayName\":\"Sensor recepção\",\"hardwareVersion\":\"aces-v1\",\"status\":\"ACTIVE\"}";

        mockMvc.perform(post("/api/admin/devices").header("Authorization", "Bearer " + ordinaryToken)
                        .contentType(MediaType.APPLICATION_JSON).content(request))
                .andExpect(status().isForbidden());

        String adminEmail = "device-admin-" + System.nanoTime() + "@aces.local";
        userRepository.save(new AppUser(adminEmail, "Admin de dispositivos", passwordEncoder.encode("senha-segura-123"),
                UserRole.ADMIN, UserStatus.ACTIVE));
        String adminToken = loginAndReadToken(adminEmail, "senha-segura-123");
        String content = mockMvc.perform(post("/api/admin/devices").header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON).content(request))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.displayName").value("Sensor recepção"))
                .andReturn().getResponse().getContentAsString();
        long deviceId = objectMapper.readTree(content).get("id").asLong();

        mockMvc.perform(patch("/api/admin/devices/" + deviceId).header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"establishmentId\":" + establishment.getId()
                                + ",\"displayName\":\"Sensor entrada\",\"hardwareVersion\":\"aces-v1.1\",\"status\":\"INACTIVE\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("INACTIVE"));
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
