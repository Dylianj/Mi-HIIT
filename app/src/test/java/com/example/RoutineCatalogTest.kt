package com.example

import com.example.data.model.BarBlockMode
import com.example.data.model.RoutineCatalog
import com.example.data.model.RoutineType
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class RoutineCatalogTest {

    @Test
    fun mixedEquipment_totalsExactly1800Seconds() {
        val steps = RoutineCatalog.buildSteps(
            type = RoutineType.MIXED_EQUIPMENT,
            variants = RoutineCatalog.defaultVariants()
        )
        assertEquals(1800, steps.sumOf { it.durationSec })
        assertEquals(16, steps.count { it.isMachineInterval })
    }

    @Test
    fun bodyweightHome_totalsExactly1800Seconds() {
        val steps = RoutineCatalog.buildSteps(
            type = RoutineType.BODYWEIGHT_HOME,
            variants = RoutineCatalog.defaultVariants()
        )
        assertEquals(1800, steps.sumOf { it.durationSec })
        assertEquals(16, steps.count { it.intervalTotal == 16 })
    }

    @Test
    fun multifunctionBar_hiitModeTotalsExactly1800SecondsWithSingleSwap() {
        val steps = RoutineCatalog.buildSteps(
            type = RoutineType.MULTIFUNCTION_BAR,
            variants = RoutineCatalog.defaultVariants(),
            barMode = BarBlockMode.HIIT_35_25
        )
        assertEquals(1800, steps.sumOf { it.durationSec })
        assertEquals(1, steps.count { it.isHardwareSwap })
    }

    @Test
    fun multifunctionBar_repsModeUsesAutoRest60sAndSingleSwap() {
        val steps = RoutineCatalog.buildSteps(
            type = RoutineType.MULTIFUNCTION_BAR,
            variants = RoutineCatalog.defaultVariants(),
            barMode = BarBlockMode.REPS_AUTO_REST
        )
        assertEquals(1, steps.count { it.isHardwareSwap })
        assertTrue(steps.any { it.isRepBased })
    }
}
