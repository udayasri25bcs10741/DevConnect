package com.devconnect.DevConnect.dto.developer;

import java.util.List;

/**
 * Request body for PATCH /api/v1/developers/{id}.
 *
 * <p>Partial-update rules:</p>
 * <ul>
 *   <li>Omitted fields stay unchanged.</li>
 *   <li>Because this is a plain DTO, Jackson maps an explicit JSON {@code null}
 *       to the same null value as an omitted field. Therefore {@code null} is
 *       treated as "no change" for every field. Nullable fields (city, gitHubUrl,
 *       linkedInUrl) can be cleared with PUT, not with PATCH.</li>
 *   <li>{@code skillIds == null} leaves the skill set unchanged; an empty list
 *       clears it; a non-empty list replaces it.</li>
 * </ul>
 */
public class PatchDeveloperRequestDTO {

    private String name;
    private String email;
    private String phoneNumber;
    private String bio;
    private String city;
    private Double yearsOfExperience;
    private String gitHubUrl;
    private String linkedInUrl;
    private List<Long> skillIds;

    public PatchDeveloperRequestDTO() {
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public String getEmail() {
        return email;
    }

    public void setEmail(String email) {
        this.email = email;
    }

    public String getPhoneNumber() {
        return phoneNumber;
    }

    public void setPhoneNumber(String phoneNumber) {
        this.phoneNumber = phoneNumber;
    }

    public String getBio() {
        return bio;
    }

    public void setBio(String bio) {
        this.bio = bio;
    }

    public String getCity() {
        return city;
    }

    public void setCity(String city) {
        this.city = city;
    }

    public Double getYearsOfExperience() {
        return yearsOfExperience;
    }

    public void setYearsOfExperience(Double yearsOfExperience) {
        this.yearsOfExperience = yearsOfExperience;
    }

    public String getGitHubUrl() {
        return gitHubUrl;
    }

    public void setGitHubUrl(String gitHubUrl) {
        this.gitHubUrl = gitHubUrl;
    }

    public String getLinkedInUrl() {
        return linkedInUrl;
    }

    public void setLinkedInUrl(String linkedInUrl) {
        this.linkedInUrl = linkedInUrl;
    }

    public List<Long> getSkillIds() {
        return skillIds;
    }

    public void setSkillIds(List<Long> skillIds) {
        this.skillIds = skillIds;
    }
}
