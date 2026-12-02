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
import java.util.ArrayList;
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
        User primaryFarmer = seedDemoFarmer(
                "farmer@vayalhub.com",
                "Muthuvelan K",
                "9876501234",
                "Pollachi Road, Coimbatore, Tamil Nadu",
                "Kaveri Natural Farms"
        );
        User secondaryFarmer = seedDemoFarmer(
                "anitha.farm@vayalhub.com",
                "Anitha Raj",
                "9842211223",
                "Kotagiri Road, Coonoor, Nilgiris, Tamil Nadu",
                "Nilgiri Orchard Collective"
        );
        seedDemoCustomer();
        seedDemoProducts(primaryFarmer, secondaryFarmer);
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

    private User seedDemoFarmer(
            String email,
            String name,
            String phone,
            String address,
            String farmName
    ) {
        return userRepository.findByEmailIgnoreCase(email)
                .orElseGet(() -> userRepository.save(User.builder()
                        .name(name)
                        .email(email)
                        .password(passwordEncoder.encode("Farmer@123"))
                        .role(UserRole.FARMER)
                        .phone(phone)
                        .address(address)
                        .farmName(farmName)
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

    private record SeedProductSpec(
            String name,
            String categoryKey,
            User farmer,
            String price,
            String unit,
            int availableQuantity,
            String description,
            String imageUrl
    ) {
    }

    private void seedDemoProducts(User primaryFarmer, User secondaryFarmer) {
        Map<String, Category> categories = categoryRepository.findAll().stream()
                .collect(Collectors.toMap(c -> c.getName().toLowerCase(), c -> c, (a, b) -> a));
        List<Product> existingDemoProducts = new ArrayList<>();
        existingDemoProducts.addAll(productRepository.findByFarmerIdOrderByCreatedAtDesc(primaryFarmer.getId()));
        existingDemoProducts.addAll(productRepository.findByFarmerIdOrderByCreatedAtDesc(secondaryFarmer.getId()));
        Map<String, Product> existingByName = existingDemoProducts.stream()
                .collect(Collectors.toMap(p -> p.getName().toLowerCase(), p -> p, (a, b) -> a));

        List<SeedProductSpec> curatedCatalog = List.of(
                new SeedProductSpec(
                        "Organic Country Tomatoes", "vegetables", primaryFarmer,
                        "42.00", "kg", 120,
                        "Sun-ripened juicy country tomatoes harvested fresh every morning without synthetic sprays.",
                        "/images/products/country-tomatoes.jpg"
                ),
                new SeedProductSpec(
                        "Fresh Red Onions", "vegetables", primaryFarmer,
                        "36.00", "kg", 200,
                        "Crisp, pungent farm-cured red onions sorted for everyday kitchen freshness.",
                        "/images/products/red-onions.jpg"
                ),
                new SeedProductSpec(
                        "Fresh Palak Spinach", "vegetables", secondaryFarmer,
                        "32.00", "pack", 85,
                        "Tender iron-rich green palak spinach leaves harvested at dawn and packed clean (250g bunch).",
                        "/images/products/palak-spinach.jpg"
                ),
                new SeedProductSpec(
                        "Tender Farm Okra (Ladies Finger)", "vegetables", primaryFarmer,
                        "48.00", "kg", 95,
                        "Crisp, slender dark-green bhindi pods picked young for daily stir-fries and sambar.",
                        "/images/products/tender-okra.jpg"
                ),
                new SeedProductSpec(
                        "Glossy Violet Brinjal (Eggplant)", "vegetables", secondaryFarmer,
                        "44.00", "kg", 110,
                        "Deep-violet heirloom brinjals with creamy, low-seed flesh from loamy riverbeds.",
                        "/images/products/violet-brinjal.jpg"
                ),
                new SeedProductSpec(
                        "Yelakki Farm Bananas", "fruits", primaryFarmer,
                        "85.00", "dozen", 60,
                        "Naturally ripened honey-sweet Yelakki bananas sourced directly from Coimbatore groves.",
                        "/images/products/yelakki-bananas.jpg"
                ),
                new SeedProductSpec(
                        "Ratnagiri Alphonso Mangoes", "fruits", secondaryFarmer,
                        "640.00", "dozen", 40,
                        "Hay-ripened carbide-free Alphonso mangoes prized for saffron-gold pulp and floral sweetness.",
                        "/images/products/alphonso-mangoes.jpg"
                ),
                new SeedProductSpec(
                        "Red Lady Farm Papaya", "fruits", primaryFarmer,
                        "58.00", "kg", 70,
                        "Tree-ripened coral-orange Red Lady papayas rich in natural fiber and tropical sweetness.",
                        "/images/products/farm-papaya.jpg"
                ),
                new SeedProductSpec(
                        "Ruby Bhagwa Pomegranates", "fruits", secondaryFarmer,
                        "175.00", "kg", 65,
                        "Hand-graded orchard pomegranates packed with soft-seeded deep-crimson juicy arils.",
                        "/images/products/pomegranates.jpg"
                ),
                new SeedProductSpec(
                        "Traditional Seeraga Samba Rice", "grains", primaryFarmer,
                        "115.00", "kg", 150,
                        "Aromatic heritage short-grain rice aged 12 months for authentic South Indian biryani and meals.",
                        "/images/products/seeraga-samba-rice.jpg"
                ),
                new SeedProductSpec(
                        "Unpolished Thinai Foxtail Millet", "grains", secondaryFarmer,
                        "98.00", "kg", 80,
                        "Slow-hulled rainfed Thinai millet rich in dietary fiber, minerals, and steady complex energy.",
                        "/images/products/foxtail-millet.jpg"
                ),
                new SeedProductSpec(
                        "Native Kambu Pearl Millet", "grains", primaryFarmer,
                        "62.00", "kg", 130,
                        "Whole drought-hardy pearl millet grains ideal for traditional porridge, dosa batter, and rotis.",
                        "/images/products/pearl-millet.jpg"
                ),
                new SeedProductSpec(
                        "Unpolished Toor Dal", "pulses", primaryFarmer,
                        "148.00", "kg", 90,
                        "Stone-milled unpolished yellow pigeon peas retaining natural protein and earthy aroma.",
                        "/images/products/toor-dal.jpg"
                ),
                new SeedProductSpec(
                        "Whole Green Moong Beans", "pulses", secondaryFarmer,
                        "132.00", "kg", 100,
                        "Clean farm-graded whole green gram ideal for sprouting, khichdi, and wholesome dals.",
                        "/images/products/green-moong.jpg"
                ),
                new SeedProductSpec(
                        "Bold Kabuli Chana (Chickpeas)", "pulses", primaryFarmer,
                        "155.00", "kg", 85,
                        "Creamy bold-count white chickpeas sun-dried after single-origin winter harvest.",
                        "/images/products/kabuli-chana.jpg"
                ),
                new SeedProductSpec(
                        "Erode Salem Turmeric Powder", "spices", primaryFarmer,
                        "210.00", "pack", 75,
                        "High-curcumin sun-cured turmeric fingers cold-ground into 500g aroma-lock spice packs.",
                        "/images/products/turmeric-powder.jpg"
                ),
                new SeedProductSpec(
                        "Idukki Bold Green Cardamom", "spices", secondaryFarmer,
                        "340.00", "pack", 50,
                        "8mm shade-grown emerald cardamom pods harvested from misty hill estates (100g pack).",
                        "/images/products/green-cardamom.jpg"
                ),
                new SeedProductSpec(
                        "Guntur Sun-Dried Red Chillies", "spices", primaryFarmer,
                        "260.00", "kg", 65,
                        "Deep-crimson whole dried chillies sun-cured on open farmyard mats for balanced colour and heat.",
                        "/images/products/red-chillies.jpg"
                ),
                new SeedProductSpec(
                        "Heirloom Kitchen Garden Seed Kit", "seeds", primaryFarmer,
                        "180.00", "pack", 45,
                        "Open-pollinated heirloom vegetable seed packet bundle ready for balcony pots and kitchen beds.",
                        "/images/products/kitchen-seed-kit.jpg"
                ),
                new SeedProductSpec(
                        "Organic Fenugreek & Mustard Sowing Seeds", "seeds", secondaryFarmer,
                        "110.00", "pack", 70,
                        "Untreated high-germination fenugreek (methi) and mustard seeds for microgreens and garden rows.",
                        "/images/products/sowing-seeds.jpg"
                ),
                new SeedProductSpec(
                        "Wild Forest Multiflora Honey", "others", secondaryFarmer,
                        "420.00", "litre", 30,
                        "Raw, unfiltered golden multiflora honey harvested ethically from Western Ghats apiaries.",
                        "/images/products/forest-honey.jpg"
                ),
                new SeedProductSpec(
                        "Wood-Pressed Virgin Sesame Oil", "others", primaryFarmer,
                        "380.00", "litre", 55,
                        "Cold-extracted chekku gingelly oil pressed slowly from sun-dried white and black sesame seeds.",
                        "/images/products/sesame-oil.jpg"
                )
        );

        List<Product> toSave = new ArrayList<>();
        for (SeedProductSpec spec : curatedCatalog) {
            Category category = categories.get(spec.categoryKey());
            if (category == null) {
                continue;
            }
            Product existing = existingByName.get(spec.name().toLowerCase());
            if (existing != null) {
                if (existing.getImageUrl() != null && existing.getImageUrl().startsWith("https://images.unsplash.com/")) {
                    existing.setImageUrl(spec.imageUrl());
                    toSave.add(existing);
                }
            } else {
                toSave.add(Product.builder()
                        .farmer(spec.farmer())
                        .category(category)
                        .name(spec.name())
                        .price(new BigDecimal(spec.price()))
                        .unit(spec.unit())
                        .availableQuantity(spec.availableQuantity())
                        .description(spec.description())
                        .imageUrl(spec.imageUrl())
                        .available(true)
                        .build());
            }
        }

        if (!toSave.isEmpty()) {
            productRepository.saveAll(toSave);
        }
    }
}
