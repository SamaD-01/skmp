package com.samad.skillMapr_api.models;

import jakarta.persistence.*;
import lombok.*;

import java.time.LocalDate;
import java.time.LocalDateTime;

import java.util.HashMap;
import java.util.Map;

/**
 * A learning path assigned to one collaborator. Progress = completed steps / total steps.
 * Completing a path does not change skill validation status (approved product decision).
 */
@Entity
@Table(name = "learning_assignments")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class LearningAssignment {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "path_id")
    private LearningPath path;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "user_id")
    private User user;

    @Column(name = "due_date")
    private LocalDate dueDate;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "assigned_by")
    private User assignedBy;

    @Column(name = "assigned_at", nullable = false, updatable = false)
    private LocalDateTime assignedAt;

    @Column(name = "completed_at")
    private LocalDateTime completedAt;

    /** step id -> completion time. */
    @ElementCollection
    @CollectionTable(name = "learning_step_completions", joinColumns = @JoinColumn(name = "assignment_id"))
    @MapKeyColumn(name = "step_id")
    @Column(name = "completed_at", nullable = false)
    @Builder.Default
    private Map<Long, LocalDateTime> completedSteps = new HashMap<>();

    @PrePersist
    protected void onCreate() {
        assignedAt = LocalDateTime.now();
    }
}
