package com.samedtevin.ifx.ui.navigation

/** Keeps the pages that the back button returns to, the newest one last. */
internal object BackStack {
    private const val MAX_PAGES = 20

    /**
     * The pages to return to after the user went [from] one page [to] another.
     * From a [toRoot] page the back button leaves the app, so nothing is kept.
     * With [reuse] a page that is already in the [stack] is returned to instead of added again.
     */
    fun <T> afterMove(stack: List<T>, from: T, to: T, toRoot: Boolean, reuse: Boolean = false): List<T> = when {
        toRoot -> emptyList()
        reuse && to in stack -> stack.take(stack.indexOf(to))
        else -> (stack + from).takeLast(MAX_PAGES)
    }
}
