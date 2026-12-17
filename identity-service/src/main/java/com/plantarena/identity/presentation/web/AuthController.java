package com.plantarena.identity.presentation.web;

import com.plantarena.identity.application.usecase.AuthenticateUserService;
import com.plantarena.shared.security.JwtTokens;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import java.time.Clock;
import lombok.RequiredArgsConstructor;
import org.springframework.http.CacheControl;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequiredArgsConstructor
@RequestMapping("/api/v1/auth")
public class AuthController {
    private final AuthenticateUserService authentication;
    private final JwtTokens tokens;
    private final Clock clock;

    @PostMapping("/login")
    public ResponseEntity<TokenResponse> login(@Valid @RequestBody LoginRequest request) {
        var userId = authentication.authenticate(request.email(), request.password());
        return ResponseEntity.ok().cacheControl(CacheControl.noStore())
            .body(new TokenResponse(tokens.issue(userId, clock.instant()), "Bearer", JwtTokens.TTL_SECONDS));
    }

    public record LoginRequest(@Email @NotBlank String email, @NotBlank @Size(max = 72) String password) {}
    public record TokenResponse(String accessToken, String tokenType, long expiresIn) {}
}
