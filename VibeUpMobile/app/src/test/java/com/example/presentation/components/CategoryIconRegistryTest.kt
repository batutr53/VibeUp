package com.example.presentation.components

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Apps
import androidx.compose.material.icons.filled.DirectionsRun
import androidx.compose.material.icons.filled.TableRestaurant
import androidx.compose.material.icons.filled.Today
import androidx.compose.material.icons.filled.TwoWheeler
import org.junit.Assert.assertEquals
import org.junit.Test

class CategoryIconRegistryTest {

    @Test
    fun motorCategory_resolvesToTwoWheeler() {
        assertEquals(Icons.Default.TwoWheeler, resolveCategoryIcon(null, "Motor"))
        assertEquals(Icons.Default.TwoWheeler, resolveCategoryIcon(null, "Motor Sürüşü"))
        assertEquals(Icons.Default.TwoWheeler, resolveCategoryIcon("two_wheeler", null))
    }

    @Test
    fun masaTenisi_resolvesToTableRestaurant() {
        assertEquals(Icons.Default.TableRestaurant, resolveCategoryIcon(null, "Masa Tenisi"))
        assertEquals(Icons.Default.TableRestaurant, resolveCategoryIcon("table_restaurant", null))
    }

    @Test
    fun discoverFilterChips_resolveToMeaningfulIcons() {
        assertEquals(Icons.Default.Apps, resolveCategoryIcon(null, "Hepsi"))
        assertEquals(Icons.Default.Today, resolveCategoryIcon(null, "Bugün"))
        assertEquals(Icons.Default.DirectionsRun, resolveCategoryIcon(null, "Koşu"))
    }
}
