package com.criticast.criticast_backend.service;

import com.criticast.criticast_backend.entity.User;
import com.criticast.criticast_backend.repository.UserRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Optional;

@Service
public class UserService {

    @Autowired
    private UserRepository userRepository;

    // Business logic: Create user if email doesn't exist
    public User createUser(String email, String name) {
        Optional<User> existing = userRepository.findByEmail(email);
        if (existing.isPresent()) {
            return existing.get(); // Return existing user
        }

        User newUser = new User();
        newUser.setEmail(email);
        newUser.setName(name);
        newUser.setRole("CREATOR");
        return userRepository.save(newUser);
    }
    public List<User> getAllUsers() {
        return userRepository.findAll();
    }

    public Optional<User> getUserById(Long id) {
        return userRepository.findById(id);
    }
}

