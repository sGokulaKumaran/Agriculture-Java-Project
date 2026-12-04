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
        User deltaFarmer = seedDemoFarmer(
                "karthik.farm@vayalhub.com",
                "Karthik Sundaram",
                "9894455667",
                "Trichy Highway, Thanjavur, Cauvery Delta, Tamil Nadu",
                "Cauvery Delta Heritage Farms"
        );
        User spiceFarmer = seedDemoFarmer(
                "lakshmi.farm@vayalhub.com",
                "Lakshmi Narayanan",
                "9842733445",
                "Perundurai Main Road, Erode, Tamil Nadu",
                "Erode Spice & Turmeric Guild"
        );
        User hillsFarmer = seedDemoFarmer(
                "rajan.farm@vayalhub.com",
                "Rajan Pillai",
                "9789066778",
                "Kumily Road, Theni & Idukki, Western Ghats",
                "Western Ghats Spice & Honey Estates"
        );
        seedDemoCustomers();
        seedDemoProducts(primaryFarmer, secondaryFarmer, deltaFarmer, spiceFarmer, hillsFarmer);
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

    private void seedDemoCustomers() {
        seedDemoCustomer("customer@vayalhub.com", "Divya Krishnan", "9845098765", "42 Anna Nagar West, Chennai, Tamil Nadu");
        seedDemoCustomer("arun.buyer@vayalhub.com", "Arun Prakash", "9840122334", "18 Race Course Road, Coimbatore, Tamil Nadu");
        seedDemoCustomer("meena.buyer@vayalhub.com", "Meena Subramanian", "9790511228", "74 KK Nagar Main Road, Madurai, Tamil Nadu");
    }

    private void seedDemoCustomer(String email, String name, String phone, String address) {
        if (!userRepository.existsByEmailIgnoreCase(email)) {
            userRepository.save(User.builder()
                    .name(name)
                    .email(email)
                    .password(passwordEncoder.encode("Customer@123"))
                    .role(UserRole.CUSTOMER)
                    .phone(phone)
                    .address(address)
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
            String originLocation,
            String harvestDetails,
            String description,
            String imageUrl
    ) {
    }

    private void seedDemoProducts(
            User primaryFarmer,
            User secondaryFarmer,
            User deltaFarmer,
            User spiceFarmer,
            User hillsFarmer
    ) {
        Map<String, Category> categories = categoryRepository.findAll().stream()
                .collect(Collectors.toMap(c -> c.getName().toLowerCase(), c -> c, (a, b) -> a));
        List<Product> existingDemoProducts = new ArrayList<>();
        for (User demoFarmer : List.of(primaryFarmer, secondaryFarmer, deltaFarmer, spiceFarmer, hillsFarmer)) {
            existingDemoProducts.addAll(productRepository.findByFarmerIdOrderByCreatedAtDesc(demoFarmer.getId()));
        }
        Map<String, Product> existingByName = existingDemoProducts.stream()
                .collect(Collectors.toMap(p -> p.getName().toLowerCase(), p -> p, (a, b) -> a));

        List<SeedProductSpec> curatedCatalog = List.of(
                new SeedProductSpec(
                        "Organic Country Tomatoes", "vegetables", primaryFarmer,
                        "42.00", "kg", 120,
                        "Pollachi, Coimbatore, Tamil Nadu",
                        "Hand-picked daily between 5:30 AM and 7:30 AM at vine-ripe stage; packed in ventilated crates within 2 hours.",
                        "Sun-ripened juicy country tomatoes grown in red loamy soil in Pollachi and harvested fresh every morning without synthetic sprays.",
                        "/images/products/country-tomatoes.jpg"
                ),
                new SeedProductSpec(
                        "Fresh Red Onions", "vegetables", primaryFarmer,
                        "36.00", "kg", 200,
                        "Oddanchatram, Dindigul, Tamil Nadu",
                        "Pulled at full neck-fall maturity and shade-cured for 10 days on raised bamboo racks for crisp, long-keeping bulbs.",
                        "Crisp, pungent farm-cured red onions harvested from Oddanchatram fields and sun-dried naturally for everyday kitchen freshness.",
                        "/images/products/red-onions.jpg"
                ),
                new SeedProductSpec(
                        "Fresh Palak Spinach", "vegetables", secondaryFarmer,
                        "32.00", "pack", 85,
                        "Coonoor, Nilgiris, Tamil Nadu",
                        "Cut at dawn (6:00 AM) before sun-up to lock in leaf crispness, triple-rinsed in spring water, and bundled fresh.",
                        "Tender iron-rich green palak spinach leaves grown in cool Nilgiri hill beds, harvested at dawn and packed clean (250g bunch).",
                        "/images/products/palak-spinach.jpg"
                ),
                new SeedProductSpec(
                        "Tender Farm Okra (Ladies Finger)", "vegetables", primaryFarmer,
                        "48.00", "kg", 95,
                        "Gobichettipalayam, Erode, Tamil Nadu",
                        "Snapped by hand every 48 hours at 3-4 inch tender length; sorted immediately to avoid woody pods.",
                        "Crisp, slender dark-green bhindi pods cultivated along Gobichettipalayam canal-irrigated farms and picked young for daily stir-fries and sambar.",
                        "/images/products/tender-okra.jpg"
                ),
                new SeedProductSpec(
                        "Glossy Violet Brinjal (Eggplant)", "vegetables", secondaryFarmer,
                        "44.00", "kg", 110,
                        "Mettupalayam, Coimbatore, Tamil Nadu",
                        "Clipped with green calyx intact during morning harvest at peak gloss; graded by size for uniform cooking.",
                        "Deep-violet heirloom brinjals with creamy, low-seed flesh harvested from loamy Bhavani riverbed plots in Mettupalayam.",
                        "/images/products/violet-brinjal.jpg"
                ),
                new SeedProductSpec(
                        "Yelakki Farm Bananas", "fruits", primaryFarmer,
                        "85.00", "dozen", 60,
                        "Thondamuthur, Coimbatore, Tamil Nadu",
                        "Harvested at 85% bunch maturity and naturally ripened in straw-lined chambers without calcium carbide.",
                        "Naturally ripened honey-sweet Yelakki bananas sourced directly from Thondamuthur foothill groves without artificial ripening.",
                        "/images/products/yelakki-bananas.jpg"
                ),
                new SeedProductSpec(
                        "Ratnagiri Alphonso Mangoes", "fruits", secondaryFarmer,
                        "640.00", "dozen", 40,
                        "Ratnagiri, Konkan, Maharashtra",
                        "Picked by hand-net at full physiological maturity (summer harvest) and hay-ripened in paddy straw boxes.",
                        "Hay-ripened carbide-free Alphonso mangoes from coastal Ratnagiri orchards, prized for saffron-gold pulp and rich floral sweetness.",
                        "/images/products/alphonso-mangoes.jpg"
                ),
                new SeedProductSpec(
                        "Red Lady Farm Papaya", "fruits", primaryFarmer,
                        "58.00", "kg", 70,
                        "Udumalpet, Tiruppur, Tamil Nadu",
                        "Harvested at first yellow-streak color break on the tree and cushioned in foam sleeves for bruise-free transit.",
                        "Tree-ripened coral-orange Red Lady papayas grown in Udumalpet orchards, rich in natural fiber, enzymes, and tropical sweetness.",
                        "/images/products/farm-papaya.jpg"
                ),
                new SeedProductSpec(
                        "Ruby Bhagwa Pomegranates", "fruits", secondaryFarmer,
                        "175.00", "kg", 65,
                        "Solapur, Maharashtra",
                        "Hand-clipped at full crown-split maturity during the dry post-monsoon harvest; graded for deep-red aril sweetness.",
                        "Hand-graded Solapur orchard pomegranates packed with soft-seeded, deep-crimson juicy arils and balanced sweet-tart flavor.",
                        "/images/products/pomegranates.jpg"
                ),
                new SeedProductSpec(
                        "Traditional Seeraga Samba Rice", "grains", primaryFarmer,
                        "115.00", "kg", 150,
                        "Thanjavur, Cauvery Delta, Tamil Nadu",
                        "Single-crop Samba season harvest, sun-dried on threshing floors, and aged 12 months in breathable gunny sacks.",
                        "Aromatic heritage short-grain rice cultivated in the fertile Cauvery Delta and aged 12 months for authentic South Indian biryani and meals.",
                        "/images/products/seeraga-samba-rice.jpg"
                ),
                new SeedProductSpec(
                        "Unpolished Thinai Foxtail Millet", "grains", secondaryFarmer,
                        "98.00", "kg", 80,
                        "Jawadhu Hills, Tiruvannamalai, Tamil Nadu",
                        "Rainfed hill harvest cut by sickle, sun-dried, and gently dehusked in small stone-roller batches to keep bran intact.",
                        "Slow-hulled rainfed Thinai millet grown by hill farmers in Jawadhu Hills, rich in dietary fiber, minerals, and steady complex energy.",
                        "/images/products/foxtail-millet.jpg"
                ),
                new SeedProductSpec(
                        "Native Kambu Pearl Millet", "grains", primaryFarmer,
                        "62.00", "kg", 130,
                        "Kovilpatti, Thoothukudi, Tamil Nadu",
                        "Harvested from dryland black-soil plots after full ear-head drying; winnowed naturally and cleaned without chemical polish.",
                        "Whole drought-hardy pearl millet grains harvested from black-soil farms in Kovilpatti, ideal for traditional porridge, dosa batter, and rotis.",
                        "/images/products/pearl-millet.jpg"
                ),
                new SeedProductSpec(
                        "Unpolished Toor Dal", "pulses", primaryFarmer,
                        "148.00", "kg", 90,
                        "Dharmapuri, Tamil Nadu",
                        "Winter-harvested pods sun-dried, split on traditional stone chakkis, and packed without oil or marble-powder polishing.",
                        "Stone-milled unpolished yellow pigeon peas grown in Dharmapuri drylands, retaining natural protein, fiber, and earthy aroma.",
                        "/images/products/toor-dal.jpg"
                ),
                new SeedProductSpec(
                        "Whole Green Moong Beans", "pulses", secondaryFarmer,
                        "132.00", "kg", 100,
                        "Virudhunagar, Tamil Nadu",
                        "Hand-picked in two staggered pod flushes, sun-cured to 10% moisture, and gravity-cleaned for high sprouting vigor.",
                        "Clean farm-graded whole green gram harvested in Virudhunagar, ideal for sprouting, khichdi, and wholesome everyday dals.",
                        "/images/products/green-moong.jpg"
                ),
                new SeedProductSpec(
                        "Bold Kabuli Chana (Chickpeas)", "pulses", primaryFarmer,
                        "155.00", "kg", 85,
                        "Sehore, Malwa Plateau, Madhya Pradesh",
                        "Rabi winter crop harvested at golden pod stage, threshed clean, and sieve-graded for uniform 12mm bold-count grains.",
                        "Creamy bold-count white chickpeas sun-dried after single-origin winter harvest on the fertile Malwa Plateau.",
                        "/images/products/kabuli-chana.jpg"
                ),
                new SeedProductSpec(
                        "Erode Salem Turmeric Powder", "spices", primaryFarmer,
                        "210.00", "pack", 75,
                        "Erode, Tamil Nadu",
                        "9-month rhizomes dug in February, steam-boiled, sun-dried for 15 days, and cold-milled in small batches.",
                        "High-curcumin GI-region Erode turmeric fingers sun-cured and cold-ground into 500g aroma-lock spice packs.",
                        "/images/products/turmeric-powder.jpg"
                ),
                new SeedProductSpec(
                        "Idukki Bold Green Cardamom", "spices", secondaryFarmer,
                        "340.00", "pack", 50,
                        "Idukki, Western Ghats, Kerala",
                        "Handpicked every 3 weeks at peak oil content and cured slowly in shade-controlled cardamom driers to preserve emerald color.",
                        "8mm shade-grown emerald cardamom pods handpicked from misty Idukki hill estates in the Western Ghats (100g pack).",
                        "/images/products/green-cardamom.jpg"
                ),
                new SeedProductSpec(
                        "Guntur Sun-Dried Red Chillies", "spices", primaryFarmer,
                        "260.00", "kg", 65,
                        "Guntur, Andhra Pradesh",
                        "Picked at full crimson ripeness and sun-cured for 12 days on clean farmyard tarpaulins with stems intact.",
                        "Deep-crimson whole dried chillies grown in Guntur and sun-cured on open farmyard mats for balanced natural colour and heat.",
                        "/images/products/red-chillies.jpg"
                ),
                new SeedProductSpec(
                        "Heirloom Kitchen Garden Seed Kit", "seeds", primaryFarmer,
                        "180.00", "pack", 45,
                        "Pollachi, Coimbatore, Tamil Nadu",
                        "Extracted from open-pollinated mother plants, fermented/washed clean, shade-dried, and germination-tested (>85%).",
                        "Open-pollinated heirloom vegetable seed packet bundle saved and tested at Kaveri Natural Farms for balcony pots and kitchen beds.",
                        "/images/products/kitchen-seed-kit.jpg"
                ),
                new SeedProductSpec(
                        "Organic Fenugreek & Mustard Sowing Seeds", "seeds", secondaryFarmer,
                        "110.00", "pack", 70,
                        "Kotagiri, Nilgiris, Tamil Nadu",
                        "Harvested from dry pods in late spring, winnowed by hand, and moisture-sealed without fungicide coatings.",
                        "Untreated high-germination fenugreek (methi) and mustard seeds from Kotagiri seed savers for microgreens and garden rows.",
                        "/images/products/sowing-seeds.jpg"
                ),
                new SeedProductSpec(
                        "Wild Forest Multiflora Honey", "others", secondaryFarmer,
                        "420.00", "litre", 30,
                        "Mudumalai, Nilgiris, Tamil Nadu",
                        "Extracted once per season from capped wild combs using sustainable smoke-free methods; coarse-strained without heating.",
                        "Raw, unfiltered golden multiflora honey harvested ethically from Western Ghats forest apiaries near Mudumalai.",
                        "/images/products/forest-honey.jpg"
                ),
                new SeedProductSpec(
                        "Wood-Pressed Virgin Sesame Oil", "others", primaryFarmer,
                        "380.00", "litre", 55,
                        "Kangeyam, Tiruppur, Tamil Nadu",
                        "Pressed fresh weekly from sun-dried sesame seeds in a slow-turning vaagai-wood chekku below 40°C with palm jaggery.",
                        "Cold-extracted vaagai-wood chekku gingelly oil pressed slowly in Kangeyam from sun-dried white and black sesame seeds.",
                        "/images/products/sesame-oil.jpg"
                ),
                // --- Expanded Vegetables (10 new -> 15 total) ---
                new SeedProductSpec(
                        "Fresh Mint Leaves", "vegetables", primaryFarmer,
                        "24.00", "pack", 90,
                        "Pollachi, Coimbatore, Tamil Nadu",
                        "Hand-snipped fragrant garden mint sprigs harvested at sunrise and wrapped in breathable damp-cloth bundles (150g).",
                        "Aromatic cooling green mint (pudina) leaves grown without chemical pesticides for chutneys, teas, and biryanis.",
                        "/images/products/mint-leaves.jpg"
                ),
                new SeedProductSpec(
                        "Crisp Green Curry Leaves", "vegetables", primaryFarmer,
                        "20.00", "pack", 120,
                        "Coimbatore, Tamil Nadu",
                        "Snipped fresh on the stem every morning from mature homestead curry-leaf trees to retain essential volatile oils (100g).",
                        "Vibrant aromatic native curry leaves packed fresh on stems for everyday South Indian tadka and spice blends.",
                        "/images/products/curry-leaves.jpg"
                ),
                new SeedProductSpec(
                        "Ooty Hill Carrots", "vegetables", secondaryFarmer,
                        "68.00", "kg", 110,
                        "Ooty, Nilgiris, Tamil Nadu",
                        "Pulled from cool Nilgiri terraced slopes at dawn, brushed clean in spring water without wax coating or bleaching.",
                        "Sweet, crunchy bright-orange Nilgiri hill carrots celebrated for natural beta-carotene and crisp snacking.",
                        "/images/products/ooty-carrots.jpg"
                ),
                new SeedProductSpec(
                        "Ooty Baby Potatoes", "vegetables", secondaryFarmer,
                        "54.00", "kg", 140,
                        "Ketty Valley, Nilgiris, Tamil Nadu",
                        "Hand-dug at early tuber maturity in cool Ketty Valley plots and dry-brushed to preserve delicate thin skins.",
                        "Creamy thin-skinned hill baby potatoes ideal for dum aloo, roasting, and homestyle curries.",
                        "/images/products/baby-potatoes.jpg"
                ),
                new SeedProductSpec(
                        "Fresh Green Drumsticks (Moringa)", "vegetables", deltaFarmer,
                        "72.00", "kg", 80,
                        "Karur, Tamil Nadu",
                        "Picked young and fleshy at 14-16 inch pod length every morning before woody fiber develops.",
                        "Tender succulent PKM-1 moringa drumsticks prized for sambar, avial, and nutrient-dense everyday cooking.",
                        "/images/products/moringa-drumsticks.jpg"
                ),
                new SeedProductSpec(
                        "Ridge Gourd (Peerkangai)", "vegetables", deltaFarmer,
                        "46.00", "kg", 95,
                        "Lalgudi, Tiruchirappalli, Tamil Nadu",
                        "Cut fresh from trellised pandal vines in the morning while ridges are crisp and interior seeds stay soft.",
                        "Hydrating tender ridge gourd grown along river-irrigated trellises, great for light kootu, chutney, and stir-fries.",
                        "/images/products/ridge-gourd.jpg"
                ),
                new SeedProductSpec(
                        "Ash Gourd (White Pumpkin)", "vegetables", primaryFarmer,
                        "38.00", "kg", 105,
                        "Kinathukadavu, Coimbatore, Tamil Nadu",
                        "Harvested at full white waxy-bloom maturity for extended shelf life and thick, sweet-cool flesh.",
                        "Traditional farm-ripened ash gourd (poosanikai) used for morning detox juice, halwas, and South Indian curries.",
                        "/images/products/ash-gourd.jpg"
                ),
                new SeedProductSpec(
                        "Tender Snake Gourd (Pudalangai)", "vegetables", deltaFarmer,
                        "40.00", "kg", 85,
                        "Kumbakonam, Thanjavur, Tamil Nadu",
                        "Hand-harvested young from high bamboo trellises to ensure slender, pale-green striped gourds with mild sweetness.",
                        "Low-calorie cooling snake gourd freshly picked for coconut kootu and wholesome everyday dishes.",
                        "/images/products/snake-gourd.jpg"
                ),
                new SeedProductSpec(
                        "Small Country Shallots (Sambar Onion)", "vegetables", spiceFarmer,
                        "84.00", "kg", 115,
                        "Perambalur, Tamil Nadu",
                        "Harvested at full dry-skin cure in Perambalur red soils and braided-dried for sharp aromatic sweetness.",
                        "Authentic pearl-sized Tamil Nadu sambar shallots rich in antioxidants and essential flavor for traditional gravies.",
                        "/images/products/shallots.jpg"
                ),
                new SeedProductSpec(
                        "Crisp Green Beans (French Beans)", "vegetables", secondaryFarmer,
                        "64.00", "kg", 95,
                        "Kotagiri, Nilgiris, Tamil Nadu",
                        "Hand-picked every two days at peak snap crispness and packed chilled to keep pods tender.",
                        "Stringless bright-green bush beans grown in cool mountain air, ideal for poriyal, pulao, and salads.",
                        "/images/products/french-beans.jpg"
                ),
                // --- Expanded Fruits (11 new -> 15 total) ---
                new SeedProductSpec(
                        "Red Banana (Sevvazhai)", "fruits", hillsFarmer,
                        "125.00", "dozen", 50,
                        "Kanyakumari, Tamil Nadu",
                        "Cut at three-quarter maturity and smoke-free ripened on farm racks until skins turn deep maroon-crimson.",
                        "Rich, creamy maroon-skinned Sevvazhai red bananas packed with natural potassium, vitamin B6, and caramel sweetness.",
                        "/images/products/red-banana.jpg"
                ),
                new SeedProductSpec(
                        "Madurai Mallika Sweet Guava", "fruits", deltaFarmer,
                        "76.00", "kg", 75,
                        "Ayakudi, Dindigul, Tamil Nadu",
                        "Hand-picked at pale-green-yellow blush stage in morning baskets to avoid bruising fragrant pink flesh.",
                        "Fragrant orchard guavas with soft rose-pink centers, high vitamin C, and crisp floral sweetness.",
                        "/images/products/pink-guava.jpg"
                ),
                new SeedProductSpec(
                        "Sweet Nendran Plantains", "fruits", hillsFarmer,
                        "110.00", "kg", 85,
                        "Palakkad & Pollachi Border, Western Ghats",
                        "Harvested at full plump maturity for both golden chips-stage frying and sweet steamed breakfast plantains.",
                        "Thick, golden-fleshed Nendran bananas prized across South India for steaming, pazham pori, and crispy chips.",
                        "/images/products/nendran-banana.jpg"
                ),
                new SeedProductSpec(
                        "Kodaikanal Hill Avocados", "fruits", hillsFarmer,
                        "240.00", "kg", 45,
                        "Thandikudi, Kodaikanal Hills, Tamil Nadu",
                        "Picked mature directly from high-altitude shade trees so fruit ripens evenly within 2-4 days at home.",
                        "Buttery Indian hill avocados (butter fruit) rich in healthy monounsaturated fats for smoothies and spreads.",
                        "/images/products/hill-avocado.jpg"
                ),
                new SeedProductSpec(
                        "Coorg Mandarin Oranges", "fruits", secondaryFarmer,
                        "135.00", "kg", 65,
                        "Kodagu (Coorg), Karnataka",
                        "Clipped carefully with stem buttons intact during peak cool-season harvest to retain sweet-tart juice.",
                        "Loose-jacket fragrant Coorg mandarins bursting with bright citrus aroma and easy-peel sweet segments.",
                        "/images/products/mandarin-oranges.jpg"
                ),
                new SeedProductSpec(
                        "Kanyakumari Pineapple", "fruits", hillsFarmer,
                        "92.00", "kg", 70,
                        "Vazhakulam & Kanyakumari Belt",
                        "Harvested at basal-eye golden blush for naturally high Brix sweetness without artificial yellowing sprays.",
                        "Juicy GI-style Mauritius pineapples with crisp golden flesh, minimal acidity, and intense tropical aroma.",
                        "/images/products/pineapple.jpg"
                ),
                new SeedProductSpec(
                        "Fresh Farm Watermelon", "fruits", deltaFarmer,
                        "34.00", "kg", 150,
                        "Tindivanam, Villupuram, Tamil Nadu",
                        "Vine-checked by tendril dry-down and hollow-thump testing before morning loading on straw beds.",
                        "Deep-ruby crisp watermelons grown in sandy coastal-belt plots for refreshing natural summer hydration.",
                        "/images/products/watermelon.jpg"
                ),
                new SeedProductSpec(
                        "Custard Apple (Sitaphal)", "fruits", primaryFarmer,
                        "118.00", "kg", 55,
                        "Krishnagiri, Tamil Nadu",
                        "Hand-picked when inter-segment crevices widen and cream over, cushioned individually in soft trays.",
                        "Honey-creamy hill orchard custard apples loaded with aromatic spoonable pulp and natural sweetness.",
                        "/images/products/custard-apple.jpg"
                ),
                new SeedProductSpec(
                        "Sweet Sapota (Chikoo)", "fruits", primaryFarmer,
                        "78.00", "kg", 80,
                        "Krishnagiri & Dharmapuri, Tamil Nadu",
                        "Harvested from dry-scurf rubbed fruits at full brown skin maturity and softened naturally in cotton baskets.",
                        "Malted brown-sugar sweet chikoo fruits rich in natural dietary fiber and creamy milkshake texture.",
                        "/images/products/sapota-chikoo.jpg"
                ),
                new SeedProductSpec(
                        "Indian Black Jamun (Naval)", "fruits", deltaFarmer,
                        "160.00", "kg", 40,
                        "Tiruchirappalli, Tamil Nadu",
                        "Shaken gently onto soft orchard tarps at deep purple-black ripeness and packed in shallow punnets same day.",
                        "Seasonal astringent-sweet black jamun berries valued in traditional nutrition for crisp tangy flavor.",
                        "/images/products/black-jamun.jpg"
                ),
                new SeedProductSpec(
                        "Fresh Fig Fruits (Athi)", "fruits", secondaryFarmer,
                        "220.00", "kg", 35,
                        "Dindigul, Tamil Nadu",
                        "Picked gently by gloved hands at soft droop maturity before sunrise and delivered chilled in cushioned boxes.",
                        "Delicate honey-sweet fresh farm figs packed with soluble fiber, minerals, and lush jammy centers.",
                        "/images/products/fresh-figs.jpg"
                ),
                // --- Expanded Grains (11 new -> 14 total) ---
                new SeedProductSpec(
                        "Mappillai Samba Red Rice", "grains", deltaFarmer,
                        "128.00", "kg", 110,
                        "Nagapattinam, Cauvery Delta, Tamil Nadu",
                        "Single-season 160-day traditional paddy threshed cleanly and single-milled to retain nutrient-rich red bran.",
                        "Ancient Tamil red rice celebrated for stamina, iron content, nutty flavor, and rich wholesome texture.",
                        "/images/products/red-rice.jpg"
                ),
                new SeedProductSpec(
                        "Karuppu Kavuni Black Rice", "grains", deltaFarmer,
                        "195.00", "kg", 75,
                        "Sivaganga & Karaikudi, Tamil Nadu",
                        "Slow-grown heirloom black paddy harvested dry, winnowed manually, and unpolished to preserve anthocyanins.",
                        "Antioxidant-rich forbidden heirloom black rice famous for traditional Chettinad sweet kavuni arisi and bowls.",
                        "/images/products/black-rice.jpg"
                ),
                new SeedProductSpec(
                        "Poongar Heritage Rice", "grains", deltaFarmer,
                        "118.00", "kg", 95,
                        "Mayiladuthurai, Tamil Nadu",
                        "90-day short-duration drought-resilient paddy harvested clean and minimally husked for daily cooking.",
                        "Soft-digesting traditional red-brown rice known in Tamil heritage for postnatal strength, idli batter, and kanji.",
                        "/images/products/poongar-rice.jpg"
                ),
                new SeedProductSpec(
                        "Unpolished Samai Little Millet", "grains", spiceFarmer,
                        "112.00", "kg", 90,
                        "Kolli Hills, Namakkal, Tamil Nadu",
                        "Cut by hand on hillside rainfed plots, sun-cured, and dehusked slowly in small rubber-sheller lots.",
                        "Light, fluffy low-glycemic little millet ideal as a daily rice substitute for pongal, pulao, and upma.",
                        "/images/products/little-millet.jpg"
                ),
                new SeedProductSpec(
                        "Varagu Kodo Millet", "grains", deltaFarmer,
                        "105.00", "kg", 85,
                        "Ariyalur, Tamil Nadu",
                        "Monsoon-fed Kodo millet cured dry for 6 weeks before traditional stone-cleaning to remove husk cleanly.",
                        "Mineral-dense unpolished Kodo millet rich in polyphenols, fiber, and nutty aroma for khichdi and dosas.",
                        "/images/products/kodo-millet.jpg"
                ),
                new SeedProductSpec(
                        "Kuthiraivali Barnyard Millet", "grains", spiceFarmer,
                        "116.00", "kg", 75,
                        "Salem, Tamil Nadu",
                        "Harvested at golden panicle stage, sun-dried on mud-plastered yards, and unbleached-milled fresh.",
                        "Fast-cooking soft barnyard millet (sanwa) high in iron and resistant starch for gentle everyday meals.",
                        "/images/products/barnyard-millet.jpg"
                ),
                new SeedProductSpec(
                        "Finger Millet (Ragi / Kezhvaragu)", "grains", primaryFarmer,
                        "68.00", "kg", 160,
                        "Hosur, Krishnagiri, Tamil Nadu",
                        "Hand-harvested mature earheads dried thoroughly on rocks and stone-cleaned whole for sprouting or milling.",
                        "Calcium-packed native red finger millet grains ideal for sprouted ragi malt, mudde, adai, and porridge.",
                        "/images/products/ragi-millet.jpg"
                ),
                new SeedProductSpec(
                        "Panivaragu Proso Millet", "grains", spiceFarmer,
                        "108.00", "kg", 65,
                        "Pudukkottai, Tamil Nadu",
                        "65-day quick rainfed crop harvested at uniform golden ripeness and gently dehusked without steaming.",
                        "Delicate protein-rich proso millet that cooks fluffy like couscous for salads, payasam, and tiffin dishes.",
                        "/images/products/proso-millet.jpg"
                ),
                new SeedProductSpec(
                        "Sorghum White Cholam", "grains", primaryFarmer,
                        "64.00", "kg", 140,
                        "Avinashi, Tiruppur, Tamil Nadu",
                        "Dryland winter cholam stalks sun-cured naturally before clean winnowing for bold pearly-white whole grains.",
                        "Gluten-free hardy white jowar whole grains great for soft rotis, dosa batter, and puffed millet snacks.",
                        "/images/products/white-sorghum.jpg"
                ),
                new SeedProductSpec(
                        "Khapli Emmer Whole Wheat", "grains", spiceFarmer,
                        "96.00", "kg", 100,
                        "Belagavi Border & Deccan Farms",
                        "Single-harvest hulled ancient Samba wheat cleaned cleanly in small lots with zero bleaching agents.",
                        "Ancient low-gluten long-grain Samba wheat celebrated for rich golden rotis, lapsi, and digestive ease.",
                        "/images/products/emmer-wheat.jpg"
                ),
                new SeedProductSpec(
                        "Red Poha (Flattened Red Rice)", "grains", deltaFarmer,
                        "92.00", "kg", 105,
                        "Thanjavur, Tamil Nadu",
                        "Traditional red paddy soaked in clean water, gently roasted, and roller-flattened fresh for crisp flakes.",
                        "Thick nutty red-rice aval flakes that stay soft yet non-mushy for kanda poha, sweet aval, and snacks.",
                        "/images/products/red-poha.jpg"
                ),
                // --- Expanded Pulses (11 new -> 14 total) ---
                new SeedProductSpec(
                        "Split Black Urad Dal (Ulundhu)", "pulses", deltaFarmer,
                        "158.00", "kg", 95,
                        "Nagapattinam, Tamil Nadu",
                        "Rice-fallow black gram split on traditional emery stones without chalk-powder glazing for fluffy batter.",
                        "High-fermentation white urad gota/split dal ideal for cloud-soft idlis, crispy vadas, and daily tempering.",
                        "/images/products/urad-dal.jpg"
                ),
                new SeedProductSpec(
                        "Whole Black Urad Gram", "pulses", primaryFarmer,
                        "164.00", "kg", 80,
                        "Villupuram, Tamil Nadu",
                        "Harvested at dark pod maturity, sun-dried to crisp 9% moisture, and gravity-sorted for bold whole beans.",
                        "Skin-on whole black urad beans packed with soluble fiber for slow-simmered dal makhani and traditional kali.",
                        "/images/products/whole-black-urad.jpg"
                ),
                new SeedProductSpec(
                        "Desi Kala Chana (Brown Chickpeas)", "pulses", spiceFarmer,
                        "124.00", "kg", 110,
                        "Vidarbha & Central Drylands",
                        "Winter-harvested desi chickpeas threshed cleanly and sun-cured whole for earthy aroma and firm bite.",
                        "High-protein small brown chickpeas ideal for spicy sundal, sprouted chaats, and rich homestyle gravies.",
                        "/images/products/kala-chana.jpg"
                ),
                new SeedProductSpec(
                        "Masoor Red Lentils (Split)", "pulses", deltaFarmer,
                        "136.00", "kg", 95,
                        "Bundelkhand Plains",
                        "Post-winter pods cleaned without artificial coloring or mineral oil so natural coral-orange hue shines.",
                        "Quick-cooking silky split red lentils rich in iron and folate for soups, comforting tadka dal, and stews.",
                        "/images/products/red-lentils.jpg"
                ),
                new SeedProductSpec(
                        "Kollu Horse Gram", "pulses", primaryFarmer,
                        "104.00", "kg", 120,
                        "Hosur & Dharmapuri, Tamil Nadu",
                        "Rainfed hill-slope kollu vines pulled at full dry rattle and threshed clean on stony drying yards.",
                        "Warming protein-rich Tamil Kollu horse gram treasured for peppery kollu rasam, paruppu podi, and chutneys.",
                        "/images/products/horse-gram.jpg"
                ),
                new SeedProductSpec(
                        "Karamani Cowpea (Lobia)", "pulses", deltaFarmer,
                        "128.00", "kg", 85,
                        "Tindivanam, Tamil Nadu",
                        "Harvested in clean summer pickings, dried evenly in open sun, and sorted free of stones or split husks.",
                        "Creamy black-eyed cowpeas that cook tender quickly for coconut sundal, adai, and hearty curries.",
                        "/images/products/cowpea-beans.jpg"
                ),
                new SeedProductSpec(
                        "Red Rajma Kidney Beans", "pulses", hillsFarmer,
                        "172.00", "kg", 75,
                        "Panchgani & Himalayan Foothill Co-op",
                        "Single-season mountain kidney beans cured on sunny rooftops and hand-winnowed for thin tender skins.",
                        "Glossy crimson rajma beans that turn velvety when simmered for comforting spiced tomato gravy.",
                        "/images/products/kidney-beans.jpg"
                ),
                new SeedProductSpec(
                        "Roasted Chana Dal (Pottukadalai)", "pulses", spiceFarmer,
                        "138.00", "kg", 100,
                        "Erode, Tamil Nadu",
                        "Split chickpeas dry-roasted in hot sea-salt sand drums in small batches for ultra-crunchy fresh snap.",
                        "Golden crunchy fried gram essential for coconut chutney, murukku flour, and instant energy laddus.",
                        "/images/products/roasted-chana-dal.jpg"
                ),
                new SeedProductSpec(
                        "Yellow Split Moong Dal", "pulses", deltaFarmer,
                        "145.00", "kg", 95,
                        "Karaikal & Virudhunagar, Tamil Nadu",
                        "Dehusked fresh from crisp green gram harvests without excessive polishing to keep nutty sweetness intact.",
                        "Light, easy-to-digest yellow split moong dal ideal for ven pongal, kootu, sweet payasam, and baby food.",
                        "/images/products/yellow-moong-dal.jpg"
                ),
                new SeedProductSpec(
                        "Dry Green Peas (Pattani)", "pulses", secondaryFarmer,
                        "122.00", "kg", 90,
                        "Ooty Foothill Farms, Tamil Nadu",
                        "Mature winter garden peas vine-dried slowly until pale emerald-green and packed moisture-tight.",
                        "Plump dried green peas perfect for soaking overnight into spicy street-style sundal, kurma, and patties.",
                        "/images/products/dry-green-peas.jpg"
                ),
                new SeedProductSpec(
                        "Mochai Field Beans (Hyacinth)", "pulses", primaryFarmer,
                        "142.00", "kg", 70,
                        "Thondamuthur, Coimbatore, Tamil Nadu",
                        "Winter-harvested broad field pods shelled by hand and sun-dried slowly for rich earthy flavor.",
                        "Traditional nutty Mochai dry beans indispensable for Pongal kuzhambu and festive mixed-veg curries.",
                        "/images/products/field-beans.jpg"
                ),
                // --- Expanded Spices (11 new -> 14 total) ---
                new SeedProductSpec(
                        "Wayanad Tellicherry Black Pepper", "spices", hillsFarmer,
                        "490.00", "pack", 65,
                        "Wayanad, Western Ghats, Kerala",
                        "Harvested late at golden-orange berry break for bold 4.8mm Tellicherry extra-bold peppercorns (500g).",
                        "Pungent piperine-rich shade-grown black peppercorns delivering complex citrusy heat for rasam and rubs.",
                        "/images/products/black-pepper.jpg"
                ),
                new SeedProductSpec(
                        "Unjha Whole Cumin Seeds (Jeera)", "spices", spiceFarmer,
                        "245.00", "pack", 90,
                        "Unjha, Mehsana, Gujarat",
                        "Cut early morning while dew prevents shattering, threshed clean, and aroma-sealed (500g).",
                        "Bold aromatic whole cumin seeds overflowing with warm essential oils for daily tempering and spice blends.",
                        "/images/products/cumin-seeds.jpg"
                ),
                new SeedProductSpec(
                        "Kota Whole Coriander Seeds (Dhania)", "spices", spiceFarmer,
                        "140.00", "pack", 110,
                        "Ramganj Mandi, Kota, Rajasthan",
                        "Harvested at light golden maturity and shade-cured to lock in bright lemony citrus notes (500g).",
                        "Plump golden-green dhania seeds ideal for grinding fresh sambar powder, rasam masala, and infusions.",
                        "/images/products/coriander-seeds.jpg"
                ),
                new SeedProductSpec(
                        "Unjha Green Fennel Seeds (Saunf)", "spices", spiceFarmer,
                        "190.00", "pack", 85,
                        "Unjha, Gujarat",
                        "Picked at emerald-green milk-seed stage and dried swiftly in ventilated shade sheds (500g).",
                        "Sweet, cooling bold green fennel seeds valued for mouth freshening, tea, and rich South Indian kurmas.",
                        "/images/products/fennel-seeds.jpg"
                ),
                new SeedProductSpec(
                        "Methi Fenugreek Seeds", "spices", spiceFarmer,
                        "115.00", "pack", 120,
                        "Nagaur, Rajasthan",
                        "Sickle-harvested golden pods dried cleanly and wind-winnowed for plump amber rectangular seeds (500g).",
                        "Nutty bittersweet vendhayam seeds indispensable for puffy idli batter, vatha kuzhambu, and pickles.",
                        "/images/products/fenugreek-seeds.jpg"
                ),
                new SeedProductSpec(
                        "Black Mustard Seeds (Kadugu)", "spices", primaryFarmer,
                        "98.00", "pack", 130,
                        "Dharapuram, Tiruppur, Tamil Nadu",
                        "Harvested when siliques turn golden-brown, threshed dry, and fine-sieved for uniform tiny pop seeds (500g).",
                        "Crisp pungent small black South Indian mustard seeds engineered for fragrant hot-oil crackling tempering.",
                        "/images/products/mustard-seeds.jpg"
                ),
                new SeedProductSpec(
                        "Kanyakumari Aromatic Cloves", "spices", hillsFarmer,
                        "395.00", "pack", 50,
                        "Maramalai, Kanyakumari, Tamil Nadu",
                        "Hand-picked unopened pink flower buds dried slowly on clean granite mats until rich reddish-brown (200g).",
                        "GI-heritage Kanyakumari whole cloves bursting with sweet eugenol oil for garam masala and teas.",
                        "/images/products/cloves.jpg"
                ),
                new SeedProductSpec(
                        "Ceylon Cinnamon Quills (Pattai)", "spices", hillsFarmer,
                        "320.00", "pack", 55,
                        "Courtallam & Tenkasi Hills, Tamil Nadu",
                        "Tender inner bark hand-peeled during monsoon sap flow and curled into papery multi-layered quills (250g).",
                        "Delicate, sweet true Ceylon-style cinnamon rolls (low coumarin) for biryanis, stews, and warm drinks.",
                        "/images/products/cinnamon-quills.jpg"
                ),
                new SeedProductSpec(
                        "Star Anise Pods (Anasipoo)", "spices", hillsFarmer,
                        "290.00", "pack", 45,
                        "Munnar & High Ranges, Western Ghats",
                        "Picked just before splitting and sun-dried slowly to preserve intact 8-pointed woody spice stars (200g).",
                        "Licorice-sweet intact star anise pods essential for authentic Chettinad masala, biryani, and spiced teas.",
                        "/images/products/star-anise.jpg"
                ),
                new SeedProductSpec(
                        "Seedless Farm Tamarind Slab", "spices", deltaFarmer,
                        "165.00", "kg", 95,
                        "Krishnagiri, Tamil Nadu",
                        "Mature brown pods deshelled and seeded manually under sun-drying, then pressed cleanly with zero salt brine.",
                        "Tangy golden-mahogany seedless village tamarind slab ready for pulikuzhambu, sambar, and chutneys.",
                        "/images/products/tamarind.jpg"
                ),
                new SeedProductSpec(
                        "Ooty Hill Garlic (Poondu)", "spices", secondaryFarmer,
                        "280.00", "kg", 75,
                        "Kodaikanal & Ooty Hills, Tamil Nadu",
                        "Cold-climate mountain bulbs cured in smoky loft bundles for 3 weeks to concentrate pungent allicin oils.",
                        "GI-famed fiery small mountain hill garlic bulbs celebrated for poondu kuzhambu, pickles, and immunity.",
                        "/images/products/hill-garlic.jpg"
                ),
                // --- Expanded Seeds (12 new -> 14 total) ---
                new SeedProductSpec(
                        "Raw Pumpkin Seeds (Pepitas)", "seeds", secondaryFarmer,
                        "260.00", "pack", 80,
                        "Nilgiri Foothills, Tamil Nadu",
                        "Hull-less oil-seed pumpkin kernels gently washed and low-temp sun-dried inside clean mesh trays (250g).",
                        "Crunchy emerald-green raw pepitas loaded with magnesium, zinc, and plant protein for bowls and snacking.",
                        "/images/products/pumpkin-seeds.jpg"
                ),
                new SeedProductSpec(
                        "Roasted Sunflower Kernels", "seeds", primaryFarmer,
                        "185.00", "pack", 95,
                        "Dharapuram, Tiruppur, Tamil Nadu",
                        "Dehulled oilseed kernels lightly dry-toasted without oil or added salt for crisp nutty crunch (250g).",
                        "Vitamin E-rich creamy sunflower seed kernels great for granola, trail mixes, and crunchy salads.",
                        "/images/products/sunflower-seeds.jpg"
                ),
                new SeedProductSpec(
                        "Brown Flax Seeds (Alsi)", "seeds", spiceFarmer,
                        "145.00", "pack", 100,
                        "Central Malwa Farms",
                        "Cold-cleaned whole shiny brown flax seeds winnowed from pesticide-free rabi harvests (500g).",
                        "Omega-3-packed nutty flax seeds ready for dry roasting into podi, smoothies, and multigrain breads.",
                        "/images/products/flax-seeds.jpg"
                ),
                new SeedProductSpec(
                        "Black Chia Microgreen Seeds", "seeds", secondaryFarmer,
                        "240.00", "pack", 75,
                        "Mysuru & Hassan Highlands",
                        "Post-flowering stalks hand-threshed dry and fine-sieved to 99.5% purity for soaking or sprouting (250g).",
                        "Soluble-fiber chia seeds that gel cleanly in water for overnight puddings, drinks, and quick microgreens.",
                        "/images/products/chia-seeds.jpg"
                ),
                new SeedProductSpec(
                        "White Hulled Sesame Seeds", "seeds", spiceFarmer,
                        "160.00", "pack", 90,
                        "Erode, Tamil Nadu",
                        "White-seeded summer crop rubbed gently and sun-bleached naturally without chemical whiteners (500g).",
                        "Toasty-sweet hulled white til sesame seeds ideal for sesame laddus, tahini, and crispy coatings.",
                        "/images/products/white-sesame-seeds.jpg"
                ),
                new SeedProductSpec(
                        "Black Gingelly Sesame Seeds", "seeds", primaryFarmer,
                        "175.00", "pack", 85,
                        "Kangeyam, Tiruppur, Tamil Nadu",
                        "Dried stacked bundles shaken onto clean cloth after pod opening for mineral-rich unhulled black seeds (500g).",
                        "Calcium-dense traditional black ellu sesame seeds prized for ellu podi, urundai, and oil pressing.",
                        "/images/products/black-sesame-seeds.jpg"
                ),
                new SeedProductSpec(
                        "Kalonji Nigella Seeds", "seeds", spiceFarmer,
                        "195.00", "pack", 65,
                        "Neemuch, Madhya Pradesh",
                        "Ripe seed capsules harvested early morning and separated gently on bamboo sieves to retain sharp aroma (250g).",
                        "Peppery-nutty jet-black kalonji seeds essential for naan, panch phoron five-spice, and mango pickles.",
                        "/images/products/nigella-seeds.jpg"
                ),
                new SeedProductSpec(
                        "Radish Microgreen Sowing Seeds", "seeds", secondaryFarmer,
                        "95.00", "pack", 110,
                        "Coonoor, Nilgiris, Tamil Nadu",
                        "High-germination (>92%) untreated Raphanus seeds stored in cool low-humidity foil pouches (100g).",
                        "Fast-sprouting 6-day spicy pink & green radish microgreen seeds for sunny kitchen windowsills.",
                        "/images/products/radish-seeds.jpg"
                ),
                new SeedProductSpec(
                        "Heirloom Okra & Brinjal Seed Pack", "seeds", primaryFarmer,
                        "130.00", "pack", 75,
                        "Pollachi, Coimbatore, Tamil Nadu",
                        "Hand-selected from healthy open-pollinated summer fruit pods, fermented clean, and ash-dusted against pests.",
                        "Dual backyard terrace planting pack containing traditional country bhindi and purple brinjal sowing seeds.",
                        "/images/products/okra-seeds.jpg"
                ),
                new SeedProductSpec(
                        "Coriander & Spinach Kitchen Seeds", "seeds", deltaFarmer,
                        "105.00", "pack", 95,
                        "Thanjavur Seed Bank, Tamil Nadu",
                        "Whole coriander schizocarps gently split-crushed alongside fresh winter palak seed lots for fast germination.",
                        "Grow-bag friendly dual leafy-greens seed pack designed for continuous cut-and-come-again kitchen harvests.",
                        "/images/products/spinach-seeds.jpg"
                ),
                new SeedProductSpec(
                        "Watermelon Melon Kernels (Magaj)", "seeds", deltaFarmer,
                        "230.00", "pack", 60,
                        "Tindivanam, Tamil Nadu",
                        "Extracted from sweet native seeded melons, washed clean, sun-cured, and mechanically hulled without bleach (250g).",
                        "Mild nutty white charmagaz melon kernels perfect for festive gravies, thandai drinks, and healthy mixes.",
                        "/images/products/melon-seeds.jpg"
                ),
                new SeedProductSpec(
                        "Sabja Sweet Basil Seeds", "seeds", hillsFarmer,
                        "150.00", "pack", 90,
                        "Theni, Tamil Nadu",
                        "Harvested from dried flowering basil spikes, winnowed manually, and double-sieved clean of chaff (250g).",
                        "Cooling Indian sweet basil tukmaria seeds that bloom jelly-soft in 5 minutes for rose milk and falooda.",
                        "/images/products/basil-seeds.jpg"
                ),
                // --- Expanded Others (12 new -> 14 total) ---
                new SeedProductSpec(
                        "Pollachi Cold-Pressed Coconut Oil", "others", primaryFarmer,
                        "340.00", "litre", 70,
                        "Pollachi, Coimbatore, Tamil Nadu",
                        "Pressed weekly from sun-dried sulphur-free ball copra in wooden chekkus and settled naturally without refining.",
                        "Sweet-aroma pure virgin-grade Pollachi coconut oil filtered through clean cotton cloth for cooking and hair care.",
                        "/images/products/coconut-oil.jpg"
                ),
                new SeedProductSpec(
                        "Tindivanam Wood-Pressed Groundnut Oil", "others", deltaFarmer,
                        "295.00", "litre", 85,
                        "Tindivanam, Villupuram, Tamil Nadu",
                        "Extracted slowly below 42°C from freshly shelled TMV-7 peanuts in traditional vagai wood-pressed mills.",
                        "Golden nutty cold-pressed peanut oil rich in natural MUFA with a high smoke point for daily Indian frying.",
                        "/images/products/groundnut-oil.jpg"
                ),
                new SeedProductSpec(
                        "A2 Gir Cow Cultured Bilona Ghee", "others", primaryFarmer,
                        "780.00", "litre", 35,
                        "Pollachi Gosala, Tamil Nadu",
                        "Slow-churned bi-directionally with wooden bilona from whole curd of pasture-grazed A2 cows and wood-fire clarified.",
                        "Granular golden Bilona A2 cow ghee bursting with caramel aroma and fat-soluble vitamins (500ml/litre).",
                        "/images/products/bilona-ghee.jpg"
                ),
                new SeedProductSpec(
                        "Udangudi Palm Jaggery (Karupatti)", "others", deltaFarmer,
                        "220.00", "kg", 80,
                        "Udangudi, Thoothukudi, Tamil Nadu",
                        "Fresh dawn-collected neera palm sap simmered in shallow pans over dried palmyra fronds with zero sugar adulteration.",
                        "GI-famed mineral-rich dark Udangudi karupatti blocks ideal for sukku malli coffee, pongal, and sweet treats.",
                        "/images/products/palm-jaggery.jpg"
                ),
                new SeedProductSpec(
                        "Erode Unrefined Cane Jaggery Powder", "others", spiceFarmer,
                        "115.00", "kg", 110,
                        "Gobichettipalayam, Erode, Tamil Nadu",
                        "Freshly crushed organic cane juice boiled gently with okra-stem clarifier instead of hydros chemicals.",
                        "Free-flowing golden-amber nattu sakkarai cane jaggery powder for sweetening coffee, milk, and traditional sweets.",
                        "/images/products/cane-jaggery.jpg"
                ),
                new SeedProductSpec(
                        "Pollachi Tender Green Coconuts", "others", primaryFarmer,
                        "48.00", "piece", 160,
                        "Anaimalai, Pollachi, Tamil Nadu",
                        "Lowered carefully by rope every morning at 7-month tender-water stage to preserve thin sweet malai.",
                        "Sweet electrolyte-packed tall-variety Pollachi ilaneer tender coconuts harvested fresh daily.",
                        "/images/products/tender-coconut.jpg"
                ),
                new SeedProductSpec(
                        "Fresh Farm Moringa Leaf Powder", "others", primaryFarmer,
                        "210.00", "pack", 75,
                        "Karur, Tamil Nadu",
                        "Tender leaves washed clean, shade-dried in solar-tunnel racks below 45°C to keep vivid emerald green color (250g).",
                        "Nutrient-dense murungai keerai superfood leaf powder packed with natural plant iron and antioxidants.",
                        "/images/products/moringa-powder.jpg"
                ),
                new SeedProductSpec(
                        "Nilgiri Orthodox Loose Green Tea", "others", secondaryFarmer,
                        "310.00", "pack", 60,
                        "Coonoor, Nilgiris, Tamil Nadu",
                        "Two leaves and a bud hand-plucked at 1,800m elevation, lightly steamed to halt oxidation, and rolled fresh (250g).",
                        "Crisp floral Nilgiri whole-leaf green tea with clean brisk liquor and zero bitterness when brewed gently.",
                        "/images/products/nilgiri-green-tea.jpg"
                ),
                new SeedProductSpec(
                        "Coorg Shade-Grown Arabica Coffee", "others", hillsFarmer,
                        "390.00", "pack", 55,
                        "Chikmagalur & Coorg Estates",
                        "Selective red-cherry pickings washed in mountain streams, sun-dried on raised tables, and medium-roasted (250g).",
                        "Velvety single-estate South Indian Arabica filter/bean roast offering smooth chocolate-caramel notes.",
                        "/images/products/arabica-coffee.jpg"
                ),
                new SeedProductSpec(
                        "Panruti Whole Cashew Nuts", "others", deltaFarmer,
                        "460.00", "pack", 65,
                        "Panruti, Cuddalore, Tamil Nadu",
                        "Steam-roasted in-shell, hand-shelled cleanly into W240 jumbo ivory wholes, and vacuum-sealed fresh (500g).",
                        "Creamy crisp Panruti sandy-soil cashew nuts celebrated for natural sweetness in kheer and snacks.",
                        "/images/products/cashew-nuts.jpg"
                ),
                new SeedProductSpec(
                        "Madurai Sundried Raisins (Kishmish)", "others", hillsFarmer,
                        "230.00", "pack", 75,
                        "Cumbum Valley, Theni, Tamil Nadu",
                        "Sweet seedless grapes dipped in organic sesame-ash emulsion and shade-dried for soft plump golden berries (500g).",
                        "Plump honey-sweet Cumbum valley raisins ideal for payasam, biryanis, baking, and everyday snacking.",
                        "/images/products/golden-raisins.jpg"
                ),
                new SeedProductSpec(
                        "Raw Country Peanuts (Groundnuts)", "others", deltaFarmer,
                        "135.00", "kg", 120,
                        "Pollachi & Tindivanam Farms",
                        "Rainfed bunch-type groundnut pods sun-cured thoroughly and shelled fresh with red papery skins intact.",
                        "High-oil crunchy raw country peanuts ready for boiling, pan-roasting into chutney, or homemade chikki.",
                        "/images/products/raw-peanuts.jpg"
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
                boolean updated = false;
                if (existing.getImageUrl() != null && existing.getImageUrl().startsWith("https://images.unsplash.com/")) {
                    existing.setImageUrl(spec.imageUrl());
                    updated = true;
                }
                if (existing.getOriginLocation() == null || existing.getOriginLocation().isBlank()) {
                    existing.setOriginLocation(spec.originLocation());
                    existing.setDescription(spec.description());
                    updated = true;
                }
                if (existing.getHarvestDetails() == null || existing.getHarvestDetails().isBlank()) {
                    existing.setHarvestDetails(spec.harvestDetails());
                    updated = true;
                }
                if (updated) {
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
                        .originLocation(spec.originLocation())
                        .harvestDetails(spec.harvestDetails())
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
