package br.usp.aces.service;

import java.util.Comparator;
import java.util.List;

import br.usp.aces.dto.ManagedUserResponse;
import br.usp.aces.model.AppUser;
import br.usp.aces.model.UserRole;
import br.usp.aces.model.UserStatus;
import br.usp.aces.repository.AppUserRepository;
import org.springframework.http.HttpStatus;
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
    public List<ManagedUserResponse> listUsers() {
        return userRepository.findAll().stream().map(this::toResponse)
                .sorted(Comparator.comparing(ManagedUserResponse::createdAt).reversed()).toList();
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
        return new ManagedUserResponse(user.getId(), user.getEmail(), user.getDisplayName(), user.getRole(), user.getStatus(), user.getCreatedAt());
    }
}
