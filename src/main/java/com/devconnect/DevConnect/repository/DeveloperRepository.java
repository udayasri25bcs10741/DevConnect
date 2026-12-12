package com.devconnect.DevConnect.repository;

import com.devconnect.DevConnect.model.Developer;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

/**
 * Database operations for Developer entities.
 *
 * Standard CRUD and ID lookups come from JpaRepository. The methods below are
 * either derived queries or explicit JPQL queries against entity properties.
 */
@Repository
public interface DeveloperRepository extends JpaRepository<Developer, Long> {

    Optional<Developer> findByEmail(String email);

    Optional<Developer> findByPhoneNumber(String phoneNumber);

    @Query("SELECT d FROM Developer d WHERE d.githubInURL = :githubUrl")
    Optional<Developer> findByGithubUrl(@Param("githubUrl") String githubUrl);

    @Query("SELECT d FROM Developer d WHERE d.linkedInURL = :linkedInUrl")
    Optional<Developer> findByLinkedInUrl(@Param("linkedInUrl") String linkedInUrl);

    boolean existsByEmail(String email);

    boolean existsByPhoneNumber(String phoneNumber);

    /**
     * JPQL skill search. LOWER(s.name) makes the match case-insensitive and
     * DISTINCT prevents duplicate developers when the join matches more than
     * one skill row.
     */
    @Query("SELECT DISTINCT d FROM Developer d JOIN d.skills s " +
            "WHERE LOWER(s.name) = LOWER(:skillName)")
    List<Developer> findDevelopersBySkill(@Param("skillName") String skillName);
}
