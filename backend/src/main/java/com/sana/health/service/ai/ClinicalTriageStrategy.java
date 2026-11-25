package com.sana.health.service.ai;

import com.sana.health.entity.UrgencyLevel;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Locale;

/**
 * Built-in deterministic multilingual (RU / ҚАЗ / EN) Clinical Triage Strategy.
 * Always available with zero external API keys, factoring in patient EMR allergies and chronic conditions.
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
            List.of("сахар", "диабет", "щитовид", "гормон", "усталост", "вес", "жажд", "қант", "қалқанша", "гормон", "diabetes", "thyroid", "hormone", "fatigue"),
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
            List.of("температур", "кашел", "озноб", "слабост", "простуд", "орви", "грипп", "ломот", "қызу", "жөтел", "тұмау", "әлсіздік", "fever", "cough", "cold", "flu", "chills", "tired"),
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
        String text = context.userMessage() != null ? context.userMessage().toLowerCase(Locale.ROOT) : "";
        String lang = detectLanguage(text, context.language());

        boolean isRedFlag = RED_FLAG_KEYWORDS.stream().anyMatch(text::contains);
        TriageRule matched = RULES.stream()
            .filter(r -> r.keywords().stream().anyMatch(text::contains))
            .findFirst()
            .orElse(RULES.get(RULES.size() - 1)); // default Therapist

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
        if (text.matches(".*[a-z].*") && !text.matches(".*[а-яё].*")) return "en";
        if (requestedLang != null && List.of("ru", "kk", "en").contains(requestedLang.toLowerCase())) {
            return requestedLang.toLowerCase();
        }
        return "ru";
    }

    private String urgencyLabelRu(UrgencyLevel level) {
        return switch (level) {
            case LOW -> "Низкий (плановый приём)";
            case MEDIUM -> "Средний (рекомендуется визит в ближайшие 24–48 ч)";
            case URGENT -> "Срочно (не откладывайте обращение к врачу)";
        };
    }

    private String urgencyLabelKk(UrgencyLevel level) {
        return switch (level) {
            case LOW -> "Төмен (жоспарлы қабылдау)";
            case MEDIUM -> "Орташа (24–48 сағат ішінде қаралу ұсынылады)";
            case URGENT -> "Шұғыл (дәрігерге дереу қаралыңыз)";
        };
    }
}
