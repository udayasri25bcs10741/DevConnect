package com.devconnect.DevConnect.service;

import com.devconnect.DevConnect.dto.developer.CreateDeveloperRequestDTO;
import com.devconnect.DevConnect.dto.developer.DeveloperResponseDTO;
import com.devconnect.DevConnect.dto.developer.PatchDeveloperRequestDTO;
import com.devconnect.DevConnect.dto.developer.UpdateDeveloperRequestDTO;

import java.util.List;

/**
 * Developer module service contract. All methods work with DTOs at the boundary
 * and entities inside the service/persistence layers.
 */
public interface DeveloperService {

    List<DeveloperResponseDTO> getAllDevelopers();

    DeveloperResponseDTO getDeveloperById(Long developerId);

    List<DeveloperResponseDTO> getDevelopersBySkill(String skill);

    DeveloperResponseDTO createDeveloper(CreateDeveloperRequestDTO request);

    DeveloperResponseDTO replaceDeveloper(Long developerId, UpdateDeveloperRequestDTO request);

    DeveloperResponseDTO patchDeveloper(Long developerId, PatchDeveloperRequestDTO request);
}
