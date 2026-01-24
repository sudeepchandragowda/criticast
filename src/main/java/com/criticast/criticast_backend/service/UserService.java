package com.criticast.criticast_backend.service;

import com.criticast.criticast_backend.entity.User;
import com.criticast.criticast_backend.entity.enums.UserRole;
import com.criticast.criticast_backend.repository.UserRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Optional;

@Service
public class UserService {

    @Autowired
    private UserRepository userRepository;

    public User createUser(String email, String name, String role) {
        Optional<User> existing = userRepository.findByEmail(email);
        if (existing.isPresent()) return existing.get();

        User newUser = new User();
        newUser.setEmail(email);
        newUser.setName(name);

        UserRole userRole = parseRoleOrDefault(role);
        newUser.setRole(userRole);

        return userRepository.save(newUser);
    }

    private UserRole parseRoleOrDefault(String role) {
        if (role == null || role.isBlank()) return UserRole.CREATOR;
        try {
            return UserRole.valueOf(role.trim().toUpperCase());
        } catch (IllegalArgumentException ex) {
            // If someone sends junk like "creatr", fallback
            return UserRole.CREATOR;
        }
    }

    public List<User> getAllUsers() {
        return userRepository.findAll();
    }

    public Optional<User> getUserById(Long id) {
        return userRepository.findById(id);
    }
}

