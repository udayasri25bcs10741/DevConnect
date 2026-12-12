package com.devconnect.DevConnect.repository;

import com.devconnect.DevConnect.model.Project;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;

/**
 * Database operations for Project entities.
 */
@Repository
public interface ProjectRepository extends JpaRepository<Project, Long> {

    /**
     * Derived query: projects owned by the given developer.
     * Spring Data parses Owner_DeveloperId as project.owner.developerId.
     */
    List<Project> findByOwner_DeveloperId(Long developerId);

    /**
     * JPQL skill search over the project's tech-stack relationship. DISTINCT
     * prevents duplicate projects when a project contains several skills.
     */
    @Query("SELECT DISTINCT p FROM Project p JOIN p.techStack s " +
            "WHERE LOWER(s.name) = LOWER(:skillName)")
    List<Project> findProjectsBySkill(@Param("skillName") String skillName);
}
