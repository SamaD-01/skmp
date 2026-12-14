package com.samad.skillMapr_api.models;

import jakarta.persistence.*;
import lombok.*;

/** Global skill catalogue entry. Deleting a skill in use is refused by the service (no cascade to user data). */
@Entity
@Table(name = "skills")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class Skill {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, unique = true, length = 100)
    private String name;

    @Column(columnDefinition = "TEXT")
    private String description;

    @Column(length = 100)
    private String category;
}
