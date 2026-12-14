package com.samad.skillMapr_api.data;

import com.samad.skillMapr_api.models.Company;
import com.samad.skillMapr_api.repositories.CompanyRepository;
import lombok.Builder;
import lombok.RequiredArgsConstructor;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

import java.util.List;

@Component
@RequiredArgsConstructor
@Builder
public class CompanySeeder {

    private final CompanyRepository companyRepository;
    private final PasswordEncoder passwordEncoder;

    public void seed() {
        if (companyRepository.count() == 0) {
            List<Company> companies = List.of(
                Company.builder()
                    .name("TechCorp Solutions")
                    .email("contact@techcorp.com")
                    .loginEmail("admin@techcorp.com")
                    .password(passwordEncoder.encode("techcorp123"))
                    .phone("+1-555-0101")
                    .address("123 Tech Street, San Francisco, CA 94105")
                    .website("https://techcorp.com")
                    .description("Leading technology solutions provider specializing in enterprise software development")
                    .logo("https://example.com/logos/techcorp.png")
                    .contactPerson("John Smith")
                    .isActive(true)
                    .build(),

                Company.builder()
                    .name("DataFlow Analytics")
                    .email("info@dataflow.io")
                    .loginEmail("admin@dataflow.io")
                    .password(passwordEncoder.encode("dataflow123"))
                    .phone("+1-555-0102")
                    .address("456 Analytics Ave, New York, NY 10001")
                    .website("https://dataflow.io")
                    .description("Data analytics and business intelligence solutions for modern enterprises")
                    .logo("https://example.com/logos/dataflow.png")
                    .contactPerson("Sarah Johnson")
                    .isActive(true)
                    .build(),

                Company.builder()
                    .name("CloudFirst Technologies")
                    .email("hello@cloudfirst.net")
                    .loginEmail("admin@cloudfirst.net")
                    .password(passwordEncoder.encode("cloudfirst123"))
                    .phone("+1-555-0103")
                    .address("789 Cloud Plaza, Seattle, WA 98101")
                    .website("https://cloudfirst.net")
                    .description("Cloud infrastructure and DevOps automation services")
                    .logo("https://example.com/logos/cloudfirst.png")
                    .contactPerson("Michael Chen")
                    .isActive(true)
                    .build(),

                Company.builder()
                    .name("AI Innovations Lab")
                    .email("contact@ailab.org")
                    .loginEmail("admin@ailab.org")
                    .password(passwordEncoder.encode("ailab123"))
                    .phone("+1-555-0104")
                    .address("321 Innovation Dr, Boston, MA 02101")
                    .website("https://ailab.org")
                    .description("Artificial intelligence research and machine learning solutions")
                    .logo("https://example.com/logos/ailab.png")
                    .contactPerson("Dr. Emily Rodriguez")
                    .isActive(true)
                    .build(),

                Company.builder()
                    .name("SecureNet Systems")
                    .email("security@securenet.com")
                    .loginEmail("admin@securenet.com")
                    .password(passwordEncoder.encode("securenet123"))
                    .phone("+1-555-0105")
                    .address("654 Security Blvd, Austin, TX 73301")
                    .website("https://securenet.com")
                    .description("Cybersecurity solutions and network protection services")
                    .logo("https://example.com/logos/securenet.png")
                    .contactPerson("David Wilson")
                    .isActive(true)
                    .build()
            );
            
            companyRepository.saveAll(companies);
            System.out.println("✅ Companies seeded");
        }
    }
}