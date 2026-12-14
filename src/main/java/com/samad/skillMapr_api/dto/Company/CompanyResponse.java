package com.samad.skillMapr_api.dto.Company;

import java.time.LocalDateTime;

import com.samad.skillMapr_api.models.Company;

import lombok.Builder;
import lombok.Data;

@Data
@Builder
public class CompanyResponse {
    private String id;
    private String name;
    private String email;
    private String loginEmail;
    private String phone;
    private String address;
    private String website;
    private String description;
    private String logo;
    private String contactPerson;
    private String status;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;

    public static CompanyResponse fromEntity(Company company) {
        return CompanyResponse.builder()
            .id(company.getId().toString())
            .name(company.getName())
            .email(company.getEmail())
            .loginEmail(company.getLoginEmail())
            .phone(company.getPhone())
            .address(company.getAddress())
            .website(company.getWebsite())
            .description(company.getDescription())
            .logo(company.getLogo())
            .contactPerson(company.getContactPerson())
            .status(company.getStatus().name().toLowerCase())
            .createdAt(company.getCreatedAt())
            .updatedAt(company.getUpdatedAt())
            .build();
    }
}
