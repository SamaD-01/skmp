package com.samad.skillMapr_api.data;

import com.samad.skillMapr_api.models.Role;
import com.samad.skillMapr_api.models.User;
import com.samad.skillMapr_api.repositories.UserRepository;

import lombok.Builder;
import lombok.RequiredArgsConstructor;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

import java.util.List;

@Component
@RequiredArgsConstructor
@Builder
public class UserSeeder {

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;

    public void seed() {
        if (userRepository.count() == 0) {
            List<User> users = List.of(
                // new User(null, "admin@skillmapr.com", passwordEncoder.encode("admin123"), "Admin User", Role.ADMIN),
                // new User(null, "user@skillmapr.com", passwordEncoder.encode("user123"), "Normal User", Role.USER)
                User.builder()
                    .email("admin@skillmapr.com")
                    .password(passwordEncoder.encode("admin123"))
                    .fullName("Admin User")
                    .role(Role.SUPER_ADMIN)
                    .build(),

                User.builder()
                    .email("user@skillmapr.com")
                    .password(passwordEncoder.encode("user123"))
                    .fullName("Normal User")
                    .role(Role.USER)
                    .build()
            );
            userRepository.saveAll(users);
            System.out.println("✅ Users seeded");
        }
    }
}
