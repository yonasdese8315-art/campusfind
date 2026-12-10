package com.campusfind.config;

import com.campusfind.user.entity.Role;
import com.campusfind.user.entity.RoleName;
import com.campusfind.user.repository.RoleRepository;
import org.springframework.boot.CommandLineRunner;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.util.Map;

@Component
@ConditionalOnProperty(name = "app.data.init.enabled", havingValue = "true", matchIfMissing = true)
public class DataInitializer implements CommandLineRunner {
    private static final Map<RoleName, String> DEFAULT_ROLES = Map.of(
            RoleName.USER, "Registered campus user",
            RoleName.OFFICER, "Authorized Lost and Found Office officer",
            RoleName.ADMIN, "System administrator"
    );

    private final RoleRepository roleRepository;

    public DataInitializer(RoleRepository roleRepository) {
        this.roleRepository = roleRepository;
    }

    @Override
    @Transactional
    public void run(String... args) {
        for (Map.Entry<RoleName, String> entry : DEFAULT_ROLES.entrySet()) {
            roleRepository.findByRoleName(entry.getKey().name()).orElseGet(() -> {
                Role role = new Role();
                role.setRoleName(entry.getKey().name());
                role.setDescription(entry.getValue());
                return roleRepository.save(role);
            });
        }
    }
}
