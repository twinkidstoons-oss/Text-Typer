package com.example.domain.curriculum

import com.example.domain.model.Chapter
import com.example.domain.model.ChapterType
import com.example.domain.model.FingerZone
import com.example.domain.model.Lesson
import kotlin.random.Random

object CurriculumValidator {
    /**
     * Validates that every character in [text] is strictly contained in [allowedChars].
     */
    fun isExerciseValid(text: String, allowedChars: Set<Char>): Boolean {
        if (text.isBlank()) return false
        return text.all { it in allowedChars }
    }

    /**
     * Finds any disallowed characters present in [text].
     */
    fun findDisallowedChars(text: String, allowedChars: Set<Char>): Set<Char> {
        return text.filter { it !in allowedChars }.toSet()
    }

    /**
     * Ensures an exercise only contains whitelisted characters before displaying.
     */
    fun validatedExercise(text: String, allowedChars: Set<Char>): String {
        val disallowed = findDisallowedChars(text, allowedChars)
        require(disallowed.isEmpty()) {
            "Exercise contains unlearned characters: $disallowed"
        }
        return text
    }

    fun fingerForChar(ch: Char): FingerZone {
        return when (ch.lowercaseChar()) {
            'q', 'a', 'z', '1', '!' -> FingerZone.LEFT_PINKY
            'w', 's', 'x', '2', '@' -> FingerZone.LEFT_RING
            'e', 'd', 'c', '3', '#' -> FingerZone.LEFT_MIDDLE
            'r', 'f', 'v', 't', 'g', 'b', '4', '5', '$', '%' -> FingerZone.LEFT_INDEX
            ' ' -> FingerZone.THUMB
            'y', 'h', 'n', 'u', 'j', 'm', '6', '7', '^', '&' -> FingerZone.RIGHT_INDEX
            'i', 'k', ',', '8', '*' -> FingerZone.RIGHT_MIDDLE
            'o', 'l', '.', '9', '(' -> FingerZone.RIGHT_RING
            else -> FingerZone.RIGHT_PINKY
        }
    }
}

object TypingCurriculum {

    private val lesson1Chars = setOf('a', 's', 'd', 'f', 'j', 'k', 'l', ';', ' ')
    private val lesson2New = setOf('g', 'h')
    private val lesson2Chars = lesson1Chars + lesson2New

    private val lesson3New = setOf('q', 'w', 'e', 'r', 't')
    private val lesson3Chars = lesson2Chars + lesson3New

    private val lesson4New = setOf('y', 'u', 'i', 'o', 'p')
    private val lesson4Chars = lesson3Chars + lesson4New

    private val lesson5New = setOf('z', 'x', 'c', 'v', 'b', 'n', 'm', ',', '.')
    private val lesson5Chars = lesson4Chars + lesson5New

    private val lesson6New = ('A'..'Z').toSet() + setOf('?', '!', '\'')
    private val lesson6Chars = lesson5Chars + lesson6New

    private val lesson7New = ('0'..'9').toSet() + setOf(
        '@', '#', '$', '%', '&', '*', '(', ')', '-', '_', '+', '=', '/', ':', '"'
    )
    private val lesson7Chars = lesson6Chars + lesson7New

    private val lesson8New = setOf('[', ']', '{', '}', '<', '>')
    private val lesson8Chars = lesson7Chars + lesson8New

    val lessons: List<Lesson> = listOf(
        Lesson(
            id = 1,
            order = 1,
            title = "Home Row (ASDF JKL;)",
            subtitle = "Build muscle memory on the center anchor keys",
            badge = "Foundation",
            newlyIntroducedChars = setOf('a', 's', 'd', 'f', 'j', 'k', 'l', ';'),
            allowedChars = lesson1Chars,
            chapters = listOf(
                Chapter(
                    lessonId = 1,
                    chapterIndex = 1,
                    type = ChapterType.INTRODUCTION,
                    title = "Finger Placement Introduction",
                    subtitle = "Anchor your fingers on A S D F and J K L ;",
                    targetWpm = 12,
                    introTips = listOf(
                        "Place your left fingers gently on A (pinky), S (ring), D (middle), and F (index).",
                        "Feel the small tactile bumps on F and J with your index fingers so you never need to look down.",
                        "Rest your right fingers on J (index), K (middle), L (ring), and ; (pinky).",
                        "Keep both thumbs hovering over the Spacebar—tap Space smoothly with your dominant thumb.",
                        "Sit upright with relaxed wrists hovering just above the keys."
                    ),
                    fingerGuideKeys = listOf('a', 's', 'd', 'f', ' ', 'j', 'k', 'l', ';'),
                    exercises = listOf("asdf jkl; fjdk slaf")
                ),
                Chapter(
                    lessonId = 1,
                    chapterIndex = 2,
                    type = ChapterType.BASIC_LETTERS,
                    title = "Basic Letters",
                    subtitle = "Simple alternating home row sequences",
                    targetWpm = 15,
                    exercises = listOf(
                        "asdf jkl; asdf jkl;",
                        "aa ss dd ff jj kk ll ;;",
                        "asdf ;lkj fdsa jkl;"
                    )
                ),
                Chapter(
                    lessonId = 1,
                    chapterIndex = 3,
                    type = ChapterType.MORE_LETTERS,
                    title = "More Letters",
                    subtitle = "Cross-hand rhythms and tricky combinations",
                    targetWpm = 18,
                    exercises = listOf(
                        "fjdk slaf jfkd lsa;",
                        "aksl dfj; slfj dk;a",
                        "fjds klas dfjk ;als"
                    )
                ),
                Chapter(
                    lessonId = 1,
                    chapterIndex = 4,
                    type = ChapterType.WORDS,
                    title = "Words",
                    subtitle = "Real words made only from ASDF JKL;",
                    targetWpm = 20,
                    exercises = listOf(
                        "dad sad lad add all",
                        "fall ask alas salad flask",
                        "lass fad dad; ask; fall;"
                    )
                ),
                Chapter(
                    lessonId = 1,
                    chapterIndex = 5,
                    type = ChapterType.SENTENCES,
                    title = "Sentences",
                    subtitle = "Structured home-row phrases with semicolon pauses",
                    targetWpm = 22,
                    exercises = listOf(
                        "a sad dad; ask a lad;",
                        "dad adds a salad; all lads fall;",
                        "a lass asks dad; alas a flask;"
                    )
                )
            )
        ),
        Lesson(
            id = 2,
            order = 2,
            title = "Home Row Reach (G & H)",
            subtitle = "Stretch your index fingers cleanly to G and H",
            badge = "Core",
            newlyIntroducedChars = lesson2New,
            allowedChars = lesson2Chars,
            chapters = listOf(
                Chapter(
                    lessonId = 2,
                    chapterIndex = 1,
                    type = ChapterType.INTRODUCTION,
                    title = "Center Reach Introduction",
                    subtitle = "Move index fingers inward from F to G and J to H",
                    targetWpm = 15,
                    introTips = listOf(
                        "Your left index finger reaches right from F to tap G, then immediately returns to F.",
                        "Your right index finger reaches left from J to tap H, then returns to J.",
                        "Avoid shifting your whole hand—only the index finger extends slightly.",
                        "Keep your pinky and ring fingers anchored lightly on A, S, L, and ;."
                    ),
                    fingerGuideKeys = listOf('f', 'g', 'h', 'j'),
                    exercises = listOf("fgf jhj fghj")
                ),
                Chapter(
                    lessonId = 2,
                    chapterIndex = 2,
                    type = ChapterType.BASIC_LETTERS,
                    title = "Basic Letters",
                    subtitle = "Index reach drills with F-G and J-H",
                    targetWpm = 18,
                    exercises = listOf(
                        "fgf jhj fgjh jhgf",
                        "gg hh fg jh fghj",
                        "asdfg hjkl; gf hj"
                    )
                ),
                Chapter(
                    lessonId = 2,
                    chapterIndex = 3,
                    type = ChapterType.MORE_LETTERS,
                    title = "More Letters",
                    subtitle = "Balanced left-right center transitions",
                    targetWpm = 20,
                    exercises = listOf(
                        "ghas dfgh hjkl fghj",
                        "gash hagl fjdk slgh",
                        "hgf dsa jhg fda"
                    )
                ),
                Chapter(
                    lessonId = 2,
                    chapterIndex = 4,
                    type = ChapterType.WORDS,
                    title = "Words",
                    subtitle = "Expand your vocabulary with G and H",
                    targetWpm = 22,
                    exercises = listOf(
                        "had has half glad flash",
                        "dash hash gash shall hall",
                        "gall flag shag hag lag"
                    )
                ),
                Chapter(
                    lessonId = 2,
                    chapterIndex = 5,
                    type = ChapterType.SENTENCES,
                    title = "Sentences",
                    subtitle = "Smooth full-home-row sentences",
                    targetWpm = 24,
                    exercises = listOf(
                        "a glad lad had a dash;",
                        "dad has half a salad;",
                        "shall a flash fall; dad has a flag;"
                    )
                )
            )
        ),
        Lesson(
            id = 3,
            order = 3,
            title = "Top Row Left (Q W E R T)",
            subtitle = "Master upper-left reaches while returning to home row",
            badge = "Top Row",
            newlyIntroducedChars = lesson3New,
            allowedChars = lesson3Chars,
            chapters = listOf(
                Chapter(
                    lessonId = 3,
                    chapterIndex = 1,
                    type = ChapterType.INTRODUCTION,
                    title = "Top Row Left Introduction",
                    subtitle = "Map Q, W, E, R, and T to your left hand fingers",
                    targetWpm = 18,
                    introTips = listOf(
                        "Left pinky reaches up from A to Q.",
                        "Left ring finger reaches up from S to W.",
                        "Left middle finger reaches up from D to E.",
                        "Left index finger covers both R (straight up from F) and T (up and right).",
                        "Always snap each finger back to the home row after every keystroke."
                    ),
                    fingerGuideKeys = listOf('q', 'w', 'e', 'r', 't'),
                    exercises = listOf("aq sw de fr ft")
                ),
                Chapter(
                    lessonId = 3,
                    chapterIndex = 2,
                    type = ChapterType.BASIC_LETTERS,
                    title = "Basic Letters",
                    subtitle = "Home-to-top anchor drills",
                    targetWpm = 20,
                    exercises = listOf(
                        "qa ws ed rf tf",
                        "qwer wert qwert trewq",
                        "aq sw de fr gt"
                    )
                ),
                Chapter(
                    lessonId = 3,
                    chapterIndex = 3,
                    type = ChapterType.MORE_LETTERS,
                    title = "More Letters",
                    subtitle = "Rapid combinations across home and top left",
                    targetWpm = 23,
                    exercises = listOf(
                        "qwe asd rtf gfd",
                        "rewq trew werf qasd",
                        "fger wtsd aqfr jkl;"
                    )
                ),
                Chapter(
                    lessonId = 3,
                    chapterIndex = 4,
                    type = ChapterType.WORDS,
                    title = "Words",
                    subtitle = "Common English words using learned keys",
                    targetWpm = 25,
                    exercises = listOf(
                        "red tree star water fast",
                        "great rest test read feed",
                        "deer dark wheat grass heart"
                    )
                ),
                Chapter(
                    lessonId = 3,
                    chapterIndex = 5,
                    type = ChapterType.SENTENCES,
                    title = "Sentences",
                    subtitle = "Flowing sentences with left top-row words",
                    targetWpm = 28,
                    exercises = listOf(
                        "she read a great tale;",
                        "he saw red stars after dark;",
                        "water the red tree fast;"
                    )
                )
            )
        ),
        Lesson(
            id = 4,
            order = 4,
            title = "Top Row Right (Y U I O P)",
            subtitle = "Complete the upper row with right-hand precision",
            badge = "Top Row",
            newlyIntroducedChars = lesson4New,
            allowedChars = lesson4Chars,
            chapters = listOf(
                Chapter(
                    lessonId = 4,
                    chapterIndex = 1,
                    type = ChapterType.INTRODUCTION,
                    title = "Top Row Right Introduction",
                    subtitle = "Assign Y, U, I, O, and P to your right hand",
                    targetWpm = 20,
                    introTips = listOf(
                        "Right index finger stretches up from J to cover both U and Y.",
                        "Right middle finger reaches up from K to I.",
                        "Right ring finger reaches up from L to O.",
                        "Right pinky reaches up from ; to P.",
                        "Keep your elbows relaxed close to your sides as you alternate hands."
                    ),
                    fingerGuideKeys = listOf('y', 'u', 'i', 'o', 'p'),
                    exercises = listOf("jy ju ki lo ;p")
                ),
                Chapter(
                    lessonId = 4,
                    chapterIndex = 2,
                    type = ChapterType.BASIC_LETTERS,
                    title = "Basic Letters",
                    subtitle = "Right-hand upper reaches with home anchors",
                    targetWpm = 22,
                    exercises = listOf(
                        "jy ju ki lo ;p",
                        "yuiop poiuy yui iop",
                        "juyh kiol ;poy"
                    )
                ),
                Chapter(
                    lessonId = 4,
                    chapterIndex = 3,
                    type = ChapterType.MORE_LETTERS,
                    title = "More Letters",
                    subtitle = "Full top-row alternating hand combinations",
                    targetWpm = 25,
                    exercises = listOf(
                        "qwerty uiop ytrewq poiu",
                        "qypo wuio erjk tyui",
                        "poiuyt lkjhgf qwert"
                    )
                ),
                Chapter(
                    lessonId = 4,
                    chapterIndex = 4,
                    type = ChapterType.WORDS,
                    title = "Words",
                    subtitle = "Rich everyday vocabulary with full top & home rows",
                    targetWpm = 28,
                    exercises = listOf(
                        "you your play hope power",
                        "quiet story light pilot gold",
                        "write fruit today reply youth"
                    )
                ),
                Chapter(
                    lessonId = 4,
                    chapterIndex = 5,
                    type = ChapterType.SENTENCES,
                    title = "Sentences",
                    subtitle = "Natural sentences with home and top row mastery",
                    targetWpm = 30,
                    exercises = listOf(
                        "dad is sad; you look tired;",
                        "play a quiet tale today;",
                        "your story has great hope;"
                    )
                )
            )
        ),
        Lesson(
            id = 5,
            order = 5,
            title = "Bottom Row (Z X C V B N M , .)",
            subtitle = "Unlock all 26 letters plus commas and periods",
            badge = "Full Alphabet",
            newlyIntroducedChars = lesson5New,
            allowedChars = lesson5Chars,
            chapters = listOf(
                Chapter(
                    lessonId = 5,
                    chapterIndex = 1,
                    type = ChapterType.INTRODUCTION,
                    title = "Bottom Row Introduction",
                    subtitle = "Downward reaches for Z-M, comma, and period",
                    targetWpm = 22,
                    introTips = listOf(
                        "Left hand drops gently: pinky to Z, ring to X, middle to C, index to V and B.",
                        "Right hand drops gently: index to N and M, middle to comma (,), ring to period (.).",
                        "Curl fingers naturally instead of twisting your wrists outward.",
                        "This lesson completes every single lowercase letter of the alphabet!"
                    ),
                    fingerGuideKeys = listOf('z', 'x', 'c', 'v', 'b', 'n', 'm', ',', '.'),
                    exercises = listOf("az sx dc fv fb jn jm k, l.")
                ),
                Chapter(
                    lessonId = 5,
                    chapterIndex = 2,
                    type = ChapterType.BASIC_LETTERS,
                    title = "Basic Letters",
                    subtitle = "Downward home-to-bottom anchors",
                    targetWpm = 24,
                    exercises = listOf(
                        "az sx dc fv fb",
                        "jn jm k, l. zxcv bnm,.",
                        "vb nm zx cv bn m,."
                    )
                ),
                Chapter(
                    lessonId = 5,
                    chapterIndex = 3,
                    type = ChapterType.MORE_LETTERS,
                    title = "More Letters",
                    subtitle = "Three-row transitions and punctuation rhythm",
                    targetWpm = 27,
                    exercises = listOf(
                        "qaz wsx edc rfv tgb",
                        "yhn ujm ik, ol. mnbv",
                        "zxcm, vbn. qazx swed"
                    )
                ),
                Chapter(
                    lessonId = 5,
                    chapterIndex = 4,
                    type = ChapterType.WORDS,
                    title = "Words",
                    subtitle = "Full-alphabet words with crisp endings",
                    targetWpm = 30,
                    exercises = listOf(
                        "calm mind, brave voice, quick",
                        "brown fox, zebra, music, victory.",
                        "combine, examine, balance, rhythm."
                    )
                ),
                Chapter(
                    lessonId = 5,
                    chapterIndex = 5,
                    type = ChapterType.SENTENCES,
                    title = "Sentences",
                    subtitle = "Pangrams and full punctuated sentences",
                    targetWpm = 32,
                    exercises = listOf(
                        "a quick brown fox jumps over the lazy dog.",
                        "calm minds win, and steady hands type well.",
                        "pack my box with five dozen liquor jugs."
                    )
                )
            )
        ),
        Lesson(
            id = 6,
            order = 6,
            title = "Capital Letters & Shift",
            subtitle = "Master opposite-hand Shift plus ?, !, and apostrophes",
            badge = "Capitals",
            newlyIntroducedChars = setOf('A', 'S', 'D', 'F', 'J', 'K', 'L', 'Q', 'W', 'E', 'R', 'T', 'Y', 'U', 'I', 'O', 'P', 'Z', 'X', 'C', 'V', 'B', 'N', 'M', 'G', 'H', '?', '!', '\''),
            allowedChars = lesson6Chars,
            chapters = listOf(
                Chapter(
                    lessonId = 6,
                    chapterIndex = 1,
                    type = ChapterType.INTRODUCTION,
                    title = "Shift Key Technique",
                    subtitle = "Use the opposite hand pinky for Shift",
                    targetWpm = 24,
                    introTips = listOf(
                        "Hold Shift with your RIGHT pinky when capitalizing a LEFT-hand letter (like A, S, Q, W).",
                        "Hold Shift with your LEFT pinky when capitalizing a RIGHT-hand letter (like J, K, U, O).",
                        "On the virtual keyboard, tap Shift once for the next capital letter, or use Shift + key smoothly.",
                        "New punctuation in this lesson: Question mark (?), Exclamation (!), and Apostrophe (')."
                    ),
                    fingerGuideKeys = listOf('A', 'S', 'D', 'F', 'J', 'K', 'L', '?', '!'),
                    exercises = listOf("Aa Ss Dd Jj Kk Ll")
                ),
                Chapter(
                    lessonId = 6,
                    chapterIndex = 2,
                    type = ChapterType.BASIC_LETTERS,
                    title = "Basic Letters",
                    subtitle = "Alternating lowercase and uppercase pairs",
                    targetWpm = 26,
                    exercises = listOf(
                        "Aa Ss Dd Ff Jj Kk Ll",
                        "Qq Ww Ee Rr Tt Yy Uu Ii Oo Pp",
                        "Zz Xx Cc Vv Bb Nn Mm"
                    )
                ),
                Chapter(
                    lessonId = 6,
                    chapterIndex = 3,
                    type = ChapterType.MORE_LETTERS,
                    title = "More Letters",
                    subtitle = "Mixed case sequences and punctuation drills",
                    targetWpm = 29,
                    exercises = listOf(
                        "AsDf JkL QwEr TyUi",
                        "It's! Why? Who's? Don't!",
                        "ZxCv BnM? LaSt! FiRsT."
                    )
                ),
                Chapter(
                    lessonId = 6,
                    chapterIndex = 4,
                    type = ChapterType.WORDS,
                    title = "Words",
                    subtitle = "Proper nouns, contractions, and expressive words",
                    targetWpm = 32,
                    exercises = listOf(
                        "London Paris Tokyo Monday Friday",
                        "Alice David Sarah Can't Won't",
                        "Great! Ready? Focus! Victory."
                    )
                ),
                Chapter(
                    lessonId = 6,
                    chapterIndex = 5,
                    type = ChapterType.SENTENCES,
                    title = "Sentences",
                    subtitle = "Expressive sentences with capitals and punctuation",
                    targetWpm = 35,
                    exercises = listOf(
                        "Dad is sad. Alice plays jazz!",
                        "Can Bob type fast on Monday?",
                        "Don't rush! Keep your eyes on the screen."
                    )
                )
            )
        ),
        Lesson(
            id = 7,
            order = 7,
            title = "Numbers & Symbols",
            subtitle = "Build confidence with digits 0-9 and everyday symbols",
            badge = "Precision",
            newlyIntroducedChars = lesson7New,
            allowedChars = lesson7Chars,
            chapters = listOf(
                Chapter(
                    lessonId = 7,
                    chapterIndex = 1,
                    type = ChapterType.INTRODUCTION,
                    title = "Number Row & Symbols Guide",
                    subtitle = "Top-row digit reaches and symbol layer mastery",
                    targetWpm = 24,
                    introTips = listOf(
                        "Each digit corresponds to the finger below it: 1-2-3-4-5 on left hand, 6-7-8-9-0 on right hand.",
                        "On the virtual keyboard, tap the 123 key to switch smoothly to the Numbers & Symbols layer.",
                        "Practice common real-world symbols: @ for emails, # for tags, $ and % for amounts, : for times.",
                        "Accuracy matters more than speed when typing numbers and codes!"
                    ),
                    fingerGuideKeys = listOf('1', '2', '3', '4', '5', '6', '7', '8', '9', '0'),
                    exercises = listOf("12345 67890 @#$%")
                ),
                Chapter(
                    lessonId = 7,
                    chapterIndex = 2,
                    type = ChapterType.BASIC_LETTERS,
                    title = "Basic Letters",
                    subtitle = "Sequential and paired number drills",
                    targetWpm = 26,
                    exercises = listOf(
                        "1234 5678 9012 4567",
                        "11 22 33 44 55 66 77 88 99 00",
                        "10 29 38 47 56"
                    )
                ),
                Chapter(
                    lessonId = 7,
                    chapterIndex = 3,
                    type = ChapterType.MORE_LETTERS,
                    title = "More Letters",
                    subtitle = "Alphanumeric and symbol combinations",
                    targetWpm = 28,
                    exercises = listOf(
                        "a1 s2 d3 f4 j7 k8 l9",
                        "@# $% &* () -_ +=",
                        "24/7 #100 (50%) 9:45"
                    )
                ),
                Chapter(
                    lessonId = 7,
                    chapterIndex = 4,
                    type = ChapterType.WORDS,
                    title = "Words",
                    subtitle = "Prices, emails, dates, and coded tags",
                    targetWpm = 30,
                    exercises = listOf(
                        "2026 100% #1 $25 @home",
                        "(42) 9:30am Room-12 user@mail.com",
                        "v2.5 +15% $99.95 code_88"
                    )
                ),
                Chapter(
                    lessonId = 7,
                    chapterIndex = 5,
                    type = ChapterType.SENTENCES,
                    title = "Sentences",
                    subtitle = "Practical messages with numbers and symbols",
                    targetWpm = 33,
                    exercises = listOf(
                        "Order #402 costs $18.50!",
                        "Email user@mail.com at 9:30.",
                        "Save 25% today (code: FAST-25) & enjoy 100% focus!"
                    )
                )
            )
        ),
        Lesson(
            id = 8,
            order = 8,
            title = "Advanced Speed & Fluency",
            subtitle = "High-velocity bigrams, technical syntax, and endurance",
            badge = "Mastery",
            newlyIntroducedChars = lesson8New,
            allowedChars = lesson8Chars,
            chapters = listOf(
                Chapter(
                    lessonId = 8,
                    chapterIndex = 1,
                    type = ChapterType.INTRODUCTION,
                    title = "Fluency & Rhythm Mastery",
                    subtitle = "Read ahead by 2-3 words to eliminate hesitation",
                    targetWpm = 35,
                    introTips = listOf(
                        "Look slightly ahead of your current cursor so your fingers prepare the next word seamlessly.",
                        "Keep a steady metronome rhythm instead of sprinting on easy words and stalling on hard ones.",
                        "Master brackets [], {}, <> alongside fluent prose for real-world coding and writing speed.",
                        "Stay relaxed: tension slows finger transitions."
                    ),
                    fingerGuideKeys = listOf('[', ']', '{', '}', '<', '>'),
                    exercises = listOf("[] {} <> ()")
                ),
                Chapter(
                    lessonId = 8,
                    chapterIndex = 2,
                    type = ChapterType.BASIC_LETTERS,
                    title = "Basic Letters",
                    subtitle = "High-frequency English bigram sprints",
                    targetWpm = 40,
                    exercises = listOf(
                        "th he in er an re on at en nd",
                        "ti es or te of ed is it al ar",
                        "st to nt ng se ha as ou io le"
                    )
                ),
                Chapter(
                    lessonId = 8,
                    chapterIndex = 3,
                    type = ChapterType.MORE_LETTERS,
                    title = "More Letters",
                    subtitle = "Alternating brackets and tricky finger sequences",
                    targetWpm = 42,
                    exercises = listOf(
                        "[a+b] {x=10} <tag> (k/2)",
                        "rhythm sphinx quartz glyph nymph",
                        "awkwardly strength twelfth sixths"
                    )
                ),
                Chapter(
                    lessonId = 8,
                    chapterIndex = 4,
                    type = ChapterType.WORDS,
                    title = "Words",
                    subtitle = "Advanced vocabulary and technical identifiers",
                    targetWpm = 45,
                    exercises = listOf(
                        "architecture velocity precision keyboard",
                        "synchronization [index] {status:200}",
                        "mastery equilibrium extraordinary"
                    )
                ),
                Chapter(
                    lessonId = 8,
                    chapterIndex = 5,
                    type = ChapterType.SENTENCES,
                    title = "Sentences",
                    subtitle = "Real-world mastery paragraphs & technical prose",
                    targetWpm = 48,
                    exercises = listOf(
                        "Consistent practice builds effortless speed and accuracy every single day.",
                        "Check {status: 200} in [logs/2026] before 10:15!",
                        "True mastery means calm rhythm, zero wasted motion, and confident flow."
                    )
                )
            )
        )
    )

    fun getLesson(lessonId: Int): Lesson? = lessons.find { it.id == lessonId }

    fun getChapter(lessonId: Int, chapterIndex: Int): Chapter? =
        getLesson(lessonId)?.chapters?.find { it.chapterIndex == chapterIndex }
}

object ChapterExerciseGenerator {
    const val CHAPTER_DURATION_SECONDS: Int = 300 // 5 minutes per chapter

    /**
     * Generates a randomized stream of characters, words, or sentences strictly from [chapter.exercises]
     * and validates every character against [allowedChars].
     */
    fun generateRandomBatch(
        chapter: Chapter,
        allowedChars: Set<Char>,
        minLength: Int = 220,
        random: Random = Random.Default
    ): String {
        val units: List<String> = when (chapter.type) {
            ChapterType.SENTENCES -> chapter.exercises.map { it.trim() }.filter { it.isNotEmpty() }
            else -> chapter.exercises
                .flatMap { it.split(' ') }
                .map { it.trim() }
                .filter { it.isNotEmpty() }
        }.ifEmpty { listOf("asdf jkl;") }

        val builder = StringBuilder()
        var lastToken = ""
        while (builder.length < minLength) {
            val shuffled = units.shuffled(random)
            for (token in shuffled) {
                val chosen = if (units.size > 1 && token == lastToken) {
                    units.firstOrNull { it != lastToken } ?: token
                } else {
                    token
                }
                if (builder.isNotEmpty()) builder.append(' ')
                builder.append(chosen)
                lastToken = chosen
                if (builder.length >= minLength) break
            }
        }
        return CurriculumValidator.validatedExercise(builder.toString(), allowedChars)
    }
}
