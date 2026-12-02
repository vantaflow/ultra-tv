package com.ultratv.tv.nativeapp.ui.player.engine

import kotlinx.coroutines.CompletableDeferred
import java.util.concurrent.atomic.AtomicBoolean

/**
 * Bibliothèques natives d'un moteur, chargées une fois avant sa création. LibVLC (≈ 40 Mo de code natif) se chargeait
 * dans le constructeur du moteur, sur le fil principal : plusieurs secondes sur une box lente (ANR `Runtime.nativeLoad`
 * depuis `LibVLC.loadLibraries`). La séance attend [await] (suspendu, sans bloquer le fil principal) avant de créer le
 * moteur VLC.
 */
interface NativeLibraryGate {
    /** Vrai une fois le chargement terminé (réussi ou non : un échec ressort à la création du moteur). */
    val ready: Boolean

    /** Attend la fin du chargement, en le lançant au besoin sur un fil dédié. */
    suspend fun await()

    /** Aucun chargement à attendre (tests, moteur sans bibliothèque native). */
    object Ready : NativeLibraryGate {
        override val ready = true
        override suspend fun await() = Unit
    }
}

/** Chargement unique de [block] sur un fil lancé par [start] ; [await] suspend jusqu'à sa fin. */
internal class OneShotLoader(
    private val start: (Runnable) -> Unit = { r -> Thread(r, "native-load").apply { isDaemon = true }.start() },
    private val block: () -> Unit,
) : NativeLibraryGate {
    private val done = CompletableDeferred<Unit>()
    private val started = AtomicBoolean(false)

    override val ready: Boolean get() = done.isCompleted

    fun preload() {
        if (!started.compareAndSet(false, true)) return
        start(Runnable {
            try { runCatching(block) } finally { done.complete(Unit) }
        })
    }

    override suspend fun await() {
        preload()
        done.await()
    }
}

/** LibVLC : `loadLibraries` est idempotent et synchronisé ; le constructeur de LibVLC ne recharge plus rien ensuite. */
object VlcNatives : NativeLibraryGate by OneShotLoader(block = { org.videolan.libvlc.LibVLC.loadLibraries() })
