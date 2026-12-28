package com.aistudio.knockoutalarm.data

import kotlinx.coroutines.sync.Mutex

/** Serialize process-local stake/grace/recheck mutations from the UI and broadcast receiver. */
object AccountabilityStateLock {
    val mutex = Mutex()
}
