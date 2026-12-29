package androidx.activity.compose

import androidx.compose.runtime.Composable

/**
 * Desktop no-op shim for Android's BackHandler composable.
 * Desktop uses Escape / P and window controls instead of Android's system back stack.
 */
@Composable
fun BackHandler(enabled: Boolean = true, onBack: () -> Unit) {
    // No-op on JVM Desktop
}
