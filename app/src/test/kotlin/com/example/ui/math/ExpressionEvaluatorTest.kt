package com.example.ui.math

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ExpressionEvaluatorTest {

    private fun evalOk(expr: String, mode: AngleMode = AngleMode.DEG): String {
        val result = ExpressionEvaluator.evaluate(expr, mode)
        assertTrue("Expected Success for '$expr' but got $result", result is EvalResult.Success)
        return (result as EvalResult.Success).formatted
    }

    private fun evalErr(expr: String, mode: AngleMode = AngleMode.DEG) {
        val result = ExpressionEvaluator.evaluate(expr, mode)
        assertTrue("Expected Error for '$expr' but got $result", result is EvalResult.Error)
    }

    @Test
    fun basicArithmeticAndPrecedence() {
        assertEquals("14", evalOk("2+3×4"))
        assertEquals("20", evalOk("(2+3)×4"))
        assertEquals("0.3", evalOk("0.1+0.2"))
        assertEquals("-2", evalOk("3-5"))
        assertEquals("4", evalOk("(-2)^2"))
        assertEquals("512", evalOk("2^3^2"))
    }

    @Test
    fun percentageCalculations() {
        assertEquals("0.5", evalOk("50%"))
        assertEquals("120", evalOk("100+20%"))
        assertEquals("80", evalOk("100-20%"))
        assertEquals("30", evalOk("200×15%"))
        assertEquals("200", evalOk("100÷50%"))
    }

    @Test
    fun scientificFunctionsAndConstants() {
        assertEquals("0.5", evalOk("sin(30)", AngleMode.DEG))
        assertEquals("0", evalOk("cos(90)", AngleMode.DEG))
        assertEquals("1", evalOk("sin(π÷2)", AngleMode.RAD))
        assertEquals("30", evalOk("sin⁻¹(0.5)", AngleMode.DEG))
        assertEquals("2", evalOk("log(100)"))
        assertEquals("1", evalOk("ln(e)"))
        assertEquals("4", evalOk("√(16)"))
        assertEquals("120", evalOk("5!"))
        assertEquals("1", evalOk("0!"))
    }

    @Test
    fun implicitMultiplicationAndAutoClose() {
        assertEquals("14", evalOk("2(3+4)"))
        assertEquals("6.28318530718", evalOk("2π"))
        assertEquals("0.5", evalOk("sin(30", AngleMode.DEG))
    }

    @Test
    fun livePreviewBehavior() {
        assertEquals("14", ExpressionEvaluator.evaluatePreview("2+3×4"))
        assertNull(ExpressionEvaluator.evaluatePreview("123"))
        assertNull(ExpressionEvaluator.evaluatePreview("2+"))
        assertNull(ExpressionEvaluator.evaluatePreview("1÷0"))
    }

    @Test
    fun errorHandling() {
        evalErr("1÷0")
        evalErr("√(-1)")
        evalErr("log(0)")
        evalErr("tan(90)", AngleMode.DEG)
        evalErr("(-3)!")
    }
}
