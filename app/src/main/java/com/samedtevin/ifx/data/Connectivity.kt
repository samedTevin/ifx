package com.samedtevin.ifx.data

import android.content.Context
import android.net.ConnectivityManager
import android.net.NetworkCapabilities

/** False in airplane mode and without Wi-Fi and mobile data, so that nobody waits for a request that cannot arrive. */
fun isOnline(context: Context): Boolean = runCatching {
    val manager = context.getSystemService(Context.CONNECTIVITY_SERVICE) as ConnectivityManager
    manager.getNetworkCapabilities(manager.activeNetwork)?.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET) == true
}.getOrDefault(true)
