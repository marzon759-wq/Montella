package com.dramix.app.ui.navigation

import android.net.Uri

object Routes {
    const val LOGIN = "auth/login"
    const val REGISTER = "auth/register"
    const val FORGOT = "auth/forgot"

    const val HOME = "home"
    const val FOLLOWING = "following"
    const val STUDIO = "studio"
    const val NOTIFICATIONS = "notifications"
    const val ME = "me"

    const val SEARCH = "search"
    const val CATEGORY = "category/{category}"
    const val FEED = "feed/{feed}"
    const val SERIES = "series/{seriesId}"
    const val PLAYER = "player/{seriesId}?episode={episodeId}"
    const val USER = "user/{userId}"
    const val FOLLOWS = "follows/{userId}/{type}"
    const val EDIT_PROFILE = "profile/edit"
    const val SAVED = "saved"
    const val HISTORY = "history"
    const val SETTINGS = "settings"
    const val LANGUAGE = "settings/language"
    const val PRIVACY = "settings/privacy"
    const val CHANGE_PASSWORD = "settings/password"
    const val ADMIN = "admin"

    const val SERIES_NEW = "studio/new"
    const val SERIES_EDIT = "studio/{seriesId}/edit"
    const val SERIES_MANAGE = "studio/{seriesId}"

    fun category(c: String) = "category/$c"
    fun feed(f: String) = "feed/$f"
    fun series(id: String) = "series/$id"
    fun player(seriesId: String, episodeId: String? = null) =
        "player/$seriesId" + (episodeId?.let { "?episode=${Uri.encode(it)}" } ?: "")
    fun user(id: String) = "user/$id"
    fun follows(userId: String, type: String) = "follows/$userId/$type"
    fun seriesEdit(id: String) = "studio/$id/edit"
    fun seriesManage(id: String) = "studio/$id"

    val TOP_LEVEL = setOf(HOME, FOLLOWING, STUDIO, NOTIFICATIONS, ME)
}
