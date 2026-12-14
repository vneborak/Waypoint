package com.vlad.neborak.waypoint.ui

import androidx.compose.runtime.Composable
import androidx.compose.runtime.State
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.remember
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

/** A value that has arrived from storage; [value] `null` means "it doesn't exist (any more)". */
class Loaded<T : Any>(val value: T?)

/**
 * Collects [flow], created once per [key], telling "not loaded yet" (state `null`) apart from
 * "loaded and missing" (`Loaded(null)`).
 */
@Composable
fun <T : Any> collectLoaded(key: Any, flow: () -> Flow<T?>): State<Loaded<T>?> =
    remember(key) { flow().map { Loaded(it) } }.collectAsState(initial = null)
