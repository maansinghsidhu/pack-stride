package io.appfactory.packstride.ui.common

import android.content.Context
import androidx.annotation.StringRes
import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource

sealed interface UiText {
    data class Resource(@StringRes val resId: Int, val args: List<Any> = emptyList()) : UiText {
        constructor(@StringRes resId: Int, vararg args: Any) : this(resId, args.toList())
    }

    data class Plain(val value: String) : UiText

    fun asString(context: Context): String = when (this) {
        is Resource ->
            when (args.size) {
                0 -> context.getString(resId)
                1 -> context.getString(resId, args[0])
                2 -> context.getString(resId, args[0], args[1])
                else -> context.getString(resId, args[0], args[1], args[2])
            }
        is Plain -> value
    }

    @Composable
    fun asString(): String = when (this) {
        is Resource ->
            when (args.size) {
                0 -> stringResource(resId)
                1 -> stringResource(resId, args[0])
                2 -> stringResource(resId, args[0], args[1])
                else -> stringResource(resId, args[0], args[1], args[2])
            }
        is Plain -> value
    }
}
