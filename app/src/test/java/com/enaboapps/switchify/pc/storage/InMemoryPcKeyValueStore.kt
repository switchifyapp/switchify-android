package com.enaboapps.switchify.pc.storage

import kotlinx.coroutines.yield

class InMemoryPcKeyValueStore : PcKeyValueStore {
    val values = linkedMapOf<String, String>()
    var failGet: (String) -> Boolean = { false }
    var failPut: (String, String) -> Boolean = { _, _ -> false }
    var failRemove: (String) -> Boolean = { false }
    val log = mutableListOf<String>()

    override suspend fun get(key: String): String? {
        yield()
        if (failGet(key)) throw IllegalStateException("fixture read failed")
        return values[key]
    }

    override suspend fun put(key: String, value: String) {
        yield()
        log += "put:$key"
        if (failPut(key, value)) throw IllegalStateException("fixture write failed")
        values[key] = value
    }

    override suspend fun remove(key: String) {
        yield()
        log += "remove:$key"
        if (failRemove(key)) throw IllegalStateException("fixture remove failed")
        values.remove(key)
    }

    override suspend fun clear() {
        yield()
        log += "clear"
        values.clear()
    }
}
