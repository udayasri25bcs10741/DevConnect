package com.devconnect.DevConnect.service.Impl;

import com.devconnect.DevConnect.dto.skill.SkillRequestDTO;
import com.devconnect.DevConnect.dto.skill.SkillResponseDTO;
import com.devconnect.DevConnect.exception.DuplicateResourceException;
import com.devconnect.DevConnect.exception.InvalidRequestException;
import com.devconnect.DevConnect.exception.ResourceNotFoundException;
import com.devconnect.DevConnect.model.Skill;
import com.devconnect.DevConnect.repository.SkillRepository;
import com.devconnect.DevConnect.service.SkillService;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
public class SkillServiceImpl implements SkillService {

    private final SkillRepository skillRepository;

    public SkillServiceImpl(SkillRepository skillRepository) {
        this.skillRepository = skillRepository;
    }

    @Override
    @Transactional(readOnly = true)
    public List<SkillResponseDTO> getAllSkills() {
        return skillRepository.findAll()
                .stream()
                .map(this::toResponse)
                .toList();
    }

    @Override
    @Transactional(readOnly = true)
    public SkillResponseDTO getSkillById(Long skillId) {
        return toResponse(findSkill(skillId));
    }

    @Override
    @Transactional
    public SkillResponseDTO createSkill(SkillRequestDTO request) {
        if (request == null) {
            throw new InvalidRequestException("Request body is required");
        }
        requireText(request.getName(), "name");
        requireText(request.getCategory(), "category");

        String name = request.getName().trim();
        if (skillRepository.existsByNameIgnoreCase(name)) {
            throw new DuplicateResourceException("A skill named '" + name + "' already exists");
        }

        Skill skill = new Skill(name, request.getCategory().trim());
        return toResponse(skillRepository.save(skill));
    }

    private Skill findSkill(Long skillId) {
        return skillRepository.findById(skillId)
                .orElseThrow(() -> new ResourceNotFoundException("Skill", skillId));
    }

    private void requireText(String value, String field) {
        if (value == null || value.isBlank()) {
            throw new InvalidRequestException("Field '" + field + "' is required and must not be blank");
        }
    }

    private SkillResponseDTO toResponse(Skill skill) {
        return new SkillResponseDTO(skill.getSkillId(), skill.getName(), skill.getCategory());
    }
}
