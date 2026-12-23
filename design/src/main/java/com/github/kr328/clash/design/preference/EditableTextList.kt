package com.github.kr328.clash.design.preference

import android.content.Context
import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import com.github.kr328.clash.design.R
import com.github.kr328.clash.design.adapter.EditableTextListAdapter
import com.github.kr328.clash.design.dialog.requestModelTextInput
import kotlinx.coroutines.*
import kotlin.reflect.KMutableProperty0

interface EditableTextListPreference<T> : ClickablePreference {
    var placeholder: CharSequence?

    var list: List<T>?
}

fun <T> PreferenceScreen.editableTextList(
    value: KMutableProperty0<List<T>?>,
    adapter: TextAdapter<T>,
    @StringRes title: Int,
    @DrawableRes icon: Int? = null,
    @StringRes placeholder: Int? = null,
    validate: ((String) -> Boolean)? = null,
    parseBatch: ((String) -> List<String>)? = null,
    configure: EditableTextListPreference<T>.() -> Unit = {},
): EditableTextListPreference<T> {
    val impl =
        object : EditableTextListPreference<T>, ClickablePreference by clickable(title, icon) {
            override var list: List<T>? = null
                set(value) {
                    field = value

                    when {
                        value == null -> {
                            this.summary = this.placeholder
                        }
                        value.isEmpty() -> {
                            this.summary = context.getString(R.string.empty)
                        }
                        else -> {
                            this.summary = context.getString(R.string.format_elements, value.size)
                        }
                    }
                }
            override var placeholder: CharSequence? = null
        }

    if (placeholder != null) {
        impl.placeholder = context.getText(placeholder)
    }

    impl.configure()

    launch(Dispatchers.Main) {
        val v = withContext(Dispatchers.IO) {
            value.get()
        }

        impl.list = v

        impl.clicked {
            this@editableTextList.launch(Dispatchers.Main) {
                val newList = requestEditTextList(
                    impl.list,
                    context,
                    adapter,
                    impl.title,
                    validate,
                    parseBatch
                )

                withContext(Dispatchers.IO) {
                    value.set(newList)
                }

                impl.list = newList
            }
        }
    }

    return impl
}

private suspend fun <T> requestEditTextList(
    initialValue: List<T>?,
    context: Context,
    adapter: TextAdapter<T>,
    title: CharSequence,
    validate: ((String) -> Boolean)?,
    parseBatch: ((String) -> List<String>)?,
): List<T>? {
    val recyclerAdapter = EditableTextListAdapter(
        context,
        initialValue?.toMutableList() ?: mutableListOf(),
        adapter
    )

    val result = requestEditableListOverlay(context, recyclerAdapter, title) {
        val text = context.requestModelTextInput(
            initial = "",
            title = title,
            hint = if (parseBatch != null) context.getString(R.string.batch_direct_rules_hint) else title,
            error = if (parseBatch != null) context.getString(R.string.invalid_direct_rule) else null,
            validator = { input -> parseBatch == null || runCatching { parseBatch(input) }.isSuccess },
            multiline = parseBatch != null,
        )

        if (text.isNotBlank()) {
            if (parseBatch != null) {
                val batch = runCatching { parseBatch(text) }.getOrNull()
                if (batch != null) batch.forEach { item ->
                    if (!recyclerAdapter.values.contains(adapter.to(item))) recyclerAdapter.addElement(item)
                }
            } else if (validate == null || validate(text)) recyclerAdapter.addElement(text)
            else android.widget.Toast.makeText(context, R.string.invalid_direct_rule, android.widget.Toast.LENGTH_LONG).show()
        }
    }

    return when (result) {
        EditableListOverlayResult.Cancel -> initialValue
        EditableListOverlayResult.Apply -> recyclerAdapter.values
        EditableListOverlayResult.Reset -> null
    }
}