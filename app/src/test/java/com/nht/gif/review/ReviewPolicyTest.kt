package com.nht.gif.review

import java.util.concurrent.TimeUnit
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Verifies when [ReviewPolicy] considers a rating prompt due, using fixed timestamps so the result
 * does not depend on the clock.
 */
class ReviewPolicyTest {

  private val policy = ReviewPolicy()
  private val now = TimeUnit.DAYS.toMillis(20_000)

  /** The timestamp that lies [days] days before [now]. */
  private fun daysAgo(days: Long) = now - TimeUnit.DAYS.toMillis(days)

  @Test
  fun `not due before any export`() {
    assertFalse(policy.isDue(successCount = 0, lastRequestedAtMillis = null, nowMillis = now))
  }

  @Test
  fun `not due after the first export`() {
    assertFalse(policy.isDue(successCount = 1, lastRequestedAtMillis = null, nowMillis = now))
  }

  @Test
  fun `due after the second export when never requested`() {
    assertTrue(policy.isDue(successCount = 2, lastRequestedAtMillis = null, nowMillis = now))
  }

  @Test
  fun `not due 29 days after the last request`() {
    assertFalse(policy.isDue(successCount = 5, lastRequestedAtMillis = daysAgo(29), nowMillis = now))
  }

  @Test
  fun `not due one millisecond short of 30 days`() {
    assertFalse(policy.isDue(successCount = 5, lastRequestedAtMillis = daysAgo(30) + 1, nowMillis = now))
  }

  @Test
  fun `due exactly 30 days after the last request`() {
    assertTrue(policy.isDue(successCount = 5, lastRequestedAtMillis = daysAgo(30), nowMillis = now))
  }

  @Test
  fun `an old request does not make the first export due`() {
    assertFalse(policy.isDue(successCount = 1, lastRequestedAtMillis = daysAgo(90), nowMillis = now))
  }

  @Test
  fun `not due when the last request lies in the future`() {
    assertFalse(policy.isDue(successCount = 5, lastRequestedAtMillis = daysAgo(-1), nowMillis = now))
  }
}
