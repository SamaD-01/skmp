package com.samad.skillMapr_api.repositories;

import java.util.List;
import java.util.Optional;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import com.samad.skillMapr_api.models.Project;

@Repository
public interface ProjectRepository extends JpaRepository<Project, Long> {

    // Trouver tous les projets d'une entreprise avec pagination
    Page<Project> findByCompanyId(Long companyId, Pageable pageable);

    // Trouver un projet par ID et entreprise
    Optional<Project> findByIdAndCompanyId(Long id, Long companyId);

    // Recherche de projets par nom dans une entreprise
    Page<Project> findByCompanyIdAndNameContainingIgnoreCase(
        Long companyId, String name, Pageable pageable);

    // Trouver tous les projets d'une entreprise (sans pagination)
    List<Project> findByCompanyId(Long companyId);

    // Compter le nombre de projets d'une entreprise
    long countByCompanyId(Long companyId);

    // Trouver les projets qui requièrent une compétence spécifique
    @Query("SELECT p FROM Project p JOIN p.requiredSkills s WHERE s.id = :skillId")
    List<Project> findProjectsByRequiredSkillId(@Param("skillId") Long skillId);

    // Trouver les projets d'une entreprise qui requièrent une compétence spécifique
    @Query("SELECT p FROM Project p JOIN p.requiredSkills s WHERE p.company.id = :companyId AND s.id = :skillId")
    List<Project> findByCompanyIdAndRequiredSkillId(
        @Param("companyId") Long companyId, 
        @Param("skillId") Long skillId);

    // Recherche avancée dans le nom et la description
    @Query("SELECT p FROM Project p WHERE p.company.id = :companyId AND " +
           "(LOWER(p.name) LIKE LOWER(CONCAT('%', :query, '%')) OR " +
           "LOWER(p.description) LIKE LOWER(CONCAT('%', :query, '%')))")
    Page<Project> searchProjectsByCompanyId(
        @Param("companyId") Long companyId, 
        @Param("query") String query, 
        Pageable pageable);
}