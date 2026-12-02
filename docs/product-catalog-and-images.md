# Product Catalog & Image Asset Verification Reference

> **Purpose of This Document:**  
> Every seeded produce item in VayalHub, every Farmer Studio quick preset, and every sample file inside [`demo-images/`](../demo-images/) is cataloged below with:
> 1. A **local preview thumbnail** and repository file path,
> 2. Its **original external source URL** (Unsplash / Wikimedia Commons),
> 3. A **plain-English visual description** of the actual photo,
> 4. Its **marketplace title, category, farm origin, price, unit, and customer-facing description**, and
> 5. Exact **where-used references** in code.

---

## How Produce Images Work in VayalHub

1. **Seeded Catalog Photos (`frontend/public/images/products/*.jpg`):**  
   22 pre-verified produce photographs stored directly inside the frontend public directory and served cleanly at `/images/products/<filename>.jpg`. [`DataInitializer.java`](../backend/src/main/java/com/app/agriven/config/DataInitializer.java) seeds all 22 products across two demo farms (`Kaveri Natural Farms` and `Nilgiri Orchard Collective`).
2. **Farmer Local Image Uploads (`POST /api/farmer/products/image`):**  
   Inside [`ProductFormModal.tsx`](../frontend/src/components/farmer/ProductFormModal.tsx), farmers can either paste an `https://` image link, pick one of 7 local crop presets, or click **Upload Image File** to send a `.jpg`, `.png`, or `.webp` image (up to `5 MB`) through [`catalogApi.uploadProductImage`](../frontend/src/api/catalogApi.ts). [`ImageStorageServiceImpl.java`](../backend/src/main/java/com/app/agriven/service/impl/ImageStorageServiceImpl.java) validates image magic bytes, saves the file under `${UPLOAD_DIR:uploads}/products/`, and [`WebMvcConfig.java`](../backend/src/main/java/com/app/agriven/config/WebMvcConfig.java) exposes it publicly at `/uploads/products/<uuid>.<ext>`.
3. **Sample Upload Library (`demo-images/`):**  
   Six extra verified agricultural photos live in [`demo-images/`](../demo-images/) so any tester or instructor can immediately test the local file upload feature from the Farmer Studio modal.
4. **Smart Cross-Origin Rendering ([`ProductImage.tsx`](../frontend/src/components/ProductImage.tsx)):**  
   Resolves `/uploads/...` paths against `BACKEND_ORIGIN` ([`client.ts`](../frontend/src/api/client.ts)), leaves `/images/...` and `https://...` URLs untouched, and falls back gracefully to a VayalHub `Sprout` badge on missing or unreadable images.

---

## 1. Curated 22-Product Seed Catalog ([`DataInitializer.java`](../backend/src/main/java/com/app/agriven/config/DataInitializer.java))

### Vegetables (5 Items)

| # | Preview & File Path | Product Details & Market Listing Description | Visual Image Description | Original Source URL |
| :---: | :--- | :--- | :--- | :--- |
| **1** | ![Organic Country Tomatoes](../frontend/public/images/products/country-tomatoes.jpg)<br>`/images/products/country-tomatoes.jpg` | **Organic Country Tomatoes**<br>Farm: *Kaveri Natural Farms*<br>**₹42.00 / kg** · Stock: `120`<br>*"Sun-ripened juicy country tomatoes harvested fresh every morning without synthetic sprays."* | Three glossy bright-red vine tomatoes with green stems and fine water droplets resting on a dark surface. | [Unsplash](https://images.unsplash.com/photo-1592924357228-91a4daadcfea?auto=format&fit=crop&w=800&q=80) |
| **2** | ![Fresh Red Onions](../frontend/public/images/products/red-onions.jpg)<br>`/images/products/red-onions.jpg` | **Fresh Red Onions**<br>Farm: *Kaveri Natural Farms*<br>**₹36.00 / kg** · Stock: `200`<br>*"Crisp, pungent farm-cured red onions sorted for everyday kitchen freshness."* | Tight harvest pile of papery purple-red onion bulbs showing natural outer skins. | [Unsplash](https://images.unsplash.com/photo-1618512496248-a07fe83aa8cb?auto=format&fit=crop&w=800&q=80) |
| **3** | ![Fresh Palak Spinach](../frontend/public/images/products/palak-spinach.jpg)<br>`/images/products/palak-spinach.jpg` | **Fresh Palak Spinach**<br>Farm: *Nilgiri Orchard Collective*<br>**₹32.00 / pack** · Stock: `85`<br>*"Tender iron-rich green palak spinach leaves harvested at dawn and packed clean (250g bunch)."* | Healthy broad, deep-green fresh spinach (*Spinacia oleracea*) leaves with crisp stems grown in nursery planters. | [Wikimedia Commons](https://commons.wikimedia.org/wiki/File:Spinach_leaves_1.jpg) |
| **4** | ![Tender Farm Okra](../frontend/public/images/products/tender-okra.jpg)<br>`/images/products/tender-okra.jpg` | **Tender Farm Okra (Ladies Finger)**<br>Farm: *Kaveri Natural Farms*<br>**₹48.00 / kg** · Stock: `95`<br>*"Crisp, slender dark-green bhindi pods picked young for daily stir-fries and sambar."* | Slender vertical green okra (*Abelmoschus esculentus*) pods growing naturally among leafy field stalks. | [Wikimedia Commons](https://commons.wikimedia.org/wiki/File:Hong_Kong_Okra_Aug_25_2012.JPG) |
| **5** | ![Glossy Violet Brinjal](../frontend/public/images/products/violet-brinjal.jpg)<br>`/images/products/violet-brinjal.jpg` | **Glossy Violet Brinjal (Eggplant)**<br>Farm: *Nilgiri Orchard Collective*<br>**₹44.00 / kg** · Stock: `110`<br>*"Deep-violet heirloom brinjals with creamy, low-seed flesh from loamy riverbeds."* | Three smooth, glossy deep-purple eggplants hanging beneath green foliage on a sunlit plant branch. | [Wikimedia Commons](https://commons.wikimedia.org/wiki/File:Solanum_melongena_24_08_2012_(1).JPG) |

### Fruits (4 Items)

| # | Preview & File Path | Product Details & Market Listing Description | Visual Image Description | Original Source URL |
| :---: | :--- | :--- | :--- | :--- |
| **6** | ![Yelakki Farm Bananas](../frontend/public/images/products/yelakki-bananas.jpg)<br>`/images/products/yelakki-bananas.jpg` | **Yelakki Farm Bananas**<br>Farm: *Kaveri Natural Farms*<br>**₹85.00 / dozen** · Stock: `60`<br>*"Naturally ripened honey-sweet Yelakki bananas sourced directly from Coimbatore groves."* | Clean bunch of five bright yellow ripe bananas photographed on a warm yellow studio backdrop. | [Unsplash](https://images.unsplash.com/photo-1571771894821-ce9b6c11b08e?auto=format&fit=crop&w=800&q=80) |
| **7** | ![Ratnagiri Alphonso Mangoes](../frontend/public/images/products/alphonso-mangoes.jpg)<br>`/images/products/alphonso-mangoes.jpg` | **Ratnagiri Alphonso Mangoes**<br>Farm: *Nilgiri Orchard Collective*<br>**₹640.00 / dozen** · Stock: `40`<br>*"Hay-ripened carbide-free Alphonso mangoes prized for saffron-gold pulp and floral sweetness."* | Whole plump golden-yellow ripe Alphonso mango resting horizontally on a clean bright surface. | [Unsplash](https://images.unsplash.com/photo-1553279768-865429fa0078?auto=format&fit=crop&w=800&q=80) |
| **8** | ![Red Lady Farm Papaya](../frontend/public/images/products/farm-papaya.jpg)<br>`/images/products/farm-papaya.jpg` | **Red Lady Farm Papaya**<br>Farm: *Kaveri Natural Farms*<br>**₹58.00 / kg** · Stock: `70`<br>*"Tree-ripened coral-orange Red Lady papayas rich in natural fiber and tropical sweetness."* | Sliced ripe papaya half showing vivid coral-orange flesh and glossy black seeds in its center cavity. | [Wikimedia Commons](https://commons.wikimedia.org/wiki/File:Papaya_half.jpg) |
| **9** | ![Ruby Bhagwa Pomegranates](../frontend/public/images/products/pomegranates.jpg)<br>`/images/products/pomegranates.jpg` | **Ruby Bhagwa Pomegranates**<br>Farm: *Nilgiri Orchard Collective*<br>**₹175.00 / kg** · Stock: `65`<br>*"Hand-graded orchard pomegranates packed with soft-seeded deep-crimson juicy arils."* | Whole crimson pomegranate beside an open half overflowing with glistening ruby seeds and fresh juice glass. | [Wikimedia Commons](https://commons.wikimedia.org/wiki/File:Pomegranate_Juice_(2019).jpg) |

### Grains (3 Items)

| # | Preview & File Path | Product Details & Market Listing Description | Visual Image Description | Original Source URL |
| :---: | :--- | :--- | :--- | :--- |
| **10** | ![Traditional Seeraga Samba Rice](../frontend/public/images/products/seeraga-samba-rice.jpg)<br>`/images/products/seeraga-samba-rice.jpg` | **Traditional Seeraga Samba Rice**<br>Farm: *Kaveri Natural Farms*<br>**₹115.00 / kg** · Stock: `150`<br>*"Aromatic heritage short-grain rice aged 12 months for authentic South Indian biryani and meals."* | Full-frame macro close-up of clean pearlescent short-grain raw white rice kernels. | [Unsplash](https://images.unsplash.com/photo-1586201375761-83865001e31c?auto=format&fit=crop&w=800&q=80) |
| **11** | ![Unpolished Thinai Foxtail Millet](../frontend/public/images/products/foxtail-millet.jpg)<br>`/images/products/foxtail-millet.jpg` | **Unpolished Thinai Foxtail Millet**<br>Farm: *Nilgiri Orchard Collective*<br>**₹98.00 / kg** · Stock: `80`<br>*"Slow-hulled rainfed Thinai millet rich in dietary fiber, minerals, and steady complex energy."* | Mature arching foxtail millet grain panicles ripening in sunlit green farmland. | [Wikimedia Commons](https://commons.wikimedia.org/wiki/File:Japanese_Foxtail_millet_02.jpg) |
| **12** | ![Native Kambu Pearl Millet](../frontend/public/images/products/pearl-millet.jpg)<br>`/images/products/pearl-millet.jpg` | **Native Kambu Pearl Millet**<br>Farm: *Kaveri Natural Farms*<br>**₹62.00 / kg** · Stock: `130`<br>*"Whole drought-hardy pearl millet grains ideal for traditional porridge, dosa batter, and rotis."* | Dense cultivated field of upright silvery-green pearl millet (*Pennisetum glaucum*) grain spikes. | [Wikimedia Commons](https://commons.wikimedia.org/wiki/File:Grain_millet,_early_grain_fill,_Tifton,_7-3-02.jpg) |

### Pulses (3 Items)

| # | Preview & File Path | Product Details & Market Listing Description | Visual Image Description | Original Source URL |
| :---: | :--- | :--- | :--- | :--- |
| **13** | ![Unpolished Toor Dal](../frontend/public/images/products/toor-dal.jpg)<br>`/images/products/toor-dal.jpg` | **Unpolished Toor Dal**<br>Farm: *Kaveri Natural Farms*<br>**₹148.00 / kg** · Stock: `90`<br>*"Stone-milled unpolished yellow pigeon peas retaining natural protein and earthy aroma."* | Mound of bright golden-yellow split pigeon peas (*toor dal*) pouring out from a tipped glass bowl onto white cloth. | [Wikimedia Commons](https://commons.wikimedia.org/wiki/File:Split_pigeon_peas.jpg) |
| **14** | ![Whole Green Moong Beans](../frontend/public/images/products/green-moong.jpg)<br>`/images/products/green-moong.jpg` | **Whole Green Moong Beans**<br>Farm: *Nilgiri Orchard Collective*<br>**₹132.00 / kg** · Stock: `100`<br>*"Clean farm-graded whole green gram ideal for sprouting, khichdi, and wholesome dals."* | Crisp studio cluster of small olive-green whole mung beans (*Vigna radiata*) on a clean neutral surface. | [Wikimedia Commons](https://commons.wikimedia.org/wiki/File:Mung_beans_(Vigna_radiata).jpg) |
| **15** | ![Bold Kabuli Chana](../frontend/public/images/products/kabuli-chana.jpg)<br>`/images/products/kabuli-chana.jpg` | **Bold Kabuli Chana (Chickpeas)**<br>Farm: *Kaveri Natural Farms*<br>**₹155.00 / kg** · Stock: `85`<br>*"Creamy bold-count white chickpeas sun-dried after single-origin winter harvest."* | Clear glass bowl brimming with golden dried chickpeas (*Kabuli chana*) sitting on a dark rustic tray. | [Unsplash](https://images.unsplash.com/photo-1515543904379-3d757afe72e4?auto=format&fit=crop&w=800&q=80) |

### Spices (3 Items)

| # | Preview & File Path | Product Details & Market Listing Description | Visual Image Description | Original Source URL |
| :---: | :--- | :--- | :--- | :--- |
| **16** | ![Erode Salem Turmeric Powder](../frontend/public/images/products/turmeric-powder.jpg)<br>`/images/products/turmeric-powder.jpg` | **Erode Salem Turmeric Powder**<br>Farm: *Kaveri Natural Farms*<br>**₹210.00 / pack** · Stock: `75`<br>*"High-curcumin sun-cured turmeric fingers cold-ground into 500g aroma-lock spice packs."* | Mound of vibrant saffron-orange ground turmeric powder with a carved wooden spice spoon resting beside it. | [Wikimedia Commons](https://commons.wikimedia.org/wiki/File:Turmeric_Powder.jpg) |
| **17** | ![Idukki Bold Green Cardamom](../frontend/public/images/products/green-cardamom.jpg)<br>`/images/products/green-cardamom.jpg` | **Idukki Bold Green Cardamom**<br>Farm: *Nilgiri Orchard Collective*<br>**₹340.00 / pack** · Stock: `50`<br>*"8mm shade-grown emerald cardamom pods harvested from misty hill estates (100g pack)."* | Whole aromatic green cardamom seed pods arranged alongside a small heap of freshly ground spice powder. | [Wikimedia Commons](https://commons.wikimedia.org/wiki/File:02017_0119_Kardamom,_Winter_in_den_Beskiden.jpg) |
| **18** | ![Guntur Sun-Dried Red Chillies](../frontend/public/images/products/red-chillies.jpg)<br>`/images/products/red-chillies.jpg` | **Guntur Sun-Dried Red Chillies**<br>Farm: *Kaveri Natural Farms*<br>**₹260.00 / kg** · Stock: `65`<br>*"Deep-crimson whole dried chillies sun-cured on open farmyard mats for balanced colour and heat."* | Glossy sun-dried crimson whole red chilli peppers hanging in a bundled natural drying string. | [Wikimedia Commons](https://commons.wikimedia.org/wiki/File:Dried_Korean_red_chillies.jpg) |

### Seeds (2 Items)

| # | Preview & File Path | Product Details & Market Listing Description | Visual Image Description | Original Source URL |
| :---: | :--- | :--- | :--- | :--- |
| **19** | ![Heirloom Kitchen Garden Seed Kit](../frontend/public/images/products/kitchen-seed-kit.jpg)<br>`/images/products/kitchen-seed-kit.jpg` | **Heirloom Kitchen Garden Seed Kit**<br>Farm: *Kaveri Natural Farms*<br>**₹180.00 / pack** · Stock: `45`<br>*"Open-pollinated heirloom vegetable seed packet bundle ready for balcony pots and kitchen beds."* | Organized lidded storage organizer box filled with labeled paper packets of heirloom vegetable and pepper seeds. | [Wikimedia Commons](https://commons.wikimedia.org/wiki/File:Seed_packets_stored_in_a_lidded_box.jpg) |
| **20** | ![Organic Fenugreek & Mustard Sowing Seeds](../frontend/public/images/products/sowing-seeds.jpg)<br>`/images/products/sowing-seeds.jpg` | **Organic Fenugreek & Mustard Sowing Seeds**<br>Farm: *Nilgiri Orchard Collective*<br>**₹110.00 / pack** · Stock: `70`<br>*"Untreated high-germination fenugreek (methi) and mustard seeds for microgreens and garden rows."* | Crisp close-up pile of clean golden-tan angular fenugreek (*methi*) sowing seeds arranged on a dark dish. | [Wikimedia Commons](https://commons.wikimedia.org/wiki/File:Fenugreek-methi-seeds.jpg) |

### Others (2 Items)

| # | Preview & File Path | Product Details & Market Listing Description | Visual Image Description | Original Source URL |
| :---: | :--- | :--- | :--- | :--- |
| **21** | ![Wild Forest Multiflora Honey](../frontend/public/images/products/forest-honey.jpg)<br>`/images/products/forest-honey.jpg` | **Wild Forest Multiflora Honey**<br>Farm: *Nilgiri Orchard Collective*<br>**₹420.00 / litre** · Stock: `30`<br>*"Raw, unfiltered golden multiflora honey harvested ethically from Western Ghats apiaries."* | Clear glass honey jar glowing golden in warm light with a wooden honey dipper dripping honey alongside biscuits. | [Wikimedia Commons](https://commons.wikimedia.org/wiki/File:Runny_hunny.jpg) |
| **22** | ![Wood-Pressed Virgin Sesame Oil](../frontend/public/images/products/sesame-oil.jpg)<br>`/images/products/sesame-oil.jpg` | **Wood-Pressed Virgin Sesame Oil**<br>Farm: *Kaveri Natural Farms*<br>**₹380.00 / litre** · Stock: `55`<br>*"Cold-extracted chekku gingelly oil pressed slowly from sun-dried white and black sesame seeds."* | Smooth stream of warm amber cold-pressed sesame oil pouring into a white ceramic saucer on a wooden surface. | [Wikimedia Commons](https://commons.wikimedia.org/wiki/File:Sesame_oil.jpg) |

---

## 2. Where Every Image & Preset Is Used in Code

| Code Location | What Uses These Images | Exact Behavior |
| :--- | :--- | :--- |
| [`DataInitializer.java`](../backend/src/main/java/com/app/agriven/config/DataInitializer.java) | Seeds and repairs all 22 `Product` rows on backend startup | Maps each item above to `/images/products/<filename>.jpg` across `farmer@vayalhub.com` and `anitha.farm@vayalhub.com`. |
| [`ProductFormModal.tsx`](../frontend/src/components/farmer/ProductFormModal.tsx) | 7 Quick Image Preset buttons (`IMAGE_PRESETS`) + **Upload Image File** | Quick-fills `/images/products/{country-tomatoes,palak-spinach,alphonso-mangoes,seeraga-samba-rice,turmeric-powder,kitchen-seed-kit,forest-honey}.jpg` OR calls `catalogApi.uploadProductImage(file)` for local image uploads (`<= 5 MB`). |
| [`ProductImage.tsx`](../frontend/src/components/ProductImage.tsx) | Renders thumbnails across all storefront, cart, modal, and admin screens | Prepends `BACKEND_ORIGIN` (`http://localhost:8080`) for `/uploads/...`, keeps `/images/...` and `https://...` intact, shows `Sprout` placeholder on error. |
| [`MarketplacePage.tsx`](../frontend/src/pages/MarketplacePage.tsx), [`ProductDetailsPage.tsx`](../frontend/src/pages/ProductDetailsPage.tsx), [`CartPage.tsx`](../frontend/src/pages/CartPage.tsx), [`FarmerDashboardPage.tsx`](../frontend/src/pages/FarmerDashboardPage.tsx), [`AdminDashboardPage.tsx`](../frontend/src/pages/AdminDashboardPage.tsx) | All customer, farmer, and admin product views | Display verified crop photography consistently in `h-48`, `h-80`, `h-24 w-full sm:w-28`, `h-44`, and `h-11 w-11` frames. |

---

## 3. Sample Demo Upload Images ([`demo-images/`](../demo-images/))

Use any of the six sample files below when testing **Farmer Studio → Add Produce → Upload Image File**:

| File Path | Preview | Visual Photo Description | External Source URL | Suggested Demo Product Fields |
| :--- | :---: | :--- | :--- | :--- |
| [`demo-images/fresh-mint-leaves.jpg`](../demo-images/fresh-mint-leaves.jpg) | ![Mint](../demo-images/fresh-mint-leaves.jpg) | Vibrant lush green garden spearmint (*pudina*) leaf bundle with crisp stems. | [Wikimedia Commons](https://commons.wikimedia.org/wiki/File:Fresh_Mint_leaves.jpg) | **Name:** *Fresh Garden Pudina Mint* · **Category:** `Vegetables` · **Price:** `₹25 / pack` · *"Picked crisp mint sprigs bundled every morning."* |
| [`demo-images/coriander-bunches.jpg`](../demo-images/coriander-bunches.jpg) | ![Coriander](../demo-images/coriander-bunches.jpg) | Fresh root-on dark green cilantro (*kothamalli*) herb bunches splayed on dark slate. | [Wikimedia Commons](https://commons.wikimedia.org/wiki/File:Bunches_of_coriander_leaves.jpg) | **Name:** *Root-On Fresh Coriander Bunch* · **Category:** `Vegetables` · **Price:** `₹20 / pack` · *"Aromatic field coriander washed and tied with moist roots."* |
| [`demo-images/tender-coconut.jpg`](../demo-images/tender-coconut.jpg) | ![Coconut](../demo-images/tender-coconut.jpg) | Bright daytime wooden cart piled high with fresh green tender coconuts in South India. | [Wikimedia Commons](https://commons.wikimedia.org/wiki/File:Coconuts_being_sold_in_Guntur.jpg) | **Name:** *Pollachi Green Tender Coconuts* · **Category:** `Fruits` · **Price:** `₹55 / pack` · *"Sweet-water green tender coconuts harvested from coastal groves."* |
| [`demo-images/jackfruit.jpg`](../demo-images/jackfruit.jpg) | ![Jackfruit](../demo-images/jackfruit.jpg) | Full textured spiky green-gold jackfruit hanging naturally against a sunlit tree trunk. | [Wikimedia Commons](https://commons.wikimedia.org/wiki/File:The_jackfruit_is_holding_on_to_the_tree.jpg) | **Name:** *Panruti Tree-Ripened Jackfruit* · **Category:** `Fruits` · **Price:** `₹65 / kg` · *"Honey-sweet firm-fleshed jackfruit cut fresh from homestead trees."* |
| [`demo-images/strawberry-box.jpg`](../demo-images/strawberry-box.jpg) | ![Strawberries](../demo-images/strawberry-box.jpg) | Woven wicker basket overflowing with plump bright-red ripe strawberries on green grass. | [Wikimedia Commons](https://commons.wikimedia.org/wiki/File:Strawberries_in_basket_2018_G1.jpg) | **Name:** *Nilgiri Hill Farm Strawberries* · **Category:** `Fruits` · **Price:** `₹190 / pack` · *"Hand-picked sweet highland strawberries in ventilated punnets."* |
| [`demo-images/curry-leaves.jpg`](../demo-images/curry-leaves.jpg) | ![Curry Leaves](../demo-images/curry-leaves.jpg) | Lush dense canopy of feathery emerald-green curry leaf (*kariveppilai*) compound sprigs. | [Wikimedia Commons](https://commons.wikimedia.org/wiki/File:Curry_Trees.jpg) | **Name:** *Native Organic Curry Leaves* · **Category:** `Spices` · **Price:** `₹30 / pack` · *"High-aroma backyard kariveppilai twigs grown zero-spray."* |

---

**Next Guides:** [README.md](../README.md) · [Architecture](architecture.md) · [Folder & File Guide](folder-and-file-guide.md)
