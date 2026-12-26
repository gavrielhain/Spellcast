package com.spellcast.duel.net

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow

data class GroupRoom(val endpointId: String, val code: String, val hostName: String)

/**
 * How devices meet for a group battle, whatever carries it (Nearby on a phone, the internet
 * everywhere): the host opens a room, guests look for it and join. The host is the hub.
 */
abstract class GroupLink : GroupTransport {
    sealed class State {
        object Idle : State()
        object Hosting : State()
        object Searching : State()
        data class Connecting(val room: GroupRoom) : State()
        data class Joined(val room: GroupRoom) : State()
        data class Lost(val message: String) : State()
    }

    protected val _state = MutableStateFlow<State>(State.Idle)
    val state: StateFlow<State> = _state
    protected val _rooms = MutableStateFlow<List<GroupRoom>>(emptyList())
    val rooms: StateFlow<List<GroupRoom>> = _rooms
    /** The running session (host or guest). */
    protected val _session = MutableStateFlow<GroupSession?>(null)
    val session: StateFlow<GroupSession?> = _session
    /** Online: how each device is reached, by member id (on a guest only the host: 0). */
    protected val _ways = MutableStateFlow<Map<Int, NetWay>>(emptyMap())
    val ways: StateFlow<Map<Int, NetWay>> = _ways

    /** Opens a room on this device: the session runs here, guests connect to it. */
    abstract fun host(me: GroupMember): GroupSession
    /** Looks for rooms; [j] is sent once connected (as a player or a spectator). */
    abstract fun search(j: GroupMsg.Join)
    abstract fun connect(room: GroupRoom)
    abstract fun stop()
}
