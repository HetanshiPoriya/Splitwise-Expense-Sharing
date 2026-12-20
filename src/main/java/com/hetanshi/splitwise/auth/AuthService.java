package com.hetanshi.splitwise.auth;

import com.hetanshi.splitwise.auth.dto.AuthResponse;
import com.hetanshi.splitwise.auth.dto.LoginRequest;
import com.hetanshi.splitwise.auth.dto.RegisterRequest;
import com.hetanshi.splitwise.common.exception.ConflictException;
import com.hetanshi.splitwise.security.JwtService;
import com.hetanshi.splitwise.user.User;
import com.hetanshi.splitwise.user.UserRepository;
import com.hetanshi.splitwise.user.UserService;
import com.hetanshi.splitwise.user.dto.UserResponse;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class AuthService {

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final AuthenticationManager authenticationManager;
    private final JwtService jwtService;

    public AuthService(UserRepository userRepository,
                       PasswordEncoder passwordEncoder,
                       AuthenticationManager authenticationManager,
                       JwtService jwtService) {
        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
        this.authenticationManager = authenticationManager;
        this.jwtService = jwtService;
    }

    /** Creates the account (password stored as a BCrypt hash) and logs the user straight in. */
    @Transactional
    public AuthResponse register(RegisterRequest request) {
        String email = UserService.normalizeEmail(request.email());
        if (userRepository.existsByEmailIgnoreCase(email)) {
            throw new ConflictException("Email is already registered: " + email);
        }
        User user = userRepository.save(
                new User(request.name().trim(), email, passwordEncoder.encode(request.password())));
        return tokenFor(user);
    }

    /**
     * The AuthenticationManager loads the user by email and checks the password
     * against the hash. A wrong email or password throws BadCredentialsException (-> 401).
     */
    @Transactional(readOnly = true)
    public AuthResponse login(LoginRequest request) {
        String email = UserService.normalizeEmail(request.email());
        authenticationManager.authenticate(new UsernamePasswordAuthenticationToken(email, request.password()));
        User user = userRepository.findByEmailIgnoreCase(email)
                .orElseThrow(() -> new BadCredentialsException("Invalid email or password"));
        return tokenFor(user);
    }

    private AuthResponse tokenFor(User user) {
        String token = jwtService.createToken(user.getId(), user.getEmail());
        return new AuthResponse(token, "Bearer", jwtService.lifetimeSeconds(), UserResponse.from(user));
    }
}
