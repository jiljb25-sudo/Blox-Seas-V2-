package com.example.data

object GameCatalog {

    val quests: List<QuestDefinition> = listOf(
        QuestDefinition(
            id = "q_bandits",
            title = "Island Bandit Trouble",
            description = "Bandits are raiding the eastern meadows. Defeat 5 Island Bandits to protect Starter Village!",
            minLevel = 1,
            targetArchetype = EnemyArchetype.BANDIT,
            targetCount = 5,
            rewardXp = 180,
            rewardBeli = 500
        ),
        QuestDefinition(
            id = "q_pirates",
            title = "Coastal Raiders",
            description = "Tough Pirates have landed near the northern coves. Defeat 5 Tough Pirates to push them back.",
            minLevel = 3,
            targetArchetype = EnemyArchetype.TOUGH_PIRATE,
            targetCount = 5,
            rewardXp = 450,
            rewardBeli = 1200
        ),
        QuestDefinition(
            id = "q_boss",
            title = "Bounty: Captain Ironjaw",
            description = "Climb Summit Peak to the northwest and defeat the dread pirate boss Captain Ironjaw!",
            minLevel = 5,
            targetArchetype = EnemyArchetype.BOSS_CAPTAIN_IRONJAW,
            targetCount = 1,
            rewardXp = 1400,
            rewardBeli = 3500
        )
    )

    val fruits: List<FruitItem> = listOf(
        FruitItem(
            id = "fruit_spin",
            name = "Spin-Spin Fruit",
            priceBeli = 1200,
            skillName = "Cyclone Spin",
            description = "Creates a slicing wind vortex around you, damaging and knocking back nearby foes.",
            energyCost = 22f,
            cooldownSec = 4.2f,
            basePower = 28,
            elementColorArgb = 0xFF38BDF8.toInt()
        ),
        FruitItem(
            id = "fruit_chop",
            name = "Chop-Chop Fruit",
            priceBeli = 2000,
            skillName = "Festival Barrage",
            description = "Unleashes rapid phantom strikes in a wide front arc.",
            energyCost = 26f,
            cooldownSec = 4.8f,
            basePower = 38,
            elementColorArgb = 0xFFA78BFA.toInt()
        ),
        FruitItem(
            id = "fruit_flame",
            name = "Flame-Flame Fruit",
            priceBeli = 4800,
            skillName = "Fire Fist",
            description = "Launches a blazing crimson shockwave that scorches all pirates in front of you.",
            energyCost = 32f,
            cooldownSec = 5.4f,
            basePower = 56,
            elementColorArgb = 0xFFFF6B2C.toInt()
        ),
        FruitItem(
            id = "fruit_ice",
            name = "Ice-Ice Fruit",
            priceBeli = 7200,
            skillName = "Glacial Nova",
            description = "Shatters the ground with crystalline frost spikes, freezing enemies in place briefly.",
            energyCost = 36f,
            cooldownSec = 6.2f,
            basePower = 74,
            elementColorArgb = 0xFF2CE6D8.toInt()
        )
    )

    val swords: List<SwordItem> = listOf(
        SwordItem(
            id = "sword_cutlass",
            name = "Pirate Cutlass",
            priceBeli = 900,
            bonusDamage = 11,
            rangeBonus = 0.7f,
            description = "A reliable curved iron blade favored by First Sea rookies.",
            bladeColorArgb = 0xFFD9E2EC.toInt()
        ),
        SwordItem(
            id = "sword_katana",
            name = "Ronin Katana",
            priceBeli = 2400,
            bonusDamage = 22,
            rangeBonus = 1.0f,
            description = "Razor-sharp tempered steel forged for fast sweeping combos.",
            bladeColorArgb = 0xFF7DD3FC.toInt()
        ),
        SwordItem(
            id = "sword_sabre",
            name = "Golden Sabre",
            priceBeli = 5500,
            bonusDamage = 38,
            rangeBonus = 1.35f,
            description = "An ornate gilded blade radiating golden haki-like slashes.",
            bladeColorArgb = 0xFFFFC845.toInt()
        )
    )

    val fightingStyles: List<FightingStyleItem> = listOf(
        FightingStyleItem(
            id = "style_brawler",
            name = "Brawler Combat",
            priceBeli = 0,
            damageMultiplier = 1.0f,
            speedMultiplier = 1.0f,
            description = "Classic street-pirate punches and haymakers. Solid and dependable.",
            auraColorArgb = 0xFFE2E8F0.toInt()
        ),
        FightingStyleItem(
            id = "style_black_leg",
            name = "Black Leg Style",
            priceBeli = 1800,
            damageMultiplier = 1.35f,
            speedMultiplier = 1.25f,
            description = "Acrobatic high-speed strikes fueled by blazing footwork.",
            auraColorArgb = 0xFFFF7849.toInt()
        ),
        FightingStyleItem(
            id = "style_fishman",
            name = "Tidal Karate",
            priceBeli = 4200,
            damageMultiplier = 1.70f,
            speedMultiplier = 1.15f,
            description = "Channels ocean pressure into crushing palm shockwaves.",
            auraColorArgb = 0xFF2CE6D8.toInt()
        )
    )

    val boats: List<BoatItem> = listOf(
        BoatItem(
            id = "boat_dinghy",
            name = "Wooden Dinghy",
            priceBeli = 500,
            speed = 12.5f,
            description = "Nimble wooden skiff for exploring Starter Island's coastline.",
            hullColorArgb = 0xFF8B5A2B.toInt(),
            sailColorArgb = 0xFFF5F0E1.toInt()
        ),
        BoatItem(
            id = "boat_sloop",
            name = "Corsair Sloop",
            priceBeli = 1800,
            speed = 16.5f,
            description = "Fast single-masted pirate cruiser with reinforced oak hull.",
            hullColorArgb = 0xFF5D3A1A.toInt(),
            sailColorArgb = 0xFF38BDF8.toInt()
        ),
        BoatItem(
            id = "boat_brig",
            name = "Grand Brigantine",
            priceBeli = 4800,
            speed = 21.0f,
            description = "A proud crimson-sailed warship built to conquer the First Sea.",
            hullColorArgb = 0xFF3E2723.toInt(),
            sailColorArgb = 0xFFD9383A.toInt()
        )
    )

    val npcs: List<NpcDefinition> = listOf(
        NpcDefinition(
            id = "npc_quest",
            name = "Commander Marco",
            roleTitle = "Quest Giver",
            type = NpcType.QUEST_GIVER,
            x = -6.5f,
            z = -5.5f,
            facingYawDeg = 42f,
            greeting = "Ahoy, rookie! Starter Island needs brave pirates to drive out the bandit crews. Ready for a bounty?",
            coatColorArgb = 0xFF1D4ED8.toInt(),
            hatStyle = HairStyle.CAPTAIN_HAT,
            accentColorArgb = 0xFFFFC845.toInt()
        ),
        NpcDefinition(
            id = "npc_fruit",
            name = "Zephyr the Mystic",
            roleTitle = "Blox Fruit Dealer",
            type = NpcType.FRUIT_DEALER,
            x = -15.5f,
            z = 7.5f,
            facingYawDeg = 115f,
            greeting = "Seek powers beyond mortal steel? My Blox Fruits grant elemental techniques in exchange for Beli.",
            coatColorArgb = 0xFF7C3AED.toInt(),
            hatStyle = HairStyle.PIRATE_BANDANA,
            accentColorArgb = 0xFF2CE6D8.toInt()
        ),
        NpcDefinition(
            id = "npc_sword",
            name = "Master Kenji",
            roleTitle = "Sword Dealer",
            type = NpcType.SWORD_DEALER,
            x = 14.5f,
            z = -9.5f,
            facingYawDeg = -130f,
            greeting = "A pirate's resolve is forged like steel. Choose a blade worthy of your bounty!",
            coatColorArgb = 0xFF0F766E.toInt(),
            hatStyle = HairStyle.PONYTAIL,
            accentColorArgb = 0xFF7DD3FC.toInt()
        ),
        NpcDefinition(
            id = "npc_fighting",
            name = "Sensei Jin",
            roleTitle = "Fighting Style Teacher",
            type = NpcType.FIGHTING_TEACHER,
            x = -19.5f,
            z = -18.0f,
            facingYawDeg = 55f,
            greeting = "Your fists and feet are your most loyal weapons. Train with me to master advanced fighting styles!",
            coatColorArgb = 0xFFB45309.toInt(),
            hatStyle = HairStyle.SPIKY_ANIME,
            accentColorArgb = 0xFFFF6B2C.toInt()
        ),
        NpcDefinition(
            id = "npc_boat",
            name = "Shipwright Taro",
            roleTitle = "Boat Dealer",
            type = NpcType.BOAT_DEALER,
            x = 3.0f,
            z = 51.0f,
            facingYawDeg = 180f,
            greeting = "Looking to sail the First Sea? Pick a vessel and I'll launch it right beside the wooden dock!",
            coatColorArgb = 0xFF475569.toInt(),
            hatStyle = HairStyle.STRAW_HAT,
            accentColorArgb = 0xFF38BDF8.toInt()
        )
    )

    val skinToneOptions: List<Pair<String, Int>> = listOf(
        "Warm Peach" to 0xFFF3C6A5.toInt(),
        "Sun Tan" to 0xFFD99B6C.toInt(),
        "Fair Ivory" to 0xFFFFDFC4.toInt(),
        "Bronze" to 0xFF9E6B47.toInt(),
        "Deep Umber" to 0xFF6B4226.toInt()
    )

    val hairColorOptions: List<Pair<String, Int>> = listOf(
        "Obsidian" to 0xFF1F2430.toInt(),
        "Crimson" to 0xFFDC2626.toInt(),
        "Gold" to 0xFFFACC15.toInt(),
        "Sea Cyan" to 0xFF06B6D4.toInt(),
        "Snow White" to 0xFFF1F5F9.toInt(),
        "Moss Green" to 0xFF16A34A.toInt()
    )

    val coatColorOptions: List<Pair<String, Int>> = listOf(
        "Pirate Crimson" to 0xFFD9383A.toInt(),
        "Navy Captain" to 0xFF1E3A8A.toInt(),
        "Emerald Vest" to 0xFF059669.toInt(),
        "Royal Violet" to 0xFF6D28D9.toInt(),
        "Midnight Coat" to 0xFF1E293B.toInt(),
        "Sunburst Gold" to 0xFFD97706.toInt()
    )

    fun fruitById(id: String?): FruitItem? = fruits.firstOrNull { it.id == id }
    fun swordById(id: String?): SwordItem? = swords.firstOrNull { it.id == id }
    fun styleById(id: String?): FightingStyleItem = fightingStyles.firstOrNull { it.id == id } ?: fightingStyles.first()
    fun boatById(id: String?): BoatItem? = boats.firstOrNull { it.id == id }
    fun questById(id: String?): QuestDefinition? = quests.firstOrNull { it.id == id }
}
