package com.devteria.profile.repository;

import org.springframework.data.neo4j.repository.Neo4jRepository;
import org.springframework.data.neo4j.repository.query.Query;
import org.springframework.stereotype.Repository;

import com.devteria.profile.entity.UserProfile;

import java.util.List;
import java.util.Optional;

@Repository
public interface UserProfileRepository extends Neo4jRepository<UserProfile, String> {
//    @Query("""
//      MATCH (u:user_profile)
//      WHERE u.userId = $userId
//      RETURN u {
//        .city,
//        .dob,
//        .firstName,
//        .id,
//        .lastName,
//        .userId,
//        .username,
//        .email,// chính xác khớp field trong DB
//        __nodeLabels__: labels(u),
//        __elementId__: elementId(u)   // thay id() bằng elementId()
//      }
//      """)
    Optional<UserProfile> findByUserId(String userId);
    List<UserProfile> findAllByUsernameLike(String username);
}
