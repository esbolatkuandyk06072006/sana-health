package com.sana.health.repository;

import com.sana.health.entity.Role;
import com.sana.health.entity.User;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface UserRepository extends JpaRepository<User, Long> {
    Optional<User> findByEmailIgnoreCase(String email);
    boolean existsByEmailIgnoreCase(String email);
    Optional<User> findByIin(String iin);
    boolean existsByIin(String iin);
    List<User> findByRole(Role role);
    long countByRole(Role role);
}
