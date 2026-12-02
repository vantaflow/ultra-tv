package com.ultratv.tv.nativeapp.data.repo

/**
 * Regroupe des lots en écritures plus grosses : [commit] reçoit les lignes accumulées dès qu'il y en a au moins [maxRows], ou
 * que [maxMs] se sont écoulées depuis la dernière écriture. Sert au guide (XMLTV) : avant, chaque lot de 1 000 programmes était
 * une transaction commitée à part, donc une invalidation Room par lot et autant de relectures du Guide et des rangées pendant
 * l'import (plusieurs centaines sur un gros guide). Le guide continue de s'afficher au fil de l'eau (au plus [maxMs] de retard).
 * Le premier lot attend aussi [maxMs] au plus : l'horloge part de la création.
 */
internal class CommitGroup<T>(
    private val maxRows: Int,
    private val maxMs: Long,
    private val clock: () -> Long = System::currentTimeMillis,
    private val commit: suspend (List<T>) -> Unit,
) {
    private val buf = ArrayList<T>()
    private var last = clock()

    suspend fun add(rows: List<T>) {
        if (rows.isEmpty()) return
        buf.addAll(rows)
        if (buf.size >= maxRows || clock() - last >= maxMs) flush()
    }

    suspend fun flush() {
        if (buf.isEmpty()) return
        val out = ArrayList(buf)
        buf.clear()
        commit(out)
        last = clock()
    }

    /**
     * Exécute [block] puis écrit le reste. Sur une erreur (hors annulation), ce qui a déjà été lu est quand même écrit, comme
     * quand chaque lot était commité tout de suite ; l'erreur remonte ensuite.
     */
    suspend fun <R> around(block: suspend () -> R): R {
        val r = try {
            block()
        } catch (t: Throwable) {
            if (t !is kotlinx.coroutines.CancellationException) runCatching { flush() }
            throw t
        }
        flush()
        return r
    }
}
