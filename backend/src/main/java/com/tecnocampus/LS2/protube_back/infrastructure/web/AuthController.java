package com.tecnocampus.LS2.protube_back.infrastructure.web;

import com.tecnocampus.LS2.protube_back.application.port.in.FindUserUseCase;
import com.tecnocampus.LS2.protube_back.application.port.in.RegisterUserUseCase;
import com.tecnocampus.LS2.protube_back.domain.model.User;
import com.tecnocampus.LS2.protube_back.infrastructure.config.OpenApiConfig;
import com.tecnocampus.LS2.protube_back.infrastructure.web.dto.LoginRequest;
import com.tecnocampus.LS2.protube_back.infrastructure.web.dto.RegisterRequest;
import com.tecnocampus.LS2.protube_back.infrastructure.web.dto.UserResponse;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContext;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.web.context.HttpSessionSecurityContextRepository;
import org.springframework.security.web.context.SecurityContextRepository;
import org.springframework.web.bind.annotation.*;

/**
 * Register, sign in and read the current user (US-01, US-02). Sign out is {@code POST /api/auth/logout}, handled by
 * the Spring Security filter chain (SecurityConfig), so it has no method here.
 */
@RestController
@RequestMapping("/api/auth")
@Tag(name = "Authentication",
        description = "Register, sign in and the current user (server session, JSESSIONID cookie)")
public class AuthController {
    private final RegisterUserUseCase registerUserUseCase;
    private final FindUserUseCase findUserUseCase;
    private final AuthenticationManager authenticationManager;
    private final SecurityContextRepository securityContextRepository = new HttpSessionSecurityContextRepository();

    public AuthController(RegisterUserUseCase registerUserUseCase, FindUserUseCase findUserUseCase,
                          AuthenticationManager authenticationManager) {
        this.registerUserUseCase = registerUserUseCase;
        this.findUserUseCase = findUserUseCase;
        this.authenticationManager = authenticationManager;
    }

    @PostMapping("/register")
    @ResponseStatus(HttpStatus.CREATED)
    @Operation(summary = "Create an account",
            description = "Creates the user (password stored as a BCrypt hash) and starts a session: the response "
                    + "sets the JSESSIONID cookie.")
    @ApiResponse(responseCode = "201", description = "User created and signed in")
    @ApiResponse(responseCode = "400", description = "Invalid data: `errors` has a message per field")
    @ApiResponse(responseCode = "409", description = "The email or the username is already used")
    public UserResponse register(@Valid @RequestBody RegisterRequest body,
                                 HttpServletRequest request, HttpServletResponse response) {
        User user = registerUserUseCase.register(body.email(), body.username(), body.password());
        startSession(user.getEmail(), body.password(), request, response);
        return UserResponse.from(user);
    }

    @PostMapping("/login")
    @Operation(summary = "Sign in", description = "Checks email and password and starts a session (JSESSIONID cookie).")
    @ApiResponse(responseCode = "200", description = "Signed in")
    @ApiResponse(responseCode = "400", description = "Missing email or password")
    @ApiResponse(responseCode = "401", description = "Incorrect email or password")
    public UserResponse login(@Valid @RequestBody LoginRequest body,
                              HttpServletRequest request, HttpServletResponse response) {
        Authentication authentication = startSession(body.email(), body.password(), request, response);
        return UserResponse.from(findUserUseCase.getByEmail(authentication.getName()));
    }

    @GetMapping("/me")
    @Operation(summary = "Current user", description = "The frontend calls it on load to know if there is a session.")
    @SecurityRequirement(name = OpenApiConfig.SESSION)
    @ApiResponse(responseCode = "200", description = "The signed-in user")
    @ApiResponse(responseCode = "401", description = "No session")
    public UserResponse me(Authentication authentication) {
        return UserResponse.from(findUserUseCase.getByEmail(authentication.getName()));
    }

    // Checks the credentials and stores the result in the HTTP session (JSESSIONID cookie).
    private Authentication startSession(String email, String password,
                                        HttpServletRequest request, HttpServletResponse response) {
        Authentication authentication = authenticationManager.authenticate(
                UsernamePasswordAuthenticationToken.unauthenticated(email, password));
        // New session id after login to prevent session fixation (docs/decisions.md D19).
        if (request.getSession(false) != null) {
            request.changeSessionId();
        }
        SecurityContext context = SecurityContextHolder.createEmptyContext();
        context.setAuthentication(authentication);
        SecurityContextHolder.setContext(context);
        securityContextRepository.saveContext(context, request, response);
        return authentication;
    }

}
