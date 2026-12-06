package com.aether.launcher.ui.theme

import com.aether.launcher.R

// Generated from the Google Fonts seasonal collections (see README, "Fonts"). Non-reserved
// fonts are subset to Latin (the Lunar New Year brushes keep a few festive characters).

/** How a living face moves. */
sealed interface Living {
    /** An axis that slowly sweeps back and forth on its own. */
    data class Morph(val axis: String, val min: Float, val max: Float, val blurb: String) : Living
    /** Turns as you tilt the phone (XROT / YROT). */
    data object Tilt : Living
    /** An axis that follows the battery: low when empty, high when full. */
    data class Charge(val axis: String, val min: Float, val max: Float, val blurb: String) : Living
    /** Not living, just pinned to one setting that looks best big. */
    data class Fixed(val axis: String, val value: Float) : Living
}

/** A font that ships inside the app. [scale] sizes the clock so every face fills about the same width. */
class BundledFace(val name: String, val res: Int, val scale: Float, val color: Boolean = false, val living: Living? = null)

object FontCatalog {
    val bundled: List<BundledFace> = listOf(
        BundledFace("Agbalumo", R.font.face_agbalumo, 0.9f),
        BundledFace("Akaya Telivigala", R.font.face_akaya_telivigala, 1.08f),
        BundledFace("Alkatra", R.font.face_alkatra, 0.86f),
        BundledFace("Almendra", R.font.face_almendra, 1.1f),
        BundledFace("Amatic SC", R.font.face_amatic_sc, 1.06f),
        BundledFace("Are You Serious", R.font.face_are_you_serious, 1.08f),
        BundledFace("Asimovian", R.font.face_asimovian, 0.96f),
        BundledFace("Asset", R.font.face_asset, 0.5f),
        BundledFace("Bagel Fat One", R.font.face_bagel_fat_one, 0.78f),
        BundledFace("Bahiana", R.font.face_bahiana, 1.1f),
        BundledFace("Ballet", R.font.face_ballet, 1.1f, living = Living.Fixed("opsz", 72f)),
        BundledFace("Barriecito", R.font.face_barriecito, 0.96f),
        BundledFace("Barrio", R.font.face_barrio, 0.96f),
        BundledFace("Berkshire Swash", R.font.face_berkshire_swash, 1.02f),
        BundledFace("BhuTuka Expanded One", R.font.face_bhutuka_expanded_one, 0.74f),
        BundledFace("Birthstone Bounce", R.font.face_birthstone_bounce, 1.1f),
        BundledFace("Black Han Sans", R.font.face_black_han_sans, 0.8f),
        BundledFace("Bonbon", R.font.face_bonbon, 0.84f),
        BundledFace("Bungee", R.font.face_bungee, 0.72f),
        BundledFace("Bungee Outline", R.font.face_bungee_outline, 0.72f),
        BundledFace("Bungee Spice", R.font.face_bungee_spice, 0.72f, color = true),
        BundledFace("Butcherman", R.font.face_butcherman, 0.9f),
        BundledFace("Butterfly Kids", R.font.face_butterfly_kids, 1.1f),
        BundledFace("Calistoga", R.font.face_calistoga, 0.82f),
        BundledFace("Carter One", R.font.face_carter_one, 0.9f),
        BundledFace("Caveat Brush", R.font.face_caveat_brush, 1.1f),
        BundledFace("Ceviche One", R.font.face_ceviche_one, 1.04f),
        BundledFace("Chicle", R.font.face_chicle, 1.1f),
        BundledFace("Codystar", R.font.face_codystar, 1.04f),
        BundledFace("Coiny", R.font.face_coiny, 0.84f),
        BundledFace("Courgette", R.font.face_courgette, 0.92f),
        BundledFace("Dancing Script", R.font.face_dancing_script, 1.0f),
        BundledFace("Diplomata SC", R.font.face_diplomata_sc, 0.5f),
        BundledFace("DynaPuff", R.font.face_dynapuff, 0.96f, living = Living.Charge("wght", 400f, 700f, "puffs up as it charges")),
        BundledFace("Eagle Lake", R.font.face_eagle_lake, 0.74f),
        BundledFace("Eater", R.font.face_eater, 0.94f),
        BundledFace("Elsie Swash Caps", R.font.face_elsie_swash_caps, 0.94f),
        BundledFace("Emilys Candy", R.font.face_emilys_candy, 0.98f),
        BundledFace("Erica One", R.font.face_erica_one, 0.74f),
        BundledFace("Ewert", R.font.face_ewert, 0.76f),
        BundledFace("Fascinate Inline", R.font.face_fascinate_inline, 0.9f),
        BundledFace("Festive", R.font.face_festive, 1.02f),
        BundledFace("Flavors", R.font.face_flavors, 1.1f),
        BundledFace("Fleur De Leah", R.font.face_fleur_de_leah, 0.94f),
        BundledFace("Frank Ruhl Libre", R.font.face_frank_ruhl_libre, 0.92f),
        BundledFace("Freckle Face", R.font.face_freckle_face, 1.0f),
        BundledFace("Gasoek One", R.font.face_gasoek_one, 0.68f),
        BundledFace("Grandiflora One", R.font.face_grandiflora_one, 0.94f),
        BundledFace("Great Vibes", R.font.face_great_vibes, 1.1f),
        BundledFace("Grey Qo", R.font.face_grey_qo, 1.1f),
        BundledFace("Gveret Levin", R.font.face_gveret_levin, 1.1f),
        BundledFace("Henny Penny", R.font.face_henny_penny, 0.78f),
        BundledFace("Imperial Script", R.font.face_imperial_script, 1.02f),
        BundledFace("Irish Grover", R.font.face_irish_grover, 0.98f),
        BundledFace("Jaini", R.font.face_jaini, 1.1f),
        BundledFace("Jolly Lodger", R.font.face_jolly_lodger, 1.08f),
        BundledFace("Kablammo", R.font.face_kablammo, 0.92f, living = Living.Morph("MORF", 0f, 60f, "wobbles like a cartoon")),
        BundledFace("Kaushan Script", R.font.face_kaushan_script, 0.9f),
        BundledFace("Kings", R.font.face_kings, 1.0f),
        BundledFace("Knewave", R.font.face_knewave, 0.86f),
        BundledFace("Kranky", R.font.face_kranky, 0.94f),
        BundledFace("Kumar One", R.font.face_kumar_one, 0.74f),
        BundledFace("Long Cang", R.font.face_long_cang, 1.1f),
        BundledFace("Love Light", R.font.face_love_light, 0.82f),
        BundledFace("Lovers Quarrel", R.font.face_lovers_quarrel, 1.1f),
        BundledFace("Ma Shan Zheng", R.font.face_ma_shan_zheng, 1.1f),
        BundledFace("Manufacturing Consent", R.font.face_manufacturing_consent, 0.98f),
        BundledFace("Mea Culpa", R.font.face_mea_culpa, 1.1f),
        BundledFace("Meddon", R.font.face_meddon, 0.84f),
        BundledFace("Menbere", R.font.face_menbere, 0.74f),
        BundledFace("Meow Script", R.font.face_meow_script, 0.98f),
        BundledFace("Merienda", R.font.face_merienda, 0.88f),
        BundledFace("Miltonian Tattoo", R.font.face_miltonian_tattoo, 0.82f),
        BundledFace("Modak", R.font.face_modak, 0.92f),
        BundledFace("Mogra", R.font.face_mogra, 0.92f),
        BundledFace("Molle", R.font.face_molle, 0.76f),
        BundledFace("Mountains of Christmas", R.font.face_mountains_of_christmas, 1.1f),
        BundledFace("Mystery Quest", R.font.face_mystery_quest, 1.06f),
        BundledFace("Neonderthaw", R.font.face_neonderthaw, 1.02f),
        BundledFace("New Rocker", R.font.face_new_rocker, 0.92f),
        BundledFace("Nosifer", R.font.face_nosifer, 0.6f),
        BundledFace("Oi", R.font.face_oi, 0.56f),
        BundledFace("Ojuju", R.font.face_ojuju, 1.0f, living = Living.Charge("wght", 200f, 800f, "bolder as it charges")),
        BundledFace("Oooh Baby", R.font.face_oooh_baby, 0.94f),
        BundledFace("Passion One", R.font.face_passion_one, 1.1f),
        BundledFace("Pinyon Script", R.font.face_pinyon_script, 0.84f),
        BundledFace("Playball", R.font.face_playball, 0.88f),
        BundledFace("Purple Purse", R.font.face_purple_purse, 0.78f),
        BundledFace("Quintessential", R.font.face_quintessential, 1.0f),
        BundledFace("Ranchers", R.font.face_ranchers, 0.96f),
        BundledFace("Road Rage", R.font.face_road_rage, 1.1f),
        BundledFace("Rozha One", R.font.face_rozha_one, 0.98f),
        BundledFace("Rubik Beastly", R.font.face_rubik_beastly, 0.72f),
        BundledFace("Rubik Burned", R.font.face_rubik_burned, 0.72f),
        BundledFace("Rubik Distressed", R.font.face_rubik_distressed, 0.72f),
        BundledFace("Rubik Gemstones", R.font.face_rubik_gemstones, 0.72f),
        BundledFace("Rubik Moonrocks", R.font.face_rubik_moonrocks, 0.72f),
        BundledFace("Rubik Puddles", R.font.face_rubik_puddles, 0.72f),
        BundledFace("Ruslan Display", R.font.face_ruslan_display, 0.94f),
        BundledFace("Sancreek", R.font.face_sancreek, 0.96f),
        BundledFace("Sankofa Display", R.font.face_sankofa_display, 1.0f),
        BundledFace("Sarina", R.font.face_sarina, 0.58f),
        BundledFace("Savate", R.font.face_savate, 0.96f, living = Living.Charge("wght", 200f, 900f, "bolder as it charges")),
        BundledFace("Shadows Into Light", R.font.face_shadows_into_light, 1.1f),
        BundledFace("Shadows Into Light Two", R.font.face_shadows_into_light_two, 0.96f),
        BundledFace("Shrikhand", R.font.face_shrikhand, 0.72f),
        BundledFace("Sigmar One", R.font.face_sigmar_one, 0.76f),
        BundledFace("Single Day", R.font.face_single_day, 1.1f),
        BundledFace("Sirivennela", R.font.face_sirivennela, 1.1f),
        BundledFace("Spicy Rice", R.font.face_spicy_rice, 0.9f),
        BundledFace("Splash", R.font.face_splash, 0.82f),
        BundledFace("Stick", R.font.face_stick, 0.72f),
        BundledFace("Tillana", R.font.face_tillana, 1.02f),
        BundledFace("Tilt Warp", R.font.face_tilt_warp, 0.94f, living = Living.Tilt),
        BundledFace("Trade Winds", R.font.face_trade_winds, 0.86f),
        BundledFace("Twinkle Star", R.font.face_twinkle_star, 0.94f),
        BundledFace("Underdog", R.font.face_underdog, 1.02f),
        BundledFace("Updock", R.font.face_updock, 1.1f),
        BundledFace("Varela Round", R.font.face_varela_round, 0.78f),
        BundledFace("WindSong", R.font.face_windsong, 0.94f),
        BundledFace("Zen Tokyo Zoo", R.font.face_zen_tokyo_zoo, 1.1f),
        BundledFace("Zhi Mang Xing", R.font.face_zhi_mang_xing, 1.1f),
    )
    private val byName = bundled.associateBy { it.name.lowercase() }

    /** The bundled face called [name], ignoring case, or null. */
    fun bundled(name: String): BundledFace? = byName[name.lowercase()]
}
