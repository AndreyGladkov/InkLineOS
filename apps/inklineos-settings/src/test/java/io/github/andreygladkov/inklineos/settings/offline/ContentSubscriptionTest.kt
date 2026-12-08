package io.github.andreygladkov.inklineos.settings.offline

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class ContentSubscriptionTest {
    @Test
    fun aMissingProviderLeavesTheSubscriptionInactiveInsteadOfThrowing() {
        val subscription = ContentSubscription { throw SecurityException("Failed to find provider") }

        assertFalse(subscription.ensure())
        assertFalse(subscription.isActive)
    }

    @Test
    fun aProviderInstalledLaterIsSubscribedToOnTheNextTry() {
        var providerInstalled = false
        val subscription = ContentSubscription { if (!providerInstalled) throw SecurityException() }
        subscription.ensure()

        providerInstalled = true

        assertTrue(subscription.ensure())
    }

    @Test
    fun anActiveSubscriptionIsNotRegisteredTwice() {
        var registrations = 0
        val subscription = ContentSubscription { registrations++ }

        subscription.ensure()
        subscription.ensure()

        assertEquals(1, registrations)
    }
}
