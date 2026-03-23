package com.example.websecurity.api;

import com.example.websecurity.api.dto.AuthenticationRequest;
import com.example.websecurity.api.dto.AuthenticationResponse;
import com.example.websecurity.api.dto.RegisterRequest;
import com.example.websecurity.facade.AuthenticationFacade;
import com.example.websecurity.persistence.User;
import com.example.websecurity.security.JwtService;
import com.example.websecurity.service.UserService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.apache.coyote.BadRequestException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import io.swagger.v3.oas.annotations.Operation;

import java.util.Map;

@RestController
@RequestMapping("/auth")
@RequiredArgsConstructor
@Slf4j
public class UserController {

    private final AuthenticationFacade authenticationFacade;
    private final UserService userService;
    private final JwtService jwtService;

    @Operation(summary = "Authenticate User", description = "Authenticate user")
    @PostMapping("/login")
    public ResponseEntity<?> login(@RequestBody AuthenticationRequest request) {
        try {
            AuthenticationResponse response = authenticationFacade.authenticate(request);
            return ResponseEntity.ok(response);
        } catch (BadCredentialsException ex) {
            String message = ex.getMessage();
            if (message != null && message.contains("locked")) {
                return ResponseEntity.status(HttpStatus.TOO_MANY_REQUESTS)
                        .body(Map.of("error", message));
            }
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                    .body(Map.of("error", "Invalid credentials"));
        }
    }

    @Operation(summary = "Register User", description = "Register a new user")
    @PostMapping("/register")
    public ResponseEntity<AuthenticationResponse> register(
            @RequestBody RegisterRequest request
    ) {
        log.info("User Controller: Received register request for: {}", request.getEmail());
        User user = userService.createUser(request);
        // automatski uloguj nakon registracije
        var accessToken = jwtService.generateAccessToken(user);  // ili pozvati authenticate
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(AuthenticationResponse.builder().accessToken(accessToken).build());
    }

}
