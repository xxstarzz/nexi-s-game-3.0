package androidx.compose.ui.res

import androidx.compose.runtime.Composable
import com.example.R

/**
 * Desktop shim for Android's stringResource(Int) so shared UI composables resolve
 * strings identically on JVM Desktop.
 */
@Composable
fun stringResource(id: Int): String = R.string.values[id] ?: ""

@Composable
fun stringResource(id: Int, vararg formatArgs: Any): String {
    val template = R.string.values[id] ?: return ""
    return runCatching { String.format(template, *formatArgs) }.getOrDefault(template)
}
