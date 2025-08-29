package com.devteria.identity.repository;

import com.devteria.identity.entity.ActiveToken;
import com.devteria.identity.entity.User;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface ActiveTokenRepository extends JpaRepository<ActiveToken,String> {
    List<ActiveToken> findByUser(User user);
    Optional<ActiveToken> findByIdAndUser(String id, User user);
}
