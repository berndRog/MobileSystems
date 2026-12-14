package de.rogallab.mobile.shared.data.network

/**
 * Legt die Vorabprüfung für das aktive Android-Standardnetz fest.
 * NONE überspringt die Prüfung. LOCAL_NETWORK verlangt WLAN oder Ethernet.
 * INTERNET verlangt NET_CAPABILITY_INTERNET und NET_CAPABILITY_VALIDATED.
 */
enum class ConnectionPolicy {
   NONE,
   LOCAL_NETWORK,
   INTERNET
}