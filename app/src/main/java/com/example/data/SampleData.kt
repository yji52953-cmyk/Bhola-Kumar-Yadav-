package com.example.data

object SampleData {

    val indianVillages: List<VillageLocation> = listOf(
        // Uttar Pradesh - Lucknow
        VillageLocation("उत्तर प्रदेश", "लखनऊ", "बख्शी का तालाब", "चंद्रिका देवी", "कठवारा", 26.9950, 80.8920),
        VillageLocation("उत्तर प्रदेश", "लखनऊ", "बख्शी का तालाब", "अचरामऊ", "अचरामऊ", 26.9720, 80.9150),
        VillageLocation("उत्तर प्रदेश", "लखनऊ", "बख्शी का तालाब", "रुदही", "रुदही", 26.9600, 80.8750),
        VillageLocation("उत्तर प्रदेश", "लखनऊ", "मोहनलालगंज", "निगोहां", "निगोहां", 26.5820, 80.9850),
        VillageLocation("उत्तर प्रदेश", "लखनऊ", "मोहनलालगंज", "गोसाईंगंज", "कबीरपुर", 26.7580, 81.1120),
        // Uttar Pradesh - Barabanki
        VillageLocation("उत्तर प्रदेश", "बाराबंकी", "देवा", "देवा शरीफ", "बबुरीगांव", 27.0320, 81.1740),
        VillageLocation("उत्तर प्रदेश", "बाराबंकी", "रामनगर", "महादेवा", "लोधौरा", 27.0950, 81.4100),
        // Uttar Pradesh - Varanasi
        VillageLocation("उत्तर प्रदेश", "वाराणसी", "चिरईगांव", "चौबेपुर", "सुल्तानपुर", 25.4120, 83.0920),
        VillageLocation("उत्तर प्रदेश", "वाराणसी", "आराजी लाइन", "राजातालाब", "जक्खिनी", 25.2450, 82.8480),
        // Madhya Pradesh - Sehore & Indore
        VillageLocation("मध्य प्रदेश", "सीहोर", "इछावर", "भाऊखेड़ी", "भाऊखेड़ी", 23.0180, 77.0120),
        VillageLocation("मध्य प्रदेश", "सीहोर", "आष्टा", "कोठरी", "कोठरी", 23.0250, 76.7210),
        VillageLocation("मध्य प्रदेश", "इंदौर", "महू", "मानपुर", "शेरपुर", 22.4350, 75.6220),
        VillageLocation("मध्य प्रदेश", "इंदौर", "सांवेर", "धरमपुरी", "धरमपुरी", 22.9710, 75.8310),
        // Maharashtra - Nashik & Pune
        VillageLocation("महाराष्ट्र", "नासिक", "निफाड़", "पिंपलगांव", "पिंपलगांव बसवंत", 20.1680, 73.9920),
        VillageLocation("महाराष्ट्र", "पुणे", "बारामती", "माळेगांव", "माळेगांव बुद्रुक", 18.1480, 74.5150),
        // Telangana - Warangal
        VillageLocation("तेलंगाना", "वारंगल", "नरसमपेट", "मादन्नापेट", "मादन्नापेट", 17.9280, 79.8950),
        VillageLocation("तेलंगाना", "निज़ामाबाद", "बोधन", "सलूरा", "सलूरा", 18.6720, 77.9020),
        // Bihar - Nalanda
        VillageLocation("बिहार", "नालंदा", "राजगीर", "नेपुरा", "नेपुरा", 25.0310, 85.4180),
        VillageLocation("बिहार", "नालंदा", "हिलसा", "करौटा", "करौटा", 25.3180, 85.2840),
        // Rajasthan - Jaipur
        VillageLocation("राजस्थान", "जयपुर", "चौमू", "कालाडेरा", "कालाडेरा", 27.1520, 75.6420)
    )

    val defaultLocation: VillageLocation = indianVillages.first()

    fun states(): List<String> = indianVillages.map { it.state }.distinct()
    fun districts(state: String): List<String> =
        indianVillages.filter { it.state == state }.map { it.district }.distinct()
    fun blocks(state: String, district: String): List<String> =
        indianVillages.filter { it.state == state && it.district == district }.map { it.block }.distinct()
    fun panchayats(state: String, district: String, block: String): List<String> =
        indianVillages.filter { it.state == state && it.district == district && it.block == block }
            .map { it.panchayat }.distinct()
    fun villages(state: String, district: String, block: String, panchayat: String): List<VillageLocation> =
        indianVillages.filter {
            it.state == state && it.district == district && it.block == block && it.panchayat == panchayat
        }

    fun nearestVillage(lat: Double, lng: Double): VillageLocation {
        return indianVillages.minByOrNull { calculateDistanceKm(lat, lng, it.latitude, it.longitude) }
            ?: defaultLocation
    }

    val initialListings: List<MarketplaceListing> = listOf(
        MarketplaceListing(
            id = "sample_tractor_1",
            titleHi = "महिंद्रा 575 DI पुराना ट्रैक्टर (बढ़िया कंडीशन)",
            titleEn = "Mahindra 575 DI Used Tractor",
            category = ListingCategory.MACHINERY,
            mode = ListingMode.SELL,
            priceRupees = 385000,
            priceUnitHi = "कुल कीमत",
            quantityHi = "2019 मॉडल • 1,450 घंटे",
            descriptionHi = "इंजन बिल्कुल नया जैसा, चारों टायर 80% बचे हैं। कागज़ पूरे हैं, खेत पर आकर चलाकर देख सकते हैं।",
            sellerName = "रामेश्वर यादव",
            phone = "9839112233",
            state = "उत्तर प्रदेश",
            district = "लखनऊ",
            block = "बख्शी का तालाब",
            panchayat = "अचरामऊ",
            village = "अचरामऊ",
            latitude = 26.9720,
            longitude = 80.9150,
            drawableKey = "img_tractor_sample"
        ),
        MarketplaceListing(
            id = "sample_wheat_1",
            titleHi = "शरबती देसी गेहूँ (साफ और सूखा)",
            titleEn = "Sharbati Desi Wheat",
            category = ListingCategory.CROPS,
            mode = ListingMode.SELL,
            priceRupees = 2450,
            priceUnitHi = "प्रति क्विंटल",
            quantityHi = "25 क्विंटल उपलब्ध",
            descriptionHi = "बोरी में पैक साफ शरबती गेहूँ। मंडी से सीधे कम दाम में खरीदें। घर पहुँच सेवा पास के गाँव में।",
            sellerName = "सुरेश मौर्य",
            phone = "9415223344",
            state = "उत्तर प्रदेश",
            district = "लखनऊ",
            block = "बख्शी का तालाब",
            panchayat = "रुदही",
            village = "रुदही",
            latitude = 26.9600,
            longitude = 80.8750,
            drawableKey = "img_crop_wheat"
        ),
        MarketplaceListing(
            id = "sample_cow_1",
            titleHi = "गिर नस्ल की दुधारू गाय (14 लीटर दूध)",
            titleEn = "Gir Dairy Cow (14L Milk/day)",
            category = ListingCategory.LIVESTOCK,
            mode = ListingMode.SELL,
            priceRupees = 52000,
            priceUnitHi = "1 गाय (बछड़े सहित)",
            quantityHi = "दूसरा ब्यात • 14 ली/दिन",
            descriptionHi = "शांत स्वभाव की स्वस्थ गिर गाय, दोनों समय मिलाकर 14 लीटर गाढ़ा दूध देती है। बछिया साथ में है।",
            sellerName = "प्रेमचंद वर्मा",
            phone = "9935445566",
            state = "उत्तर प्रदेश",
            district = "बाराबंकी",
            block = "देवा",
            panchayat = "देवा शरीफ",
            village = "बबुरीगांव",
            latitude = 27.0320,
            longitude = 81.1740,
            drawableKey = "img_livestock_cow"
        ),
        MarketplaceListing(
            id = "sample_tractor_rent_1",
            titleHi = "रोटावेटर के साथ ट्रैक्टर किराए पर",
            titleEn = "Tractor + Rotavator for Rent",
            category = ListingCategory.MACHINERY,
            mode = ListingMode.RENT,
            priceRupees = 750,
            priceUnitHi = "प्रति घंटा",
            quantityHi = "डीजल सहित • 6 फीट रोटावेटर",
            descriptionHi = "जुताई और खेत तैयार करने के लिए अनुभवी ड्राइवर और डीजल सहित ट्रैक्टर किराए पर तुरंत उपलब्ध।",
            sellerName = "दिनेश सिंह",
            phone = "9793556677",
            state = "उत्तर प्रदेश",
            district = "लखनऊ",
            block = "बख्शी का तालाब",
            panchayat = "चंद्रिका देवी",
            village = "कठवारा",
            latitude = 26.9990,
            longitude = 80.8990,
            drawableKey = "img_tractor_sample"
        ),
        MarketplaceListing(
            id = "sample_harvester_rent_1",
            titleHi = "गेहूँ-धान कंबाइन हार्वेस्टर किराए पर",
            titleEn = "Combine Harvester on Rent",
            category = ListingCategory.MACHINERY,
            mode = ListingMode.RENT,
            priceRupees = 1400,
            priceUnitHi = "प्रति एकड़",
            quantityHi = "तेज़ कटाई • भूसा विकल्प",
            descriptionHi = "गेहूँ व धान कटाई के लिए बड़ी कंबाइन मशीन। 10 एकड़ से ज्यादा पर विशेष छूट।",
            sellerName = "हरपाल सिंह",
            phone = "9450667788",
            state = "उत्तर प्रदेश",
            district = "लखनऊ",
            block = "मोहनलालगंज",
            panchayat = "गोसाईंगंज",
            village = "कबीरपुर",
            latitude = 26.7580,
            longitude = 81.1120,
            drawableKey = "img_tractor_sample"
        ),
        MarketplaceListing(
            id = "sample_buffalo_1",
            titleHi = "मुर्रा भैंस (12 लीटर दूध रोज़)",
            titleEn = "Murrah Buffalo (12L Milk)",
            category = ListingCategory.LIVESTOCK,
            mode = ListingMode.SELL,
            priceRupees = 68000,
            priceUnitHi = "1 भैंस",
            quantityHi = "तीसरा ब्यात • स्वस्थ",
            descriptionHi = "शुद्ध मुर्रा नस्ल की भैंस, टीकाकरण पूरा है। किसान भाई सुबह-शाम दूध दुह कर देख सकते हैं।",
            sellerName = "महेश पाल",
            phone = "9838778899",
            state = "उत्तर प्रदेश",
            district = "लखनऊ",
            block = "बख्शी का तालाब",
            panchayat = "अचरामऊ",
            village = "अचरामऊ",
            latitude = 26.9790,
            longitude = 80.9100,
            drawableKey = "img_livestock_cow"
        ),
        MarketplaceListing(
            id = "sample_thresher_1",
            titleHi = "मल्टी-क्रॉप थ्रेशर मशीन + स्प्रे पंप",
            titleEn = "Multi-Crop Thresher & Spray Pump",
            category = ListingCategory.MACHINERY,
            mode = ListingMode.SELL,
            priceRupees = 92000,
            priceUnitHi = "कुल कीमत",
            quantityHi = "2 साल पुरानी • चालू हालत",
            descriptionHi = "गेहूँ, सरसों, चना सबकी मड़ाई के लिए उपयुक्त थ्रेशर मशीन। साथ में बैटरी स्प्रे पंप मुफ्त।",
            sellerName = "अशोक पटेल",
            phone = "9616889900",
            state = "मध्य प्रदेश",
            district = "सीहोर",
            block = "इछावर",
            panchayat = "भाऊखेड़ी",
            village = "भाऊखेड़ी",
            latitude = 23.0180,
            longitude = 77.0120,
            drawableKey = "img_tractor_sample"
        ),
        MarketplaceListing(
            id = "sample_land_1",
            titleHi = "सिंचाई बोरवेल वाली 2 बीघा उपजाऊ ज़मीन",
            titleEn = "2 Bigha Irrigated Farm Land",
            category = ListingCategory.LAND,
            mode = ListingMode.SELL,
            priceRupees = 1250000,
            priceUnitHi = "कुल 2 बीघा",
            quantityHi = "पक्की सड़क से लगी • बोरवेल",
            descriptionHi = "दोमट उपजाऊ मिट्टी, बिजली ट्यूबवेल लगा हुआ है। खतौनी साफ है।",
            sellerName = "विनोद शुक्ला",
            phone = "9451990011",
            state = "उत्तर प्रदेश",
            district = "लखनऊ",
            block = "बख्शी का तालाब",
            panchayat = "रुदही",
            village = "रुदही",
            latitude = 26.9550,
            longitude = 80.8800,
            drawableKey = "img_crop_wheat"
        )
    )

    val seedsAndFertilizers: List<SeedFertilizerItem> = listOf(
        SeedFertilizerItem(
            id = "sf_1",
            nameHi = "नीम कोटेड यूरिया (45 किग्रा बोरी)",
            nameEn = "Neem Coated Urea (45 kg Bag)",
            typeHi = "खाद (Fertilizer)",
            brand = "IFFCO (इफको)",
            priceRupees = 267,
            unitHi = "प्रति 45 किग्रा बोरी (सरकारी दर)",
            shopNameHi = "किसान सेवा सहकारी समिति, बीकेटी",
            village = "कठवारा",
            block = "बख्शी का तालाब",
            latitude = 26.9930,
            longitude = 80.8960,
            phone = "9839001122",
            inStock = true,
            certified = true
        ),
        SeedFertilizerItem(
            id = "sf_2",
            nameHi = "डीएपी (DAP 18-46-0) 50 किग्रा",
            nameEn = "DAP Fertilizer 50 kg",
            typeHi = "खाद (Fertilizer)",
            brand = "KRIBHCO (कृभको)",
            priceRupees = 1350,
            unitHi = "प्रति 50 किग्रा बोरी",
            shopNameHi = "अन्नदाता कृषि केंद्र",
            village = "अचरामऊ",
            block = "बख्शी का तालाब",
            latitude = 26.9720,
            longitude = 80.9150,
            phone = "9415112200",
            inStock = true,
            certified = true
        ),
        SeedFertilizerItem(
            id = "sf_3",
            nameHi = "HD-2967 प्रमाणित गेहूँ बीज (40 किग्रा)",
            nameEn = "HD-2967 Certified Wheat Seed",
            typeHi = "प्रमाणित बीज (Seed)",
            brand = "NSC (राष्ट्रीय बीज निगम)",
            priceRupees = 1680,
            unitHi = "प्रति 40 किग्रा बोरी",
            shopNameHi = "सरकारी बीज गोदाम, देवा",
            village = "बबुरीगांव",
            block = "देवा",
            latitude = 27.0320,
            longitude = 81.1740,
            phone = "9935223311",
            inStock = true,
            certified = true
        ),
        SeedFertilizerItem(
            id = "sf_4",
            nameHi = "नैनो यूरिया लिक्विड (500 मिली बोतल)",
            nameEn = "IFFCO Nano Urea Liquid 500ml",
            typeHi = "तरल खाद (Nano Fertilizer)",
            brand = "IFFCO Nano",
            priceRupees = 225,
            unitHi = "प्रति 500 मिली (1 एकड़ हेतु)",
            shopNameHi = "जय जवान कृषि सेवा केंद्र",
            village = "रुदही",
            block = "बख्शी का तालाब",
            latitude = 26.9600,
            longitude = 80.8750,
            phone = "9793445522",
            inStock = true,
            certified = true
        ),
        SeedFertilizerItem(
            id = "sf_5",
            nameHi = "साग-सब्ज़ी हाइब्रिड बीज किट (टमाटर, भिंडी, मिर्च)",
            nameEn = "Hybrid Vegetable Seed Kit",
            typeHi = "सब्ज़ी बीज (Veg Seeds)",
            brand = "Pusa Certified",
            priceRupees = 340,
            unitHi = "प्रति 5-पैक कॉम्बो",
            shopNameHi = "हरित क्रांति एग्रो सेंटर",
            village = "निगोहां",
            block = "मोहनलालगंज",
            latitude = 26.5820,
            longitude = 80.9850,
            phone = "9838667733",
            inStock = true,
            certified = true
        ),
        SeedFertilizerItem(
            id = "sf_6",
            nameHi = "नीम तेल जैविक कीटनाशक (1 लीटर)",
            nameEn = "Neem Oil Organic Pesticide 1L",
            typeHi = "दवाई / कीटनाशक (Pesticide)",
            brand = "Kisan Rakshak",
            priceRupees = 410,
            unitHi = "प्रति 1 लीटर बोतल",
            shopNameHi = "अन्नदाता कृषि केंद्र",
            village = "अचरामऊ",
            block = "बख्शी का तालाब",
            latitude = 26.9720,
            longitude = 80.9150,
            phone = "9415112200",
            inStock = true,
            certified = true
        )
    )
}
