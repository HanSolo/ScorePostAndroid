package eu.hansolo.android.scorepost.core

import java.util.Base64
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive

/*
 * Saved looks and item groups are settings of a league, under the names iOS uses, so they travel in a package.
 */
const val SAVED_LOOKS : String = "ScorePost.savedLooks"
const val ITEM_GROUPS : String = "ScorePost.itemGroups"

private fun Library.setting(leagueId: String, key: String): String? = try {
    manifest.leagues.find { it.id == leagueId }?.settings?.get(key)
        ?.let { Base64.getDecoder().decode(it).decodeToString() }
} catch (e: IllegalArgumentException) {
    null
}

private fun Library.withSetting(leagueId: String, key: String, json: String): Library =
    copy(manifest = manifest.copy(leagues = manifest.leagues.map { league ->
        if (league.id != leagueId) league
        else league.copy(settings = league.settings + (key to Base64.getEncoder().encodeToString(json.encodeToByteArray())))
    }))

/** iOS drops the whole list if one look misses a required field, so each is completed. */
private fun complete(key: String, entryKey: String, value: JsonObject): JsonObject {
    val encoded: String = Base64.getEncoder().encodeToString(JsonObject(mapOf(entryKey to value)).toString().encodeToByteArray())
    val repaired: String = Base64.getDecoder().decode(SettingsRepair.repair(key, encoded)).decodeToString()
    val all: JsonObject = Json.parseToJsonElement(repaired) as JsonObject
    return all.values.first() as JsonObject
}

fun Library.savedLooks(leagueId: String): List<SavedLook> =
    savedLooksOf(setting(leagueId, SAVED_LOOKS)).map { it.copy(look = migratedLook(it.look)) }

fun Library.setSavedLooks(leagueId: String, looks: List<SavedLook>): Library {
    val ready: List<SavedLook> = looks.map { saved: SavedLook ->
        saved.copy(
            look  = complete(SettingsRepair.LOOKS, saved.kind.key, saved.look),
            setup = saved.setup?.let { complete(SettingsRepair.GAME_DAY_SETUPS, "setup", it) }
        )
    }
    return withSetting(leagueId, SAVED_LOOKS, ready.toJsonText())
}

/** The part of a movable name that iOS knows: without the arrangement. */
fun groupName(movable: String): String = movable.substringBefore('|').let { if (it == "logoGroupV") "logoGroup" else it }

private fun Library.allGroups(leagueId: String): JsonObject = try {
    setting(leagueId, ITEM_GROUPS)?.let { Json.parseToJsonElement(it) as? JsonObject }
} catch (e: Exception) {
    null
} ?: JsonObject(emptyMap())

fun Library.itemGroups(leagueId: String, kind: PostKind): ItemGroups =
    itemGroupsOf(allGroups(leagueId)[kind.key]?.toString())

fun Library.setItemGroups(leagueId: String, kind: PostKind, groups: ItemGroups): Library {
    val value: JsonElement = JsonArray(groups.map { group -> JsonArray(group.map { JsonPrimitive(groupName(it)) }) })
    return withSetting(leagueId, ITEM_GROUPS, JsonObject(allGroups(leagueId) + (kind.key to value)).toString())
}
