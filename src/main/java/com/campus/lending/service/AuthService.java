package com.campus.lending.service;

import com.campus.lending.dto.auth.AuthResponseDTO;
import com.campus.lending.dto.auth.LoginRequestDTO;
import com.campus.lending.dto.auth.RegisterRequestDTO;

public interface AuthService {
    AuthResponseDTO registerStudent(RegisterRequestDTO requestDTO);
    AuthResponseDTO createStaff(RegisterRequestDTO requestDTO);
    AuthResponseDTO login(LoginRequestDTO requestDTO);
}
