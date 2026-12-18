package com.example.data

object IndiaStatesDirectory {

    data class StateEntry(
        val nameHi: String,
        val nameEn: String,
        val centerLat: Double,
        val centerLng: Double,
        val majorDistricts: List<String>
    )

    val allStatesAndUts: List<StateEntry> = listOf(
        StateEntry(
            "उत्तर प्रदेश", "Uttar Pradesh", 26.8467, 80.9462,
            listOf("लखनऊ", "बाराबंकी", "वाराणसी", "प्रयागराज", "कानपुर नगर", "अयोध्या", "गोरखपुर", "मेरठ", "आगरा", "बरेली", "झाँसी", "मथुरा", "अलीगढ़", "मुरादाबाद", "सहारनपुर", "जौनपुर", "आजमगढ़", "गाज़ीपुर", "सीतापुर", "हरदोई")
        ),
        StateEntry(
            "बिहार", "Bihar", 25.5941, 85.1376,
            listOf("पटना", "नालंदा", "गया", "मुजफ्फरपुर", "भागलपुर", "दरभंगा", "पूर्णिया", "सारण", "वैशाली", "बेगूसराय", "भोजपुर", "रोहतास", "मधुबनी", "समस्तीपुर", "पूर्वी चंपारण", "पश्चिमी चंपारण", "सीवान", "गोपालगंज", "बक्सर", "नवादा")
        ),
        StateEntry(
            "मध्य प्रदेश", "Madhya Pradesh", 23.2599, 77.4126,
            listOf("भोपाल", "इंदौर", "सीहोर", "उज्जैन", "जबलपुर", "ग्वालियर", "सागर", "रीवा", "सतना", "देवास", "विदिशा", "रायसेन", "होशंगाबाद", "धार", "रतलाम", "मंदसौर", "नीमच", "छिंदवाड़ा", "बैतूल", "खंडवा")
        ),
        StateEntry(
            "महाराष्ट्र", "Maharashtra", 19.7515, 75.7139,
            listOf("पुणे", "नासिक", "नागपुर", "अहमदनगर", "कोल्हापुर", "सातारा", "सांगली", "सोलापुर", "छत्रपति संभाजीनगर", "जलगांव", "अमरावती", "अकोला", "लातूर", "नांदेड़", "ठाणे", "पालघर", "रायगढ़", "रत्नागिरी", "बुलढाणा", "यवतमाल")
        ),
        StateEntry(
            "राजस्थान", "Rajasthan", 26.9124, 75.7873,
            listOf("जयपुर", "जोधपुर", "उदयपुर", "कोटा", "अजमेर", "बीकानेर", "अलवर", "भरतपुर", "सीकर", "नागौर", "भीलवाड़ा", "चित्तौड़गढ़", "पाली", "बाड़मेर", "श्रीगंगानगर", "हनुमानगढ़", "झुंझुनूं", "टोंक", "सवाई माधोपुर", "जालौर")
        ),
        StateEntry(
            "तेलंगाना", "Telangana", 17.3850, 78.4867,
            listOf("हैदराबाद", "वारंगल", "निज़ामाबाद", "करीमनगर", "खम्मम", "नलगोंडा", "महबूबनगर", "आदिलाबाद", "मेडक", "रंगारेड्डी", "संगारेड्डी", "सिद्दीपेट", "सूर्यापेट", "मंचेरियल", "जगित्याल")
        ),
        StateEntry(
            "आंध्र प्रदेश", "Andhra Pradesh", 15.9129, 79.7400,
            listOf("विजयवाड़ा (एनटीआर)", "गुंटूर", "विशाखापत्तनम", "तिरुपति", "कुरनूल", "अनंतपुर", "कडप्पा", "नेल्लोर", "प्रकाशम", "पूर्वी गोदावरी", "पश्चिमी गोदावरी", "चित्तूर", "श्रीकाकुलम", "विजयनगरम")
        ),
        StateEntry(
            "हरियाणा", "Haryana", 29.0588, 76.0856,
            listOf("करनाल", "हिसार", "रोहतक", "पानीपत", "सोनीपत", "गुरुग्राम", "फरीदाबाद", "अंबाला", "कुरुक्षेत्र", "सिरसा", "भिवानी", "जींद", "कैथल", "रेवाड़ी", "झज्जर", "यमुनानगर", "फतेहाबाद")
        ),
        StateEntry(
            "पंजाब", "Punjab", 31.1471, 75.3412,
            listOf("लुधियाना", "अमृतसर", "जालंधर", "पटियाला", "बठिंडा", "संगरूर", "मोगा", "फिरोजपुर", "गुरदासपुर", "होशियारपुर", "फाजिल्का", "मुक्तसर", "मनसा", "बरनाला", "तरनतारन")
        ),
        StateEntry(
            "गुजरात", "Gujarat", 22.2587, 71.1924,
            listOf("अहमदाबाद", "सूरत", "वडोदरा", "राजकोट", "आनंद", "मेहसाणा", "बनासकांठा", "साबरकांठा", "भावनगर", "जामनगर", "जूनागढ़", "कच्छ", "भरूच", "खेड़ा", "गांधीनगर")
        ),
        StateEntry(
            "छत्तीसगढ़", "Chhattisgarh", 21.2787, 81.8661,
            listOf("रायपुर", "दुर्ग", "बिलासपुर", "राजनांदगांव", "धमतरी", "महासमुंद", "कोरबा", "रायगढ़", "जांजगीर-चांपा", "बस्तर", "सरगुजा", "कांकेर")
        ),
        StateEntry(
            "झारखंड", "Jharkhand", 23.6102, 85.2799,
            listOf("रांची", "हजारीबाग", "धनबाद", "बोकारो", "पूर्वी सिंहभूम", "पलामू", "गिरिडीह", "देवघर", "दुमका", "गुमला", "चतरा", "गढ़वा")
        ),
        StateEntry(
            "उत्तराखंड", "Uttarakhand", 30.0668, 79.0193,
            listOf("देहरादून", "हरिद्वार", "उधम सिंह नगर", "नैनीताल", "अल्मोड़ा", "पौड़ी गढ़वाल", "टिहरी गढ़वाल", "पिथौरागढ़", "चमोली", "उत्तरकाशी")
        ),
        StateEntry(
            "हिमाचल प्रदेश", "Himachal Pradesh", 31.1048, 77.1734,
            listOf("शिमला", "कांगड़ा", "मंडी", "सोलन", "हमीरपुर", "ऊना", "कुल्लू", "सिरमौर", "चंबा", "बिलासपुर")
        ),
        StateEntry(
            "पश्चिम बंगाल", "West Bengal", 22.9868, 87.8550,
            listOf("कोलकाता", "पूर्व बर्धमान", "पश्चिम मेदिनीपुर", "हुगली", "नदिया", "मुर्शिदाबाद", "मालदा", "बांकुड़ा", "बीरभूम", "उत्तर 24 परगना", "दक्षिण 24 परगना", "जलपाईगुड़ी")
        ),
        StateEntry(
            "ओडिशा", "Odisha", 20.9517, 85.0985,
            listOf("खुर्दा", "कटक", "पुरी", "गंजाप", "संबलपुर", "बालासोर", "मयूरभंज", "बरगढ़", "कालाहांडी", "कोरापुट", "सुंदरगढ़")
        ),
        StateEntry(
            "कर्नाटक", "Karnataka", 15.3173, 75.7139,
            listOf("बेंगलुरु ग्रामीण", "मैसूर", "बेलगावी", "धारवाड़", "हुबली", "मंड्या", "तुमकुरु", "शिमोगा", "हासन", "कलबुर्गी", "रायचूर", "विजयपुरा", "दावणगेरे")
        ),
        StateEntry(
            "तमिलनाडु", "Tamil Nadu", 11.1271, 78.6569,
            listOf("चेन्नई", "कोयंबटूर", "मदुरै", "तंजावुर", "तिरुचिरापल्ली", "सलेम", "इरोड", "तिरुपुर", "वेल्लोर", "तिरुनेलवेली", "कन्याकुमारी", "डिंडीगुल")
        ),
        StateEntry(
            "केरल", "Kerala", 10.8505, 76.2711,
            listOf("तिरुवनंतपुरम", "एर्नाकुलम", "त्रिशूर", "पलक्कड़", "कोझीकोड", "मलप्पुरम", "वायनाड", "इडुक्की", "कन्नूर", "कोट्टायम")
        ),
        StateEntry(
            "असम", "Assam", 26.2006, 92.9376,
            listOf("कामरूप", "डिब्रूगढ़", "जोरहाट", "नागांव", "कछार", "सोनितपुर", "बारपेटा", "धुबरी", "तिनसुकिया", "गोलाघाट")
        ),
        StateEntry("अरुणाचल प्रदेश", "Arunachal Pradesh", 28.2180, 94.7278, listOf("ईटानगर (पापुम पारे)", "तवांग", "लोहित", "पश्चिम सियांग", "चंगलांग")),
        StateEntry("गोवा", "Goa", 15.2993, 74.1240, listOf("उत्तरी गोवा", "दक्षिणी गोवा")),
        StateEntry("मणिपुर", "Manipur", 24.6637, 93.9063, listOf("इंफाल पश्चिम", "इंफाल पूर्व", "थौबल", "बिष्णुपुर", "चूड़ाचांदपुर")),
        StateEntry("मेघालय", "Meghalaya", 25.4670, 91.3662, listOf("पूर्वी खासी हिल्स", "पश्चिम गारो हिल्स", "री-भोई", "जैंतिया हिल्स")),
        StateEntry("मिज़ोरम", "Mizoram", 23.1645, 92.9376, listOf("आइजोल", "लुंगलेई", "चम्फाई", "कोलासिब")),
        StateEntry("नागालैंड", "Nagaland", 26.1584, 94.5624, listOf("कोहिमा", "दीमापुर", "मोकोकचुंग", "वोखा")),
        StateEntry("सिक्किम", "Sikkim", 27.5330, 88.5122, listOf("गंगटोक", "नामची", "ग्यालशिंग", "मंगन")),
        StateEntry("त्रिपुरा", "Tripura", 23.9408, 91.9882, listOf("पश्चिम त्रिपुरा", "दक्षिण त्रिपुरा", "गोमती", "धलाई", "उनाकोटी")),
        StateEntry("दिल्ली (NCT)", "Delhi", 28.7041, 77.1025, listOf("नई दिल्ली", "उत्तरी दिल्ली", "दक्षिणी दिल्ली", "पूर्वी दिल्ली", "पश्चिमी दिल्ली", "नजफगढ़ (दक्षिण पश्चिम)")),
        StateEntry("जम्मू और कश्मीर", "Jammu and Kashmir", 33.7782, 76.5762, listOf("जम्मू", "श्रीनगर", "अनंतनाग", "बारामूला", "कठुआ", "उधमपुर", "सांबा")),
        StateEntry("लद्दाख", "Ladakh", 34.1526, 77.5771, listOf("लेह", "कारगिल")),
        StateEntry("चंडीगढ़", "Chandigarh", 30.7333, 76.7794, listOf("चंडीगढ़")),
        StateEntry("पुडुचेरी", "Puducherry", 11.9416, 79.8083, listOf("पुडुचेरी", "कराईकल", "माहे", "यनम")),
        StateEntry("अंडमान और निकोबार", "Andaman and Nicobar", 11.7401, 92.6586, listOf("दक्षिण अंडमान", "उत्तर और मध्य अंडमान", "निकोबार")),
        StateEntry("दादरा नगर हवेली व दमन दीव", "Dadra & Nagar Haveli and Daman & Diu", 20.4283, 72.8397, listOf("दमन", "दीव", "सिलवासा")),
        StateEntry("लक्षद्वीप", "Lakshadweep", 10.5667, 72.6417, listOf("कवरत्ती", "अगाती", "मिनिकॉय"))
    )

    fun allStateNames(): List<String> = allStatesAndUts.map { it.nameHi }

    fun findState(query: String): StateEntry? {
        val q = query.trim().lowercase()
        if (q.isBlank()) return null
        return allStatesAndUts.firstOrNull {
            it.nameHi.lowercase() == q ||
                it.nameEn.lowercase() == q ||
                it.nameHi.lowercase().contains(q) ||
                it.nameEn.lowercase().contains(q) ||
                q.contains(it.nameEn.lowercase())
        }
    }

    fun districtsForState(stateName: String): List<String> {
        val fromSamples = SampleData.districts(stateName)
        val fromDirectory = findState(stateName)?.majorDistricts.orEmpty()
        return (fromSamples + fromDirectory).distinct()
    }

    fun coordinatesForStateOrNearest(
        stateName: String,
        districtName: String,
        fallbackLat: Double,
        fallbackLng: Double
    ): Pair<Double, Double> {
        val exactVillage = SampleData.indianVillages.firstOrNull {
            it.state.equals(stateName.trim(), ignoreCase = true) &&
                it.district.equals(districtName.trim(), ignoreCase = true)
        }
        if (exactVillage != null) return exactVillage.latitude to exactVillage.longitude

        val stateVillage = SampleData.indianVillages.firstOrNull {
            it.state.equals(stateName.trim(), ignoreCase = true)
        }
        if (stateVillage != null) return stateVillage.latitude to stateVillage.longitude

        val entry = findState(stateName)
        if (entry != null) return entry.centerLat to entry.centerLng

        return fallbackLat to fallbackLng
    }
}
