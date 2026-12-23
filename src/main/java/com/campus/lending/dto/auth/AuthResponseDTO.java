package com.campus.lending.dto.auth;

import com.campus.lending.model.Role;
import com.campus.lending.model.User;

public class AuthResponseDTO {

    private String token;
    private Long userId;
    private String name;
    private String email;
    private Role role;

    public AuthResponseDTO() {}

    public static AuthResponseDTO from(User user, String token) {
        AuthResponseDTO dto = new AuthResponseDTO();
        dto.token = token;
        dto.userId = user.getId();
        dto.name = user.getName();
        dto.email = user.getEmail();
        dto.role = user.getRole();
        return dto;
    }

    public String getToken() { return token; }
    public void setToken(String token) { this.token = token; }
    public Long getUserId() { return userId; }
    public void setUserId(Long userId) { this.userId = userId; }
    public String getName() { return name; }
    public void setName(String name) { this.name = name; }
    public String getEmail() { return email; }
    public void setEmail(String email) { this.email = email; }
    public Role getRole() { return role; }
    public void setRole(Role role) { this.role = role; }
}
