package com.devconnect.DevConnect.dto.skill;

/**
 * Request body for POST /api/v1/skills.
 */
public class SkillRequestDTO {

    private String name;
    private String category;

    public SkillRequestDTO() {
    }

    public SkillRequestDTO(String name, String category) {
        this.name = name;
        this.category = category;
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public String getCategory() {
        return category;
    }

    public void setCategory(String category) {
        this.category = category;
    }
}
