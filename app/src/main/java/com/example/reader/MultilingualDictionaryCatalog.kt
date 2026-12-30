package com.example.reader

object MultilingualDictionaryCatalog {

    private fun entry(
        language: SupportedLanguage,
        word: String,
        phonetic: String,
        partOfSpeech: String,
        englishTranslations: List<String>,
        nativeDefinitions: List<String>,
        example: String? = null
    ) = DictionaryEntry(
        word = word,
        phonetic = phonetic,
        partOfSpeech = partOfSpeech,
        definitions = nativeDefinitions,
        example = example,
        sourceLabel = "${language.displayName} ↔ English",
        language = language,
        englishTranslations = englishTranslations
    )

    val arabicEntries: List<DictionaryEntry> = listOf(
        entry(SupportedLanguage.ARABIC, "كتاب", "kitāb /ki.taːb/", "اسم (noun)", listOf("book", "volume", "letter", "scripture"), listOf("مجموع صفحات مكتوبة ومجلّدة للقراءة أو الدراسة."), "قرأتُ كتاباً قيّماً في مكتبة المدينة."),
        entry(SupportedLanguage.ARABIC, "قراءة", "qirāʾa /qi.raː.ʔa/", "اسم / مصدر (noun)", listOf("reading", "recitation", "perusal"), listOf("تتبّع المكتوب وفهم معانيه بالنظر أو النطق."), "القراءةُ الهادئةُ تفتح آفاق المعرفة."),
        entry(SupportedLanguage.ARABIC, "علم", "ʿilm /ʕilm/", "اسم (noun)", listOf("knowledge", "science", "learning"), listOf("إدراك الشيء بحقيقته والمعرفة المنظّمة القائمة على البرهان."), "طلبُ العلمِ نورٌ للعقل والبصيرة."),
        entry(SupportedLanguage.ARABIC, "معرفة", "maʿrifa /maʕ.ri.fa/", "اسم (noun)", listOf("knowledge", "acquaintance", "awareness"), listOf("الإدراك والفهم المكتسب بالتجربة أو الدراسة."), "تتراكم المعرفة عبر التأمّل والحوار."),
        entry(SupportedLanguage.ARABIC, "حكمة", "ḥikma /ħik.ma/", "اسم (noun)", listOf("wisdom", "maxim", "sagacity"), listOf("إصابة الحق بالعلم والعقل، ووضع الأمور في مواضعها."), "في الصبر والهدوء حكمةٌ بالغة."),
        entry(SupportedLanguage.ARABIC, "سلام", "salām /sa.laːm/", "اسم (noun)", listOf("peace", "safety", "greeting"), listOf("الأمان والطمأنينة وغياب النزاع، وتحية التلاقي."), "عمَّ السلامُ أرجاءَ المكان."),
        entry(SupportedLanguage.ARABIC, "قلب", "qalb /qalb/", "اسم (noun)", listOf("heart", "core", "center", "mind"), listOf("العضو النابض في الصدر، ومركز الشعور والوجدان."), "يمتلئ القلبُ بالسكينة عند القراءة."),
        entry(SupportedLanguage.ARABIC, "نور", "nūr /nuːr/", "اسم (noun)", listOf("light", "illumination", "radiance"), listOf("الضياء الذي يبدّد الظلمة ويكشف الأشياء."), "الكلمة الصادقةُ نورٌ في طريق الحائر."),
        entry(SupportedLanguage.ARABIC, "حياة", "ḥayāh /ħa.jaːh/", "اسم (noun)", listOf("life", "existence", "vitality"), listOf("الوجود والنماء وما يمتد بين الميلاد والممات."), "الكتبُ تمنح القارئَ حياةً إضافية."),
        entry(SupportedLanguage.ARABIC, "وقت", "waqt /waqt/", "اسم (noun)", listOf("time", "period", "moment"), listOf("مقدار من الزمان محدّد لأمرٍ أو حدث."), "أحسنُ الأوقات ما قُضي في التأمّل."),
        entry(SupportedLanguage.ARABIC, "زمان", "zamān /za.maːn/", "اسم (noun)", listOf("time", "era", "epoch", "season"), listOf("الدهرُ والمدة الطويلة المتّصلة من الزمن."), "لكلِّ زمانٍ حكاياتُه وشواهدُه."),
        entry(SupportedLanguage.ARABIC, "مكان", "makān /ma.kaːn/", "اسم (noun)", listOf("place", "location", "space"), listOf("الموضع أو الحيّز الذي يشغله الشيء أو يقيم فيه."), "هذا المكانُ هادئٌ ومناسب للمطالعة."),
        entry(SupportedLanguage.ARABIC, "إنسان", "insān /ʔin.saːn/", "اسم (noun)", listOf("human being", "person", "mankind"), listOf("الكائن البشريّ العاقل والناطق."), "يسعى الإنسانُ دائماً إلى فهم ذاته."),
        entry(SupportedLanguage.ARABIC, "روح", "rūḥ /ruːħ/", "اسم (noun)", listOf("soul", "spirit", "essence"), listOf("الجوهر المعنويّ والنفَس الباعث للحياة والشعور."), "في القصيدة روحٌ إنسانيةٌ دافئة."),
        entry(SupportedLanguage.ARABIC, "فكر", "fikr /fikr/", "اسم (noun)", listOf("thought", "thinking", "intellect", "idea"), listOf("إعمالُ العقل في الأمور للوصول إلى معنى أو رأي."), "الفكرُ الحرّ أساس الإبداع."),
        entry(SupportedLanguage.ARABIC, "عقل", "ʿaql /ʕaql/", "اسم (noun)", listOf("mind", "intellect", "reason"), listOf("القوة الإدراكية المميّزة بين الصواب والخطأ."), "يحكم العقلُ بالتروّي والبرهان."),
        entry(SupportedLanguage.ARABIC, "كلمة", "kalima /ka.li.ma/", "اسم (noun)", listOf("word", "speech", "remark"), listOf("اللفظ الدالّ على معنى مفرد أو عبارة موجزة."), "قد تغيّر كلمةٌ واحدة مجرى الحوار."),
        entry(SupportedLanguage.ARABIC, "لغة", "luġa /lu.ɣa/", "اسم (noun)", listOf("language", "tongue", "diction"), listOf("نظامٌ من الرموز والألفاظ للتعبير والتواصل."), "تتجلّى جماليّات اللغة في الشعر والنثر."),
        entry(SupportedLanguage.ARABIC, "تاريخ", "tārīḫ /taː.riːx/", "اسم (noun)", listOf("history", "date", "chronicle"), listOf("سجلّ الأحداث الماضية وتطوّر المجتمعات عبر الزمن."), "يحفظ التاريخُ ذاكرة الأمم."),
        entry(SupportedLanguage.ARABIC, "أدب", "adab /ʔa.dab/", "اسم (noun)", listOf("literature", "courtesy", "refinement"), listOf("فنّ التعبير الجميل بالقول والكتابة، وحُسن الخُلق."), "الأدبُ مرآةٌ صادقةٌ لوجدان الشعوب."),
        entry(SupportedLanguage.ARABIC, "شعر", "šiʿr /ʃiʕr/", "اسم (noun)", listOf("poetry", "verse", "poesy"), listOf("الكلام الموزون المقفّى المعبّر عن العاطفة والخيال."), "الشعرُ ديوانُ العرب وخلاصةُ شعورهم."),
        entry(SupportedLanguage.ARABIC, "قصة", "qiṣṣa /qisˤ.sˤa/", "اسم (noun)", listOf("story", "tale", "narrative"), listOf("سردٌ لأحداث واقعية أو متخيّلة ذات مغزى."), "قرأنا قصةً قصيرةً مؤثّرة."),
        entry(SupportedLanguage.ARABIC, "رواية", "riwāya /ri.waː.ja/", "اسم (noun)", listOf("novel", "narration", "account"), listOf("عملٌ أدبيٌّ سرديٌّ طويل متعدد الشخصيات والأحداث."), "أنهى الكاتبُ روايته الجديدة في الخريف."),
        entry(SupportedLanguage.ARABIC, "حرية", "ḥurriyya /ħur.rij.ja/", "اسم (noun)", listOf("freedom", "liberty", "independence"), listOf("القدرة على الاختيار والتعبير دون قسر أو قيد جائر."), "الحريةُ قيمةٌ أصيلة في الفكر الإنساني."),
        entry(SupportedLanguage.ARABIC, "عدالة", "ʿadāla /ʕa.daː.la/", "اسم (noun)", listOf("justice", "fairness", "equity"), listOf("إعطاءُ كلّ ذي حقٍّ حقَّه والإنصاف في الحكم."), "تقوم المجتمعاتُ المستقرّة على العدالة."),
        entry(SupportedLanguage.ARABIC, "حق", "ḥaqq /ħaqq/", "اسم (noun)", listOf("truth", "right", "justice"), listOf("الأمر الثابت المطابق للواقع، وما يستحقّه المرء."), "قولُ الحقِّ شجاعةٌ ومسؤولية."),
        entry(SupportedLanguage.ARABIC, "أمل", "amal /ʔa.mal/", "اسم (noun)", listOf("hope", "expectation", "aspiration"), listOf("تطلّعُ النفس إلى خيرٍ منتظَر رغم الصعاب."), "يبعث الأملُ قوّةً متجدّدة في النفوس."),
        entry(SupportedLanguage.ARABIC, "حلم", "ḥulm /ħulm/", "اسم (noun)", listOf("dream", "vision", "aspiration"), listOf("ما يراه النائم، أو الطموح الكبير الذي يسعى إليه المرء."), "بدأ الإنجازُ بفكرة وحلم."),
        entry(SupportedLanguage.ARABIC, "سفر", "safar /sa.far/", "اسم (noun)", listOf("travel", "journey", "voyage"), listOf("الانتقال من بلدٍ إلى آخر للعلم أو العمل أو الاستكشاف."), "في السفرِ تجاربُ ومعارفُ جديدة."),
        entry(SupportedLanguage.ARABIC, "وطن", "waṭan /wa.tˤan/", "اسم (noun)", listOf("homeland", "native country", "home"), listOf("البلد الذي ينشأ فيه الإنسان ويحمل له الانتماء."), "يبقى الوطنُ حاضراً في الذاكرة."),
        entry(SupportedLanguage.ARABIC, "بيت", "bayt /bajt/", "اسم (noun)", listOf("house", "home", "poetic verse"), listOf("المسكن والمأوى، أو وحدةُ البناء في القصيدة العمودية."), "حفظتُ بيتاً جميلاً من الشعر."),
        entry(SupportedLanguage.ARABIC, "شمس", "šams /ʃams/", "اسم (noun)", listOf("sun", "sunlight"), listOf("النجمُ المضيء مركزُ مجموعتنا ومصدر الدفء والنهار."), "أشرقت الشمسُ على صفحات الكتاب."),
        entry(SupportedLanguage.ARABIC, "قمر", "qamar /qa.mar/", "اسم (noun)", listOf("moon", "satellite"), listOf("الجرم السماويّ المنير ليلاً بانعكاس ضوء الشمس."), "انعكس ضوءُ القمر على سطح البحر."),
        entry(SupportedLanguage.ARABIC, "بحر", "baḥr /baħr/", "اسم (noun)", listOf("sea", "ocean", "poetic meter"), listOf("المسطّح المائيّ الواسع، أو الوزن العروضيّ في الشعر."), "تنساب الأمواجُ على شاطئ البحر."),
        entry(SupportedLanguage.ARABIC, "سماء", "samāʾ /sa.maːʔ/", "اسم (noun)", listOf("sky", "heaven", "firmament"), listOf("الفضاءُ المرتفع فوق الأرض وما يعلوها."), "السماءُ صافيةٌ في ليلةٍ هادئة."),
        entry(SupportedLanguage.ARABIC, "ماء", "māʾ /maːʔ/", "اسم (noun)", listOf("water", "liquid"), listOf("السائلُ الشفافُ أساسُ الحياة والريّ."), "الماءُ العذبُ سرُّ الحياة."),
        entry(SupportedLanguage.ARABIC, "جمال", "jamāl /dʒa.maːl/", "اسم (noun)", listOf("beauty", "elegance", "grace"), listOf("الحُسن والتناسق الذي يسرّ النفس والبصر."), "في بساطة الأسلوب جمالٌ أخّاذ."),
        entry(SupportedLanguage.ARABIC, "صبر", "ṣabr /sˤabr/", "اسم (noun)", listOf("patience", "endurance", "perseverance"), listOf("تجلّد النفس وثباتها عند الشدائد أو الانتظار."), "بالصبرِ والمثابرة تُنال المقاصد."),
        entry(SupportedLanguage.ARABIC, "شكر", "šukr /ʃukr/", "اسم (noun)", listOf("gratitude", "thanks", "appreciation"), listOf("الاعتراف بالفضل والثناء على الإحسان."), "الشكرُ يزيد النعمَ بركةً وصفاءً."),
        entry(SupportedLanguage.ARABIC, "حب", "ḥubb /ħubb/", "اسم (noun)", listOf("love", "affection", "fondness"), listOf("المودّة الصادقة والميل القلبيّ النبيل."), "الحبُّ يجمع القلوب على الخير."),
        entry(SupportedLanguage.ARABIC, "صديق", "ṣadīq /sˤa.diːq/", "اسم (noun)", listOf("friend", "companion"), listOf("الرفيقُ المخلصُ الموثوق في السرّ والعلن."), "الكتابُ الوفيّ خيرُ صديق."),
        entry(SupportedLanguage.ARABIC, "عالم", "ʿālam / ʿālim", "اسم (noun)", listOf("world", "universe", "scholar", "scientist"), listOf("الكونُ وما فيه (عَالَم)، أو المتبحّر في العلم (عَالِم)."), "اكتشف العالمُ مخطوطةً نادرة."),
        entry(SupportedLanguage.ARABIC, "مكتبة", "maktaba /mak.ta.ba/", "اسم (noun)", listOf("library", "bookstore", "study"), listOf("المكانُ المخصّص لحفظ الكتب والمراجع والمطالعة."), "أمضيتُ المساءَ في المكتبة العامة."),
        entry(SupportedLanguage.ARABIC, "صفحة", "ṣafḥa /sˤaf.ħa/", "اسم (noun)", listOf("page", "leaf", "surface"), listOf("أحدُ وجهَي الورقة في الكتاب أو الدفتر."), "علّقتُ ملاحظةً على هامش الصفحة."),
        entry(SupportedLanguage.ARABIC, "قلم", "qalam /qa.lam/", "اسم (noun)", listOf("pen", "stylus", "writing"), listOf("أداةُ الكتابة والتدوين بالحبر أو الرصاص."), "حفظ القلمُ خواطرَ القارئ."),
        entry(SupportedLanguage.ARABIC, "معنى", "maʿnā /maʕ.naː/", "اسم (noun)", listOf("meaning", "sense", "significance"), listOf("المقصودُ الذهنيُّ الذي يدلُّ عليه اللفظُ أو الرمز."), "تأمّلْتُ في معنى هذه العبارة.")
    )

    val spanishEntries: List<DictionaryEntry> = listOf(
        entry(SupportedLanguage.SPANISH, "libro", "/ˈli.βɾo/", "sustantivo", listOf("book", "volume"), listOf("Obra escrita o impresa, formada por un conjunto de hojas encuadernadas."), "Abrió el libro en la primera página."),
        entry(SupportedLanguage.SPANISH, "lectura", "/lekˈtu.ɾa/", "sustantivo", listOf("reading", "interpretation"), listOf("Acción de leer y comprender un texto escrito."), "La lectura nocturna calma la mente."),
        entry(SupportedLanguage.SPANISH, "tiempo", "/ˈtjem.po/", "sustantivo", listOf("time", "weather", "era"), listOf("Duración de las cosas sujetas a cambio; época o clima."), "El tiempo pasa deprisa entre capítulos."),
        entry(SupportedLanguage.SPANISH, "vida", "/ˈbi.ða/", "sustantivo", listOf("life", "existence"), listOf("Existencia de los seres vivos o trayectoria de una persona."), "Cada biografía guarda una vida entera."),
        entry(SupportedLanguage.SPANISH, "corazón", "/ko.ɾaˈθon/", "sustantivo", listOf("heart", "core", "affection"), listOf("Órgano central de la circulación y símbolo del sentimiento."), "Escribió la carta con el corazón."),
        entry(SupportedLanguage.SPANISH, "luz", "/luθ/", "sustantivo", listOf("light", "clarity", "daylight"), listOf("Claridad que ilumina los objetos y permite verlos."), "La luz del alba entró por la ventana."),
        entry(SupportedLanguage.SPANISH, "historia", "/isˈto.ɾja/", "sustantivo", listOf("history", "story", "tale"), listOf("Narración de sucesos pasados o relato literario."), "Esta historia transcurre junto al mar."),
        entry(SupportedLanguage.SPANISH, "palabra", "/paˈla.βɾa/", "sustantivo", listOf("word", "speech", "promise"), listOf("Unidad lingüística dotada de significado."), "Buscó la palabra exacta en el diccionario."),
        entry(SupportedLanguage.SPANISH, "mundo", "/ˈmun.do/", "sustantivo", listOf("world", "earth", "realm"), listOf("Conjunto de todo lo existente y del género humano."), "Los viajes amplían nuestra visión del mundo."),
        entry(SupportedLanguage.SPANISH, "alma", "/ˈal.ma/", "sustantivo", listOf("soul", "spirit", "essence"), listOf("Principio inmaterial del ser y centro de las emociones."), "La música conmueve el alma."),
        entry(SupportedLanguage.SPANISH, "esperanza", "/es.peˈɾan.θa/", "sustantivo", listOf("hope", "expectation"), listOf("Estado de ánimo en que se confía alcanzar lo deseado."), "Mantuvieron la esperanza hasta el amanecer."),
        entry(SupportedLanguage.SPANISH, "sueño", "/ˈswe.ɲo/", "sustantivo", listOf("dream", "sleep"), listOf("Acto de dormir o anhelo profundo e imaginado."), "Persiguió su sueño con paciencia."),
        entry(SupportedLanguage.SPANISH, "silencio", "/siˈlen.θjo/", "sustantivo", listOf("silence", "stillness"), listOf("Ausencia de ruido o abstención de hablar."), "En el silencio de la biblioteca se oye pasar las hojas."),
        entry(SupportedLanguage.SPANISH, "verdad", "/beɾˈðað/", "sustantivo", listOf("truth", "fact", "reality"), listOf("Conformidad de lo que se dice con la realidad."), "La verdad emergió al final del relato."),
        entry(SupportedLanguage.SPANISH, "libertad", "/li.βeɾˈtað/", "sustantivo", listOf("freedom", "liberty"), listOf("Facultad natural de obrar y pensar sin opresión."), "Defendieron la libertad de pensamiento."),
        entry(SupportedLanguage.SPANISH, "recuerdo", "/reˈkweɾ.ðo/", "sustantivo", listOf("memory", "souvenir", "keepsake"), listOf("Imagen o hecho pasado que se conserva en la memoria."), "Un viejo boleto avivó el recuerdo."),
        entry(SupportedLanguage.SPANISH, "noche", "/ˈno.tʃe/", "sustantivo", listOf("night", "evening"), listOf("Tiempo que transcurre desde que se pone el sol hasta el alba."), "Leyó bajo la lámpara toda la noche."),
        entry(SupportedLanguage.SPANISH, "amor", "/aˈmoɾ/", "sustantivo", listOf("love", "affection"), listOf("Sentimiento profundo de afecto y entrega."), "El amor por los libros los unió.")
    )

    val frenchEntries: List<DictionaryEntry> = listOf(
        entry(SupportedLanguage.FRENCH, "livre", "/livʁ/", "nom masculin", listOf("book", "volume"), listOf("Assemblage de feuilles imprimées et reliées formant un volume."), "Ce livre contient des annotations anciennes."),
        entry(SupportedLanguage.FRENCH, "lecture", "/lɛk.tyʁ/", "nom féminin", listOf("reading", "perusal"), listOf("Action de lire et de déchiffrer un texte."), "La lecture du soir apporte la sérénité."),
        entry(SupportedLanguage.FRENCH, "temps", "/tɑ̃/", "nom masculin", listOf("time", "weather", "tense"), listOf("Milieu indéfini où se déroulent les événements; état atmosphérique."), "Le temps suspend son vol dans le roman."),
        entry(SupportedLanguage.FRENCH, "vie", "/vi/", "nom féminin", listOf("life", "existence"), listOf("Fait de vivre, durée de l'existence d'un être."), "Une vie consacrée aux lettres."),
        entry(SupportedLanguage.FRENCH, "cœur", "/kœʁ/", "nom masculin", listOf("heart", "core", "courage"), listOf("Organe vital et siège figuré des sentiments."), "Elle apprit ce poème par cœur."),
        entry(SupportedLanguage.FRENCH, "lumière", "/ly.mjɛʁ/", "nom féminin", listOf("light", "illumination", "enlightenment"), listOf("Rayonnement visible qui éclaire et révèle les formes."), "Une douce lumière baignait l'atelier."),
        entry(SupportedLanguage.FRENCH, "histoire", "/is.twaʁ/", "nom féminin", listOf("history", "story", "tale"), listOf("Connaissance du passé ou récit d'événements imaginaires ou réels."), "Raconte-moi cette histoire depuis le début."),
        entry(SupportedLanguage.FRENCH, "mot", "/mo/", "nom masculin", listOf("word", "note", "expression"), listOf("Élément de la langue exprimant une idée."), "Chaque mot est choisi avec soin."),
        entry(SupportedLanguage.FRENCH, "monde", "/mɔ̃d/", "nom masculin", listOf("world", "people", "society"), listOf("Ensemble de la terre et de l'univers; société humaine."), "Les cartes dessinent le monde entier."),
        entry(SupportedLanguage.FRENCH, "âme", "/ɑm/", "nom féminin", listOf("soul", "spirit"), listOf("Principe spirituel et sensible de l'être humain."), "La poésie parle directement à l'âme."),
        entry(SupportedLanguage.FRENCH, "espoir", "/ɛs.pwaʁ/", "nom masculin", listOf("hope", "expectation"), listOf("Sentiment de confiance en un avenir favorable."), "Une lueur d'espoir brillait à l'horizon."),
        entry(SupportedLanguage.FRENCH, "rêve", "/ʁɛv/", "nom masculin", listOf("dream", "reverie"), listOf("Suite d'images pendant le sommeil ou idéal poursuivi."), "Son rêve était d'ouvrir une librairie."),
        entry(SupportedLanguage.FRENCH, "silence", "/si.lɑ̃s/", "nom masculin", listOf("silence", "quiet"), listOf("Absence complète de bruit ou de parole."), "Le silence régnait dans la salle d'étude."),
        entry(SupportedLanguage.FRENCH, "vérité", "/ve.ʁi.te/", "nom féminin", listOf("truth", "reality"), listOf("Conformité d'une idée ou d'un propos avec le réel."), "La vérité éclate souvent entre les lignes."),
        entry(SupportedLanguage.FRENCH, "liberté", "/li.bɛʁ.te/", "nom féminin", listOf("freedom", "liberty"), listOf("Pouvoir d'agir et de penser selon sa propre volonté."), "La liberté d'esprit guide le lecteur."),
        entry(SupportedLanguage.FRENCH, "souvenir", "/suv.niʁ/", "nom masculin", listOf("memory", "recollection", "keepsake"), listOf("Impression qui reste d'un fait ou d'un moment passé."), "Ce parfum réveille un vieux souvenir."),
        entry(SupportedLanguage.FRENCH, "nuit", "/nɥi/", "nom féminin", listOf("night", "darkness"), listOf("Intervalle entre le coucher et le lever du soleil."), "La nuit étoilée invitait à la rêverie."),
        entry(SupportedLanguage.FRENCH, "amour", "/a.muʁ/", "nom masculin", listOf("love", "passion"), listOf("Attachement profond et désintéressé envers quelqu'un ou quelque chose."), "L'amour de l'art traverse les siècles.")
    )

    val germanEntries: List<DictionaryEntry> = listOf(
        entry(SupportedLanguage.GERMAN, "Buch", "/buːx/", "Substantiv (n.)", listOf("book", "volume"), listOf("Größere, meist gebundene Sammlung bedruckter Papierblätter."), "Auf dem Tisch lag ein aufgeschlagenes Buch."),
        entry(SupportedLanguage.GERMAN, "Zeit", "/t͡saɪ̯t/", "Substantiv (f.)", listOf("time", "period", "era"), listOf("Stetiges Nacheinander von Gegenwart, Vergangenheit und Zukunft."), "Für gute Literatur braucht man Zeit."),
        entry(SupportedLanguage.GERMAN, "Leben", "/ˈleːbn̩/", "Substantiv (n.)", listOf("life", "existence", "living"), listOf("Dasein eines Organismus oder Lebensweg eines Menschen."), "Das Buch erzählt ein ganzes Leben."),
        entry(SupportedLanguage.GERMAN, "Herz", "/hɛʁt͡s/", "Substantiv (n.)", listOf("heart", "core"), listOf("Zentrales Organ des Kreislaufs und Sinnbild des Gefühls."), "Er folgte der Stimme seines Herzens."),
        entry(SupportedLanguage.GERMAN, "Licht", "/lɪçt/", "Substantiv (n.)", listOf("light", "brightness"), listOf("Sichtbare Strahlung, die Dunkelheit erhellt."), "Warmes Licht fiel auf die Seiten."),
        entry(SupportedLanguage.GERMAN, "Welt", "/vɛlt/", "Substantiv (f.)", listOf("world", "earth", "cosmos"), listOf("Die gesamte Erde, Menschheit oder ein geistiger Lebensbereich."), "Jeder Roman erschafft eine eigene Welt."),
        entry(SupportedLanguage.GERMAN, "Wort", "/vɔʁt/", "Substantiv (n.)", listOf("word", "term", "promise"), listOf("Kleinste selbstständige sprachliche Sinneinheit."), "Ein treffendes Wort genügt oft."),
        entry(SupportedLanguage.GERMAN, "Seele", "/ˈzeːlə/", "Substantiv (f.)", listOf("soul", "spirit", "psyche"), listOf("Gesamtheit des Fühlens, Denkens und inneren Wesens."), "Musik berührt die menschliche Seele."),
        entry(SupportedLanguage.GERMAN, "Hoffnung", "/ˈhɔfnʊŋ/", "Substantiv (f.)", listOf("hope", "expectation"), listOf("Zuversichtliche Erwartung auf etwas Gutes in der Zukunft."), "Trotz des Sturms blieb die Hoffnung."),
        entry(SupportedLanguage.GERMAN, "Traum", "/tʁaʊ̯m/", "Substantiv (m.)", listOf("dream", "vision"), listOf("Vorstellungen im Schlaf oder sehnlicher Wunsch."), "Ein lang gehegter Traum wurde wahr."),
        entry(SupportedLanguage.GERMAN, "Stille", "/ˈʃtɪlə/", "Substantiv (f.)", listOf("silence", "calm", "quietness"), listOf("Völlige Ruhe und Abwesenheit von Lärm."), "In der morgendlichen Stille liest es sich klar."),
        entry(SupportedLanguage.GERMAN, "Wahrheit", "/ˈvaːɐ̯haɪ̯t/", "Substantiv (f.)", listOf("truth", "reality"), listOf("Übereinstimmung einer Aussage mit den Tatsachen."), "Die Wahrheit liegt oft im Detail."),
        entry(SupportedLanguage.GERMAN, "Freiheit", "/ˈfʁaɪ̯haɪ̯t/", "Substantiv (f.)", listOf("freedom", "liberty"), listOf("Zustand, ohne Zwang entscheiden und handeln zu können."), "Gedankenfreiheit bildet das Fundament."),
        entry(SupportedLanguage.GERMAN, "Gedanke", "/ɡəˈdaŋkə/", "Substantiv (m.)", listOf("thought", "idea", "reflection"), listOf("Durch Nachdenken entstandene Vorstellung."), "Diesen Gedanken notierte sie am Rand."),
        entry(SupportedLanguage.GERMAN, "Erinnerung", "/ɛɐ̯ˈʔɪnəʁʊŋ/", "Substantiv (f.)", listOf("memory", "recollection"), listOf("Wiederaufleben früherer Eindrücke im Bewusstsein."), "Eine zarte Erinnerung an den Sommer."),
        entry(SupportedLanguage.GERMAN, "Nacht", "/naxt/", "Substantiv (f.)", listOf("night"), listOf("Zeit zwischen Sonnenuntergang und Sonnenaufgang."), "Die ruhige Nacht gehörte den Büchern."),
        entry(SupportedLanguage.GERMAN, "Sprache", "/ˈʃpʁaːxə/", "Substantiv (f.)", listOf("language", "speech", "tongue"), listOf("System von Lauten und Zeichen zur Verständigung."), "Klare Sprache verleiht Gedanken Kraft."),
        entry(SupportedLanguage.GERMAN, "Liebe", "/ˈliːbə/", "Substantiv (f.)", listOf("love", "affection"), listOf("Tiefe innere Zuneigung und Verbundenheit."), "Die Liebe zur Weisheit verbindet sie.")
    )

    val italianEntries: List<DictionaryEntry> = listOf(
        entry(SupportedLanguage.ITALIAN, "libro", "/ˈli.bro/", "sostantivo", listOf("book", "volume"), listOf("Volume formato da fogli stampati o manoscritti rilegati insieme."), "Un libro antico riposa sullo scaffale."),
        entry(SupportedLanguage.ITALIAN, "tempo", "/ˈtɛm.po/", "sostantivo", listOf("time", "weather", "era"), listOf("Successione degli istanti e delle epoche; condizioni atmosferiche."), "Il tempo scorre silenzioso tra le righe."),
        entry(SupportedLanguage.ITALIAN, "vita", "/ˈvi.ta/", "sostantivo", listOf("life", "existence"), listOf("Condizione propria degli esseri viventi; biografia."), "La lettura arricchisce la vita."),
        entry(SupportedLanguage.ITALIAN, "cuore", "/ˈkwɔ.re/", "sostantivo", listOf("heart", "core"), listOf("Organo vitale e centro simbolico dei sentimenti."), "Parlò dal profondo del cuore."),
        entry(SupportedLanguage.ITALIAN, "luce", "/ˈlu.tʃe/", "sostantivo", listOf("light", "brightness"), listOf("Radiazione visibile che rischiara e rivela."), "La luce del tramonto scaldava la stanza."),
        entry(SupportedLanguage.ITALIAN, "storia", "/ˈstɔ.rja/", "sostantivo", listOf("history", "story", "narrative"), listOf("Studio degli eventi passati o racconto letterario."), "Ogni città custodisce la propria storia."),
        entry(SupportedLanguage.ITALIAN, "parola", "/paˈrɔ.la/", "sostantivo", listOf("word", "speech"), listOf("Unità linguistica portatrice di significato."), "Cercava una parola precisa per descriverlo."),
        entry(SupportedLanguage.ITALIAN, "mondo", "/ˈmon.do/", "sostantivo", listOf("world", "earth"), listOf("L'intero universo o l'insieme degli uomini."), "I libri aprono finestre sul mondo."),
        entry(SupportedLanguage.ITALIAN, "anima", "/ˈa.ni.ma/", "sostantivo", listOf("soul", "spirit"), listOf("Principio spirituale e dimensione intima dell'uomo."), "La musica riflette l'anima."),
        entry(SupportedLanguage.ITALIAN, "speranza", "/speˈran.tsa/", "sostantivo", listOf("hope", "expectation"), listOf("Fiducia serena nell'avverarsi di un bene futuro."), "La speranza guida il cammino."),
        entry(SupportedLanguage.ITALIAN, "sogno", "/ˈsoɲ.ɲo/", "sostantivo", listOf("dream", "vision"), listOf("Visione durante il sonno o grande aspirazione."), "Realizzò il suo sogno di scrivere."),
        entry(SupportedLanguage.ITALIAN, "silenzio", "/siˈlɛn.tsjo/", "sostantivo", listOf("silence", "quiet"), listOf("Assenza completa di rumori o parole."), "Nel silenzio risaltano i pensieri."),
        entry(SupportedLanguage.ITALIAN, "verità", "/ve.riˈta/", "sostantivo", listOf("truth", "fact"), listOf("Corrispondenza tra pensiero, parola e realtà."), "La verità emerge con pazienza."),
        entry(SupportedLanguage.ITALIAN, "libertà", "/li.berˈta/", "sostantivo", listOf("freedom", "liberty"), listOf("Facoltà di agire e pensare autonomamente."), "La cultura nutre la libertà."),
        entry(SupportedLanguage.ITALIAN, "pensiero", "/penˈsjɛ.ro/", "sostantivo", listOf("thought", "idea"), listOf("Attività della mente e concetto espresso."), "Un breve pensiero annotato a matita."),
        entry(SupportedLanguage.ITALIAN, "notte", "/ˈnɔt.te/", "sostantivo", listOf("night"), listOf("Periodo tra il tramonto e l'alba."), "La notte stellata avvolgeva il porto."),
        entry(SupportedLanguage.ITALIAN, "mare", "/ˈma.re/", "sostantivo", listOf("sea", "ocean"), listOf("Vasta distesa d'acqua salata."), "Il suono del mare accompagnava la lettura."),
        entry(SupportedLanguage.ITALIAN, "amore", "/aˈmo.re/", "sostantivo", listOf("love", "affection"), listOf("Sentimento profondo di dedizione e affetto."), "Un racconto d'amore e memoria.")
    )

    val portugueseEntries: List<DictionaryEntry> = listOf(
        entry(SupportedLanguage.PORTUGUESE, "livro", "/ˈli.vɾu/", "substantivo", listOf("book", "volume"), listOf("Conjunto de folhas impressas ou manuscritas reunidas em volume."), "O livro ficou aberto junto à janela."),
        entry(SupportedLanguage.PORTUGUESE, "tempo", "/ˈtẽ.pu/", "substantivo", listOf("time", "weather", "era"), listOf("Sucessão contínua dos momentos e das eras."), "O tempo amadurece as grandes obras."),
        entry(SupportedLanguage.PORTUGUESE, "vida", "/ˈvi.dɐ/", "substantivo", listOf("life", "existence"), listOf("Existência e percurso dos seres vivos."), "A poesia celebra a vida cotidiana."),
        entry(SupportedLanguage.PORTUGUESE, "coração", "/ko.ɾɐˈsɐ̃w/", "substantivo", listOf("heart", "core"), listOf("Órgão vital e símbolo dos afetos humanos."), "Leu o poema com o coração aberto."),
        entry(SupportedLanguage.PORTUGUESE, "luz", "/lus/", "substantivo", listOf("light", "clarity"), listOf("Claridade que ilumina o espaço e revela formas."), "A luz da manhã entrou na biblioteca."),
        entry(SupportedLanguage.PORTUGUESE, "história", "/isˈtɔ.ɾjɐ/", "substantivo", listOf("history", "story"), listOf("Relato dos acontecimentos passados ou narrativa literária."), "Esta história atravessa três gerações."),
        entry(SupportedLanguage.PORTUGUESE, "palavra", "/pɐˈla.vɾɐ/", "substantivo", listOf("word", "speech"), listOf("Unidade da língua com significado próprio."), "Sublinhou uma palavra desconhecida."),
        entry(SupportedLanguage.PORTUGUESE, "mundo", "/ˈmũ.du/", "substantivo", listOf("world", "earth"), listOf("Conjunto da Terra, da humanidade e do universo."), "Cada biblioteca guarda um mundo inteiro."),
        entry(SupportedLanguage.PORTUGUESE, "alma", "/ˈaw.mɐ/", "substantivo", listOf("soul", "spirit"), listOf("Dimensão espiritual e íntima do ser."), "A música toca a alma do ouvinte."),
        entry(SupportedLanguage.PORTUGUESE, "esperança", "/is.peˈɾɐ̃.sɐ/", "substantivo", listOf("hope", "expectation"), listOf("Confiança serena em dias melhores."), "A esperança floresceu na primavera."),
        entry(SupportedLanguage.PORTUGUESE, "sonho", "/ˈsõ.ɲu/", "substantivo", listOf("dream", "aspiration"), listOf("Imagens durante o sono ou ideal almejado."), "Seguiu o seu sonho com coragem."),
        entry(SupportedLanguage.PORTUGUESE, "silêncio", "/siˈlẽ.sju/", "substantivo", listOf("silence", "quiet"), listOf("Ausência de ruído ou fala."), "O silêncio convidava à reflexão."),
        entry(SupportedLanguage.PORTUGUESE, "verdade", "/veʁˈda.dʒi/", "substantivo", listOf("truth", "fact"), listOf("Conformidade com o que é real."), "A verdade aparece nas entrelinhas."),
        entry(SupportedLanguage.PORTUGUESE, "liberdade", "/li.beʁˈda.dʒi/", "substantivo", listOf("freedom", "liberty"), listOf("Direito e faculdade de escolher livremente."), "A leitura amplia a liberdade interior."),
        entry(SupportedLanguage.PORTUGUESE, "saudade", "/sawˈda.dʒi/", "substantivo", listOf("longing", "nostalgia", "wistful missing"), listOf("Sentimento melancólico e afetuoso pela ausência de algo ou alguém querido."), "Uma doce saudade dos verões antigos."),
        entry(SupportedLanguage.PORTUGUESE, "noite", "/ˈnoj.tʃi/", "substantivo", listOf("night"), listOf("Período entre o pôr do sol e o amanhecer."), "Leu sob a chuva durante a noite."),
        entry(SupportedLanguage.PORTUGUESE, "amor", "/ɐˈmoʁ/", "substantivo", listOf("love", "affection"), listOf("Afeto profundo e dedicação genuína."), "O amor pela arte guiou sua jornada.")
    )

    val russianEntries: List<DictionaryEntry> = listOf(
        entry(SupportedLanguage.RUSSIAN, "книга", "kniga /ˈknʲiɡə/", "существительное", listOf("book", "volume"), listOf("Произведение печати в виде переплетённых листов с текстом."), "На столе лежала открытая книга."),
        entry(SupportedLanguage.RUSSIAN, "время", "vremya /ˈvrʲemʲə/", "существительное", listOf("time", "era", "season"), listOf("Длительность бытия и смена событий."), "Чтение останавливает бег времени."),
        entry(SupportedLanguage.RUSSIAN, "жизнь", "zhizn /ʐɨznʲ/", "существительное", listOf("life", "existence"), listOf("Существование всего живого и человеческий путь."), "Книга отражает целую жизнь."),
        entry(SupportedLanguage.RUSSIAN, "сердце", "serdtse /ˈsʲert͡sə/", "существительное", listOf("heart", "core"), listOf("Главный орган кровообращения и символ чувств."), "Слова отозвались в самом сердце."),
        entry(SupportedLanguage.RUSSIAN, "свет", "svet /svʲet/", "существительное", listOf("light", "world", "clarity"), listOf("Сияние, разгоняющее тьму и дающее ясность."), "Мягкий свет падал на страницы."),
        entry(SupportedLanguage.RUSSIAN, "история", "istoriya /ɪˈstorʲɪjə/", "существительное", listOf("history", "story", "narrative"), listOf("Наука о прошлом или связное повествование."), "Эта история началась зимним вечером."),
        entry(SupportedLanguage.RUSSIAN, "слово", "slovo /ˈslovə/", "существительное", listOf("word", "speech"), listOf("Единица речи, служащая для выражения понятия."), "Точное слово делает мысль ясной."),
        entry(SupportedLanguage.RUSSIAN, "мир", "mir /mʲir/", "существительное", listOf("world", "peace", "universe"), listOf("Вселенная и Земля; согласие и отсутствие вражды."), "Литература открывает целый мир."),
        entry(SupportedLanguage.RUSSIAN, "душа", "dusha /dʊˈʂa/", "существительное", listOf("soul", "spirit"), listOf("Внутренний психический и духовный мир человека."), "В каждой строке чувствуется душа."),
        entry(SupportedLanguage.RUSSIAN, "путь", "put /putʲ/", "существительное", listOf("path", "way", "journey"), listOf("Дорога, направление движения или жизненный поиск."), "Долгий путь привёл героя домой."),
        entry(SupportedLanguage.RUSSIAN, "надежда", "nadezhda /nɐˈdʲeʐdə/", "существительное", listOf("hope", "expectation"), listOf("Уверенное ожидание чего-либо благого."), "Тихая надежда согревала их в пути."),
        entry(SupportedLanguage.RUSSIAN, "мечта", "mechta /mʲɪtɕˈta/", "существительное", listOf("dream", "aspiration"), listOf("Заветное желание и образ воображения."), "Его давняя мечта наконец сбылась."),
        entry(SupportedLanguage.RUSSIAN, "тишина", "tishina /tʲɪʂɨˈna/", "существительное", listOf("silence", "quietness"), listOf("Полное отсутствие звуков, покой."), "В тишине библиотеки слышен шёпот страниц."),
        entry(SupportedLanguage.RUSSIAN, "истина", "istina /ˈisʲtʲɪnə/", "существительное", listOf("truth", "verity"), listOf("То, что соответствует действительности."), "В споре и чтении рождается истина."),
        entry(SupportedLanguage.RUSSIAN, "свобода", "svoboda /svɐˈbodə/", "существительное", listOf("freedom", "liberty"), listOf("Возможность поступать и мыслить независимо."), "Свобода мысли ведёт к открытиям."),
        entry(SupportedLanguage.RUSSIAN, "мысль", "mysl /mɨslʲ/", "существительное", listOf("thought", "idea"), listOf("Результат размышления, умозаключение."), "Она записала важную мысль на полях."),
        entry(SupportedLanguage.RUSSIAN, "ночь", "noch /notɕ/", "существительное", listOf("night"), listOf("Тёмное время суток от заката до рассвета."), "Зимняя ночь располагала к чтению."),
        entry(SupportedLanguage.RUSSIAN, "любовь", "lyubov /lʲʊˈbofʲ/", "существительное", listOf("love", "affection"), listOf("Глубокое чувство привязанности и преданности."), "Любовь к поэзии объединила читателей.")
    )

    val turkishEntries: List<DictionaryEntry> = listOf(
        entry(SupportedLanguage.TURKISH, "kitap", "/ciˈtap/", "isim", listOf("book", "volume"), listOf("Ciltli veya karton kapaklı, basılı yapraklardan oluşan eser."), "Akşam boyunca yeni bir kitap okudu."),
        entry(SupportedLanguage.TURKISH, "zaman", "/zaˈman/", "isim", listOf("time", "period", "era"), listOf("Bir işin veya oluşun içinde geçtiği süre."), "Zaman sayfalar arasında hızla akar."),
        entry(SupportedLanguage.TURKISH, "hayat", "/haˈjat/", "isim", listOf("life", "existence"), listOf("Doğumdan ölüme kadar süren yaşam."), "Edebiyat hayata yeni anlamlar katar."),
        entry(SupportedLanguage.TURKISH, "kalp", "/calp/", "isim", listOf("heart", "core"), listOf("Göğüste bulunan organ ve duyguların sembolü."), "Sözleri doğrudan kalbe dokundu."),
        entry(SupportedLanguage.TURKISH, "ışık", "/ɯˈʃɯk/", "isim", listOf("light", "brightness"), listOf("Cisimleri görmeyi sağlayan aydınlık."), "Sabah ışığı masayı aydınlattı."),
        entry(SupportedLanguage.TURKISH, "tarih", "/taːˈɾih/", "isim", listOf("history", "date"), listOf("Geçmiş olayları inceleyen bilim dalı veya gün belirlemesi."), "Tarih milletlerin ortak hafızasıdır."),
        entry(SupportedLanguage.TURKISH, "kelime", "/ce.liˈme/", "isim", listOf("word", "term"), listOf("Anlamlı ses veya harf birliği, sözcük."), "Bilinmeyen kelimenin anlamını aradı."),
        entry(SupportedLanguage.TURKISH, "dünya", "/dynˈjaː/", "isim", listOf("world", "earth"), listOf("Üzerinde yaşadığımız gezegen ve insanlık."), "Her kitap okuyucuya yeni bir dünya açar."),
        entry(SupportedLanguage.TURKISH, "ruh", "/ɾuh/", "isim", listOf("soul", "spirit"), listOf("İnsanın manevi özü ve iç dünyası."), "Şiirin derin bir ruhu vardı."),
        entry(SupportedLanguage.TURKISH, "yol", "/jol/", "isim", listOf("road", "way", "path"), listOf("Bir yerden bir yere gitmek için izlenen geçit veya yöntem."), "Uzun yol dağların arasından geçiyordu."),
        entry(SupportedLanguage.TURKISH, "umut", "/uˈmut/", "isim", listOf("hope", "expectation"), listOf("Geleceğe yönelik olumlu bekleyiş."), "Umut karanlıkta bir ışık gibidir."),
        entry(SupportedLanguage.TURKISH, "rüya", "/ɾyˈjaː/", "isim", listOf("dream", "vision"), listOf("Uykuda görülen imgeler veya büyük düş."), "Güzel bir rüya ile uyandı."),
        entry(SupportedLanguage.TURKISH, "sessizlik", "/ses.sizˈlic/", "isim", listOf("silence", "quietness"), listOf("Gürültünün bulunmadığı sakin ortam."), "Kütüphanedeki sessizlik huzur vericiydi."),
        entry(SupportedLanguage.TURKISH, "gerçek", "/ɟeɾˈtʃec/", "isim / sıfat", listOf("truth", "real", "fact"), listOf("Var olan, uydurma olmayan, hakikat."), "Romanın sonunda gerçek ortaya çıktı."),
        entry(SupportedLanguage.TURKISH, "özgürlük", "/øz.ɟyɾˈlyc/", "isim", listOf("freedom", "liberty"), listOf("Herhangi bir kısıtlama olmadan düşünme ve davranma durumu."), "Düşünce özgürlüğü gelişimin temelidir."),
        entry(SupportedLanguage.TURKISH, "düşünce", "/dy.ʃynˈdʒe/", "isim", listOf("thought", "idea"), listOf("Zihinde oluşan fikir ve görüş."), "Bu düşünceyi kenara not aldı."),
        entry(SupportedLanguage.TURKISH, "gece", "/ɟeˈdʒe/", "isim", listOf("night"), listOf("Gün batımından gün doğumuna kadar süren karanlık zaman."), "Yağmurlu gecede çay ve kitap vardı."),
        entry(SupportedLanguage.TURKISH, "sevgi", "/sevˈɟi/", "isim", listOf("love", "affection"), listOf("İnsanı bir şeye veya kimseye bağlayan derin duygu."), "Bilgiye duyulan sevgi hiç eksilmedi.")
    )

    val chineseEntries: List<DictionaryEntry> = listOf(
        entry(SupportedLanguage.CHINESE, "书", "shū", "名词 (noun)", listOf("book", "volume", "writing"), listOf("装订成册的著作或文字记录。"), "他在灯下静静地读着一本书。"),
        entry(SupportedLanguage.CHINESE, "时间", "shíjiān", "名词 (noun)", listOf("time", "period", "duration"), listOf("物质运动过程的连续性与顺序性。"), "时间在阅读中悄然流逝。"),
        entry(SupportedLanguage.CHINESE, "生活", "shēnghuó", "名词 / 动词", listOf("life", "living", "to live"), listOf("人的存在历程及日常活动。"), "文学源于真实的生活。"),
        entry(SupportedLanguage.CHINESE, "心", "xīn", "名词 (noun)", listOf("heart", "mind", "core"), listOf("心脏，亦指思想感情与核心。"), "安静的心境最适合阅读。"),
        entry(SupportedLanguage.CHINESE, "光", "guāng", "名词 (noun)", listOf("light", "brightness", "ray"), listOf("照亮万物使人得以看见的射线。"), "晨光洒在书页之上。"),
        entry(SupportedLanguage.CHINESE, "历史", "lìshǐ", "名词 (noun)", listOf("history", "past events"), listOf("过去事实的记载与人类社会发展的过程。"), "历史为我们提供一面镜子。"),
        entry(SupportedLanguage.CHINESE, "词", "cí", "名词 (noun)", listOf("word", "term", "lyric poetry"), listOf("语言里能独立运用的最小意义单位。"), "我在词典里查了这个生词。"),
        entry(SupportedLanguage.CHINESE, "世界", "shìjiè", "名词 (noun)", listOf("world", "universe", "earth"), listOf("自然界与人类社会的全部领域。"), "书本打开了一个广阔的世界。"),
        entry(SupportedLanguage.CHINESE, "灵魂", "línghún", "名词 (noun)", listOf("soul", "spirit"), listOf("人的精神内核与思想意识。"), "文字触动了读者的灵魂。"),
        entry(SupportedLanguage.CHINESE, "路", "lù", "名词 (noun)", listOf("road", "path", "way"), listOf("供人行走的通道或探索的方向。"), "读万卷书，行万里路。"),
        entry(SupportedLanguage.CHINESE, "希望", "xīwàng", "名词 / 动词", listOf("hope", "wish", "expectation"), listOf("心里想着达到某种美好的愿望。"), "春天带来新的希望。"),
        entry(SupportedLanguage.CHINESE, "梦", "mèng", "名词 (noun)", listOf("dream", "vision"), listOf("睡眠中的幻象或心中的理想。"), "这是一个充满诗意的梦。"),
        entry(SupportedLanguage.CHINESE, "安静", "ānjìng", "形容词", listOf("quiet", "peaceful", "calm"), listOf("没有声音，不吵闹，平静。"), "图书馆里十分安静。"),
        entry(SupportedLanguage.CHINESE, "真理", "zhēnlǐ", "名词 (noun)", listOf("truth", "verity"), listOf("客观事物及其规律在人们意识中的正确反映。"), "不断求索真理是学者的精神。"),
        entry(SupportedLanguage.CHINESE, "自由", "zìyóu", "名词 / 形容词", listOf("freedom", "liberty", "free"), listOf("不受拘束、自主选择的状态。"), "思想的自由孕育创造力。"),
        entry(SupportedLanguage.CHINESE, "思想", "sīxiǎng", "名词 (noun)", listOf("thought", "idea", "mindset"), listOf("客观存在反映在人的意识中经过思维活动的结果。"), "这部作品蕴含深刻的哲学思想。"),
        entry(SupportedLanguage.CHINESE, "朋友", "péngyou", "名词 (noun)", listOf("friend", "companion"), listOf("彼此有交情、志同道合的人。"), "好书就像一位安静的朋友。"),
        entry(SupportedLanguage.CHINESE, "爱", "ài", "名词 / 动词", listOf("love", "affection", "cherish"), listOf("对人或事物有深厚真挚的感情。"), "对知识的热爱伴随一生。")
    )

    val japaneseEntries: List<DictionaryEntry> = listOf(
        entry(SupportedLanguage.JAPANESE, "本", "ほん (hon)", "名詞 (noun)", listOf("book", "volume", "origin"), listOf("文字や絵を記した紙をとじた読み物。"), "静かな夜に一冊の本を読む。"),
        entry(SupportedLanguage.JAPANESE, "時間", "じかん (jikan)", "名詞 (noun)", listOf("time", "hour", "period"), listOf("時の流れや一定の期間。"), "読書の時間は心を整えてくれる。"),
        entry(SupportedLanguage.JAPANESE, "人生", "じんせい (jinsei)", "名詞 (noun)", listOf("human life", "lifetime"), listOf("人がこの世に生きている期間やその歩み。"), "一冊の物語が人生を変えることもある。"),
        entry(SupportedLanguage.JAPANESE, "心", "こころ (kokoro)", "名詞 (noun)", listOf("heart", "mind", "spirit"), listOf("人間の精神・感情・思いやりのはたらき。"), "美しい言葉が心に響く。"),
        entry(SupportedLanguage.JAPANESE, "光", "ひかり (hikari)", "名詞 (noun)", listOf("light", "ray", "hope"), listOf("あたりを明るく照らす輝き。"), "窓から朝の光が差し込む。"),
        entry(SupportedLanguage.JAPANESE, "歴史", "れきし (rekishi)", "名詞 (noun)", listOf("history", "annals"), listOf("過去の出来事の推移と記録。"), "古い書物が歴史を語る。"),
        entry(SupportedLanguage.JAPANESE, "言葉", "ことば (kotoba)", "名詞 (noun)", listOf("word", "language", "expression"), listOf("思いや意味を伝える音声や文字。"), "知らない言葉を辞書で調べた。"),
        entry(SupportedLanguage.JAPANESE, "世界", "せかい (sekai)", "名詞 (noun)", listOf("world", "universe", "realm"), listOf("地球上のすべて、また広がる独自の領域。"), "小説の中の静かな世界。"),
        entry(SupportedLanguage.JAPANESE, "魂", "たましい (tamashii)", "名詞 (noun)", listOf("soul", "spirit"), listOf("人の体や作品に宿る精神的な力。"), "作者の魂がこもった随筆。"),
        entry(SupportedLanguage.JAPANESE, "道", "みち (michi)", "名詞 (noun)", listOf("road", "way", "path"), listOf("人や車が通るところ、また物事の道理や方法。"), "学問の道は長く奥深い。"),
        entry(SupportedLanguage.JAPANESE, "希望", "きぼう (kibō)", "名詞 (noun)", listOf("hope", "wish", "aspiration"), listOf("将来によい結果を望み期待すること。"), "新しい章に希望を見いだす。"),
        entry(SupportedLanguage.JAPANESE, "夢", "ゆめ (yume)", "名詞 (noun)", listOf("dream", "vision"), listOf("眠っている間に見る像、または将来の願い。"), "静かな書斎で夢を語る。"),
        entry(SupportedLanguage.JAPANESE, "静寂", "せいじゃく (seijaku)", "名詞 (noun)", listOf("silence", "stillness", "tranquility"), listOf("ひっそりと静まり返っていること。"), "雪の夜の静寂が広がる。"),
        entry(SupportedLanguage.JAPANESE, "真実", "しんじつ (shinjitsu)", "名詞 (noun)", listOf("truth", "reality"), listOf("うそや偽りのない本当のこと。"), "物語の奥にある真実を探る。"),
        entry(SupportedLanguage.JAPANESE, "自由", "じゆう (jiyū)", "名詞 / 形容動詞", listOf("freedom", "liberty"), listOf("他からの束縛を受けず自分の思い通りにできること。"), "思考はいつでも自由である。"),
        entry(SupportedLanguage.JAPANESE, "思い", "おもい (omoi)", "名詞 (noun)", listOf("thought", "feeling", "emotion"), listOf("心の中で考えること、感じる気持ち。"), "短い手紙に思いを込める。"),
        entry(SupportedLanguage.JAPANESE, "夜", "よる (yoru)", "名詞 (noun)", listOf("night", "evening"), listOf("日が沈んでから夜明けまでの間。"), "雨の夜は読書にふさわしい。"),
        entry(SupportedLanguage.JAPANESE, "愛", "あい (ai)", "名詞 (noun)", listOf("love", "affection"), listOf("人やものを深く大切にする心。"), "書物への深い愛があふれている。")
    )

    val koreanEntries: List<DictionaryEntry> = listOf(
        entry(SupportedLanguage.KOREAN, "책", "chaek", "명사 (noun)", listOf("book", "volume"), listOf("종이를 엮어 글이나 그림을 담은 읽을거리."), "조용한 오후에 책 한 권을 읽었다."),
        entry(SupportedLanguage.KOREAN, "시간", "sigan", "명사 (noun)", listOf("time", "hour", "period"), listOf("사물의 변화를 인지하는 연속적인 흐름."), "독서하며 보내는 시간은 소중하다."),
        entry(SupportedLanguage.KOREAN, "인생", "insaeng", "명사 (noun)", listOf("life", "human life"), listOf("사람이 세상을 살아가는 일 또는 그 기간."), "이 소설은 한 사람의 인생을 담고 있다."),
        entry(SupportedLanguage.KOREAN, "마음", "maeum", "명사 (noun)", listOf("heart", "mind", "feeling"), listOf("생각과 감정이 일어나는 내면의 자리."), "따뜻한 문장이 마음에 남았다."),
        entry(SupportedLanguage.KOREAN, "빛", "bit", "명사 (noun)", listOf("light", "glow", "radiance"), listOf("어둠을 밝히고 사물을 보게 하는 밝음."), "창가로 들어오는 아침 빛."),
        entry(SupportedLanguage.KOREAN, "역사", "yeoksa", "명사 (noun)", listOf("history", "chronicle"), listOf("인류 사회가 걸어온 발자취와 기록."), "오래된 문헌이 역사를 전한다."),
        entry(SupportedLanguage.KOREAN, "단어", "daneo", "명사 (noun)", listOf("word", "vocabulary"), listOf("뜻을 지닌 말의 가장 작은 자립 단위."), "사전에서 새로운 단어를 찾았다."),
        entry(SupportedLanguage.KOREAN, "세계", "segye", "명사 (noun)", listOf("world", "universe"), listOf("온 지구와 인류, 또는 독자적인 영역."), "문학은 새로운 세계를 열어 준다."),
        entry(SupportedLanguage.KOREAN, "영혼", "yeonghon", "명사 (noun)", listOf("soul", "spirit"), listOf("육체와 구별되는 정신적·내면적 본질."), "시인의 영혼이 담긴 작품."),
        entry(SupportedLanguage.KOREAN, "길", "gil", "명사 (noun)", listOf("road", "path", "way"), listOf("사람이 오가는 통로 또는 나아갈 방향."), "숲속의 고요한 길을 걸었다."),
        entry(SupportedLanguage.KOREAN, "희망", "huimang", "명사 (noun)", listOf("hope", "wish"), listOf("앞으로 좋은 일이 있기를 바라는 마음."), "어려움 속에서도 희망을 잃지 않았다."),
        entry(SupportedLanguage.KOREAN, "꿈", "kkum", "명사 (noun)", listOf("dream", "aspiration"), listOf("잠잘 때 꾸는 생각이나 이루고 싶은 이상."), "오랜 꿈을 향해 한 걸음 나아갔다."),
        entry(SupportedLanguage.KOREAN, "침묵", "chimmuk", "명사 (noun)", listOf("silence", "quiet"), listOf("아무 말이나 소리 없이 고요한 상태."), "도서관의 침묵이 깊었다."),
        entry(SupportedLanguage.KOREAN, "진실", "jinsil", "명사 (noun)", listOf("truth", "sincerity"), listOf("거짓이 없는 바르고 참된 사실."), "긴 여정 끝에 진실이 밝혀졌다."),
        entry(SupportedLanguage.KOREAN, "자유", "jayu", "명사 (noun)", listOf("freedom", "liberty"), listOf("외부의 구속 없이 스스로 결정하는 상태."), "자유로운 사유가 글쓰기를 이끈다."),
        entry(SupportedLanguage.KOREAN, "생각", "saenggak", "명사 (noun)", listOf("thought", "idea"), listOf("헤아리고 판단하며 떠올리는 정신 활동."), "여백에 짧은 생각을 적었다."),
        entry(SupportedLanguage.KOREAN, "밤", "bam", "명사 (noun)", listOf("night", "evening"), listOf("해가 진 뒤부터 동이 틀 때까지의 동안."), "고요한 밤에 책장을 넘긴다."),
        entry(SupportedLanguage.KOREAN, "사랑", "sarang", "명사 (noun)", listOf("love", "affection"), listOf("상대를 깊이 아끼고 소중히 여기는 마음."), "언어와 문학에 대한 깊은 사랑.")
    )

    val hindiEntries: List<DictionaryEntry> = listOf(
        entry(SupportedLanguage.HINDI, "पुस्तक", "pustak", "संज्ञा (noun)", listOf("book", "volume"), listOf("छपे हुए या लिखे हुए पृष्ठों का बँधा हुआ संग्रह।"), "मेज़ पर एक प्राचीन पुस्तक खुली रखी है।"),
        entry(SupportedLanguage.HINDI, "समय", "samay", "संज्ञा (noun)", listOf("time", "period", "era"), listOf("काल का निरंतर प्रवाह और अवधि।"), "अच्छी पुस्तक पढ़ने में समय का पता नहीं चलता।"),
        entry(SupportedLanguage.HINDI, "जीवन", "jīvan", "संज्ञा (noun)", listOf("life", "existence"), listOf("प्राणियों के अस्तित्व और जीवित रहने की अवस्था।"), "साहित्य जीवन का दर्पण होता है।"),
        entry(SupportedLanguage.HINDI, "दिल", "dil", "संज्ञा (noun)", listOf("heart", "mind", "core"), listOf("हृदय और भावनाओं का प्रतीक।"), "कविता ने पाठक का दिल छू लिया।"),
        entry(SupportedLanguage.HINDI, "प्रकाश", "prakāś", "संज्ञा (noun)", listOf("light", "illumination", "clarity"), listOf("उजाला जो अंधकार को दूर कर वस्तुएँ दिखाता है।"), "ज्ञान का प्रकाश मन को शांत करता है।"),
        entry(SupportedLanguage.HINDI, "इतिहास", "itihās", "संज्ञा (noun)", listOf("history", "chronicle"), listOf("अतीत की घटनाओं और मानव विकास का प्रामाणिक विवरण।"), "इतिहास हमें अतीत से सीख देता है।"),
        entry(SupportedLanguage.HINDI, "शब्द", "śabd", "संज्ञा (noun)", listOf("word", "sound", "term"), listOf("अर्थपूर्ण वर्णों का समूह।"), "कठिन शब्द का अर्थ शब्दकोश में देखा।"),
        entry(SupportedLanguage.HINDI, "संसार", "saṃsār", "संज्ञा (noun)", listOf("world", "universe"), listOf("समस्त पृथ्वी, मानव समाज और सृष्टि।"), "किताबें पूरे संसार की सैर कराती हैं।"),
        entry(SupportedLanguage.HINDI, "आत्मा", "ātmā", "संज्ञा (noun)", listOf("soul", "spirit", "self"), listOf("प्राणी का चेतन और आध्यात्मिक तत्व।"), "संगीत आत्मा को शांति देता है।"),
        entry(SupportedLanguage.HINDI, "मार्ग", "mārg", "संज्ञा (noun)", listOf("path", "way", "road"), listOf("चलने का रास्ता या लक्ष्य तक पहुँचने की विधि।"), "अध्ययन सफलता का सरल मार्ग है।"),
        entry(SupportedLanguage.HINDI, "आशा", "āśā", "संज्ञा (noun)", listOf("hope", "expectation"), listOf("भविष्य में किसी शुभ फल की प्रतीक्षा और विश्वास।"), "सुबह की किरण नई आशा लाती है।"),
        entry(SupportedLanguage.HINDI, "स्वप्न", "svapn", "संज्ञा (noun)", listOf("dream", "vision"), listOf("निद्रा में देखे गए दृश्य या ऊँची आकांक्षा।"), "उसने अपने स्वप्न को साकार किया।"),
        entry(SupportedLanguage.HINDI, "शांति", "śānti", "संज्ञा (noun)", listOf("peace", "calm", "quiet"), listOf("कोलाहल से मुक्त स्थिर और सुखद अवस्था।"), "पुस्तकालय में गहरी शांति थी।"),
        entry(SupportedLanguage.HINDI, "सत्य", "satya", "संज्ञा (noun)", listOf("truth", "fact"), listOf("जो वास्तव में यथार्थ और प्रमाणित हो।"), "सत्य का मार्ग सदैव स्पष्ट होता है।"),
        entry(SupportedLanguage.HINDI, "स्वतंत्रता", "svatantratā", "संज्ञा (noun)", listOf("freedom", "liberty", "independence"), listOf("बिना किसी बंधन के विचार और कार्य करने की अवस्था।"), "विचारों की स्वतंत्रता प्रगति की नींव है।"),
        entry(SupportedLanguage.HINDI, "विचार", "vicār", "संज्ञा (noun)", listOf("thought", "idea", "reflection"), listOf("मन में उत्पन्न होने वाला चिंतन या मत।"), "यह सुंदर विचार पृष्ठ के किनारे लिखा गया।"),
        entry(SupportedLanguage.HINDI, "रात", "rāt", "संज्ञा (noun)", listOf("night"), listOf("सूर्यास्त से सूर्योदय तक का समय।"), "शांत रात में पढ़ना आनंददायक है।"),
        entry(SupportedLanguage.HINDI, "प्रेम", "prem", "संज्ञा (noun)", listOf("love", "affection"), listOf("गहरा स्नेह और अपनापन।"), "पुस्तकों के प्रति प्रेम जीवनभर साथ रहता है।")
    )

    val allNonEnglishEntries: List<DictionaryEntry> by lazy {
        arabicEntries +
            spanishEntries +
            frenchEntries +
            germanEntries +
            italianEntries +
            portugueseEntries +
            russianEntries +
            turkishEntries +
            chineseEntries +
            japaneseEntries +
            koreanEntries +
            hindiEntries
    }

    fun entriesFor(language: SupportedLanguage): List<DictionaryEntry> = when (language) {
        SupportedLanguage.ENGLISH -> DictionaryEngine.offlineLexicon
        SupportedLanguage.ARABIC -> arabicEntries
        SupportedLanguage.SPANISH -> spanishEntries
        SupportedLanguage.FRENCH -> frenchEntries
        SupportedLanguage.GERMAN -> germanEntries
        SupportedLanguage.ITALIAN -> italianEntries
        SupportedLanguage.PORTUGUESE -> portugueseEntries
        SupportedLanguage.RUSSIAN -> russianEntries
        SupportedLanguage.TURKISH -> turkishEntries
        SupportedLanguage.CHINESE -> chineseEntries
        SupportedLanguage.JAPANESE -> japaneseEntries
        SupportedLanguage.KOREAN -> koreanEntries
        SupportedLanguage.HINDI -> hindiEntries
    }
}
