package world.hachimi.app.api

import kotlinx.serialization.ExperimentalSerializationApi
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonNamingStrategy
import world.hachimi.app.api.module.OriginModule
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs

class WorkImportResultTest {
    @OptIn(ExperimentalSerializationApi::class)
    private val json = Json {
        ignoreUnknownKeys = true
        explicitNulls = false
        namingStrategy = JsonNamingStrategy.SnakeCase
    }

    @Test
    fun decodesChooseWorks() {
        val result = json.decodeFromString<OriginModule.WorkImportResult>(
            """{"type":"choose_works","choices":[
                {"provider":"musicbrainz","external_id":"work:a","title":"Part 1","artist_names":["Composer"],"local_work_id":7},
                {"provider":"musicbrainz","external_id":"work:b","title":"Part 2","artist_names":[]}
            ]}"""
        )
        val choices = assertIs<OriginModule.WorkImportResult.ChooseWorks>(result).choices
        assertEquals(listOf("work:a", "work:b"), choices.map { it.externalId })
        assertEquals(7L, choices[0].localWorkId)
        assertEquals(listOf("Composer"), choices[0].artistNames)
    }

    @Test
    fun decodesImported() {
        val result = json.decodeFromString<OriginModule.WorkImportResult>(
            """{"type":"imported","work":{"work":{"id":1,"display_title":"T","canonical_title":"T","release_year":null,
                "reference_url":null,"artists":[],"status":1,"song_count":0},"names":[]}}"""
        )
        assertEquals(1L, assertIs<OriginModule.WorkImportResult.Imported>(result).work.work.id)
    }
}
