package com.example.domain.location

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class TurkeyLocationsTest {

    @Before
    fun setUp() {
        val json = javaClass.classLoader!!.getResourceAsStream("turkey_locations.json")!!
            .bufferedReader()
            .readText()
        TurkeyLocations.initializeFromJson(json)
    }

    @Test
    fun resolveProvince_mapsSeedAsciiNames() {
        assertEquals("İstanbul", TurkeyLocations.resolveProvince("Istanbul"))
        assertEquals("İstanbul", TurkeyLocations.resolveProvince("istanbul"))
    }

    @Test
    fun resolveDistrict_mapsSeedAsciiNames() {
        assertEquals("Kadıköy", TurkeyLocations.resolveDistrict("Istanbul", "Kadikoy"))
        assertEquals("Beşiktaş", TurkeyLocations.resolveDistrict("İstanbul", "Besiktas"))
    }

    @Test
    fun districtsFor_istanbul_containsKadikoy() {
        val districts = TurkeyLocations.districtsFor("İstanbul")
        assertTrue(districts.contains("Kadıköy"))
        assertTrue(districts.contains("Beşiktaş"))
    }

    @Test
    fun onProvinceSelected_clearsInvalidDistrict() {
        val (province, district) = TurkeyLocations.onProvinceSelected("Ankara", "Kadıköy")
        assertEquals("Ankara", province)
        assertEquals("", district)
    }

    @Test
    fun onProvinceSelected_keepsValidDistrict() {
        val (province, district) = TurkeyLocations.onProvinceSelected("İstanbul", "Kadikoy")
        assertEquals("İstanbul", province)
        assertEquals("Kadıköy", district)
    }

    @Test
    fun districtsFor_unknownProvince_isEmpty() {
        assertTrue(TurkeyLocations.districtsFor("Unknown").isEmpty())
    }

    @Test
    fun normalizeProvinceAndDistrict_resolvesBoth() {
        val (province, district) = TurkeyLocations.normalizeProvinceAndDistrict("istanbul", "besiktas")
        assertEquals("İstanbul", province)
        assertEquals("Beşiktaş", district)
    }

    @Test
    fun provinces_isSorted() {
        val sorted = TurkeyLocations.provinces.sorted()
        assertEquals(sorted, TurkeyLocations.provinces)
        assertFalse(TurkeyLocations.provinces.isEmpty())
    }

    @Test
    fun provinces_containsAll81Provinces() {
        assertEquals(81, TurkeyLocations.provinces.size)
    }
}
