package com.superdevice.core.common.result

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class SuperResultTest {

    @Test
    fun `onSuccess runs action and returns original result for Success`() {
        val result: SuperResult<Int> = SuperResult.Success(42)
        var captured = -1

        val returned = result.onSuccess { captured = it }

        assertEquals(42, captured)
        assertEquals(result, returned)
    }

    @Test
    fun `onSuccess does not run action for Error`() {
        val result: SuperResult<Int> = SuperResult.Error(IllegalStateException("boom"))
        var ran = false

        result.onSuccess { ran = true }

        assertTrue(!ran)
    }

    @Test
    fun `onError runs action and returns original result for Error`() {
        val throwable = IllegalStateException("boom")
        val result: SuperResult<Int> = SuperResult.Error(throwable, "boom")
        var capturedMessage: String? = null

        val returned = result.onError { _, message -> capturedMessage = message }

        assertEquals("boom", capturedMessage)
        assertEquals(result, returned)
    }

    @Test
    fun `Error defaults message to the throwable's message`() {
        val result = SuperResult.Error(IllegalStateException("kaboom"))
        assertEquals("kaboom", result.message)
    }
}
