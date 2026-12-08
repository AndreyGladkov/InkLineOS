package io.github.andreygladkov.inklineos.settings.offline

/**
 * Since Android 14 registering a ContentObserver throws SecurityException when no installed app declares the
 * authority, which for another app's provider means it is missing, older or being reinstalled. Instead of
 * crashing, the subscription stays inactive until [ensure] is called again after packages change.
 */
class ContentSubscription(private val subscribe: () -> Unit) {
    var isActive = false
        private set

    fun ensure(): Boolean {
        if (!isActive) isActive = try {
            subscribe()
            true
        } catch (_: SecurityException) {
            false
        }
        return isActive
    }
}
