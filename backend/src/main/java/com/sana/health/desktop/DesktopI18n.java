package com.sana.health.desktop;

import java.util.Map;

/**
 * Built-in RU / ҚАЗ / EN localization for the Sana Pure Java Desktop App.
 */
public final class DesktopI18n {

    private static String lang = "ru";

    private DesktopI18n() {}

    public static String getLang() {
        return lang;
    }

    public static void setLang(String nextLang) {
        if ("kk".equalsIgnoreCase(nextLang) || "en".equalsIgnoreCase(nextLang)) {
            lang = nextLang.toLowerCase();
        } else {
            lang = "ru";
        }
    }

    public static String t(String key) {
        Map<String, String> dict = switch (lang) {
            case "kk" -> KK;
            case "en" -> EN;
            default -> RU;
        };
        return dict.getOrDefault(key, RU.getOrDefault(key, key));
    }

    private static final Map<String, String> RU = Map.ofEntries(
        Map.entry("brandSub", "Умная клиника • Java Desktop"),
        Map.entry("navHome", "Главная"),
        Map.entry("navDoctors", "Врачи"),
        Map.entry("navAi", "Бэймакс AI"),
        Map.entry("navEmr", "Медкарта"),
        Map.entry("navSettings", "Настройки"),
        Map.entry("navReception", "Кабинет врача"),
        Map.entry("navAdmin", "Админ-панель"),
        Map.entry("registerTab", "Регистрация"),
        Map.entry("loginTab", "Вход"),
        Map.entry("logout", "Выйти"),
        Map.entry("iinLabel", "ИИН (12 цифр, стандарт РК)"),
        Map.entry("iinRecognized", "ИИН распознан"),
        Map.entry("iinInvalid", "Некорректный ИИН: проверьте дату и 7-ю цифру"),
        Map.entry("male", "Муж"),
        Map.entry("female", "Жен"),
        Map.entry("twoFaTitle", "Двухфакторная аутентификация (2FA)"),
        Map.entry("twoFaEnabled", "Включена"),
        Map.entry("twoFaDisabled", "Отключена"),
        Map.entry("twoFaSetup", "Настроить"),
        Map.entry("twoFaDisable", "Отключить"),
        Map.entry("baymaxHome", "Привет! Я Бэймакс 🩺 Нажми на меня — разберём симптомы и подберём врача!"),
        Map.entry("baymaxDoctors", "Выбирай специалиста по рейтингу или фильтру — ближайший слот виден сразу!"),
        Map.entry("baymaxEmr", "Здесь твои аллергии, анализы и PDF с QR-кодом. Я всегда учитываю их в советах!"),
        Map.entry("baymaxSettings", "Тут можно включить 2FA, переключить светлую/тёмную тему или язык."),
        Map.entry("baymaxDoctor", "Управляйте живой очередью здесь — при выписке рецепта я проверю аллергии!"),
        Map.entry("baymaxAdmin", "Здесь статистика клиники, врачи и проверка подлинности QR-документов."),
        Map.entry("baymaxOpen", "Открыть Бэймакс AI"),
        Map.entry("baymaxSpeaking", "Говорит...")
    );

    private static final Map<String, String> KK = Map.ofEntries(
        Map.entry("brandSub", "Ақылды клиника • Java Desktop"),
        Map.entry("navHome", "Басты"),
        Map.entry("navDoctors", "Дәрігерлер"),
        Map.entry("navAi", "Бэймакс AI"),
        Map.entry("navEmr", "Медкарта"),
        Map.entry("navSettings", "Баптаулар"),
        Map.entry("navReception", "Дәрігер кабинеті"),
        Map.entry("navAdmin", "Админ-панель"),
        Map.entry("registerTab", "Тіркелу"),
        Map.entry("loginTab", "Кіру"),
        Map.entry("logout", "Шығу"),
        Map.entry("iinLabel", "ЖСН (12 сан, ҚР стандарты)"),
        Map.entry("iinRecognized", "ЖСН анықталды"),
        Map.entry("iinInvalid", "ЖСН қате: туған күн мен 7-санды тексеріңіз"),
        Map.entry("male", "Ер"),
        Map.entry("female", "Әйел"),
        Map.entry("twoFaTitle", "Екі факторлы аутентификация (2FA)"),
        Map.entry("twoFaEnabled", "Қосулы"),
        Map.entry("twoFaDisabled", "Өшірулі"),
        Map.entry("twoFaSetup", "Баптау"),
        Map.entry("twoFaDisable", "Өшіру"),
        Map.entry("baymaxHome", "Сәлем! Мен Бэймакс 🩺 Маған басыңыз — симптомдарды талдап, дәрігер таңдаймыз!"),
        Map.entry("baymaxDoctors", "Маманды рейтинг немесе сүзгі бойынша таңдаңыз — жақын слот бірден көрінеді!"),
        Map.entry("baymaxEmr", "Мұнда аллергиялар, талдаулар және QR-кодты PDF бар. Кеңес бергенде ескеремін!"),
        Map.entry("baymaxSettings", "Мұнда 2FA қосып, тақырып пен интерфейс тілін ауыстыруға болады."),
        Map.entry("baymaxDoctor", "Тірі кезекті осы жерден басқарыңыз — рецепт жазғанда аллергияны тексеремін!"),
        Map.entry("baymaxAdmin", "Мұнда клиника статистикасы, дәрігерлер және QR-құжаттарды тексеру бар."),
        Map.entry("baymaxOpen", "Бэймакс AI ашу"),
        Map.entry("baymaxSpeaking", "Сөйлеп тұр...")
    );

    private static final Map<String, String> EN = Map.ofEntries(
        Map.entry("brandSub", "Smart Clinic • Java Desktop"),
        Map.entry("navHome", "Home"),
        Map.entry("navDoctors", "Doctors"),
        Map.entry("navAi", "Baymax AI"),
        Map.entry("navEmr", "Records"),
        Map.entry("navSettings", "Settings"),
        Map.entry("navReception", "Doctor Desk"),
        Map.entry("navAdmin", "Admin"),
        Map.entry("registerTab", "Sign up"),
        Map.entry("loginTab", "Sign in"),
        Map.entry("logout", "Sign out"),
        Map.entry("iinLabel", "IIN (12 digits, KZ standard)"),
        Map.entry("iinRecognized", "IIN recognized"),
        Map.entry("iinInvalid", "Invalid IIN: check birth date and 7th digit"),
        Map.entry("male", "Male"),
        Map.entry("female", "Female"),
        Map.entry("twoFaTitle", "Two-Factor Authentication (2FA)"),
        Map.entry("twoFaEnabled", "Enabled"),
        Map.entry("twoFaDisabled", "Disabled"),
        Map.entry("twoFaSetup", "Set up"),
        Map.entry("twoFaDisable", "Disable"),
        Map.entry("baymaxHome", "Hi! I'm Baymax 🩺 Click me — I'll analyze symptoms and match a doctor!"),
        Map.entry("baymaxDoctors", "Pick a specialist by rating or filter — the nearest slot is shown right away!"),
        Map.entry("baymaxEmr", "Your allergies, lab results & QR PDFs live here. I always factor them in!"),
        Map.entry("baymaxSettings", "Enable 2FA, switch Light/Dark theme, or change language right here."),
        Map.entry("baymaxDoctor", "Manage the live queue here — I'll check allergies whenever you prescribe!"),
        Map.entry("baymaxAdmin", "Clinic analytics, doctor management, and QR document verification are here."),
        Map.entry("baymaxOpen", "Open Baymax AI"),
        Map.entry("baymaxSpeaking", "Speaking...")
    );
}
