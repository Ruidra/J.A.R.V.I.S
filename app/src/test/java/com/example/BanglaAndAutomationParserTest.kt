package com.example

import com.example.domain.FocusProfile
import com.example.domain.OfflineCommandParser
import com.example.domain.ParsedAction
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class BanglaAndAutomationParserTest {

    @Test
    fun parsesBanglaAndBanglishCallCommands() {
        val a1 = OfflineCommandParser.parse("কল করো আম্মু")
        assertTrue(a1 is ParsedAction.CallContact)
        assertEquals("আম্মু", (a1 as ParsedAction.CallContact).target)

        val a2 = OfflineCommandParser.parse("রাহুল কে ফোন দাও")
        assertTrue(a2 is ParsedAction.CallContact)
        assertEquals("রাহুল", (a2 as ParsedAction.CallContact).target)

        val a3 = OfflineCommandParser.parse("phone koro ০১৭১২৩৪৫৬৭৮")
        assertTrue(a3 is ParsedAction.CallContact)
        assertEquals("01712345678", (a3 as ParsedAction.CallContact).target)

        val a4 = OfflineCommandParser.parse("Call Mom")
        assertTrue(a4 is ParsedAction.CallContact)
        assertEquals("Mom", (a4 as ParsedAction.CallContact).target)
    }

    @Test
    fun parsesFocusGuardCommandsInBanglaAndEnglish() {
        val f1 = OfflineCommandParser.parse("ফোকাস গার্ড চালু করো ৪৫ মিনিট")
        assertTrue(f1 is ParsedAction.FocusGuardControl)
        val fg1 = f1 as ParsedAction.FocusGuardControl
        assertTrue(fg1.enable)
        assertEquals(45, fg1.durationMinutes)

        val f2 = OfflineCommandParser.parse("ফোকাস গার্ড বন্ধ করো")
        assertTrue(f2 is ParsedAction.FocusGuardControl)
        assertEquals(false, (f2 as ParsedAction.FocusGuardControl).enable)

        val f3 = OfflineCommandParser.parse("study mode 60 minutes")
        assertTrue(f3 is ParsedAction.FocusGuardControl)
        val fg3 = f3 as ParsedAction.FocusGuardControl
        assertTrue(fg3.enable)
        assertEquals(60, fg3.durationMinutes)
        assertEquals(FocusProfile.DEEP_STUDY, fg3.profile)
    }

    @Test
    fun parsesHumanLikeAutomationCommands() {
        assertTrue(OfflineCommandParser.parse("হোম স্ক্রিনে যাও") is ParsedAction.UiHome)
        assertTrue(OfflineCommandParser.parse("ব্যাক করো") is ParsedAction.UiBack)
        assertTrue(OfflineCommandParser.parse("স্ক্রিনশট নাও") is ParsedAction.UiScreenshot)

        val scroll = OfflineCommandParser.parse("নিচে স্ক্রল করো")
        assertTrue(scroll is ParsedAction.UiScroll)
        assertEquals("down", (scroll as ParsedAction.UiScroll).direction)

        val tap = OfflineCommandParser.parse("ক্লিক করো Subscribe")
        assertTrue(tap is ParsedAction.UiTap)
        assertEquals("Subscribe", (tap as ParsedAction.UiTap).targetText)

        val type = OfflineCommandParser.parse("টাইপ করো কেমন আছো")
        assertTrue(type is ParsedAction.UiTypeText)
        assertEquals("কেমন আছো", (type as ParsedAction.UiTypeText).text)
    }

    @Test
    fun parsesLanguageAndBanglaDeviceControls() {
        val lang = OfflineCommandParser.parse("বাংলায় কথা বলো")
        assertTrue(lang is ParsedAction.SwitchLanguage)
        assertEquals("bn", (lang as ParsedAction.SwitchLanguage).languageCode)

        assertTrue(OfflineCommandParser.parse("ভলিউম বাড়াও") is ParsedAction.VolumeUp)
        assertTrue(OfflineCommandParser.parse("ইউটিউব খোলো") is ParsedAction.YouTube)
        assertTrue(OfflineCommandParser.parse("ব্যাটারি কত") is ParsedAction.BatteryHealth)
    }
}
