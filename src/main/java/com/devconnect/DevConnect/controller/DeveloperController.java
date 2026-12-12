package com.devconnect.DevConnect.controller;

import com.devconnect.DevConnect.dto.developer.CreateDeveloperRequestDTO;
import com.devconnect.DevConnect.dto.developer.DeveloperResponseDTO;
import com.devconnect.DevConnect.dto.developer.PatchDeveloperRequestDTO;
import com.devconnect.DevConnect.dto.developer.UpdateDeveloperRequestDTO;
import com.devconnect.DevConnect.service.DeveloperService;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/v1/developers")
public class DeveloperController {

    private final DeveloperService developerService;

    public DeveloperController(DeveloperService developerService) {
        this.developerService = developerService;
    }

    /**
     * GET /api/v1/developers
     * Returns 200 with an empty list when no developers exist.
     */
    @GetMapping
    public ResponseEntity<List<DeveloperResponseDTO>> getAllDevelopers() {
        return ResponseEntity.ok(developerService.getAllDevelopers());
    }

    /**
     * GET /api/v1/developers/search?skill=Java
     * Case-insensitive exact skill match. Returns an empty list when nothing
     * matches.
     */
    @GetMapping("/search")
    public ResponseEntity<List<DeveloperResponseDTO>> getDevelopersBySkill(
            @RequestParam String skill) {
        return ResponseEntity.ok(developerService.getDevelopersBySkill(skill));
    }

    /**
     * GET /api/v1/developers/{id}
     * Returns 404 when the developer does not exist.
     */
    @GetMapping("/{id}")
    public ResponseEntity<DeveloperResponseDTO> getDeveloperById(@PathVariable Long id) {
        return ResponseEntity.ok(developerService.getDeveloperById(id));
    }

    /**
     * POST /api/v1/developers
     * Returns 201 Created, or 409 Conflict on duplicate email/phone.
     */
    @PostMapping
    public ResponseEntity<DeveloperResponseDTO> createDeveloper(
            @RequestBody CreateDeveloperRequestDTO request) {
        DeveloperResponseDTO created = developerService.createDeveloper(request);
        return ResponseEntity.status(HttpStatus.CREATED).body(created);
    }

    /**
     * PUT /api/v1/developers/{id}
     * Full replacement. Returns 404 for an unknown ID and 409 for a duplicate
     * email/phone belonging to another developer.
     */
    @PutMapping("/{id}")
    public ResponseEntity<DeveloperResponseDTO> replaceDeveloper(
            @PathVariable Long id,
            @RequestBody UpdateDeveloperRequestDTO request) {
        return ResponseEntity.ok(developerService.replaceDeveloper(id, request));
    }

    /**
     * PATCH /api/v1/developers/{id}
     * Omitted fields stay unchanged. Returns 404/409 under the same rules as PUT.
     */
    @PatchMapping("/{id}")
    public ResponseEntity<DeveloperResponseDTO> patchDeveloper(
            @PathVariable Long id,
            @RequestBody PatchDeveloperRequestDTO request) {
        return ResponseEntity.ok(developerService.patchDeveloper(id, request));
    }
}
