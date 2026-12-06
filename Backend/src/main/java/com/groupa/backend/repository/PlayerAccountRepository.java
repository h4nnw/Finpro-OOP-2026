package com.groupa.backend.repository;

import com.groupa.backend.model.PlayerAccount;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.Optional;
import java.util.UUID;

@Repository
public interface PlayerAccountRepository extends JpaRepository<PlayerAccount, UUID> {
    Optional<PlayerAccount> findByNormalizedUsername(String normalizedUsername);

    boolean existsByNormalizedUsername(String normalizedUsername);
}
