package br.usp.aces.controller;

import java.util.List;

import br.usp.aces.dto.ManagedUserResponse;
import br.usp.aces.dto.UpdateUserStatusRequest;
import br.usp.aces.model.UserRole;
import br.usp.aces.service.UserManagementService;
import jakarta.validation.Valid;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/moderation/users")
public class UserModerationController {
    private final UserManagementService userManagementService;

    public UserModerationController(UserManagementService userManagementService) {
        this.userManagementService = userManagementService;
    }

    @GetMapping
    public List<ManagedUserResponse> list(@RequestParam(required = false) String query) {
        return userManagementService.listUsers(query);
    }

    @PatchMapping("/{userId}/status")
    public ManagedUserResponse updateStatus(@PathVariable long userId, @AuthenticationPrincipal Jwt jwt,
            @Valid @RequestBody UpdateUserStatusRequest request) {
        return userManagementService.changeStatus(userId, Long.parseLong(jwt.getSubject()),
                UserRole.valueOf(jwt.getClaimAsString("role")), request.status());
    }
}
