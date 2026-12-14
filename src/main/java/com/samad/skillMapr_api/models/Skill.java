package com.samad.skillMapr_api.models;

import java.util.List;
import lombok.*;
import jakarta.persistence.*;

@Entity
@Table(name = "skills")
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class Skill {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false)
    private String name;
    
    @Column(columnDefinition = "TEXT")
    private String description;
    
    private String category;

    @OneToMany(mappedBy = "skill", cascade = CascadeType.ALL, fetch = FetchType.LAZY)
    private List<Experience> experiences;

    // Nouvelle relation avec UserSkill pour gérer les skills des utilisateurs
    @OneToMany(mappedBy = "skill", cascade = CascadeType.ALL, fetch = FetchType.LAZY)
    private List<UserSkill> userSkills;

    // Relation Many-to-Many avec les projets (skills requis)
    @ManyToMany(mappedBy = "requiredSkills", fetch = FetchType.LAZY)
    private List<Project> projects;
}