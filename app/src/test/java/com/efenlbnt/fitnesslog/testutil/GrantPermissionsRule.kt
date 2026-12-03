package com.efenlbnt.fitnesslog.testutil

import android.app.Application
import androidx.test.core.app.ApplicationProvider
import org.junit.rules.ExternalResource
import org.robolectric.Shadows.shadowOf

/**
 * Grants runtime [permissions] before the activity starts (Robolectric), so permission requests return right
 * away instead of showing a system dialog. Order it before the compose rule.
 */
class GrantPermissionsRule(private vararg val permissions: String) : ExternalResource() {
    override fun before() {
        shadowOf(ApplicationProvider.getApplicationContext<Application>()).grantPermissions(*permissions)
    }
}
