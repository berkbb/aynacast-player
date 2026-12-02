package com.babadogan.aynacast.tv.ui.localization

import com.babadogan.aynacast.tv.model.AppLanguage
import com.babadogan.aynacast.tv.model.AppThemeMode

/** The English texts. */
internal object StringsEn : AppStrings {

    override fun appName(): String =
        "AynaCast TV - AirPlay Receiver"

    override fun appSubtitle(): String =
        "Stream screen and audio directly from your Apple devices (iPhone, iPad, Mac) to this TV via AirPlay."

    override fun tabSettings(): String =
        "⚙️ Settings"

    override fun tabAbout(): String =
        "ℹ️ About & Info"

    override fun deviceInfoTitle(): String =
        "Device & Network Information"

    override fun deviceInfoPort(): String =
        "Protocol & Port: RTSP 7000 • Video TCP 7100 • Audio UDP 7011"

    override fun deviceInfoResolution(): String =
        "Resolution: 1080p 60 FPS • MediaCodec Hardware AVC"

    override fun deviceInfoMac(mac: String): String =
        "Device ID (MAC): $mac"

    override fun serviceStatusActive(): String =
        "Service Status: Active"

    override fun serviceStatusStopped(): String =
        "Service Status: Stopped"

    override fun statusIdle(deviceName: String): String =
        "Waiting for connection. TV is broadcasting as '$deviceName' on the local network."

    override fun statusConnecting(clientName: String): String =
        "Device connected: $clientName. Preparing stream..."

    override fun statusPlayingAudio(clientName: String): String =
        "Playing audio from $clientName"

    override fun statusConnectedIdle(clientName: String): String =
        "Connected, nothing playing: $clientName"

    override fun receiverOffStatus(): String =
        "AirPlay Off"

    override fun receiverOffDesc(): String =
        "The TV is hidden from Apple devices and accepts no connections."

    override fun stopStreaming(): String =
        "Stop Streaming"

    override fun receiverStop(): String =
        "Stop AirPlay"

    override fun receiverStart(): String =
        "Start AirPlay"

    override fun statusStreaming(clientName: String): String =
        "Screen mirroring active: $clientName"

    override fun statusDisconnected(): String =
        "Session ended. Background service continues listening for incoming connections."

    override fun howToConnectTitle(): String =
        "How to Connect?"

    override fun howToConnectInstructions(deviceName: String): String =
        "1. Ensure your iPhone or Mac is connected to the same Wi-Fi network as this TV.\n" +
        "2. Open the Control Center on your Apple device.\n" +
        "3. Tap the 'Screen Mirroring' icon.\n" +
        "4. Select '$deviceName' from the list."

    override fun restartService(): String =
        "Restart Service"

    override fun settingsSectionAppearance(): String =
        "Appearance & Theme"

    override fun settingsSectionLanguage(): String =
        "App Language"

    override fun settingKeepAliveTitle(): String =
        "24/7 Background Service"

    override fun settingKeepAliveDesc(): String =
        "When enabled, the service starts on TV boot and listens in the background. When disabled, it runs only while the app is active."

    override fun discoveryRefreshTitle(): String =
        "Refresh Visibility"

    override fun discoveryRefreshDesc(): String =
        "Some TVs' Wi-Fi drops the \"who is there?\" queries of iPhones and Macs, so the TV only shows up right after it starts and vanishes once a phone reconnects to Wi-Fi. When on, the TV announces itself every minute while nothing is streaming; an open device list may briefly drop and re-add it."

    override fun discoveryRefreshOn(): String =
        "Every Minute (Recommended)"

    override fun discoveryRefreshOff(): String =
        "Off"

    override fun keepAliveEnabled(): String =
        "24/7 Always Active (Recommended)"

    override fun keepAliveDisabled(): String =
        "Only While App is Open"

    override fun themeName(theme: AppThemeMode): String =
        when (theme) {
            AppThemeMode.SYSTEM -> "System"
            AppThemeMode.DARK -> "Dark"
            AppThemeMode.LIGHT -> "Light"
        }

    override fun languageName(language: AppLanguage): String =
        when (language) {
            AppLanguage.TR -> "Turkish"
            AppLanguage.EN -> "English"
            AppLanguage.RO -> "Romanian"
        }

    override fun airplayActiveBadge(): String =
        "AirPlay Active"

    override fun aboutVersion(version: String): String =
        "Version: v$version"

    override fun aboutArchitectureTitle(): String =
        "Architecture Design"

    override fun aboutArchitectureDesc(): String =
        "Foreground Daemon Service + On-Demand Jetpack Compose for TV Interface."

    override fun aboutProtocolsTitle(): String =
        "Supported Protocols & Engines"

    override fun aboutProtocolsDesc(): String =
        "Apple AirPlay Mirroring (RTSP 7000), mDNS/DNS-SD (_airplay._tcp, _raop._tcp), MediaCodec AVC H.264 Hardware Decoder, AAC-ELD / ALAC Audio, AudioTrack."

    override fun aboutDeveloperTitle(): String =
        "Publisher"

    override fun aboutDeveloperDesc(): String =
        "BABADOGAN TECH AND EDU"

    override fun cardReceiverName(): String =
        "AIRPLAY NAME"

    override fun cardVersion(): String =
        "VERSION"

    override fun cardStatus(): String =
        "STATUS"

    override fun cardConnection(): String =
        "CONNECTION"

    override fun aboutLicenseTitle(): String =
        "License"

    override fun aboutLicenseDesc(): String =
        "Licensed under the GNU General Public License v3.0 (GPL-3.0)."

    override fun viewLicense(): String =
        "View License"

    override fun aboutDisclaimerTitle(): String =
        "Legal Disclaimer & Trademark Notice"

    override fun aboutDisclaimerDesc(): String =
        "AirPlay, Apple TV, iPhone, iPad, and Mac are registered trademarks of Apple Inc., registered in the U.S. and other countries. This independent open-source project is not affiliated with, sponsored, or endorsed by Apple Inc. It is developed solely for local network device interoperability and research, and does not decrypt or circumvent DRM-protected streams."

    override fun showMirroring(): String =
        "Show Mirroring"

    override fun serviceStatusStarting(): String =
        "The service is starting or the AirPlay port (7000) is unavailable. Restart the service if needed."

    override fun overlayPermissionTitle(): String =
        "Auto-Open Permission"

    override fun overlayPermissionDesc(): String =
        "Android 10 and later require the \"Display over other apps\" permission so the mirroring screen can open by itself while another app is in use. Without it, a short message appears on screen and you have to open AynaCast TV to see the mirroring."

    override fun overlayPermissionLater(): String =
        "Later"

    override fun toastOpenApp(message: String): String =
        "$message The screen could not come to the front because \"Display over other apps\" is not allowed; open AynaCast TV to see it."

    override fun toastPin(pin: String): String =
        "AirPlay code: $pin — enter it on your iPhone, iPad or Mac. (The code screen could not come to the front: permission not granted.)"

    override fun overlayPermissionButton(): String =
        "Grant Permission"

    override fun overlayPermissionUnavailable(): String =
        "This TV does not offer the permission screen. Grant it from a computer with: adb shell appops set com.babadogan.aynacast.tv SYSTEM_ALERT_WINDOW allow"

    override fun notificationServiceChannel(): String =
        "AirPlay Receiver Service"

    override fun notificationServiceChannelDesc(): String =
        "Listens for incoming AirPlay connections in the background."

    override fun notificationServiceTitle(): String =
        "AirPlay Receiver Active"

    override fun notificationServiceText(deviceName: String): String =
        "Broadcasting as '$deviceName' (mirror from your Apple devices)"

    override fun notificationStreamChannel(): String =
        "Screen Mirroring"

    override fun notificationStreamTitle(clientName: String): String =
        "$clientName is mirroring"

    override fun notificationStreamText(): String =
        "Select to open the mirroring screen."

    override fun avSyncTitle(): String =
        "Audio/Video Sync (Timestamps)"

    override fun avSyncDesc(): String =
        "When on, audio and video are aligned to the sender's timestamps (UxPlay -vsync); latency increases and late frames are skipped. When off, everything plays as soon as it arrives: the lowest-latency mode recommended for Mac mirroring and hardware-decoding TVs."

    override fun avSyncOff(): String =
        "Off – Lowest Latency (Recommended)"

    override fun avSyncOn(): String =
        "On – Timestamp Sync"

    override fun mirrorStartingTitle(): String =
        "Starting screen mirroring"

    override fun mirrorStartingSubtitle(clientName: String): String =
        "$clientName is coming up on this TV"

    override fun mirrorEndedTitle(): String =
        "Screen mirroring ended"

    override fun pinPairedTitle(): String =
        "Paired"

    override fun pinPairedSubtitle(): String =
        "This device will connect without a code from now on"

    override fun pinExpiredTitle(): String =
        "The code expired"

    override fun pinWrongCodeTitle(): String =
        "The code did not match"

    override fun pinRetrySubtitle(): String =
        "Connect again from your Apple device for a new code"

    override fun pinLockedTitle(): String =
        "Too many wrong codes"

    override fun pinLockedSubtitle(minutes: Int): String = when {
        minutes >= 120 -> "Try again in ${(minutes + 59) / 60} hours"
        minutes == 1 -> "Try again in 1 minute"
        else -> "Try again in $minutes minutes"
    }

    override fun pinCancelledTitle(): String =
        "Pairing cancelled"

    override fun castPreparingTitle(): String =
        "Preparing video"

    override fun castPreparingSubtitle(): String =
        "It will play on this TV via AirPlay"

    override fun castDrmTitle(): String =
        "This video is protected"

    override fun castDrmSubtitle(): String =
        "Copy-protected (DRM) videos from apps like Netflix or Apple TV+ cannot play on this TV"

    override fun castFailedTitle(): String =
        "The video could not be played"

    override fun castFailedSubtitle(): String =
        "Check the connection and try again from your Apple device"

    override fun castEndedTitle(): String =
        "Playback ended"

    override fun castEndedSubtitle(): String =
        "Closing the AirPlay connection"

    override fun nowPlayingInApp(track: String): String =
        "♪ Playing: $track"

    override fun showNowPlaying(): String =
        "Show Now Playing"

    override fun nowPlayingFrom(clientName: String): String =
        "Playing from $clientName via AirPlay"

    override fun nowPlayingUnknownTitle(): String =
        "Unknown Track"

    override fun nowPlayingPaused(): String =
        "Paused"

    override fun pinTitle(): String =
        "AirPlay Code"

    override fun pinInstructions(): String =
        "Enter this code on your iPhone, iPad or Mac. It is only asked the first time this device connects."

    override fun notificationPinText(pin: String): String =
        "Enter this code on your iPhone, iPad or Mac: $pin"

    override fun notificationVideoCastTitle(): String =
        "AirPlay video ready"

    override fun notificationVideoCastText(): String =
        "Select to play."

    override fun pinSettingTitle(): String =
        "Connection Code (PIN)"

    override fun pinSettingDesc(): String =
        "When on, a new Apple device connecting for the first time must enter the 4-digit code shown on the TV; paired devices are remembered."

    override fun pinOff(): String =
        "Off – No Code"

    override fun pinOn(): String =
        "On – Code on First Connection"

    override fun pinPairedDevices(count: Int): String =
        "Paired Devices ($count)"

    override fun pairedDevicesDesc(): String =
        "A removed device has to enter a code again the next time it connects."

    override fun pinFailedAttempts(count: Int): String =
        "Wrong codes entered since the last pairing: $count"

    override fun pairedDeviceUnknown(): String =
        "Unknown device"

    override fun pairedDeviceSince(date: String): String =
        "Paired: $date"

    override fun pairedDeviceRemove(): String =
        "Remove"

    override fun pairedDevicesForgetAll(): String =
        "Forget All"

    override fun close(): String =
        "Close"

    override fun checkUpdates(): String =
        "Check for Updates"

    override fun checkingUpdates(): String =
        "Checking for updates…"

    override fun updateUpToDateTitle(): String =
        "Up to date"

    override fun updateUpToDate(current: String): String =
        "No new version: you are using the latest AynaCast (v$current)."

    override fun updateAvailableTitle(): String =
        "New version available"

    override fun updateAvailableInstall(latest: String, current: String): String =
        "AynaCast v$latest is out (installed: v$current). It can download and install itself now."

    override fun updateAvailableManual(latest: String, current: String, page: String): String =
        "AynaCast v$latest is out (installed: v$current). Download the APK for this TV from $page."

    override fun updateFailedTitle(): String =
        "Could not check for updates"

    override fun updateUnavailable(): String =
        "No published release was found on GitHub, or the repository is not public."

    override fun updateOffline(): String =
        "GitHub could not be reached. Check the TV's internet connection and try again."

    override fun updateNow(): String =
        "Update Now"

    override fun updateLater(): String =
        "Later"

    override fun updateDownloading(percent: Int): String =
        "Downloading: $percent%"

    override fun updateConfirm(): String =
        "Press INSTALL in the installation prompt on the TV. AynaCast reopens after the update."

    override fun updatePermission(): String =
        "In the setting that opens, allow \"Install unknown apps\" for AynaCast, then press Update Now again."

    override fun updateDownloadFailed(): String =
        "The new version could not be downloaded or verified. Check the internet connection and try again."

    override fun updateSignatureConflict(): String =
        "The installed AynaCast is signed with a different key, so the new version cannot install over it. Uninstall AynaCast, then install the new version (settings and paired devices are removed)."

    override fun updateInstallFailed(reason: String): String =
        "The system installer did not install the update. $reason"

    override fun autoUpdateTitle(): String =
        "Automatic Update Check"

    override fun autoUpdateDesc(): String =
        "Quietly checks GitHub for a newer release when the app opens."

    override fun autoUpdateOff(): String =
        "Off"

    override fun autoUpdateDaily(): String =
        "Daily"

    override fun autoUpdateWeekly(): String =
        "Weekly"

    override fun autoUpdateBanner(version: String): String =
        "New AynaCast release available: v$version"

    override fun aboutStorageTitle(): String =
        "TV Storage"

    override fun aboutStorageValue(free: String, total: String, percentUsed: Int): String =
        "$free free / $total ($percentUsed% used)"

    override fun resetSettingsTitle(): String =
        "Reset Settings"

    override fun resetSettingsDesc(): String =
        "Restores language, theme, PIN requirement and service options to defaults; paired devices are kept."

    override fun resetSettingsConfirmTitle(): String =
        "Reset all settings?"

    override fun resetSettingsConfirmMessage(): String =
        "All app preferences will return to their default values. Your paired devices will be kept."

    override fun forgetAllConfirmTitle(): String =
        "Forget all paired devices?"

    override fun forgetAllConfirmMessage(): String =
        "Every device will need to enter the on-screen code again the next time it connects."

    override fun confirm(): String =
        "Confirm"

    override fun cancel(): String =
        "Cancel"
}
