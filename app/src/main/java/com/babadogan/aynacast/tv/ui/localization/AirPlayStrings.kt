package com.babadogan.aynacast.tv.ui.localization

import com.babadogan.aynacast.tv.model.AppLanguage
import com.babadogan.aynacast.tv.model.AppThemeMode

/**
 * The app's texts in the language asked for. The texts themselves live in one file per language
 * ([StringsTr], [StringsEn], [StringsRo]) behind [AppStrings]; nothing is written here.
 */
object AirPlayStrings {

    private fun table(lang: AppLanguage): AppStrings = when (lang) {
        AppLanguage.TR -> StringsTr
        AppLanguage.EN -> StringsEn
        AppLanguage.RO -> StringsRo
    }

    fun appName(lang: AppLanguage): String = table(lang).appName()

    fun appSubtitle(lang: AppLanguage): String = table(lang).appSubtitle()

    fun tabSettings(lang: AppLanguage): String = table(lang).tabSettings()

    fun tabAbout(lang: AppLanguage): String = table(lang).tabAbout()

    fun deviceInfoTitle(lang: AppLanguage): String = table(lang).deviceInfoTitle()

    fun deviceInfoPort(lang: AppLanguage): String = table(lang).deviceInfoPort()

    fun deviceInfoResolution(lang: AppLanguage): String = table(lang).deviceInfoResolution()

    fun deviceInfoMac(mac: String, lang: AppLanguage): String = table(lang).deviceInfoMac(mac)

    fun serviceStatusActive(lang: AppLanguage): String = table(lang).serviceStatusActive()

    fun serviceStatusStopped(lang: AppLanguage): String = table(lang).serviceStatusStopped()

    fun statusIdle(deviceName: String, lang: AppLanguage): String = table(lang).statusIdle(deviceName)

    fun statusConnecting(clientName: String, lang: AppLanguage): String = table(lang).statusConnecting(clientName)

    fun statusPlayingAudio(clientName: String, lang: AppLanguage): String = table(lang).statusPlayingAudio(clientName)

    fun statusConnectedIdle(clientName: String, lang: AppLanguage): String = table(lang).statusConnectedIdle(clientName)

    fun receiverOffStatus(lang: AppLanguage): String = table(lang).receiverOffStatus()

    fun receiverOffDesc(lang: AppLanguage): String = table(lang).receiverOffDesc()

    fun stopStreaming(lang: AppLanguage): String = table(lang).stopStreaming()

    fun receiverStop(lang: AppLanguage): String = table(lang).receiverStop()

    fun receiverStart(lang: AppLanguage): String = table(lang).receiverStart()

    fun statusStreaming(clientName: String, lang: AppLanguage): String = table(lang).statusStreaming(clientName)

    fun statusDisconnected(lang: AppLanguage): String = table(lang).statusDisconnected()

    fun howToConnectTitle(lang: AppLanguage): String = table(lang).howToConnectTitle()

    fun howToConnectInstructions(deviceName: String, lang: AppLanguage): String = table(lang).howToConnectInstructions(deviceName)

    fun restartService(lang: AppLanguage): String = table(lang).restartService()

    fun settingsSectionAppearance(lang: AppLanguage): String = table(lang).settingsSectionAppearance()

    fun settingsSectionLanguage(lang: AppLanguage): String = table(lang).settingsSectionLanguage()

    fun settingKeepAliveTitle(lang: AppLanguage): String = table(lang).settingKeepAliveTitle()

    fun settingKeepAliveDesc(lang: AppLanguage): String = table(lang).settingKeepAliveDesc()

    fun discoveryRefreshTitle(lang: AppLanguage): String = table(lang).discoveryRefreshTitle()

    fun discoveryRefreshDesc(lang: AppLanguage): String = table(lang).discoveryRefreshDesc()

    fun discoveryRefreshOn(lang: AppLanguage): String = table(lang).discoveryRefreshOn()

    fun discoveryRefreshOff(lang: AppLanguage): String = table(lang).discoveryRefreshOff()

    fun keepAliveEnabled(lang: AppLanguage): String = table(lang).keepAliveEnabled()

    fun keepAliveDisabled(lang: AppLanguage): String = table(lang).keepAliveDisabled()

    fun themeName(theme: AppThemeMode, lang: AppLanguage): String = table(lang).themeName(theme)

    fun languageName(language: AppLanguage, lang: AppLanguage): String = table(lang).languageName(language)

    fun airplayActiveBadge(lang: AppLanguage): String = table(lang).airplayActiveBadge()

    fun aboutVersion(version: String, lang: AppLanguage): String = table(lang).aboutVersion(version)

    fun aboutArchitectureTitle(lang: AppLanguage): String = table(lang).aboutArchitectureTitle()

    fun aboutArchitectureDesc(lang: AppLanguage): String = table(lang).aboutArchitectureDesc()

    fun aboutProtocolsTitle(lang: AppLanguage): String = table(lang).aboutProtocolsTitle()

    fun aboutProtocolsDesc(lang: AppLanguage): String = table(lang).aboutProtocolsDesc()

    fun aboutDeveloperTitle(lang: AppLanguage): String = table(lang).aboutDeveloperTitle()

    fun aboutDeveloperDesc(lang: AppLanguage): String = table(lang).aboutDeveloperDesc()

    fun cardReceiverName(lang: AppLanguage): String = table(lang).cardReceiverName()

    fun cardVersion(lang: AppLanguage): String = table(lang).cardVersion()

    fun cardStatus(lang: AppLanguage): String = table(lang).cardStatus()

    fun cardConnection(lang: AppLanguage): String = table(lang).cardConnection()

    fun aboutLicenseTitle(lang: AppLanguage): String = table(lang).aboutLicenseTitle()

    fun aboutLicenseDesc(lang: AppLanguage): String = table(lang).aboutLicenseDesc()

    fun viewLicense(lang: AppLanguage): String = table(lang).viewLicense()

    fun aboutDisclaimerTitle(lang: AppLanguage): String = table(lang).aboutDisclaimerTitle()

    fun aboutDisclaimerDesc(lang: AppLanguage): String = table(lang).aboutDisclaimerDesc()

    fun showMirroring(lang: AppLanguage): String = table(lang).showMirroring()

    fun serviceStatusStarting(lang: AppLanguage): String = table(lang).serviceStatusStarting()

    fun overlayPermissionTitle(lang: AppLanguage): String = table(lang).overlayPermissionTitle()

    fun overlayPermissionDesc(lang: AppLanguage): String = table(lang).overlayPermissionDesc()

    fun overlayPermissionLater(lang: AppLanguage): String = table(lang).overlayPermissionLater()

    fun toastOpenApp(message: String, lang: AppLanguage): String = table(lang).toastOpenApp(message)

    fun toastPin(pin: String, lang: AppLanguage): String = table(lang).toastPin(pin)

    fun overlayPermissionButton(lang: AppLanguage): String = table(lang).overlayPermissionButton()

    fun overlayPermissionUnavailable(lang: AppLanguage): String = table(lang).overlayPermissionUnavailable()

    fun notificationServiceChannel(lang: AppLanguage): String = table(lang).notificationServiceChannel()

    fun notificationServiceChannelDesc(lang: AppLanguage): String = table(lang).notificationServiceChannelDesc()

    fun notificationServiceTitle(lang: AppLanguage): String = table(lang).notificationServiceTitle()

    fun notificationServiceText(deviceName: String, lang: AppLanguage): String = table(lang).notificationServiceText(deviceName)

    fun notificationStreamChannel(lang: AppLanguage): String = table(lang).notificationStreamChannel()

    fun notificationStreamTitle(clientName: String, lang: AppLanguage): String = table(lang).notificationStreamTitle(clientName)

    fun notificationStreamText(lang: AppLanguage): String = table(lang).notificationStreamText()

    fun avSyncTitle(lang: AppLanguage): String = table(lang).avSyncTitle()

    fun avSyncDesc(lang: AppLanguage): String = table(lang).avSyncDesc()

    fun avSyncOff(lang: AppLanguage): String = table(lang).avSyncOff()

    fun avSyncOn(lang: AppLanguage): String = table(lang).avSyncOn()

    fun mirrorStartingTitle(lang: AppLanguage): String = table(lang).mirrorStartingTitle()

    fun mirrorStartingSubtitle(clientName: String, lang: AppLanguage): String = table(lang).mirrorStartingSubtitle(clientName)

    fun mirrorEndedTitle(lang: AppLanguage): String = table(lang).mirrorEndedTitle()

    fun pinPairedTitle(lang: AppLanguage): String = table(lang).pinPairedTitle()

    fun pinPairedSubtitle(lang: AppLanguage): String = table(lang).pinPairedSubtitle()

    fun pinExpiredTitle(lang: AppLanguage): String = table(lang).pinExpiredTitle()

    fun pinWrongCodeTitle(lang: AppLanguage): String = table(lang).pinWrongCodeTitle()

    fun pinRetrySubtitle(lang: AppLanguage): String = table(lang).pinRetrySubtitle()

    fun pinLockedTitle(lang: AppLanguage): String = table(lang).pinLockedTitle()

    fun pinLockedSubtitle(minutes: Int, lang: AppLanguage): String = table(lang).pinLockedSubtitle(minutes)

    fun pinCancelledTitle(lang: AppLanguage): String = table(lang).pinCancelledTitle()

    fun castPreparingTitle(lang: AppLanguage): String = table(lang).castPreparingTitle()

    fun castPreparingSubtitle(lang: AppLanguage): String = table(lang).castPreparingSubtitle()

    fun castDrmTitle(lang: AppLanguage): String = table(lang).castDrmTitle()

    fun castDrmSubtitle(lang: AppLanguage): String = table(lang).castDrmSubtitle()

    fun castFailedTitle(lang: AppLanguage): String = table(lang).castFailedTitle()

    fun castFailedSubtitle(lang: AppLanguage): String = table(lang).castFailedSubtitle()

    fun castEndedTitle(lang: AppLanguage): String = table(lang).castEndedTitle()

    fun castEndedSubtitle(lang: AppLanguage): String = table(lang).castEndedSubtitle()

    fun nowPlayingInApp(title: String, artist: String, lang: AppLanguage): String =
        table(lang).nowPlayingInApp(listOf(title, artist).filter { it.isNotBlank() }.joinToString(" – "))

    fun showNowPlaying(lang: AppLanguage): String = table(lang).showNowPlaying()

    fun nowPlayingFrom(clientName: String, lang: AppLanguage): String = table(lang).nowPlayingFrom(clientName)

    fun nowPlayingUnknownTitle(lang: AppLanguage): String = table(lang).nowPlayingUnknownTitle()

    fun nowPlayingPaused(lang: AppLanguage): String = table(lang).nowPlayingPaused()

    fun pinTitle(lang: AppLanguage): String = table(lang).pinTitle()

    fun pinInstructions(lang: AppLanguage): String = table(lang).pinInstructions()

    fun notificationPinText(pin: String, lang: AppLanguage): String = table(lang).notificationPinText(pin)

    fun notificationVideoCastTitle(lang: AppLanguage): String = table(lang).notificationVideoCastTitle()

    fun notificationVideoCastText(lang: AppLanguage): String = table(lang).notificationVideoCastText()

    fun pinSettingTitle(lang: AppLanguage): String = table(lang).pinSettingTitle()

    fun pinSettingDesc(lang: AppLanguage): String = table(lang).pinSettingDesc()

    fun pinOff(lang: AppLanguage): String = table(lang).pinOff()

    fun pinOn(lang: AppLanguage): String = table(lang).pinOn()

    fun pinPairedDevices(count: Int, lang: AppLanguage): String = table(lang).pinPairedDevices(count)

    fun pairedDevicesDesc(lang: AppLanguage): String = table(lang).pairedDevicesDesc()

    fun pinFailedAttempts(count: Int, lang: AppLanguage): String = table(lang).pinFailedAttempts(count)

    fun pairedDeviceUnknown(lang: AppLanguage): String = table(lang).pairedDeviceUnknown()

    fun pairedDeviceSince(date: String, lang: AppLanguage): String = table(lang).pairedDeviceSince(date)

    fun pairedDeviceRemove(lang: AppLanguage): String = table(lang).pairedDeviceRemove()

    fun pairedDevicesForgetAll(lang: AppLanguage): String = table(lang).pairedDevicesForgetAll()

    fun close(lang: AppLanguage): String = table(lang).close()

    fun checkUpdates(lang: AppLanguage): String = table(lang).checkUpdates()

    fun checkingUpdates(lang: AppLanguage): String = table(lang).checkingUpdates()

    fun updateUpToDateTitle(lang: AppLanguage): String = table(lang).updateUpToDateTitle()

    fun updateUpToDate(current: String, lang: AppLanguage): String = table(lang).updateUpToDate(current)

    fun updateAvailableTitle(lang: AppLanguage): String = table(lang).updateAvailableTitle()

    fun updateAvailableInstall(latest: String, current: String, lang: AppLanguage): String = table(lang).updateAvailableInstall(latest, current)

    fun updateAvailableManual(latest: String, current: String, page: String, lang: AppLanguage): String = table(lang).updateAvailableManual(latest, current, page)

    fun updateFailedTitle(lang: AppLanguage): String = table(lang).updateFailedTitle()

    fun updateUnavailable(lang: AppLanguage): String = table(lang).updateUnavailable()

    fun updateOffline(lang: AppLanguage): String = table(lang).updateOffline()

    fun updateNow(lang: AppLanguage): String = table(lang).updateNow()

    fun updateLater(lang: AppLanguage): String = table(lang).updateLater()

    fun updateDownloading(percent: Int, lang: AppLanguage): String = table(lang).updateDownloading(percent)

    fun updateConfirm(lang: AppLanguage): String = table(lang).updateConfirm()

    fun updatePermission(lang: AppLanguage): String = table(lang).updatePermission()

    fun updateDownloadFailed(lang: AppLanguage): String = table(lang).updateDownloadFailed()

    fun updateSignatureConflict(lang: AppLanguage): String = table(lang).updateSignatureConflict()

    fun updateInstallFailed(reason: String, lang: AppLanguage): String = table(lang).updateInstallFailed(reason)

    fun autoUpdateTitle(lang: AppLanguage): String = table(lang).autoUpdateTitle()

    fun autoUpdateDesc(lang: AppLanguage): String = table(lang).autoUpdateDesc()

    fun autoUpdateOff(lang: AppLanguage): String = table(lang).autoUpdateOff()

    fun autoUpdateDaily(lang: AppLanguage): String = table(lang).autoUpdateDaily()

    fun autoUpdateWeekly(lang: AppLanguage): String = table(lang).autoUpdateWeekly()

    fun autoUpdateBanner(version: String, lang: AppLanguage): String = table(lang).autoUpdateBanner(version)

    fun aboutStorageTitle(lang: AppLanguage): String = table(lang).aboutStorageTitle()

    fun aboutStorageValue(free: String, total: String, percentUsed: Int, lang: AppLanguage): String = table(lang).aboutStorageValue(free, total, percentUsed)

    fun resetSettingsTitle(lang: AppLanguage): String = table(lang).resetSettingsTitle()

    fun resetSettingsDesc(lang: AppLanguage): String = table(lang).resetSettingsDesc()

    fun resetSettingsConfirmTitle(lang: AppLanguage): String = table(lang).resetSettingsConfirmTitle()

    fun resetSettingsConfirmMessage(lang: AppLanguage): String = table(lang).resetSettingsConfirmMessage()

    fun forgetAllConfirmTitle(lang: AppLanguage): String = table(lang).forgetAllConfirmTitle()

    fun forgetAllConfirmMessage(lang: AppLanguage): String = table(lang).forgetAllConfirmMessage()

    fun confirm(lang: AppLanguage): String = table(lang).confirm()

    fun cancel(lang: AppLanguage): String = table(lang).cancel()
}
