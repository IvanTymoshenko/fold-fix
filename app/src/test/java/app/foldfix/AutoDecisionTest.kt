package app.foldfix

import org.junit.Assert.assertEquals
import org.junit.Test

class AutoDecisionTest {
    @Test fun locksWellBelowThreshold() = assertEquals(true, AutoService.decide(90f, locked = false, threshold = 130))
    @Test fun noFlickerJustBelowThreshold() = assertEquals(null, AutoService.decide(125f, locked = false, threshold = 130))
    @Test fun unlocksPastThreshold() = assertEquals(false, AutoService.decide(140f, locked = true, threshold = 130))
    @Test fun staysLockedBelowThreshold() = assertEquals(null, AutoService.decide(100f, locked = true, threshold = 130))
    @Test fun staysUnlockedWhenOpen() = assertEquals(null, AutoService.decide(175f, locked = false, threshold = 130))
    @Test fun noLockWhenClosed() = assertEquals(null, AutoService.decide(0f, locked = false, threshold = 130))
    @Test fun unlocksWhenClosed() = assertEquals(false, AutoService.decide(2f, locked = true, threshold = 130))
    @Test fun locksOnceOpened() = assertEquals(true, AutoService.decide(10f, locked = false, threshold = 130))
}
