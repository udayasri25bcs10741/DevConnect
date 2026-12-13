package com.devconnect.DevConnect.service.Impl;

import com.devconnect.DevConnect.dto.developer.CreateDeveloperRequestDTO;
import com.devconnect.DevConnect.dto.developer.DeveloperResponseDTO;
import com.devconnect.DevConnect.dto.developer.PatchDeveloperRequestDTO;
import com.devconnect.DevConnect.dto.developer.UpdateDeveloperRequestDTO;
import com.devconnect.DevConnect.dto.skill.SkillResponseDTO;
import com.devconnect.DevConnect.exception.DuplicateResourceException;
import com.devconnect.DevConnect.exception.InvalidRequestException;
import com.devconnect.DevConnect.exception.ResourceNotFoundException;
import com.devconnect.DevConnect.model.Developer;
import com.devconnect.DevConnect.model.Skill;
import com.devconnect.DevConnect.repository.DeveloperRepository;
import com.devconnect.DevConnect.service.DeveloperService;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
public class DeveloperServiceImpl implements DeveloperService {

    private final DeveloperRepository developerRepository;
    private final SkillResolver skillResolver;

    public DeveloperServiceImpl(DeveloperRepository developerRepository,
                                SkillResolver skillResolver) {
        this.developerRepository = developerRepository;
        this.skillResolver = skillResolver;
    }

    @Override
    @Transactional(readOnly = true)
    public List<DeveloperResponseDTO> getAllDevelopers() {
        return developerRepository.findAll()
                .stream()
                .map(this::toResponse)
                .toList();
    }

    @Override
    @Transactional(readOnly = true)
    public DeveloperResponseDTO getDeveloperById(Long developerId) {
        Developer developer = findDeveloper(developerId);
        return toResponse(developer);
    }

    @Override
    @Transactional(readOnly = true)
    public List<DeveloperResponseDTO> getDevelopersBySkill(String skill) {
        if (skill == null || skill.isBlank()) {
            throw new InvalidRequestException("Query parameter 'skill' is required");
        }

        return developerRepository.findDevelopersBySkill(skill.trim())
                .stream()
                .map(this::toResponse)
                .toList();
    }

    @Override
    @Transactional
    public DeveloperResponseDTO createDeveloper(CreateDeveloperRequestDTO request) {
        if (request == null) {
            throw new InvalidRequestException("Request body is required");
        }

        validateRequiredFields(
                request.getName(),
                request.getEmail(),
                request.getPhoneNumber(),
                request.getBio(),
                request.getYearsOfExperience()
        );
        checkDuplicateEmail(request.getEmail(), null);
        checkDuplicatePhone(request.getPhoneNumber(), null);
        checkDuplicateGithub(request.getGitHubUrl(), null);
        checkDuplicateLinkedIn(request.getLinkedInUrl(), null);

        Developer developer = new Developer();
        applyFullUpdate(
                developer,
                request.getName(),
                request.getEmail(),
                request.getPhoneNumber(),
                request.getBio(),
                request.getCity(),
                request.getYearsOfExperience(),
                request.getGitHubUrl(),
                request.getLinkedInUrl(),
                skillResolver.resolve(request.getSkillIds())
        );

        return toResponse(developerRepository.saveAndFlush(developer));
    }

    @Override
    @Transactional
    public DeveloperResponseDTO replaceDeveloper(Long developerId, UpdateDeveloperRequestDTO request) {
        if (request == null) {
            throw new InvalidRequestException("Request body is required");
        }

        Developer developer = findDeveloper(developerId);

        validateRequiredFields(
                request.getName(),
                request.getEmail(),
                request.getPhoneNumber(),
                request.getBio(),
                request.getYearsOfExperience()
        );
        checkDuplicateEmail(request.getEmail(), developerId);
        checkDuplicatePhone(request.getPhoneNumber(), developerId);
        checkDuplicateGithub(request.getGitHubUrl(), developerId);
        checkDuplicateLinkedIn(request.getLinkedInUrl(), developerId);

        applyFullUpdate(
                developer,
                request.getName(),
                request.getEmail(),
                request.getPhoneNumber(),
                request.getBio(),
                request.getCity(),
                request.getYearsOfExperience(),
                request.getGitHubUrl(),
                request.getLinkedInUrl(),
                skillResolver.resolve(request.getSkillIds())
        );

        developer.markUpdated();
        return toResponse(developerRepository.saveAndFlush(developer));
    }

    @Override
    @Transactional
    public DeveloperResponseDTO patchDeveloper(Long developerId, PatchDeveloperRequestDTO request) {
        if (request == null) {
            throw new InvalidRequestException("Request body is required");
        }

        Developer developer = findDeveloper(developerId);

        if (request.getName() != null) {
            requireText(request.getName(), "name");
            developer.setName(request.getName());
        }
        if (request.getEmail() != null) {
            requireText(request.getEmail(), "email");
            checkDuplicateEmail(request.getEmail(), developerId);
            developer.setEmail(request.getEmail());
        }
        if (request.getPhoneNumber() != null) {
            requireText(request.getPhoneNumber(), "phoneNumber");
            checkDuplicatePhone(request.getPhoneNumber(), developerId);
            developer.setPhoneNumber(request.getPhoneNumber());
        }
        if (request.getBio() != null) {
            requireText(request.getBio(), "bio");
            developer.setBio(request.getBio());
        }
        if (request.getCity() != null) {
            developer.setCity(request.getCity());
        }
        if (request.getYearsOfExperience() != null) {
            requireValidYears(request.getYearsOfExperience());
            developer.setYearsOfExperience(request.getYearsOfExperience());
        }
        if (request.getGitHubUrl() != null) {
            String githubUrl = normalizeOptional(request.getGitHubUrl());
            checkDuplicateGithub(githubUrl, developerId);
            developer.setGithubInURL(githubUrl);
        }
        if (request.getLinkedInUrl() != null) {
            String linkedInUrl = normalizeOptional(request.getLinkedInUrl());
            checkDuplicateLinkedIn(linkedInUrl, developerId);
            developer.setLinkedInURL(linkedInUrl);
        }
        if (request.getSkillIds() != null) {
            developer.setSkills(skillResolver.resolve(request.getSkillIds()));
        }

        developer.markUpdated();
        return toResponse(developerRepository.saveAndFlush(developer));
    }

    // ------------------------------------------------------------------
    // Helpers
    // ------------------------------------------------------------------

    private Developer findDeveloper(Long developerId) {
        return developerRepository.findById(developerId)
                .orElseThrow(() -> new ResourceNotFoundException("Developer", developerId));
    }

    private void validateRequiredFields(String name,
                                        String email,
                                        String phoneNumber,
                                        String bio,
                                        Double yearsOfExperience) {
        requireText(name, "name");
        requireText(email, "email");
        requireText(phoneNumber, "phoneNumber");
        requireText(bio, "bio");
        requireValidYears(yearsOfExperience);
    }

    private void requireText(String value, String field) {
        if (value == null || value.isBlank()) {
            throw new InvalidRequestException("Field '" + field + "' is required and must not be blank");
        }
    }

    private void requireValidYears(Double yearsOfExperience) {
        if (yearsOfExperience == null) {
            throw new InvalidRequestException("Field 'yearsOfExperience' is required");
        }
        if (yearsOfExperience < 0) {
            throw new InvalidRequestException("Field 'yearsOfExperience' must not be negative");
        }
    }

    private void checkDuplicateEmail(String email, Long currentDeveloperId) {
        developerRepository.findByEmail(email).ifPresent(existing -> {
            if (currentDeveloperId == null
                    || !existing.getDeveloperId().equals(currentDeveloperId)) {
                throw new DuplicateResourceException(
                        "A developer with email '" + email + "' already exists");
            }
        });
    }

    private void checkDuplicatePhone(String phoneNumber, Long currentDeveloperId) {
        developerRepository.findByPhoneNumber(phoneNumber).ifPresent(existing -> {
            if (currentDeveloperId == null
                    || !existing.getDeveloperId().equals(currentDeveloperId)) {
                throw new DuplicateResourceException(
                        "A developer with phone number '" + phoneNumber + "' already exists");
            }
        });
    }

    private void checkDuplicateGithub(String githubUrl, Long currentDeveloperId) {
        String normalized = normalizeOptional(githubUrl);
        if (normalized == null) {
            return;
        }
        developerRepository.findByGithubUrl(normalized).ifPresent(existing -> {
            if (currentDeveloperId == null
                    || !existing.getDeveloperId().equals(currentDeveloperId)) {
                throw new DuplicateResourceException(
                        "A developer with GitHub URL '" + normalized + "' already exists");
            }
        });
    }

    private void checkDuplicateLinkedIn(String linkedInUrl, Long currentDeveloperId) {
        String normalized = normalizeOptional(linkedInUrl);
        if (normalized == null) {
            return;
        }
        developerRepository.findByLinkedInUrl(normalized).ifPresent(existing -> {
            if (currentDeveloperId == null
                    || !existing.getDeveloperId().equals(currentDeveloperId)) {
                throw new DuplicateResourceException(
                        "A developer with LinkedIn URL '" + normalized + "' already exists");
            }
        });
    }

    /**
     * Optional URL fields are stored as null when the client sends an empty or
     * blank string. This keeps unique URL columns meaningful and lets PATCH
     * clear a URL by sending "" (an explicit JSON null means "no change").
     */
    private String normalizeOptional(String value) {
        return (value == null || value.isBlank()) ? null : value.trim();
    }

    private void applyFullUpdate(Developer developer,
                                 String name,
                                 String email,
                                 String phoneNumber,
                                 String bio,
                                 String city,
                                 Double yearsOfExperience,
                                 String gitHubUrl,
                                 String linkedInUrl,
                                 List<Skill> skills) {
        developer.setName(name);
        developer.setEmail(email);
        developer.setPhoneNumber(phoneNumber);
        developer.setBio(bio);
        developer.setCity(city);
        developer.setYearsOfExperience(yearsOfExperience);
        developer.setGithubInURL(normalizeOptional(gitHubUrl));
        developer.setLinkedInURL(normalizeOptional(linkedInUrl));
        developer.setSkills(skills);
    }

    private DeveloperResponseDTO toResponse(Developer developer) {
        DeveloperResponseDTO dto = new DeveloperResponseDTO();
        dto.setDeveloperId(developer.getDeveloperId());
        dto.setName(developer.getName());
        dto.setEmail(developer.getEmail());
        dto.setPhoneNumber(developer.getPhoneNumber());
        dto.setBio(developer.getBio());
        dto.setCity(developer.getCity());
        dto.setYearsOfExperience(developer.getYearsOfExperience());
        dto.setGitHubUrl(developer.getGithubInURL());
        dto.setLinkedInUrl(developer.getLinkedInURL());
        dto.setSkills(toSkillResponses(developer.getSkills()));
        dto.setCreatedAt(developer.getCreatedAt());
        dto.setUpdatedAt(developer.getUpdatedAt());
        return dto;
    }

    private List<SkillResponseDTO> toSkillResponses(List<Skill> skills) {
        if (skills == null || skills.isEmpty()) {
            return List.of();
        }
        return skills.stream()
                .map(skill -> new SkillResponseDTO(
                        skill.getSkillId(),
                        skill.getName(),
                        skill.getCategory()))
                .toList();
    }
}
