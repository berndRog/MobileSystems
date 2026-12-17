package de.rogallab.mobile.testing

import de.rogallab.mobile.shared.domain.utilities.resultOf
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first

suspend fun <T> Flow<Result<T>>.readSelection(): Result<T> =
   resultOf(block = { first().getOrThrow() })
