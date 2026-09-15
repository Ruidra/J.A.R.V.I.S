package com.example

import com.example.domain.OfflineCommandParser
import com.example.domain.ParsedAction
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ExampleUnitTest {

    @Test
    fun testParseGodMode() {
        val actionOn = OfflineCommandParser.parse("Jarvis, engage god mode immediately")
        assertTrue(actionOn is ParsedAction.GodMode)
        assertEquals(true, (actionOn as ParsedAction.GodMode).enable)

        val actionOff = OfflineCommandParser.parse("deactivate god mode")
        assertTrue(actionOff is ParsedAction.GodMode)
        assertEquals(false, (actionOff as ParsedAction.GodMode).enable)
    }

    @Test
    fun testParseResearch() {
        val action = OfflineCommandParser.parse("deep research on Quantum Computing")
        assertTrue(action is ParsedAction.Research)
        assertEquals("quantum computing", (action as ParsedAction.Research).topic)
    }

    @Test
    fun testParseNavigation() {
        val action = OfflineCommandParser.parse("directions to Central Park")
        assertTrue(action is ParsedAction.NavigateTo)
        assertEquals("central park", (action as ParsedAction.NavigateTo).destination)
    }

    @Test
    fun testParsePlacesSearch() {
        val action = OfflineCommandParser.parse("find nearby coffee shops")
        assertTrue(action is ParsedAction.SearchPlaces)
        assertEquals("coffee shops", (action as ParsedAction.SearchPlaces).query)
    }

    @Test
    fun testParseProcessOptimization() {
        val action = OfflineCommandParser.parse("optimize processes and clean ram")
        assertTrue(action is ParsedAction.OptimizeProcesses)
    }

    @Test
    fun testParseStorageBreakdown() {
        val action = OfflineCommandParser.parse("show storage breakdown")
        assertTrue(action is ParsedAction.StorageBreakdown)
    }

    @Test
    fun testParsePermissions() {
        val action = OfflineCommandParser.parse("check permissions")
        assertTrue(action is ParsedAction.CheckPermissions)
    }

    @Test
    fun testParseVolume() {
        val action = OfflineCommandParser.parse("set volume to 80 percent")
        assertTrue(action is ParsedAction.Volume)
        assertEquals(80, (action as ParsedAction.Volume).percentage)
    }

    @Test
    fun testParseOverdrive() {
        val action = OfflineCommandParser.parse("Jarvis activate overdrive mode")
        assertTrue(action is ParsedAction.Overdrive)
    }

    @Test
    fun testParseVoiceStudio() {
        val action = OfflineCommandParser.parse("open voice studio and change voice")
        assertTrue(action is ParsedAction.VoiceStudio)
    }

    @Test
    fun testParseFlashlightStrobe() {
        val action = OfflineCommandParser.parse("emergency tactical strobe light")
        assertTrue(action is ParsedAction.FlashlightStrobe)
    }

    @Test
    fun testParseSaveNote() {
        val action = OfflineCommandParser.parse("take note buy titanium armor")
        assertTrue(action is ParsedAction.SaveNote)
        assertEquals("buy titanium armor", (action as ParsedAction.SaveNote).note)
    }

    @Test
    fun testParseBatteryHealth() {
        val action = OfflineCommandParser.parse("check battery health and power")
        assertTrue(action is ParsedAction.BatteryHealth)
    }
}
