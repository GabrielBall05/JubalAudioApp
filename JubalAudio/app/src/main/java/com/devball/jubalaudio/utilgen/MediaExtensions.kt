package com.devball.jubalaudio.utilgen

import androidx.media3.common.MediaItem
import com.devball.jubalaudio.data.local.entity.MediaEntity

//Returns the common creator if all items in the list share the same one, otherwise returns an empty string.
fun List<MediaEntity>.getCommonCreator(): String {
    if (isEmpty()) return ""
    val firstCreator = first().creator
    return if (all { it.creator == firstCreator }) firstCreator else ""
}

fun List<MediaEntity>.getCommonCreatorForIds(ids: List<Int>): String {
    if (ids.isEmpty()) return ""
    return filter { it.mediaId in ids }.getCommonCreator()
}

//Returns the common artwork URI if all items in the list share the same one, otherwise returns null.
fun List<MediaEntity>.getCommonArtwork(): String? {
    if (isEmpty()) return null
    val firstArtwork = first().artworkUri
    return if (all { it.artworkUri == firstArtwork }) firstArtwork else null
}

fun List<MediaEntity>.getCommonArtworkForIds(ids: List<Int>): String? {
    if (ids.isEmpty()) return null
    return filter { it.mediaId in ids }.getCommonArtwork()
}


//Returns the original mediaId of a MediaItem
fun MediaItem.originalMediaIdAsString(): String {
    return mediaMetadata.extras?.getString("ORIGINAL_MEDIA_ID") ?: mediaId
}

fun MediaItem.originalMediaIdAsInt(): Int {
    return mediaMetadata.extras?.getString("ORIGINAL_MEDIA_ID")?.toIntOrNull()
        ?: mediaId.toInt()
}

fun MediaItem.originalMediaIdAsIntOrNull(): Int? {
    return mediaMetadata.extras?.getString("ORIGINAL_MEDIA_ID")?.toIntOrNull()
        ?: mediaId.toIntOrNull()
}

//Returns whether a MediaItem is a manual queue item
fun MediaItem.isManualQueueItem(): Boolean {
    return mediaMetadata.extras?.getBoolean("IS_MANUAL_QUEUE") == true
}