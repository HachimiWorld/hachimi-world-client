package world.hachimi.app.storage

import web.storage.localStorage
import kotlinx.serialization.json.Json
import world.hachimi.app.logging.Logger
import world.hachimi.app.model.SongDetailInfo

class SongCacheImpl : SongCache {
    private val json = Json {
        ignoreUnknownKeys = true
        explicitNulls = false
        prettyPrint = false
    }

    override suspend fun delete(key: String) {
    }

    override suspend fun deleteMetadata(key: String) {
        runCatching { localStorage.removeItem("song_caches/${key}_metadata") }
            .onFailure { Logger.w("SongCache", "Failed to remove metadata from localStorage", it) }
    }

    override suspend fun get(key: String): SongCache.Item? {
        // TODO[feat](cache): Currently not supported on WASM.
        return null
    }

    override suspend fun save(item: SongCache.Item) {
        // TODO[feat](cache): Currently not supported on WASM.
    }

    override suspend fun getMetadata(key: String): SongDetailInfo? {
        val data = runCatching { localStorage.getItem("song_caches/${key}_metadata") }
            .onFailure { Logger.w("SongCache", "Failed to read metadata from localStorage", it) }
            .getOrNull() ?: return null
        return try {
            json.decodeFromString<SongDetailInfo>(data)
        } catch (e: Throwable) {
            Logger.w("SongCache", "Failed to decode metadata file, just skip cache", e)
            null
        }
    }

    override suspend fun saveMetadata(item: SongDetailInfo) {
        runCatching { localStorage.setItem("song_caches/${item.id}_metadata", json.encodeToString(item)) }
            .onFailure { Logger.w("SongCache", "Failed to write metadata to localStorage", it) }
    }
}