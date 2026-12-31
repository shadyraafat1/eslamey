package com.example.widget

import androidx.annotation.DrawableRes
import androidx.compose.ui.graphics.Color
import com.example.R

enum class SakinaWidgetTheme(
    val id: String,
    val titleAr: String,
    val badgeAr: String,
    val subtitleAr: String,
    @DrawableRes val rootBackgroundRes: Int,
    @DrawableRes val pillBackgroundRes: Int,
    val primaryTextHex: Int,
    val secondaryTextHex: Int,
    val accentTextHex: Int,
    // Rich Compose Live Preview Palette
    val previewBaseColors: List<Color>,
    val previewIridescentOverlay: List<Color>,
    val previewBorderColor: Color,
    val previewPillColor: Color,
    val previewPrimaryText: Color,
    val previewSecondaryText: Color,
    val previewAccentText: Color
) {
    LIQUID_GLASS(
        id = "liquid_glass",
        titleAr = "ليكود جلاس (Liquid Glass)",
        badgeAr = "شفاف سائل",
        subtitleAr = "زجاج سائل متلألئ بحواف ضوئية ناعمة وانعكاس كريستالي فائق الوضوح",
        rootBackgroundRes = R.drawable.bg_widget_liquid_glass,
        pillBackgroundRes = R.drawable.bg_widget_pill_light,
        primaryTextHex = 0xFF0A1F33.toInt(),
        secondaryTextHex = 0xFF2E5270.toInt(),
        accentTextHex = 0xFF005B94.toInt(),
        previewBaseColors = listOf(Color(0xD6E4F4FF), Color(0xB3BBDDF7), Color(0xCC95C2EC)),
        previewIridescentOverlay = listOf(Color(0x99FFFFFF), Color(0x22FFFFFF), Color(0x00FFFFFF)),
        previewBorderColor = Color(0xE6FFFFFF),
        previewPillColor = Color(0x66FFFFFF),
        previewPrimaryText = Color(0xFF0A1F33),
        previewSecondaryText = Color(0xFF2E5270),
        previewAccentText = Color(0xFF005B94)
    ),
    OIL_GLASS(
        id = "oil_glass",
        titleAr = "أويل جلاس (Oil Glass)",
        badgeAr = "زيتي متقزّح",
        subtitleAr = "زجاج داكن بلمعة زيتية متقزّحة (سماوي وبنفسجي ووردي وذهبي)",
        rootBackgroundRes = R.drawable.bg_widget_oil_glass,
        pillBackgroundRes = R.drawable.bg_widget_pill_oil,
        primaryTextHex = 0xFFF8FAFC.toInt(),
        secondaryTextHex = 0xFFD0E7FF.toInt(),
        accentTextHex = 0xFF7DF9FF.toInt(),
        previewBaseColors = listOf(Color(0xE60F152B), Color(0xE61F123A), Color(0xE60D2532)),
        previewIridescentOverlay = listOf(Color(0x7300F0FF), Color(0x66B042FF), Color(0x73FF6EC7), Color(0x52FFD166)),
        previewBorderColor = Color(0xCC80F3FF),
        previewPillColor = Color(0x3D7DF9FF),
        previewPrimaryText = Color(0xFFF8FAFC),
        previewSecondaryText = Color(0xFFD0E7FF),
        previewAccentText = Color(0xFF7DF9FF)
    ),
    EMERALD_GOLD(
        id = "emerald_gold",
        titleAr = "الزمرد والذهب الملكي",
        badgeAr = "فخم كلاسيكي",
        subtitleAr = "زجاج أخضر زمردي شفاف بإطار ذهبي هادئ مستوحى من طابع سكينة",
        rootBackgroundRes = R.drawable.bg_widget_emerald_gold,
        pillBackgroundRes = R.drawable.bg_widget_pill_gold,
        primaryTextHex = 0xFFF7FBF8.toInt(),
        secondaryTextHex = 0xFFC5E3D6.toInt(),
        accentTextHex = 0xFFF2D06B.toInt(),
        previewBaseColors = listOf(Color(0xE60B3F30), Color(0xE6135943), Color(0xE607291F)),
        previewIridescentOverlay = listOf(Color(0x45E6C468), Color(0x14FFFFFF), Color(0x00000000)),
        previewBorderColor = Color(0xCCD4AF37),
        previewPillColor = Color(0x38D4AF37),
        previewPrimaryText = Color(0xFFF7FBF8),
        previewSecondaryText = Color(0xFFC5E3D6),
        previewAccentText = Color(0xFFF2D06B)
    ),
    ROSE_PEARL(
        id = "rose_pearl",
        titleAr = "زجاج اللؤلؤ الوردي",
        badgeAr = "باستيل ناعم",
        subtitleAr = "زجاج لؤلؤي وردي دافئ بحواف ناعمة وألوان مريحة للعين",
        rootBackgroundRes = R.drawable.bg_widget_rose_pearl,
        pillBackgroundRes = R.drawable.bg_widget_pill_light,
        primaryTextHex = 0xFF4A192C.toInt(),
        secondaryTextHex = 0xFF7D4559.toInt(),
        accentTextHex = 0xFF9E2B57.toInt(),
        previewBaseColors = listOf(Color(0xE0FFF1F4), Color(0xD6FADDE5), Color(0xDCF2C6D5)),
        previewIridescentOverlay = listOf(Color(0x88FFFFFF), Color(0x22FFD6E4), Color(0x00FFFFFF)),
        previewBorderColor = Color(0xDDF4A9C0),
        previewPillColor = Color(0x73FFFFFF),
        previewPrimaryText = Color(0xFF4A192C),
        previewSecondaryText = Color(0xFF7D4559),
        previewAccentText = Color(0xFF9E2B57)
    ),
    OBSIDIAN_GLASS(
        id = "obsidian_glass",
        titleAr = "الزجاج الداكن المدخّن",
        badgeAr = "ليلي أنيق",
        subtitleAr = "زجاج أسود مدخّن (Smoked Obsidian) بحواف فضية راقية للوضع الليلي",
        rootBackgroundRes = R.drawable.bg_widget_obsidian_glass,
        pillBackgroundRes = R.drawable.bg_widget_pill_dark,
        primaryTextHex = 0xFFF8FAFC.toInt(),
        secondaryTextHex = 0xFFAEB8C7.toInt(),
        accentTextHex = 0xFFE2E8F0.toInt(),
        previewBaseColors = listOf(Color(0xE8141820), Color(0xEB1F2532), Color(0xE80E1117)),
        previewIridescentOverlay = listOf(Color(0x30FFFFFF), Color(0x0DFFFFFF), Color(0x00000000)),
        previewBorderColor = Color(0x80CBD5E1),
        previewPillColor = Color(0x2EFFFFFF),
        previewPrimaryText = Color(0xFFF8FAFC),
        previewSecondaryText = Color(0xFFAEB8C7),
        previewAccentText = Color(0xFFF1F5F9)
    ),
    CRYSTAL_SKY(
        id = "crystal_sky",
        titleAr = "الكريستال السماوي",
        badgeAr = "نهاري مشرق",
        subtitleAr = "زجاج جليدي سماوي مضيء بتدرجات السماء الصافية وإضاءة علوية ناعمة",
        rootBackgroundRes = R.drawable.bg_widget_crystal_sky,
        pillBackgroundRes = R.drawable.bg_widget_pill_light,
        primaryTextHex = 0xFF0A2442.toInt(),
        secondaryTextHex = 0xFF2C5480.toInt(),
        accentTextHex = 0xFF026AA7.toInt(),
        previewBaseColors = listOf(Color(0xDCE6F6FF), Color(0xD4BCE4FF), Color(0xDC94CAFF)),
        previewIridescentOverlay = listOf(Color(0xA6FFFFFF), Color(0x26E0F2FE), Color(0x00FFFFFF)),
        previewBorderColor = Color(0xEBFFFFFF),
        previewPillColor = Color(0x70FFFFFF),
        previewPrimaryText = Color(0xFF0A2442),
        previewSecondaryText = Color(0xFF2C5480),
        previewAccentText = Color(0xFF026AA7)
    );

    companion object {
        fun fromId(id: String?): SakinaWidgetTheme =
            entries.firstOrNull { it.id == id } ?: LIQUID_GLASS
    }
}
