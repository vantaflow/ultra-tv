package com.ultratv.tv.nativeapp.data.versions

import android.content.Context
import android.content.SharedPreferences
import com.ultratv.tv.nativeapp.data.profile.ProfileRepository
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Version retenue PAR TITRE et PAR PROFIL (la progression de lecture est déjà par profil) : « ce film, je le regarde en 4K ».
 * Persistant (SharedPreferences) ; la clé est (profil, genre, source, clé de regroupement), donc le choix vaut quelle que soit la copie
 * par laquelle on ouvre la fiche. Une version qui n'existe plus est ignorée à la lecture ([VersionLogic.preselect]).
 */
@Singleton
class VersionChoiceStore internal constructor(private val sp: SharedPreferences, private val profileId: () -> Long) {
    @Inject constructor(@ApplicationContext ctx: Context, profiles: ProfileRepository) :
        this(ctx.getSharedPreferences(PREFS, Context.MODE_PRIVATE), { profiles.currentIdNow })

    private fun key(kind: String, providerId: Long, groupKey: String) = "${profileId()}|$kind|$providerId|$groupKey"

    /** remoteId de la version retenue pour ce titre, ou null. */
    fun get(kind: String, providerId: Long, groupKey: String): String? = sp.getString(key(kind, providerId, groupKey), null)

    fun set(kind: String, providerId: Long, groupKey: String, remoteId: String) {
        sp.edit().putString(key(kind, providerId, groupKey), remoteId).apply()
    }

    private companion object { const val PREFS = "version_choice" }
}
