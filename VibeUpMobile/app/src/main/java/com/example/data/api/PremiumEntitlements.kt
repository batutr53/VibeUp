package com.example.data.api

import com.squareup.moshi.JsonAdapter
import com.squareup.moshi.JsonQualifier
import com.squareup.moshi.JsonReader
import com.squareup.moshi.JsonWriter
import com.squareup.moshi.Moshi
import com.squareup.moshi.Types
import java.lang.reflect.Type

@JsonQualifier
@Retention(AnnotationRetention.RUNTIME)
@Target(AnnotationTarget.FIELD, AnnotationTarget.VALUE_PARAMETER, AnnotationTarget.PROPERTY)
annotation class EntitlementsJson

typealias EntitlementsMap = Map<String, Any?>

class FlexibleEntitlementsAdapter : JsonAdapter<EntitlementsMap>() {
    override fun fromJson(reader: JsonReader): EntitlementsMap? {
        if (reader.peek() == JsonReader.Token.NULL) {
            reader.nextNull<Unit>()
            return null
        }
        val result = linkedMapOf<String, Any?>()
        reader.beginObject()
        while (reader.hasNext()) {
            result[reader.nextName()] = readValue(reader)
        }
        reader.endObject()
        return result
    }

    override fun toJson(writer: JsonWriter, value: EntitlementsMap?) {
        if (value == null) {
            writer.nullValue()
            return
        }
        writer.beginObject()
        value.forEach { (key, raw) ->
            writer.name(key)
            writeValue(writer, raw)
        }
        writer.endObject()
    }

    private fun readValue(reader: JsonReader): Any? = when (reader.peek()) {
        JsonReader.Token.BOOLEAN -> reader.nextBoolean()
        JsonReader.Token.NUMBER -> {
            val asDouble = reader.nextDouble()
            if (asDouble % 1.0 == 0.0 && asDouble <= Int.MAX_VALUE && asDouble >= Int.MIN_VALUE) {
                asDouble.toInt()
            } else {
                asDouble
            }
        }
        JsonReader.Token.STRING -> reader.nextString()
        JsonReader.Token.NULL -> reader.nextNull()
        else -> {
            reader.skipValue()
            null
        }
    }

    private fun writeValue(writer: JsonWriter, value: Any?) {
        when (value) {
            null -> writer.nullValue()
            is Boolean -> writer.value(value)
            is Int -> writer.value(value)
            is Long -> writer.value(value)
            is Double -> writer.value(value)
            is Float -> writer.value(value.toDouble())
            is String -> writer.value(value)
            else -> writer.value(value.toString())
        }
    }
}

object FlexibleEntitlementsAdapterFactory : JsonAdapter.Factory {
    override fun create(type: Type, annotations: MutableSet<out Annotation>, moshi: Moshi): JsonAdapter<*>? {
        if (Types.getRawType(type) != Map::class.java) return null
        if (annotations.none { it is EntitlementsJson }) return null
        return FlexibleEntitlementsAdapter()
    }
}

fun EntitlementsMap.entitlementInt(key: String, default: Int = 0): Int {
    return when (val raw = this[key]) {
        is Int -> raw
        is Long -> raw.toInt()
        is Double -> raw.toInt()
        is Float -> raw.toInt()
        is Number -> raw.toInt()
        is Boolean -> if (raw) default else 0
        is String -> raw.toIntOrNull() ?: default
        else -> default
    }
}

fun EntitlementsMap.entitlementBool(key: String, default: Boolean = false): Boolean {
    return when (val raw = this[key]) {
        is Boolean -> raw
        is Int -> raw != 0
        is Number -> raw.toInt() != 0
        is String -> raw.equals("true", ignoreCase = true) || raw == "1"
        else -> default
    }
}
