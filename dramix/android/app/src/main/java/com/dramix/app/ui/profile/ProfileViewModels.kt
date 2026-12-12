package com.dramix.app.ui.profile

import android.net.Uri
import androidx.annotation.StringRes
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.dramix.app.R
import com.dramix.app.core.result.AppError
import com.dramix.app.core.result.appError
import com.dramix.app.core.util.Validators
import com.dramix.app.data.model.CreatorStats
import com.dramix.app.data.model.CreatorSummary
import com.dramix.app.data.model.Profile
import com.dramix.app.data.model.Series
import com.dramix.app.data.repository.AuthRepository
import com.dramix.app.data.repository.ContentRepository
import com.dramix.app.data.repository.ProfileRepository
import com.dramix.app.data.upload.ImageCompressor
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.async
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

data class ProfileState(
    val loading: Boolean = true,
    val error: AppError? = null,
    val profile: Profile? = null,
    val stats: CreatorStats = CreatorStats(),
    val series: List<Series> = emptyList(),
    val isMe: Boolean = false,
    val following: Boolean = false,
    val followBusy: Boolean = false,
)

/** Own profile when no "userId" argument is given, otherwise another creator's profile. */
@HiltViewModel
class ProfileViewModel @Inject constructor(
    handle: SavedStateHandle,
    private val profiles: ProfileRepository,
    private val content: ContentRepository,
    auth: AuthRepository,
) : ViewModel() {
    private val myId = auth.currentUserId
    val userId: String = handle.get<String>("userId") ?: myId.orEmpty()
    private val _state = MutableStateFlow(ProfileState(isMe = userId == myId))
    val state = _state.asStateFlow()

    init {
        load()
        if (_state.value.isMe) {
            viewModelScope.launch { profiles.me.collect { p -> if (p != null) _state.update { it.copy(profile = p) } } }
        }
    }

    fun load() {
        viewModelScope.launch {
            _state.update { it.copy(loading = it.profile == null, error = null) }
            val p = async { profiles.getProfile(userId) }
            val st = async { profiles.creatorStats(userId) }
            val sr = async { content.publicSeriesOf(userId) }
            val f = async { if (_state.value.isMe) Result.success(false) else profiles.isFollowing(userId) }
            p.await().onSuccess { profile ->
                _state.update {
                    it.copy(
                        loading = false, profile = profile,
                        stats = st.await().getOrDefault(CreatorStats()),
                        series = sr.await().getOrDefault(emptyList()),
                        following = f.await().getOrDefault(false),
                    )
                }
            }.onFailure { t -> _state.update { it.copy(loading = false, error = t.appError) } }
        }
    }

    fun toggleFollow() {
        val s = _state.value
        val profile = s.profile ?: return
        if (s.followBusy || s.isMe) return
        val target = !s.following
        val delta = if (target) 1 else -1
        _state.update { it.copy(following = target, followBusy = true, profile = profile.copy(followersCount = profile.followersCount + delta)) }
        viewModelScope.launch {
            profiles.setFollowing(userId, target)
                .onSuccess { _state.update { it.copy(followBusy = false) } }
                .onFailure { _state.update { it.copy(following = !target, followBusy = false, profile = profile) } }
        }
    }
}

data class EditProfileState(
    val username: String = "",
    val displayName: String = "",
    val bio: String = "",
    val avatarUrl: String? = null,
    val saving: Boolean = false,
    val uploadingAvatar: Boolean = false,
    @StringRes val usernameError: Int? = null,
    @StringRes val error: Int? = null,
    val saved: Boolean = false,
)

@HiltViewModel
class EditProfileViewModel @Inject constructor(
    private val profiles: ProfileRepository,
    private val images: ImageCompressor,
) : ViewModel() {
    private val _state = MutableStateFlow(EditProfileState())
    val state = _state.asStateFlow()

    init {
        profiles.me.value?.let { p ->
            _state.value = EditProfileState(p.username, p.displayName, p.bio, p.avatarUrl)
        }
    }

    fun update(f: (EditProfileState) -> EditProfileState) = _state.update { f(it).copy(error = null, usernameError = null) }

    fun pickAvatar(uri: Uri) {
        viewModelScope.launch {
            _state.update { it.copy(uploadingAvatar = true, error = null) }
            val jpeg = images.compress(uri, maxDimension = 512)
            if (jpeg == null) {
                _state.update { it.copy(uploadingAvatar = false, error = R.string.error_image_unreadable) }
                return@launch
            }
            profiles.uploadAvatar(jpeg)
                .onSuccess { p -> _state.update { it.copy(uploadingAvatar = false, avatarUrl = p.avatarUrl) } }
                .onFailure { t -> _state.update { it.copy(uploadingAvatar = false, error = t.appError.messageRes) } }
        }
    }

    fun save() {
        val s = _state.value
        if (!Validators.isUsername(s.username)) return _state.update { it.copy(usernameError = R.string.error_username_invalid) }
        viewModelScope.launch {
            _state.update { it.copy(saving = true) }
            profiles.updateProfile(s.username, s.displayName, s.bio)
                .onSuccess { _state.update { it.copy(saving = false, saved = true) } }
                .onFailure { t ->
                    val err = t.appError
                    _state.update {
                        if (err == AppError.UsernameTaken) it.copy(saving = false, usernameError = err.messageRes)
                        else it.copy(saving = false, error = err.messageRes)
                    }
                }
        }
    }
}

data class FollowListState(val loading: Boolean = true, val error: AppError? = null, val users: List<CreatorSummary> = emptyList())

@HiltViewModel
class FollowListViewModel @Inject constructor(
    handle: SavedStateHandle,
    private val profiles: ProfileRepository,
) : ViewModel() {
    private val userId: String = checkNotNull(handle["userId"])
    val showFollowers: Boolean = handle.get<String>("type") == "followers"
    private val _state = MutableStateFlow(FollowListState())
    val state = _state.asStateFlow()

    init { load() }

    fun load() {
        viewModelScope.launch {
            _state.update { it.copy(loading = true, error = null) }
            (if (showFollowers) profiles.followers(userId) else profiles.following(userId))
                .onSuccess { list -> _state.update { it.copy(loading = false, users = list) } }
                .onFailure { t -> _state.update { it.copy(loading = false, error = t.appError) } }
        }
    }
}
