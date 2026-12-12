package com.devconnect.DevConnect.service;

import com.devconnect.DevConnect.dto.skill.SkillRequestDTO;
import com.devconnect.DevConnect.dto.skill.SkillResponseDTO;

import java.util.List;

/**
 * Small supporting service so skills can be created/discovered through the API.
 * Developer and Project requests reference skills by ID, so this module makes
 * the API self-contained.
 */
public interface SkillService {

    List<SkillResponseDTO> getAllSkills();

    SkillResponseDTO getSkillById(Long skillId);

    SkillResponseDTO createSkill(SkillRequestDTO request);
}
