package br.usp.aces.service;

import java.time.Instant;
import java.util.Locale;

import br.usp.aces.config.SecurityProperties;
import br.usp.aces.dto.AuthResponse;
import br.usp.aces.dto.AuthenticatedUserResponse;
import br.usp.aces.dto.CreateStaffUserRequest;
import br.usp.aces.dto.LoginRequest;
import br.usp.aces.dto.RegisterRequest;
import br.usp.aces.model.AppUser;
import br.usp.aces.model.Establishment;
import br.usp.aces.model.UserRole;
import br.usp.aces.model.UserStatus;
import br.usp.aces.repository.AppUserRepository;
import br.usp.aces.repository.EstablishmentRepository;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.JwsHeader;
import org.springframework.security.oauth2.jwt.JwtClaimsSet;
import org.springframework.security.oauth2.jwt.JwtEncoder;
import org.springframework.security.oauth2.jwt.JwtEncoderParameters;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

@Service
public class AuthService {
    private final AppUserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtEncoder jwtEncoder;
    private final SecurityProperties securityProperties;
    private final EstablishmentRepository establishmentRepository;

    public AuthService(AppUserRepository userRepository, PasswordEncoder passwordEncoder, JwtEncoder jwtEncoder,
            SecurityProperties securityProperties, EstablishmentRepository establishmentRepository) {
        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
        this.jwtEncoder = jwtEncoder;
        this.securityProperties = securityProperties;
        this.establishmentRepository = establishmentRepository;
    }

    @Transactional
    public AuthResponse register(RegisterRequest request) {
        String email = normalizedEmail(request.email());
        if (userRepository.existsByEmail(email)) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Já existe uma conta com este e-mail.");
        }
        AppUser user = userRepository.save(new AppUser(email, request.displayName().trim(), passwordEncoder.encode(request.password()),
                UserRole.USER, UserStatus.ACTIVE));
        return authenticate(user);
    }

    @Transactional(readOnly = true)
    public AuthResponse login(LoginRequest request) {
        AppUser user = userRepository.findByEmail(normalizedEmail(request.email()))
                .filter(candidate -> candidate.getStatus() == UserStatus.ACTIVE)
                .filter(candidate -> passwordEncoder.matches(request.password(), candidate.getPasswordHash()))
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.UNAUTHORIZED, "E-mail ou senha inválidos."));
        return authenticate(user);
    }

    @Transactional(readOnly = true)
    public AuthenticatedUserResponse getCurrentUser(long id) {
        AppUser user = userRepository.findById(id)
                .filter(candidate -> candidate.getStatus() == UserStatus.ACTIVE)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Sessão inválida ou expirada."));
        return toResponse(user);
    }

    @Transactional
    public AuthenticatedUserResponse createStaffUser(CreateStaffUserRequest request) {
        if (request.role() == UserRole.USER) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "A criação administrativa exige um papel interno.");
        }
        Establishment managedEstablishment = null;
        if (request.role() == UserRole.ESTABLISHMENT_MANAGER) {
            if (request.establishmentId() == null) {
                throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Selecione o local que este gerente irá administrar.");
            }
            managedEstablishment = establishmentRepository.findById(request.establishmentId())
                    .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Local não encontrado."));
        } else if (request.establishmentId() != null) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Apenas contas de gerente podem ser vinculadas a um local.");
        }
        String email = normalizedEmail(request.email());
        if (userRepository.existsByEmail(email)) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Já existe uma conta com este e-mail.");
        }
        AppUser user = userRepository.save(new AppUser(email, request.displayName().trim(), passwordEncoder.encode(request.password()),
                request.role(), UserStatus.ACTIVE, managedEstablishment));
        return toResponse(user);
    }

    private AuthResponse authenticate(AppUser user) {
        Instant issuedAt = Instant.now();
        Instant expiresAt = issuedAt.plus(securityProperties.tokenExpiration());
        JwtClaimsSet claims = JwtClaimsSet.builder()
                .subject(user.getId().toString())
                .issuedAt(issuedAt)
                .expiresAt(expiresAt)
                .claim("role", user.getRole().name())
                .build();
        JwsHeader header = JwsHeader.with(MacAlgorithm.HS256).type("JWT").build();
        String token = jwtEncoder.encode(JwtEncoderParameters.from(header, claims)).getTokenValue();
        return new AuthResponse(token, expiresAt, toResponse(user));
    }

    private AuthenticatedUserResponse toResponse(AppUser user) {
        Long establishmentId = user.getManagedEstablishment() == null ? null : user.getManagedEstablishment().getId();
        return new AuthenticatedUserResponse(user.getId(), user.getEmail(), user.getDisplayName(), user.getRole(), establishmentId);
    }

    private String normalizedEmail(String email) {
        return email.trim().toLowerCase(Locale.ROOT);
    }
}
