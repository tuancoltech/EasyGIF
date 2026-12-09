package com.nht.gif.explore

import java.io.IOException
import kotlin.coroutines.ContinuationInterceptor
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.cancelAndJoin
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.currentTime
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertSame
import org.junit.Assert.assertTrue
import org.junit.Assert.fail
import org.junit.Test

/**
 * Verifies the fallback chain of [RemoteConfigPromotedAppsRepository] (fresh fetch, then the cached
 * list, then the bundled default) with a [FakeGateway] and virtual time, so the 5-second limit is
 * checked without waiting.
 */
class RemoteConfigPromotedAppsRepositoryTest {

  /**
   * A [RemoteConfigGateway] whose three values are plain fields, and whose fetch runs [onFetch].
   *
   * [fetchCalls] and [fetchDispatcher] record how the repository used it.
   */
  private class FakeGateway(
    var activated: String = "",
    private val default: String = "",
    private val onFetch: suspend FakeGateway.() -> Boolean = { true },
  ) : RemoteConfigGateway {
    var fetchCalls = 0
    var fetchDispatcher: ContinuationInterceptor? = null

    override suspend fun fetchAndActivate(): Boolean {
      fetchCalls++
      fetchDispatcher = currentCoroutineContext()[ContinuationInterceptor]
      return onFetch()
    }

    override fun activatedJson() = activated

    override fun defaultJson() = default
  }

  /** A promoted-apps list holding one valid entry for each of [ids], in order. */
  private fun json(vararg ids: String) =
    ids.joinToString(prefix = "[", postfix = "]") { """{"packageId": "$it", "title": "App $it"}""" }

  /**
   * A repository over [gateway] whose "IO" work runs on [dispatcher], a test dispatcher that shares
   * this scope's virtual clock.
   */
  private fun TestScope.repository(
    gateway: RemoteConfigGateway,
    host: String = "com.nht.gif",
    dispatcher: CoroutineDispatcher = StandardTestDispatcher(testScheduler),
  ) = RemoteConfigPromotedAppsRepository(gateway, host, ioDispatcher = dispatcher)

  /** Package IDs returned by [repository], in order. */
  private suspend fun RemoteConfigPromotedAppsRepository.ids() = getPromotedApps().map { it.packageId }

  @Test
  fun `freshly fetched list is returned`() = runTest {
    val gateway = FakeGateway(activated = json("old"), default = json("default")) {
      activated = json("new")
      true
    }

    assertEquals(listOf("new"), repository(gateway).ids())
    assertEquals(1, gateway.fetchCalls)
  }

  @Test
  fun `cached list is returned when the fetch fails`() = runTest {
    val gateway = FakeGateway(activated = json("cached"), default = json("default")) {
      throw IOException("offline")
    }

    assertEquals(listOf("cached"), repository(gateway).ids())
  }

  @Test
  fun `cached list is returned when the fetch takes longer than five seconds`() = runTest {
    val gateway = FakeGateway(activated = json("cached"), default = json("default")) {
      delay(10_000)
      activated = json("late")
      true
    }

    assertEquals(listOf("cached"), repository(gateway).ids())
    assertEquals(5_000, currentTime)
  }

  @Test
  fun `fetch that finishes just inside five seconds is used`() = runTest {
    val gateway = FakeGateway(activated = json("cached")) {
      delay(4_999)
      activated = json("new")
      true
    }

    assertEquals(listOf("new"), repository(gateway).ids())
  }

  @Test
  fun `default list is returned when the cached value is invalid`() = runTest {
    val gateway = FakeGateway(activated = "not json", default = json("default"))

    assertEquals(listOf("default"), repository(gateway).ids())
  }

  @Test
  fun `default list is returned when the cached list has no usable entry`() = runTest {
    val gateway = FakeGateway(activated = json("com.nht.gif"), default = json("default"))

    assertEquals(listOf("default"), repository(gateway).ids())
  }

  @Test
  fun `empty list is returned when the cached and default values are invalid`() = runTest {
    val gateway = FakeGateway(activated = "not json", default = "")

    assertEquals(emptyList<String>(), repository(gateway).ids())
  }

  @Test
  fun `host app is removed from the returned list`() = runTest {
    val gateway = FakeGateway(activated = json("com.nht.gif", "other"))

    assertEquals(listOf("other"), repository(gateway, host = "com.nht.gif.debug").ids())
  }

  @Test
  fun `cancellation thrown by the fetch is not swallowed`() = runTest {
    val gateway = FakeGateway(activated = json("cached")) { throw CancellationException("stop") }

    try {
      repository(gateway).getPromotedApps()
      fail("Expected a CancellationException")
    } catch (expected: CancellationException) {
      assertEquals("stop", expected.message)
    }
  }

  @Test
  fun `caller that is cancelled while fetching is cancelled`() = runTest {
    val gateway = FakeGateway(activated = json("cached")) {
      delay(10_000)
      true
    }
    val job = launch { repository(gateway).getPromotedApps() }
    runCurrent()

    job.cancelAndJoin()

    assertTrue(job.isCancelled)
    assertEquals(1, gateway.fetchCalls)
  }

  @Test
  fun `fetch runs on the injected IO dispatcher`() = runTest {
    val io = StandardTestDispatcher(testScheduler)
    val gateway = FakeGateway(activated = json("cached"))

    repository(gateway, dispatcher = io).ids()

    assertSame(io, gateway.fetchDispatcher)
  }
}
