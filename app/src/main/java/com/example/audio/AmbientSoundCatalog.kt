package com.example.audio

enum class AmbientCategory(val label: String) {
    RAIN_STORMS("Rain & Storms"),
    WATER_SHORES("Water & Shores"),
    WIND_FOREST("Wind & Forests"),
    HEARTH_COZY("Hearth & Cozy"),
    STUDY_FOCUS("Study & Focus")
}

enum class SynthesisType {
    SOFT_RAIN,
    HEAVY_THUNDERSTORM,
    TIN_ROOF_RAIN,
    WINDOW_RAIN,
    OCEAN_SHORE,
    DEEP_SEA_SWELL,
    BABBLING_BROOK,
    WATERFALL,
    SNOWY_WIND,
    PINE_BREEZE,
    AUTUMN_LEAVES,
    FIREPLACE_CRACKLE,
    CAMPFIRE_EMBERS,
    NIGHT_CRICKETS,
    DISTANT_OWLS,
    DAWN_BIRDS,
    SUMMER_CICADAS,
    ROLLING_THUNDER,
    QUIET_LIBRARY,
    PAGE_TURNS,
    COFFEE_SHOP,
    TRAIN_JOURNEY,
    VINYL_CRACKLE,
    CLOCK_TICK,
    CAT_PURR,
    SINGING_BOWL,
    WIND_CHIMES,
    BROWN_NOISE,
    PINK_NOISE,
    HARBOR_FOGHORN
}

data class AmbientSoundItem(
    val id: String,
    val name: String,
    val subtitle: String,
    val category: AmbientCategory,
    val synthesisType: SynthesisType
)

object AmbientSoundCatalog {
    val allSounds: List<AmbientSoundItem> = listOf(
        // Rain & Storms (6)
        AmbientSoundItem("gentle_rain", "Gentle Rain", "Soft steady rainfall on leaves", AmbientCategory.RAIN_STORMS, SynthesisType.SOFT_RAIN),
        AmbientSoundItem("thunderstorm", "Midnight Storm", "Rich downpour with distant thunder", AmbientCategory.RAIN_STORMS, SynthesisType.HEAVY_THUNDERSTORM),
        AmbientSoundItem("tin_roof_rain", "Tin Roof Rain", "Rhythmic patter on a cabin roof", AmbientCategory.RAIN_STORMS, SynthesisType.TIN_ROOF_RAIN),
        AmbientSoundItem("window_rain", "Rain on Window", "Muffled droplets against glass", AmbientCategory.RAIN_STORMS, SynthesisType.WINDOW_RAIN),
        AmbientSoundItem("rolling_thunder", "Rolling Thunder", "Low distant rumbles across hills", AmbientCategory.RAIN_STORMS, SynthesisType.ROLLING_THUNDER),
        AmbientSoundItem("rainy_train", "Rainy Train Car", "Gentle rails & rain against glass", AmbientCategory.RAIN_STORMS, SynthesisType.TRAIN_JOURNEY),

        // Water & Shores (6)
        AmbientSoundItem("ocean_shore", "Ocean Shore", "Rhythmic waves washing over sand", AmbientCategory.WATER_SHORES, SynthesisType.OCEAN_SHORE),
        AmbientSoundItem("deep_swell", "Deep Sea Swell", "Slow nocturnal tide & surf", AmbientCategory.WATER_SHORES, SynthesisType.DEEP_SEA_SWELL),
        AmbientSoundItem("babbling_brook", "Forest Brook", "Clear stream over smooth pebbles", AmbientCategory.WATER_SHORES, SynthesisType.BABBLING_BROOK),
        AmbientSoundItem("waterfall", "Mountain Waterfall", "Full rushing cascade mist", AmbientCategory.WATER_SHORES, SynthesisType.WATERFALL),
        AmbientSoundItem("harbor_foghorn", "Midnight Harbor", "Lapping pier water & distant horn", AmbientCategory.WATER_SHORES, SynthesisType.HARBOR_FOGHORN),
        AmbientSoundItem("tibetan_bowl", "Singing Bowl", "Warm resonant bronze harmonics", AmbientCategory.WATER_SHORES, SynthesisType.SINGING_BOWL),

        // Wind & Forests (6)
        AmbientSoundItem("snowy_wind", "Snowy Wind", "Crisp winter gusts outside the pane", AmbientCategory.WIND_FOREST, SynthesisType.SNOWY_WIND),
        AmbientSoundItem("pine_breeze", "Pine Canopy", "Airy breeze through tall evergreens", AmbientCategory.WIND_FOREST, SynthesisType.PINE_BREEZE),
        AmbientSoundItem("autumn_leaves", "Autumn Leaves", "Dry foliage rustling in twilight", AmbientCategory.WIND_FOREST, SynthesisType.AUTUMN_LEAVES),
        AmbientSoundItem("night_crickets", "Night Meadow", "Warm evening cricket chorus", AmbientCategory.WIND_FOREST, SynthesisType.NIGHT_CRICKETS),
        AmbientSoundItem("distant_owls", "Owl Hollow", "Still woodland night & soft hoots", AmbientCategory.WIND_FOREST, SynthesisType.DISTANT_OWLS),
        AmbientSoundItem("dawn_birds", "Dawn Songbirds", "Gentle morning woodland chirps", AmbientCategory.WIND_FOREST, SynthesisType.DAWN_BIRDS),

        // Hearth & Cozy (6)
        AmbientSoundItem("fireplace", "Fireplace Crackle", "Warm hearth logs & popping sparks", AmbientCategory.HEARTH_COZY, SynthesisType.FIREPLACE_CRACKLE),
        AmbientSoundItem("campfire", "Campfire Embers", "Glowing outdoor fire & night air", AmbientCategory.HEARTH_COZY, SynthesisType.CAMPFIRE_EMBERS),
        AmbientSoundItem("cat_purr", "Sleeping Cat", "Steady cozy hearthside purring", AmbientCategory.HEARTH_COZY, SynthesisType.CAT_PURR),
        AmbientSoundItem("grandfather_clock", "Study Clock", "Soft wooden pendulum tick-tock", AmbientCategory.HEARTH_COZY, SynthesisType.CLOCK_TICK),
        AmbientSoundItem("vinyl_crackle", "Vintage Vinyl", "Warm analog needle hiss & dust", AmbientCategory.HEARTH_COZY, SynthesisType.VINYL_CRACKLE),
        AmbientSoundItem("wind_chimes", "Porch Chimes", "Delicate wooden & brass chimes", AmbientCategory.HEARTH_COZY, SynthesisType.WIND_CHIMES),

        // Study & Focus (6)
        AmbientSoundItem("quiet_library", "Quiet Library", "Hushed reading room air & warmth", AmbientCategory.STUDY_FOCUS, SynthesisType.QUIET_LIBRARY),
        AmbientSoundItem("page_turns", "Paper & Quill", "Soft parchment rustle & brush", AmbientCategory.STUDY_FOCUS, SynthesisType.PAGE_TURNS),
        AmbientSoundItem("coffee_shop", "Corner Café", "Warm distant espresso room hum", AmbientCategory.STUDY_FOCUS, SynthesisType.COFFEE_SHOP),
        AmbientSoundItem("summer_cicadas", "Late Summer", "Soft nostalgic afternoon cicadas", AmbientCategory.STUDY_FOCUS, SynthesisType.SUMMER_CICADAS),
        AmbientSoundItem("brown_noise", "Warm Brown Noise", "Deep velvet low-frequency blanket", AmbientCategory.STUDY_FOCUS, SynthesisType.BROWN_NOISE),
        AmbientSoundItem("pink_noise", "Velvet Pink Noise", "Balanced soft acoustic curtain", AmbientCategory.STUDY_FOCUS, SynthesisType.PINK_NOISE)
    )
}
