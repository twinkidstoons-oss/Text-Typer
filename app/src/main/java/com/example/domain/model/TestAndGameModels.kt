package com.example.domain.model

enum class Difficulty(val label: String, val subtitle: String) {
    BEGINNER("Beginner", "Simple words & gentle pacing"),
    INTERMEDIATE("Intermediate", "Mixed punctuation & natural prose"),
    ADVANCED("Advanced", "Numbers, symbols & complex vocabulary")
}

enum class TestDurationPreset(val label: String, val seconds: Int) {
    ONE_MIN("1 Min", 60),
    THREE_MIN("3 Min", 180),
    FIVE_MIN("5 Min", 300),
    TEN_MIN("10 Min", 600),
    CUSTOM("Custom", 120)
}

enum class GameType(
    val id: String,
    val title: String,
    val tagline: String,
    val howToPlay: String
) {
    WORD_HUNT(
        id = "word_hunt",
        title = "Word Hunt",
        tagline = "Spot & type target words fast",
        howToPlay = "Type the highlighted target word from the board before the 60s timer ends. Build streaks for bonus points!"
    ),
    SPEED_RACE(
        id = "speed_race",
        title = "Speed Race",
        tagline = "Outpace the turbo bot on the track",
        howToPlay = "Type the race passage faster than your rival bot to cross the finish line first and claim the trophy!"
    ),
    CORRECT_TYPE(
        id = "correct_type",
        title = "Correct Type",
        tagline = "3-life precision survival sprint",
        howToPlay = "Every mistake costs a heart! Type words cleanly with zero errors to build huge accuracy multipliers."
    ),
    WORD_BUILDER(
        id = "word_builder",
        title = "Word Builder",
        tagline = "Unscramble letter tiles by typing",
        howToPlay = "Use the clue and scrambled tiles to type the real target word quickly before time runs out."
    ),
    MEMORY_TYPE(
        id = "memory_type",
        title = "Memory Type",
        tagline = "Memorize flashed phrases & type blind",
        howToPlay = "Study the phrase for 2.5 seconds before it hides, then type it accurately from memory!"
    ),
    TYPING_ARCADE(
        id = "typing_arcade",
        title = "Typing Arcade",
        tagline = "Zap falling words before impact",
        howToPlay = "Words descend toward your shield! Type any falling word completely to blast it out of the sky."
    )
}

object TestPassages {
    private val beginnerPassages = listOf(
        "Typing smoothly is all about steady rhythm and calm focus. Keep your fingers resting lightly on the home row keys and let your eyes read one word ahead. Every small daily session builds lasting speed and natural confidence.",
        "Good posture helps you type faster without tired hands. Place your thumbs near the spacebar and tap each key gently. When you make a mistake, pause for a split second and keep going with clear control.",
        "Sunlit mornings make a great time to practice clean keystrokes. Simple words flow easily when you trust your muscle memory instead of looking down at the keyboard. Stay patient and watch your accuracy climb."
    )

    private val intermediatePassages = listOf(
        "Touch typing transforms how quickly you capture ideas on screen. Instead of hunting letter by letter, your fingers learn spatial pathways across all three rows. Over time, writing messages, notes, and reports feels almost as effortless as thinking.",
        "Great typists rarely rush blindly; they pair consistent pacing with sharp accuracy! When punctuation like commas, apostrophes, and question marks appears, opposite-hand Shift control keeps your cadence unbroken. Can you maintain 95% accuracy across the whole passage?",
        "Consistency beats marathon sessions every single time. Practicing fifteen focused minutes each day trains neural pathways far better than occasional bursts. Track your words per minute, review tricky bigrams, and celebrate steady milestones."
    )

    private val advancedPassages = listOf(
        "In 2026, engineering teams shipped release v4.8 at 09:45 UTC with 99.7% uptime across 14 regions! Configuration flags like {mode: \"strict\", retries: 3} & endpoints (/api/v2/metrics?limit=50) require crisp symbol mastery without breaking stride.",
        "Synchronizing distributed queues requires careful backpressure, exponential backoff (e.g., 250ms -> 500ms -> 1000ms), and deterministic checksums #A9F2. Precision under pressure separates fast typists from true keyboard virtuosos—stay poised on symbols like @, $, %, and _.",
        "Complex technical prose blends CamelCase identifiers, numeric thresholds (> 85%), and quoted literals: \"zero-latency feedback\". Maintain relaxed shoulders, use clean Shift alternation, and trust your tactile rhythm through every bracket and colon."
    )

    fun buildPassage(difficulty: Difficulty, minChars: Int = 600): String {
        val pool = when (difficulty) {
            Difficulty.BEGINNER -> beginnerPassages
            Difficulty.INTERMEDIATE -> intermediatePassages
            Difficulty.ADVANCED -> advancedPassages
        }
        val builder = StringBuilder()
        var idx = 0
        while (builder.length < minChars) {
            if (builder.isNotEmpty()) builder.append(" ")
            builder.append(pool[idx % pool.size])
            idx++
        }
        return builder.toString()
    }
}

object GameWordBank {
    private val beginnerWords = listOf(
        "fast", "hand", "type", "home", "word", "play", "star", "blue", "glow", "time",
        "mind", "calm", "read", "note", "jump", "glad", "lamp", "desk", "ship", "code",
        "wind", "road", "gold", "peak", "rain", "leaf", "bird", "song", "book", "dark"
    )

    private val intermediateWords = listOf(
        "rhythm", "planet", "sprint", "silver", "bright", "typing", "focus", "stream",
        "garden", "motion", "rocket", "bridge", "window", "symbol", "castle", "wonder",
        "velvet", "beacon", "signal", "anchor", "spirit", "memory", "polish", "ladder"
    )

    private val advancedWords = listOf(
        "velocity", "keyboard", "precision", "quantum", "cascade", "synthesis", "spectrum",
        "horizon", "catalyst", "dynamics", "labyrinth", "chronicle", "architect", "momentum",
        "frequency", "paradox", "algorithm", "constellation", "resonance", "equilibrium"
    )

    fun wordsFor(difficulty: Difficulty): List<String> = when (difficulty) {
        Difficulty.BEGINNER -> beginnerWords
        Difficulty.INTERMEDIATE -> intermediateWords
        Difficulty.ADVANCED -> advancedWords
    }

    val memoryPhrases: Map<Difficulty, List<String>> = mapOf(
        Difficulty.BEGINNER to listOf(
            "fast hands", "blue sky", "calm mind", "home row", "good luck",
            "star light", "soft rain", "type well", "read more", "gold key"
        ),
        Difficulty.INTERMEDIATE to listOf(
            "steady typing rhythm", "bright neon keyboard", "focus builds speed",
            "silver rocket launch", "smooth daily practice", "anchor your fingers"
        ),
        Difficulty.ADVANCED to listOf(
            "precision beats raw speed", "sync 100% at 9:30am!",
            "TypeMaster v2.4 [ready]", "keep calm & type #1!"
        )
    )

    val racePassages: Map<Difficulty, String> = mapOf(
        Difficulty.BEGINNER to "Type each word clean and fast to zoom down the neon track and beat the rival bot.",
        Difficulty.INTERMEDIATE to "Steady rhythm wins every sprint! Keep your eyes ahead, tap cleanly, and surge past the turbo bot.",
        Difficulty.ADVANCED to "Rocket #7 engaged at 100% boost! Precision on capitals, digits (2026), and symbols wins the Grand Prix."
    )
}
