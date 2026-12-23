package com.campus.lending.config;

import com.campus.lending.model.Category;
import com.campus.lending.model.EquipmentItem;
import com.campus.lending.model.Role;
import com.campus.lending.model.User;
import com.campus.lending.repository.CategoryRepository;
import com.campus.lending.repository.EquipmentItemRepository;
import com.campus.lending.repository.UserRepository;
import org.springframework.boot.CommandLineRunner;
import org.springframework.context.annotation.Profile;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

@Component
@Profile("!test")
public class DataSeeder implements CommandLineRunner {

    private final UserRepository userRepository;
    private final CategoryRepository categoryRepository;
    private final EquipmentItemRepository equipmentItemRepository;
    private final PasswordEncoder passwordEncoder;

    public DataSeeder(UserRepository userRepository,
                      CategoryRepository categoryRepository,
                      EquipmentItemRepository equipmentItemRepository,
                      PasswordEncoder passwordEncoder) {
        this.userRepository = userRepository;
        this.categoryRepository = categoryRepository;
        this.equipmentItemRepository = equipmentItemRepository;
        this.passwordEncoder = passwordEncoder;
    }

    @Override
    public void run(String... args) {
        if (userRepository.count() == 0) {
            userRepository.save(new User("Desk Staff 1", "staff1@campus.edu", passwordEncoder.encode("staff123"), Role.STAFF));
            userRepository.save(new User("Desk Staff 2", "staff2@campus.edu", passwordEncoder.encode("staff123"), Role.STAFF));
            userRepository.save(new User("Alice Student", "alice@campus.edu", passwordEncoder.encode("student123"), Role.STUDENT));
            userRepository.save(new User("Bob Student", "bob@campus.edu", passwordEncoder.encode("student123"), Role.STUDENT));
        }

        if (categoryRepository.count() == 0) {
            Category cameras = categoryRepository.save(new Category("Cameras", "DSLR and mirrorless cameras"));
            Category mics = categoryRepository.save(new Category("Microphones", "Shotgun and lapel microphones"));
            Category toolkits = categoryRepository.save(new Category("Toolkits", "Electronics and repair toolkits"));

            equipmentItemRepository.save(new EquipmentItem("Sony A7 IV Camera", "CAM-001", "Full-frame mirrorless kit with 28-70mm lens", cameras));
            equipmentItemRepository.save(new EquipmentItem("Canon EOS R6 II", "CAM-002", "Mirrorless camera body with 50mm lens", cameras));
            equipmentItemRepository.save(new EquipmentItem("Rode NTG4+ Shotgun Mic", "MIC-001", "Directional condenser boom microphone", mics));
            equipmentItemRepository.save(new EquipmentItem("iFixit Pro Tech Toolkit", "TLK-001", "64-bit precision electronics repair kit", toolkits));
        }
    }
}
