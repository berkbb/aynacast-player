package com.babadogan.aynacast.tv

import com.babadogan.aynacast.tv.model.AppLanguage
import com.babadogan.aynacast.tv.model.AppThemeMode
import com.babadogan.aynacast.tv.ui.localization.AirPlayStrings
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File
import javax.xml.parsers.DocumentBuilderFactory

class AirPlayStringsTest {

    @Test
    fun testAllStringsNonBlankAndBilingual() {
        val testDevice = "Test TV"
        val testClient = "iPhone 16"
        val testVersion = "1.0.0"

        for (lang in AppLanguage.entries) {
            assertTrue(AirPlayStrings.appName(lang).isNotBlank())
            assertTrue(AirPlayStrings.appSubtitle(lang).isNotBlank())
            assertTrue(AirPlayStrings.tabSettings(lang).isNotBlank())
            assertTrue(AirPlayStrings.tabAbout(lang).isNotBlank())
            assertTrue(AirPlayStrings.serviceStatusActive(lang).isNotBlank())
            assertTrue(AirPlayStrings.serviceStatusStopped(lang).isNotBlank())
            assertTrue(AirPlayStrings.statusIdle(testDevice, lang).isNotBlank())
            assertTrue(AirPlayStrings.statusConnecting(testClient, lang).isNotBlank())
            assertTrue(AirPlayStrings.statusStreaming(testClient, lang).isNotBlank())
            assertTrue(AirPlayStrings.statusDisconnected(lang).isNotBlank())
            assertTrue(AirPlayStrings.howToConnectTitle(lang).isNotBlank())
            assertTrue(AirPlayStrings.howToConnectInstructions(testDevice, lang).isNotBlank())
            assertTrue(AirPlayStrings.restartService(lang).isNotBlank())
            assertTrue(AirPlayStrings.settingsSectionAppearance(lang).isNotBlank())
            assertTrue(AirPlayStrings.settingsSectionLanguage(lang).isNotBlank())
            assertTrue(AirPlayStrings.settingKeepAliveTitle(lang).isNotBlank())
            assertTrue(AirPlayStrings.settingKeepAliveDesc(lang).isNotBlank())
            assertTrue(AirPlayStrings.keepAliveEnabled(lang).isNotBlank())
            assertTrue(AirPlayStrings.keepAliveDisabled(lang).isNotBlank())
            assertTrue(AirPlayStrings.airplayActiveBadge(lang).isNotBlank())
            assertTrue(AirPlayStrings.aboutVersion(testVersion, lang).isNotBlank())
            assertTrue(AirPlayStrings.aboutArchitectureTitle(lang).isNotBlank())
            assertTrue(AirPlayStrings.aboutArchitectureDesc(lang).isNotBlank())
            assertTrue(AirPlayStrings.aboutProtocolsTitle(lang).isNotBlank())
            assertTrue(AirPlayStrings.aboutProtocolsDesc(lang).isNotBlank())
            assertTrue(AirPlayStrings.aboutDeveloperTitle(lang).isNotBlank())
            assertTrue(AirPlayStrings.aboutDeveloperDesc(lang).isNotBlank())
            assertTrue(AirPlayStrings.aboutLicenseTitle(lang).isNotBlank())
            assertTrue(AirPlayStrings.aboutLicenseDesc(lang).isNotBlank())
            assertTrue(AirPlayStrings.viewLicense(lang).isNotBlank())
            assertTrue(AirPlayStrings.aboutDisclaimerTitle(lang).isNotBlank())
            assertTrue(AirPlayStrings.aboutDisclaimerDesc(lang).isNotBlank())
            assertTrue(AirPlayStrings.showMirroring(lang).isNotBlank())
            assertTrue(AirPlayStrings.mirrorStartingTitle(lang).isNotBlank())
            assertTrue(AirPlayStrings.mirrorStartingSubtitle(testClient, lang).contains(testClient))
            assertTrue(AirPlayStrings.mirrorEndedTitle(lang).isNotBlank())
            assertTrue(AirPlayStrings.castPreparingTitle(lang).isNotBlank())
            assertTrue(AirPlayStrings.castPreparingSubtitle(lang).isNotBlank())
            assertTrue(AirPlayStrings.castEndedTitle(lang).isNotBlank())
            assertTrue(AirPlayStrings.castEndedSubtitle(lang).isNotBlank())
            assertTrue(AirPlayStrings.pinPairedTitle(lang).isNotBlank())
            assertTrue(AirPlayStrings.pinPairedSubtitle(lang).isNotBlank())
            assertTrue(AirPlayStrings.pinExpiredTitle(lang).isNotBlank())
            assertTrue(AirPlayStrings.pinWrongCodeTitle(lang).isNotBlank())
            assertTrue(AirPlayStrings.pinRetrySubtitle(lang).isNotBlank())
            assertTrue(AirPlayStrings.pinLockedTitle(lang).isNotBlank())
            assertTrue(AirPlayStrings.pinLockedSubtitle(5, lang).contains("5"))
            assertTrue(AirPlayStrings.pinLockedSubtitle(1, lang).isNotBlank())
            // Long locks are given in hours: 1440 minutes is 24 hours
            assertTrue(AirPlayStrings.pinLockedSubtitle(1440, lang).contains("24"))
            assertFalse(AirPlayStrings.pinLockedSubtitle(1440, lang).contains("1440"))
            assertTrue(AirPlayStrings.pinCancelledTitle(lang).isNotBlank())
            assertTrue(AirPlayStrings.nowPlayingInApp("Song", "Artist", lang).contains("Song – Artist"))
            assertTrue(AirPlayStrings.showNowPlaying(lang).isNotBlank())
            assertTrue(AirPlayStrings.statusPlayingAudio(testClient, lang).contains(testClient))
            assertTrue(AirPlayStrings.statusConnectedIdle(testClient, lang).contains(testClient))
            assertTrue(AirPlayStrings.receiverOffStatus(lang).isNotBlank())
            assertTrue(AirPlayStrings.receiverOffDesc(lang).isNotBlank())
            assertTrue(AirPlayStrings.receiverStop(lang).isNotBlank())
            assertTrue(AirPlayStrings.stopStreaming(lang).isNotBlank())
            assertTrue(AirPlayStrings.receiverStart(lang).isNotBlank())
            assertTrue(AirPlayStrings.castDrmTitle(lang).isNotBlank())
            assertTrue(AirPlayStrings.castDrmSubtitle(lang).isNotBlank())
            assertTrue(AirPlayStrings.castFailedTitle(lang).isNotBlank())
            assertTrue(AirPlayStrings.castFailedSubtitle(lang).isNotBlank())
            assertTrue(AirPlayStrings.serviceStatusStarting(lang).isNotBlank())
            assertTrue(AirPlayStrings.overlayPermissionTitle(lang).isNotBlank())
            assertTrue(AirPlayStrings.overlayPermissionDesc(lang).isNotBlank())
            assertTrue(AirPlayStrings.overlayPermissionButton(lang).isNotBlank())
            assertTrue(AirPlayStrings.overlayPermissionUnavailable(lang).isNotBlank())
            assertTrue(AirPlayStrings.notificationServiceChannel(lang).isNotBlank())
            assertTrue(AirPlayStrings.notificationServiceChannelDesc(lang).isNotBlank())
            assertTrue(AirPlayStrings.notificationServiceTitle(lang).isNotBlank())
            assertTrue(AirPlayStrings.notificationServiceText(testDevice, lang).isNotBlank())
            assertTrue(AirPlayStrings.notificationStreamChannel(lang).isNotBlank())
            assertTrue(AirPlayStrings.notificationStreamTitle(testClient, lang).isNotBlank())
            assertTrue(AirPlayStrings.notificationStreamText(lang).isNotBlank())
            assertTrue(AirPlayStrings.avSyncTitle(lang).isNotBlank())
            assertTrue(AirPlayStrings.avSyncDesc(lang).isNotBlank())
            assertTrue(AirPlayStrings.avSyncOff(lang).isNotBlank())
            assertTrue(AirPlayStrings.avSyncOn(lang).isNotBlank())
            assertTrue(AirPlayStrings.nowPlayingFrom(testClient, lang).isNotBlank())
            assertTrue(AirPlayStrings.nowPlayingUnknownTitle(lang).isNotBlank())
            assertTrue(AirPlayStrings.nowPlayingPaused(lang).isNotBlank())
            assertTrue(AirPlayStrings.pinTitle(lang).isNotBlank())
            assertTrue(AirPlayStrings.pinInstructions(lang).isNotBlank())
            assertTrue(AirPlayStrings.notificationPinText("1234", lang).contains("1234"))
            assertTrue(AirPlayStrings.notificationVideoCastTitle(lang).isNotBlank())
            assertTrue(AirPlayStrings.notificationVideoCastText(lang).isNotBlank())
            assertTrue(AirPlayStrings.pinSettingTitle(lang).isNotBlank())
            assertTrue(AirPlayStrings.pinSettingDesc(lang).isNotBlank())
            assertTrue(AirPlayStrings.pinOff(lang).isNotBlank())
            assertTrue(AirPlayStrings.pinOn(lang).isNotBlank())
            assertTrue(AirPlayStrings.pinPairedDevices(2, lang).contains("2"))
            assertTrue(AirPlayStrings.pairedDevicesDesc(lang).isNotBlank())
            assertTrue(AirPlayStrings.pinFailedAttempts(12, lang).contains("12"))
            assertTrue(AirPlayStrings.pairedDeviceUnknown(lang).isNotBlank())
            assertTrue(AirPlayStrings.pairedDeviceSince("12.10.2026", lang).contains("12.10.2026"))
            assertTrue(AirPlayStrings.pairedDeviceRemove(lang).isNotBlank())
            assertTrue(AirPlayStrings.pairedDevicesForgetAll(lang).isNotBlank())
            assertTrue(AirPlayStrings.close(lang).isNotBlank())
            assertTrue(AirPlayStrings.autoUpdateTitle(lang).isNotBlank())
            assertTrue(AirPlayStrings.autoUpdateDesc(lang).isNotBlank())
            assertTrue(AirPlayStrings.autoUpdateOff(lang).isNotBlank())
            assertTrue(AirPlayStrings.autoUpdateDaily(lang).isNotBlank())
            assertTrue(AirPlayStrings.autoUpdateWeekly(lang).isNotBlank())
            assertTrue(AirPlayStrings.autoUpdateBanner(testVersion, lang).contains(testVersion))
            assertTrue(AirPlayStrings.aboutStorageTitle(lang).isNotBlank())
            assertTrue(AirPlayStrings.aboutStorageValue("4 GB", "16 GB", 75, lang).contains("75"))
            assertTrue(AirPlayStrings.resetSettingsTitle(lang).isNotBlank())
            assertTrue(AirPlayStrings.resetSettingsDesc(lang).isNotBlank())
            assertTrue(AirPlayStrings.resetSettingsConfirmTitle(lang).isNotBlank())
            assertTrue(AirPlayStrings.resetSettingsConfirmMessage(lang).isNotBlank())
            assertTrue(AirPlayStrings.forgetAllConfirmTitle(lang).isNotBlank())
            assertTrue(AirPlayStrings.forgetAllConfirmMessage(lang).isNotBlank())
            assertTrue(AirPlayStrings.confirm(lang).isNotBlank())
            assertTrue(AirPlayStrings.cancel(lang).isNotBlank())

            for (theme in AppThemeMode.entries) {
                assertTrue(AirPlayStrings.themeName(theme, lang).isNotBlank())
            }

            for (targetLang in AppLanguage.entries) {
                assertTrue(AirPlayStrings.languageName(targetLang, lang).isNotBlank())
            }
        }
    }

    @Test
    fun testTurkishDefaultLanguageDistinction() {
        // Verify Turkish and English translations are distinct for key UI terms
        assertNotEquals(AirPlayStrings.appName(AppLanguage.TR), AirPlayStrings.appName(AppLanguage.EN))
        assertNotEquals(AirPlayStrings.tabSettings(AppLanguage.TR), AirPlayStrings.tabSettings(AppLanguage.EN))
        assertNotEquals(AirPlayStrings.tabAbout(AppLanguage.TR), AirPlayStrings.tabAbout(AppLanguage.EN))
        assertNotEquals(AirPlayStrings.restartService(AppLanguage.TR), AirPlayStrings.restartService(AppLanguage.EN))
        assertNotEquals(AirPlayStrings.airplayActiveBadge(AppLanguage.TR), AirPlayStrings.airplayActiveBadge(AppLanguage.EN))
        assertNotEquals(AirPlayStrings.settingsSectionAppearance(AppLanguage.TR), AirPlayStrings.settingsSectionAppearance(AppLanguage.EN))
        assertNotEquals(AirPlayStrings.settingsSectionLanguage(AppLanguage.TR), AirPlayStrings.settingsSectionLanguage(AppLanguage.EN))
        assertNotEquals(AirPlayStrings.settingKeepAliveTitle(AppLanguage.TR), AirPlayStrings.settingKeepAliveTitle(AppLanguage.EN))
        assertNotEquals(AirPlayStrings.settingKeepAliveDesc(AppLanguage.TR), AirPlayStrings.settingKeepAliveDesc(AppLanguage.EN))
        assertNotEquals(AirPlayStrings.keepAliveEnabled(AppLanguage.TR), AirPlayStrings.keepAliveEnabled(AppLanguage.EN))
        assertNotEquals(AirPlayStrings.keepAliveDisabled(AppLanguage.TR), AirPlayStrings.keepAliveDisabled(AppLanguage.EN))
        assertNotEquals(AirPlayStrings.themeName(AppThemeMode.DARK, AppLanguage.TR), AirPlayStrings.themeName(AppThemeMode.DARK, AppLanguage.EN))
        assertNotEquals(AirPlayStrings.languageName(AppLanguage.TR, AppLanguage.TR), AirPlayStrings.languageName(AppLanguage.TR, AppLanguage.EN))
        assertNotEquals(AirPlayStrings.showMirroring(AppLanguage.TR), AirPlayStrings.showMirroring(AppLanguage.EN))
        assertNotEquals(AirPlayStrings.overlayPermissionDesc(AppLanguage.TR), AirPlayStrings.overlayPermissionDesc(AppLanguage.EN))
        assertNotEquals(AirPlayStrings.notificationServiceTitle(AppLanguage.TR), AirPlayStrings.notificationServiceTitle(AppLanguage.EN))
    }

    @Test
    fun testLicenseTextMatchesRepositoryLicense() {
        // The repository ships under the GPL-3.0 (see LICENSE; required by the bundled playfair code); the About screen must say so.
        for (lang in AppLanguage.entries) {
            assertTrue(AirPlayStrings.aboutLicenseDesc(lang).contains("GPL-3.0"))
            assertFalse(AirPlayStrings.aboutLicenseDesc(lang).contains("Apache"))
        }
    }

    @Test
    fun testXmlStringResourcesOneToOneMatching() {
        // Parse values/strings.xml, values-en and values-ro to ensure 100% 1:1 key parity
        val baseDir = File("src/main/res")
        val trStringsFile = File(baseDir, "values/strings.xml")
        val enStringsFile = File(baseDir, "values-en/strings.xml")
        val roStringsFile = File(baseDir, "values-ro/strings.xml")

        if (!trStringsFile.exists() || !enStringsFile.exists() || !roStringsFile.exists()) {
            return // Skip if running from different working dir
        }

        fun extractKeys(file: File): Set<String> {
            val db = DocumentBuilderFactory.newInstance().newDocumentBuilder()
            val doc = db.parse(file)
            val nodes = doc.getElementsByTagName("string")
            val keys = mutableSetOf<String>()
            for (i in 0 until nodes.length) {
                val node = nodes.item(i)
                val key = node.attributes.getNamedItem("name")?.nodeValue
                if (key != null) keys.add(key)
            }
            return keys
        }

        val trKeys = extractKeys(trStringsFile)
        val enKeys = extractKeys(enStringsFile)

        assertFalse("Turkish strings should not be empty", trKeys.isEmpty())
        assertFalse("English strings should not be empty", enKeys.isEmpty())
        assertEquals("values/strings.xml and values-en/strings.xml must have exactly matching 1:1 keys", trKeys, enKeys)
        assertEquals("values/strings.xml and values-ro/strings.xml must have exactly matching 1:1 keys", trKeys, extractKeys(roStringsFile))
    }
}
