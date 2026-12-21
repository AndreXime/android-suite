package com.suite.calculator

import org.junit.Assert.assertEquals
import org.junit.Test

class ExpressionEngineTest {
    @Test
    fun respectsPrecedence() {
        assertEquals("14", evaluateExpression("2+3×4"))
    }

    @Test
    fun respectsParentheses() {
        assertEquals("20", evaluateExpression("(2+3)×4"))
    }

    @Test
    fun evaluatesScientificFunctionsInDegrees() {
        assertEquals("0,5", evaluateExpression("sen(30)"))
        assertEquals("3", evaluateExpression("√(9)"))
        assertEquals("2", evaluateExpression("log(100)"))
        assertEquals("8", evaluateExpression("2^3"))
        assertEquals("120", evaluateExpression("5!"))
        assertEquals("0,5", evaluateExpression("50%"))
        assertEquals("55", evaluateExpression("50+10%"))
        assertEquals("1", evaluateExpression("2sen(30)"))
    }

    @Test
    fun rejectsInvalidCases() {
        assertEquals("Erro", evaluateExpression("1÷0"))
        assertEquals("Erro", evaluateExpression("(-3)!"))
        assertEquals("Erro", evaluateExpression("2,5!"))
        assertEquals("Erro", evaluateExpression("2+"))
    }
}
