package br.usp.aces.service;

import java.util.List;
import java.util.Locale;

import br.usp.aces.dto.ManagedUserResponse;
import br.usp.aces.model.AppUser;
import br.usp.aces.model.UserRole;
import br.usp.aces.model.UserStatus;
import br.usp.aces.repository.AppUserRepository;
import org.springframework.http.HttpStatus;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

@Service
public class UserManagementService {
    private final AppUserRepository userRepository;

    public UserManagementService(AppUserRepository userRepository) {
        this.userRepository = userRepository;
    }

    @Transactional(readOnly = true)
    public List<ManagedUserResponse> listUsers(String query) {
        String normalized = query == null || query.isBlank() ? null : query.trim();
        Specification<AppUser> filters = (root, criteriaQuery, builder) -> builder.conjunction();
        if (normalized != null) {
            String pattern = "%" + normalized.toLowerCase(Locale.ROOT) + "%";
            filters = filters.and((root, criteriaQuery, builder) -> builder.or(
                    builder.like(builder.lower(root.get("displayName")), pattern),
                    builder.like(builder.lower(root.get("email")), pattern)));
        }
        return userRepository.findAll(filters, Sort.by(Sort.Direction.DESC, "createdAt")).stream()
                .map(this::toResponse).toList();
    }

    @Transactional
    public ManagedUserResponse changeStatus(long targetId, long actorId, UserRole actorRole, UserStatus status) {
        AppUser target = userRepository.findById(targetId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Usuário não encontrado."));
        if (targetId == actorId) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Não é permitido suspender a própria conta.");
        }
        if (actorRole == UserRole.MODERATOR && target.getRole() != UserRole.USER) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Moderadores só podem suspender contas de usuários comuns.");
        }
        target.changeStatus(status);
        return toResponse(userRepository.save(target));
    }

    private ManagedUserResponse toResponse(AppUser user) {
        Long establishmentId = user.getManagedEstablishment() == null ? null : user.getManagedEstablishment().getId();
        return new ManagedUserResponse(user.getId(), user.getEmail(), user.getDisplayName(), user.getRole(), user.getStatus(),
                establishmentId, user.getCreatedAt());
    }
}
