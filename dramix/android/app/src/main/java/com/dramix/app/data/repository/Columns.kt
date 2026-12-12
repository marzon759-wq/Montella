package com.dramix.app.data.repository

/** PostgREST select strings shared by repositories. */
internal object Cols {
    const val CREATOR = "creator:profiles!series_creator_id_fkey(id,username,display_name,avatar_url)"
    const val SERIES = "*,$CREATOR"
    const val SERIES_PLAIN = "*"
    const val EPISODE = "id,series_id,number,title,status,rejection_reason,upload_status,video_url,duration_sec," +
        "views_count,likes_count,comments_count,is_paid,created_at"
    const val COMMENT = "id,episode_id,user_id,body,created_at,author:profiles!comments_user_id_fkey(id,username,display_name,avatar_url)"
    const val PROFILE_SUMMARY = "id,username,display_name,avatar_url"
}
