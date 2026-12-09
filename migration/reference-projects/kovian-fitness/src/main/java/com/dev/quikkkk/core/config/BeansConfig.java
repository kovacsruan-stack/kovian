package com.dev.quikkkk.core.config;

import com.dev.quikkkk.core.security.ApplicationAuditorAware;
import com.dev.quikkkk.modules.user.entity.Role;
import com.dev.quikkkk.modules.user.entity.User;
import com.dev.quikkkk.modules.user.repository.IRoleRepository;
import com.dev.quikkkk.modules.user.repository.IUserRepository;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.CommandLineRunner;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.data.domain.AuditorAware;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.ProviderManager;
import org.springframework.security.authentication.dao.DaoAuthenticationProvider;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.web.client.RestTemplate;

import java.util.Optional;

@Configuration
@Slf4j
public class BeansConfig {
    @Bean
    public com.fasterxml.jackson.databind.ObjectMapper legacyObjectMapper() {
        return new com.fasterxml.jackson.databind.ObjectMapper().findAndRegisterModules();
    }

    @Bean
    public PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder();
    }

    @Bean
    public AuthenticationManager authenticationManager(
            UserDetailsService userDetailsService,
            PasswordEncoder passwordEncoder
    ) {
        DaoAuthenticationProvider authenticationProvider =
                new DaoAuthenticationProvider(userDetailsService);
        authenticationProvider.setPasswordEncoder(passwordEncoder);
        return new ProviderManager(authenticationProvider);
    }

    @Bean
    public CommandLineRunner commandLineRunner(
            IRoleRepository roleRepository,
            IUserRepository userRepository,
            PasswordEncoder passwordEncoder,
            @Value("${ADMIN_EMAIL:}") String adminEmail,
            @Value("${ADMIN_PASSWORD:}") String adminPassword
    ) {
        return args -> {
            createRoleIfNotExists(roleRepository, "ADMIN");
            createRoleIfNotExists(roleRepository, "TRAINER");
            createRoleIfNotExists(roleRepository, "CLIENT");
            syncAdminAccount(roleRepository, userRepository, passwordEncoder, adminEmail, adminPassword);
        };
    }

    @Bean
    public AuditorAware<String> auditorAware() {
        return new ApplicationAuditorAware();
    }

    @Bean
    public RestTemplate restTemplate() {
        return new RestTemplate();
    }

    private void createRoleIfNotExists(IRoleRepository repository, String roleName) {
        Optional<Role> existingRole = repository.findByName(roleName);
        log.info("Checking if role {} exists", roleName);

        if (existingRole.isEmpty()) {
            Role role = Role.builder()
                    .name(roleName)
                    .build();

            repository.save(role);
            log.info("Role {} created", roleName);
        }
    }

    private void syncAdminAccount(
            IRoleRepository roleRepository,
            IUserRepository userRepository,
            PasswordEncoder passwordEncoder,
            String adminEmail,
            String adminPassword
    ) {
        if (adminEmail == null || adminEmail.isBlank() || adminPassword == null || adminPassword.isBlank()) {
            log.info("Admin bootstrap skipped: ADMIN_EMAIL/ADMIN_PASSWORD not configured");
            return;
        }

        Role adminRole = roleRepository.findByName("ADMIN")
                .orElseThrow(() -> new IllegalStateException("ADMIN role was not initialized"));

        // Load the admin together with roles so the collection is initialized
        // before the CommandLineRunner accesses it outside a transaction.
        User user = userRepository.findByEmailWithRoles(adminEmail.trim()).orElse(null);
        if (user == null) {
            user = User.builder()
                    .email(adminEmail.trim().toLowerCase())
                    .password(passwordEncoder.encode(adminPassword))
                    .enabled(true)
                    .build();
        } else {
            user.setEmail(user.getEmail().trim().toLowerCase());
            user.setPassword(passwordEncoder.encode(adminPassword));
            user.setEnabled(true);
        }

        user.getRoles().add(adminRole);
        userRepository.save(user);
        log.info("Admin account synchronized for {}", user.getEmail());
    }
}
