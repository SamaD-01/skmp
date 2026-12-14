package com.samad.skillMapr_api.services;

import java.util.List;

import org.springframework.data.domain.Pageable;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.samad.skillMapr_api.dto.Company.CompanyCreateRequest;
import com.samad.skillMapr_api.dto.Company.CompanyUpdateRequest;
import com.samad.skillMapr_api.exceptions.CompanyNotFoundException;
import com.samad.skillMapr_api.exceptions.DuplicateEmailException;
import com.samad.skillMapr_api.models.Company;
import com.samad.skillMapr_api.repositories.CompanyRepository;

import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
@Transactional
public class CompanyService {

    private final CompanyRepository companyRepository;
    private final PasswordEncoder passwordEncoder;

    public Company createCompany(CompanyCreateRequest request) {
        // Check if email already exists
        if (companyRepository.existsByEmail(request.getEmail())) {
            throw new DuplicateEmailException("Company with email " + request.getEmail() + " already exists");
        }
        
        if (companyRepository.existsByLoginEmail(request.getLoginEmail())) {
            throw new DuplicateEmailException("Company with login email " + request.getLoginEmail() + " already exists");
        }

        Company company = Company.builder()
            .name(request.getName())
            .email(request.getEmail())
            .loginEmail(request.getLoginEmail())
            .password(passwordEncoder.encode(request.getPassword()))
            .phone(request.getPhone())
            .address(request.getAddress())
            .website(request.getWebsite())
            .description(request.getDescription())
            .logo(request.getLogo())
            .contactPerson(request.getContactPerson())
            .status(Company.CompanyStatus.valueOf(request.getStatus().toUpperCase()))
            .isActive(true)
            .build();

        return companyRepository.save(company);
    }

    public Company updateCompany(Long id, CompanyUpdateRequest request) {
        Company company = findById(id);

        // Check email uniqueness if changed
        if (!company.getEmail().equals(request.getEmail()) && 
            companyRepository.existsByEmail(request.getEmail())) {
            throw new DuplicateEmailException("Company with email " + request.getEmail() + " already exists");
        }

        if (!company.getLoginEmail().equals(request.getLoginEmail()) && 
            companyRepository.existsByLoginEmail(request.getLoginEmail())) {
            throw new DuplicateEmailException("Company with login email " + request.getLoginEmail() + " already exists");
        }

        company.setName(request.getName());
        company.setEmail(request.getEmail());
        company.setLoginEmail(request.getLoginEmail());
        company.setPhone(request.getPhone());
        company.setAddress(request.getAddress());
        company.setWebsite(request.getWebsite());
        company.setDescription(request.getDescription());
        company.setLogo(request.getLogo());
        company.setContactPerson(request.getContactPerson());
        
        if (request.getStatus() != null) {
            company.setStatus(Company.CompanyStatus.valueOf(request.getStatus().toUpperCase()));
        }

        // Update password if provided
        if (request.getPassword() != null && !request.getPassword().trim().isEmpty()) {
            company.setPassword(passwordEncoder.encode(request.getPassword()));
        }

        return companyRepository.save(company);
    }

    public void deleteCompany(Long id) {
        Company company = findById(id);
        companyRepository.delete(company);
    }

    @Transactional(readOnly = true)
    public Company findById(Long id) {
        return companyRepository.findById(id)
            .orElseThrow(() -> new CompanyNotFoundException("Company not found with id: " + id));
    }

    @Transactional(readOnly = true)
    public Company findByLoginEmail(String loginEmail) {
        return companyRepository.findByLoginEmail(loginEmail)
            .orElseThrow(() -> new CompanyNotFoundException("Company not found with login email: " + loginEmail));
    }

    public Company updateStatus(Long id, String status) {
        Company company = findById(id);
        company.setStatus(Company.CompanyStatus.valueOf(status.toUpperCase()));
        company.setActive(status.equalsIgnoreCase("active"));
        return companyRepository.save(company);
    }

    public void resetPassword(Long id, String newPassword) {
        Company company = findById(id);
        company.setPassword(passwordEncoder.encode(newPassword));
        companyRepository.save(company);
    }

    @Transactional(readOnly = true)
    public List<Company> searchCompanies(String query, Pageable pageable) {
        return companyRepository.findByNameContainingIgnoreCaseOrEmailContainingIgnoreCaseOrLoginEmailContainingIgnoreCase(
            query, query, query, pageable
        ).getContent();
    }
}