package com.babadogan.aynacast.tv.ui.localization

import com.babadogan.aynacast.tv.model.AppLanguage
import com.babadogan.aynacast.tv.model.AppThemeMode

/**
 * Every text of the app, once per language: [StringsTr], [StringsEn] and [StringsRo] each
 * implement this, so a text missing in one language does not compile. Screens ask
 * [AirPlayStrings], which picks the table of the language in use.
 */
internal interface AppStrings {
    fun appName(): String
    fun appSubtitle(): String
    fun tabSettings(): String
    fun tabAbout(): String
    fun deviceInfoTitle(): String
    fun deviceInfoPort(): String
    fun deviceInfoResolution(): String
    fun deviceInfoMac(mac: String): String
    fun serviceStatusActive(): String
    fun serviceStatusStopped(): String
    fun statusIdle(deviceName: String): String
    fun statusConnecting(clientName: String): String
    fun statusPlayingAudio(clientName: String): String
    fun statusConnectedIdle(clientName: String): String
    fun receiverOffStatus(): String
    fun receiverOffDesc(): String
    fun stopStreaming(): String
    fun receiverStop(): String
    fun receiverStart(): String
    fun statusStreaming(clientName: String): String
    fun statusDisconnected(): String
    fun howToConnectTitle(): String
    fun howToConnectInstructions(deviceName: String): String
    fun restartService(): String
    fun settingsSectionAppearance(): String
    fun settingsSectionLanguage(): String
    fun settingKeepAliveTitle(): String
    fun settingKeepAliveDesc(): String
    fun discoveryRefreshTitle(): String
    fun discoveryRefreshDesc(): String
    fun discoveryRefreshOn(): String
    fun discoveryRefreshOff(): String
    fun keepAliveEnabled(): String
    fun keepAliveDisabled(): String
    fun themeName(theme: AppThemeMode): String
    // Short: three of them share one row in the language card.
    fun languageName(language: AppLanguage): String
    fun airplayActiveBadge(): String
    fun aboutVersion(version: String): String
    fun aboutArchitectureTitle(): String
    fun aboutArchitectureDesc(): String
    fun aboutProtocolsTitle(): String
    fun aboutProtocolsDesc(): String
    fun aboutDeveloperTitle(): String
    fun aboutDeveloperDesc(): String
    fun cardReceiverName(): String
    fun cardVersion(): String
    fun cardStatus(): String
    fun cardConnection(): String
    fun aboutLicenseTitle(): String
    fun aboutLicenseDesc(): String
    fun viewLicense(): String
    fun aboutDisclaimerTitle(): String
    fun aboutDisclaimerDesc(): String
    fun showMirroring(): String
    fun serviceStatusStarting(): String
    fun overlayPermissionTitle(): String
    fun overlayPermissionDesc(): String
    fun overlayPermissionLater(): String
    /** Toast over another app when a screen could not open by itself (no overlay permission). */
    fun toastOpenApp(message: String): String
    fun toastPin(pin: String): String
    fun overlayPermissionButton(): String
    fun overlayPermissionUnavailable(): String
    fun notificationServiceChannel(): String
    fun notificationServiceChannelDesc(): String
    fun notificationServiceTitle(): String
    fun notificationServiceText(deviceName: String): String
    fun notificationStreamChannel(): String
    fun notificationStreamTitle(clientName: String): String
    fun notificationStreamText(): String
    fun avSyncTitle(): String
    fun avSyncDesc(): String
    fun avSyncOff(): String
    fun avSyncOn(): String
    fun mirrorStartingTitle(): String
    fun mirrorStartingSubtitle(clientName: String): String
    fun mirrorEndedTitle(): String
    fun pinPairedTitle(): String
    fun pinPairedSubtitle(): String
    fun pinExpiredTitle(): String
    fun pinWrongCodeTitle(): String
    fun pinRetrySubtitle(): String
    fun pinLockedTitle(): String
    fun pinLockedSubtitle(minutes: Int): String
    fun pinCancelledTitle(): String
    fun castPreparingTitle(): String
    fun castPreparingSubtitle(): String
    fun castDrmTitle(): String
    fun castDrmSubtitle(): String
    fun castFailedTitle(): String
    fun castFailedSubtitle(): String
    fun castEndedTitle(): String
    fun castEndedSubtitle(): String
    fun nowPlayingInApp(track: String): String
    fun showNowPlaying(): String
    fun nowPlayingFrom(clientName: String): String
    fun nowPlayingUnknownTitle(): String
    fun nowPlayingPaused(): String
    fun pinTitle(): String
    fun pinInstructions(): String
    fun notificationPinText(pin: String): String
    fun notificationVideoCastTitle(): String
    fun notificationVideoCastText(): String
    fun pinSettingTitle(): String
    fun pinSettingDesc(): String
    fun pinOff(): String
    fun pinOn(): String
    fun pinPairedDevices(count: Int): String
    fun pairedDevicesDesc(): String
    fun pinFailedAttempts(count: Int): String
    fun pairedDeviceUnknown(): String
    fun pairedDeviceSince(date: String): String
    fun pairedDeviceRemove(): String
    fun pairedDevicesForgetAll(): String
    fun close(): String
    fun checkUpdates(): String
    fun checkingUpdates(): String
    fun updateUpToDateTitle(): String
    fun updateUpToDate(current: String): String
    fun updateAvailableTitle(): String
    fun updateAvailableInstall(latest: String, current: String): String
    fun updateAvailableManual(latest: String, current: String, page: String): String
    fun updateFailedTitle(): String
    fun updateUnavailable(): String
    fun updateOffline(): String
    fun updateNow(): String
    fun updateLater(): String
    fun updateDownloading(percent: Int): String
    fun updateConfirm(): String
    fun updatePermission(): String
    fun updateDownloadFailed(): String
    fun updateSignatureConflict(): String
    fun updateInstallFailed(reason: String): String
    fun autoUpdateTitle(): String
    fun autoUpdateDesc(): String
    fun autoUpdateOff(): String
    fun autoUpdateDaily(): String
    fun autoUpdateWeekly(): String
    fun autoUpdateBanner(version: String): String
    fun aboutStorageTitle(): String
    fun aboutStorageValue(free: String, total: String, percentUsed: Int): String
    fun resetSettingsTitle(): String
    fun resetSettingsDesc(): String
    fun resetSettingsConfirmTitle(): String
    fun resetSettingsConfirmMessage(): String
    fun forgetAllConfirmTitle(): String
    fun forgetAllConfirmMessage(): String
    fun confirm(): String
    fun cancel(): String
}
