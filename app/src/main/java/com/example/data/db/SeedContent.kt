package com.example.data.db

object AdminSettingKeys {
    const val EMERGENCY_NUMBER = "emergency_number"
    const val EMERGENCY_COUNTRY = "emergency_country"
    const val EMERGENCY_NOTE = "emergency_note"
    const val HEALTH_DISCLAIMER = "health_disclaimer"
    const val UNINSTALL_WARNING = "uninstall_warning"
}

object UserSettingKeys {
    const val DISPLAY_NAME = "display_name"
    const val AUTO_LOCK_MINUTES = "auto_lock_minutes"
    const val DARK_MODE = "dark_mode" // system | light | dark
    const val ONBOARDING_SEEN = "onboarding_seen"
}

object ArticleSections {
    const val HEALTH_CENTRE = "health_centre"
    const val FIRST_PERIOD = "first_period"
    const val WELLNESS = "wellness"
}

object ReminderIds {
    const val PERIOD_TRACKING = "period_tracking"
    const val DAILY_CHECK_IN = "daily_check_in"
    const val WELLNESS = "wellness"
}

object SeedContent {

    val defaultAdminSettings = listOf(
        AdminSettingEntity(AdminSettingKeys.EMERGENCY_NUMBER, "112"),
        AdminSettingEntity(AdminSettingKeys.EMERGENCY_COUNTRY, "Ghana"),
        AdminSettingEntity(
            AdminSettingKeys.EMERGENCY_NOTE,
            "Ghana's national emergency number is 112. It connects you to medical, fire, and police emergency services. Opening the dialler does not place a call until you confirm on your phone."
        ),
        AdminSettingEntity(
            AdminSettingKeys.HEALTH_DISCLAIMER,
            "Cycle & Care provides educational information only and does not diagnose medical conditions, prescribe medicines, or replace qualified professional healthcare. Cycle estimates are never a reliable method of preventing pregnancy."
        ),
        AdminSettingEntity(
            AdminSettingKeys.UNINSTALL_WARNING,
            "All records are saved privately on this device. Uninstalling the app may permanently erase your data. Please create regular local backups."
        )
    )

    val defaultUserSettings = listOf(
        UserSettingEntity(UserSettingKeys.DISPLAY_NAME, ""),
        UserSettingEntity(UserSettingKeys.AUTO_LOCK_MINUTES, "2"),
        UserSettingEntity(UserSettingKeys.DARK_MODE, "system"),
        UserSettingEntity(UserSettingKeys.ONBOARDING_SEEN, "false")
    )

    val defaultReminders = listOf(
        ReminderConfigEntity(
            id = ReminderIds.PERIOD_TRACKING,
            title = "Period tracking reminder",
            enabled = false,
            hour = 9,
            minute = 0,
            discreteMessage = "Gentle reminder from Cycle & Care to review your personal log."
        ),
        ReminderConfigEntity(
            id = ReminderIds.DAILY_CHECK_IN,
            title = "Daily check-in reminder",
            enabled = false,
            hour = 20,
            minute = 0,
            discreteMessage = "Take a calm moment for your daily wellbeing check-in."
        ),
        ReminderConfigEntity(
            id = ReminderIds.WELLNESS,
            title = "General wellness reminder",
            enabled = false,
            hour = 14,
            minute = 0,
            discreteMessage = "Pause for water, gentle breathing, and a short rest."
        )
    )

    val defaultArticles: List<HealthArticleEntity> = listOf(
        // HEALTH CENTRE
        HealthArticleEntity(
            id = "hc_menstruation",
            section = ArticleSections.HEALTH_CENTRE,
            category = "Menstruation",
            title = "What is menstruation?",
            summary = "A clear, supportive overview of why menstrual bleeding happens as part of a natural monthly rhythm.",
            body = """
Menstruation (often called a period) is the monthly shedding of the lining of the uterus when a pregnancy has not occurred. It is a normal biological process that begins during puberty and continues into adulthood.

Menstrual blood is a mix of blood and tissue from the uterus lining. The colour can range from bright red to dark brown or deep plum, and flow often changes from lighter to heavier and back to lighter over several days.

Every person's experience is unique. Paying attention to your own pattern over time helps you understand what feels typical for your body.
            """.trimIndent(),
            reviewStatus = ReviewStatus.PENDING,
            sortOrder = 1
        ),
        HealthArticleEntity(
            id = "hc_cycle_understanding",
            section = ArticleSections.HEALTH_CENTRE,
            category = "Understanding the Cycle",
            title = "Understanding the menstrual cycle",
            summary = "Why cycle lengths vary from person to person and how Cycle & Care respects your real history.",
            body = """
A menstrual cycle is counted from the first day of one period to the day before the next period starts. Many textbooks mention 28 days as a general average, yet healthy cycles can naturally be shorter or longer, and may shift from month to month.

Stress, illness, travel, changes in sleep, nutrition, and growing through adolescence can all influence cycle timing.

Because every body is different, Cycle & Care never assumes a 28-day cycle and never generates personalised estimates until you have recorded sufficient valid history. Cycle predictions are estimates only and must never be used to prevent pregnancy.
            """.trimIndent(),
            reviewStatus = ReviewStatus.PENDING,
            sortOrder = 2
        ),
        HealthArticleEntity(
            id = "hc_symptoms",
            section = ArticleSections.HEALTH_CENTRE,
            category = "Common Symptoms",
            title = "Common menstrual symptoms",
            summary = "Recognising everyday sensations such as mild cramps, fatigue, bloating, or mood shifts.",
            body = """
Before and during a period, many people experience temporary changes such as:
• Mild lower abdominal or back cramps.
• Tiredness or lower energy.
• Breast tenderness or mild bloating.
• Headaches or mild changes in appetite.
• Shifts in mood or emotional sensitivity.

Tracking symptoms in your Daily Check-In helps you notice gentle patterns over several cycles. If any symptom interferes strongly with school, work, or daily life, consider speaking with a qualified healthcare professional.
            """.trimIndent(),
            reviewStatus = ReviewStatus.PENDING,
            sortOrder = 3
        ),
        HealthArticleEntity(
            id = "hc_hygiene",
            section = ArticleSections.HEALTH_CENTRE,
            category = "Menstrual Hygiene",
            title = "Safe menstrual hygiene practices",
            summary = "Practical, respectful daily habits for comfort, cleanliness, and infection prevention.",
            body = """
Good menstrual hygiene keeps you comfortable and helps reduce the risk of irritation or infection:
• Wash your hands with clean water and soap before and after changing menstrual products.
• Change disposable pads regularly (commonly every 4 to 6 hours, or sooner when full).
• Clean reusable cloth pads thoroughly with clean water and mild soap, and dry them completely in sunlight where possible.
• Wear clean, breathable cotton underwear.
• Gently wash the external area with clean water. Avoid harsh soaps or scented products inside the vagina.
• Dispose of used products responsibly in a waste bin rather than flushing them down a toilet.
            """.trimIndent(),
            reviewStatus = ReviewStatus.PENDING,
            sortOrder = 4
        ),
        HealthArticleEntity(
            id = "hc_period_care",
            section = ArticleSections.HEALTH_CENTRE,
            category = "Period Care",
            title = "Everyday comfort and period care",
            summary = "Gentle, non-medical comfort ideas during bleeding days.",
            body = """
Listening to what your body needs on period days can make a real difference:
• Warmth: A wrapped warm water bottle or warm bath can soothe mild muscle tension.
• Hydration: Drinking clean water or warm herbal tea helps you feel refreshed.
• Rest: Give yourself permission to slow down when you feel tired.
• Comfortable clothing: Soft, loose-fitting clothes can ease abdominal discomfort.
• Nourishing meals: Eating balanced, familiar foods helps keep your energy steady.

Always speak with a qualified doctor, nurse, or pharmacist before taking any medicine for pain or discomfort.
            """.trimIndent(),
            reviewStatus = ReviewStatus.PENDING,
            sortOrder = 5
        ),
        HealthArticleEntity(
            id = "hc_reproductive_health",
            section = ArticleSections.HEALTH_CENTRE,
            category = "Reproductive Health",
            title = "General reproductive health education",
            summary = "Respectful foundational knowledge about body changes, health records, and asking trusted questions.",
            body = """
Reproductive health is about overall physical, mental, and social wellbeing related to the body's reproductive system. Keeping a private personal log of period start dates, end dates, and symptoms can be a helpful conversation starter whenever you visit a clinic.

Remember that educational apps cannot diagnose conditions or substitute for confidential advice from a qualified healthcare provider. Asking questions is a healthy, responsible part of caring for yourself.
            """.trimIndent(),
            reviewStatus = ReviewStatus.PENDING,
            sortOrder = 6
        ),
        HealthArticleEntity(
            id = "hc_medical_attention",
            section = ArticleSections.HEALTH_CENTRE,
            category = "When to Seek Care",
            title = "When to seek medical attention",
            summary = "Important warning signs that should be checked promptly by a qualified healthcare professional.",
            body = """
Please speak with a qualified nurse, doctor, or visit a health facility if you notice:
• Bleeding that soaks through a pad or tampon every hour for two or more consecutive hours.
• Severe pain that does not ease or stops you from continuing normal daily activities.
• A period lasting longer than 7 days repeatedly, or unexpected bleeding between periods.
• A sudden fever, chills, dizziness, fainting, or unusual strong odour.
• Very long gaps between periods after your cycle has previously settled, or periods stopping unexpectedly.

If you feel acutely unwell or in immediate danger, use the Emergency Assistance screen (112 in Ghana) or ask a trusted person to help you reach a clinic right away.
            """.trimIndent(),
            reviewStatus = ReviewStatus.PENDING,
            sortOrder = 7
        ),
        HealthArticleEntity(
            id = "hc_emotional",
            section = ArticleSections.HEALTH_CENTRE,
            category = "Emotional Wellbeing",
            title = "Emotional wellbeing through your cycle",
            summary = "Understanding gentle mood shifts and practising self-compassion.",
            body = """
Hormonal changes, poor sleep, physical discomfort, and daily responsibilities can all affect how you feel emotionally. Feeling quieter, more sensitive, or more tired on some days is common and nothing to be ashamed of.

Helpful habits include:
• Naming your mood in your Daily Check-In without judging it.
• Talking to a trusted friend, family member, teacher, or counsellor when stress feels heavy.
• Taking brief quiet breaks away from pressure.
• Seeking qualified professional support if sadness, worry, or distress lasts for weeks or feels overwhelming.
            """.trimIndent(),
            reviewStatus = ReviewStatus.PENDING,
            sortOrder = 8
        ),
        HealthArticleEntity(
            id = "hc_self_care",
            section = ArticleSections.HEALTH_CENTRE,
            category = "Self-Care",
            title = "Building kind self-care routines",
            summary = "Simple, realistic habits that respect your energy and everyday life.",
            body = """
Self-care does not need to be expensive or complicated. Small everyday choices support your whole wellbeing:
• Keeping a simple pouch with spare period supplies and clean underwear when going out.
• Drinking enough clean water throughout the day.
• Prioritising restful sleep whenever your schedule allows.
• Moving gently when it feels good and resting when you need recovery.
• Remembering that your cycle is a natural part of life, never something to hide in shame.
            """.trimIndent(),
            reviewStatus = ReviewStatus.PENDING,
            sortOrder = 9
        ),

        // MY FIRST PERIOD
        HealthArticleEntity(
            id = "fp_what_is_it",
            section = ArticleSections.FIRST_PERIOD,
            category = "Getting Started",
            title = "What menstruation is",
            summary = "A gentle, reassuring explanation of a healthy milestone of growing up.",
            body = """
Getting your first period is a completely normal part of growing up. It is your body's gentle sign that it is maturing and working the way it should.

You might feel curious, shy, proud, or a little surprised—and every single one of those feelings is okay. You are not alone; millions of girls and young people experience this same milestone.
            """.trimIndent(),
            reviewStatus = ReviewStatus.PENDING,
            sortOrder = 1
        ),
        HealthArticleEntity(
            id = "fp_what_happens",
            section = ArticleSections.FIRST_PERIOD,
            category = "What to Expect",
            title = "What happens during a first period",
            summary = "What you might notice in the first few days—and why it is completely okay if it looks light or brownish.",
            body = """
Your first period may be very light—sometimes just a few pink or brownish spots on your underwear—or it may be a steady light-to-medium flow. It commonly lasts between 2 and 7 days.

In the first year or two, periods are often irregular. You might have a longer gap before the second one arrives, and that is very common while your body finds its natural rhythm.
            """.trimIndent(),
            reviewStatus = ReviewStatus.PENDING,
            sortOrder = 2
        ),
        HealthArticleEntity(
            id = "fp_products",
            section = ArticleSections.FIRST_PERIOD,
            category = "Supplies",
            title = "Understanding menstrual products",
            summary = "An easy introduction to disposable pads, reusable cloth pads, and period underwear.",
            body = """
Many beginners start with pads because they are simple and comfortable to use:
• Disposable pads: Stick cleanly inside your underwear and are wrapped and placed in a waste bin when changed.
• Reusable cloth pads: Soft, washable fabric pads that snap inside underwear—a practical and eco-friendly option when washed and dried fully in clean conditions.
• Period underwear: Specially layered underwear designed to absorb flow comfortably.

Choose the clean, safe option that feels most comfortable and accessible to you.
            """.trimIndent(),
            reviewStatus = ReviewStatus.PENDING,
            sortOrder = 3
        ),
        HealthArticleEntity(
            id = "fp_hygiene",
            section = ArticleSections.FIRST_PERIOD,
            category = "Hygiene",
            title = "Basic menstrual hygiene",
            summary = "Simple steps to stay fresh, confident, and comfortable at school or home.",
            body = """
Staying clean and fresh is easy with a few simple steps:
• Wash your hands before and after changing your pad.
• Change your pad every 4 to 6 hours, or earlier if it feels full or damp.
• Wrap used disposable pads neatly before placing them in a bin (never flush them).
• Rinse and wash your body gently with clean water during bathing.
• Keep a spare pad and clean underwear in a small discrete pouch in your bag.
            """.trimIndent(),
            reviewStatus = ReviewStatus.PENDING,
            sortOrder = 4
        ),
        HealthArticleEntity(
            id = "fp_prepare",
            section = ArticleSections.FIRST_PERIOD,
            category = "Preparation",
            title = "How to prepare for your period",
            summary = "Packing a small comfort pouch so you always feel calm and ready.",
            body = """
You can make a small, private period kit to carry in your school bag or keep at home:
• 2 or 3 clean pads.
• A clean spare pair of underwear.
• A small sealable bag or paper wrapper for privacy.
• Tissues or clean wipes (fragrance-free).

Having these nearby helps you feel calm and confident even if your period starts unexpectedly.
            """.trimIndent(),
            reviewStatus = ReviewStatus.PENDING,
            sortOrder = 5
        ),
        HealthArticleEntity(
            id = "fp_record",
            section = ArticleSections.FIRST_PERIOD,
            category = "Tracking",
            title = "How to record your first period",
            summary = "Simple step-by-step instructions to save your start date safely in Cycle & Care.",
            body = """
Recording your period takes just a moment:
1. Open the Today or Cycle tab and tap 'Record Period Start'.
2. Pick the actual date you noticed bleeding—even if it was yesterday or earlier this week.
3. Leave the end date blank until your period actually stops.
4. When your period finishes, open the record and select the end date separately.

Your records stay completely private on your phone.
            """.trimIndent(),
            reviewStatus = ReviewStatus.PENDING,
            sortOrder = 6
        ),
        HealthArticleEntity(
            id = "fp_qa",
            section = ArticleSections.FIRST_PERIOD,
            category = "Questions & Answers",
            title = "Common questions and reassuring answers",
            summary = "Honest, encouraging answers to questions young people often wonder about.",
            body = """
Q: Can I still go to school and see my friends?
A: Yes! With a fresh pad and a spare in your bag, you can continue your day comfortably.

Q: Will everyone know I am on my period?
A: No. It is completely private, and you can choose who you want to tell.

Q: What if my period stains my clothes?
A: Stains happen to almost everyone at some point—there is nothing to feel ashamed of. Tie a sweater or cloth around your waist, wash your clothes in cool water with soap, and change when you can.

Q: Is it okay if my periods do not come every month at first?
A: Yes, it is very common for early periods to be irregular. Speak with a trusted adult or nurse if you ever feel worried.
            """.trimIndent(),
            reviewStatus = ReviewStatus.PENDING,
            sortOrder = 7
        ),
        HealthArticleEntity(
            id = "fp_trusted_adult",
            section = ArticleSections.FIRST_PERIOD,
            category = "Support",
            title = "When to speak to a trusted adult or nurse",
            summary = "You never have to carry worries alone—knowing when and who to ask for help.",
            body = """
It is always a good idea to talk to a parent, guardian, older sister, aunt, school nurse, or trusted teacher when:
• You need menstrual supplies or a quiet place to change.
• Cramps or pain make it hard to focus or stay at school.
• Bleeding feels very heavy, lasts longer than 7 days, or makes you feel dizzy.
• You have questions or feel worried about anything happening in your body.

You deserve kindness, respect, and reliable support.
            """.trimIndent(),
            reviewStatus = ReviewStatus.PENDING,
            sortOrder = 8
        ),

        // WELLNESS & FITNESS
        HealthArticleEntity(
            id = "wl_movement",
            section = ArticleSections.WELLNESS,
            category = "Gentle Movement",
            title = "Gentle physical activity at your own pace",
            summary = "Optional, low-pressure movement ideas you can choose based on how your body feels today.",
            body = """
Movement should support your comfort, never feel like a rule or punishment. Choose what feels kind to you:
• A slow, relaxed walk outdoors or indoors.
• Light shoulder rolls and ankle circles.
• Quiet dancing to a favourite calm song.
• Resting completely if your body asks for stillness.

There are no required workouts or step goals in Cycle & Care.
            """.trimIndent(),
            reviewStatus = ReviewStatus.PENDING,
            sortOrder = 1
        ),
        HealthArticleEntity(
            id = "wl_stretching",
            section = ArticleSections.WELLNESS,
            category = "Stretching",
            title = "Comforting stretches for lower back and hips",
            summary = "Easy, soothing stretches that invite tension to soften without strain.",
            body = """
If gentle stretching feels good, try moving slowly while breathing steadily:
• Seated side stretch: Reach one arm gently overhead and breathe into your ribs.
• Knee-to-chest rest: Lying on your back, draw one or both knees gently toward your chest.
• Child's pose rest: Kneel on a soft mat or folded towel and rest your forehead calmly on your hands.

Stop right away if any movement feels sharp, dizzy, or uncomfortable.
            """.trimIndent(),
            reviewStatus = ReviewStatus.PENDING,
            sortOrder = 2
        ),
        HealthArticleEntity(
            id = "wl_rest_sleep",
            section = ArticleSections.WELLNESS,
            category = "Rest & Sleep",
            title = "Restorative sleep and gentle rest",
            summary = "Creating calm evening habits so your body can recharge naturally.",
            body = """
Quality rest helps your body recover and supports emotional steadiness:
• Keep a calm wind-down routine (dimmer light, quiet stretching, or reading).
• Try a comfortable side-lying position with a pillow between your knees if you have mild cramps.
• Even a short afternoon rest can refresh a tired mind.
            """.trimIndent(),
            reviewStatus = ReviewStatus.PENDING,
            sortOrder = 3
        ),
        HealthArticleEntity(
            id = "wl_hydration",
            section = ArticleSections.WELLNESS,
            category = "Hydration",
            title = "Gentle hydration throughout the day",
            summary = "Keeping clean water or warm tea close at hand for everyday comfort.",
            body = """
Staying comfortably hydrated supports energy, focus, and digestion. Sip clean drinking water regularly across the day, or enjoy warm unsweetened ginger, chamomile, or peppermint tea if soothing warmth feels nice.
            """.trimIndent(),
            reviewStatus = ReviewStatus.PENDING,
            sortOrder = 4
        ),
        HealthArticleEntity(
            id = "wl_nutrition",
            section = ArticleSections.WELLNESS,
            category = "General Nutrition",
            title = "Balanced, nourishing everyday eating",
            summary = "Respectful general nutrition guidance with zero restriction or body pressure.",
            body = """
Regular, balanced meals using the fresh foods available in your community help keep your energy steady:
• Include fruits, leafy greens, and vegetables where available.
• Enjoy whole grains, beans, lentils, groundnuts, fish, eggs, or other familiar protein foods.
• Eat enough to feel nourished and satisfied—never skip meals or follow harsh restrictions.

Every body deserves steady nourishment and care without weight-loss pressure.
            """.trimIndent(),
            reviewStatus = ReviewStatus.PENDING,
            sortOrder = 5
        ),
        HealthArticleEntity(
            id = "wl_stress",
            section = ArticleSections.WELLNESS,
            category = "Stress Management",
            title = "Calming breathing for busy days",
            summary = "A simple 2-minute breathing pause to settle tension anytime, offline.",
            body = """
When stress builds up, slow breathing sends a gentle signal of safety to your nervous system:
• Breathe in softly through your nose for 4 seconds.
• Rest briefly for 2 seconds.
• Breathe out slowly through your mouth for 6 seconds.
• Repeat 4 to 6 times at a comfortable pace.

You can also try our built-in Guided Breathing timer right inside the Wellness tab.
            """.trimIndent(),
            reviewStatus = ReviewStatus.PENDING,
            sortOrder = 6
        ),
        HealthArticleEntity(
            id = "wl_emotional",
            section = ArticleSections.WELLNESS,
            category = "Emotional Wellbeing",
            title = "Speaking kindly to yourself",
            summary = "Small grounding reminders for days when emotions feel tender.",
            body = """
Try asking yourself one gentle question today: "What is one small, kind thing I can do for myself right now?"
Whether it is stepping outside for fresh air, drinking a glass of water, texting a supportive friend, or taking a quiet break, small acts of care add up.
            """.trimIndent(),
            reviewStatus = ReviewStatus.PENDING,
            sortOrder = 7
        ),
        HealthArticleEntity(
            id = "wl_selfcare",
            section = ArticleSections.WELLNESS,
            category = "Self-Care",
            title = "Creating a calm personal comfort menu",
            summary = "Ideas you can return to whenever you need grounding or comfort.",
            body = """
Pick one idea from this gentle menu whenever you need a moment for yourself:
• Warm tea and ten minutes without screens.
• A soothing shower or warm face cloth.
• Writing a few honest lines in your Daily Check-In notes.
• Listening to calming music.
• Sitting comfortably near fresh air or natural light.
            """.trimIndent(),
            reviewStatus = ReviewStatus.PENDING,
            sortOrder = 8
        )
    )
}
