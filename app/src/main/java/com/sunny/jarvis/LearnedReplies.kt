package com.sunny.jarvis

import android.content.Context
import java.util.Locale

// Local phrase-to-reply memory, not a general action execution engine.
object LearnedReplies {
    private fun key(phrase: String) = phrase.trim().lowercase(Locale.ROOT)
    fun save(context: Context, phrase: String, reply: String) {
        require(phrase.isNotBlank() && reply.isNotBlank())
        context.getSharedPreferences("learned_replies", Context.MODE_PRIVATE)
            .edit().putString(key(phrase), reply.trim()).apply()
    }
    fun find(context: Context, phrase: String): String? =
        context.getSharedPreferences("learned_replies", Context.MODE_PRIVATE)
            .getString(key(phrase), null)
    fun remove(context: Context, phrase: String) {
        context.getSharedPreferences("learned_replies", Context.MODE_PRIVATE)
            .edit().remove(key(phrase)).apply()
    }
}
