package com.devconnect.DevConnect.service.Impl;

import com.devconnect.DevConnect.dto.developer.DeveloperSummaryDTO;
import com.devconnect.DevConnect.dto.project.CreateProjectRequestDTO;
import com.devconnect.DevConnect.dto.project.PatchProjectRequestDTO;
import com.devconnect.DevConnect.dto.project.ProjectResponseDTO;
import com.devconnect.DevConnect.dto.project.UpdateProjectRequestDTO;
import com.devconnect.DevConnect.dto.skill.SkillResponseDTO;
import com.devconnect.DevConnect.exception.InvalidRequestException;
import com.devconnect.DevConnect.exception.ResourceNotFoundException;
import com.devconnect.DevConnect.model.Developer;
import com.devconnect.DevConnect.model.Project;
import com.devconnect.DevConnect.model.ProjectStatus;
import com.devconnect.DevConnect.model.Skill;
import com.devconnect.DevConnect.repository.DeveloperRepository;
import com.devconnect.DevConnect.repository.ProjectRepository;
import com.devconnect.DevConnect.service.ProjectService;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
public class ProjectServiceImpl implements ProjectService {

    private final ProjectRepository projectRepository;
    private final DeveloperRepository developerRepository;
    private final SkillResolver skillResolver;

    public ProjectServiceImpl(ProjectRepository projectRepository,
                              DeveloperRepository developerRepository,
                              SkillResolver skillResolver) {
        this.projectRepository = projectRepository;
        this.developerRepository = developerRepository;
        this.skillResolver = skillResolver;
    }

    @Override
    @Transactional(readOnly = true)
    public List<ProjectResponseDTO> getAllProjects() {
        return projectRepository.findAll()
                .stream()
                .map(this::toResponse)
                .toList();
    }

    @Override
    @Transactional(readOnly = true)
    public ProjectResponseDTO getProjectById(Long projectId) {
        return toResponse(findProject(projectId));
    }

    @Override
    @Transactional(readOnly = true)
    public List<ProjectResponseDTO> getProjectsBySkill(String skill) {
        if (skill == null || skill.isBlank()) {
            throw new InvalidRequestException("Query parameter 'skill' is required");
        }

        return projectRepository.findProjectsBySkill(skill.trim())
                .stream()
                .map(this::toResponse)
                .toList();
    }

    @Override
    @Transactional(readOnly = true)
    public List<ProjectResponseDTO> getProjectsByDeveloperId(Long developerId) {
        if (developerId == null || !developerRepository.existsById(developerId)) {
            throw new ResourceNotFoundException("Developer", developerId);
        }

        return projectRepository.findByOwner_DeveloperId(developerId)
                .stream()
                .map(this::toResponse)
                .toList();
    }

    @Override
    @Transactional
    public ProjectResponseDTO createProject(CreateProjectRequestDTO request) {
        if (request == null) {
            throw new InvalidRequestException("Request body is required");
        }

        requireText(request.getTitle(), "title");
        requireText(request.getDescription(), "description");
        Developer owner = resolveOwner(request.getOwnerId());

        Project project = new Project();
        project.setTitle(request.getTitle());
        project.setDescription(request.getDescription());
        project.setStatus(request.getStatus() == null ? ProjectStatus.OPEN : request.getStatus());
        project.setOwner(owner);
        project.setTechStack(skillResolver.resolve(request.getSkillIds()));

        return toResponse(projectRepository.saveAndFlush(project));
    }

    @Override
    @Transactional
    public ProjectResponseDTO replaceProject(Long projectId, UpdateProjectRequestDTO request) {
        if (request == null) {
            throw new InvalidRequestException("Request body is required");
        }

        Project project = findProject(projectId);
        requireText(request.getTitle(), "title");
        requireText(request.getDescription(), "description");
        Developer owner = resolveOwner(request.getOwnerId());

        project.setTitle(request.getTitle());
        project.setDescription(request.getDescription());
        project.setStatus(request.getStatus() == null ? ProjectStatus.OPEN : request.getStatus());
        project.setOwner(owner);
        project.setTechStack(skillResolver.resolve(request.getSkillIds()));

        project.markUpdated();
        return toResponse(projectRepository.saveAndFlush(project));
    }

    @Override
    @Transactional
    public ProjectResponseDTO patchProject(Long projectId, PatchProjectRequestDTO request) {
        if (request == null) {
            throw new InvalidRequestException("Request body is required");
        }

        Project project = findProject(projectId);

        if (request.getTitle() != null) {
            requireText(request.getTitle(), "title");
            project.setTitle(request.getTitle());
        }
        if (request.getDescription() != null) {
            requireText(request.getDescription(), "description");
            project.setDescription(request.getDescription());
        }
        if (request.getStatus() != null) {
            project.setStatus(request.getStatus());
        }
        if (request.getOwnerId() != null) {
            project.setOwner(resolveOwner(request.getOwnerId()));
        }
        if (request.getSkillIds() != null) {
            project.setTechStack(skillResolver.resolve(request.getSkillIds()));
        }

        project.markUpdated();
        return toResponse(projectRepository.saveAndFlush(project));
    }

    // ------------------------------------------------------------------
    // Helpers
    // ------------------------------------------------------------------

    private Project findProject(Long projectId) {
        return projectRepository.findById(projectId)
                .orElseThrow(() -> new ResourceNotFoundException("Project", projectId));
    }

    private Developer resolveOwner(Long ownerId) {
        if (ownerId == null) {
            throw new InvalidRequestException("Field 'ownerId' is required");
        }
        return developerRepository.findById(ownerId)
                .orElseThrow(() -> new ResourceNotFoundException("Developer", ownerId));
    }

    private void requireText(String value, String field) {
        if (value == null || value.isBlank()) {
            throw new InvalidRequestException("Field '" + field + "' is required and must not be blank");
        }
    }

    private ProjectResponseDTO toResponse(Project project) {
        ProjectResponseDTO dto = new ProjectResponseDTO();
        dto.setProjectId(project.getProjectId());
        dto.setTitle(project.getTitle());
        dto.setDescription(project.getDescription());
        dto.setStatus(project.getStatus());

        Developer owner = project.getOwner();
        if (owner != null) {
            dto.setOwner(new DeveloperSummaryDTO(owner.getDeveloperId(), owner.getName()));
        }

        dto.setSkills(toSkillResponses(project.getTechStack()));
        dto.setCreatedAt(project.getCreatedAt());
        dto.setUpdatedAt(project.getUpdatedAt());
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
