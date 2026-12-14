package com.samad.skillMapr_api.controllers.api;

import java.util.List;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.bind.annotation.*;

import com.samad.skillMapr_api.models.Company;
import com.samad.skillMapr_api.models.User;
import com.samad.skillMapr_api.repositories.CompanyRepository;
import com.samad.skillMapr_api.repositories.UserRepository;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.media.ArraySchema;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;

@RestController
@RequestMapping("/api/users")
@Tag(name = "User Management", description = "API for managing users in the system")
@SecurityRequirement(name = "bearerAuth")
public class UserController {

    @Autowired
    private UserRepository userRepository;
    
    @Autowired
    private CompanyRepository companyRepository;

    @GetMapping
    @PreAuthorize("hasRole('SUPER_ADMIN') or hasRole('COMPANY_ADMIN')")
    @Operation(
        summary = "Get all users",
        description = "Retrieves users. Super Admin sees all users, Company Admin sees only their company's users."
    )
    @ApiResponses(value = {
        @ApiResponse(
            responseCode = "200",
            description = "Successfully retrieved users",
            content = @Content(
                mediaType = "application/json",
                array = @ArraySchema(schema = @Schema(implementation = User.class))
            )
        ),
        @ApiResponse(
            responseCode = "403",
            description = "Access denied - Admin role required",
            content = @Content
        ),
        @ApiResponse(
            responseCode = "401",
            description = "Unauthorized - Authentication required",
            content = @Content
        )
    })
    public ResponseEntity<List<User>> getAll(
        @Parameter(description = "Page number (0-based)", example = "0")
        @RequestParam(defaultValue = "0") int page,
        @Parameter(description = "Page size", example = "10")
        @RequestParam(defaultValue = "10") int size
    ) {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        
        if (auth.getAuthorities().stream().anyMatch(a -> a.getAuthority().equals("ROLE_SUPER_ADMIN"))) {
            // Super Admin sees all users
            Pageable pageable = PageRequest.of(page, size);
            Page<User> users = userRepository.findAll(pageable);
            return ResponseEntity.ok(users.getContent());
        } else if (auth.getAuthorities().stream().anyMatch(a -> a.getAuthority().equals("ROLE_COMPANY_ADMIN"))) {
            // Company Admin sees only their company's users
            String companyEmail = auth.getName();
            Company company = companyRepository.findByLoginEmail(companyEmail)
                .orElseThrow(() -> new RuntimeException("Company not found"));
            
            Pageable pageable = PageRequest.of(page, size);
            Page<User> users = userRepository.findByCompany(company, pageable);
            return ResponseEntity.ok(users.getContent());
        }
        
        return ResponseEntity.status(403).build();
    }

    @PostMapping
    @PreAuthorize("hasRole('SUPER_ADMIN') or hasRole('COMPANY_ADMIN')")
    @Operation(
        summary = "Create a new user",
        description = "Creates a new user account. Company Admin can only create users for their company."
    )
    @ApiResponses(value = {
        @ApiResponse(
            responseCode = "200",
            description = "User created successfully",
            content = @Content(
                mediaType = "application/json",
                schema = @Schema(implementation = User.class)
            )
        ),
        @ApiResponse(
            responseCode = "400",
            description = "Invalid user data provided",
            content = @Content
        ),
        @ApiResponse(
            responseCode = "409",
            description = "User with this email already exists",
            content = @Content
        ),
        @ApiResponse(
            responseCode = "403",
            description = "Access denied - Admin role required",
            content = @Content
        )
    })
    public ResponseEntity<User> create(
        @Parameter(description = "User data for creating new user", required = true)
        @Valid @RequestBody User user
    ) {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        
        // If Company Admin, ensure user is assigned to their company
        if (auth.getAuthorities().stream().anyMatch(a -> a.getAuthority().equals("ROLE_COMPANY_ADMIN"))) {
            String companyEmail = auth.getName();
            Company company = companyRepository.findByLoginEmail(companyEmail)
                .orElseThrow(() -> new RuntimeException("Company not found"));
            user.setCompany(company);
        }
        
        User savedUser = userRepository.save(user);
        return ResponseEntity.ok(savedUser);
    }

    @GetMapping("/{id}")
    @PreAuthorize("hasRole('SUPER_ADMIN') or hasRole('COMPANY_ADMIN') or hasRole('USER')")
    @Operation(
        summary = "Get user by ID",
        description = "Retrieves a specific user by their unique identifier. Company Admin can only access their company's users."
    )
    @ApiResponses(value = {
        @ApiResponse(
            responseCode = "200",
            description = "User found and returned successfully",
            content = @Content(
                mediaType = "application/json",
                schema = @Schema(implementation = User.class)
            )
        ),
        @ApiResponse(
            responseCode = "404",
            description = "User not found with the provided ID",
            content = @Content
        ),
        @ApiResponse(
            responseCode = "403",
            description = "Access denied - Cannot access this user",
            content = @Content
        ),
        @ApiResponse(
            responseCode = "401",
            description = "Unauthorized - Authentication required",
            content = @Content
        )
    })
    public ResponseEntity<User> getById(
        @Parameter(description = "User ID", required = true, example = "1")
        @PathVariable Long id
    ) {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        User user = userRepository.findById(id).orElse(null);
        
        if (user == null) {
            return ResponseEntity.notFound().build();
        }
        
        // Super Admin can access any user
        if (auth.getAuthorities().stream().anyMatch(a -> a.getAuthority().equals("ROLE_SUPER_ADMIN"))) {
            return ResponseEntity.ok(user);
        }
        
        // Company Admin can only access users from their company
        if (auth.getAuthorities().stream().anyMatch(a -> a.getAuthority().equals("ROLE_COMPANY_ADMIN"))) {
            String companyEmail = auth.getName();
            Company company = companyRepository.findByLoginEmail(companyEmail)
                .orElseThrow(() -> new RuntimeException("Company not found"));
            
            if (user.getCompany() != null && user.getCompany().getId().equals(company.getId())) {
                return ResponseEntity.ok(user);
            }
            return ResponseEntity.status(403).build();
        }
        
        // Regular users can only access their own profile
        if (auth.getAuthorities().stream().anyMatch(a -> a.getAuthority().equals("ROLE_USER"))) {
            String userEmail = auth.getName();
            if (user.getEmail().equals(userEmail)) {
                return ResponseEntity.ok(user);
            }
            return ResponseEntity.status(403).build();
        }
        
        return ResponseEntity.status(403).build();
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasRole('SUPER_ADMIN') or hasRole('COMPANY_ADMIN')")
    @Operation(
        summary = "Update user",
        description = "Updates user information. Company Admin can only update users from their company."
    )
    @ApiResponses(value = {
        @ApiResponse(
            responseCode = "200",
            description = "User updated successfully",
            content = @Content(
                mediaType = "application/json",
                schema = @Schema(implementation = User.class)
            )
        ),
        @ApiResponse(
            responseCode = "404",
            description = "User not found with the provided ID",
            content = @Content
        ),
        @ApiResponse(
            responseCode = "403",
            description = "Access denied - Cannot update this user",
            content = @Content
        ),
        @ApiResponse(
            responseCode = "400",
            description = "Invalid user data provided",
            content = @Content
        )
    })
    public ResponseEntity<User> update(
        @Parameter(description = "User ID to update", required = true, example = "1")
        @PathVariable Long id,
        @Parameter(description = "Updated user data", required = true)
        @Valid @RequestBody User updatedUser
    ) {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        User existingUser = userRepository.findById(id).orElse(null);
        
        if (existingUser == null) {
            return ResponseEntity.notFound().build();
        }
        
        // Company Admin can only update users from their company
        if (auth.getAuthorities().stream().anyMatch(a -> a.getAuthority().equals("ROLE_COMPANY_ADMIN"))) {
            String companyEmail = auth.getName();
            Company company = companyRepository.findByLoginEmail(companyEmail)
                .orElseThrow(() -> new RuntimeException("Company not found"));
            
            if (existingUser.getCompany() == null || !existingUser.getCompany().getId().equals(company.getId())) {
                return ResponseEntity.status(403).build();
            }
            
            // Ensure company assignment doesn't change
            updatedUser.setCompany(company);
        }
        
        updatedUser.setId(id);
        User savedUser = userRepository.save(updatedUser);
        return ResponseEntity.ok(savedUser);
    }

    @DeleteMapping("/{id}")
    @PreAuthorize("hasRole('SUPER_ADMIN') or hasRole('COMPANY_ADMIN')")
    @Operation(
        summary = "Delete user",
        description = "Permanently deletes a user from the system. Company Admin can only delete users from their company."
    )
    @ApiResponses(value = {
        @ApiResponse(
            responseCode = "204",
            description = "User deleted successfully",
            content = @Content
        ),
        @ApiResponse(
            responseCode = "404",
            description = "User not found with the provided ID",
            content = @Content
        ),
        @ApiResponse(
            responseCode = "403",
            description = "Access denied - Cannot delete this user",
            content = @Content
        ),
        @ApiResponse(
            responseCode = "401",
            description = "Unauthorized - Authentication required",
            content = @Content
        )
    })
    public ResponseEntity<Void> delete(
        @Parameter(description = "User ID to delete", required = true, example = "1")
        @PathVariable Long id
    ) {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        User existingUser = userRepository.findById(id).orElse(null);
        
        if (existingUser == null) {
            return ResponseEntity.notFound().build();
        }
        
        // Company Admin can only delete users from their company
        if (auth.getAuthorities().stream().anyMatch(a -> a.getAuthority().equals("ROLE_COMPANY_ADMIN"))) {
            String companyEmail = auth.getName();
            Company company = companyRepository.findByLoginEmail(companyEmail)
                .orElseThrow(() -> new RuntimeException("Company not found"));
            
            if (existingUser.getCompany() == null || !existingUser.getCompany().getId().equals(company.getId())) {
                return ResponseEntity.status(403).build();
            }
        }
        
        userRepository.deleteById(id);
        return ResponseEntity.noContent().build();
    }

    @GetMapping("/company")
    @PreAuthorize("hasRole('COMPANY_ADMIN')")
    @Operation(
        summary = "Get company users",
        description = "Retrieves all users belonging to the authenticated company admin's company."
    )
    @ApiResponses(value = {
        @ApiResponse(
            responseCode = "200",
            description = "Successfully retrieved company users",
            content = @Content(
                mediaType = "application/json",
                array = @ArraySchema(schema = @Schema(implementation = User.class))
            )
        ),
        @ApiResponse(
            responseCode = "403",
            description = "Access denied - Company Admin role required",
            content = @Content
        )
    })
    public ResponseEntity<List<User>> getCompanyUsers(
        @Parameter(description = "Search term for filtering users", example = "john")
        @RequestParam(required = false) String search,
        @Parameter(description = "Page number (0-based)", example = "0")
        @RequestParam(defaultValue = "0") int page,
        @Parameter(description = "Page size", example = "10")
        @RequestParam(defaultValue = "10") int size
    ) {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        String companyEmail = auth.getName();
        Company company = companyRepository.findByLoginEmail(companyEmail)
            .orElseThrow(() -> new RuntimeException("Company not found"));
        
        List<User> users;
        if (search != null && !search.trim().isEmpty()) {
            users = userRepository.findByCompanyIdAndSearch(company.getId(), search.trim());
        } else {
            Pageable pageable = PageRequest.of(page, size);
            Page<User> userPage = userRepository.findByCompany(company, pageable);
            users = userPage.getContent();
        }
        
        return ResponseEntity.ok(users);
    }
}
