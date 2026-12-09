package com.nht.gif.explore

import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Test

/**
 * Verifies that [ExploreAppsViewModel] turns the answer of a [PromotedAppsRepository] into the
 * screen state, and asks for it only once, using a [FakeRepository] and a test main dispatcher.
 */
@OptIn(ExperimentalCoroutinesApi::class)
class ExploreAppsViewModelTest {

  /** A repository that returns whatever [answer] produces and counts how often it is asked. */
  private class FakeRepository(private val answer: suspend () -> List<PromotedApp>) : PromotedAppsRepository {
    var calls = 0

    override suspend fun getPromotedApps(): List<PromotedApp> {
      calls++
      return answer()
    }
  }

  private val one = PromotedApp("a.one", "One", "https://example.com/1.png")
  private val two = PromotedApp("a.two", "Two", "")

  @Before
  fun setUp() {
    Dispatchers.setMain(StandardTestDispatcher())
  }

  @After
  fun tearDown() {
    Dispatchers.resetMain()
  }

  @Test
  fun `state is Loading until the repository answers`() = runTest {
    val answer = CompletableDeferred<List<PromotedApp>>()
    val viewModel = ExploreAppsViewModel(FakeRepository { answer.await() })
    assertEquals(ExploreAppsUiState.Loading, viewModel.uiState.value)

    advanceUntilIdle()
    assertEquals(ExploreAppsUiState.Loading, viewModel.uiState.value)

    answer.complete(listOf(one))
    advanceUntilIdle()
    assertEquals(ExploreAppsUiState.Apps(listOf(one)), viewModel.uiState.value)
  }

  @Test
  fun `non-empty list becomes Apps in the same order`() = runTest {
    val viewModel = ExploreAppsViewModel(FakeRepository { listOf(two, one) })

    advanceUntilIdle()

    assertEquals(ExploreAppsUiState.Apps(listOf(two, one)), viewModel.uiState.value)
  }

  @Test
  fun `empty list becomes Empty`() = runTest {
    val viewModel = ExploreAppsViewModel(FakeRepository { emptyList() })

    advanceUntilIdle()

    assertEquals(ExploreAppsUiState.Empty, viewModel.uiState.value)
  }

  @Test
  fun `repository is asked once however often the state is read`() = runTest {
    val repository = FakeRepository { listOf(one) }
    val viewModel = ExploreAppsViewModel(repository)
    advanceUntilIdle()

    repeat(3) { viewModel.uiState.first() }

    assertEquals(1, repository.calls)
  }

  @Test
  fun `factory creates a view model that loads from the given repository`() = runTest {
    val repository = FakeRepository { listOf(one) }

    val viewModel = ExploreAppsViewModel.factory(repository).create(ExploreAppsViewModel::class.java)
    advanceUntilIdle()

    assertEquals(ExploreAppsUiState.Apps(listOf(one)), viewModel.uiState.value)
    assertEquals(1, repository.calls)
  }
}
