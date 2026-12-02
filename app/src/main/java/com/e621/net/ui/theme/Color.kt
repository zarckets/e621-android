package com.e621.net.ui.theme

import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color

val BrandPrimary10 = Color(0xFF3A0B00)
val BrandPrimary20 = Color(0xFF5C1900)
val BrandPrimary30 = Color(0xFF7C2806)
val BrandPrimary40 = Color(0xFF9A3412)
val BrandPrimary60 = Color(0xFFD64F27)
val BrandPrimary70 = Color(0xFFE8622F)
val BrandPrimary80 = Color(0xFFFFB59C)
val BrandPrimary90 = Color(0xFFFFDBCF)

val BrandSecondary10 = Color(0xFF2C160D)
val BrandSecondary30 = Color(0xFF5D4035)
val BrandSecondary40 = Color(0xFF75574C)
val BrandSecondary60 = Color(0xFFE7BDB0)
val BrandSecondary80 = Color(0xFFFFDBCF)
val BrandSecondary90 = Color(0xFFFFEDE7)

val BrandTertiary10 = Color(0xFF002021)
val BrandTertiary30 = Color(0xFF004F53)
val BrandTertiary40 = Color(0xFF00696E)
val BrandTertiary60 = Color(0xFF52D7DE)
val BrandTertiary80 = Color(0xFF9CF1F6)
val BrandTertiary90 = Color(0xFFCFF9FC)

val BrandNeutral0 = Color(0xFF000000)
val BrandNeutral6 = Color(0xFF130C0A)
val BrandNeutral10 = Color(0xFF201A18)
val BrandNeutral12 = Color(0xFF251E1C)
val BrandNeutral17 = Color(0xFF302825)
val BrandNeutral22 = Color(0xFF3B3330)
val BrandNeutral4 = Color(0xFF0E0603)
val BrandNeutral87 = Color(0xFFE7D6D1)
val BrandNeutral20 = Color(0xFF3B3330)
val BrandNeutral95 = Color(0xFFFFEDE8)
val BrandNeutral24 = Color(0xFF52443E)
val BrandNeutral90 = Color(0xFFEDE0DB)
val BrandNeutral92 = Color(0xFFF3E5E0)
val BrandNeutral94 = Color(0xFFF9EBE6)
val BrandNeutral96 = Color(0xFFFFF1EC)
val BrandNeutral98 = Color(0xFFFFF8F6)
val BrandNeutral100 = Color(0xFFFFFFFF)
val BrandNeutralVariant60 = Color(0xFFD7C2BB)
val BrandNeutralVariant80 = Color(0xFFA08D86)
val BrandNeutralVariant90 = Color(0xFF85736D)

val BrandError10 = Color(0xFF410002)
val BrandError20 = Color(0xFF690005)
val BrandError30 = Color(0xFF93000A)
val BrandError40 = Color(0xFFBA1A1A)
val BrandError60 = Color(0xFFFFB4AB)
val BrandError80 = Color(0xFFFFDAD6)
val BrandError90 = Color(0xFFFFEDEA)

val Orange500 = BrandPrimary70
val Orange700 = BrandPrimary40
val Orange200 = BrandPrimary80

val DarkOrange500 = BrandPrimary80
val DarkOrange700 = BrandPrimary70

val TagArtist = Color(0xFF2B6CB0)
val TagCharacter = Color(0xFF2F7D3A)
val TagCopyright = Color(0xFF7B3FA8)
val TagSpecies = Color(0xFF00838F)
val TagGeneral = Color(0xFF5C6670)
val TagMeta = Color(0xFFC77700)
val TagLore = Color(0xFFC2185B)
val TagInvalid = Color(0xFFBA1A1A)

val RatingSafe = Color(0xFF2E7D32)
val RatingQuestionable = Color(0xFFE08600)
val RatingExplicit = Color(0xFFD32F2F)

val E6LightColorScheme = lightColorScheme(
    primary = BrandPrimary40,
    onPrimary = BrandNeutral100,
    primaryContainer = BrandPrimary90,
    onPrimaryContainer = BrandPrimary10,
    inversePrimary = BrandPrimary80,

    secondary = BrandSecondary40,
    onSecondary = BrandNeutral100,
    secondaryContainer = BrandSecondary90,
    onSecondaryContainer = BrandSecondary10,

    tertiary = BrandTertiary40,
    onTertiary = BrandNeutral100,
    tertiaryContainer = BrandTertiary90,
    onTertiaryContainer = BrandTertiary10,

    error = BrandError40,
    onError = BrandNeutral100,
    errorContainer = BrandError80,
    onErrorContainer = BrandError10,

    background = BrandNeutral98,
    onBackground = BrandNeutral10,

    surface = BrandNeutral98,
    onSurface = BrandNeutral10,
    surfaceVariant = BrandNeutralVariant90,
    onSurfaceVariant = BrandNeutral24,

    surfaceDim = BrandNeutral87,
    surfaceBright = BrandNeutral98,

    surfaceContainerLowest = BrandNeutral100,
    surfaceContainerLow = BrandNeutral96,
    surfaceContainer = BrandNeutral94,
    surfaceContainerHigh = BrandNeutral92,
    surfaceContainerHighest = BrandNeutral90,

    inverseSurface = BrandNeutral20,
    inverseOnSurface = BrandNeutral95,

    outline = BrandNeutralVariant90,
    outlineVariant = BrandNeutralVariant60,

    scrim = BrandNeutral0,
)

val E6DarkColorScheme = darkColorScheme(
    primary = BrandPrimary80,
    onPrimary = BrandPrimary20,
    primaryContainer = BrandPrimary30,
    onPrimaryContainer = BrandPrimary90,
    inversePrimary = BrandPrimary40,

    secondary = BrandSecondary60,
    onSecondary = BrandSecondary10,
    secondaryContainer = BrandSecondary30,
    onSecondaryContainer = BrandSecondary90,

    tertiary = BrandTertiary60,
    onTertiary = BrandTertiary10,
    tertiaryContainer = BrandTertiary30,
    onTertiaryContainer = BrandTertiary80,

    error = BrandError60,
    onError = BrandError20,
    errorContainer = BrandError30,
    onErrorContainer = BrandError80,

    background = BrandNeutral6,
    onBackground = BrandNeutral90,

    surface = BrandNeutral6,
    onSurface = BrandNeutral90,
    surfaceVariant = BrandNeutralVariant80,
    onSurfaceVariant = BrandNeutralVariant60,

    surfaceDim = BrandNeutral6,
    surfaceBright = BrandNeutral22,

    surfaceContainerLowest = BrandNeutral4,
    surfaceContainerLow = BrandNeutral10,
    surfaceContainer = BrandNeutral12,
    surfaceContainerHigh = BrandNeutral17,
    surfaceContainerHighest = BrandNeutral22,

    inverseSurface = BrandNeutral90,
    inverseOnSurface = BrandNeutral20,

    outline = BrandNeutralVariant80,
    outlineVariant = BrandNeutral24,

    scrim = BrandNeutral0,
)

@Immutable
data class E6ExtendedColors(

    val ratingSafe: Color,
    val ratingSafeContainer: Color,
    val ratingSafeContent: Color,
    val ratingQuestionable: Color,
    val ratingQuestionableContainer: Color,
    val ratingQuestionableContent: Color,
    val ratingExplicit: Color,
    val ratingExplicitContainer: Color,
    val ratingExplicitContent: Color,

    val tagArtist: Color,
    val tagArtistContainer: Color,
    val tagCharacter: Color,
    val tagCharacterContainer: Color,
    val tagCopyright: Color,
    val tagCopyrightContainer: Color,
    val tagSpecies: Color,
    val tagSpeciesContainer: Color,
    val tagGeneral: Color,
    val tagGeneralContainer: Color,
    val tagMeta: Color,
    val tagMetaContainer: Color,
    val tagLore: Color,
    val tagLoreContainer: Color,
    val tagInvalid: Color,
    val tagInvalidContainer: Color,

    val upvote: Color,
    val upvoteContainer: Color,
    val downvote: Color,
    val downvoteContainer: Color,
    val favorite: Color,
    val favoriteContainer: Color,

    val glassSurface: Color,
    val glassBorder: Color,
    val shimmerBase: Color,
    val shimmerHighlight: Color,
    val spoilerBlock: Color,
    val spoilerRevealed: Color,
    val codeBlockBackground: Color,
    val codeBlockText: Color,
    val quoteBar: Color,
    val linkContent: Color,
    val hapticsDebug: Color,
)

val LightExtendedColors = E6ExtendedColors(
    ratingSafe = RatingSafe,
    ratingSafeContainer = Color(0xFFD7F0DA),
    ratingSafeContent = Color(0xFF0B3D12),
    ratingQuestionable = RatingQuestionable,
    ratingQuestionableContainer = Color(0xFFFFE7C2),
    ratingQuestionableContent = Color(0xFF4A2800),
    ratingExplicit = RatingExplicit,
    ratingExplicitContainer = Color(0xFFFFDAD6),
    ratingExplicitContent = Color(0xFF5C0009),

    tagArtist = TagArtist,
    tagArtistContainer = Color(0xFFD3E4FB),
    tagCharacter = TagCharacter,
    tagCharacterContainer = Color(0xFFD2EFD5),
    tagCopyright = TagCopyright,
    tagCopyrightContainer = Color(0xFFEBDCFB),
    tagSpecies = TagSpecies,
    tagSpeciesContainer = Color(0xFFCCEFF2),
    tagGeneral = TagGeneral,
    tagGeneralContainer = Color(0xFFDDE3E8),
    tagMeta = TagMeta,
    tagMetaContainer = Color(0xFFFFE8C7),
    tagLore = TagLore,
    tagLoreContainer = Color(0xFFFBD9E5),
    tagInvalid = TagInvalid,
    tagInvalidContainer = Color(0xFFFFDAD6),

    upvote = Color(0xFF2E7D32),
    upvoteContainer = Color(0xFFD7F0DA),
    downvote = Color(0xFFD32F2F),
    downvoteContainer = Color(0xFFFFDAD6),
    favorite = Color(0xFFD81B60),
    favoriteContainer = Color(0xFFFBD9E5),

    glassSurface = Color(0xCCFFF8F6),
    glassBorder = Color(0x1F52443E),
    shimmerBase = Color(0xFFEDE0DB),
    shimmerHighlight = Color(0xFFFFF8F6),
    spoilerBlock = Color(0xFF3B3330),
    spoilerRevealed = Color(0x14100000),
    codeBlockBackground = Color(0xFFF3E5E0),
    codeBlockText = Color(0xFF201A18),
    quoteBar = BrandPrimary60,
    linkContent = Color(0xFF00639B),
    hapticsDebug = Color(0xFF7B3FA8),
)

val DarkExtendedColors = E6ExtendedColors(
    ratingSafe = Color(0xFF6BD97A),
    ratingSafeContainer = Color(0xFF16451F),
    ratingSafeContent = Color(0xFFB6F2BE),
    ratingQuestionable = Color(0xFFFFB95C),
    ratingQuestionableContainer = Color(0xFF4A2800),
    ratingQuestionableContent = Color(0xFFFFDDB0),
    ratingExplicit = Color(0xFFFF8A80),
    ratingExplicitContainer = Color(0xFF5C0009),
    ratingExplicitContent = Color(0xFFFFDAD6),

    tagArtist = Color(0xFF9CC7FF),
    tagArtistContainer = Color(0xFF12314F),
    tagCharacter = Color(0xFF8AD79A),
    tagCharacterContainer = Color(0xFF123D1C),
    tagCopyright = Color(0xFFD3AEF5),
    tagCopyrightContainer = Color(0xFF3B1C56),
    tagSpecies = Color(0xFF6FD3DE),
    tagSpeciesContainer = Color(0xFF0B3B40),
    tagGeneral = Color(0xFFB7C4CE),
    tagGeneralContainer = Color(0xFF2A343B),
    tagMeta = Color(0xFFF5BE6B),
    tagMetaContainer = Color(0xFF4A3410),
    tagLore = Color(0xFFFFA6C6),
    tagLoreContainer = Color(0xFF4E1734),
    tagInvalid = Color(0xFFFFB4AB),
    tagInvalidContainer = Color(0xFF410002),

    upvote = Color(0xFF6BD97A),
    upvoteContainer = Color(0xFF16451F),
    downvote = Color(0xFFFF8A80),
    downvoteContainer = Color(0xFF5C0009),
    favorite = Color(0xFFFF80AB),
    favoriteContainer = Color(0xFF4E1734),

    glassSurface = Color(0xB3251E1C),
    glassBorder = Color(0x33EDE0DB),
    shimmerBase = Color(0xFF3B3330),
    shimmerHighlight = Color(0xFF52443E),
    spoilerBlock = Color(0xFFEDE0DB),
    spoilerRevealed = Color(0x1FFFFFFF),
    codeBlockBackground = Color(0xFF251E1C),
    codeBlockText = Color(0xFFEDE0DB),
    quoteBar = Color(0xFFFFB59C),
    linkContent = Color(0xFF9FCAFF),
    hapticsDebug = Color(0xFFD3AEF5),
)

val LocalE6Colors = staticCompositionLocalOf { LightExtendedColors }
