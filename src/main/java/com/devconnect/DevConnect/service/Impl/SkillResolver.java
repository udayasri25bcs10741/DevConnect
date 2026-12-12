package com.devconnect.DevConnect.service.Impl;

import com.devconnect.DevConnect.exception.InvalidRequestException;
import com.devconnect.DevConnect.model.Skill;
import com.devconnect.DevConnect.repository.SkillRepository;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Resolves client-supplied skill IDs into managed Skill entities. Used by both
 * DeveloperServiceImpl and ProjectServiceImpl so relationship resolution stays
 * in one place.
 */
@Component
public class SkillResolver {

    private final SkillRepository skillRepository;

    public SkillResolver(SkillRepository skillRepository) {
        this.skillRepository = skillRepository;
    }

    /**
     * @param skillIds IDs supplied by the client; null is treated as an empty list
     * @return managed Skill entities in the same order as the supplied IDs
     * @throws InvalidRequestException if the list contains null or an unknown ID
     */
    public List<Skill> resolve(List<Long> skillIds) {
        if (skillIds == null || skillIds.isEmpty()) {
            return new ArrayList<>();
        }

        Set<Long> uniqueIds = new LinkedHashSet<>();
        for (Long id : skillIds) {
            if (id == null) {
                throw new InvalidRequestException("skillIds must not contain null values");
            }
            uniqueIds.add(id);
        }

        List<Skill> found = skillRepository.findAllById(uniqueIds);
        Map<Long, Skill> byId = new LinkedHashMap<>();
        for (Skill skill : found) {
            byId.put(skill.getSkillId(), skill);
        }

        List<Skill> ordered = new ArrayList<>();
        for (Long id : uniqueIds) {
            Skill skill = byId.get(id);
            if (skill == null) {
                throw new InvalidRequestException("Unknown skill id: " + id);
            }
            ordered.add(skill);
        }
        return ordered;
    }
}
