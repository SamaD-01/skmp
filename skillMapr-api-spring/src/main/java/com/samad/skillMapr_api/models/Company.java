package com.samad.skillMapr_api.models;

import java.time.LocalDateTime;
import java.util.List;

import jakarta.persistence.*;
import lombok.*;

/**
 * A company is a tenant. It is NOT a login: every person (including company
 * administrators) authenticates with an individual {@link User} account.
 */
@Entity
@Table(name = "companies")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class Company {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, length = 100)
    private String name;

    /** Company contact email (not a login identifier). */
    @Column(nullable = false)
    private String email;

    private String phone;

    @Column(length = 500)
    private String address;

    private String website;

    @Column(length = 1000)
    private String description;

    @Column(length = 500)
    private String logo;

    private String contactPerson;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    @Builder.Default
    private CompanyStatus status = CompanyStatus.ACTIVE;

    @Column(name = "created_at", nullable = false, updatable = false)
    private LocalDateTime createdAt;

    @Column(name = "updated_at", nullable = false)
    private LocalDateTime updatedAt;

    /** Set when the company is archived (companies are never hard-deleted). */
    @Column(name = "archived_at")
    private LocalDateTime archivedAt;

    // No cascade: companies are archived, never deleted, so tenant data cannot be wiped by accident.
    @OneToMany(mappedBy = "company", fetch = FetchType.LAZY)
    private List<User> employees;

    @OneToMany(mappedBy = "company", fetch = FetchType.LAZY)
    private List<Project> projects;

    @PrePersist
    protected void onCreate() {
        createdAt = LocalDateTime.now();
        updatedAt = createdAt;
    }

    @PreUpdate
    protected void onUpdate() {
        updatedAt = LocalDateTime.now();
    }

    public boolean isActive() {
        return status == CompanyStatus.ACTIVE;
    }

    public enum CompanyStatus {
        ACTIVE, INACTIVE, ARCHIVED
    }
}
