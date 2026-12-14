package com.samad.skillMapr_api.models;

import jakarta.persistence.*;
import lombok.*;
import java.time.LocalDateTime;

@Entity
@Table(name = "cr_profiles")
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class CRProfile {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "user_id", nullable = false)
    private User user;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "project_id", nullable = false)
    private Project project;

    @Column(columnDefinition = "TEXT")
    private String content;

    @Column(name = "created_at", updatable = false)
    private LocalDateTime createdAt;

    @Column(name = "updated_at")
    private LocalDateTime updatedAt;

    @PrePersist
    protected void onCreate() {
        createdAt = LocalDateTime.now();
        updatedAt = LocalDateTime.now();
    }

    @PreUpdate
    protected void onUpdate() {
        updatedAt = LocalDateTime.now();
    }

    // Index composite pour optimiser les requêtes
    @Table(indexes = {
        @Index(name = "idx_user_project", columnList = "user_id, project_id"),
        @Index(name = "idx_project", columnList = "project_id"),
        @Index(name = "idx_user", columnList = "user_id")
    })
    public static class CRProfileIndexes {}
}