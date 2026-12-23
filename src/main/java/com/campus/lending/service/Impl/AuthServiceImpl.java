package com.campus.lending.service.Impl;

import com.campus.lending.dto.auth.AuthResponseDTO;
import com.campus.lending.dto.auth.LoginRequestDTO;
import com.campus.lending.dto.auth.RegisterRequestDTO;
import com.campus.lending.exception.DuplicateResourceException;
import com.campus.lending.exception.UnauthorizedException;
import com.campus.lending.model.Role;
import com.campus.lending.model.User;
import com.campus.lending.repository.UserRepository;
import com.campus.lending.security.JwtService;
import com.campus.lending.service.AuthService;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional
public class AuthServiceImpl implements AuthService {

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtService jwtService;

    public AuthServiceImpl(UserRepository userRepository,
                           PasswordEncoder passwordEncoder,
                           JwtService jwtService) {
        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
        this.jwtService = jwtService;
    }

    @Override
    public AuthResponseDTO registerStudent(RegisterRequestDTO requestDTO) {
        return createAccount(requestDTO, Role.STUDENT);
    }

    @Override
    public AuthResponseDTO createStaff(RegisterRequestDTO requestDTO) {
        return createAccount(requestDTO, Role.STAFF);
    }

    @Override
    @Transactional(readOnly = true)
    public AuthResponseDTO login(LoginRequestDTO requestDTO) {
        String normalizedEmail = requestDTO.getEmail().trim().toLowerCase();
        User user = userRepository.findByEmail(normalizedEmail)
                .orElseThrow(() -> new UnauthorizedException("Invalid email or password"));
        if (!passwordEncoder.matches(requestDTO.getPassword(), user.getPasswordHash())) {
            throw new UnauthorizedException("Invalid email or password");
        }
        return AuthResponseDTO.from(user, jwtService.generateToken(user));
    }

    private AuthResponseDTO createAccount(RegisterRequestDTO requestDTO, Role role) {
        String normalizedEmail = requestDTO.getEmail().trim().toLowerCase();
        if (userRepository.existsByEmail(normalizedEmail)) {
            throw new DuplicateResourceException("An account already exists with email: " + normalizedEmail);
        }
        User user = userRepository.save(new User(
                requestDTO.getName().trim(),
                normalizedEmail,
                passwordEncoder.encode(requestDTO.getPassword()),
                role
        ));
        return AuthResponseDTO.from(user, jwtService.generateToken(user));
    }
}
