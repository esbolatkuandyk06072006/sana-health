package com.sana.health.service.ai;

import com.sana.health.entity.UrgencyLevel;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.regex.Pattern;

/**
 * Upgraded multilingual (RU / ҚАЗ / EN) Baymax AI Clinical Engine:
 * 1. Gibberish / keyboard mash / malformed input detector (returns polite clarification, NO random doctor).
 * 2. Off-topic detector (cars, games, weather, politics, math -> redirects politely to medical topics).
 * 3. Lab Result Interpretation & Lab Preparation advisor (blood, urine, stool, saliva).
 * 4. Clinical symptom triage with EMR Allergy Guard & Red-Flag escalation.
 */
@Component
public class ClinicalTriageStrategy implements AiTriageStrategy {

    private record TriageRule(
        String specialty,
        String specialtyLabelRu,
        String specialtyLabelKk,
        String specialtyLabelEn,
        UrgencyLevel defaultUrgency,
        List<String> keywords,
        String adviceRu,
        String adviceKk,
        String adviceEn
    ) {}

    private static final Pattern REPEAT_CHAR = Pattern.compile("([a-zа-яёәіңғүұқөһ])\\1{3,}", Pattern.CASE_INSENSITIVE | Pattern.UNICODE_CASE);
    private static final Pattern CONSONANT_CLUSTER_RU = Pattern.compile("[бвгджзйклмнпрстфхцчшщқғңһ]{5,}", Pattern.CASE_INSENSITIVE | Pattern.UNICODE_CASE);
    private static final Pattern CONSONANT_CLUSTER_EN = Pattern.compile("[bcdfghjklmnpqrstvwxz]{5,}", Pattern.CASE_INSENSITIVE);
    private static final Pattern MIXED_MASH_TOKEN = Pattern.compile("^(?=[a-zа-яё]*\\d)(?=\\d*[a-zа-яё])[a-zа-яё0-9]{5,}$", Pattern.CASE_INSENSITIVE | Pattern.UNICODE_CASE);

    private static final List<String> KEYBOARD_MASH_SEQUENCES = List.of(
        "asdf", "sdfg", "dfgh", "fghj", "ghjk", "hjkl", "qwer", "wert", "erty", "rtyu", "tyui", "yuio", "uiop",
        "zxcv", "xcvb", "cvbn", "vbnm",
        "фыва", "ывап", "вапр", "апро", "прол", "ролд", "олдж", "лджэ",
        "йцук", "цуке", "укен", "кенг", "енгш", "нгшщ", "гшщз", "шщзх",
        "ячсм", "чсми", "смит", "мить", "итьб", "тьбю", "жзкл", "бвгд"
    );

    private static final Set<String> KNOWN_MED_ABBR = Set.of(
        "экг", "узи", "мрт", "пцр", "ттг", "оак", "оам", "соэ", "лор", "жкт", "срб",
        "лпнп", "лпвп", "кдл", "иин", "жсн", "осмс", "гобмп", "нпвс", "ққсп", "жрви",
        "орви", "орз", "всд", "гдс", "фгдс", "алт", "аст", "т3", "т4", "b12", "в12", "d3", "д3",
        "ecg", "mri", "pcr", "tsh", "cbc", "crp", "ldl", "hdl", "ent", "hba1c", "homa", "covid"
    );

    private static final List<String> VALID_CONSONANT_SUBSTRINGS = List.of(
        "взгляд", "встреч", "контр", "симпт", "транс", "инстр", "экстр", "осмотр",
        "здрав", "чувств", "обслед", "болезн", "подск", "расшифр", "свёртыв", "свертыв",
        "средств", "медсестр", "рецепт", "консульт", "гастроэнт"
    );

    private static final List<String> OFF_TOPIC_KEYWORDS = List.of(
        "машин", "автомоб", "bmw", "mercedes", "тойота", "toyota", "футбол", "хоккей", "матч", "гол ",
        "minecraft", "майнкрафт", "dota", "дота", "counter-strike", "cs2", "gta", "играть в ", "видеоигр",
        "погод", "прогноз погод", "дождь завтра", "снег завтра",
        "биткоин", "криптовалют", "курс доллар", "акции", "политик", "выборы", "президент",
        "фильм", "сериал", "кино ", "анекдот", "шутк", "рецепт борщ", "рецепт плов", "как приготовить",
        "сколько будет", "реши уравн", "таблица умнож", "программир", "напиши код",
        "weather", "football", "soccer", "bitcoin", "crypto", "politics", "movie", "recipe for", "2+2", "5+5"
    );

    private static final List<String> GREETING_KEYWORDS = List.of(
        "привет", "здравствуй", "добрый день", "доброе утро", "добрый вечер", "хай",
        "сәлем", "салем", "сәлеметсіз", "қайырлы күн", "қайырлы таң",
        "hello", "hi ", "hey", "good morning", "good evening", "что ты умеешь", "кто ты", "помоги"
    );

    private static final List<String> LAB_KEYWORDS = List.of(
        "анализ", "расшифр", "подготов", "сдать кров", "сдать моч", "сдать кал", "сдать слюн",
        "гемоглобин", "лейкоцит", "эритроцит", "тромбоцит", "соэ", "оак", "биохим",
        "глюкоз", "инсулин", "холестерин", "липид", "лпнп", "лпвп", "ттг", "т4", "витамин d", "витамин д",
        "ферритин", "желез", "коагулограмм", "группа крови", "резус",
        "оам", "моча", "мочи", "моче", "нечипоренко", "белок в моче",
        "копрограмм", "кал", "кала", "скрытую кровь", "дисбактериоз", "гельминт",
        "кортизол", "слюн", "мазок", "пцр", "бакпосев",
        "экг", "узи", "флюорограф", "с-реактив", "срб", "crp", "hgb",
        "талдау", "қан талдау", "зәр", "нәжіс", "сілекей", "blood test", "urine", "stool", "saliva", "cortisol", "ferritin", "vitamin d"
    );

    private static final List<String> RED_FLAG_KEYWORDS = List.of(
        "боль в груди", "давит груд", "задыха", "не хватает воздуха", "потеря сознания", "обморок",
        "инсульт", "инфаркт", "кровотечение", "температура 39", "температура 40", "судорог", "онемела половина",
        "кеуде ауыр", "тыныс алу қиын", "есінен тан", "қан кет",
        "chest pain", "shortness of breath", "can't breathe", "fainted", "stroke", "seizure", "severe bleeding"
    );

    private static final List<TriageRule> RULES = List.of(
        new TriageRule(
            "Cardiologist", "Кардиолог", "Кардиолог", "Cardiologist", UrgencyLevel.URGENT,
            List.of("сердц", "давлен", "пульс", "тахикард", "груд", "одышк", "аритм", "жүрек", "қысым", "кеуде", "heart", "blood pressure", "chest", "palpitation"),
            "• Измерьте артериальное давление и пульс в покое, запишите значения.\n• Избегайте физической нагрузки, кофеина и резких движений.\n• При нарастающей боли в груди, отдающей в руку/спину, или выраженной одышке немедленно вызовите скорую (103).",
            "• Тыныштық күйде қан қысымы мен тамыр соғысын өлшеп, жазып алыңыз.\n• Физикалық жүктеме мен кофеиннен бас тартыңыз.\n• Кеудедегі ауырсыну күшейсе немесе тыныс тарылса, дереу 103 жедел жәрдем шақырыңыз.",
            "• Measure your resting blood pressure and heart rate and note the readings.\n• Rest, avoid exertion and caffeine.\n• If chest pain radiates to your arm/jaw or breathing worsens, call emergency services immediately."
        ),
        new TriageRule(
            "ENT", "ЛОР-врач (Отоларинголог)", "ЛОР дәрігері", "ENT Specialist", UrgencyLevel.MEDIUM,
            List.of("горл", "ухо", "уш", "насморк", "заложен", "гайморит", "ангин", "миндалин", "голос", "охрип", "тамақ", "тамағ", "құлақ", "құлағ", "мұрын", "throat", "ear", "sinus", "tonsil", "sore throat"),
            "• Пейте тёплое обильное питьё (вода, некрепкий чай), увлажняйте воздух в комнате.\n• Полоскание горла тёплым солевым раствором 3–4 раза в день помогает уменьшить дискомфорт.\n• Не начинайте приём антибиотиков без осмотра врача и проверки совместимости с вашей медкартой.",
            "• Жылы сұйықтықты көбірек ішіңіз және бөлме ауасын ылғалдандырыңыз.\n• Тамақты күніне 3–4 рет жылы тұзды ерітіндімен шайыңыз.\n• Дәрігердің тексеруінсіз антибиотиктерді өз бетіңізше қабылдамаңыз.",
            "• Stay hydrated with warm fluids and keep room air humidified.\n• Warm saline gargles 3–4 times daily can soothe throat irritation.\n• Avoid self-prescribing antibiotics prior to examination and allergy verification."
        ),
        new TriageRule(
            "Neurologist", "Невролог", "Невролог", "Neurologist", UrgencyLevel.MEDIUM,
            List.of("голов", "мигрен", "головокруж", "онемен", "спин", "поясниц", "бессонниц", "нерв", "тремор", "бас ауыр", "бас айналу", "бел", "headache", "migraine", "dizziness", "numbness", "back pain"),
            "• Отдохните в тихом, затемнённом помещении, снизьте экранную нагрузку.\n• Зафиксируйте, когда началась боль, её локализацию и возможные триггеры.\n• При внезапной резкой слабости в руке/ноге или нарушении речи срочно обратитесь за неотложной помощью.",
            "• Тыныш, жарығы бәсең бөлмеде демалыңыз, экран алдындағы уақытты азайтыңыз.\n• Ауырсынудың қашан басталғанын және орналасуын белгілеп қойыңыз.\n• Кенеттен әлсіздік немесе сөйлеу бұзылса, шұғыл көмекке жүгініңіз.",
            "• Rest in a quiet, dim room and minimize screen exposure.\n• Note onset time, pain location, and triggers for your doctor.\n• Seek urgent care if you experience sudden weakness, vision loss, or slurred speech."
        ),
        new TriageRule(
            "Gastroenterologist", "Гастроэнтеролог", "Гастроэнтеролог", "Gastroenterologist", UrgencyLevel.MEDIUM,
            List.of("живот", "желуд", "тошнот", "рвот", "изжог", "диаре", "понос", "запор", "печен", "кишеч", "іш", "асқазан", "жүрек айну", "stomach", "abdomen", "nausea", "reflux", "diarrhea"),
            "• Пейте воду небольшими глотками (можно регидратационный раствор) для профилактики обезвоживания.\n• Соблюдайте щадящую диету: исключите жирное, острое, кофе и молочные продукты до осмотра.\n• Не принимайте обезболивающие до осмотра при острой боли в животе.",
            "• Сусызданудың алдын алу үшін суды аздап, жиі ішіңіз.\n• Майлы, ащы тағамдар мен кофені шектеп, жеңіл диета ұстаныңыз.\n• Іштің өткір ауырсынуында дәрігер қарағанша ауырсынуды басатын дәрі ішпеңіз.",
            "• Sip water or oral rehydration solution frequently to prevent dehydration.\n• Stick to bland foods and avoid spicy, fatty, or caffeinated items.\n• Avoid masking severe abdominal pain with strong painkillers before evaluation."
        ),
        new TriageRule(
            "Dermatologist", "Дерматолог", "Дерматолог", "Dermatologist", UrgencyLevel.LOW,
            List.of("сып", "зуд", "кож", "покрасн", "пятн", "акне", "прыщ", "экзем", "дерматит", "крапивниц", "тері", "бөртпе", "қышу", "rash", "itch", "skin", "acne", "eczema", "hives"),
            "• Не расчёсывайте поражённый участок и не наносите агрессивные косметические средства.\n• Сфотографируйте высыпания при хорошем освещении — это поможет врачу оценить динамику.\n• При быстром отёке губ, лица или затруднении дыхания немедленно вызовите 103.",
            "• Терінің зақымданған жерін қасымаңыз және жаңа косметика жақпаңыз.\n• Бөртпені жақсы жарықта суретке түсіріп алыңыз.\n• Ерін немесе бет ісінсе, дереу 103-ке хабарласыңыз.",
            "• Avoid scratching the affected skin or applying new topical products.\n• Take a clear photo in daylight to show changes during your visit.\n• Seek urgent care immediately if facial/lip swelling or breathing difficulty develops."
        ),
        new TriageRule(
            "Ophthalmologist", "Офтальмолог", "Офтальмолог", "Ophthalmologist", UrgencyLevel.LOW,
            List.of("глаз", "зрен", "мушк", "конъюнкт", "век", "көз", "көру", "eye", "vision", "blurry"),
            "• Снимите контактные линзы и не трите глаза руками.\n• Дайте глазам отдых от монитора и телефона.\n• Не закапывайте гормональные или антибактериальные капли без назначения офтальмолога.",
            "• Контактілі линзаларды шешіңіз, көзіңізді қолыңызбен уқаламаңыз.\n• Экраннан демалыс жасаңыз.\n• Дәрігердің тағайындауынсыз көз тамшыларын қолданбаңыз.",
            "• Remove contact lenses and avoid rubbing your eyes.\n• Rest your eyes away from bright screens.\n• Do not use medicated drops without ophthalmologist guidance."
        ),
        new TriageRule(
            "Endocrinologist", "Эндокринолог", "Эндокринолог", "Endocrinologist", UrgencyLevel.LOW,
            List.of("сахар", "диабет", "щитовид", "гормон", "усталост", "вес", "жажд", "қант", "қалқанша", "diabetes", "thyroid", "hormone", "fatigue"),
            "• Запишите показатели глюкозы крови (если измеряете) и динамику веса/самочувствия.\n• Принесите на приём свежие анализы (ТТГ, глюкоза, HbA1c), если они сдавались недавно.",
            "• Қандағы қант деңгейі мен салмақ өзгерістерін белгілеп алыңыз.\n• Соңғы талдау нәтижелерін (ТТГ, глюкоза) өзіңізбен бірге алыңыз.",
            "• Track recent blood glucose readings and energy/weight changes.\n• Bring recent thyroid or metabolic lab panels to your appointment."
        ),
        new TriageRule(
            "Pediatrician", "Педиатр", "Педиатр", "Pediatrician", UrgencyLevel.MEDIUM,
            List.of("ребен", "ребён", "малыш", "сын", "дочь", "детск", "бала", "сәби", "child", "baby", "kid", "pediatric"),
            "• Контролируйте температуру каждые 2–3 часа и предлагайте ребёнку тёплое питьё небольшими порциями.\n• Обеспечьте прохладный влажный воздух и спокойный режим.",
            "• Баланың дене қызуын 2–3 сағат сайын өлшеп, жылы суды жиі беріңіз.\n• Бөлмені желдетіп, тыныш режимді сақтаңыз.",
            "• Monitor temperature every 2–3 hours and keep your child well hydrated.\n• Ensure comfortable rest and cool, humidified air."
        ),
        new TriageRule(
            "Therapist", "Терапевт", "Терапевт", "General Therapist", UrgencyLevel.MEDIUM,
            List.of("температур", "кашел", "озноб", "слабост", "простуд", "орви", "грипп", "ломот", "болит", "боль", "врач", "клиник", "лекарств", "аллерг", "привив", "справк", "қызу", "жөтел", "тұмау", "әлсіздік", "ауыр", "дәрігер", "fever", "cough", "cold", "flu", "chills", "tired", "pain", "sick", "doctor"),
            "• Соблюдайте питьевой режим (1.5–2 литра тёплой жидкости в сутки) и покой.\n• Измеряйте температуру тела утром и вечером; при температуре выше 38.5°C обсудите безопасное жаропонижающее с учётом ваших аллергий.\n• Очный осмотр терапевта поможет исключить бактериальные осложнения и подобрать точное лечение.",
            "• Жылы сұйықтықты жеткілікті мөлшерде ішіп, демалыңыз.\n• Дене қызуын таңертең және кешке өлшеңіз; 38.5°C-тан жоғары болса, аллергияңызды ескере отырып дәрігермен кеңесіңіз.\n• Терапевтің қарауы нақты диагноз қоюға және қауіпсіз ем таңдауға көмектеседі.",
            "• Rest and drink plenty of warm fluids.\n• Track your temperature morning and evening; verify any fever reducer against your allergy profile.\n• A general therapist visit will clarify whether diagnostic tests or targeted treatment are needed."
        )
    );

    @Override
    public boolean isAvailable() {
        return true;
    }

    @Override
    public int priority() {
        return 10;
    }

    @Override
    public AiTriageResult analyze(AiTriageContext context) {
        String raw = context.userMessage() != null ? context.userMessage().trim() : "";
        String text = raw.toLowerCase(Locale.ROOT);
        String lang = detectLanguage(text, context.language());

        // 1. GIBBERISH / MALFORMED TEXT DETECTOR (must run BEFORE any medical matching)
        if (isGibberish(raw, text)) {
            return new AiTriageResult(buildGibberishReply(lang), UrgencyLevel.LOW, null, "GibberishGuard");
        }

        // 2. OFF-TOPIC DETECTOR (only if no clear medical/lab keyword matched)
        boolean hasMedicalSignal = hasAnyMedicalOrLabSignal(text);
        if (!hasMedicalSignal && isOffTopic(text)) {
            return new AiTriageResult(buildOffTopicReply(lang), UrgencyLevel.LOW, null, "OffTopicGuard");
        }

        // 3. FRIENDLY GREETING (when user just says "привет" / "сәлем" / "hello")
        if (!hasMedicalSignal && isPureGreeting(text)) {
            return new AiTriageResult(buildGreetingReply(lang), UrgencyLevel.LOW, null, "BaymaxGreeting");
        }

        // 4. LAB RESULT INTERPRETATION & PREPARATION ENGINE
        if (LAB_KEYWORDS.stream().anyMatch(text::contains)) {
            return handleLabQuery(text, lang, context);
        }

        // 5. CLINICAL SYMPTOM TRIAGE
        boolean isRedFlag = RED_FLAG_KEYWORDS.stream().anyMatch(text::contains);
        TriageRule matched = RULES.stream()
            .filter(r -> r.keywords().stream().anyMatch(text::contains))
            .findFirst()
            .orElse(null);

        // If STILL no recognizable medical keyword at all -> do NOT guess a random doctor!
        if (matched == null && !isRedFlag) {
            return new AiTriageResult(buildGibberishReply(lang), UrgencyLevel.LOW, null, "ClarificationGuard");
        }
        if (matched == null) {
            matched = RULES.get(0); // Cardiologist for red-flag emergency
        }

        UrgencyLevel urgency = isRedFlag ? UrgencyLevel.URGENT : matched.defaultUrgency();
        if (!isRedFlag && (text.contains("38.") || text.contains("38,") || text.contains("очень больно") || text.contains("сильная боль"))) {
            urgency = UrgencyLevel.MEDIUM;
        }

        StringBuilder reply = new StringBuilder();
        if ("kk".equals(lang)) {
            reply.append("Симптомдарыңызды талдадым. Ұсынылатын маман: **").append(matched.specialtyLabelKk()).append("**.\n");
            reply.append("Шұғылдық деңгейі: **").append(urgencyLabelKk(urgency)).append("**.\n\n");
            reply.append("**Қабылдауға дейінгі ұсыныстар:**\n").append(matched.adviceKk());
            appendEmrNoteKk(reply, context);
            reply.append("\n\n_Ескерту: Sana AI ақпараты алдын ала бағдар беруге арналған және дәрігердің диагнозын алмастырмайды._");
        } else if ("en".equals(lang)) {
            reply.append("I analyzed your symptoms. Recommended specialist: **").append(matched.specialtyLabelEn()).append("**.\n");
            reply.append("Urgency level: **").append(urgency.name()).append("**.\n\n");
            reply.append("**Pre-visit recommendations:**\n").append(matched.adviceEn());
            appendEmrNoteEn(reply, context);
            reply.append("\n\n_Medical disclaimer: Sana AI provides preliminary clinical triage and does not replace a licensed physician._");
        } else {
            reply.append("Я проанализировал ваши симптомы. Оптимальный специалист: **").append(matched.specialtyLabelRu()).append("**.\n");
            reply.append("Уровень срочности: **").append(urgencyLabelRu(urgency)).append("**.\n\n");
            reply.append("**Рекомендации до приёма:**\n").append(matched.adviceRu());
            appendEmrNoteRu(reply, context);
            reply.append("\n\n_Дисклеймер: Sana AI выполняет предварительный триаж и не заменяет очную консультацию врача. При резком ухудшении состояния звоните 103._");
        }

        return new AiTriageResult(reply.toString(), urgency, matched.specialty(), "ClinicalTriageStrategy");
    }

    public boolean isGibberish(String raw, String lower) {
        if (raw == null || raw.isBlank()) return true;

        // Count real alphabetic letters
        long letterCount = lower.chars().filter(Character::isLetter).count();
        if (letterCount < 2) return true;

        // Purely numeric / punctuation check
        String lettersOnly = lower.replaceAll("[^a-zа-яёәіңғүұқөһ]", "");
        if (lettersOnly.length() < 2) return true;

        // Excessive single-character repetition (e.g. "ааааа", "ккккк", "zzzzzz")
        if (REPEAT_CHAR.matcher(lower).find()) return true;

        // If the entire input has only 1 or 2 unique letters and length >= 4 (e.g., "абабаб", "кккк")
        if (lettersOnly.length() >= 4 && lettersOnly.chars().distinct().count() <= 2) return true;

        // Keyboard mash sequences (e.g. "фываолдж", "asdfghjkl", "qwerty")
        for (String seq : KEYBOARD_MASH_SEQUENCES) {
            if (lower.contains(seq)) return true;
        }

        // Token-level gibberish analysis
        String[] tokens = lower.split("[\\s,.;:!?()\"'\\-–—]+");
        int wordTokens = 0;
        int badTokens = 0;
        for (String token : tokens) {
            if (token.isBlank()) continue;
            if (KNOWN_MED_ABBR.contains(token)) {
                wordTokens++;
                continue;
            }
            if (token.matches("\\d+([.,/]\\d+)?")) continue; // normal numbers like 38.2 or 120/80

            wordTokens++;
            // Mixed random letters + digits like "asdfgh123" (excluding known like "b12", "t4", "d3")
            if (MIXED_MASH_TOKEN.matcher(token).matches() && !token.matches("^(vit|b|в|d|д|t|т|hb|covid|homa|сахар|ттг|глюк).*")) {
                badTokens++;
                continue;
            }

            String tokLetters = token.replaceAll("[^a-zа-яёәіңғүұқөһ]", "");
            if (tokLetters.length() >= 4) {
                boolean hasVowel = tokLetters.matches(".*[аеёиоуыэюяәіөүұaeiouy].*");
                if (!hasVowel) {
                    badTokens++;
                    continue;
                }
                boolean validCluster = VALID_CONSONANT_SUBSTRINGS.stream().anyMatch(tokLetters::contains);
                if (!validCluster && (CONSONANT_CLUSTER_RU.matcher(tokLetters).find() || CONSONANT_CLUSTER_EN.matcher(tokLetters).find())) {
                    badTokens++;
                }
            }
        }

        return wordTokens > 0 && badTokens > 0 && (badTokens * 2 >= wordTokens);
    }

    private boolean isOffTopic(String lower) {
        return OFF_TOPIC_KEYWORDS.stream().anyMatch(lower::contains);
    }

    private boolean isPureGreeting(String lower) {
        return GREETING_KEYWORDS.stream().anyMatch(lower::contains) && lower.length() < 60;
    }

    private boolean hasAnyMedicalOrLabSignal(String lower) {
        if (RED_FLAG_KEYWORDS.stream().anyMatch(lower::contains)) return true;
        if (LAB_KEYWORDS.stream().anyMatch(lower::contains)) return true;
        return RULES.stream().anyMatch(r -> r.keywords().stream().anyMatch(lower::contains));
    }

    private AiTriageResult handleLabQuery(String text, String lang, AiTriageContext context) {
        StringBuilder sb = new StringBuilder();
        String recommendedSpecialty = "Therapist";
        boolean isPrep = text.contains("подготов") || text.contains("как сдать") || text.contains("натощак") || text.contains("дайындал");

        if (text.contains("витамин d") || text.contains("витамин д") || text.contains("25-oh") || text.contains("vitamin d")) {
            recommendedSpecialty = "Endocrinologist";
            sb.append("🧪 **Разбор анализа: Витамин D (25-OH)**\n")
              .append("• **Норма:** 30–100 нг/мл (оптимум 40–60 нг/мл).\n")
              .append("• **Ниже 30 нг/мл** — недостаточность, **ниже 20 нг/мл** — дефицит (проявляется усталостью, частыми ОРВИ, болями в костях).\n")
              .append("• **Подготовка:** за 4 часа не есть; за 2–3 дня по согласованию с врачом приостановить высокие дозы витамина D.\n")
              .append("• Рекомендую показать результат терапевту или эндокринологу для подбора точной дозировки.");
        } else if (text.contains("ферритин") || text.contains("желез") || text.contains("гемоглобин") || text.contains("hgb") || text.contains("оак") || text.contains("лейкоцит") || text.contains("кров")) {
            recommendedSpecialty = "Therapist";
            sb.append("🩸 **Анализ крови (ОАК / Гемоглобин / Ферритин / Лейкоциты)**\n")
              .append("• **Гемоглобин:** норма 120–145 г/л (жен.) и 130–160 г/л (муж.). Снижение указывает на анемию.\n")
              .append("• **Ферритин:** отражает запасы железа (ориентир ≥ 30–40 мкг/л). Низкий ферритин при нормальном гемоглобине — скрытый железодефицит.\n")
              .append("• **Лейкоциты:** норма 4.0–9.0 × 10⁹/л. Повышение часто говорит о воспалении или инфекции.\n")
              .append("• **Как подготовиться:** сдавать утром строго натощак (8–12 ч), пить только чистую воду.");
        } else if (text.contains("сахар") || text.contains("глюкоз") || text.contains("инсулин") || text.contains("ттг") || text.contains("т4")) {
            recommendedSpecialty = "Endocrinologist";
            sb.append("🧪 **Эндокринные анализы (Глюкоза / Инсулин / ТТГ / Т4)**\n")
              .append("• **Глюкоза венозной крови натощак:** норма 3.9–5.9 ммоль/л. Значения 6.1–6.9 — повод проверить HbA1c и индекс HOMA-IR.\n")
              .append("• **ТТГ (щитовидная железа):** норма 0.4–4.0 мЕд/л. Повышение ТТГ характерно для гипотиреоза, снижение — для гипертиреоза.\n")
              .append("• **Как подготовиться:** строго натощак утром до 10:00, до приёма утренней дозы гормональных препаратов.");
        } else if (text.contains("моч") || text.contains("оам") || text.contains("нечипоренко") || text.contains("белок в моче") || text.contains("зәр")) {
            recommendedSpecialty = "Therapist";
            sb.append("💧 **Анализы мочи (ОАМ / по Нечипоренко / Биохимия)**\n")
              .append("• **Норма ОАМ:** белок — отрицательно, глюкоза — отрицательно, лейкоциты до 3–5 в поле зрения.\n")
              .append("• Повышение лейкоцитов или белка может указывать на инфекцию мочевыводящих путей (цистит, пиелонефрит).\n")
              .append("• **Как подготовиться:** соберите утреннюю среднюю порцию мочи в стерильный контейнер после гигиенического туалета, накануне исключите свёклу и морковь.");
        } else if (text.contains("кал") || text.contains("копрограмм") || text.contains("скрытую кровь") || text.contains("дисбактериоз") || text.contains("гельминт") || text.contains("нәжіс")) {
            recommendedSpecialty = "Gastroenterologist";
            sb.append("🔬 **Анализы кала (Копрограмма / Скрытая кровь / Дисбактериоз)**\n")
              .append("• **Копрограмма** оценивает переваривание белков, жиров и углеводов, ферменты поджелудочной железы и воспаление кишечника.\n")
              .append("• **Скрытая кровь** — важный скрининг слизистой ЖКТ.\n")
              .append("• **Как подготовиться:** за 3 дня исключите слабительные, свечи и сорбенты; соберите материал в стерильный контейнер.");
        } else if (text.contains("кортизол") || text.contains("слюн") || text.contains("пцр") || text.contains("бакпосев") || text.contains("мазок") || text.contains("сілекей")) {
            recommendedSpecialty = text.contains("кортизол") ? "Endocrinologist" : "ENT";
            sb.append("🧬 **Анализы слюны и мазки (Кортизол / ПЦР / Бакпосев)**\n")
              .append("• **Утренний кортизол по слюне:** норма 6.0–21.0 нмоль/л. Повышение часто связано с хроническим стрессом или недосыпом, при стойком повышении нужен эндокринолог.\n")
              .append("• **ПЦР и бакпосев из зева:** точно определяют вирус/бактерию и чувствительность к антибиотикам.\n")
              .append("• **Как подготовиться:** за 1–3 часа не есть, не пить кофе, не чистить зубы и не использовать спреи для горла.");
        } else if (isPrep) {
            sb.append("📋 **Общая памятка подготовки к анализам в Sana:**\n")
              .append("• **Кровь:** утром натощак (8–12 ч), чистая вода разрешена, за сутки без алкоголя и спорта.\n")
              .append("• **Моча:** первая утренняя средняя порция в стерильный контейнер.\n")
              .append("• **Кал:** за 3 дня без слабительных и сорбентов, стерильный контейнер.\n")
              .append("• **Слюна / мазки:** до чистки зубов, за 1–3 ч без еды, кофе и спреев.\n\n")
              .append("Вы можете выбрать нужный анализ и оплатить его из Кошелька в разделе **«Сдать анализы»**.");
        } else {
            sb.append("🧪 **Расшифровка анализов с Бэймаксом AI**\n")
              .append("Укажите конкретный показатель и его значение (например: *«гемоглобин 110»*, *«витамин D 18»*, *«кортизол по слюне 24.8»* или *«повышены лейкоциты в моче»*), и я подробно разберу норму, причины отклонения и подготовку.\n")
              .append("Также вы можете открыть **«Мои результаты»** в разделе анализов и нажать **«Разобрать с Бэймаксом»** на любом готовом протоколе.");
        }

        appendEmrNoteRu(sb, context);
        sb.append("\n\n_Дисклеймер: расшифровка носит справочный характер и не заменяет заключение лечащего врача._");

        return new AiTriageResult(sb.toString(), UrgencyLevel.LOW, recommendedSpecialty, "BaymaxLabInterpreter");
    }

    private String buildGibberishReply(String lang) {
        if ("kk".equals(lang)) {
            return "Кешіріңіз, сізді толық түсіне алмадым 🤔 Өтінемін, сұрағыңызды түсінікті сөздермен жазыңыз — симптомдарыңызды, талдау атауын немесе қандай дәрігер қажет екенін көрсетіңіз.\n\nМысалы: «тамағым ауырып, қызуым 38» немесе «қан талдауын түсіндір».";
        }
        if ("en".equals(lang)) {
            return "Sorry, I didn't quite understand that 🤔 Please write your question in clear words — describe your symptoms, lab test name, or specialist you need.\n\nFor example: \"sore throat and fever 38\" or \"explain my blood test\".";
        }
        return "Извините, я вас не совсем понял 🤔 Пожалуйста, напишите вопрос нормальными словами — опишите симптомы, название анализа или какой врач вам нужен.\n\nНапример: «болит горло и температура 38» или «расшифруй анализ крови».";
    }

    private String buildOffTopicReply(String lang) {
        if ("kk".equals(lang)) {
            return "Мен Бэймакс AI — тек медицина, денсаулық, талдаулар және дәрігер таңдау бойынша маманданған көмекшімін 🩺\n\nМынадай сұрақтар қоя аласыз:\n• «Басым ауырып, қан қысымым көтерілді»\n• «Витамин D талдауына қалай дайындалу керек?»\n• «Қандағы гемоглобин 110 — бұл нені білдіреді?»";
        }
        if ("en".equals(lang)) {
            return "I'm Baymax AI — I specialize specifically in healthcare, symptoms, lab results, and finding the right doctor 🩺\n\nTry asking me:\n• \"I have a sore throat and fever 38.2\"\n• \"How do I prepare for a blood glucose test?\"\n• \"Explain elevated saliva cortisol 24.8\"";
        }
        return "Я Бэймакс AI — я специализируюсь именно на медицине, здоровье, расшифровке анализов и подборе врачей 🩺\n\nСпросите меня, например:\n• «Болит горло и температура 38.2»\n• «Как подготовиться к анализу крови на ферритин?»\n• «Расшифруй: кортизол по слюне 24.8»";
    }

    private String buildGreetingReply(String lang) {
        if ("kk".equals(lang)) {
            return "Сәлем! Мен — Бэймакс AI, сіздің ақылды медициналық көмекшіңіз 🩺\n\nМен сізге көмектесе аламын:\n• Симптомдарды талдап, аллергияңызды (Allergy Guard) ескеріп дәрігер таңдау\n• Қан, зәр, нәжіс және сілекей талдауларын түсіндіру\n• Кез келген талдауға дайындық ережесін айту\n\nҚандай шағымыңыз немесе сұрағыңыз бар?";
        }
        if ("en".equals(lang)) {
            return "Hello! I am Baymax AI, your smart healthcare assistant 🩺\n\nI can help you with:\n• Symptom triage considering your EMR allergies (Allergy Guard)\n• Interpreting blood, urine, stool, and saliva lab results\n• Lab test preparation checklists & finding doctors in your city\n\nWhat symptoms or health question can I help with today?";
        }
        return "Привет! Я — Бэймакс AI, ваш умный медицинский помощник 🩺\n\nЧем я могу помочь:\n• Разобрать симптомы с учётом ваших аллергий (Allergy Guard) и подобрать врача в вашем городе\n• Расшифровать анализы крови, мочи, кала и слюны\n• Объяснить, как правильно подготовиться к любому анализу\n\nНапишите, что вас беспокоит, или задайте вопрос по анализам!";
    }

    private void appendEmrNoteRu(StringBuilder sb, AiTriageContext ctx) {
        if (!ctx.allergies().isEmpty()) {
            sb.append("\n\n⚠️ **Учтено из вашей медкарты (Allergy Guard):** у вас отмечена аллергия на ")
              .append(String.join(", ", ctx.allergies()))
              .append(". Обязательно избегайте препаратов этих групп при самопомощи — наш врач увидит это предупреждение автоматически.");
        }
        if (ctx.chronicConditions() != null && !ctx.chronicConditions().isBlank()) {
            sb.append("\n📋 **Хронические особенности в карте:** ").append(ctx.chronicConditions()).append(".");
        }
    }

    private void appendEmrNoteKk(StringBuilder sb, AiTriageContext ctx) {
        if (!ctx.allergies().isEmpty()) {
            sb.append("\n\n⚠️ **Медкартаңыздан ескерілді (Allergy Guard):** ")
              .append(String.join(", ", ctx.allergies()))
              .append(" препараттарына аллергияңыз бар. Осы топтағы дәрілерден аулақ болыңыз.");
        }
    }

    private void appendEmrNoteEn(StringBuilder sb, AiTriageContext ctx) {
        if (!ctx.allergies().isEmpty()) {
            sb.append("\n\n⚠️ **EMR Allergy Guard Note:** Your chart lists allergies to ")
              .append(String.join(", ", ctx.allergies()))
              .append(". Avoid these drug classes; your Sana physician is automatically alerted.");
        }
    }

    private String detectLanguage(String text, String requestedLang) {
        if (text.matches(".*[әіңғүұқөһ].*")) return "kk";
        if (text.matches(".*[а-яё].*")) return "ru";
        if (requestedLang != null && List.of("ru", "kk", "en").contains(requestedLang.toLowerCase())) {
            return requestedLang.toLowerCase();
        }
        if (text.matches(".*[a-z].*") && !text.matches(".*[а-яё].*")) return "en";
        return "ru";
    }

    private String urgencyLabelRu(UrgencyLevel u) {
        return switch (u) {
            case URGENT -> "Высокая (срочная консультация)";
            case MEDIUM -> "Средняя (желательно в течение 24–48 ч)";
            case LOW -> "Плановая";
        };
    }

    private String urgencyLabelKk(UrgencyLevel u) {
        return switch (u) {
            case URGENT -> "Жоғары (шұғыл қаралу қажет)";
            case MEDIUM -> "Орташа (24–48 сағат ішінде қаралу ұсынылады)";
            case LOW -> "Жоспарлы";
        };
    }
}
