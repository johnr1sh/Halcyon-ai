package com.halcyon.core

/** Restricts the model field to a path-safe Gemini Developer API model identifier. */
object GeminiModelPolicy {
    private val MODEL_ID = Regex("^[A-Za-z0-9][A-Za-z0-9._-]{0,127}$")

    fun isValidModelId(value: String): Boolean =
        value.length in 1..128 && MODEL_ID.matches(value)
}
