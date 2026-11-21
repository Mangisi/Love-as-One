package com.example.model

import kotlin.math.abs

data class BankQuestion(
    val id: String,
    val category: QuestionCategory,
    val promptForGuesser: String,
    val promptForConfirmer: String,
    val answerType: AnswerType,
    val options: List<String> = emptyList(),
    val acceptableAliases: List<String> = emptyList(),
    val numericTolerance: Double = 0.0,
    val difficulty: QuestionDifficulty = QuestionDifficulty.LIGHT
)

object QuestionBank {

    val allQuestions: List<BankQuestion> = listOf(
        // --- Mode A: How Well Do You Know Me? ---
        BankQuestion(
            id = "km_colour",
            category = QuestionCategory.KNOW_ME,
            promptForGuesser = "What is {partner}'s favourite colour?",
            promptForConfirmer = "What is your favourite colour?",
            answerType = AnswerType.MULTIPLE_CHOICE,
            options = listOf("Red", "Blue", "Green", "Black", "White", "Pink", "Purple", "Other"),
            difficulty = QuestionDifficulty.LIGHT
        ),
        BankQuestion(
            id = "km_food",
            category = QuestionCategory.KNOW_ME,
            promptForGuesser = "What is {partner}'s all-time favourite food?",
            promptForConfirmer = "What is your all-time favourite food?",
            answerType = AnswerType.SHORT_TEXT,
            difficulty = QuestionDifficulty.LIGHT
        ),
        BankQuestion(
            id = "km_drink",
            category = QuestionCategory.KNOW_ME,
            promptForGuesser = "What is {partner}'s go-to drink?",
            promptForConfirmer = "What is your go-to favourite drink?",
            answerType = AnswerType.MULTIPLE_CHOICE,
            options = listOf("Coffee", "Tea", "Fresh Juice", "Sparkling Water", "Smoothie", "Soda", "Hot Chocolate", "Other"),
            difficulty = QuestionDifficulty.LIGHT
        ),
        BankQuestion(
            id = "km_movie",
            category = QuestionCategory.KNOW_ME,
            promptForGuesser = "What is {partner}'s favourite movie genre?",
            promptForConfirmer = "What is your favourite movie genre?",
            answerType = AnswerType.MULTIPLE_CHOICE,
            options = listOf("Romance", "Comedy", "Action / Sci-Fi", "Thriller / Mystery", "Drama", "Animation", "Documentary"),
            difficulty = QuestionDifficulty.LIGHT
        ),
        BankQuestion(
            id = "km_musician",
            category = QuestionCategory.KNOW_ME,
            promptForGuesser = "Who is {partner}'s favourite musician or artist?",
            promptForConfirmer = "Who is your favourite musician or artist?",
            answerType = AnswerType.SHORT_TEXT,
            difficulty = QuestionDifficulty.LIGHT
        ),
        BankQuestion(
            id = "km_song",
            category = QuestionCategory.KNOW_ME,
            promptForGuesser = "What is {partner}'s favourite song right now?",
            promptForConfirmer = "What is your favourite song right now?",
            answerType = AnswerType.SHORT_TEXT,
            difficulty = QuestionDifficulty.LIGHT
        ),
        BankQuestion(
            id = "km_team",
            category = QuestionCategory.KNOW_ME,
            promptForGuesser = "Which football or sports team does {partner} support?",
            promptForConfirmer = "Which football or sports team do you support (or None)?",
            answerType = AnswerType.SHORT_TEXT,
            acceptableAliases = listOf("none", "no team", "don't watch"),
            difficulty = QuestionDifficulty.LIGHT
        ),
        BankQuestion(
            id = "km_clothing",
            category = QuestionCategory.KNOW_ME,
            promptForGuesser = "What is {partner}'s favourite clothing style?",
            promptForConfirmer = "What is your favourite clothing style?",
            answerType = AnswerType.MULTIPLE_CHOICE,
            options = listOf("Casual & Cozy", "Smart Elegant", "Streetwear", "Classic Minimalist", "Sporty / Athleisure", "Bohemian"),
            difficulty = QuestionDifficulty.LIGHT
        ),
        BankQuestion(
            id = "km_place",
            category = QuestionCategory.KNOW_ME,
            promptForGuesser = "What is {partner}'s favourite place to spend a weekend?",
            promptForConfirmer = "What is your favourite place to spend a weekend?",
            answerType = AnswerType.MULTIPLE_CHOICE,
            options = listOf("Cozy at Home", "Beach / Coast", "Mountains / Nature", "Cafés & City Walk", "Cinema / Museum", "Visiting Family"),
            difficulty = QuestionDifficulty.LIGHT
        ),
        BankQuestion(
            id = "km_animal",
            category = QuestionCategory.KNOW_ME,
            promptForGuesser = "What is {partner}'s favourite animal?",
            promptForConfirmer = "What is your favourite animal?",
            answerType = AnswerType.MULTIPLE_CHOICE,
            options = listOf("Dog", "Cat", "Lion / Tiger", "Dolphin", "Horse", "Panda", "Bird", "Other"),
            difficulty = QuestionDifficulty.LIGHT
        ),
        BankQuestion(
            id = "km_perfume",
            category = QuestionCategory.KNOW_ME,
            promptForGuesser = "What type of scent or perfume does {partner} love most?",
            promptForConfirmer = "What type of scent or perfume do you love most?",
            answerType = AnswerType.MULTIPLE_CHOICE,
            options = listOf("Sweet Vanilla / Gourmand", "Floral & Rose", "Fresh Citrus", "Woody & Oud", "Clean Musk", "Unscented"),
            difficulty = QuestionDifficulty.LIGHT
        ),
        BankQuestion(
            id = "km_hobby",
            category = QuestionCategory.KNOW_ME,
            promptForGuesser = "What is {partner}'s favourite hobby?",
            promptForConfirmer = "What is your favourite hobby?",
            answerType = AnswerType.SHORT_TEXT,
            difficulty = QuestionDifficulty.LIGHT
        ),
        BankQuestion(
            id = "km_holiday",
            category = QuestionCategory.KNOW_ME,
            promptForGuesser = "What is {partner}'s dream holiday destination?",
            promptForConfirmer = "What is your dream holiday destination?",
            answerType = AnswerType.SHORT_TEXT,
            difficulty = QuestionDifficulty.LIGHT
        ),
        BankQuestion(
            id = "km_car",
            category = QuestionCategory.KNOW_ME,
            promptForGuesser = "What is {partner}'s dream car brand?",
            promptForConfirmer = "What is your dream car brand?",
            answerType = AnswerType.SHORT_TEXT,
            difficulty = QuestionDifficulty.LIGHT
        ),
        BankQuestion(
            id = "km_dessert",
            category = QuestionCategory.KNOW_ME,
            promptForGuesser = "What is {partner}'s favourite dessert?",
            promptForConfirmer = "What is your favourite dessert?",
            answerType = AnswerType.MULTIPLE_CHOICE,
            options = listOf("Chocolate Cake", "Ice Cream", "Cheesecake", "Tiramisu", "Fruit Tart", "Pastries / Donuts", "Other"),
            difficulty = QuestionDifficulty.LIGHT
        ),
        BankQuestion(
            id = "km_relax",
            category = QuestionCategory.KNOW_ME,
            promptForGuesser = "What is {partner}'s favourite way to relax after a long day?",
            promptForConfirmer = "What is your favourite way to relax after a long day?",
            answerType = AnswerType.MULTIPLE_CHOICE,
            options = listOf("Warm Bath / Shower", "Watching a Show", "Listening to Music", "Talking with You", "Reading", "Taking a Nap", "Working Out"),
            difficulty = QuestionDifficulty.LIGHT
        ),
        BankQuestion(
            id = "km_peeve",
            category = QuestionCategory.KNOW_ME,
            promptForGuesser = "What is {partner}'s biggest pet peeve?",
            promptForConfirmer = "What is your biggest pet peeve?",
            answerType = AnswerType.SHORT_TEXT,
            difficulty = QuestionDifficulty.DEEP
        ),
        BankQuestion(
            id = "km_childhood",
            category = QuestionCategory.KNOW_ME,
            promptForGuesser = "What was {partner}'s favourite childhood memory or game?",
            promptForConfirmer = "What is your favourite childhood memory or game?",
            answerType = AnswerType.SHORT_TEXT,
            difficulty = QuestionDifficulty.DEEP
        ),

        // --- Mode B: Our Relationship ---
        BankQuestion(
            id = "rel_first_meet",
            category = QuestionCategory.OUR_RELATIONSHIP,
            promptForGuesser = "Where does {partner} say we first met?",
            promptForConfirmer = "Where did we first meet?",
            answerType = AnswerType.SHORT_TEXT,
            difficulty = QuestionDifficulty.LIGHT
        ),
        BankQuestion(
            id = "rel_first_move",
            category = QuestionCategory.OUR_RELATIONSHIP,
            promptForGuesser = "Who does {partner} say made the first move?",
            promptForConfirmer = "Who made the first move between us?",
            answerType = AnswerType.MULTIPLE_CHOICE,
            options = listOf("I did", "My partner did", "It was completely mutual"),
            difficulty = QuestionDifficulty.LIGHT
        ),
        BankQuestion(
            id = "rel_ily_first",
            category = QuestionCategory.OUR_RELATIONSHIP,
            promptForGuesser = "Who does {partner} say said 'I love you' first?",
            promptForConfirmer = "Who said 'I love you' first?",
            answerType = AnswerType.MULTIPLE_CHOICE,
            options = listOf("I said it first", "My partner said it first", "We said it at the same time"),
            difficulty = QuestionDifficulty.LIGHT
        ),
        BankQuestion(
            id = "rel_first_date",
            category = QuestionCategory.OUR_RELATIONSHIP,
            promptForGuesser = "Where was our first date according to {partner}?",
            promptForConfirmer = "Where was our first date?",
            answerType = AnswerType.SHORT_TEXT,
            difficulty = QuestionDifficulty.LIGHT
        ),
        BankQuestion(
            id = "rel_anniversary",
            category = QuestionCategory.OUR_RELATIONSHIP,
            promptForGuesser = "What date or month is our anniversary for {partner}?",
            promptForConfirmer = "When is our anniversary? (e.g. 14 Feb or 2023-02-14)",
            answerType = AnswerType.DATE,
            difficulty = QuestionDifficulty.LIGHT
        ),
        BankQuestion(
            id = "rel_nickname",
            category = QuestionCategory.OUR_RELATIONSHIP,
            promptForGuesser = "What nickname does {partner} love being called most by you?",
            promptForConfirmer = "What nickname do you love being called most by your partner?",
            answerType = AnswerType.SHORT_TEXT,
            difficulty = QuestionDifficulty.LIGHT
        ),
        BankQuestion(
            id = "rel_most_loved",
            category = QuestionCategory.OUR_RELATIONSHIP,
            promptForGuesser = "What makes {partner} feel most loved by you?",
            promptForConfirmer = "What makes you feel most loved by your partner?",
            answerType = AnswerType.MULTIPLE_CHOICE,
            options = listOf("Deep Conversations", "Warm Hugs & Cuddles", "Thoughtful Surprises", "Helpful Actions", "Sweet Messages", "Uninterrupted Time"),
            difficulty = QuestionDifficulty.DEEP
        ),
        BankQuestion(
            id = "rel_miss_most",
            category = QuestionCategory.OUR_RELATIONSHIP,
            promptForGuesser = "When you're apart, what does {partner} miss most about you?",
            promptForConfirmer = "When you're apart, what do you miss most about your partner?",
            answerType = AnswerType.MULTIPLE_CHOICE,
            options = listOf("Your Voice & Laugh", "Your Hugs & Touch", "Falling Asleep Together", "Our Daily Talks", "Cooking / Eating Together", "Just Being in the Same Room"),
            difficulty = QuestionDifficulty.DEEP
        ),
        BankQuestion(
            id = "rel_song",
            category = QuestionCategory.OUR_RELATIONSHIP,
            promptForGuesser = "What song reminds {partner} of the two of you?",
            promptForConfirmer = "What song reminds you most of us?",
            answerType = AnswerType.SHORT_TEXT,
            difficulty = QuestionDifficulty.DEEP
        ),
        BankQuestion(
            id = "rel_smile",
            category = QuestionCategory.OUR_RELATIONSHIP,
            promptForGuesser = "What makes {partner} smile immediately when thinking of you?",
            promptForConfirmer = "What makes you smile immediately when thinking of your partner?",
            answerType = AnswerType.SHORT_TEXT,
            difficulty = QuestionDifficulty.DEEP
        ),

        // --- Mode C: Deep Connection ---
        BankQuestion(
            id = "dc_fear",
            category = QuestionCategory.DEEP_CONNECTION,
            promptForGuesser = "What is one of {partner}'s biggest fears in life?",
            promptForConfirmer = "What is one of your biggest fears in life?",
            answerType = AnswerType.SHORT_TEXT,
            difficulty = QuestionDifficulty.DEEP
        ),
        BankQuestion(
            id = "dc_emotional_need",
            category = QuestionCategory.DEEP_CONNECTION,
            promptForGuesser = "When {partner} is stressed, what do they need most from you?",
            promptForConfirmer = "When you are stressed, what do you need most from your partner?",
            answerType = AnswerType.MULTIPLE_CHOICE,
            options = listOf("Just Listen Without Fixing", "Comforting Physical Touch", "Practical Help & Solutions", "Reassuring Words", "A Quiet Distraction Together", "A Little Space First"),
            difficulty = QuestionDifficulty.DEEP
        ),
        BankQuestion(
            id = "dc_value",
            category = QuestionCategory.DEEP_CONNECTION,
            promptForGuesser = "Which core value matters MOST to {partner} in a relationship?",
            promptForConfirmer = "Which core value matters MOST to you in a relationship?",
            answerType = AnswerType.MULTIPLE_CHOICE,
            options = listOf("Honesty & Transparency", "Loyalty & Devotion", "Patience & Grace", "Shared Laughter", "Ambition & Growth", "Emotional Safety"),
            difficulty = QuestionDifficulty.DEEP
        ),
        BankQuestion(
            id = "dc_understood",
            category = QuestionCategory.DEEP_CONNECTION,
            promptForGuesser = "What makes {partner} feel truly understood?",
            promptForConfirmer = "What makes you feel truly understood?",
            answerType = AnswerType.SHORT_TEXT,
            difficulty = QuestionDifficulty.DEEP
        ),
        BankQuestion(
            id = "dc_secure",
            category = QuestionCategory.DEEP_CONNECTION,
            promptForGuesser = "What makes {partner} feel most emotionally secure with you?",
            promptForConfirmer = "What makes you feel most emotionally secure with your partner?",
            answerType = AnswerType.MULTIPLE_CHOICE,
            options = listOf("Consistent Communication", "Keeping Promises", "Open Affection", "Calm Conflict Resolution", "Planning Our Future", "Being Chosen Publicly"),
            difficulty = QuestionDifficulty.DEEP
        ),
        BankQuestion(
            id = "dc_goal",
            category = QuestionCategory.DEEP_CONNECTION,
            promptForGuesser = "What is {partner}'s biggest personal goal this year?",
            promptForConfirmer = "What is your biggest personal goal this year?",
            answerType = AnswerType.SHORT_TEXT,
            difficulty = QuestionDifficulty.DEEP
        ),
        BankQuestion(
            id = "dc_priority",
            category = QuestionCategory.DEEP_CONNECTION,
            promptForGuesser = "Right now, what is {partner}'s #1 priority in life?",
            promptForConfirmer = "Right now, what is your #1 priority in life?",
            answerType = AnswerType.MULTIPLE_CHOICE,
            options = listOf("Our Relationship", "Family", "Career / Business", "Health & Peace of Mind", "Financial Freedom", "Personal Growth"),
            difficulty = QuestionDifficulty.DEEP
        ),

        // --- Mode D: Fun & Funny ---
        BankQuestion(
            id = "ff_alarm",
            category = QuestionCategory.FUN_AND_FUNNY,
            promptForGuesser = "How many alarms does {partner} usually set in the morning?",
            promptForConfirmer = "How many alarms do you usually set in the morning?",
            answerType = AnswerType.NUMBER,
            numericTolerance = 1.0,
            difficulty = QuestionDifficulty.LIGHT
        ),
        BankQuestion(
            id = "ff_ridiculous",
            category = QuestionCategory.FUN_AND_FUNNY,
            promptForGuesser = "Who is more likely to do something spontaneous and ridiculous, according to {partner}?",
            promptForConfirmer = "Who is more likely to do something spontaneous and ridiculous?",
            answerType = AnswerType.MULTIPLE_CHOICE,
            options = listOf("Definitely me", "Definitely my partner", "Both of us equally"),
            difficulty = QuestionDifficulty.LIGHT
        ),
        BankQuestion(
            id = "ff_guilty_pleasure",
            category = QuestionCategory.FUN_AND_FUNNY,
            promptForGuesser = "What is {partner}'s funniest guilty pleasure?",
            promptForConfirmer = "What is your funniest guilty pleasure?",
            answerType = AnswerType.SHORT_TEXT,
            difficulty = QuestionDifficulty.LIGHT
        ),
        BankQuestion(
            id = "ff_alone",
            category = QuestionCategory.FUN_AND_FUNNY,
            promptForGuesser = "What funny thing does {partner} secretly do when home alone?",
            promptForConfirmer = "What funny thing do you secretly do when home alone?",
            answerType = AnswerType.MULTIPLE_CHOICE,
            options = listOf("Sing / Dance Dramatically", "Talk to Myself", "Eat Straight from the Fridge", "Binge Funny Videos", "Walk Around Doing Weird Voices", "Sleep All Day"),
            difficulty = QuestionDifficulty.LIGHT
        ),
        BankQuestion(
            id = "ff_talent",
            category = QuestionCategory.FUN_AND_FUNNY,
            promptForGuesser = "What is {partner}'s most unexpected or random talent?",
            promptForConfirmer = "What is your most unexpected or random talent?",
            answerType = AnswerType.SHORT_TEXT,
            difficulty = QuestionDifficulty.LIGHT
        ),
        BankQuestion(
            id = "ff_habit",
            category = QuestionCategory.FUN_AND_FUNNY,
            promptForGuesser = "What quirky habit does {partner} admit they always do?",
            promptForConfirmer = "What quirky habit do you admit you always do?",
            answerType = AnswerType.SHORT_TEXT,
            difficulty = QuestionDifficulty.LIGHT
        ),
        BankQuestion(
            id = "ff_lateness",
            category = QuestionCategory.FUN_AND_FUNNY,
            promptForGuesser = "How many minutes early or late is {partner} usually? (e.g. 5)",
            promptForConfirmer = "How many minutes does it usually take you to get ready after saying 'I'm almost ready'?",
            answerType = AnswerType.NUMBER,
            numericTolerance = 5.0,
            difficulty = QuestionDifficulty.LIGHT
        ),

        // --- Mode E: Romance ---
        BankQuestion(
            id = "rom_love_lang",
            category = QuestionCategory.ROMANCE,
            promptForGuesser = "What is {partner}'s primary love language?",
            promptForConfirmer = "What is your primary love language?",
            answerType = AnswerType.MULTIPLE_CHOICE,
            options = listOf("Words of Affirmation", "Quality Time", "Physical Touch", "Acts of Service", "Receiving Gifts"),
            difficulty = QuestionDifficulty.DEEP
        ),
        BankQuestion(
            id = "rom_ideal_date",
            category = QuestionCategory.ROMANCE,
            promptForGuesser = "What is {partner}'s ideal romantic date night?",
            promptForConfirmer = "What is your ideal romantic date night?",
            answerType = AnswerType.MULTIPLE_CHOICE,
            options = listOf("Candlelit Dinner", "Stargazing Picnic", "Cooking & Movie Night In", "Sunset Beach Walk", "Weekend Getaway", "Surprise Adventure"),
            difficulty = QuestionDifficulty.LIGHT
        ),
        BankQuestion(
            id = "rom_gesture",
            category = QuestionCategory.ROMANCE,
            promptForGuesser = "Which romantic gesture melts {partner}'s heart instantly?",
            promptForConfirmer = "Which romantic gesture melts your heart instantly?",
            answerType = AnswerType.MULTIPLE_CHOICE,
            options = listOf("Handwritten Love Letter", "Unexpected Flowers", "Forehead Kisses", "Planned Surprise Date", "Good Morning Voice Note", "Slow Dancing Together"),
            difficulty = QuestionDifficulty.LIGHT
        ),
        BankQuestion(
            id = "rom_attractive",
            category = QuestionCategory.ROMANCE,
            promptForGuesser = "What does {partner} find MOST attractive about you?",
            promptForConfirmer = "What do you find MOST attractive about your partner?",
            answerType = AnswerType.SHORT_TEXT,
            difficulty = QuestionDifficulty.DEEP
        ),
        BankQuestion(
            id = "rom_compliment",
            category = QuestionCategory.ROMANCE,
            promptForGuesser = "What compliment does {partner} secretly love hearing from you?",
            promptForConfirmer = "What compliment do you secretly love hearing from your partner?",
            answerType = AnswerType.SHORT_TEXT,
            difficulty = QuestionDifficulty.LIGHT
        ),
        BankQuestion(
            id = "rom_special",
            category = QuestionCategory.ROMANCE,
            promptForGuesser = "What makes {partner} feel truly special on an ordinary day?",
            promptForConfirmer = "What makes you feel truly special on an ordinary day?",
            answerType = AnswerType.SHORT_TEXT,
            difficulty = QuestionDifficulty.DEEP
        ),

        // --- Mode F: Dreams & Future ---
        BankQuestion(
            id = "fut_children",
            category = QuestionCategory.DREAMS_AND_FUTURE,
            promptForGuesser = "How many children does {partner} dream of having?",
            promptForConfirmer = "How many children do you want (enter 0 if none)?",
            answerType = AnswerType.NUMBER,
            numericTolerance = 0.0,
            difficulty = QuestionDifficulty.DEEP
        ),
        BankQuestion(
            id = "fut_house",
            category = QuestionCategory.DREAMS_AND_FUTURE,
            promptForGuesser = "Where does {partner} dream of living in our future home?",
            promptForConfirmer = "Where do you dream of living in our future home?",
            answerType = AnswerType.MULTIPLE_CHOICE,
            options = listOf("By the Ocean", "Quiet Countryside", "Vibrant City Penthouse", "Warm Suburban Home", "Mountain Cabin", "Travelling Everywhere"),
            difficulty = QuestionDifficulty.LIGHT
        ),
        BankQuestion(
            id = "fut_travel",
            category = QuestionCategory.DREAMS_AND_FUTURE,
            promptForGuesser = "What is the #1 country {partner} wants us to travel to next?",
            promptForConfirmer = "What is the #1 country you want us to travel to next?",
            answerType = AnswerType.SHORT_TEXT,
            difficulty = QuestionDifficulty.LIGHT
        ),
        BankQuestion(
            id = "fut_10_years",
            category = QuestionCategory.DREAMS_AND_FUTURE,
            promptForGuesser = "In 10 years, what matters most to {partner} for our life together?",
            promptForConfirmer = "In 10 years, what matters most to you for our life together?",
            answerType = AnswerType.MULTIPLE_CHOICE,
            options = listOf("Peaceful Family Home", "Financial Independence", "Travelling the World", "Growing Old Laughing", "Building Something Together"),
            difficulty = QuestionDifficulty.DEEP
        ),
        BankQuestion(
            id = "fut_adventure",
            category = QuestionCategory.DREAMS_AND_FUTURE,
            promptForGuesser = "What bucket-list adventure does {partner} want to experience with you?",
            promptForConfirmer = "What bucket-list adventure do you want to experience with your partner?",
            answerType = AnswerType.SHORT_TEXT,
            difficulty = QuestionDifficulty.LIGHT
        ),
        BankQuestion(
            id = "fut_retirement",
            category = QuestionCategory.DREAMS_AND_FUTURE,
            promptForGuesser = "How does {partner} picture our retirement together?",
            promptForConfirmer = "How do you picture our retirement together?",
            answerType = AnswerType.SHORT_TEXT,
            difficulty = QuestionDifficulty.DEEP
        ),

        // --- Mode G: Intimate Couples Questions (18+ optional, mutual agreement only) ---
        BankQuestion(
            id = "int_mood",
            category = QuestionCategory.INTIMATE,
            promptForGuesser = "What sets the romantic mood fastest for {partner}?",
            promptForConfirmer = "What sets the romantic mood fastest for you?",
            answerType = AnswerType.MULTIPLE_CHOICE,
            options = listOf("Candlelight & Music", "Long Kisses & Touch", "Playful Flirting All Day", "Massage & Closeness", "Deep Eye Contact"),
            difficulty = QuestionDifficulty.DEEP
        ),
        BankQuestion(
            id = "int_kiss",
            category = QuestionCategory.INTIMATE,
            promptForGuesser = "Where does {partner} love being kissed most (besides the lips)?",
            promptForConfirmer = "Where do you love being kissed most (besides the lips)?",
            answerType = AnswerType.MULTIPLE_CHOICE,
            options = listOf("Neck", "Forehead", "Cheek", "Shoulder / Collarbone", "Hand"),
            difficulty = QuestionDifficulty.LIGHT
        ),
        BankQuestion(
            id = "int_time",
            category = QuestionCategory.INTIMATE,
            promptForGuesser = "What time of day does {partner} feel most affectionate and close?",
            promptForConfirmer = "What time of day do you feel most affectionate and close?",
            answerType = AnswerType.MULTIPLE_CHOICE,
            options = listOf("Lazy Morning", "Afternoon", "Golden Sunset", "Late Night"),
            difficulty = QuestionDifficulty.LIGHT
        ),
        BankQuestion(
            id = "int_turn_on",
            category = QuestionCategory.INTIMATE,
            promptForGuesser = "What small thing you do drives {partner} wild in a good way?",
            promptForConfirmer = "What small thing your partner does drives you wild in a good way?",
            answerType = AnswerType.SHORT_TEXT,
            difficulty = QuestionDifficulty.DEEP
        ),
        BankQuestion(
            id = "int_memory",
            category = QuestionCategory.INTIMATE,
            promptForGuesser = "What was the most passionate or unforgettable evening we've shared for {partner}?",
            promptForConfirmer = "What was the most passionate or unforgettable evening we've shared?",
            answerType = AnswerType.SHORT_TEXT,
            difficulty = QuestionDifficulty.DEEP
        )
    )

    fun selectQuestions(
        categories: List<QuestionCategory>,
        difficulty: QuestionDifficulty,
        includeIntimate: Boolean,
        customQuestions: List<CustomQuestion>,
        count: Int
    ): List<BankQuestion> {
        val allowedCategories = categories
            .filter { includeIntimate || !it.isAdultOnly }
            .toSet()
            .ifEmpty { setOf(QuestionCategory.KNOW_ME) }

        val customMapped = customQuestions.map { cq ->
            BankQuestion(
                id = "custom_${cq.id}",
                category = QuestionCategory.OUR_RELATIONSHIP,
                promptForGuesser = "${cq.promptText} (Guess {partner}'s answer)",
                promptForConfirmer = "${cq.promptText} (Enter your actual answer)",
                answerType = AnswerType.fromWire(cq.answerType),
                options = cq.options,
                difficulty = QuestionDifficulty.ALL
            )
        }

        val filteredBank = allQuestions.filter { q ->
            q.category in allowedCategories &&
                (difficulty == QuestionDifficulty.ALL || q.difficulty == difficulty)
        }.ifEmpty {
            allQuestions.filter { q -> q.category in allowedCategories }
        }

        val combined = (customMapped + filteredBank).shuffled()
        if (combined.isEmpty()) return emptyList()

        val result = mutableListOf<BankQuestion>()
        var pool = combined
        while (result.size < count) {
            for (q in pool) {
                if (result.size >= count) break
                result.add(q)
            }
            pool = combined.shuffled()
        }
        return result
    }
}

object AnswerMatcher {
    fun normalize(raw: String): String {
        return raw.trim()
            .lowercase()
            .replace(Regex("[^a-z0-9\\s./-]"), "")
            .replace(Regex("\\s+"), " ")
    }

    fun evaluate(
        guess: String,
        actual: String,
        answerType: AnswerType,
        acceptableAliases: List<String> = emptyList(),
        numericTolerance: Double = 0.0
    ): Boolean {
        val normGuess = normalize(guess)
        val normActual = normalize(actual)
        if (normGuess.isEmpty() || normActual.isEmpty()) return false
        if (normGuess == normActual) return true

        // Check if both match one of the acceptable aliases
        val normAliases = acceptableAliases.map { normalize(it) }.filter { it.isNotEmpty() }
        if (normAliases.isNotEmpty() && normGuess in normAliases && normActual in normAliases) {
            return true
        }

        return when (answerType) {
            AnswerType.NUMBER -> {
                val gNum = normGuess.toDoubleOrNull()
                val aNum = normActual.toDoubleOrNull()
                gNum != null && aNum != null && abs(gNum - aNum) <= numericTolerance
            }
            AnswerType.MULTIPLE_CHOICE -> normGuess == normActual
            AnswerType.SHORT_TEXT, AnswerType.DATE, AnswerType.CUSTOM -> {
                // Direct match or clean containment when length >= 4 (e.g. "14 feb" vs "14 feb 2023")
                normGuess == normActual ||
                    (normGuess.length >= 4 && normActual.length >= 4 &&
                        (normGuess.contains(normActual) || normActual.contains(normGuess)))
            }
        }
    }
}
