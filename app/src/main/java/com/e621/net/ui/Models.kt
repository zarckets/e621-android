package com.e621.net.ui

import androidx.compose.runtime.Immutable
import androidx.compose.ui.graphics.Color
import com.e621.net.ui.theme.*
import kotlinx.serialization.Serializable

enum class Rating(val label: String) {
    SAFE("Safe"),
    QUESTIONABLE("Questionable"),
    EXPLICIT("Explicit");

    companion object {
        fun fromChar(c: Char): Rating = when (c) {
            's' -> SAFE
            'q' -> QUESTIONABLE
            'e' -> EXPLICIT
            else -> SAFE
        }
    }
}

enum class RatingFilter(val label: String) {
    ALL("All"),
    SAFE_ONLY("Safe Only"),
    SAFE_QUESTIONABLE("Safe + Questionable"),
    EXPLICIT_ONLY("Explicit Only")
}

enum class ThemeMode(val label: String) {
    SYSTEM("System"),
    LIGHT("Light"),
    DARK("Dark")
}

enum class TagCategory(val label: String, val color: Color) {
    GENERAL("General", TagGeneral),
    ARTIST("Artist", TagArtist),
    CHARACTER("Character", TagCharacter),
    COPYRIGHT("Copyright", TagCopyright),
    SPECIES("Species", TagSpecies),
    META("Meta", TagMeta),
    LORE("Lore", TagLore),
    INVALID("Invalid", TagInvalid);

    companion object {
        fun fromInt(value: Int): TagCategory = when (value) {
            1 -> ARTIST
            3 -> COPYRIGHT
            4 -> CHARACTER
            5 -> SPECIES
            6 -> INVALID
            7 -> META
            8 -> LORE
            else -> GENERAL
        }
    }
}

@Serializable
@Immutable
data class PostUi(
    val id: Int,
    val previewUrl: String? = null,
    val sampleUrl: String? = null,
    val fileUrl: String? = null,
    val fileExt: String? = null,
    val width: Int = 0,
    val height: Int = 0,
    val rating: Rating = Rating.SAFE,
    val score: Int = 0,
    val favCount: Int = 0,
    val commentCount: Int = 0,
    val tags: List<TagUi> = emptyList(),
    val artist: String? = null,
    val uploader: String? = null,
    val description: String = "",
    val isFavorited: Boolean = false,
    val userVote: Int = 0,
    val poolIds: List<Int> = emptyList()
)

@Serializable
@Immutable
data class TagUi(
    val name: String,
    val category: TagCategory = TagCategory.GENERAL
)

@Immutable
data class CommentUi(
    val id: Int,
    val postId: Int,
    val creatorId: Int = 0,
    val creatorName: String,
    val body: String,
    val score: Int,
    val createdAt: String,
    val isHidden: Boolean = false,
    val userVote: Int = 0
)

data class UserUi(
    val id: Int,
    val name: String,
    val avatarUrl: String? = null,
    val level: String = "Member",
    val postCount: Int = 0,
    val commentCount: Int = 0,
    val favoriteCount: Int = 0,
    val tagCount: Int = 0,
    val postsPerPage: Int = 75
)

@Immutable
data class SearchState(
    val query: String = "",
    val tags: List<String> = emptyList(),
    val ratingFilter: RatingFilter = RatingFilter.ALL,
    val sortOrder: String = "id_desc"
)

@Immutable
data class PoolUi(
    val id: Int,
    val name: String,
    val description: String,
    val postCount: Int,
    val postIds: List<Int>,
    val creator: String? = null,
    val category: String = "series"
)

enum class BlacklistPreset(
    val label: String,
    val description: String,
    val tags: List<String>
) {
    NONE(
        label = "Nothing for now",
        description = "Browse everything your rating filter allows",
        tags = emptyList()
    ),
    CLEAN(
        label = "Clean",
        description = "Scat, vomit, farting, urine and watersports",
        tags = listOf(
            "scatplay", "vomit", "fart", "feces", "urine", "watersports", "emetophilia"
        )
    ),
    STRICT(
        label = "Strict",
        description = "Everything in Clean, plus gore, blood and snuff",
        tags = listOf(
            "scatplay", "vomit", "fart", "feces", "urine", "watersports", "emetophilia",
            "gore", "blood", "snuff"
        )
    );

    val tagSummary: String get() = if (tags.isEmpty()) "No tags hidden" else tags.joinToString(" · ")
}

private val VIDEO_EXTENSIONS = setOf("webm", "mp4", "mov", "m4v")

val PostUi.effectiveFileExt: String?
    get() {
        fileExt?.lowercase()?.takeIf { it.isNotBlank() }?.let { return it }
        val url = fileUrl ?: previewUrl ?: sampleUrl ?: return null
        return url.substringBefore('?').substringBefore('#')
            .substringAfterLast('.', missingDelimiterValue = "")
            .lowercase()

            .takeIf { it.length <= 4 }
    }

val PostUi.isVideoPost: Boolean get() = effectiveFileExt in VIDEO_EXTENSIONS
val PostUi.isGifPost: Boolean get() = effectiveFileExt == "gif"
