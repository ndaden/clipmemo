package com.danstudios.reelnotes.update

import com.google.android.play.core.install.model.UpdateAvailability
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class InAppUpdateControllerTest {

    @Test
    fun `shouldStartFlexibleUpdate returns true only when update available, allowed, and not yet prompted`() {
        assertTrue(
            InAppUpdateController.shouldStartFlexibleUpdate(
                updateAvailability = UpdateAvailability.UPDATE_AVAILABLE,
                isFlexibleAllowed = true,
                hasPromptedThisSession = false
            )
        )
    }

    @Test
    fun `shouldStartFlexibleUpdate returns false when already prompted or unavailable or disallowed`() {
        assertFalse(
            InAppUpdateController.shouldStartFlexibleUpdate(
                updateAvailability = UpdateAvailability.UPDATE_AVAILABLE,
                isFlexibleAllowed = true,
                hasPromptedThisSession = true
            )
        )
        assertFalse(
            InAppUpdateController.shouldStartFlexibleUpdate(
                updateAvailability = UpdateAvailability.UPDATE_NOT_AVAILABLE,
                isFlexibleAllowed = true,
                hasPromptedThisSession = false
            )
        )
        assertFalse(
            InAppUpdateController.shouldStartFlexibleUpdate(
                updateAvailability = UpdateAvailability.UPDATE_AVAILABLE,
                isFlexibleAllowed = false,
                hasPromptedThisSession = false
            )
        )
    }
}
