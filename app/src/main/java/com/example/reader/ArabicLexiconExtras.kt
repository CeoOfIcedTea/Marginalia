package com.example.reader

/**
 * Offline English→Arabic glosses and Arabic→Arabic root/morphology/synonym enrichments
 * powering instant bilingual (EN↔AR) and monolingual (AR↔AR) dictionary browsing.
 */
object ArabicLexiconExtras {

    data class EnglishToArabicGloss(
        val translations: List<String>,
        val partOfSpeechAr: String,
        val definitionAr: String,
        val synonymsAr: List<String> = emptyList()
    )

    data class ArabicMorphologyMeta(
        val root: String,
        val pluralOrForm: String = "",
        val synonyms: List<String> = emptyList()
    )

    val englishToArabic: Map<String, EnglishToArabicGloss> = mapOf(
        "aberration" to EnglishToArabicGloss(listOf("شذوذ", "انحراف", "خروج عن المألوف"), "اسم", "خروج غير معتاد عمّا هو طبيعي أو متوقّع.", listOf("استثناء", "مخالفة")),
        "aesthetic" to EnglishToArabicGloss(listOf("جمالي", "ذوق جمالي", "مذهب فنّي"), "صفة / اسم", "متصل بتقدير الجمال، أو المبادئ التي تحكم عملاً فنّياً.", listOf("فنّي", "بديع")),
        "allegory" to EnglishToArabicGloss(listOf("رمزية", "حكاية رمزية", "مَجاز"), "اسم", "قصة أو قصيدة تكشف وراء ظاهرها معنى أخلاقياً أو فكرياً خفياً.", listOf("استعارة", "تمثيل")),
        "altruism" to EnglishToArabicGloss(listOf("إيثار", "تضحية", "حب الخير للغير"), "اسم", "الاهتمام الصادق بمصلحة الآخرين دون انتظار مقابل.", listOf("نكران الذات", "بذل")),
        "ambivalent" to EnglishToArabicGloss(listOf("متردّد", "مزدوج الشعور"), "صفة", "اجتماع مشاعر متناقضة أو متعارضة تجاه أمر ما.", listOf("حائر", "متقلّب")),
        "anachronism" to EnglishToArabicGloss(listOf("مفارقة تاريخية", "خطأ زمني"), "اسم", "وضع شيء في غير عصره أو زمانه المناسب.", listOf("نشاز زمني")),
        "anomaly" to EnglishToArabicGloss(listOf("ظاهرة شاذة", "استثناء", "اختلال"), "اسم", "أمر ينحرف عن القاعدة أو السياق المألوف.", listOf("شذوذ", "تباين")),
        "apathy" to EnglishToArabicGloss(listOf("لامبالاة", "تبلّد", "فتور"), "اسم", "غياب الاهتمام أو الحماس أو التفاعل الوجداني.", listOf("جمود", "إعراض")),
        "arcane" to EnglishToArabicGloss(listOf("غامض", "خفي", "مُبهَم"), "صفة", "أمر لا يفهمه إلا القليلون لِما فيه من غموض وأسرار.", listOf("ملتبس", "سري")),
        "archetype" to EnglishToArabicGloss(listOf("نموذج أصلي", "مثال متكرّر"), "اسم", "نمط أو رمز أدبي وإنساني أصيل يتكرّر عبر الأعمال.", listOf("قدوة", "أصل")),
        "ardent" to EnglishToArabicGloss(listOf("متحمّس", "شغوف", "متّقد"), "صفة", "شديد الحماس والعاطفة الصادقة تجاه هدف أو فكرة.", listOf("مولَع", "مشتعل")),
        "austere" to EnglishToArabicGloss(listOf("صارم", "متقشّف", "بسيط حدّ الصرامة"), "صفة", "جادّ في طبعه أو خالٍ من الزخرف والترف.", listOf("زاهد", "حازم")),
        "banal" to EnglishToArabicGloss(listOf("مبتذل", "سوقي", "مكرّر"), "صفة", "يفتقر إلى الأصالة والجدّة حتى غدا مملّاً.", listOf("تافه", "عادي")),
        "benevolent" to EnglishToArabicGloss(listOf("خيّر", "عطوف", "محسن"), "صفة", "يضمر الخير للناس ويتصرّف بلطف وكرم.", listOf("رحيم", "كريم")),
        "brevity" to EnglishToArabicGloss(listOf("إيجاز", "اختصار", "قِصر"), "اسم", "التعبير الدقيق بكلمات قليلة دون إسهاب.", listOf("إيجاز", "مقتضب")),
        "bucolic" to EnglishToArabicGloss(listOf("ريفي", "رعوي"), "صفة", "يعكس جمال الريف وهدوء الطبيعة والمراعي.", listOf("طبيعي", "هادئ")),
        "cacophony" to EnglishToArabicGloss(listOf("نشاز صوتي", "ضجيج متنافر"), "اسم", "مزيج مزعج ومتنافر من الأصوات الحادّة.", listOf("صخب", "جلبة")),
        "cadence" to EnglishToArabicGloss(listOf("إيقاع", "نغمة", "تواتر"), "اسم", "تدفّق صوتي متناغم أو تدرّج موسيقي في الكلام.", listOf("نبرة", "وزن")),
        "candor" to EnglishToArabicGloss(listOf("صراحة", "عفوية", "صدق"), "اسم", "التعبير الصادق والمباشر دون مواربة أو تكلّف.", listOf("وضوح", "أمانة")),
        "catharsis" to EnglishToArabicGloss(listOf("تطهير نفسي", "تنفيس وجداني"), "اسم", "التخلّص من المشاعر المكبوتة والشعور بالارتياح بعدها.", listOf("تفريغ", "سكينة")),
        "clandestine" to EnglishToArabicGloss(listOf("سري", "خفي", "متكتّم"), "صفة", "يجري في الخفاء بعيداً عن الأنظار.", listOf("مستور", "غامض")),
        "cogent" to EnglishToArabicGloss(listOf("مقنع", "وجيه", "محكم"), "صفة", "واضح الحجّة ومتماسك منطقياً.", listOf("قاطع", "دامغ")),
        "colloquial" to EnglishToArabicGloss(listOf("عامي", "دارج", "محكي"), "صفة", "مستخدم في الحديث اليومي لا في الأسلوب الرسمي الفصيح.", listOf("مألوف", "شعبي")),
        "cryptic" to EnglishToArabicGloss(listOf("مُلغَز", "غامض", "مشفّر"), "صفة", "يحمل دلالة خفية يصعب حلّها مباشرة.", listOf("مبهم", "خفي")),
        "dearth" to EnglishToArabicGloss(listOf("ندرة", "شُحّ", "قلّة"), "اسم", "نقص شديد في شيء مهم أو مطلوب.", listOf("عوز", "فقر")),
        "decorum" to EnglishToArabicGloss(listOf("لياقة", "وقار", "أدب السلوك"), "اسم", "الالتزام بالذوق العام وحسن التصرّف.", listOf("حشمة", "احتشام")),
        "denouement" to EnglishToArabicGloss(listOf("خاتمة الحبكة", "حلّ العقدة"), "اسم", "الجزء الأخير من العمل القصصي حيث تتّضح الخيوط والنتائج.", listOf("نهاية", "انفراج")),
        "despondent" to EnglishToArabicGloss(listOf("قانط", "يائس", "محبط"), "صفة", "فقد الأمل وتراجع معنوياته.", listOf("حزين", "مكسور")),
        "dichotomy" to EnglishToArabicGloss(listOf("ثنائية متقابلة", "تضادّ", "انقسام"), "اسم", "انفصال حاد بين مفهومين أو جانبين متقابلين.", listOf("تباين", "فصل")),
        "diffident" to EnglishToArabicGloss(listOf("خجول", "متردّد", "ضعيف الثقة"), "صفة", "يميل إلى التحفّظ بسبب قلّة الثقة بالنفس.", listOf("محتشم", "هيّاب")),
        "dilemma" to EnglishToArabicGloss(listOf("معضلة", "مأزق", "حيرة"), "اسم", "موقف يضطر المرء للاختيار بين خيارين كلاهما صعب.", listOf("ورطة", "إشكال")),
        "ebullient" to EnglishToArabicGloss(listOf("مبتهج", "متدفق حيوية", "مشرق"), "صفة", "مفعم بالبهجة والحماسة والنشاط.", listOf("مرح", "نشيط")),
        "eclectic" to EnglishToArabicGloss(listOf("انتقائي", "متنوّع المصادر"), "صفة", "يجمع أفكاره أو ذوقه من مصادر وثقافات شتّى.", listOf("شامل", "مختار")),
        "efficacy" to EnglishToArabicGloss(listOf("فعالية", "جدوى", "نجاعة"), "اسم", "القدرة الحقيقية على تحقيق النتيجة المرجوّة.", listOf("كفاءة", "أثر")),
        "elegy" to EnglishToArabicGloss(listOf("رثاء", "مرثية"), "اسم", "قصيدة تأملية حزينة تُنشد في رثاء راحل أو زمن ماضٍ.", listOf("نواح", "تأبين")),
        "eloquent" to EnglishToArabicGloss(listOf("فصيح", "بليغ", "مؤثّر"), "صفة", "قادر على التعبير بسلاسة وقوّة إقناع.", listOf("لسِن", "بارع")),
        "elusive" to EnglishToArabicGloss(listOf("عصيّ المنال", "مراوغ", "صعب الإدراك"), "صفة", "يصعب الإمساك به أو فهمه بدقّة.", listOf("متملّص", "بعيد")),
        "empathy" to EnglishToArabicGloss(listOf("تعاطف", "تفهّم وجداني"), "اسم", "القدرة على استشعار مشاعر الآخرين وتفهّمها من الداخل.", listOf("تآلف", "شفقة")),
        "enigma" to EnglishToArabicGloss(listOf("لغز", "أحجية", "سرّ غامض"), "اسم", "شخص أو أمر يحار العقل في تفسيره.", listOf("معضلة", "مجهول")),
        "ephemeral" to EnglishToArabicGloss(listOf("عابر", "زائل", "سريع الفناء"), "صفة", "لا يدوم إلا فترة قصيرة جداً.", listOf("مؤقّت", "فانٍ")),
        "epilogue" to EnglishToArabicGloss(listOf("خاتمة", "تذييل"), "اسم", "فصل ختامي في كتاب أو مسرحية يعلّق على ما آل إليه الأمر.", listOf("عاقبة", "تتمّة")),
        "epiphany" to EnglishToArabicGloss(listOf("إلهام مفاجئ", "إشراقة وعي", "تجلٍّ"), "اسم", "لحظة إدراك عميق ومفاجئ لحقيقة كانت خافية.", listOf("كشف", "بصيرة")),
        "equanimity" to EnglishToArabicGloss(listOf("رباطة جأش", "سكينة", "اتزان نفسي"), "اسم", "هدوء النفس وتوازنها خصوصاً عند الشدائد.", listOf("طمأنينة", "وقار")),
        "erudite" to EnglishToArabicGloss(listOf("متبحّر", "عالِم", "واسع المعرفة"), "صفة", "يتمتّع بثقافة غزيرة ومعرفة دقيقة.", listOf("فقيه", "موسوعي")),
        "ethereal" to EnglishToArabicGloss(listOf("أثيري", "شفّاف", "رقيق للغاية"), "صفة", "مفرط في الرقّة والخفّة كأنه من عالم آخر.", listOf("لطيف", "روحاني")),
        "euphemism" to EnglishToArabicGloss(listOf("تلطيف لغوي", "كناية لطيفة"), "اسم", "استبدال تعبير قاسٍ بعبارة ألطف وأقل حدّة.", listOf("تورية", "تهذيب")),
        "facetious" to EnglishToArabicGloss(listOf("مازح في غير محلّه", "ساخر"), "صفة", "معالجة موضوع جاد بمزاح غير ملائم.", listOf("هازئ", "مستهتر")),
        "fallacy" to EnglishToArabicGloss(listOf("مغالطة", "وهم", "اعتقاد خاطئ"), "اسم", "فكرة خاطئة مبنية على استدلال غير سليم.", listOf("ضلال", "لبس")),
        "fastidious" to EnglishToArabicGloss(listOf("دقيق جداً", "شديد التدقيق", "موسوس بالتفاصيل"), "صفة", "حريص أشد الحرص على الدقّة والإتقان.", listOf("متقن", "حساس")),
        "fervent" to EnglishToArabicGloss(listOf("حارّ العاطفة", "متوقّد", "متحمّس"), "صفة", "مليء بالشغف والانفعال الصادق.", listOf("متلهّف", "شديد")),
        "folio" to EnglishToArabicGloss(listOf("صحيفة", "ورقة مخطوطة", "مجلّد كبير"), "اسم", "ورقة مفردة في كتاب أو طبعة ذات قطع كبير.", listOf("مخطوط", "صحيفة")),
        "fortitude" to EnglishToArabicGloss(listOf("صلابة", "صبر وجَلَد", "شجاعة"), "اسم", "الثبات والصبر عند الألم والمحن.", listOf("عزيمة", "بأس")),
        "garrulous" to EnglishToArabicGloss(listOf("ثرثار", "كثير الكلام"), "صفة", "يسترسل في الحديث بلا داعٍ خصوصاً في التوافه.", listOf("مهذار")),
        "grandiloquent" to EnglishToArabicGloss(listOf("متقعّر", "طنّان", "فخم الأسلوب بتكلّف"), "صفة", "يستخدم ألفاظاً مبالغاً في فخامتها لاستعراض البلاغة.", listOf("مفخّم", "متشدّق")),
        "gregarious" to EnglishToArabicGloss(listOf("اجتماعي", "أنيس", "محبّ للصحبة"), "صفة", "يميل إلى مخالطة الناس والأنس بهم.", listOf("ودود", "ألِف")),
        "halcyon" to EnglishToArabicGloss(listOf("هادئ وسعيد", "رغيد"), "صفة", "يصف زمناً مضى اتسم بالطمأنينة والصفاء.", listOf("هانئ", "وادع")),
        "harbinger" to EnglishToArabicGloss(listOf("بشير", "نذير", "طليعة"), "اسم", "ما يمهّد لوقوع أمر قادم ويدلّ عليه.", listOf("مبشّر", "علامة")),
        "hubris" to EnglishToArabicGloss(listOf("غطرسة", "كبرياء قاتلة", "غرور"), "اسم", "اعتداد مفرط بالنفس يقود غالباً إلى السقوط في المآسي.", listOf("تكبّر", "صلف")),
        "iconoclast" to EnglishToArabicGloss(listOf("متمرد على المألوف", "مُحطّم الأصنام الفكرية"), "اسم", "من يتصدّى للمعتقدات أو الأعراف الراسخة.", listOf("ثائر", "مجدّد")),
        "idyllic" to EnglishToArabicGloss(listOf("شاعري", "فاتن وهادئ", "مثالي"), "صفة", "ينعم بجمال وهدوء وصفاء يأسر القلب.", listOf("هانئ", "بديع")),
        "impetuous" to EnglishToArabicGloss(listOf("مندفع", "متهوّر", "سريع التصرّف"), "صفة", "يتصرّف بسرعة دون تروٍّ أو تفكير.", listOf("متسرّع", "أهوج")),
        "implacable" to EnglishToArabicGloss(listOf("لا يلين", "عنيد", "لا يُهدَّأ"), "صفة", "لا يتراجع ولا يقبل المساومة أو التهدئة.", listOf("صلب", "قاسٍ")),
        "ineffable" to EnglishToArabicGloss(listOf("يفوق الوصف", "يعجز عنه البيان"), "صفة", "عظيم أو عميق إلى حدّ لا تسعه الكلمات.", listOf("جليل", "مذهل")),
        "ingenious" to EnglishToArabicGloss(listOf("بارع", "مبتكر", "ذكي"), "صفة", "يتميّز بالابتكار والفطنة والحيلة الذكية.", listOf("مبدع", "عالمي")),
        "intrepid" to EnglishToArabicGloss(listOf("جريء", "مقدام", "باسل"), "صفة", "لا يهاب المخاطر والمجاهيل.", listOf("شجاع", "جسور")),
        "irony" to EnglishToArabicGloss(listOf("سخرية", "مفارقة"), "اسم", "قول الشيء وقصد ضدّه، أو وقوع عكس المتوقّع.", listOf("تهكّم", "تناقض")),
        "jubilant" to EnglishToArabicGloss(listOf("مبتهج", "فرح منتصر"), "صفة", "يفيض سروراً وغبطة بنصر أو خبر سار.", listOf("مسرور", "طرب")),
        "juxtapose" to EnglishToArabicGloss(listOf("يُجاور", "يُقابل بين"), "فعل", "وضع أمرين متجاورين لإبراز التباين أو المقارنة بينهما.", listOf("يقارن", "يضمّ")),
        "kinetic" to EnglishToArabicGloss(listOf("حركي", "نابض بالحيوية"), "صفة", "متصل بالحركة والطاقة والتدفق الحيّ.", listOf("ديناميكي", "حيوي")),
        "kindred" to EnglishToArabicGloss(listOf("متآلف", "شبيه", "ذو قرابة"), "صفة / اسم", "يشترك في الطباع أو الروح أو القربى.", listOf("قرين", "مقارب")),
        "laconic" to EnglishToArabicGloss(listOf("موجز", "مقتضب", "قليل الكلام"), "صفة", "يعبّر بأقل قدر ممكن من الألفاظ.", listOf("مختصر", "حاسم")),
        "lament" to EnglishToArabicGloss(listOf("يرثي", "ينعى", "حسرة"), "فعل / اسم", "تعبير عميق عن الحزن والأسى لفقد أو غياب.", listOf("ندب", "أسف")),
        "languid" to EnglishToArabicGloss(listOf("فاتر", "متراخٍ", "وئيد"), "صفة", "بطيء ومسترخٍ دون رغبة في بذل جهد.", listOf("كسلان", "هادئ")),
        "lexicon" to EnglishToArabicGloss(listOf("معجم", "مفردات", "قاموس"), "اسم", "مجموع كلمات لغة ما أو مصطلحات حقل معرفي.", listOf("قاموس", "ثروة لغوية")),
        "lucid" to EnglishToArabicGloss(listOf("واضح", "جليّ", "صافي الذهن"), "صفة", "سهل الفهم ومشرق العرض.", listOf("مبين", "صريح")),
        "luminous" to EnglishToArabicGloss(listOf("مشرق", "مضيء", "متألّق"), "صفة", "يشعّ نوراً وصفاءً في المعنى أو الصورة.", listOf("منير", "وضّاء")),
        "magnanimous" to EnglishToArabicGloss(listOf("شهم", "كريم النفس", "صفوح"), "صفة", "كبير القلب يسامح خصومه بسخاء.", listOf("نَبيل", "سمح")),
        "marginalia" to EnglishToArabicGloss(listOf("حواشٍ", "هوامش", "تعليقات جانبية"), "اسم", "ملاحظات أو شروح مكتوبة على هوامش الكتب.", listOf("شروح", "تعليقات")),
        "melancholy" to EnglishToArabicGloss(listOf("شجن", "كآبة لطيفة", "حزن تأملي"), "اسم / صفة", "حزن عميق وهادئ يدعو للتأمّل.", listOf("أسى", "حنين")),
        "metaphor" to EnglishToArabicGloss(listOf("استعارة", "مجاز"), "اسم", "صورة بلاغية يُسند فيها وصف شيء إلى آخر لتشبيه خفيّ.", listOf("تشبيه", "كناية")),
        "meticulous" to EnglishToArabicGloss(listOf("دقيق", "شديد العناية بالتفاصيل"), "صفة", "يؤدي عمله بحرص بالغ وإتقان تام.", listOf("متأنٍّ", "حريص")),
        "munificent" to EnglishToArabicGloss(listOf("سخيّ", "جواد", "بالغ الكرم"), "صفة", "كريم إلى حدّ يفوق المألوف.", listOf("معطاء", "كريم")),
        "nefarious" to EnglishToArabicGloss(listOf("آثم", "شِرّير", "خبيث"), "صفة", "شديد السوء أو متورط في أفعال إجرامية.", listOf("فاسد", "ظالم")),
        "nemesis" to EnglishToArabicGloss(listOf("خصم لدود", "قدر لا مفرّ منه"), "اسم", "السبب الحتمي للسقوط أو المنافس العنيد.", listOf("عدو", "مصير")),
        "nostalgia" to EnglishToArabicGloss(listOf("حنين", "شوق للماضي"), "اسم", "شوق دافئ ممزوج بالشجن نحو أيام مضت.", listOf("تذكّر", "توق")),
        "nuance" to EnglishToArabicGloss(listOf("فارق دقيق", "ظلّ معنى", "لمسة"), "اسم", "فرق لطيف في المعنى أو النبرة أو اللون.", listOf("دقّة", "تدرّج")),
        "obfuscate" to EnglishToArabicGloss(listOf("يُعتم", "يُغمض", "يعقّد"), "فعل", "جعل المعنى عسيراً أو غير واضح عمداً أو إرباكاً.", listOf("يُربك", "يُلبّس")),
        "omniscient" to EnglishToArabicGloss(listOf("عليم بكل شيء", "راوٍ كلّيّ المعرفة"), "صفة", "يمتلك معرفة شاملة كما في السرد بضمير الغائب.", listOf("محيط", "خبير")),
        "onus" to EnglishToArabicGloss(listOf("عبء", "مسؤولية", "واجب"), "اسم", "التزام يقع على عاتق شخص معيّن.", listOf("تَبِعة", "مهمّة")),
        "opulent" to EnglishToArabicGloss(listOf("فخم", "مترف", "بَاذِخ"), "صفة", "مليء بالثراء والترف والزينة اللافتة.", listOf("فاخر", "غني")),
        "ostensible" to EnglishToArabicGloss(listOf("ظاهري", "مزعوم"), "صفة", "يبدو حقيقياً في الظاهر لكنه ليس كذلك بالضرورة.", listOf("مُدَّعى", "شكلي")),
        "palimpsest" to EnglishToArabicGloss(listOf("رقّ ممسوح معاد الكتابة", "طِرس"), "اسم", "مخطوطة أُزيل نصها القديم لتُكتب فوقها كتابة جديدة.", listOf("مخطوط", "طرس")),
        "panacea" to EnglishToArabicGloss(listOf("علاج شامل", "ترياق لكل داء"), "اسم", "حلّ سحري يُزعم أنه يعالج كل المشكلات.", listOf("دواء", "مخرج")),
        "paradox" to EnglishToArabicGloss(listOf("مفارقة", "تناقض ظاهري"), "اسم", "عبارة تبدو متناقضة للوهلة الأولى لكنها تخفي حقيقة عميقة.", listOf("تعارض", "عجب")),
        "pathos" to EnglishToArabicGloss(listOf("شجن مؤثّر", "استعطاف"), "اسم", "خاصية تثير في النفس التعاطف أو الحزن النبيل.", listOf("رِقّة", "ألم")),
        "pedagogical" to EnglishToArabicGloss(listOf("تربوي", "تعليمي"), "صفة", "متعلّق بطرائق التدريس ونقل المعرفة.", listOf("تعليمي", "توجيهي")),
        "penchant" to EnglishToArabicGloss(listOf("ميل", "هوى", "ولع"), "اسم", "إقبال متكرّر ومحبّة خاصّة تجاه أمر ما.", listOf("رغبة", "نزعة")),
        "perfunctory" to EnglishToArabicGloss(listOf("روتيني", "فاتر", "مُقتضب بلا عناية"), "صفة", "يُؤدّى بأقل قدر من الجهد أو الاهتمام.", listOf("شكلي", "آلي")),
        "pernicious" to EnglishToArabicGloss(listOf("وبيل", "ضارّ", "مؤذٍ بتدريج"), "صفة", "له أثر مدمّر أو مؤذٍ يتسلّل ببطء.", listOf("خبيث", "مهلك")),
        "perspicacious" to EnglishToArabicGloss(listOf("ثاقب البصيرة", "فطِن"), "صفة", "سريع الإدراك وقادر على كشف حقائق الأمور.", listOf("ذكي", "لبيب")),
        "poignant" to EnglishToArabicGloss(listOf("مؤثّر", "موجِع القلب", "عميق الأثر"), "صفة", "يثير حزناً رقيقاً أو أسىً صادقاً في النفس.", listOf("مُبكٍ", "شجيّ")),
        "pragmatic" to EnglishToArabicGloss(listOf("عملي", "واقعي"), "صفة", "يعالج الأمور بمنطق الواقع والنتائج لا النظريات فقط.", listOf("موضوعي", "نفعي")),
        "prolific" to EnglishToArabicGloss(listOf("غزير الإنتاج", "مثمر"), "صفة", "ينتج الكثير من الأعمال والكتابات والأفكار.", listOf("وفر", "خصيب")),
        "prologue" to EnglishToArabicGloss(listOf("مقدّمة", "استهلال", "ديباجة"), "اسم", "جزء تمهيدي في بداية عمل أدبي أو مسرحي.", listOf("تمهيد", "افتتاحية")),
        "prudent" to EnglishToArabicGloss(listOf("حصيف", "متأنٍّ", "حكيم"), "صفة", "يتّسم بالحذر وبعد النظر عند اتخاذ القرار.", listOf("عاقل", "رشيد")),
        "quagmire" to EnglishToArabicGloss(listOf("مستنقع", "مأزق معقّد"), "اسم", "أرض وحلة أو موقف شائك يصعب الخروج منه.", listOf("ورطة", "عقبة")),
        "quixotic" to EnglishToArabicGloss(listOf("مثالي حالم", "خيالي غير عملي"), "صفة", "ساعٍ لمثل عليا بعيدة عن الواقع.", listOf("رومانسي", "مفرط المثالية")),
        "quintessential" to EnglishToArabicGloss(listOf("جوهري", "النموذج الأمثل"), "صفة", "يمثّل أصفى وأكمل صورة لفئة أو صفة ما.", listOf("أصيل", "مثالي")),
        "rancor" to EnglishToArabicGloss(listOf("ضغينة", "حقد دفين", "مرارة"), "اسم", "مرارة أو عداوة مزمنة في النفس.", listOf("غلّ", "بغضاء")),
        "recalcitrant" to EnglishToArabicGloss(listOf("عنيد", "متمرد", "عصيّ الانقياد"), "صفة", "يرفض التعاون أو الخضوع للسلطة والنظام.", listOf("عاصٍ", "جامح")),
        "resilient" to EnglishToArabicGloss(listOf("مَرِن", "صامد", "قادر على التعافي"), "صفة", "ينهض سريعاً بعد الشدائد والأزمات.", listOf("متين", "صلب")),
        "reticent" to EnglishToArabicGloss(listOf("كتوم", "متحفّظ"), "صفة", "لا يفصح عن أفكاره أو مشاعره بسهولة.", listOf("صموت", "حذر")),
        "reverie" to EnglishToArabicGloss(listOf("شرود جميل", "أحلام يقظة", "تأمّل"), "اسم", "استغراق لطيف في الخيال والأفكار.", listOf("هواجس", "خلوة")),
        "rhetoric" to EnglishToArabicGloss(listOf("بلاغة", "خطابة"), "اسم", "فنّ الإقناع وحسن التعبير في الكلام والكتابة.", listOf("بيان", "فصاحة")),
        "sagacious" to EnglishToArabicGloss(listOf("حصيف", "ثاقب الرأي", "حكيم"), "صفة", "صاحب تمييز عقلي وحكم سديد.", listOf("عاقل", "بصير")),
        "salient" to EnglishToArabicGloss(listOf("بارز", "جوهري", "لافت"), "صفة", "الأكثر وضوحاً وأهمية بين سائر النقاط.", listOf("رئيسي", "ظاهر")),
        "sanguine" to EnglishToArabicGloss(listOf("متفائل", "مطمئن"), "صفة", "يميل إلى الأمل والإيجابية رغم الصعوبات.", listOf("مبشّر", "واثق")),
        "serendipity" to EnglishToArabicGloss(listOf("مصادفة سعيدة", "حسن طالع"), "اسم", "الوقوع غير المخطّط له على شيء ثمين ومفرح.", listOf("حظ", "توفيق")),
        "soliloquy" to EnglishToArabicGloss(listOf("مناجاة فردية", "مونولوج داخلي"), "اسم", "التحدّث بالنفس بصوت مسموع كما في المسرح.", listOf("بوح", "حديث النفس")),
        "solitude" to EnglishToArabicGloss(listOf("عزلة هادئة", "خلوة", "وحدة"), "اسم", "البقاء منفرداً في هدوء وصفاء.", listOf("انفراد", "سكون")),
        "somber" to EnglishToArabicGloss(listOf("قاتم", "كئيب", "وقور حزين"), "صفة", "مظلم اللون أو ثقيل الجوّ بالحزن والرهبة.", listOf("عبوس", "مكفهرّ")),
        "stoic" to EnglishToArabicGloss(listOf("رواقي", "صبور جلِد"), "اسم / صفة", "يتحمّل الألم والمصاعب بثبات دون شكوى.", listOf("متماسك", "ثابت")),
        "sublime" to EnglishToArabicGloss(listOf("سامٍ", "جليل", "بديع مهيب"), "صفة", "عظيم الجمال والرفعة يبعث على الإعجاب والخشوع.", listOf("رفيع", "مهيب")),
        "succinct" to EnglishToArabicGloss(listOf("موجز", "مركز", "واضح ومختصر"), "صفة", "يُعبّر عن المعنى بإيجاز ودقّة.", listOf("مقتضب", "جامع")),
        "surreptitious" to EnglishToArabicGloss(listOf("مُختلس", "خفيّ", "متكتّم"), "صفة", "يتمّ خلسةً بعيداً عن الأنظار.", listOf("سري", "مريب")),
        "synthesis" to EnglishToArabicGloss(listOf("تركيب", "توليف", "دمج"), "اسم", "الجمع بين أفكار أو عناصر متفرّقة في كلٍّ متماسك.", listOf("تآلف", "خلاصة")),
        "tacit" to EnglishToArabicGloss(listOf("ضمني", "مسكوت عنه"), "صفة", "مفهوم ومتّفق عليه دون تصريح مباشر.", listOf("خفي", "مضمر")),
        "taciturn" to EnglishToArabicGloss(listOf("قليل الكلام", "صموت"), "صفة", "طبع يميل إلى الصمت والتحفّظ في الحديث.", listOf("كتوم", "منطوٍ")),
        "tangential" to EnglishToArabicGloss(listOf("جانبي", "هامشي", "بعيد قليلاً عن الصلب"), "صفة", "يمسّ الموضوع بخفّة أو يبتعد عن محوره الأساسي.", listOf("عرضي", "فرعي")),
        "tenacious" to EnglishToArabicGloss(listOf("مُصرّ", "عنيد", "متماسك"), "صفة", "يتمسّك بهدفه بإصرار ومثابرة شديدة.", listOf("مثابر", "صلب")),
        "terse" to EnglishToArabicGloss(listOf("مقتضب", "حادّ الإيجاز"), "صفة", "يستخدم أقل الكلمات وقد يبدو جافّاً أو مباشراً.", listOf("مختصر", "صارم")),
        "timorous" to EnglishToArabicGloss(listOf("وجِل", "هيّاب", "جبان"), "صفة", "يشعر بالتوتر والخوف وقلّة الجرأة.", listOf("خائف", "مرتبك")),
        "transient" to EnglishToArabicGloss(listOf("عابر", "زائل", "مؤقّت"), "صفة", "يمضي سريعاً ولا يدوم طويلاً.", listOf("فانٍ", "عارض")),
        "ubiquitous" to EnglishToArabicGloss(listOf("واسع الانتشار", "في كل مكان"), "صفة", "حاضر وظاهر في جميع الأرجاء.", listOf("شائع", "منتشر")),
        "umbrage" to EnglishToArabicGloss(listOf("امتعاض", "استياء", "حَنَق"), "اسم", "شعور بالأذى أو الغيظ من تصرّف أو قول.", listOf("غضب", "زعل")),
        "unfettered" to EnglishToArabicGloss(listOf("طليق", "حرّ بلا قيود"), "صفة", "غير مقيّد بعوائق أو شروط.", listOf("منطلق", "حرّ")),
        "urbane" to EnglishToArabicGloss(listOf("مهذّب", "دمث الأخلاق", "حضري راقٍ"), "صفة", "لطيف المعشر وذكي الحضور والأدب.", listOf("لبيق", "أنيق")),
        "vacillate" to EnglishToArabicGloss(listOf("يتردّد", "يتأرجح"), "فعل", "يتقلّب بين رأيين أو خيارين دون حسم.", listOf("يحتار", "يضطرب")),
        "venerable" to EnglishToArabicGloss(listOf("جليل", "موقّر", "مُهاب"), "صفة", "يحظى باحترام كبير لِقِدمه أو حكمته.", listOf("كريم", "عظيم")),
        "verisimilitude" to EnglishToArabicGloss(listOf("شبه بالواقع", "إيهام بالصدق"), "اسم", "قدرة العمل الفني على الظهور بمظهر الحقيقة.", listOf("واقعية", "مصداقية")),
        "vernacular" to EnglishToArabicGloss(listOf("لهجة محلية", "لغة عامية"), "اسم / صفة", "اللغة المتداولة بين الناس في إقليم معيّن.", listOf("دارجة", "محلية")),
        "vignette" to EnglishToArabicGloss(listOf("لوحة قصيرة", "لمحة وصفية"), "اسم", "مشهد أو وصف أدبي موجز يلتقط شعوراً أو لحظة.", listOf("مقطع", "شذرة")),
        "voracious" to EnglishToArabicGloss(listOf("نَهِم", "شغوف بشدّة"), "صفة", "شديد الإقبال سواء على الطعام أو القراءة والمعرفة.", listOf("مولع", "شره")),
        "wane" to EnglishToArabicGloss(listOf("يتلاشى", "يخبو", "يتناقص"), "فعل / اسم", "يضعف أو يقلّ تدريجياً.", listOf("يذبل", "يتراجع")),
        "whimsical" to EnglishToArabicGloss(listOf("طريف", "حالم", "غريب محبّب"), "صفة", "ذو خيال مرح وجذاب غير مألوف.", listOf("مرح", "عجيب")),
        "wistful" to EnglishToArabicGloss(listOf("حنين شجيّ", "متشوّق بأسى"), "صفة", "يحمل شعوراً لطيفاً بالشوق أو الندم على ما مضى.", listOf("متأمّل", "حالم")),
        "xenial" to EnglishToArabicGloss(listOf("مضياف", "ودود للضيوف"), "صفة", "يتعلّق بحسن الضيافة والمودّة بين المضيف والضيف.", listOf("كريم", "مرحب")),
        "yearning" to EnglishToArabicGloss(listOf("توق", "حنين عميق", "شوق"), "اسم / صفة", "رغبة عاطفية جياشة أو اشتياق لأمر بعيد.", listOf("لهفة", "صبابة")),
        "yore" to EnglishToArabicGloss(listOf("الزمن الغابر", "الماضي البعيد"), "اسم", "الأيام الخوالي والعصور القديمة.", listOf("سالف", "قديم")),
        "zealous" to EnglishToArabicGloss(listOf("غَيور", "شديد الحماس", "مُتفانٍ"), "صفة", "مندفع بإخلاص وشغف تجاه غاية أو عمل.", listOf("متحمّس", "مخلص")),
        "zenith" to EnglishToArabicGloss(listOf("ذروة", "أوج", "سمت"), "اسم", "أعلى مرحلة من القوّة والنجاح، أو النقطة المقابلة تماماً في السماء.", listOf("قمّة", "أعلى")),
        "zephyr" to EnglishToArabicGloss(listOf("نسيم عليل", "صَبا"), "اسم", "ريح لطيفة رقيقة تهبّ برفق.", listOf("نسمة", "هواء لطيف"))
    )

    val arabicMeta: Map<String, ArabicMorphologyMeta> = mapOf(
        "كتاب" to ArabicMorphologyMeta("ك - ت - ب", "الجمع: كُتُب", listOf("مؤلَّف", "سِفر", "مُصنَّف")),
        "قراءة" to ArabicMorphologyMeta("ق - ر - أ", "المصدر من قرأ", listOf("مطالعة", "تلاوة", "تصفّح")),
        "علم" to ArabicMorphologyMeta("ع - ل - م", "الجمع: عُلوم", listOf("معرفة", "إدراك", "دراية")),
        "معرفة" to ArabicMorphologyMeta("ع - ر - ف", "الجمع: مَعارف", listOf("علم", "فهم", "بصيرة")),
        "حكمة" to ArabicMorphologyMeta("ح - ك - م", "الجمع: حِكَم", listOf("رُشد", "صواب", "فِطنة")),
        "سلام" to ArabicMorphologyMeta("س - ل - م", "مصدر سَلِمَ", listOf("أمان", "طمأنينة", "وئام")),
        "قلب" to ArabicMorphologyMeta("ق - ل - ب", "الجمع: قُلوب", listOf("فؤاد", "لُبّ", "وجدان")),
        "نور" to ArabicMorphologyMeta("ن - و - ر", "الجمع: أنْوار", listOf("ضياء", "سَنا", "إشراق")),
        "حياة" to ArabicMorphologyMeta("ح - ي - ي", "الجمع: حيَوات", listOf("عيش", "وجود", "بَقاء")),
        "وقت" to ArabicMorphologyMeta("و - ق - ت", "الجمع: أوْقات", listOf("حين", "لحظة", "أوان")),
        "زمان" to ArabicMorphologyMeta("ز - م - ن", "الجمع: أزْمِنة / أزْمان", listOf("دهر", "عصر", "حقبة")),
        "مكان" to ArabicMorphologyMeta("ك - و - ن", "الجمع: أماكِن / أمْكِنة", listOf("موضع", "موقع", "مقرّ")),
        "إنسان" to ArabicMorphologyMeta("أ - ن - س", "الجمع: أُناس / ناس", listOf("بشر", "مرء", "آدمي")),
        "روح" to ArabicMorphologyMeta("ر - و - ح", "الجمع: أرْواح", listOf("نَفْس", "جوهر", "وجدان")),
        "فكر" to ArabicMorphologyMeta("ف - ك - ر", "الجمع: أفْكار", listOf("تأمّل", "تدبّر", "رأي")),
        "عقل" to ArabicMorphologyMeta("ع - ق - ل", "الجمع: عُقول", listOf("لُبّ", "حِجى", "إدراك")),
        "كلمة" to ArabicMorphologyMeta("ك - ل - م", "الجمع: كَلِمات / كَلِم", listOf("لفظة", "عبارة", "قول")),
        "لغة" to ArabicMorphologyMeta("ل - غ - و", "الجمع: لُغات", listOf("لسان", "بيان", "نُطق")),
        "تاريخ" to ArabicMorphologyMeta("أ - ر - خ", "الجمع: تَواريخ", listOf("سجلّ", "سيرة", "أخبار")),
        "أدب" to ArabicMorphologyMeta("أ - د - ب", "الجمع: آداب", listOf("بلاغة", "تعبير", "تهذيب")),
        "شعر" to ArabicMorphologyMeta("ش - ع - ر", "الجمع: أشْعار", listOf("نظم", "قصيد", "قريض")),
        "قصة" to ArabicMorphologyMeta("ق - ص - ص", "الجمع: قِصَص", listOf("حكاية", "سرد", "رواية")),
        "رواية" to ArabicMorphologyMeta("ر - و - ي", "الجمع: رِوايات", listOf("حكاية طويلة", "سيرة سردية")),
        "حرية" to ArabicMorphologyMeta("ح - ر - ر", "الجمع: حُرّيات", listOf("انعتاق", "استقلال", "اختيار")),
        "عدالة" to ArabicMorphologyMeta("ع - د - ل", "مصدر عَدَلَ", listOf("إنصاف", "قِسط", "حقّ")),
        "حق" to ArabicMorphologyMeta("ح - ق - ق", "الجمع: حُقوق", listOf("صواب", "صدق", "ثابت")),
        "أمل" to ArabicMorphologyMeta("أ - م - ل", "الجمع: آمال", listOf("رجاء", "تطلّع", "تفاؤل")),
        "حلم" to ArabicMorphologyMeta("ح - ل - م", "الجمع: أحْلام", listOf("رؤيا", "طموح", "أمنية")),
        "سفر" to ArabicMorphologyMeta("س - ف - ر", "الجمع: أسْفار", listOf("ترحال", "رحلة", "ارتحال")),
        "وطن" to ArabicMorphologyMeta("و - ط - ن", "الجمع: أوْطان", listOf("بلد", "ديار", "موطن")),
        "بيت" to ArabicMorphologyMeta("ب - ي - ت", "الجمع: بُيوت / أبْيات", listOf("مسكن", "دار", "منزل")),
        "شمس" to ArabicMorphologyMeta("ش - م - س", "الجمع: شُموس", listOf("ذُكاء", "غزالة", "نجم النهار")),
        "قمر" to ArabicMorphologyMeta("ق - م - ر", "الجمع: أقْمار", listOf("بدر", "هلال", "نجم الليل")),
        "بحر" to ArabicMorphologyMeta("ب - ح - ر", "الجمع: بِحار / أبحُر", listOf("يَمّ", "خِضَمّ", "محيط")),
        "سماء" to ArabicMorphologyMeta("س - م - و", "الجمع: سَماوات", listOf("فضاء", "فَلَك", "أفق")),
        "ماء" to ArabicMorphologyMeta("م - و - ه", "الجمع: مياه / أمْواه", listOf("غيث", "معين", "زلال")),
        "جمال" to ArabicMorphologyMeta("ج - م - ل", "مصدر جَمُلَ", listOf("حُسن", "بهاء", "روعة")),
        "صبر" to ArabicMorphologyMeta("ص - ب - ر", "مصدر صَبَرَ", listOf("تجلّد", "احتمال", "ثبات")),
        "شكر" to ArabicMorphologyMeta("ش - ك - ر", "مصدر شَكَرَ", listOf("ثناء", "حمد", "امتنان")),
        "حب" to ArabicMorphologyMeta("ح - ب - ب", "مصدر حَبَّ", listOf("مودّة", "عِشق", "وِداد")),
        "صديق" to ArabicMorphologyMeta("ص - د - ق", "الجمع: أصْدِقاء", listOf("رفيق", "خليل", "صاحب")),
        "عالم" to ArabicMorphologyMeta("ع - ل - م", "الجمع: عَوالِم / عُلَماء", listOf("كون", "دنيا", "فقيه")),
        "مكتبة" to ArabicMorphologyMeta("ك - ت - ب", "الجمع: مَكْتَبات", listOf("دار كتب", "خزانة")),
        "صفحة" to ArabicMorphologyMeta("ص - ف - ح", "الجمع: صَفَحات", listOf("ورقة", "صحيفة")),
        "قلم" to ArabicMorphologyMeta("ق - ل - م", "الجمع: أقْلام", listOf("يَراع", "مرسم")),
        "معنى" to ArabicMorphologyMeta("ع - ن - ي", "الجمع: مَعانٍ", listOf("دلالة", "مقصود", "مغزى"))
    )

    fun buildEnglishToArabicEntry(source: DictionaryEntry): DictionaryEntry? {
        val gloss = englishToArabic[source.word.lowercase()] ?: return null
        return source.copy(
            partOfSpeech = gloss.partOfSpeechAr,
            definitions = listOf(gloss.definitionAr),
            synonyms = gloss.synonymsAr,
            arabicTranslations = gloss.translations,
            sourceLabel = "English → العربية",
            language = SupportedLanguage.ENGLISH,
            lookupMode = DictionaryLookupMode.EN_TO_AR
        )
    }

    fun enrichArabicEntry(
        source: DictionaryEntry,
        mode: DictionaryLookupMode
    ): DictionaryEntry {
        val norm = LanguageDetector.stripArabicDiacriticsAndNormalize(source.word)
        val meta = arabicMeta[source.word] ?: arabicMeta[norm]
        val rootFormatted = if (meta != null) {
            listOfNotNull(
                "الجذر: ${meta.root}",
                meta.pluralOrForm.takeIf { it.isNotBlank() }
            ).joinToString(" • ")
        } else {
            source.rootOrMorphology
        }
        return source.copy(
            rootOrMorphology = rootFormatted,
            synonyms = (source.synonyms + meta?.synonyms.orEmpty()).distinct(),
            englishTranslations = if (mode == DictionaryLookupMode.AR_TO_AR) emptyList() else source.englishTranslations,
            sourceLabel = when (mode) {
                DictionaryLookupMode.AR_TO_AR -> "معجم عربي - عربي"
                DictionaryLookupMode.AR_TO_EN -> "العربية → English"
                else -> source.sourceLabel
            },
            lookupMode = mode
        )
    }

    fun browseEnglishToArabicOffline(
        letterKey: String?,
        query: String
    ): List<DictionaryEntry> {
        val base = LinkedHashMap<String, DictionaryEntry>()
        DictionaryEngine.offlineLexicon.forEach { enEntry ->
            val mapped = buildEnglishToArabicEntry(enEntry)
            if (mapped != null) {
                base[mapped.word.lowercase()] = mapped
            }
        }
        // Also include reverse English→Arabic entries from MultilingualDictionaryCatalog.arabicEntries
        MultilingualDictionaryCatalog.arabicEntries.forEach { arEntry ->
            val meta = arabicMeta[arEntry.word]
            arEntry.englishTranslations.forEach { engWord ->
                val k = engWord.lowercase()
                if (!base.containsKey(k)) {
                    base[k] = DictionaryEntry(
                        word = engWord,
                        partOfSpeech = arEntry.partOfSpeech,
                        definitions = arEntry.definitions,
                        example = arEntry.example,
                        synonyms = meta?.synonyms.orEmpty(),
                        sourceLabel = "English → العربية",
                        language = SupportedLanguage.ENGLISH,
                        arabicTranslations = listOf(arEntry.word),
                        rootOrMorphology = meta?.let {
                            listOfNotNull("الجذر: ${it.root}", it.pluralOrForm.takeIf { f -> f.isNotBlank() }).joinToString(" • ")
                        }.orEmpty(),
                        lookupMode = DictionaryLookupMode.EN_TO_AR
                    )
                }
            }
        }

        val cleanKey = letterKey?.trim().orEmpty()
        val keyFiltered = if (cleanKey.isEmpty()) {
            base.values.toList()
        } else {
            base.values.filter { it.word.startsWith(cleanKey, ignoreCase = true) }
        }

        val rawQuery = LanguageDetector.normalizeUnicode(query).trim()
        if (rawQuery.isBlank()) return keyFiltered.sortedBy { it.word.lowercase() }
        val qLower = rawQuery.lowercase()
        val qNormAr = LanguageDetector.stripArabicDiacriticsAndNormalize(rawQuery)
        val stems = DictionaryEngine.stemCandidates(rawQuery, SupportedLanguage.ENGLISH)

        return keyFiltered.filter { entry ->
            entry.word.lowercase().contains(qLower) ||
                stems.any { s -> entry.word.lowercase() == s || entry.word.lowercase().startsWith(s) } ||
                entry.arabicTranslations.any {
                    it.contains(rawQuery) || LanguageDetector.stripArabicDiacriticsAndNormalize(it).contains(qNormAr)
                } ||
                entry.definitions.any {
                    it.contains(rawQuery) || LanguageDetector.stripArabicDiacriticsAndNormalize(it).contains(qNormAr)
                }
        }.sortedWith(
            compareByDescending<DictionaryEntry> { it.word.equals(rawQuery, ignoreCase = true) || it.word.lowercase() in stems }
                .thenByDescending { it.word.startsWith(rawQuery, ignoreCase = true) }
                .thenBy { it.word.lowercase() }
        )
    }
}
