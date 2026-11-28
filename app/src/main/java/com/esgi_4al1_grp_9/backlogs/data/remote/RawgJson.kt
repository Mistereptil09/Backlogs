package com.esgi_4al1_grp_9.backlogs.data.remote

import kotlinx.serialization.json.Json

/**
 * JSON parser configured for RAWG responses.
 * - ignoreUnknownKeys: RAWG sends many fields we don't store (tags, stores, screenshots...).
 * - coerceInputValues: a `null` sent for a non-null field that has a default
 *   (e.g. `"platforms": null`) falls back to that default instead of crashing.
 */
val RawgJson = Json {
    ignoreUnknownKeys = true
    coerceInputValues = true
}
