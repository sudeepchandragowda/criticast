package com.criticast.criticast_backend.security;

import com.criticast.criticast_backend.entity.User;
import com.criticast.criticast_backend.repository.UserRepository;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.userdetails.*;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
public class CustomUserDetailsService implements UserDetailsService {

    private final UserRepository userRepository;

    public CustomUserDetailsService(UserRepository userRepository) {
        this.userRepository = userRepository;
    }

    @Override
    public UserDetails loadUserByUsername(String email) throws UsernameNotFoundException {
        User u = userRepository.findByEmail(email)
                .orElseThrow(() -> new UsernameNotFoundException("User not found"));

        return new CustomUserDetails(
                u.getEmail(),
                u.getPasswordHash() != null ? u.getPasswordHash() : "",
                List.of(new SimpleGrantedAuthority("ROLE_" + u.getRole().name())),
                u.isEmailVerified()
        );
    }
}