package com.example.reader

import com.example.data.model.VocabEntry
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder

enum class DictionaryLookupMode {
    AUTO,
    EN_TO_AR,
    AR_TO_EN,
    AR_TO_AR
}

data class DictionaryEntry(
    val word: String,
    val phonetic: String = "",
    val partOfSpeech: String = "",
    val definitions: List<String>,
    val example: String? = null,
    val synonyms: List<String> = emptyList(),
    val sourceLabel: String = "Offline",
    val articleUrl: String? = null,
    val language: SupportedLanguage = SupportedLanguage.ENGLISH,
    val englishTranslations: List<String> = emptyList(),
    val arabicTranslations: List<String> = emptyList(),
    val rootOrMorphology: String = "",
    val lookupMode: DictionaryLookupMode = DictionaryLookupMode.AUTO
)

object DictionaryEngine {

    val alphabet: List<Char> = ('A'..'Z').toList()

    val offlineLexicon: List<DictionaryEntry> = listOf(
        // A
        DictionaryEntry("aberration", "/ˌæb.əˈreɪ.ʃən/", "noun", listOf("A departure from what is normal, usual, or expected, typically an unwelcome one."), "The storm was a rare aberration in an otherwise tranquil summer."),
        DictionaryEntry("aesthetic", "/esˈθet.ɪk/", "adjective / noun", listOf("Concerned with beauty or the appreciation of beauty.", "A set of principles underlying the work of a particular artist or movement."), "The room preserved a spare, monastic aesthetic."),
        DictionaryEntry("allegory", "/ˈæl.ɪ.ɡər.i/", "noun", listOf("A story, poem, or picture that can be interpreted to reveal a hidden moral or political meaning."), "Pilgrim's Progress is a famous spiritual allegory."),
        DictionaryEntry("altruism", "/ˈæl.tru.ɪ.zəm/", "noun", listOf("Disinterested and selfless concern for the well-being of others."), "Her quiet altruism shaped every decision she made."),
        DictionaryEntry("ambivalent", "/æmˈbɪv.ə.lənt/", "adjective", listOf("Having mixed feelings or contradictory ideas about someone or something."), "He felt ambivalent about leaving his ancestral home."),
        DictionaryEntry("anachronism", "/əˈnæk.rə.nɪ.zəm/", "noun", listOf("A thing belonging or appropriate to a period other than that in which it exists."), "A wristwatch in a medieval drama is a classic anachronism."),
        DictionaryEntry("anomaly", "/əˈnɒm.ə.li/", "noun", listOf("Something that deviates from what is standard, normal, or expected."), "The astronomers studied the gravitational anomaly."),
        DictionaryEntry("apathy", "/ˈæp.ə.θi/", "noun", listOf("Lack of interest, enthusiasm, or concern."), "Widespread apathy followed decades of fruitless debate."),
        DictionaryEntry("arcane", "/ɑːˈkeɪn/", "adjective", listOf("Understood by few; mysterious or secret."), "The scholar spent years decoding arcane marginalia."),
        DictionaryEntry("archetype", "/ˈɑː.kɪ.taɪp/", "noun", listOf("A very typical example of a certain person or thing; a recurrent literary symbol."), "The reluctant hero is an enduring literary archetype."),
        DictionaryEntry("ardent", "/ˈɑː.dənt/", "adjective", listOf("Very enthusiastic or passionate."), "She was an ardent defender of public libraries."),
        DictionaryEntry("austere", "/ɒˈstɪər/", "adjective", listOf("Severe or strict in manner or attitude; having no comforts or luxuries."), "They lived in an austere stone cottage by the sea."),
        // B
        DictionaryEntry("banal", "/bəˈnɑːl/", "adjective", listOf("So lacking in originality as to be obvious and boring."), "Beneath the banal small talk lay deep tension."),
        DictionaryEntry("benevolent", "/bəˈnev.ə.lənt/", "adjective", listOf("Well meaning and kindly."), "A benevolent patron funded the rural schoolhouse."),
        DictionaryEntry("brevity", "/ˈbrev.ə.ti/", "noun", listOf("Concise and exact use of words in writing or speech; shortness of time."), "Brevity gives sharp power to every aphorism."),
        DictionaryEntry("bucolic", "/bjuːˈkɒl.ɪk/", "adjective", listOf("Relating to the pleasant aspects of the countryside and country life."), "The poem opens with a bucolic portrait of summer pastures."),
        // C
        DictionaryEntry("cacophony", "/kəˈkɒf.ə.ni/", "noun", listOf("A harsh, discordant mixture of sounds."), "A cacophony of gulls echoed above the harbor."),
        DictionaryEntry("cadence", "/ˈkeɪ.dəns/", "noun", listOf("A modulation or inflection of the voice; rhythmic flow of a sequence of sounds or words."), "The prose moved with the measured cadence of waves."),
        DictionaryEntry("candor", "/ˈkæn.dər/", "noun", listOf("The quality of being open and honest in expression; frankness."), "She answered the council with disarming candor."),
        DictionaryEntry("catharsis", "/kəˈθɑː.sɪs/", "noun", listOf("The process of releasing, and thereby providing relief from, strong or repressed emotions."), "Tragedy offered the audience a quiet catharsis."),
        DictionaryEntry("clandestine", "/klænˈdes.tɪn/", "adjective", listOf("Kept secret or done secretively, especially because illicit."), "They exchanged clandestine letters inside hollowed books."),
        DictionaryEntry("cogent", "/ˈkəʊ.dʒənt/", "adjective", listOf("Clear, logical, and convincing."), "She presented a cogent defense of her thesis."),
        DictionaryEntry("colloquial", "/kəˈləʊ.kwi.əl/", "adjective", listOf("Used in ordinary or familiar conversation; not formal or literary."), "The narrator favors warm, colloquial idioms."),
        DictionaryEntry("cryptic", "/ˈkrɪp.tɪk/", "adjective", listOf("Having a meaning that is mysterious or obscure."), "He left a cryptic penciled note in the margin."),
        // D
        DictionaryEntry("dearth", "/dɜːθ/", "noun", listOf("A scarcity or lack of something."), "There was a dearth of reliable records from that century."),
        DictionaryEntry("decorum", "/dɪˈkɔː.rəm/", "noun", listOf("Behavior in keeping with good taste and propriety."), "Even in disagreement, the assembly maintained strict decorum."),
        DictionaryEntry("denouement", "/deɪˈnuː.mɒ̃/", "noun", listOf("The final part of a play, movie, or narrative in which the strands of the plot are drawn together."), "Every clue converged neatly in the final denouement."),
        DictionaryEntry("despondent", "/dɪˈspɒn.dənt/", "adjective", listOf("In low spirits from loss of hope or courage."), "After three failed voyages, the crew grew despondent."),
        DictionaryEntry("dichotomy", "/daɪˈkɒt.ə.mi/", "noun", listOf("A division or contrast between two things that are represented as being opposed or entirely different."), "The novel explores the dichotomy between duty and desire."),
        DictionaryEntry("diffident", "/ˈdɪf.ɪ.dənt/", "adjective", listOf("Modest or shy because of a lack of self-confidence."), "Though diffident in speech, his letters were bold."),
        DictionaryEntry("dilemma", "/dɪˈlem.ə/", "noun", listOf("A situation in which a difficult choice has to be made between two or more alternatives."), "The protagonist faces an impossible moral dilemma."),
        // E
        DictionaryEntry("ebullient", "/ɪˈbʌl.i.ənt/", "adjective", listOf("Cheerful and full of energy."), "Her ebullient laughter filled the reading hall."),
        DictionaryEntry("eclectic", "/ekˈlek.tɪk/", "adjective", listOf("Deriving ideas, style, or taste from a broad and diverse range of sources."), "His library boasted an eclectic collection of folios."),
        DictionaryEntry("efficacy", "/ˈef.ɪ.kə.si/", "noun", listOf("The ability to produce a desired or intended result."), "They tested the efficacy of the new printing press."),
        DictionaryEntry("elegy", "/ˈel.ə.dʒi/", "noun", listOf("A poem of serious reflection, typically a lament for the dead."), "The closing chapter reads like a tender elegy."),
        DictionaryEntry("eloquent", "/ˈel.ə.kwənt/", "adjective", listOf("Fluent or persuasive in speaking or writing."), "An eloquent appeal moved the entire courtroom."),
        DictionaryEntry("elusive", "/ɪˈluː.sɪv/", "adjective", listOf("Difficult to find, catch, or achieve."), "Sleep remained elusive until dawn."),
        DictionaryEntry("empathy", "/ˈem.pə.θi/", "noun", listOf("The ability to understand and share the feelings of another."), "Great fiction deepens our capacity for empathy."),
        DictionaryEntry("enigma", "/ɪˈnɪɡ.mə/", "noun", listOf("A person or thing that is mysterious, puzzling, or difficult to understand."), "The authorship of the manuscript remained an enigma."),
        DictionaryEntry("ephemeral", "/ɪˈfem.ər.əl/", "adjective", listOf("Lasting for a very short time."), "Cherry blossoms are prized for their ephemeral beauty."),
        DictionaryEntry("epilogue", "/ˈep.ɪ.lɒɡ/", "noun", listOf("A section or speech at the end of a book or play that serves as a comment on or conclusion to what has happened."), "A brief epilogue reveals what became of the travelers."),
        DictionaryEntry("epiphany", "/ɪˈpɪf.ə.ni/", "noun", listOf("A moment of sudden and great revelation or realization."), "Walking home in the rain, she experienced an epiphany."),
        DictionaryEntry("equanimity", "/ˌek.wəˈnɪm.ə.ti/", "noun", listOf("Mental calmness, composure, and evenness of temper, especially in a difficult situation."), "He met misfortune with remarkable equanimity."),
        DictionaryEntry("erudite", "/ˈer.uː.daɪt/", "adjective", listOf("Having or showing great knowledge or learning."), "Her erudite footnotes illuminated the entire translation."),
        DictionaryEntry("ethereal", "/ɪˈθɪə.ri.əl/", "adjective", listOf("Extremely delicate and light in a way that seems too perfect for this world."), "Mist gave the valley an ethereal hush."),
        DictionaryEntry("euphemism", "/ˈjuː.fə.mɪ.zəm/", "noun", listOf("A mild or indirect word or expression substituted for one considered to be too harsh or blunt."), "'Passed away' is a gentle euphemism for death."),
        // F
        DictionaryEntry("facetious", "/fəˈsiː.ʃəs/", "adjective", listOf("Treating serious issues with deliberately inappropriate humor; flippant."), "His facetious remark broke the solemn mood."),
        DictionaryEntry("fallacy", "/ˈfæl.ə.si/", "noun", listOf("A mistaken belief, especially one based on unsound argument."), "The essay dismantled a common historical fallacy."),
        DictionaryEntry("fastidious", "/fæˈstɪd.i.əs/", "adjective", listOf("Very attentive to and concerned about accuracy and detail."), "A fastidious editor checked every citation twice."),
        DictionaryEntry("fervent", "/ˈfɜː.vənt/", "adjective", listOf("Having or displaying a passionate intensity."), "A fervent admirer of nineteenth-century verse."),
        DictionaryEntry("folio", "/ˈfəʊ.li.əʊ/", "noun", listOf("An individual leaf of paper or parchment, numbered on the front side, or a large-format printed book."), "The rare folio lay open under glass."),
        DictionaryEntry("fortitude", "/ˈfɔː.tɪ.tjuːd/", "noun", listOf("Courage in pain or adversity."), "She endured the long winter with quiet fortitude."),
        // G
        DictionaryEntry("garrulous", "/ˈɡær.ə.ləs/", "adjective", listOf("Excessively talkative, especially on trivial matters."), "A garrulous innkeeper greeted every carriage."),
        DictionaryEntry("grandiloquent", "/ɡrænˈdɪl.ə.kwənt/", "adjective", listOf("Pompous or extravagant in language, style, or manner."), "Critics mocked the governor's grandiloquent speech."),
        DictionaryEntry("gregarious", "/ɡrɪˈɡeə.ri.əs/", "adjective", listOf("Fond of company; sociable."), "Though gregarious by day, he treasured solitary midnight reading."),
        // H
        DictionaryEntry("halcyon", "/ˈhæl.si.ən/", "adjective", listOf("Denoting a period of time in the past that was idyllically happy and peaceful."), "They recalled the halcyon summers of their youth."),
        DictionaryEntry("harbinger", "/ˈhɑː.bɪn.dʒər/", "noun", listOf("A person or thing that announces or signals the approach of another."), "The first swallow is a harbinger of spring."),
        DictionaryEntry("hubris", "/ˈhjuː.brɪs/", "noun", listOf("Excessive pride or self-confidence, often leading to downfall in tragedy."), "The king's hubris blinded him to wise counsel."),
        // I
        DictionaryEntry("iconoclast", "/aɪˈkɒn.ə.klæst/", "noun", listOf("A person who attacks cherished beliefs or institutions."), "The playwright was celebrated as a fearless iconoclast."),
        DictionaryEntry("idyllic", "/ɪˈdɪl.ɪk/", "adjective", listOf("Like an idyll; extremely happy, peaceful, or picturesque."), "An idyllic lakeside study lined with cedar shelves."),
        DictionaryEntry("impetuous", "/ɪmˈpetʃ.u.əs/", "adjective", listOf("Acting or done quickly and without thought or care."), "An impetuous vow altered the course of the plot."),
        DictionaryEntry("implacable", "/ɪmˈplæk.ə.bəl/", "adjective", listOf("Unable to be appeased or pacified; relentless."), "Winter arrived as an implacable adversary."),
        DictionaryEntry("ineffable", "/ɪnˈef.ə.bəl/", "adjective", listOf("Too great or extreme to be expressed or described in words."), "An ineffable stillness settled over the library."),
        DictionaryEntry("ingenious", "/ɪnˈdʒiː.ni.əs/", "adjective", listOf("Clever, original, and inventive."), "An ingenious clockwork mechanism guarded the vault."),
        DictionaryEntry("intrepid", "/ɪnˈtrep.ɪd/", "adjective", listOf("Fearless; adventurous."), "Intrepid cartographers charted the southern archipelago."),
        DictionaryEntry("irony", "/ˈaɪ.rə.ni/", "noun", listOf("The expression of meaning through language signifying the opposite, typically for humorous or emphatic effect; an incongruous outcome."), "Dramatic irony keeps readers one step ahead of the hero."),
        // J
        DictionaryEntry("jubilant", "/ˈdʒuː.bɪ.lənt/", "adjective", listOf("Feeling or expressing great happiness and triumph."), "Jubilant bells rang across the valley."),
        DictionaryEntry("juxtapose", "/ˌdʒʌk.stəˈpəʊz/", "verb", listOf("To place or deal with close together for contrasting effect."), "The author juxtaposes quiet domestic scenes with war."),
        // K
        DictionaryEntry("kinetic", "/kɪˈnet.ɪk/", "adjective", listOf("Relating to or resulting from motion; dynamic and energetic."), "The chase chapter has an unmistakably kinetic pace."),
        DictionaryEntry("kindred", "/ˈkɪn.drɪd/", "adjective / noun", listOf("Similar in kind; related; one's family and relations."), "Two kindred spirits bound by a love of rare books."),
        // L
        DictionaryEntry("laconic", "/ləˈkɒn.ɪk/", "adjective", listOf("Using very few words."), "His laconic reply spoke volumes."),
        DictionaryEntry("lament", "/ləˈment/", "verb / noun", listOf("A passionate expression of grief or sorrow; to mourn aloud."), "The ballad is a haunting lament for lost time."),
        DictionaryEntry("languid", "/ˈlæŋ.ɡwɪd/", "adjective", listOf("Displaying or having a disinclination for physical exertion; slow and relaxed."), "A languid afternoon drifted past the veranda."),
        DictionaryEntry("lexicon", "/ˈlek.sɪ.kɒn/", "noun", listOf("The vocabulary of a person, language, or branch of knowledge."), "Every craft builds its own specialized lexicon."),
        DictionaryEntry("lucid", "/ˈluː.sɪd/", "adjective", listOf("Expressed clearly; easy to understand."), "A lucid explanation of a difficult philosophy."),
        DictionaryEntry("luminous", "/ˈluː.mɪ.nəs/", "adjective", listOf("Full of or shedding light; bright or shining, especially in the dark."), "Luminous prose illuminates ordinary human moments."),
        // M
        DictionaryEntry("magnanimous", "/mæɡˈnæn.ɪ.məs/", "adjective", listOf("Generous or forgiving, especially toward a rival or less powerful person."), "The victor proved magnanimous in peace."),
        DictionaryEntry("marginalia", "/ˌmɑː.dʒɪˈneɪ.li.ə/", "noun", listOf("Notes, sketches, or commentary written in the margins of a book or manuscript."), "Penciled marginalia revealed how previous owners argued with the text."),
        DictionaryEntry("melancholy", "/ˈmel.əŋ.kɒl.i/", "noun / adjective", listOf("A feeling of pensive sadness, typically with no obvious cause."), "An autumn rain brought a gentle melancholy."),
        DictionaryEntry("metaphor", "/ˈmet.ə.fər/", "noun", listOf("A figure of speech in which a word or phrase is applied to an object or action to which it is not literally applicable."), "Memory is a recurring metaphor throughout the memoir."),
        DictionaryEntry("meticulous", "/məˈtɪk.jə.ləs/", "adjective", listOf("Showing great attention to detail; very careful and precise."), "Meticulous research grounds every chapter."),
        DictionaryEntry("munificent", "/mjuːˈnɪf.ɪ.sənt/", "adjective", listOf("Larger or more generous than is usual or necessary."), "A munificent bequest doubled the archive's holdings."),
        // N
        DictionaryEntry("nefarious", "/nɪˈfeə.ri.əs/", "adjective", listOf("Wicked or criminal."), "The detective uncovered a nefarious forgery ring."),
        DictionaryEntry("nemesis", "/ˈnem.ə.sɪs/", "noun", listOf("The inescapable agent of someone's or something's downfall; a long-standing rival."), "Pride became his true nemesis."),
        DictionaryEntry("nostalgia", "/nɒsˈtæl.dʒə/", "noun", listOf("A sentimental longing or wistful affection for a period in the past."), "The scent of old paper stirred quiet nostalgia."),
        DictionaryEntry("nuance", "/ˈnjuː.ɑːns/", "noun", listOf("A subtle difference in or shade of meaning, expression, or sound."), "Each re-reading reveals fresh nuance in the dialogue."),
        // O
        DictionaryEntry("obfuscate", "/ˈɒb.fʌs.keɪt/", "verb", listOf("To render obscure, unclear, or unintelligible."), "Legal jargon can obfuscate simple truths."),
        DictionaryEntry("omniscient", "/ɒmˈnɪs.i.ənt/", "adjective", listOf("Knowing everything; having unlimited awareness, as a third-person narrator."), "An omniscient narrator surveys the entire town."),
        DictionaryEntry("onus", "/ˈəʊ.nəs/", "noun", listOf("Used to refer to something that is one's duty or responsibility."), "The onus of proof lay upon the challenger."),
        DictionaryEntry("opulent", "/ˈɒp.jə.lənt/", "adjective", listOf("Ostentatiously rich and luxurious or lavish."), "Gold leaf adorned the opulent reading room."),
        DictionaryEntry("ostensible", "/ɒsˈten.sə.bəl/", "adjective", listOf("Stated or appearing to be true, but not necessarily so."), "His ostensible errand concealed a deeper search."),
        // P
        DictionaryEntry("palimpsest", "/ˈpæl.ɪmp.sest/", "noun", listOf("A manuscript or piece of writing material on which later writing has been superimposed on effaced earlier writing."), "The old city was a palimpsest of vanished empires."),
        DictionaryEntry("panacea", "/ˌpæn.əˈsiː.ə/", "noun", listOf("A solution or remedy for all difficulties or diseases."), "No single reform is a panacea for complex ills."),
        DictionaryEntry("paradox", "/ˈpær.ə.dɒks/", "noun", listOf("A seemingly absurd or self-contradictory statement or proposition that when investigated may prove to be well founded."), "Solitude in a great city is an enduring paradox."),
        DictionaryEntry("pathos", "/ˈpeɪ.θɒs/", "noun", listOf("A quality that evokes pity or sadness."), "The farewell letter is steeped in quiet pathos."),
        DictionaryEntry("pedagogical", "/ˌped.əˈɡɒdʒ.ɪ.kəl/", "adjective", listOf("Relating to teaching or educational methods."), "The treatise blends philosophical depth with pedagogical clarity."),
        DictionaryEntry("penchant", "/ˈpɒ̃.ʃɒ̃/", "noun", listOf("A strong or habitual liking for something or tendency to do something."), "He had a penchant for fountain pens and rainy afternoons."),
        DictionaryEntry("perfunctory", "/pəˈfʌŋk.tər.i/", "adjective", listOf("Carried out with a minimum of effort or reflection."), "She gave a perfunctory nod before returning to her book."),
        DictionaryEntry("pernicious", "/pəˈnɪʃ.əs/", "adjective", listOf("Having a harmful effect, especially in a gradual or subtle way."), "Rumors exerted a pernicious influence on the court."),
        DictionaryEntry("perspicacious", "/ˌpɜː.spɪˈkeɪ.ʃəs/", "adjective", listOf("Having a ready insight into and understanding of things."), "A perspicacious critic spotted the hidden motif immediately."),
        DictionaryEntry("poignant", "/ˈpɔɪ.njənt/", "adjective", listOf("Evoking a keen sense of sadness or regret."), "A poignant reminder of summers long past."),
        DictionaryEntry("pragmatic", "/præɡˈmæt.ɪk/", "adjective", listOf("Dealing with things sensibly and realistically in a way based on practical rather than theoretical considerations."), "A pragmatic plan saved the expedition."),
        DictionaryEntry("prolific", "/prəˈlɪf.ɪk/", "adjective", listOf("Producing much fruit or foliage or many works."), "She was one of the century's most prolific novelists."),
        DictionaryEntry("prologue", "/ˈprəʊ.lɒɡ/", "noun", listOf("A separate introductory section of a literary or musical work."), "The prologue sets the storm ten years before Chapter One."),
        DictionaryEntry("prudent", "/ˈpruː.dənt/", "adjective", listOf("Acting with or showing care and thought for the future."), "A prudent traveler packs extra provisions."),
        // Q
        DictionaryEntry("quagmire", "/ˈkwæɡ.maɪər/", "noun", listOf("A soft boggy area of land; an awkward, complex, or hazardous situation."), "Negotiations sank into a diplomatic quagmire."),
        DictionaryEntry("quixotic", "/kwɪkˈsɒt.ɪk/", "adjective", listOf("Exceedingly idealistic; unrealistic and impractical."), "A quixotic quest to catalog every lost book in the world."),
        DictionaryEntry("quintessential", "/ˌkwɪn.tɪˈsen.ʃəl/", "adjective", listOf("Representing the most perfect or typical example of a quality or class."), "Tea and rain form the quintessential autumn afternoon."),
        // R
        DictionaryEntry("rancor", "/ˈræŋ.kər/", "noun", listOf("Bitterness or resentfulness, especially when long-standing."), "They parted without rancor after decades of rivalry."),
        DictionaryEntry("recalcitrant", "/rɪˈkæl.sɪ.trənt/", "adjective", listOf("Having an obstinately uncooperative attitude toward authority or discipline."), "Even recalcitrant readers fell under the tale's spell."),
        DictionaryEntry("resilient", "/rɪˈzɪl.i.ənt/", "adjective", listOf("Able to withstand or recover quickly from difficult conditions."), "Hope proved astonishingly resilient."),
        DictionaryEntry("reticent", "/ˈret.ɪ.sənt/", "adjective", listOf("Not revealing one's thoughts or feelings readily."), "He remained reticent about his years abroad."),
        DictionaryEntry("reverie", "/ˈrev.ər.i/", "noun", listOf("A state of being pleasantly lost in one's thoughts; a daydream."), "The distant chime broke her quiet reverie."),
        DictionaryEntry("rhetoric", "/ˈret.ər.ɪk/", "noun", listOf("The art of effective or persuasive speaking or writing."), "Classical rhetoric prizes clarity, rhythm, and ethos."),
        // S
        DictionaryEntry("sagacious", "/səˈɡeɪ.ʃəs/", "adjective", listOf("Having or showing keen mental discernment and good judgment; shrewd."), "Sagacious counsel steered the council away from war."),
        DictionaryEntry("salient", "/ˈseɪ.li.ənt/", "adjective", listOf("Most noticeable or important."), "She summarized the three most salient arguments."),
        DictionaryEntry("sanguine", "/ˈsæŋ.ɡwɪn/", "adjective", listOf("Optimistic or positive, especially in an apparently bad or difficult situation."), "Despite delays, the captain remained sanguine."),
        DictionaryEntry("serendipity", "/ˌser.ənˈdɪp.ə.ti/", "noun", listOf("The occurrence and development of events by chance in a happy or beneficial way."), "Finding that out-of-print edition was pure serendipity."),
        DictionaryEntry("soliloquy", "/səˈlɪl.ə.kwi/", "noun", listOf("An act of speaking one's thoughts aloud when by oneself or regardless of any hearers, especially in a play."), "Hamlet's soliloquy probes the weight of hesitation."),
        DictionaryEntry("solitude", "/ˈsɒl.ɪ.tjuːd/", "noun", listOf("The state or situation of being alone, often peacefully."), "Winter snowfall deepened the cabin's solitude."),
        DictionaryEntry("somber", "/ˈsɒm.bər/", "adjective", listOf("Dark or dull in color or tone; gloomy or solemn."), "A somber melody drifted down the stone corridor."),
        DictionaryEntry("stoic", "/ˈstəʊ.ɪk/", "noun / adjective", listOf("A person who can endure pain or hardship without showing their feelings or complaining."), "She faced the verdict with stoic grace."),
        DictionaryEntry("sublime", "/səˈblaɪm/", "adjective", listOf("Of such excellence, grandeur, or beauty as to inspire great admiration or awe."), "Dawn over the alpine ridge was sublime."),
        DictionaryEntry("succinct", "/səkˈsɪŋkt/", "adjective", listOf("Briefly and clearly expressed."), "A succinct summary captured the entire debate."),
        DictionaryEntry("surreptitious", "/ˌsʌr.əpˈtɪʃ.əs/", "adjective", listOf("Kept secret, especially because it would not be approved of."), "He stole a surreptitious glance at the sealed dossier."),
        DictionaryEntry("synthesis", "/ˈsɪn.θə.sɪs/", "noun", listOf("The combination of ideas or components to form a connected whole."), "The final chapter offers a masterly synthesis of earlier themes."),
        // T
        DictionaryEntry("tacit", "/ˈtæs.ɪt/", "adjective", listOf("Understood or implied without being stated."), "A tacit agreement bound the two scholars."),
        DictionaryEntry("taciturn", "/ˈtæs.ɪ.tɜːn/", "adjective", listOf("Reserved or uncommunicative in speech; saying little."), "A taciturn lighthouse keeper who spoke mostly to gulls."),
        DictionaryEntry("tangential", "/tænˈdʒen.ʃəl/", "adjective", listOf("Diverging from a previous course or line; only slightly connected."), "The footnote makes a fascinating tangential observation."),
        DictionaryEntry("tenacious", "/təˈneɪ.ʃəs/", "adjective", listOf("Tending to keep a firm hold of something; persistent and determined."), "Tenacious curiosity drove her research forward."),
        DictionaryEntry("terse", "/tɜːs/", "adjective", listOf("Sparing in the use of words; abrupt."), "His prose is famously terse and unsentimental."),
        DictionaryEntry("timorous", "/ˈtɪm.ər.əs/", "adjective", listOf("Showing or suffering from nervousness, fear, or a lack of confidence."), "A timorous knock echoed at the study door."),
        DictionaryEntry("transient", "/ˈtræn.zi.ənt/", "adjective", listOf("Lasting only for a short time; impermanent."), "Transient clouds shadowed the meadow."),
        // U
        DictionaryEntry("ubiquitous", "/juːˈbɪk.wɪ.təs/", "adjective", listOf("Present, appearing, or found everywhere."), "Pocket notebooks were ubiquitous among nineteenth-century naturalists."),
        DictionaryEntry("umbrage", "/ˈʌm.brɪdʒ/", "noun", listOf("Offense or annoyance."), "He took umbrage at the editor's red ink."),
        DictionaryEntry("unfettered", "/ʌnˈfet.əd/", "adjective", listOf("Unrestrained or uninhibited."), "Imagination runs unfettered across those pages."),
        DictionaryEntry("urbane", "/ɜːˈbeɪn/", "adjective", listOf("Suave, courteous, and refined in manner."), "An urbane essayist with a gift for gentle wit."),
        // V
        DictionaryEntry("vacillate", "/ˈvæs.ɪ.leɪt/", "verb", listOf("To alternate or waver between different opinions or actions; be indecisive."), "He continued to vacillate between sea and shore."),
        DictionaryEntry("venerable", "/ˈven.ər.ə.bəl/", "adjective", listOf("Accorded a great deal of respect, especially because of age, wisdom, or character."), "A venerable oak stood beside the abbey library."),
        DictionaryEntry("verisimilitude", "/ˌver.ɪ.sɪˈmɪl.ɪ.tjuːd/", "noun", listOf("The appearance of being true or real."), "Period street maps gave the novel striking verisimilitude."),
        DictionaryEntry("vernacular", "/vəˈnæk.jə.lər/", "noun / adjective", listOf("The language or dialect spoken by the ordinary people in a particular country or region."), "Writing in the local vernacular brought the characters alive."),
        DictionaryEntry("vignette", "/vɪnˈjet/", "noun", listOf("A brief evocative description, account, or episode."), "Each chapter opens with a jewel-like vignette."),
        DictionaryEntry("voracious", "/vəˈreɪ.ʃəs/", "adjective", listOf("Wanting or devouring great quantities of food; engaging in an activity with great eagerness."), "A voracious reader of history and biography."),
        // W
        DictionaryEntry("wane", "/weɪn/", "verb / noun", listOf("To decrease in vigor, power, or extent; become weaker."), "As daylight began to wane, they lit the brass lamp."),
        DictionaryEntry("whimsical", "/ˈwɪm.zɪ.kəl/", "adjective", listOf("Playfully quaint or fanciful, especially in an appealing and amusing way."), "Whimsical illustrations bordered every chapter heading."),
        DictionaryEntry("wistful", "/ˈwɪst.fəl/", "adjective", listOf("Having or showing a feeling of vague or regretful longing."), "A wistful smile crossed her face as she closed the album."),
        // X
        DictionaryEntry("xenial", "/ˈziː.ni.əl/", "adjective", listOf("Relating to hospitality between host and guest."), "The monastery was famed for its xenial welcome to travelers."),
        // Y
        DictionaryEntry("yearning", "/ˈjɜː.nɪŋ/", "noun / adjective", listOf("A feeling of intense longing for something."), "An unspoken yearning for distant horizons."),
        DictionaryEntry("yore", "/jɔːr/", "noun", listOf("Of long ago or former times (used in 'of yore')."), "Legends of knights and scholars of yore."),
        // Z
        DictionaryEntry("zealous", "/ˈzel.əs/", "adjective", listOf("Having or showing zeal; fervently devoted."), "A zealous archivist cataloged every pamphlet."),
        DictionaryEntry("zenith", "/ˈzen.ɪθ/", "noun", listOf("The time at which something is most powerful or successful; the point in the sky directly above."), "The observatory reached its zenith under her leadership."),
        DictionaryEntry("zephyr", "/ˈzef.ər/", "noun", listOf("A soft gentle breeze."), "A cool zephyr turned the pages on the garden table.")
    ).sortedBy { it.word.lowercase() }

    fun browseOffline(
        letter: Char?,
        query: String,
        vocabVault: List<VocabEntry> = emptyList()
    ): List<DictionaryEntry> = browseOffline(
        letterKey = letter?.toString(),
        query = query,
        language = SupportedLanguage.ENGLISH,
        vocabVault = vocabVault
    )

    fun shouldShowArabicTranslations(
        entry: DictionaryEntry,
        mode: DictionaryLookupMode
    ): Boolean = entry.arabicTranslations.isNotEmpty() && mode == DictionaryLookupMode.EN_TO_AR

    fun browseOfflineForMode(
        mode: DictionaryLookupMode,
        letterKey: String?,
        query: String,
        fallbackLanguage: SupportedLanguage = SupportedLanguage.ENGLISH,
        vocabVault: List<VocabEntry> = emptyList()
    ): List<DictionaryEntry> = when (mode) {
        DictionaryLookupMode.EN_TO_AR -> {
            ArabicLexiconExtras.browseEnglishToArabicOffline(letterKey = letterKey, query = query)
        }
        DictionaryLookupMode.AR_TO_EN -> {
            browseOffline(
                letterKey = letterKey,
                query = query,
                language = SupportedLanguage.ARABIC,
                vocabVault = vocabVault
            ).map { ArabicLexiconExtras.enrichArabicEntry(it, DictionaryLookupMode.AR_TO_EN) }
        }
        DictionaryLookupMode.AR_TO_AR -> {
            browseOffline(
                letterKey = letterKey,
                query = query,
                language = SupportedLanguage.ARABIC,
                vocabVault = vocabVault
            ).map { ArabicLexiconExtras.enrichArabicEntry(it, DictionaryLookupMode.AR_TO_AR) }
        }
        DictionaryLookupMode.AUTO -> {
            browseOffline(
                letterKey = letterKey,
                query = query,
                language = fallbackLanguage,
                vocabVault = vocabVault
            ).map { entry ->
                if (entry.language == SupportedLanguage.ARABIC) {
                    ArabicLexiconExtras.enrichArabicEntry(entry, DictionaryLookupMode.AUTO)
                } else {
                    entry
                }
            }
        }
    }

    fun browseOffline(
        letterKey: String?,
        query: String,
        language: SupportedLanguage? = SupportedLanguage.ENGLISH,
        vocabVault: List<VocabEntry> = emptyList()
    ): List<DictionaryEntry> {
        val vaultEntries = vocabVault
            .filter { it.word.isNotBlank() }
            .map { v ->
                val detected = LanguageDetector.detectWordLanguage(v.word, language ?: SupportedLanguage.ENGLISH)
                DictionaryEntry(
                    word = v.word.trim(),
                    partOfSpeech = "saved word",
                    definitions = listOf(
                        v.note.takeIf { it.isNotBlank() } ?: "Saved from \"${v.bookTitle}\" in your Vocab Vault."
                    ),
                    sourceLabel = "Vocab Vault",
                    language = detected
                )
            }

        val combined = LinkedHashMap<String, DictionaryEntry>()
        vaultEntries.forEach { entry ->
            if (language == null || entry.language == language) {
                combined["${entry.language.code}_${entry.word.lowercase()}"] = entry
            }
        }
        val baseLexicon = when (language) {
            null -> offlineLexicon + MultilingualDictionaryCatalog.allNonEnglishEntries
            SupportedLanguage.ENGLISH -> offlineLexicon
            else -> MultilingualDictionaryCatalog.entriesFor(language)
        }
        baseLexicon.forEach { entry ->
            combined.putIfAbsent("${entry.language.code}_${entry.word.lowercase()}", entry)
        }

        val cleanKey = letterKey?.trim().orEmpty()
        val keyFiltered = if (cleanKey.isEmpty()) {
            combined.values.toList()
        } else {
            val normKey = LanguageDetector.normalizeForSearch(cleanKey, language)
            combined.values.filter { entry ->
                val normWord = LanguageDetector.normalizeForSearch(entry.word, entry.language)
                normWord.startsWith(normKey, ignoreCase = true)
            }
        }

        val rawQuery = LanguageDetector.normalizeUnicode(query).trim()
        if (rawQuery.isBlank()) {
            return keyFiltered.sortedBy { it.word.lowercase() }
        }

        val qLower = rawQuery.lowercase()
        val queryLang = language ?: LanguageDetector.detectWordLanguage(rawQuery, SupportedLanguage.ENGLISH)
        val stems = stemCandidates(rawQuery, queryLang)

        return keyFiltered
            .filter { entry ->
                val entryNorm = LanguageDetector.normalizeForSearch(entry.word, entry.language)
                val queryNorm = LanguageDetector.normalizeForSearch(rawQuery, entry.language)
                entry.word.lowercase().contains(qLower) ||
                    entryNorm.contains(queryNorm) ||
                    stems.any { stem -> entryNorm == stem || entryNorm.startsWith(stem) } ||
                    entry.englishTranslations.any { it.lowercase().contains(qLower) } ||
                    entry.definitions.any {
                        it.lowercase().contains(qLower) ||
                            LanguageDetector.normalizeForSearch(it, entry.language).contains(queryNorm)
                    }
            }
            .sortedWith(
                compareByDescending<DictionaryEntry> {
                    val norm = LanguageDetector.normalizeForSearch(it.word, it.language)
                    it.word.equals(rawQuery, ignoreCase = true) || norm in stems
                }
                    .thenByDescending {
                        LanguageDetector.normalizeForSearch(it.word, it.language)
                            .startsWith(LanguageDetector.normalizeForSearch(rawQuery, it.language))
                    }
                    .thenByDescending {
                        it.englishTranslations.any { tr -> tr.equals(rawQuery, ignoreCase = true) }
                    }
                    .thenBy { it.word.lowercase() }
            )
    }

    internal fun stemCandidates(rawWord: String, language: SupportedLanguage = SupportedLanguage.ENGLISH): List<String> {
        val norm = LanguageDetector.normalizeForSearch(rawWord, language)
        if (norm.isEmpty()) return emptyList()
        val out = LinkedHashSet<String>()
        out += norm

        if (language == SupportedLanguage.ARABIC || rawWord.any { LanguageDetector.isArabicChar(it) }) {
            val stripped = LanguageDetector.stripArabicDiacriticsAndNormalize(rawWord)
            out += stripped
            val prefixes = listOf("وال", "بال", "كال", "فال", "لل", "ال", "و", "ف", "ب", "ل", "ك", "س")
            val suffixes = listOf("هما", "كما", "كم", "هم", "هن", "نا", "ها", "ون", "ين", "ات", "ان", "تي", "ه", "ك", "ي")
            for (pre in prefixes) {
                if (stripped.startsWith(pre) && stripped.length - pre.length >= 2) {
                    val noPre = stripped.removePrefix(pre)
                    out += noPre
                    for (suf in suffixes) {
                        if (noPre.endsWith(suf) && noPre.length - suf.length >= 2) {
                            out += noPre.removeSuffix(suf)
                        }
                    }
                }
            }
            for (suf in suffixes) {
                if (stripped.endsWith(suf) && stripped.length - suf.length >= 2) {
                    out += stripped.removeSuffix(suf)
                }
            }
            return out.toList()
        }

        if (norm.length >= 4) {
            val suffixes = when (language) {
                SupportedLanguage.SPANISH, SupportedLanguage.PORTUGUESE, SupportedLanguage.ITALIAN ->
                    listOf("aciones", "amientos", "mente", "ando", "iendo", "endo", "es", "as", "os", "s", "a", "o", "e")
                SupportedLanguage.FRENCH ->
                    listOf("ement", "ations", "ation", "aient", "ent", "ant", "ées", "ée", "es", "s")
                SupportedLanguage.GERMAN ->
                    listOf("ungen", "heiten", "keiten", "lich", "isch", "ung", "en", "er", "es", "em", "te", "n", "e", "s")
                SupportedLanguage.TURKISH ->
                    listOf("leri", "ları", "ler", "lar", "den", "dan", "ten", "tan", "de", "da", "im", "in", "si", "i")
                else ->
                    listOf("ing", "ed", "ly", "es", "s", "ness", "ment", "ful", "less", "ous", "able")
            }
            for (suf in suffixes) {
                if (norm.endsWith(suf) && norm.length - suf.length >= 3) {
                    val base = norm.removeSuffix(suf)
                    out += base
                    if (language == SupportedLanguage.ENGLISH) {
                        out += "${base}e"
                    }
                }
            }
        }
        return out.toList()
    }

    suspend fun lookupOnline(word: String): Result<DictionaryEntry> {
        val detected = LanguageDetector.detectWordLanguage(word, SupportedLanguage.ENGLISH)
        return lookupOnline(word, detected)
    }

    suspend fun lookupOnline(
        word: String,
        language: SupportedLanguage
    ): Result<DictionaryEntry> = withContext(Dispatchers.IO) {
        val clean = LanguageDetector.normalizeUnicode(word).trim()
        if (clean.isBlank()) {
            return@withContext Result.failure(IllegalArgumentException("Enter a word to look up."))
        }
        val effectiveLanguage = LanguageDetector.detectWordLanguage(clean, language)

        try {
            if (effectiveLanguage == SupportedLanguage.ENGLISH) {
                val lower = clean.lowercase()
                val dictApiEntry = fetchDictionaryApiEntry(lower, "en", SupportedLanguage.ENGLISH)
                if (dictApiEntry != null) {
                    return@withContext Result.success(dictApiEntry)
                }
                val wiktionaryEntry = fetchEnglishWiktionaryDefinition(lower, SupportedLanguage.ENGLISH)
                if (wiktionaryEntry != null) {
                    return@withContext Result.success(wiktionaryEntry)
                }
                return@withContext Result.failure(NoSuchElementException("No online dictionary entry found for \"$clean\"."))
            }

            // Build lookup word variants (e.g., Arabic stripped of diacritics and leading "ال")
            val candidates = LinkedHashSet<String>()
            candidates += clean
            if (effectiveLanguage == SupportedLanguage.ARABIC) {
                val noMarks = LanguageDetector.stripArabicDiacriticsOnly(clean)
                candidates += noMarks
                if (noMarks.startsWith("ال") && noMarks.length > 3) {
                    candidates += noMarks.removePrefix("ال")
                }
            } else {
                candidates += clean.lowercase()
            }

            var wiktionaryEnglishEntry: DictionaryEntry? = null
            var wiktionaryArabicEntry: DictionaryEntry? = null
            var nativeDictEntry: DictionaryEntry? = null

            for (candidate in candidates) {
                if (wiktionaryEnglishEntry == null) {
                    wiktionaryEnglishEntry = fetchEnglishWiktionaryDefinition(candidate, effectiveLanguage)
                }
                if (effectiveLanguage == SupportedLanguage.ARABIC && wiktionaryArabicEntry == null) {
                    wiktionaryArabicEntry = fetchArabicWiktionaryDefinition(candidate)
                }
                if (nativeDictEntry == null) {
                    nativeDictEntry = fetchDictionaryApiEntry(
                        queryWord = candidate,
                        langCode = effectiveLanguage.dictionaryLangCode,
                        language = effectiveLanguage
                    )
                }
                if (wiktionaryEnglishEntry != null && (nativeDictEntry != null || wiktionaryArabicEntry != null)) break
            }

            val merged = mergeMultilingualResults(
                queryWord = clean,
                language = effectiveLanguage,
                nativeEntry = nativeDictEntry ?: wiktionaryArabicEntry,
                englishWiktionaryEntry = wiktionaryEnglishEntry
            )
            if (merged != null) {
                val enriched = if (effectiveLanguage == SupportedLanguage.ARABIC) {
                    ArabicLexiconExtras.enrichArabicEntry(merged, DictionaryLookupMode.AUTO)
                } else merged
                Result.success(enriched)
            } else {
                Result.failure(
                    NoSuchElementException("No online dictionary entry found for \"$clean\" (${effectiveLanguage.displayName}).")
                )
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    private fun mergeMultilingualResults(
        queryWord: String,
        language: SupportedLanguage,
        nativeEntry: DictionaryEntry?,
        englishWiktionaryEntry: DictionaryEntry?
    ): DictionaryEntry? {
        if (nativeEntry == null && englishWiktionaryEntry == null) return null
        val enTranslations = englishWiktionaryEntry?.englishTranslations
            ?.ifEmpty { englishWiktionaryEntry.definitions }
            .orEmpty()
        val nativeDefs = nativeEntry?.definitions.orEmpty()
        val finalDefs = if (nativeDefs.isNotEmpty()) nativeDefs else enTranslations
        return DictionaryEntry(
            word = nativeEntry?.word ?: englishWiktionaryEntry?.word ?: queryWord,
            phonetic = nativeEntry?.phonetic?.ifBlank { englishWiktionaryEntry?.phonetic.orEmpty() }
                ?: englishWiktionaryEntry?.phonetic.orEmpty(),
            partOfSpeech = nativeEntry?.partOfSpeech?.ifBlank { englishWiktionaryEntry?.partOfSpeech.orEmpty() }
                ?: englishWiktionaryEntry?.partOfSpeech.orEmpty(),
            definitions = finalDefs,
            example = nativeEntry?.example ?: englishWiktionaryEntry?.example,
            synonyms = (nativeEntry?.synonyms.orEmpty() + englishWiktionaryEntry?.synonyms.orEmpty()).distinct().take(6),
            sourceLabel = when {
                nativeEntry != null && englishWiktionaryEntry != null -> "${language.displayName} + → English"
                englishWiktionaryEntry != null -> "${language.displayName} → English (Wiktionary)"
                else -> "${language.displayName} Dictionary"
            },
            articleUrl = englishWiktionaryEntry?.articleUrl ?: nativeEntry?.articleUrl,
            language = language,
            englishTranslations = enTranslations
        )
    }

    private fun fetchDictionaryApiEntry(
        queryWord: String,
        langCode: String,
        language: SupportedLanguage
    ): DictionaryEntry? {
        val encoded = URLEncoder.encode(queryWord, "UTF-8")
        val url = URL("https://api.dictionaryapi.dev/api/v2/entries/$langCode/$encoded")
        var conn: HttpURLConnection? = null
        return try {
            conn = (url.openConnection() as HttpURLConnection).apply {
                requestMethod = "GET"
                connectTimeout = 6500
                readTimeout = 6500
                setRequestProperty("Accept", "application/json")
            }
            if (conn.responseCode !in 200..299) return null
            val body = conn.inputStream.bufferedReader().use { it.readText() }
            parseDictionaryApiResponse(queryWord, body, language)
        } catch (_: Exception) {
            null
        } finally {
            conn?.disconnect()
        }
    }

    private fun fetchEnglishWiktionaryDefinition(
        queryWord: String,
        language: SupportedLanguage
    ): DictionaryEntry? {
        val encodedSlug = URLEncoder.encode(queryWord, "UTF-8").replace("+", "%20")
        val url = URL("https://en.wiktionary.org/api/rest_v1/page/definition/$encodedSlug")
        var conn: HttpURLConnection? = null
        return try {
            conn = (url.openConnection() as HttpURLConnection).apply {
                requestMethod = "GET"
                instanceFollowRedirects = true
                connectTimeout = 6500
                readTimeout = 6500
                setRequestProperty("Accept", "application/json")
                setRequestProperty("User-Agent", "MarginaliaReader/1.0 (Android e-reader dictionary)")
            }
            if (conn.responseCode !in 200..299) return null
            val body = conn.inputStream.bufferedReader().use { it.readText() }
            parseWiktionaryDefinitionResponse(queryWord, body, language)
        } catch (_: Exception) {
            null
        } finally {
            conn?.disconnect()
        }
    }

    suspend fun lookupArabicWiktionary(word: String): Result<DictionaryEntry> = withContext(Dispatchers.IO) {
        val clean = LanguageDetector.normalizeUnicode(word).trim()
        if (clean.isBlank()) {
            return@withContext Result.failure(IllegalArgumentException("Enter an Arabic word to look up."))
        }
        val candidates = LinkedHashSet<String>()
        candidates += clean
        val noMarks = LanguageDetector.stripArabicDiacriticsOnly(clean)
        candidates += noMarks
        if (noMarks.startsWith("ال") && noMarks.length > 3) {
            candidates += noMarks.removePrefix("ال")
        }
        for (candidate in candidates) {
            val found = fetchArabicWiktionaryDefinition(candidate)
            if (found != null) {
                return@withContext Result.success(
                    ArabicLexiconExtras.enrichArabicEntry(found, DictionaryLookupMode.AR_TO_AR)
                )
            }
        }
        Result.failure(NoSuchElementException("No Arabic dictionary entry found for \"$clean\"."))
    }

    private fun fetchArabicWiktionaryDefinition(queryWord: String): DictionaryEntry? {
        val encodedSlug = URLEncoder.encode(queryWord, "UTF-8").replace("+", "%20")
        val url = URL("https://ar.wiktionary.org/api/rest_v1/page/definition/$encodedSlug")
        var conn: HttpURLConnection? = null
        return try {
            conn = (url.openConnection() as HttpURLConnection).apply {
                requestMethod = "GET"
                instanceFollowRedirects = true
                connectTimeout = 6500
                readTimeout = 6500
                setRequestProperty("Accept", "application/json")
                setRequestProperty("User-Agent", "MarginaliaReader/1.0 (Android e-reader dictionary)")
            }
            if (conn.responseCode !in 200..299) return null
            val body = conn.inputStream.bufferedReader().use { it.readText() }
            parseArabicWiktionaryResponse(queryWord, body)
        } catch (_: Exception) {
            null
        } finally {
            conn?.disconnect()
        }
    }

    internal fun parseArabicWiktionaryResponse(queryWord: String, jsonBody: String): DictionaryEntry? {
        val root = JSONObject(jsonBody)
        val sections = root.optJSONArray("ar") ?: return null
        val defs = mutableListOf<String>()
        var firstPos = ""
        var firstExample: String? = null
        for (i in 0 until sections.length()) {
            val sec = sections.optJSONObject(i) ?: continue
            val pos = sec.optString("partOfSpeech", "").trim()
            if (firstPos.isBlank() && pos.isNotBlank()) firstPos = pos
            val defArr = sec.optJSONArray("definitions") ?: continue
            for (d in 0 until defArr.length()) {
                val dObj = defArr.optJSONObject(d) ?: continue
                val cleanDef = stripHtmlTags(dObj.optString("definition", ""))
                if (cleanDef.isNotBlank() && defs.size < 4) {
                    defs += cleanDef
                }
                if (firstExample == null) {
                    val exArr = dObj.optJSONArray("examples")
                    if (exArr != null && exArr.length() > 0) {
                        val ex = stripHtmlTags(exArr.optString(0, ""))
                        if (ex.isNotBlank()) firstExample = ex
                    }
                }
            }
        }
        if (defs.isEmpty()) return null
        return DictionaryEntry(
            word = queryWord,
            partOfSpeech = firstPos,
            definitions = defs,
            example = firstExample,
            sourceLabel = "ويكاموس العربي",
            articleUrl = "https://ar.m.wiktionary.org/wiki/${URLEncoder.encode(queryWord, "UTF-8")}",
            language = SupportedLanguage.ARABIC,
            lookupMode = DictionaryLookupMode.AR_TO_AR
        )
    }

    internal fun parseWiktionaryDefinitionResponse(
        queryWord: String,
        jsonBody: String,
        targetLanguage: SupportedLanguage
    ): DictionaryEntry? {
        val root = JSONObject(jsonBody)
        val sections = root.optJSONArray(targetLanguage.code)
            ?: root.optJSONArray(targetLanguage.wiktionaryCode)
            ?: (if (targetLanguage == SupportedLanguage.ENGLISH) root.optJSONArray("en") else null)
            ?: return null

        val defs = mutableListOf<String>()
        var firstPos = ""
        var firstExample: String? = null

        for (i in 0 until sections.length()) {
            val sec = sections.optJSONObject(i) ?: continue
            val pos = sec.optString("partOfSpeech", "").trim()
            if (firstPos.isBlank() && pos.isNotBlank()) firstPos = pos
            val defArray = sec.optJSONArray("definitions") ?: continue
            for (d in 0 until defArray.length()) {
                val dObj = defArray.optJSONObject(d) ?: continue
                val cleanDef = stripHtmlTags(dObj.optString("definition", ""))
                if (cleanDef.isNotBlank() && defs.size < 4) {
                    val prefix = if (pos.isNotBlank() && i > 0) "[$pos] " else ""
                    defs += "$prefix$cleanDef"
                }
                if (firstExample == null) {
                    val examplesArr = dObj.optJSONArray("examples")
                    if (examplesArr != null && examplesArr.length() > 0) {
                        val ex = stripHtmlTags(examplesArr.optString(0, ""))
                        if (ex.isNotBlank()) firstExample = ex
                    }
                }
            }
        }

        if (defs.isEmpty()) return null
        val enList = if (targetLanguage == SupportedLanguage.ENGLISH) emptyList() else defs
        return DictionaryEntry(
            word = queryWord,
            partOfSpeech = firstPos,
            definitions = defs,
            example = firstExample,
            sourceLabel = if (targetLanguage == SupportedLanguage.ENGLISH) {
                "Wiktionary"
            } else {
                "${targetLanguage.displayName} → English (Wiktionary)"
            },
            articleUrl = "https://en.m.wiktionary.org/wiki/${URLEncoder.encode(queryWord, "UTF-8")}",
            language = targetLanguage,
            englishTranslations = enList
        )
    }

    internal fun stripHtmlTags(raw: String): String {
        if (raw.isBlank()) return ""
        return raw
            .replace(Regex("<[^>]+>"), " ")
            .replace("&amp;", "&")
            .replace("&lt;", "<")
            .replace("&gt;", ">")
            .replace("&quot;", "\"")
            .replace("&#39;", "'")
            .replace("&nbsp;", " ")
            .replace(Regex("\\s+"), " ")
            .trim()
    }

    internal fun parseDictionaryApiResponse(
        queryWord: String,
        jsonBody: String,
        language: SupportedLanguage = SupportedLanguage.ENGLISH
    ): DictionaryEntry? {
        val arr = JSONArray(jsonBody)
        if (arr.length() == 0) return null
        val first = arr.getJSONObject(0)
        val wordText = first.optString("word", queryWord).ifBlank { queryWord }
        var phonetic = first.optString("phonetic", "")
        if (phonetic.isBlank()) {
            val phonetics = first.optJSONArray("phonetics")
            if (phonetics != null) {
                for (i in 0 until phonetics.length()) {
                    val pText = phonetics.optJSONObject(i)?.optString("text").orEmpty()
                    if (pText.isNotBlank()) {
                        phonetic = pText
                        break
                    }
                }
            }
        }

        val defs = mutableListOf<String>()
        val syns = mutableListOf<String>()
        var firstPos = ""
        var firstExample: String? = null

        val meanings = first.optJSONArray("meanings")
        if (meanings != null) {
            for (mIdx in 0 until meanings.length()) {
                val meaning = meanings.optJSONObject(mIdx) ?: continue
                val pos = meaning.optString("partOfSpeech", "")
                if (firstPos.isBlank() && pos.isNotBlank()) firstPos = pos

                val mSyns = meaning.optJSONArray("synonyms")
                if (mSyns != null) {
                    for (sIdx in 0 until mSyns.length()) {
                        val s = mSyns.optString(sIdx)
                        if (s.isNotBlank()) syns += s
                    }
                }

                val definitions = meaning.optJSONArray("definitions") ?: continue
                for (dIdx in 0 until definitions.length()) {
                    val dObj = definitions.optJSONObject(dIdx) ?: continue
                    val defText = dObj.optString("definition", "")
                    if (defText.isNotBlank() && defs.size < 4) {
                        val prefix = if (pos.isNotBlank() && mIdx > 0) "[$pos] " else ""
                        defs += "$prefix$defText"
                    }
                    if (firstExample == null) {
                        val ex = dObj.optString("example", "")
                        if (ex.isNotBlank()) firstExample = ex
                    }
                }
            }
        }

        if (defs.isEmpty()) return null
        return DictionaryEntry(
            word = wordText,
            phonetic = phonetic,
            partOfSpeech = firstPos,
            definitions = defs,
            example = firstExample,
            synonyms = syns.distinct().take(6),
            sourceLabel = if (language == SupportedLanguage.ENGLISH) {
                "Online Dictionary"
            } else {
                "${language.displayName} Dictionary"
            },
            language = language
        )
    }

    suspend fun lookupWikipedia(term: String): Result<DictionaryEntry> {
        val detected = LanguageDetector.detectWordLanguage(term, SupportedLanguage.ENGLISH)
        return lookupWikipedia(term, detected)
    }

    suspend fun lookupWikipedia(
        term: String,
        language: SupportedLanguage
    ): Result<DictionaryEntry> = withContext(Dispatchers.IO) {
        val clean = LanguageDetector.normalizeUnicode(term).trim()
        if (clean.isBlank()) {
            return@withContext Result.failure(IllegalArgumentException("Enter a word or topic to search Wikipedia."))
        }
        val effectiveLang = LanguageDetector.detectWordLanguage(clean, language)
        try {
            val langCodesToTry = if (effectiveLang == SupportedLanguage.ENGLISH) {
                listOf("en" to SupportedLanguage.ENGLISH)
            } else {
                listOf(effectiveLang.wikipediaCode to effectiveLang, "en" to SupportedLanguage.ENGLISH)
            }

            for ((wikiCode, entryLang) in langCodesToTry) {
                val formatted = clean.replace(Regex("\\s+"), "_")
                val direct = fetchWikipediaSummaryJson(formatted, wikiCode)
                val parsedDirect = direct?.let { parseWikipediaSummaryResponse(clean, it, entryLang, wikiCode) }
                if (parsedDirect != null) {
                    return@withContext Result.success(parsedDirect)
                }

                val resolvedTitle = searchWikipediaTitle(clean, wikiCode)
                if (!resolvedTitle.isNullOrBlank()) {
                    val resolvedFormatted = resolvedTitle.replace(' ', '_')
                    val resolvedJson = fetchWikipediaSummaryJson(resolvedFormatted, wikiCode)
                    val parsedResolved = resolvedJson?.let { parseWikipediaSummaryResponse(clean, it, entryLang, wikiCode) }
                    if (parsedResolved != null) {
                        return@withContext Result.success(parsedResolved)
                    }
                }
            }

            Result.failure(NoSuchElementException("No Wikipedia article found for \"$clean\"."))
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    private fun fetchWikipediaSummaryJson(slug: String, wikiLangCode: String = "en"): String? {
        val encodedSlug = URLEncoder.encode(slug, "UTF-8").replace("+", "%20")
        val url = URL("https://$wikiLangCode.wikipedia.org/api/rest_v1/page/summary/$encodedSlug")
        var conn: HttpURLConnection? = null
        return try {
            conn = (url.openConnection() as HttpURLConnection).apply {
                requestMethod = "GET"
                instanceFollowRedirects = true
                connectTimeout = 7000
                readTimeout = 7000
                setRequestProperty("Accept", "application/json")
                setRequestProperty("User-Agent", "MarginaliaReader/1.0 (Android e-reader dictionary)")
            }
            if (conn.responseCode in 200..299) {
                conn.inputStream.bufferedReader().use { it.readText() }
            } else {
                null
            }
        } finally {
            conn?.disconnect()
        }
    }

    private fun searchWikipediaTitle(query: String, wikiLangCode: String = "en"): String? {
        val encoded = URLEncoder.encode(query, "UTF-8")
        val url = URL("https://$wikiLangCode.wikipedia.org/w/api.php?action=opensearch&search=$encoded&limit=1&namespace=0&format=json")
        var conn: HttpURLConnection? = null
        return try {
            conn = (url.openConnection() as HttpURLConnection).apply {
                requestMethod = "GET"
                connectTimeout = 7000
                readTimeout = 7000
                setRequestProperty("Accept", "application/json")
                setRequestProperty("User-Agent", "MarginaliaReader/1.0 (Android e-reader dictionary)")
            }
            if (conn.responseCode !in 200..299) return null
            val body = conn.inputStream.bufferedReader().use { it.readText() }
            val outer = JSONArray(body)
            if (outer.length() < 2) return null
            val titles = outer.optJSONArray(1) ?: return null
            titles.optString(0).takeIf { it.isNotBlank() }
        } finally {
            conn?.disconnect()
        }
    }

    internal fun parseWikipediaSummaryResponse(
        fallbackWord: String,
        jsonBody: String,
        language: SupportedLanguage = SupportedLanguage.ENGLISH,
        wikiLangCode: String = "en"
    ): DictionaryEntry? {
        val obj = JSONObject(jsonBody)
        val extract = obj.optString("extract", "").trim()
        if (extract.isBlank()) return null
        val title = obj.optString("title", fallbackWord).ifBlank { fallbackWord }
        val description = obj.optString("description", "").trim()
        val articleUrl = obj.optJSONObject("content_urls")
            ?.optJSONObject("desktop")
            ?.optString("page")
            ?.takeIf { it.isNotBlank() }
            ?: obj.optJSONObject("content_urls")
                ?.optJSONObject("mobile")
                ?.optString("page")
                ?.takeIf { it.isNotBlank() }
            ?: "https://$wikiLangCode.wikipedia.org/wiki/${URLEncoder.encode(title.replace(' ', '_'), "UTF-8")}"

        return DictionaryEntry(
            word = title,
            partOfSpeech = description,
            definitions = listOf(extract),
            sourceLabel = if (wikiLangCode == "en") "Wikipedia" else "${language.displayName} Wikipedia",
            articleUrl = articleUrl,
            language = language
        )
    }
}
