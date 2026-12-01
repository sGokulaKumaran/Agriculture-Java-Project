package com.app.agriven.config;

import com.app.agriven.entity.Category;
import com.app.agriven.entity.Product;
import com.app.agriven.entity.User;
import com.app.agriven.enums.UserRole;
import com.app.agriven.repository.CategoryRepository;
import com.app.agriven.repository.ProductRepository;
import com.app.agriven.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.boot.CommandLineRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@Component
@RequiredArgsConstructor
public class DataInitializer implements CommandLineRunner {

    private final UserRepository userRepository;
    private final CategoryRepository categoryRepository;
    private final ProductRepository productRepository;
    private final PasswordEncoder passwordEncoder;

    @Override
    @Transactional
    public void run(String... args) {
        seedDefaultAdmin();
        seedDefaultCategories();
        User demoFarmer = seedDemoFarmer();
        seedDemoCustomer();
        seedDemoProducts(demoFarmer);
    }

    private void seedDefaultAdmin() {
        String adminEmail = "admin@vayalhub.com";
        if (!userRepository.existsByEmailIgnoreCase(adminEmail)) {
            userRepository.save(User.builder()
                    .name("VayalHub Admin")
                    .email(adminEmail)
                    .password(passwordEncoder.encode("Admin@123"))
                    .role(UserRole.ADMIN)
                    .phone("9000000000")
                    .address("VayalHub Platform HQ")
                    .active(true)
                    .build());
        }
    }

    private User seedDemoFarmer() {
        String farmerEmail = "farmer@vayalhub.com";
        return userRepository.findByEmailIgnoreCase(farmerEmail)
                .orElseGet(() -> userRepository.save(User.builder()
                        .name("Muthuvelan K")
                        .email(farmerEmail)
                        .password(passwordEncoder.encode("Farmer@123"))
                        .role(UserRole.FARMER)
                        .phone("9876501234")
                        .address("Pollachi Road, Coimbatore, Tamil Nadu")
                        .farmName("Kaveri Natural Farms")
                        .active(true)
                        .build()));
    }

    private void seedDemoCustomer() {
        String customerEmail = "customer@vayalhub.com";
        if (!userRepository.existsByEmailIgnoreCase(customerEmail)) {
            userRepository.save(User.builder()
                    .name("Divya Krishnan")
                    .email(customerEmail)
                    .password(passwordEncoder.encode("Customer@123"))
                    .role(UserRole.CUSTOMER)
                    .phone("9845098765")
                    .address("42 Anna Nagar West, Chennai, Tamil Nadu")
                    .active(true)
                    .build());
        }
    }

    private void seedDefaultCategories() {
        List<Category> defaults = List.of(
                Category.builder().name("Vegetables").description("Fresh farm-harvested seasonal vegetables").build(),
                Category.builder().name("Fruits").description("Orchard-fresh natural fruits").build(),
                Category.builder().name("Grains").description("Rice, wheat, millets, and staple cereals").build(),
                Category.builder().name("Pulses").description("Lentils, beans, chickpeas, and dals").build(),
                Category.builder().name("Spices").description("Sun-dried whole and ground farm spices").build(),
                Category.builder().name("Seeds").description("Quality sowing seeds and microgreen packs").build(),
                Category.builder().name("Others").description("Honey, dairy, cold-pressed oils, and farm goods").build()
        );

        for (Category category : defaults) {
            if (!categoryRepository.existsByNameIgnoreCase(category.getName())) {
                categoryRepository.save(category);
            }
        }
    }

    private void seedDemoProducts(User demoFarmer) {
        if (productRepository.count() > 0) {
            return;
        }

        Map<String, Category> categories = categoryRepository.findAll().stream()
                .collect(Collectors.toMap(c -> c.getName().toLowerCase(), c -> c, (a, b) -> a));

        List<Product> starterProducts = List.of(
                Product.builder()
                        .farmer(demoFarmer)
                        .category(categories.get("vegetables"))
                        .name("Organic Country Tomatoes")
                        .price(new BigDecimal("42.00"))
                        .unit("kg")
                        .availableQuantity(120)
                        .description("Sun-ripened juicy country tomatoes harvested fresh every morning without synthetic sprays.")
                        .imageUrl("https://images.unsplash.com/photo-1592924357228-91a4daadcfea?auto=format&fit=crop&w=800&q=80")
                        .available(true)
                        .build(),
                Product.builder()
                        .farmer(demoFarmer)
                        .category(categories.get("vegetables"))
                        .name("Fresh Red Onions")
                        .price(new BigDecimal("36.00"))
                        .unit("kg")
                        .availableQuantity(200)
                        .description("Crisp, pungent farm-cured red onions sorted for kitchen freshness.")
                        .imageUrl("https://images.unsplash.com/photo-1618512496248-a07fe83aa8cb?auto=format&fit=crop&w=800&q=80")
                        .available(true)
                        .build(),
                Product.builder()
                        .farmer(demoFarmer)
                        .category(categories.get("fruits"))
                        .name("Yelakki Farm Bananas")
                        .price(new BigDecimal("85.00"))
                        .unit("dozen")
                        .availableQuantity(60)
                        .description("Naturally ripened sweet Yelakki bananas directly from Coimbatore groves.")
                        .imageUrl("https://images.unsplash.com/photo-1571771894821-ce9b6c11b08e?auto=format&fit=crop&w=800&q=80")
                        .available(true)
                        .build(),
                Product.builder()
                        .farmer(demoFarmer)
                        .category(categories.get("grains"))
                        .name("Traditional Seeraga Samba Rice")
                        .price(new BigDecimal("115.00"))
                        .unit("kg")
                        .availableQuantity(150)
                        .description("Aromatic heritage short-grain rice aged 12 months for authentic biryani and daily meals.")
                        .imageUrl("https://images.unsplash.com/photo-1586201375761-83865001e31c?auto=format&fit=crop&w=800&q=80")
                        .available(true)
                        .build(),
                Product.builder()
                        .farmer(demoFarmer)
                        .category(categories.get("pulses"))
                        .name("Unpolished Toor Dal")
                        .price(new BigDecimal("148.00"))
                        .unit("kg")
                        .availableQuantity(90)
                        .description("Stone-milled unpolished pigeon peas retaining natural protein and earthy aroma.")
                        .imageUrl("https://images.unsplash.com/photo-1515543904379-3d757afe72e4?auto=format&fit=crop&w=800&q=80")
                        .available(true)
                        .build(),
                Product.builder()
                        .farmer(demoFarmer)
                        .category(categories.get("spices"))
                        .name("Erode Salem Turmeric Powder")
                        .price(new BigDecimal("210.00"))
                        .unit("pack")
                        .availableQuantity(75)
                        .description("High-curcumin sun-dried turmeric fingers cold-ground in 500g aroma-lock packs.")
                        .imageUrl("https://images.unsplash.com/photo-1615485500704-8e990f9900f7?auto=format&fit=crop&w=800&q=80")
                        .available(true)
                        .build(),
                Product.builder()
                        .farmer(demoFarmer)
                        .category(categories.get("seeds"))
                        .name("Heirloom Kitchen Garden Seed Kit")
                        .price(new BigDecimal("180.00"))
                        .unit("pack")
                        .availableQuantity(45)
                        .description("High-germination open-pollinated seeds for okra, spinach, coriander, and chillies.")
                        .imageUrl("https://images.unsplash.com/photo-1464226184884-fa280b87c399?auto=format&fit=crop&w=800&q=80")
                        .available(true)
                        .build(),
                Product.builder()
                        .farmer(demoFarmer)
                        .category(categories.get("others"))
                        .name("Wild Forest Multiflora Honey")
                        .price(new BigDecimal("420.00"))
                        .unit("litre")
                        .availableQuantity(30)
                        .description("Raw, unfiltered multiflora honey harvested ethically from Western Ghats apiaries.")
                        .imageUrl("https://images.unsplash.com/photo-1587049352846-4a222e784d38?auto=format&fit=crop&w=800&q=80")
                        .available(true)
                        .build()
        );

        productRepository.saveAll(starterProducts);
    }
}
