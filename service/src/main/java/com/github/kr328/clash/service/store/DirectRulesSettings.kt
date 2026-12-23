package com.github.kr328.clash.service.store

import android.content.Context
import com.github.kr328.clash.service.CustomDirectRules
import com.github.kr328.clash.service.util.sendOverrideChanged

class DirectRulesSettings(private val context: Context) {
    private val store = ServiceStore(context)

    var rules: List<String>?
        get() = store.directRulesText.lineSequence().filter { it.isNotBlank() }.toList()
        set(value) {
            val list = value.orEmpty().map { it.trim() }
            CustomDirectRules.prepend("rules:\n  - MATCH,DIRECT\n", list)
            store.directRulesText = list.joinToString("\n")
            context.sendOverrideChanged()
        }
}
