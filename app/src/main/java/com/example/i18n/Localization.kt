package com.example.i18n

enum class AppLanguage(val code: String, val nativeName: String) {
    EN("en", "English"),
    GU("gu", "ગુજરાતી"),
    HI("hi", "हिन्दी");

    companion object {
        fun fromCode(code: String?): AppLanguage =
            entries.firstOrNull { it.code.equals(code, ignoreCase = true) } ?: EN
    }
}

data class AppStrings(
    val tagline: String,
    val welcomeTitle: String,
    val welcomeSubtitle: String,
    val enterWorkspace: String,
    val navHome: String,
    val navFiles: String,
    val navTemplates: String,
    val navAi: String,
    val navAnalytics: String,
    val navProfile: String,
    val newSpreadsheet: String,
    val recentFiles: String,
    val favorites: String,
    val folders: String,
    val searchFiles: String,
    val fastAi: String,
    val advancedAi: String,
    val smartRouter: String,
    val offlineNotice: String,
    val languageLabel: String,
    val reducedMotionLabel: String,
    val biometricLockLabel: String,
    val settingsTitle: String
)

object LocalizationProvider {
    fun stringsFor(lang: AppLanguage): AppStrings = when (lang) {
        AppLanguage.EN -> AppStrings(
            tagline = "YOUR PERSONAL AI SPREADSHEET",
            welcomeTitle = "Excel Power Meets Intelligent Analysis",
            welcomeSubtitle = "Edit multi-sheet workbooks offline, run 40+ Excel formulas, visualize dashboards, and unlock Fast & Advanced AI.",
            enterWorkspace = "Enter Personal Workspace",
            navHome = "Home",
            navFiles = "My Files",
            navTemplates = "Templates",
            navAi = "AI Studio",
            navAnalytics = "Analytics",
            navProfile = "Settings",
            newSpreadsheet = "New Spreadsheet",
            recentFiles = "Recent Files",
            favorites = "Favorites",
            folders = "Folders",
            searchFiles = "Search spreadsheets...",
            fastAi = "Fast AI",
            advancedAi = "Advanced AI",
            smartRouter = "Smart Auto",
            offlineNotice = "Offline mode: Local editing, 40+ formulas, templates & basic charts work offline. AI features require internet.",
            languageLabel = "Language",
            reducedMotionLabel = "Reduced Motion",
            biometricLockLabel = "Workspace Lock",
            settingsTitle = "Settings & Security"
        )

        AppLanguage.GU -> AppStrings(
            tagline = "તમારી પર્સનલ AI સ્પ્રેડશીટ",
            welcomeTitle = "એક્સેલની શક્તિ અને બુદ્ધિશાળી વિશ્લેષણ",
            welcomeSubtitle = "ઓફલાઇન સ્પ્રેડશીટ સંપાદિત કરો, 40+ એક્સેલ ફોર્મ્યુલા ચલાવો, ચાર્ટ બનાવો અને Fast તથા Advanced AI વાપરો.",
            enterWorkspace = "પર્સનલ વર્કસ્પેસ ખોલો",
            navHome = "હોમ",
            navFiles = "મારી ફાઇલો",
            navTemplates = "ટેમ્પ્લેટ્સ",
            navAi = "AI સ્ટુડિયો",
            navAnalytics = "વિશ્લેષણ",
            navProfile = "સેટિંગ્સ",
            newSpreadsheet = "નવી સ્પ્રેડશીટ",
            recentFiles = "તાજેતરની ફાઇલો",
            favorites = "મનપસંદ",
            folders = "ફોલ્ડર્સ",
            searchFiles = "ફાઇલો શોધો...",
            fastAi = "ફાસ્ટ AI",
            advancedAi = "એડવાન્સ્ડ AI",
            smartRouter = "સ્માર્ટ ઓટો",
            offlineNotice = "ઓફલાઇન મોડ: એડિટિંગ, ફોર્મ્યુલા, ટેમ્પ્લેટ્સ અને બેઝિક ચાર્ટ ઓફલાઇન ચાલે છે. AI માટે ઇન્ટરનેટ જરૂરી છે.",
            languageLabel = "ભાષા",
            reducedMotionLabel = "ઓછું એનિમેશન (Reduced Motion)",
            biometricLockLabel = "વર્કસ્પેસ લોક",
            settingsTitle = "સેટિંગ્સ અને સુરક્ષા"
        )

        AppLanguage.HI -> AppStrings(
            tagline = "आपकी पर्सनल AI स्प्रेडशीट",
            welcomeTitle = "एक्सेल की शक्ति और स्मार्ट विश्लेषण",
            welcomeSubtitle = "ऑफलाइन स्प्रेडशीट संपादित करें, 40+ एक्सेल फ़ॉर्मूले चलाएँ, चार्ट बनाएँ और Fast व Advanced AI का उपयोग करें।",
            enterWorkspace = "पर्सनल वर्कस्पेस खोलें",
            navHome = "होम",
            navFiles = "मेरी फ़ाइलें",
            navTemplates = "टेम्पलेट्स",
            navAi = "AI स्टूडियो",
            navAnalytics = "विश्लेषण",
            navProfile = "सेटिंग्स",
            newSpreadsheet = "नई स्प्रेडशीट",
            recentFiles = "हाल की फ़ाइलें",
            favorites = "पसंदीदा",
            folders = "फ़ोल्डर",
            searchFiles = "स्प्रेडशीट खोजें...",
            fastAi = "फास्ट AI",
            advancedAi = "एडवांस्ड AI",
            smartRouter = "स्मार्ट ऑटो",
            offlineNotice = "ऑफलाइन मोड: संपादन, फ़ॉर्मूले, टेम्पलेट्स और बेसिक चार्ट ऑफलाइन काम करते हैं। AI के लिए इंटरनेट आवश्यक है।",
            languageLabel = "भाषा",
            reducedMotionLabel = "कम एनिमेशन (Reduced Motion)",
            biometricLockLabel = "वर्कस्पेस लॉक",
            settingsTitle = "सेटिंग्स और सुरक्षा"
        )
    }
}
