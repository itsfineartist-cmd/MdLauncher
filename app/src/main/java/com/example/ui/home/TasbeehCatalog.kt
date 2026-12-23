package com.example.ui.home

import androidx.compose.runtime.Immutable

private val ARABIC_DIACRITICS_REGEX = Regex("[\u064B-\u065F\u0670\u06D6-\u06ED\u0640]")

fun stripArabicDiacritics(input: String): String =
    input.replace(ARABIC_DIACRITICS_REGEX, "")

enum class TasbeehCategory(val label: String) {
    ALL("All (99)"),
    SAVED("My Counts"),
    ESSENTIAL("Essential"),
    ISTIGHFAR("Istighfar"),
    DUROOD("Durood"),
    PROTECTION("Protection"),
    DUAS("Duas"),
    ASMA("Asma-ul-Husna"),
    CUSTOM("Custom"),
}

@Immutable
data class TasbeehPresetItem(
    val id: String,
    val arabic: String,
    val transliteration: String,
    val meaning: String,
    val defaultTarget: Int,
    val category: TasbeehCategory,
    val isCustom: Boolean = false,
)

@Immutable
data class TasbeehMemoryEntry(
    val id: String,
    val arabic: String,
    val transliteration: String = "",
    val meaning: String = "",
    val currentCount: Int = 0,
    val target: Int = 33,
    val allTimeCount: Int = 0,
    val isCustom: Boolean = false,
)

@Immutable
data class TasbeehDisplayItem(
    val id: String,
    val indexNumber: Int,
    val arabic: String,
    val transliteration: String,
    val meaning: String,
    val currentCount: Int,
    val target: Int,
    val allTimeCount: Int,
    val category: TasbeehCategory,
    val isCustom: Boolean,
)

fun buildTasbeehCatalog(
    memories: Map<String, TasbeehMemoryEntry>,
): List<TasbeehDisplayItem> {
    val builtIn = best99TasbeehCatalog().mapIndexed { idx, preset ->
        val plainPreset = stripArabicDiacritics(preset.arabic)
        val mem = memories[preset.id]
            ?: memories.values.firstOrNull {
                it.arabic == preset.arabic || stripArabicDiacritics(it.arabic) == plainPreset
            }
        TasbeehDisplayItem(
            id = preset.id,
            indexNumber = idx + 1,
            arabic = preset.arabic,
            transliteration = preset.transliteration,
            meaning = preset.meaning,
            currentCount = mem?.currentCount ?: 0,
            target = mem?.target ?: preset.defaultTarget,
            allTimeCount = mem?.allTimeCount ?: 0,
            category = preset.category,
            isCustom = false,
        )
    }
    val builtInIds = builtIn.mapTo(mutableSetOf()) { it.id }
    val builtInPlainArabic = builtIn.mapTo(mutableSetOf()) { stripArabicDiacritics(it.arabic) }
    var nextIndex = builtIn.size + 1
    val customItems = memories.values
        .filter {
            it.id !in builtInIds &&
                stripArabicDiacritics(it.arabic) !in builtInPlainArabic &&
                it.arabic.isNotBlank()
        }
        .sortedBy { it.arabic.lowercase() }
        .map { mem ->
            TasbeehDisplayItem(
                id = mem.id,
                indexNumber = nextIndex++,
                arabic = mem.arabic,
                transliteration = mem.transliteration.ifBlank { "Custom Dhikr" },
                meaning = mem.meaning.ifBlank { "Personal Tasbeeh" },
                currentCount = mem.currentCount,
                target = mem.target,
                allTimeCount = mem.allTimeCount,
                category = TasbeehCategory.CUSTOM,
                isCustom = true,
            )
        }
    return builtIn + customItems
}

fun findTasbeehIdByArabic(
    arabic: String,
    memories: Map<String, TasbeehMemoryEntry> = emptyMap(),
): String {
    val clean = arabic.trim()
    val cleanPlain = stripArabicDiacritics(clean)
    best99TasbeehCatalog().firstOrNull {
        it.arabic == clean || stripArabicDiacritics(it.arabic) == cleanPlain
    }?.let { return it.id }
    memories.values.firstOrNull {
        it.arabic == clean || stripArabicDiacritics(it.arabic) == cleanPlain
    }?.let { return it.id }
    val slug = cleanPlain.lowercase()
        .replace(Regex("[^a-z0-9]+"), "_")
        .trim('_')
        .take(24)
    return if (slug.isNotEmpty()) "custom_$slug" else "custom_${clean.hashCode().toUInt()}"
}

fun best99TasbeehCatalog(): List<TasbeehPresetItem> = BEST_99_TASBEEH_LIST

private val BEST_99_TASBEEH_LIST: List<TasbeehPresetItem> = listOf(
    // 1–16: Essential Daily Tasbeeh & Tahmid
    TasbeehPresetItem("subhanallah", "سُبْحَانَ اللَّهِ", "SubhanAllah", "Glory be to Allah", 33, TasbeehCategory.ESSENTIAL),
    TasbeehPresetItem("alhamdulillah", "الْحَمْدُ لِلَّهِ", "Alhamdulillah", "All praise belongs to Allah", 33, TasbeehCategory.ESSENTIAL),
    TasbeehPresetItem("allahu_akbar", "اللَّهُ أَكْبَرُ", "Allahu Akbar", "Allah is the Greatest", 34, TasbeehCategory.ESSENTIAL),
    TasbeehPresetItem("la_ilaha_illallah", "لَا إِلٰهَ إِلَّا اللَّهُ", "La ilaha illAllah", "There is no deity worthy of worship except Allah", 100, TasbeehCategory.ESSENTIAL),
    TasbeehPresetItem("subhanallahi_wa_bihamdihi", "سُبْحَانَ اللَّهِ وَبِحَمْدِهِ", "SubhanAllahi wa bihamdihi", "Glory and praise be to Allah", 100, TasbeehCategory.ESSENTIAL),
    TasbeehPresetItem("subhanallahil_azeem", "سُبْحَانَ اللَّهِ الْعَظِيمِ", "SubhanAllahil-Azeem", "Glory be to Allah the Supreme", 33, TasbeehCategory.ESSENTIAL),
    TasbeehPresetItem("subhan_bihamdihi_azeem", "سُبْحَانَ اللَّهِ وَبِحَمْدِهِ، سُبْحَانَ اللَّهِ الْعَظِيمِ", "SubhanAllahi wa bihamdihi SubhanAllahil-Azeem", "Heavy on the scale, beloved to Al-Rahman", 33, TasbeehCategory.ESSENTIAL),
    TasbeehPresetItem("tasbih_kamil", "سُبْحَانَ اللَّهِ وَالْحَمْدُ لِلَّهِ وَلَا إِلٰهَ إِلَّا اللَّهُ وَاللَّهُ أَكْبَرُ", "SubhanAllah walHamdulillah wa la ilaha illAllah wallahu Akbar", "The four most beloved words to Allah", 33, TasbeehCategory.ESSENTIAL),
    TasbeehPresetItem("tahlil_kamil", "لَا إِلٰهَ إِلَّا اللَّهُ وَحْدَهُ لَا شَرِيكَ لَهُ، لَهُ الْمُلْكُ وَلَهُ الْحَمْدُ وَهُوَ عَلَىٰ كُلِّ شَيْءٍ قَدِيرٌ", "La ilaha illAllahu wahdahu la sharika lah...", "Oneness, sovereignty, and power belong to Allah", 100, TasbeehCategory.ESSENTIAL),
    TasbeehPresetItem("la_hawla", "لَا حَوْلَ وَلَا قُوَّةَ إِلَّا بِاللَّهِ", "La hawla wa la quwwata illa billah", "A treasure from the treasures of Paradise", 33, TasbeehCategory.ESSENTIAL),
    TasbeehPresetItem("alhamdulillah_hamdan_kathiran", "الْحَمْدُ لِلَّهِ حَمْدًا كَثِيرًا طَيِّبًا مُبَارَكًا فِيهِ", "Alhamdulillahi hamdan kathiran tayyiban mubarakan fih", "Abundant, pure, blessed praise to Allah", 33, TasbeehCategory.ESSENTIAL),
    TasbeehPresetItem("alhamdulillah_ala_kulli_hal", "الْحَمْدُ لِلَّهِ عَلَىٰ كُلِّ حَالٍ", "Alhamdulillahi 'ala kulli hal", "Praise be to Allah in every condition", 33, TasbeehCategory.ESSENTIAL),
    TasbeehPresetItem("subhanallahi_adada_khalqih", "سُبْحَانَ اللَّهِ وَبِحَمْدِهِ عَدَدَ خَلْقِهِ وَرِضَا نَفْسِهِ وَزِنَةَ عَرْشِهِ وَمِدَادَ كَلِمَاتِهِ", "SubhanAllahi wa bihamdihi 'adada khalqihi...", "Praise equal to creation, His pleasure & Throne", 3, TasbeehCategory.ESSENTIAL),
    TasbeehPresetItem("allah_akbar_kabira", "اللَّهُ أَكْبَرُ كَبِيرًا وَالْحَمْدُ لِلَّهِ كَثِيرًا وَسُبْحَانَ اللَّهِ بُكْرَةً وَأَصِيلًا", "Allahu Akbar kabira walHamdulillahi kathira...", "Greatness & praise morning and evening", 33, TasbeehCategory.ESSENTIAL),
    TasbeehPresetItem("mashallah", "مَا شَاءَ اللَّهُ لَا قُوَّةَ إِلَّا بِاللَّهِ", "Ma sha'Allahu la quwwata illa billah", "What Allah wills; power is only by Allah", 33, TasbeehCategory.ESSENTIAL),
    TasbeehPresetItem("bismillah", "بِسْمِ اللَّهِ الرَّحْمٰنِ الرَّحِيمِ", "Bismillahir-Rahmanir-Rahim", "In the name of Allah, Most Merciful", 33, TasbeehCategory.ESSENTIAL),

    // 17–28: Istighfar & Tawbah
    TasbeehPresetItem("astaghfirullah", "أَسْتَغْفِرُ اللَّهَ", "Astaghfirullah", "I seek forgiveness from Allah", 100, TasbeehCategory.ISTIGHFAR),
    TasbeehPresetItem("astaghfirullah_wa_atubu", "أَسْتَغْفِرُ اللَّهَ وَأَتُوبُ إِلَيْهِ", "Astaghfirullaha wa atubu ilayh", "I seek Allah's forgiveness and repent to Him", 100, TasbeehCategory.ISTIGHFAR),
    TasbeehPresetItem("astaghfirullah_azeem", "أَسْتَغْفِرُ اللَّهَ الْعَظِيمَ الَّذِي لَا إِلٰهَ إِلَّا هُوَ الْحَيَّ الْقَيُّومَ وَأَتُوبُ إِلَيْهِ", "Astaghfirullahal-Azeem alladhi la ilaha illa Huwa...", "Seeking forgiveness from the Ever-Living", 33, TasbeehCategory.ISTIGHFAR),
    TasbeehPresetItem("rabbighfirli", "رَبِّ اغْفِرْ لِي وَتُبْ عَلَيَّ إِنَّكَ أَنْتَ التَّوَّابُ الرَّحِيمُ", "Rabbighfir li wa tub 'alayya innaka Antat-Tawwabur-Rahim", "Forgive me & accept my repentance", 100, TasbeehCategory.ISTIGHFAR),
    TasbeehPresetItem("dua_yunus", "لَا إِلٰهَ إِلَّا أَنْتَ سُبْحَانَكَ إِنِّي كُنْتُ مِنَ الظَّالِمِينَ", "La ilaha illa Anta subhanaka inni kuntu minaz-zalimin", "Tasbih of Prophet Yunus (AS) in distress", 33, TasbeehCategory.ISTIGHFAR),
    TasbeehPresetItem("allahumma_ighfir_li", "اللَّهُمَّ اغْفِرْ لِي ذَنْبِي كُلَّهُ دِقَّهُ وَجِلَّهُ", "Allahummaghfir li dhanbi kullahu", "Forgive all my sins, small and great", 33, TasbeehCategory.ISTIGHFAR),
    TasbeehPresetItem("allahumma_innaka_afuwwun", "اللَّهُمَّ إِنَّكَ عَفُوٌّ تُحِبُّ الْعَفْوَ فَاعْفُ عَنِّي", "Allahumma innaka 'Afuwwun tuhibbul-'afwa fa'fu 'anni", "O Allah, You love to pardon, so pardon me", 33, TasbeehCategory.ISTIGHFAR),
    TasbeehPresetItem("sayyidul_istighfar_short", "اللَّهُمَّ أَنْتَ رَبِّي لَا إِلٰهَ إِلَّا أَنْتَ خَلَقْتَنِي وَأَنَا عَبْدُكَ", "Allahumma Anta Rabbi la ilaha illa Anta...", "Master Supplication for Forgiveness", 3, TasbeehCategory.ISTIGHFAR),
    TasbeehPresetItem("rabbi_inni_zalamtu", "رَبِّ إِنِّي ظَلَمْتُ نَفْسِي فَاغْفِرْ لِي", "Rabbi inni zalamtu nafsi faghfir li", "My Lord, I have wronged myself, forgive me", 33, TasbeehCategory.ISTIGHFAR),
    TasbeehPresetItem("allahumma_ighfir_ummah", "اللَّهُمَّ اغْفِرْ لِلْمُؤْمِنِينَ وَالْمُؤْمِنَاتِ", "Allahummaghfir lil-mu'minina wal-mu'minat", "Forgive all believing men and women", 27, TasbeehCategory.ISTIGHFAR),
    TasbeehPresetItem("subhanakallahumma_istighfar", "سُبْحَانَكَ اللَّهُمَّ وَبِحَمْدِكَ أَسْتَغْفِرُكَ وَأَتُوبُ إِلَيْكَ", "SubhanakAllahumma wa bihamdika astaghfiruka...", "Praise and repentance at gathering's end", 3, TasbeehCategory.ISTIGHFAR),
    TasbeehPresetItem("ya_tawwab", "يَا تَوَّابُ تُبْ عَلَيْنَا", "Ya Tawwab tub 'alayna", "O Acceptor of Repentance, turn to us", 33, TasbeehCategory.ISTIGHFAR),

    // 29–38: Durood & Salawat upon the Prophet (SAW)
    TasbeehPresetItem("salawat_short", "صَلَّى اللَّهُ عَلَيْهِ وَسَلَّمَ", "Sallallahu 'alayhi wa sallam", "May Allah's peace & blessings be upon him", 100, TasbeehCategory.DUROOD),
    TasbeehPresetItem("allahumma_salli_ala_muhammad", "اللَّهُمَّ صَلِّ عَلَىٰ مُحَمَّدٍ وَعَلَىٰ آلِ مُحَمَّدٍ", "Allahumma salli 'ala Muhammad wa 'ala ali Muhammad", "Send blessings upon Muhammad and his family", 100, TasbeehCategory.DUROOD),
    TasbeehPresetItem("allahumma_salli_wa_sallim", "اللَّهُمَّ صَلِّ وَسَلِّمْ عَلَىٰ نَبِيِّنَا مُحَمَّدٍ", "Allahumma salli wa sallim 'ala nabiyyina Muhammad", "Peace and blessings upon our Prophet", 100, TasbeehCategory.DUROOD),
    TasbeehPresetItem("salawat_ibrahim", "اللَّهُمَّ صَلِّ عَلَىٰ مُحَمَّدٍ وَعَلَىٰ آلِ مُحَمَّدٍ كَمَا صَلَّيْتَ عَلَىٰ إِبْرَاهِيمَ", "Allahumma salli 'ala Muhammad... kama sallayta 'ala Ibrahim", "Durood Ibrahim prayer of blessings", 10, TasbeehCategory.DUROOD),
    TasbeehPresetItem("jazallahu_anna_muhammad", "جَزَى اللَّهُ عَنَّا سَيِّدَنَا مُحَمَّدًا صَلَّى اللَّهُ عَلَيْهِ وَسَلَّمَ مَا هُوَ أَهْلُهُ", "JazAllahu 'anna sayyidana Muhammadan ma huwa ahluh", "Reward our Prophet as he deserves", 33, TasbeehCategory.DUROOD),
    TasbeehPresetItem("sallallahu_ala_muhammad", "صَلَّى اللَّهُ عَلَىٰ مُحَمَّدٍ", "Sallallahu 'ala Muhammad", "Blessings of Allah be upon Muhammad", 100, TasbeehCategory.DUROOD),
    TasbeehPresetItem("allahumma_barik", "اللَّهُمَّ بَارِكْ عَلَىٰ مُحَمَّدٍ وَعَلَىٰ آلِ مُحَمَّدٍ", "Allahumma barik 'ala Muhammad wa 'ala ali Muhammad", "Shower grace upon Muhammad and his family", 33, TasbeehCategory.DUROOD),
    TasbeehPresetItem("salawat_ummiyy", "اللَّهُمَّ صَلِّ عَلَىٰ مُحَمَّدٍ النَّبِيِّ الْأُمِّيِّ وَعَلَىٰ آلِهِ وَسَلِّمْ", "Allahumma salli 'ala Muhammadin-Nabiyyil-Ummiyy", "Blessings upon the Unlettered Prophet", 33, TasbeehCategory.DUROOD),
    TasbeehPresetItem("friday_durood", "اللَّهُمَّ صَلِّ وَسَلِّمْ وَبَارِكْ عَلَىٰ سَيِّدِنَا مُحَمَّدٍ", "Allahumma salli wa sallim wa barik 'ala sayyidina Muhammad", "Recommended Salawat for Jumu'ah", 100, TasbeehCategory.DUROOD),
    TasbeehPresetItem("salawat_taslim", "إِنَّ اللَّهَ وَمَلَائِكَتَهُ يُصَلُّونَ عَلَى النَّبِيِّ يَا أَيُّهَا الَّذِينَ آمَنُوا صَلُّوا عَلَيْهِ وَسَلِّمُوا تَسْلِيمًا", "Sallu 'alayhi wa sallimu taslima", "Quranic Salawat reminder", 10, TasbeehCategory.DUROOD),

    // 39–51: Protection, Morning/Evening & Reliance
    TasbeehPresetItem("hasbunallah", "حَسْبُنَا اللَّهُ وَنِعْمَ الْوَكِيلُ", "HasbunAllahu wa ni'mal-wakil", "Allah is sufficient for us, Best Disposer of affairs", 33, TasbeehCategory.PROTECTION),
    TasbeehPresetItem("hasbiyallah", "حَسْبِيَ اللَّهُ لَا إِلٰهَ إِلَّا هُوَ عَلَيْهِ تَوَكَّلْتُ وَهُوَ رَبُّ الْعَرْشِ الْعَظِيمِ", "HasbiyAllahu la ilaha illa Huwa 'alayhi tawakkaltu...", "Allah suffices me; upon Him I rely", 7, TasbeehCategory.PROTECTION),
    TasbeehPresetItem("bismillah_la_yadurru", "بِسْمِ اللَّهِ الَّذِي لَا يَضُرُّ مَعَ اسْمِهِ شَيْءٌ فِي الْأَرْضِ وَلَا فِي السَّمَاءِ وَهُوَ السَّمِيعُ الْعَلِيمُ", "Bismillahilladhi la yadurru ma'asmihi shay'un...", "Protection from all harm day & night", 3, TasbeehCategory.PROTECTION),
    TasbeehPresetItem("audhu_kalimat", "أَعُوذُ بِكَلِمَاتِ اللَّهِ التَّامَّاتِ مِنْ شَرِّ مَا خَلَقَ", "A'udhu bi kalimatillahit-tammati min sharri ma khalaq", "Refuge in Allah's perfect words", 3, TasbeehCategory.PROTECTION),
    TasbeehPresetItem("raditu_billahi", "رَضِيتُ بِاللَّهِ رَبًّا وَبِالْإِسْلَامِ دِينًا وَبِمُحَمَّدٍ نَبِيًّا", "Raditu billahi Rabban wa bil-Islami dinan...", "Pleased with Allah, Islam, and Muhammad (SAW)", 3, TasbeehCategory.PROTECTION),
    TasbeehPresetItem("tawakkaltu_alallah", "بِسْمِ اللَّهِ تَوَكَّلْتُ عَلَى اللَّهِ لَا حَوْلَ وَلَا قُوَّةَ إِلَّا بِاللَّهِ", "Bismillahi tawakkaltu 'alAllah la hawla wa la quwwata illa billah", "Reliance upon Allah leaving home", 3, TasbeehCategory.PROTECTION),
    TasbeehPresetItem("allahumma_afiyah", "اللَّهُمَّ عَافِنِي فِي بَدَنِي، اللَّهُمَّ عَافِنِي فِي سَمْعِي، اللَّهُمَّ عَافِنِي فِي بَصَرِي", "Allahumma 'afini fi badani... sam'i... basari", "Grant well-being in body, hearing & sight", 3, TasbeehCategory.PROTECTION),
    TasbeehPresetItem("allahumma_ajirni", "اللَّهُمَّ أَجِرْنِي مِنَ النَّارِ", "Allahumma ajirni minan-nar", "Protect me from the Hellfire (after Fajr/Maghrib)", 7, TasbeehCategory.PROTECTION),
    TasbeehPresetItem("fallahu_khayrun_hafizan", "فَاللَّهُ خَيْرٌ حَافِظًا وَهُوَ أَرْحَمُ الرَّاحِمِينَ", "Fallahu khayrun hafizan wa Huwa Arhamur-Rahimin", "Allah is the best Guardian & Most Merciful", 33, TasbeehCategory.PROTECTION),
    TasbeehPresetItem("audhu_minal_hamm", "اللَّهُمَّ إِنِّي أَعُوذُ بِكَ مِنَ الْهَمِّ وَالْحَزَنِ", "Allahumma inni a'udhu bika minal-hammi wal-hazan", "Refuge from anxiety, grief & debt", 3, TasbeehCategory.PROTECTION),
    TasbeehPresetItem("allahumma_ahfazni", "اللَّهُمَّ احْفَظْنِي مِنْ بَيْنِ يَدَيَّ وَمِنْ خَلْفِي", "Allahummahfazni min bayni yadayya wa min khalfi", "Protect me from every direction", 3, TasbeehCategory.PROTECTION),
    TasbeehPresetItem("allahumma_asbahna", "أَصْبَحْنَا وَأَصْبَحَ الْمُلْكُ لِلَّهِ وَالْحَمْدُ لِلَّهِ", "Asbahna wa asbahal-mulku lillah walHamdulillah", "Morning remembrance of Allah's sovereignty", 1, TasbeehCategory.PROTECTION),
    TasbeehPresetItem("allahumma_amsayna", "أَمْسَيْنَا وَأَمْسَى الْمُلْكُ لِلَّهِ وَالْحَمْدُ لِلَّهِ", "Amsayna wa amsal-mulku lillah walHamdulillah", "Evening remembrance of Allah's sovereignty", 1, TasbeehCategory.PROTECTION),

    // 52–66: Quranic & Prophetic Duas
    TasbeehPresetItem("rabbana_atina", "رَبَّنَا آتِنَا فِي الدُّنْيَا حَسَنَةً وَفِي الْآخِرَةِ حَسَنَةً وَقِنَا عَذَابَ النَّارِ", "Rabbana atina fid-dunya hasanatan wa fil-akhirati hasanah...", "Good in this world, the Hereafter, & protection", 33, TasbeehCategory.DUAS),
    TasbeehPresetItem("rabbi_zidni_ilma", "رَبِّ زِدْنِي عِلْمًا", "Rabbi zidni 'ilma", "My Lord, increase me in knowledge", 33, TasbeehCategory.DUAS),
    TasbeehPresetItem("rabbi_ishrah_li", "رَبِّ اشْرَحْ لِي صَدْرِي وَيَسِّرْ لِي أَمْرِي", "Rabbishrah li sadri wa yassir li amri", "Expand my chest and ease my task", 33, TasbeehCategory.DUAS),
    TasbeehPresetItem("ya_hayyu_ya_qayyum", "يَا حَيُّ يَا قَيُّومُ بِرَحْمَتِكَ أَسْتَغِيثُ", "Ya Hayyu Ya Qayyum bi rahmatika astaghith", "O Ever-Living Sustainer, in Your mercy I seek relief", 33, TasbeehCategory.DUAS),
    TasbeehPresetItem("ya_muqallibal_qulub", "يَا مُقَلِّبَ الْقُلُوبِ ثَبِّتْ قَلْبِي عَلَىٰ دِينِكَ", "Ya Muqallibal-qulub thabbit qalbi 'ala dinik", "Keep my heart steadfast upon Your religion", 33, TasbeehCategory.DUAS),
    TasbeehPresetItem("allahumma_ainni", "اللَّهُمَّ أَعِنِّي عَلَىٰ ذِكْرِكَ وَشُكْرِكَ وَحُسْنِ عِبَادَتِكَ", "Allahumma a'inni 'ala dhikrika wa shukrika wa husni 'ibadatik", "Help me remember, thank & worship You well", 33, TasbeehCategory.DUAS),
    TasbeehPresetItem("rabbana_la_tuzigh", "رَبَّنَا لَا تُزِغْ قُلُوبَنَا بَعْدَ إِذْ هَدَيْتَنَا وَهَبْ لَنَا مِنْ لَدُنْكَ رَحْمَةً", "Rabbana la tuzigh qulubana ba'da idh hadaytana", "Do not let our hearts deviate after guidance", 7, TasbeehCategory.DUAS),
    TasbeehPresetItem("rabbana_hab_lana", "رَبَّنَا هَبْ لَنَا مِنْ أَزْوَاجِنَا وَذُرِّيَّاتِنَا قُرَّةَ أَعْيُنٍ", "Rabbana hab lana min azwajina wa dhurriyyatina...", "Bless our families & righteous descendants", 7, TasbeehCategory.DUAS),
    TasbeehPresetItem("rabbi_awzini", "رَبِّ أَوْزِعْنِي أَنْ أَشْكُرَ نِعْمَتَكَ الَّتِي أَنْعَمْتَ عَلَيَّ", "Rabbi awzi'ni an ashkura ni'matak", "Inspire me to be grateful for Your favors", 7, TasbeehCategory.DUAS),
    TasbeehPresetItem("allahumma_ikfini", "اللَّهُمَّ اكْفِنِي بِحَلَالِكَ عَنْ حَرَامِكَ وَأَغْنِنِي بِفَضْلِكَ عَمَّنْ سِوَاكَ", "Allahummakfini bi halalika 'an haramik...", "Suffice me with lawful provision & Your bounty", 33, TasbeehCategory.DUAS),
    TasbeehPresetItem("allahumma_rizqan_tayyiban", "اللَّهُمَّ إِنِّي أَسْأَلُكَ عِلْمًا نَافِعًا وَرِزْقًا طَيِّبًا وَعَمَلًا مُتَقَبَّلًا", "Allahumma inni as'aluka 'ilman nafi'an wa rizqan tayyiban...", "Beneficial knowledge, pure provision & accepted deeds", 3, TasbeehCategory.DUAS),
    TasbeehPresetItem("allahumma_khir_li", "اللَّهُمَّ خِرْ لِي وَاخْتَرْ لِي", "Allahumma khir li wakhtar li", "O Allah, choose what is best for me", 33, TasbeehCategory.DUAS),
    TasbeehPresetItem("rabbi_inni_lima_anzalta", "رَبِّ إِنِّي لِمَا أَنْزَلْتَ إِلَيَّ مِنْ خَيْرٍ فَقِيرٌ", "Rabbi inni lima anzalta ilayya min khayrin faqir", "Dua of Prophet Musa (AS) for goodness & sustenance", 33, TasbeehCategory.DUAS),
    TasbeehPresetItem("allahumma_asalukal_jannah", "اللَّهُمَّ إِنِّي أَسْأَلُكَ الْجَنَّةَ", "Allahumma inni as'alukal-Jannah", "O Allah, I ask You for Paradise", 7, TasbeehCategory.DUAS),
    TasbeehPresetItem("allahumma_hassan_khuluqi", "اللَّهُمَّ كَمَا حَسَّنْتَ خَلْقِي فَحَسِّنْ خُلُقِي", "Allahumma kama hassanta khalqi fa hassin khuluqi", "Beautify my character just as You perfected my form", 7, TasbeehCategory.DUAS),

    // 67–99: Asma-ul-Husna & Beautiful Invocations (33 items -> Total = 99!)
    TasbeehPresetItem("ya_allah", "يَا اللَّهُ", "Ya Allah", "The One True God", 99, TasbeehCategory.ASMA),
    TasbeehPresetItem("ya_rahman", "يَا رَحْمٰنُ", "Ya Rahman", "The Most Gracious", 99, TasbeehCategory.ASMA),
    TasbeehPresetItem("ya_rahim", "يَا رَحِيمُ", "Ya Rahim", "The Most Merciful", 99, TasbeehCategory.ASMA),
    TasbeehPresetItem("ya_malik", "يَا مَلِكُ", "Ya Malik", "The Sovereign King", 99, TasbeehCategory.ASMA),
    TasbeehPresetItem("ya_quddus", "يَا قُدُّوسُ", "Ya Quddus", "The Absolutely Pure", 99, TasbeehCategory.ASMA),
    TasbeehPresetItem("ya_salam", "يَا سَلَامُ", "Ya Salam", "The Source of Peace", 99, TasbeehCategory.ASMA),
    TasbeehPresetItem("ya_mumin", "يَا مُؤْمِنُ", "Ya Mu'min", "The Giver of Security", 99, TasbeehCategory.ASMA),
    TasbeehPresetItem("ya_aziz", "يَا عَزِيزُ", "Ya 'Aziz", "The Almighty", 99, TasbeehCategory.ASMA),
    TasbeehPresetItem("ya_khaliq", "يَا خَالِقُ", "Ya Khaliq", "The Creator", 99, TasbeehCategory.ASMA),
    TasbeehPresetItem("ya_ghaffar", "يَا غَفَّارُ", "Ya Ghaffar", "The All-Forgiving", 99, TasbeehCategory.ASMA),
    TasbeehPresetItem("ya_wahhab", "يَا وَهَّابُ", "Ya Wahhab", "The Supreme Bestower", 99, TasbeehCategory.ASMA),
    TasbeehPresetItem("ya_razzaq", "يَا رَزَّاقُ", "Ya Razzaq", "The Provider", 99, TasbeehCategory.ASMA),
    TasbeehPresetItem("ya_fattah", "يَا فَتَّاحُ", "Ya Fattah", "The Opener of Ways", 99, TasbeehCategory.ASMA),
    TasbeehPresetItem("ya_alim", "يَا عَلِيمُ", "Ya 'Alim", "The All-Knowing", 99, TasbeehCategory.ASMA),
    TasbeehPresetItem("ya_sami", "يَا سَمِيعُ", "Ya Sami'", "The All-Hearing", 99, TasbeehCategory.ASMA),
    TasbeehPresetItem("ya_basir", "يَا بَصِيرُ", "Ya Basir", "The All-Seeing", 99, TasbeehCategory.ASMA),
    TasbeehPresetItem("ya_hakam", "يَا حَكَمُ", "Ya Hakam", "The Impartial Judge", 99, TasbeehCategory.ASMA),
    TasbeehPresetItem("ya_latif", "يَا لَطِيفُ", "Ya Latif", "The Subtle & Kind", 99, TasbeehCategory.ASMA),
    TasbeehPresetItem("ya_khabir", "يَا خَبِيرُ", "Ya Khabir", "The All-Aware", 99, TasbeehCategory.ASMA),
    TasbeehPresetItem("ya_halim", "يَا حَلِيمُ", "Ya Halim", "The Most Forbearing", 99, TasbeehCategory.ASMA),
    TasbeehPresetItem("ya_azim", "يَا عَظِيمُ", "Ya 'Azim", "The Magnificent", 99, TasbeehCategory.ASMA),
    TasbeehPresetItem("ya_ghafur", "يَا غَفُورُ", "Ya Ghafur", "The Great Forgiver", 99, TasbeehCategory.ASMA),
    TasbeehPresetItem("ya_shakur", "يَا شَكُورُ", "Ya Shakur", "The Most Appreciative", 99, TasbeehCategory.ASMA),
    TasbeehPresetItem("ya_hafiz", "يَا حَفِيظُ", "Ya Hafiz", "The Preserver", 99, TasbeehCategory.ASMA),
    TasbeehPresetItem("ya_karim", "يَا كَرِيمُ", "Ya Karim", "The Most Generous", 99, TasbeehCategory.ASMA),
    TasbeehPresetItem("ya_mujib", "يَا مُجِيبُ", "Ya Mujib", "The Responder to Prayer", 99, TasbeehCategory.ASMA),
    TasbeehPresetItem("ya_wasi", "يَا وَاسِعُ", "Ya Wasi'", "The All-Encompassing", 99, TasbeehCategory.ASMA),
    TasbeehPresetItem("ya_hakim", "يَا حَكِيمُ", "Ya Hakim", "The All-Wise", 99, TasbeehCategory.ASMA),
    TasbeehPresetItem("ya_wadud", "يَا وَدُودُ", "Ya Wadud", "The Most Loving", 99, TasbeehCategory.ASMA),
    TasbeehPresetItem("ya_wakil", "يَا وَكِيلُ", "Ya Wakil", "The Trustee & Dependable", 99, TasbeehCategory.ASMA),
    TasbeehPresetItem("ya_nur", "يَا نُورُ", "Ya Nur", "The Light", 99, TasbeehCategory.ASMA),
    TasbeehPresetItem("ya_hadi", "يَا هَادِي", "Ya Hadi", "The Guide", 99, TasbeehCategory.ASMA),
    TasbeehPresetItem("ya_sabur", "يَا صَبُورُ", "Ya Sabur", "The Most Patient", 99, TasbeehCategory.ASMA),
)
