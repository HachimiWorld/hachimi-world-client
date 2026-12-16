@file:Suppress("UNCHECKED_CAST")

package world.hachimi.app.storage

import web.storage.localStorage
import world.hachimi.app.logging.Logger
import kotlin.reflect.KClass

class MyDataStoreImpl(): MyDataStore {
    override suspend fun <T : Any> get(key: PreferenceKey<T>): T? {
        // Use local storage; restricted WebViews or private modes may throw SecurityError.
        val raw = runCatching { localStorage.getItem(key.name) }
            .onFailure { Logger.w("MyDataStore", "Failed to read ${key.name} from localStorage", it) }
            .getOrNull() ?: return null
        return runCatching {
            when (key.clazz) {
                Long::class -> raw.toLong() as T
                Int::class -> raw.toInt() as T
                Short::class -> raw.toShort() as T
                Char::class -> raw.first() as T
                Byte::class -> raw.toByte() as T
                Float::class -> raw.toFloat() as T
                Double::class -> raw.toDouble() as T
                String::class -> raw as T
                Boolean::class -> raw.toBooleanStrict() as T
                else -> error("Unsupported preference type ${key.clazz}")
            }
        }.onFailure {
            Logger.w("MyDataStore", "Failed to parse ${key.name} from localStorage", it)
        }.getOrNull()
    }

    override suspend fun <T : Any> set(key: PreferenceKey<T>, value: T) {
        runCatching { localStorage.setItem(key.name, value.toString()) }
            .onFailure { Logger.w("MyDataStore", "Failed to write ${key.name} to localStorage", it) }
    }

    override suspend fun <T : Any> delete(key: PreferenceKey<T>) {
        runCatching { localStorage.removeItem(key.name) }
            .onFailure { Logger.w("MyDataStore", "Failed to remove ${key.name} from localStorage", it) }
    }
}

actual class PreferenceKey<T : Any> {
    actual val name: String
    val clazz: KClass<T>

    actual constructor(name: String, clazz: KClass<T>) {
        this.name = name
        this.clazz = clazz
    }
}