package com.safedm.core.model

import java.util.TimeZone

/**
 * Jour local (nombre de jours depuis le 1er janvier 1970, dans le fuseau du téléphone).
 * Sans java.time, qui n'existe qu'à partir d'Android 8 (l'app démarre à Android 7).
 */
fun localEpochDay(epochMillis: Long = System.currentTimeMillis(), zone: TimeZone = TimeZone.getDefault()): Long =
    Math.floorDiv(epochMillis + zone.getOffset(epochMillis), 86_400_000L)
