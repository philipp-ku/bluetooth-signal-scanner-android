package de.btsignal.meter.domain

import de.btsignal.meter.domain.model.DeviceFilter
import de.btsignal.meter.domain.model.SignalQuality
import de.btsignal.meter.domain.policy.CompanyNames
import de.btsignal.meter.domain.policy.DistanceEstimator
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/** Tests the domain policies: signal quality, distance estimation, company names and filters. */
class PolicyTest {

    @Test
    fun `distance is one meter at reference rssi and grows with weaker signal`() {
        val estimator = DistanceEstimator()
        assertEquals(1.0, estimator.estimateMeters(-59, txPowerDbm = null), 1e-9)
        assertEquals(1.0, estimator.estimateMeters(-45, txPowerDbm = -4), 1e-9)
        assertTrue(estimator.estimateMeters(-80, null) > estimator.estimateMeters(-60, null))
    }

    @Test
    fun `signal quality thresholds and bars`() {
        assertEquals(SignalQuality.EXCELLENT, SignalQuality.of(-55))
        assertEquals(SignalQuality.GOOD, SignalQuality.of(-56))
        assertEquals(SignalQuality.FAIR, SignalQuality.of(-77))
        assertEquals(SignalQuality.WEAK, SignalQuality.of(-87))
        assertEquals(SignalQuality.POOR, SignalQuality.of(-120))
        assertEquals(5, SignalQuality.EXCELLENT.bars)
        assertEquals(1, SignalQuality.POOR.bars)
    }

    @Test
    fun `company names lose legal suffixes`() {
        assertEquals("Apple", CompanyNames.shorten("Apple, Inc."))
        assertEquals("Samsung Electronics", CompanyNames.shorten("Samsung Electronics Co. Ltd."))
        assertEquals("Google", CompanyNames.shorten("Google LLC"))
        assertEquals("Rosenberger Hochfrequenztechnik", CompanyNames.shorten("Rosenberger Hochfrequenztechnik GmbH & Co. KG"))
        assertEquals("Microsoft", CompanyNames.shorten("Microsoft"))
    }

    @Test
    fun `minimum rssi filter cycles through its steps`() {
        val steps = generateSequence(DeviceFilter()) { it.withNextMinimumRssiStep() }.take(6).map { it.minimumRssi }.toList()
        assertEquals(listOf(null, -90, -80, -70, -60, null), steps)
        assertEquals(null, DeviceFilter(minimumRssi = -42).withNextMinimumRssiStep().minimumRssi)
    }
}
