package br.usp.aces.controller;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.security.test.web.servlet.setup.SecurityMockMvcConfigurers.springSecurity;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import br.usp.aces.model.AppUser;
import br.usp.aces.model.Device;
import br.usp.aces.model.DeviceStatus;
import br.usp.aces.model.Establishment;
import br.usp.aces.model.MeasurementSession;
import br.usp.aces.model.MeasurementSessionStatus;
import br.usp.aces.model.UserRole;
import br.usp.aces.model.UserStatus;
import br.usp.aces.repository.AppUserRepository;
import br.usp.aces.repository.DeviceRepository;
import br.usp.aces.repository.EstablishmentRepository;
import br.usp.aces.repository.MeasurementSessionRepository;
import com.jayway.jsonpath.JsonPath;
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

import java.time.Instant;

@SpringBootTest
@ActiveProfiles("test")
class AuthControllerSecurityTest {

    @Autowired
    private WebApplicationContext context;

    private MockMvc mockMvc;

    @Autowired
    private AppUserRepository userRepository;

    @Autowired
    private PasswordEncoder passwordEncoder;

    @Autowired
    private EstablishmentRepository establishmentRepository;

    @Autowired
    private DeviceRepository deviceRepository;

    @Autowired
    private MeasurementSessionRepository sessionRepository;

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
    void reportsOnlyPublishedReviewsAsUserContributions() throws Exception {
        String token = registerAndReadToken("contribution-user-" + System.nanoTime() + "@aces.local", "Pessoa contribuinte");
        Establishment establishment = establishmentRepository.save(new Establishment("Local de contribuição " + System.nanoTime()));

        mockMvc.perform(get("/api/auth/contributions"))
                .andExpect(status().isUnauthorized());
        mockMvc.perform(get("/api/auth/contributions").header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.publishedReviewCount").value(0));

        mockMvc.perform(org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put(
                        "/api/establishments/" + establishment.getId() + "/review")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"rating\":5,\"comment\":\"Relato útil\"}"))
                .andExpect(status().isOk());

        mockMvc.perform(get("/api/auth/contributions").header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.publishedReviewCount").value(1));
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
        deviceRepository.save(new Device(establishment, "Sensor principal", "hardware-test", DeviceStatus.ACTIVE, "00002329"));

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
        mockMvc.perform(get("/api/admin/establishments/sound-classifiers")
                        .header("Authorization", "Bearer " + ordinaryToken))
                .andExpect(status().isForbidden());
        mockMvc.perform(get("/api/admin/establishments/sound-classifiers")
                        .header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.yamnet").isBoolean())
                .andExpect(jsonPath("$.efficientAt").isBoolean());
        mockMvc.perform(get("/api/admin/establishments/" + establishment.getId() + "/sound-events")
                        .param("from", "2026-01-01T00:00:00Z").param("to", "2026-01-02T00:00:00Z")
                        .header("Authorization", "Bearer " + ordinaryToken))
                .andExpect(status().isForbidden());
        mockMvc.perform(get("/api/admin/establishments/" + establishment.getId() + "/sound-events")
                        .param("from", "2026-01-01T00:00:00Z").param("to", "2026-01-02T00:00:00Z")
                        .header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isOk());
        String content = mockMvc.perform(post("/api/admin/devices").header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON).content(request))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.displayName").value("Sensor recepção"))
                .andReturn().getResponse().getContentAsString();
        long deviceId = ((Number) JsonPath.read(content, "$.id")).longValue();

        mockMvc.perform(patch("/api/admin/devices/" + deviceId).header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"establishmentId\":" + establishment.getId()
                                + ",\"displayName\":\"Sensor entrada\",\"hardwareVersion\":\"aces-v1.1\",\"status\":\"INACTIVE\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("INACTIVE"));

        mockMvc.perform(get("/api/admin/devices").param("establishmentId", establishment.getId().toString())
                        .header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].id").value(deviceId))
                .andExpect(jsonPath("$[0].displayName").value("Sensor entrada"));
    }

    @Test
    void letsAnalystFilterSessionHistoryByDevicePeriodAndStatus() throws Exception {
        Establishment establishment = establishmentRepository.save(new Establishment("Local histórico " + System.nanoTime()));
        Device device = deviceRepository.save(new Device(establishment, "Sensor histórico", "hardware-test", DeviceStatus.ACTIVE, "0000232A"));
        MeasurementSession active = sessionRepository.save(new MeasurementSession(device, Instant.parse("2026-10-30T12:00:00Z"), 48_000, 16, 1));
        MeasurementSession completed = new MeasurementSession(device, Instant.parse("2026-10-29T12:00:00Z"), 48_000, 16, 1);
        completed.complete(Instant.parse("2026-10-29T12:01:00Z"));
        completed = sessionRepository.save(completed);
        Establishment anotherEstablishment = establishmentRepository.save(new Establishment("Outro local " + System.nanoTime()));
        Device anotherDevice = deviceRepository.save(new Device(anotherEstablishment, "Sensor externo", "hardware-test", DeviceStatus.ACTIVE, "0000232B"));

        String analystEmail = "history-analyst-" + System.nanoTime() + "@aces.local";
        userRepository.save(new AppUser(analystEmail, "Analista de histórico", passwordEncoder.encode("senha-segura-123"),
                UserRole.ANALYST, UserStatus.ACTIVE));
        String analystToken = loginAndReadToken(analystEmail, "senha-segura-123");

        mockMvc.perform(get("/api/internal/establishments/" + establishment.getId() + "/sessions")
                        .param("deviceId", device.getId().toString()).param("status", "COMPLETED")
                        .header("Authorization", "Bearer " + analystToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalElements").value(1))
                .andExpect(jsonPath("$.content[0].id").value(completed.getId()));
        mockMvc.perform(get("/api/internal/establishments/" + establishment.getId() + "/sessions")
                        .param("from", "2026-10-31T00:00:00Z")
                        .header("Authorization", "Bearer " + analystToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalElements").value(0));
        mockMvc.perform(get("/api/internal/establishments/" + establishment.getId() + "/sessions")
                        .param("deviceId", anotherDevice.getId().toString())
                        .header("Authorization", "Bearer " + analystToken))
                .andExpect(status().isNotFound());
        assertThat(active.getStatus()).isEqualTo(MeasurementSessionStatus.ACTIVE);
    }

    private String registerAndReadToken(String email, String displayName) throws Exception {
        String content = mockMvc.perform(post("/api/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\":\"" + email + "\",\"displayName\":\"" + displayName + "\",\"password\":\"senha-segura-123\"}"))
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString();
        return JsonPath.read(content, "$.accessToken");
    }

    private String loginAndReadToken(String email, String password) throws Exception {
        String content = mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\":\"" + email + "\",\"password\":\"" + password + "\"}"))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();
        return JsonPath.read(content, "$.accessToken");
    }
}
