package com.taskflow.app.ui

import androidx.compose.ui.unit.dp
import org.junit.Assert.assertEquals
import org.junit.Test

class ConcentricRadiusTest {

    @Test
    fun concentricRadiusSubtractsPaddingAndFloorsAtZero() {
        // The audited nestings: dialog, momentum, composer, widget.
        assertEquals(20.dp, concentricRadius(32.dp, 12.dp))
        assertEquals(12.dp, concentricRadius(32.dp, 20.dp))
        assertEquals(10.dp, concentricRadius(24.dp, 14.dp))
        assertEquals(0.dp, concentricRadius(12.dp, 20.dp))
        assertEquals(14.dp, concentricRadius(24.dp, 10.dp))
    }

    @Test
    fun nestedSurfaceRadiusFloorsAtExtraSmall() {
        // Dialog-content nestings: inset past the corner zone.
        assertEquals(12.dp, nestedSurfaceRadius(20.dp, 20.dp))
        // Flush nestings keep the exact concentric value.
        assertEquals(20.dp, nestedSurfaceRadius(32.dp, 12.dp))
        assertEquals(12.dp, nestedSurfaceRadius(32.dp, 20.dp))
    }
}
