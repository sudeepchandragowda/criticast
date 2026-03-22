package com.criticast.criticast_backend.repository;

import com.criticast.criticast_backend.entity.User;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;
import java.util.Optional;

@Repository
public interface UserRepository extends JpaRepository<User, Long> {  // ← Add <User, Long>
    Optional<User> findByEmail(String email);
    Optional<User> findByVerificationToken(String verificationToken);
}
