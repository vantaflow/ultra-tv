# R8/ProGuard rules for Ultra TV Native.
#
# Most libraries we use ship their own consumer rules (Hilt, Compose, Media3,
# Room, Coil…) so this file only lists what's specific to our codebase or
# where empirically R8 strips too aggressively.

# Keep all Kotlin metadata so kotlin-reflect-free libraries (Hilt, Room) can
# still introspect annotated classes.
-keepattributes RuntimeVisibleAnnotations,RuntimeVisibleParameterAnnotations,RuntimeVisibleTypeAnnotations
-keepattributes Signature,InnerClasses,EnclosingMethod

# Hilt-generated components live under *_HiltComponents$* / Dagger*_* paths;
# they're already kept by Hilt's consumer rules, but keep entry points just in case.
-keep class * extends androidx.lifecycle.ViewModel { *; }
-keep class * extends androidx.hilt.work.HiltWorker { *; }

# Room entities + DAOs — Room's compiler generates the impls, but reflection
# happens at runtime for some queries.
-keep class com.ultratv.tv.nativeapp.data.db.** { *; }

# kotlinx.serialization uses reflection to find @Serializable classes' companion.
-keepclassmembers,allowobfuscation class * {
    @kotlinx.serialization.Serializable <fields>;
}
-keepclasseswithmembers class **$$serializer { *; }
-keepclassmembers class ** {
    *** Companion;
}

# Media3 uses some service loader patterns.
-keepnames class androidx.media3.** { *; }

# OkHttp (used by Xtream/M3U/RemoteConfig — hand-rolled clients, no Retrofit)
-dontwarn okhttp3.internal.platform.**
-dontwarn org.conscrypt.**
-dontwarn org.openjsse.**

# Keep our DataStore-backed enum names so deserialisation stays stable.
-keepclassmembers enum com.ultratv.tv.nativeapp.data.prefs.** { *; }

# Don't obfuscate annotation classes — needed by Hilt/Compose tooling.
-keep @interface androidx.compose.runtime.Composable
-keep class kotlin.Metadata { *; }

# LibVLC : sa couche JNI (libvlcjni.so) retrouve classes, champs (mInstance) et méthodes (dispatchEventFromNative,
# create*FromNative…) Java PAR LEUR NOM. L'AAR ne fournit aucune règle : sans celles-ci, R8 les renomme ou les retire
# et l'application plante dès que le lecteur VLC est créé — en release seulement (le debug n'est pas minifié).
-keep class org.videolan.libvlc.** { *; }
-keep interface org.videolan.libvlc.** { *; }
-dontwarn org.videolan.libvlc.**

# Client RTMP (AAR sans règles) : même mécanique JNI.
-keep class io.antmedia.rtmp_client.** { *; }

# Bande-annonce intégrée : la page du lecteur appelle ces méthodes PAR LEUR NOM (pont JavaScript) ; sans cette règle R8
# les renomme et le lecteur ne reçoit plus aucun événement en release seulement.
-keepclassmembers class com.ultratv.tv.nativeapp.ui.trailer.TrailerBridge {
    @android.webkit.JavascriptInterface <methods>;
}

# Partages NAS (smbj) : chargement de classes par leur nom (authentificateurs, dialectes, paquets SMB2) ; Bouncy Castle en API légère.
# Kerberos / SPNEGO (org.ietf.jgss, javax.security.auth.kerberos…) ne sont pas dans Android : l'appli n'utilise que NTLM.
-keep class com.hierynomus.** { *; }
-keep class net.engio.mbassy.** { *; }
-keep class org.bouncycastle.crypto.** { *; }
-dontwarn org.ietf.jgss.**
-dontwarn javax.security.auth.kerberos.**
-dontwarn javax.el.**
-dontwarn org.slf4j.**
-dontwarn com.hierynomus.**
-dontwarn org.bouncycastle.**
-dontwarn net.engio.mbassy.**

# WireGuard (VPN de l'appli) : les méthodes natives de GoBackend sont liées par leur nom JNI, et la lib ne fournit pas
# de règles R8. Bibliothèque petite : tout est gardé.
-keep class com.wireguard.** { *; }
