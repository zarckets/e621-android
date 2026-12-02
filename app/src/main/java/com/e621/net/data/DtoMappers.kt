package com.e621.net.data

import com.e621.net.data.api.dto.PostDto
import com.e621.net.ui.CommentUi
import com.e621.net.ui.PoolUi
import com.e621.net.ui.PostUi
import com.e621.net.ui.Rating
import com.e621.net.ui.TagCategory
import com.e621.net.ui.TagUi
import com.e621.net.ui.UserUi

private val administrativeArtistTags = setOf(
    "conditional_dnp",
    "avoid_posting",
    "dnp101",
    "sound_warning",
    "epilepsy_warning",
    "jumpscare_warning",
    "eyestrain_warning",
    "motion_sickness_warning",
    "headphone_warning",
    "loud_warning",
    "unknown_artist",
    "anonymous_artist"
)

fun displayArtistOf(artistTags: List<String>): String? =
    artistTags.firstOrNull { it.lowercase() !in administrativeArtistTags }

fun PostDto.toUi(): PostUi {
    val tags = mutableListOf<TagUi>()
    this.tags.general.forEach { tags.add(TagUi(it, TagCategory.fromInt(0))) }
    this.tags.artist.forEach { tags.add(TagUi(it, TagCategory.fromInt(1))) }
    this.tags.contributor.forEach { tags.add(TagUi(it, TagCategory.fromInt(2))) }
    this.tags.copyright.forEach { tags.add(TagUi(it, TagCategory.fromInt(3))) }
    this.tags.character.forEach { tags.add(TagUi(it, TagCategory.fromInt(4))) }
    this.tags.species.forEach { tags.add(TagUi(it, TagCategory.fromInt(5))) }
    this.tags.invalid.forEach { tags.add(TagUi(it, TagCategory.fromInt(6))) }
    this.tags.meta.forEach { tags.add(TagUi(it, TagCategory.fromInt(7))) }
    this.tags.lore.forEach { tags.add(TagUi(it, TagCategory.fromInt(8))) }

    return PostUi(
        id = this.id,
        previewUrl = this.files?.preview?.webp ?: this.files?.preview?.jpg,
        sampleUrl = this.files?.sample?.jpg,
        fileUrl = this.files?.original?.url,
        fileExt = this.files?.original?.ext,
        width = this.files?.original?.width ?: 0,
        height = this.files?.original?.height ?: 0,
        rating = Rating.fromChar(this.rating.firstOrNull() ?: 's'),
        score = this.stats?.score?.total ?: this.score.total,
        favCount = this.stats?.favCount ?: this.favCount,
        commentCount = this.stats?.commentCount ?: this.commentCount,
        tags = tags,
        artist = displayArtistOf(this.tags.artist),
        uploader = this.uploaderName,
        description = this.description,
        isFavorited = this.stats?.isFavorited ?: false,
        userVote = this.stats?.vote ?: 0,
        poolIds = this.pools
    )
}

internal fun croppedAvatarUrl(userId: Int): String =
    "https://static1.e621.net/data/avatars/$userId.jpg"

fun com.e621.net.data.api.dto.CommentDto.toUi(): CommentUi {
    return CommentUi(
        id = this.id,
        postId = this.postId,
        creatorId = this.creatorId,
        creatorName = this.creatorName,
        body = this.body,
        score = this.score,
        createdAt = this.createdAt,
        isHidden = this.isHidden,
        userVote = this.vote ?: 0
    )
}

fun com.e621.net.data.api.dto.UserDto.toUi(): UserUi {
    val levelLabel = when {
        this.level >= 50 -> "Admin"
        this.level >= 40 -> "Moderator"
        this.level >= 35 -> "Janitor"
        this.level >= 33 -> "Contributor"
        this.level >= 20 -> "Member"
        else -> "Member"
    }

    return UserUi(
        id = this.id,
        name = this.name,
        avatarUrl = null,
        level = levelLabel,
        postCount = this.postUploadCount,
        commentCount = this.commentCount,
        favoriteCount = this.favoriteCount,

        tagCount = this.postUpdateCount,
        postsPerPage = this.perPage ?: 75
    )
}

fun com.e621.net.data.api.dto.TagDto.toUi(): TagUi {
    return TagUi(
        name = this.name,
        category = TagCategory.fromInt(this.category)
    )
}

fun com.e621.net.data.api.dto.PoolDto.toUi(): PoolUi {
    return PoolUi(
        id = this.id,
        name = this.name.replace('_', ' '),
        description = this.description,
        postCount = this.postCount,
        postIds = this.postIds,
        creator = this.creator,
        category = this.category
    )
}
