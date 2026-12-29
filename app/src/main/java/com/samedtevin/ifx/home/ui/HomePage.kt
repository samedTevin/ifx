package com.samedtevin.ifx.home.ui

import java.io.Serializable

/** A full screen that lies over the tabs. */
internal enum class HomeOverlay { NONE, ASSISTANT, CONNECTED_APPS }

/** What the user sees in the home area. The back button returns to the pages from before. */
internal data class HomePage(
    val tab: HomeNavTab = HomeNavTab.HOME,
    val detailSparkId: String? = null,
    val editingSparkId: String? = null,
    val overlay: HomeOverlay = HomeOverlay.NONE
) : Serializable {
    /** The start page. From here the back button leaves the app. */
    val isRoot: Boolean
        get() = tab == HomeNavTab.HOME && detailSparkId == null && overlay == HomeOverlay.NONE

    /** Another Spark in the Builder is still the same page. */
    fun isSamePageAs(other: HomePage) = copy(editingSparkId = null) == other.copy(editingSparkId = null)

    /** The page of a deleted Spark can no longer be shown. */
    fun canBeShown(sparkIds: Set<String>) = detailSparkId == null || detailSparkId in sparkIds
}
