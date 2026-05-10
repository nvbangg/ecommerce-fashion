package com.example.SpringBoot_BE.repository;

import com.example.SpringBoot_BE.model.User;
import org.bson.types.ObjectId;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.mongodb.repository.MongoRepository;
import org.springframework.stereotype.Repository;

import java.util.Optional;

@Repository
public interface UserRepository extends MongoRepository<User, ObjectId> {
    Optional<User> findByEmail(String email);

    Optional<User> findBySocialProviderAndSocialId(String provider, String socialId);

    Page<User> findByRoleIdOrderByCreatedAtDesc(ObjectId roleId, Pageable pageable);

    Page<User> findByEmailContainingIgnoreCaseOrFullNameContainingIgnoreCaseOrderByCreatedAtDesc(String email, String fullName, Pageable pageable);


    Page<User> findByRoleIdAndEmailContainingIgnoreCaseOrRoleIdAndFullNameContainingIgnoreCaseOrderByCreatedAtDesc(
            ObjectId roleId1, String email,
            ObjectId roleId2, String fullName,
            Pageable pageable
    );

    long countByRoleId(ObjectId id);
}
