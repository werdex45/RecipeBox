package ru.werdex.recipebox

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import ru.werdex.recipebox.domain.util.stepTimerSeconds

class StepTimerDurationTest {
    @Test
    fun readsLagmanStepsWithoutStoredTimers() {
        assertEquals(300, stepTimerSeconds("Добавить чеснок и немного потушить, минут 5.", null))
        assertEquals(600, stepTimerSeconds("Добавить редьку, ещё потушить, минут 10.", null))
    }

    @Test
    fun readsOtherNumericDurations() {
        assertEquals(180, stepTimerSeconds("Обжарить минуты 3.", null))
        assertEquals(60, stepTimerSeconds("Потушить 1 минуту.", 0))
        assertEquals(5_400, stepTimerSeconds("Запекать 1,5 часа.", null))
        assertEquals(30, stepTimerSeconds("Перемешивать секунд 30.", null))
    }

    @Test
    fun keepsStoredTimer() {
        assertEquals(120, stepTimerSeconds("Потушить минут 5.", 120))
    }

    @Test
    fun skipsAmbiguousAndRelativeTimes() {
        assertNull(stepTimerSeconds("Тушить минут 40–45.", null))
        assertNull(stepTimerSeconds("Тушить от 5 до 10 минут.", null))
        assertNull(stepTimerSeconds("За 10 минут до окончания добавить соль.", null))
        assertNull(stepTimerSeconds("Жарить 5 минут, затем тушить 10 минут.", null))
        assertNull(stepTimerSeconds("Готовить на 180 градусах.", null))
    }
}
