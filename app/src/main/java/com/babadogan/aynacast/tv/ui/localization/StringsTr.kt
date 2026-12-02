package com.babadogan.aynacast.tv.ui.localization

import com.babadogan.aynacast.tv.model.AppLanguage
import com.babadogan.aynacast.tv.model.AppThemeMode

/** The Turkish texts. */
internal object StringsTr : AppStrings {

    override fun appName(): String =
        "AynaCast TV - AirPlay Yansıtıcı"

    override fun appSubtitle(): String =
        "Apple cihazlarınızdan (iPhone, iPad, Mac) bu ekrana anında görüntü ve ses yansıtın (AirPlay Mirroring)."

    override fun tabSettings(): String =
        "⚙️ Ayarlar"

    override fun tabAbout(): String =
        "ℹ️ Hakkında & Bilgi"

    override fun deviceInfoTitle(): String =
        "Cihaz ve Ağ Bilgileri"

    override fun deviceInfoPort(): String =
        "Protokol & Port: RTSP 7000 • Video TCP 7100 • Ses UDP 7011"

    override fun deviceInfoResolution(): String =
        "Çözünürlük: 1080p 60 FPS • MediaCodec Donanım AVC"

    override fun deviceInfoMac(mac: String): String =
        "Cihaz Kimliği (MAC): $mac"

    override fun serviceStatusActive(): String =
        "Servis Durumu: Aktif"

    override fun serviceStatusStopped(): String =
        "Servis Durumu: Durduruldu"

    override fun statusIdle(deviceName: String): String =
        "Bağlantı bekleniyor. TV ağ üzerinde '$deviceName' olarak yayın yapıyor."

    override fun statusConnecting(clientName: String): String =
        "Cihaz bağlandı: $clientName. Akış hazırlanıyor..."

    override fun statusPlayingAudio(clientName: String): String =
        "Müzik çalıyor: $clientName"

    override fun statusConnectedIdle(clientName: String): String =
        "Bağlı, yayın yok: $clientName"

    override fun receiverOffStatus(): String =
        "AirPlay Kapalı"

    override fun receiverOffDesc(): String =
        "TV Apple cihazlarında görünmüyor ve bağlantı kabul etmiyor."

    override fun stopStreaming(): String =
        "Yayını Durdur"

    override fun receiverStop(): String =
        "AirPlay'i Durdur"

    override fun receiverStart(): String =
        "AirPlay'i Başlat"

    override fun statusStreaming(clientName: String): String =
        "Ekran yansıtılıyor: $clientName"

    override fun statusDisconnected(): String =
        "Son oturum tamamlandı. Servis arka planda dinlemeye devam ediyor."

    override fun howToConnectTitle(): String =
        "Nasıl Bağlanılır?"

    override fun howToConnectInstructions(deviceName: String): String =
        "1. iPhone veya Mac'inizin bu TV ile aynı Wi-Fi ağına bağlı olduğundan emin olun.\n" +
        "2. Denetim Merkezi'ni (Control Center) açın.\n" +
        "3. 'Ekran Yansıtma' (Screen Mirroring) simgesine dokunun.\n" +
        "4. Listeden '$deviceName' seçeneğine tıklayın."

    override fun restartService(): String =
        "Servisi Yeniden Başlat"

    override fun settingsSectionAppearance(): String =
        "Görünüm ve Tema"

    override fun settingsSectionLanguage(): String =
        "Uygulama Dili"

    override fun settingKeepAliveTitle(): String =
        "7/24 Arka Planda Çalışma"

    override fun settingKeepAliveDesc(): String =
        "Açıkken TV açıldığında servis otomatik başlar ve uygulama kapalıyken de yayın almaya devam eder. Kapalıyken yalnızca uygulama açıkken çalışır."

    override fun discoveryRefreshTitle(): String =
        "Görünürlüğü Tazele"

    override fun discoveryRefreshDesc(): String =
        "Bazı TV'lerin Wi-Fi'ı, iPhone ve Mac'in \"kim var?\" sorgularını almaz; TV yalnızca açılışta görünür, telefon Wi-Fi'a yeniden bağlanınca listeden kaybolur. Açıkken TV, yayın yokken her dakika kendini yeniden duyurur. Liste açıkken TV bir anlığına kaybolup geri gelebilir."

    override fun discoveryRefreshOn(): String =
        "Her Dakika (Önerilen)"

    override fun discoveryRefreshOff(): String =
        "Kapalı"

    override fun keepAliveEnabled(): String =
        "7/24 Arka Plan Açık (Önerilen)"

    override fun keepAliveDisabled(): String =
        "Yalnızca Uygulama Açıkken"

    override fun themeName(theme: AppThemeMode): String =
        when (theme) {
            AppThemeMode.SYSTEM -> "Sistem"
            AppThemeMode.DARK -> "Koyu"
            AppThemeMode.LIGHT -> "Açık"
        }

    override fun languageName(language: AppLanguage): String =
        when (language) {
            AppLanguage.TR -> "Türkçe"
            AppLanguage.EN -> "İngilizce"
            AppLanguage.RO -> "Rumence"
        }

    override fun airplayActiveBadge(): String =
        "AirPlay Aktif"

    override fun aboutVersion(version: String): String =
        "Sürüm: v$version"

    override fun aboutArchitectureTitle(): String =
        "Mimari Tasarım"

    override fun aboutArchitectureDesc(): String =
        "Arka Plan Daemon Servisi (Foreground Daemon) + İhtiyaç Anında Açılan Compose TV Arayüzü (On-Demand UI)."

    override fun aboutProtocolsTitle(): String =
        "Desteklenen Protokoller ve Motorlar"

    override fun aboutProtocolsDesc(): String =
        "Apple AirPlay Mirroring (RTSP 7000), mDNS/DNS-SD (_airplay._tcp, _raop._tcp), MediaCodec AVC H.264 Donanım Çözücü, AAC-ELD / ALAC Ses, AudioTrack."

    override fun aboutDeveloperTitle(): String =
        "Yayıncı"

    override fun aboutDeveloperDesc(): String =
        "BABADOGAN TECH AND EDU"

    override fun cardReceiverName(): String =
        "AIRPLAY ADI"

    override fun cardVersion(): String =
        "SÜRÜM"

    override fun cardStatus(): String =
        "DURUM"

    override fun cardConnection(): String =
        "BAĞLANTI"

    override fun aboutLicenseTitle(): String =
        "Lisans"

    override fun aboutLicenseDesc(): String =
        "GNU Genel Kamu Lisansı v3.0 (GPL-3.0) ile lisanslanmıştır."

    override fun viewLicense(): String =
        "Lisansı Görüntüle"

    override fun aboutDisclaimerTitle(): String =
        "Yasal Uyarı ve Marka Bildirimi"

    override fun aboutDisclaimerDesc(): String =
        "AirPlay, Apple TV, iPhone, iPad ve Mac; Apple Inc.'in ABD ve diğer ülkelerde tescilli ticari markalarıdır. Bu bağımsız açık kaynak projesi Apple Inc. ile ilişkili değildir, Apple tarafından onaylanmamış veya desteklenmemiştir. Uygulama yalnızca yerel ağda birlikte çalışabilirlik amacıyla geliştirilmiş olup hiçbir telifli DRM/FairPlay içeriği kırmaz veya şifresini çözmez."

    override fun showMirroring(): String =
        "Yansıtmayı Göster"

    override fun serviceStatusStarting(): String =
        "Servis başlatılıyor veya AirPlay portu (7000) kullanılamıyor. Gerekirse servisi yeniden başlatın."

    override fun overlayPermissionTitle(): String =
        "Otomatik Açılma İzni"

    override fun overlayPermissionDesc(): String =
        "Android 10 ve üzeri sürümler, başka bir uygulama açıkken yansıtma ekranının kendiliğinden açılması için \"Diğer uygulamaların üzerinde göster\" iznini ister. İzin verilmezse ekranda kısa bir uyarı çıkar ve yansıtmayı görmek için AynaCast TV'yi açmanız gerekir."

    override fun overlayPermissionLater(): String =
        "Daha Sonra"

    override fun toastOpenApp(message: String): String =
        "$message \"Diğer uygulamaların üzerinde göster\" izni verilmediği için ekran öne getirilemedi; görmek için AynaCast TV'yi açın."

    override fun toastPin(pin: String): String =
        "AirPlay kodu: $pin — iPhone, iPad veya Mac'inizde girin. (İzin verilmediği için kod ekranı öne getirilemedi.)"

    override fun overlayPermissionButton(): String =
        "İzni Ver"

    override fun overlayPermissionUnavailable(): String =
        "Bu TV izin ekranını sunmuyor. Bilgisayardan şu komutla verebilirsiniz: adb shell appops set com.babadogan.aynacast.tv SYSTEM_ALERT_WINDOW allow"

    override fun notificationServiceChannel(): String =
        "AirPlay Alıcı Servisi"

    override fun notificationServiceChannelDesc(): String =
        "Gelen AirPlay bağlantılarını arka planda dinler."

    override fun notificationServiceTitle(): String =
        "AirPlay Alıcısı Aktif"

    override fun notificationServiceText(deviceName: String): String =
        "'$deviceName' ağda yayınlanıyor (Apple cihazlarından yansıtabilirsiniz)"

    override fun notificationStreamChannel(): String =
        "Ekran Yansıtma"

    override fun notificationStreamTitle(clientName: String): String =
        "$clientName ekranını yansıtıyor"

    override fun notificationStreamText(): String =
        "Yansıtma ekranını açmak için seçin."

    override fun avSyncTitle(): String =
        "Ses-Görüntü Senkronu (Zaman Damgası)"

    override fun avSyncDesc(): String =
        "Açıkken ses ve görüntü göndericinin zaman damgalarına göre eşlenir (UxPlay -vsync); gecikme artar ve geç kalan kareler atlanır. Kapalıyken her şey geldiği anda oynatılır: Mac yansıtma ve donanım çözücülü TV'ler için önerilen en düşük gecikmeli mod."

    override fun avSyncOff(): String =
        "Kapalı – En Düşük Gecikme (Önerilen)"

    override fun avSyncOn(): String =
        "Açık – Zaman Damgası Senkronu"

    override fun mirrorStartingTitle(): String =
        "Ekran yansıtma başlıyor"

    override fun mirrorStartingSubtitle(clientName: String): String =
        "$clientName ekranı bu TV'ye geliyor"

    override fun mirrorEndedTitle(): String =
        "Ekran yansıtma sona erdi"

    override fun pinPairedTitle(): String =
        "Eşleşme tamamlandı"

    override fun pinPairedSubtitle(): String =
        "Bu cihaz bundan sonra kod sorulmadan bağlanacak"

    override fun pinExpiredTitle(): String =
        "Kodun süresi doldu"

    override fun pinWrongCodeTitle(): String =
        "Kod eşleşmedi"

    override fun pinRetrySubtitle(): String =
        "Yeni bir kod için Apple cihazınızdan tekrar bağlanın"

    override fun pinLockedTitle(): String =
        "Çok fazla hatalı deneme"

    override fun pinLockedSubtitle(minutes: Int): String =
        if (minutes >= 120) "${(minutes + 59) / 60} saat sonra tekrar deneyin" else "$minutes dakika sonra tekrar deneyin"

    override fun pinCancelledTitle(): String =
        "Eşleşme iptal edildi"

    override fun castPreparingTitle(): String =
        "Video hazırlanıyor"

    override fun castPreparingSubtitle(): String =
        "AirPlay ile bu TV'de oynatılacak"

    override fun castDrmTitle(): String =
        "Bu video korumalı"

    override fun castDrmSubtitle(): String =
        "Netflix, Apple TV+ gibi uygulamaların kopya korumalı (DRM) videoları bu TV'de oynatılamaz"

    override fun castFailedTitle(): String =
        "Video oynatılamadı"

    override fun castFailedSubtitle(): String =
        "Bağlantıyı kontrol edip Apple cihazınızdan tekrar deneyin"

    override fun castEndedTitle(): String =
        "Oynatma sona erdi"

    override fun castEndedSubtitle(): String =
        "AirPlay bağlantısı kapatılıyor"

    override fun nowPlayingInApp(track: String): String =
        "♪ Çalıyor: $track"

    override fun showNowPlaying(): String =
        "Şimdi Çalınanı Göster"

    override fun nowPlayingFrom(clientName: String): String =
        "$clientName cihazından AirPlay ile çalıyor"

    override fun nowPlayingUnknownTitle(): String =
        "Bilinmeyen Şarkı"

    override fun nowPlayingPaused(): String =
        "Duraklatıldı"

    override fun pinTitle(): String =
        "AirPlay Kodu"

    override fun pinInstructions(): String =
        "Bu kodu iPhone, iPad veya Mac'inizde girin. Kod yalnızca bu cihazdan ilk bağlanışta sorulur."

    override fun notificationPinText(pin: String): String =
        "iPhone, iPad veya Mac'inizde şu kodu girin: $pin"

    override fun notificationVideoCastTitle(): String =
        "AirPlay videosu hazır"

    override fun notificationVideoCastText(): String =
        "Oynatmak için seçin."

    override fun pinSettingTitle(): String =
        "Bağlantı Kodu (PIN)"

    override fun pinSettingDesc(): String =
        "Açıkken yeni bir Apple cihazı ilk kez bağlanırken TV'de 4 haneli bir kod gösterilir ve cihazda girilmesi gerekir; eşleşen cihazlar hatırlanır."

    override fun pinOff(): String =
        "Kapalı – Kod Sorma"

    override fun pinOn(): String =
        "Açık – İlk Bağlantıda Kod"

    override fun pinPairedDevices(count: Int): String =
        "Eşleşmiş Cihazlar ($count)"

    override fun pairedDevicesDesc(): String =
        "Kaldırılan cihaz bir sonraki bağlantısında yeniden kod girmelidir."

    override fun pinFailedAttempts(count: Int): String =
        "Son eşleşmeden beri girilen hatalı kod: $count"

    override fun pairedDeviceUnknown(): String =
        "Bilinmeyen cihaz"

    override fun pairedDeviceSince(date: String): String =
        "Eşleşme: $date"

    override fun pairedDeviceRemove(): String =
        "Kaldır"

    override fun pairedDevicesForgetAll(): String =
        "Tümünü Unut"

    override fun close(): String =
        "Kapat"

    override fun checkUpdates(): String =
        "Güncellemeleri Denetle"

    override fun checkingUpdates(): String =
        "Güncellemeler denetleniyor…"

    override fun updateUpToDateTitle(): String =
        "Güncelsiniz"

    override fun updateUpToDate(current: String): String =
        "Yeni sürüm yok: AynaCast'in en güncel sürümünü (v$current) kullanıyorsunuz."

    override fun updateAvailableTitle(): String =
        "Yeni sürüm mevcut"

    override fun updateAvailableInstall(latest: String, current: String): String =
        "AynaCast v$latest yayınlandı (yüklü: v$current). Şimdi kendini indirip kurabilir."

    override fun updateAvailableManual(latest: String, current: String, page: String): String =
        "AynaCast v$latest yayınlandı (yüklü: v$current). Bu TV'ye uygun APK'yı $page adresinden indirin."

    override fun updateFailedTitle(): String =
        "Güncelleme denetlenemedi"

    override fun updateUnavailable(): String =
        "GitHub'da yayınlanmış bir sürüm bulunamadı ya da depo herkese açık değil."

    override fun updateOffline(): String =
        "GitHub'a ulaşılamadı. TV'nin internet bağlantısını denetleyip tekrar deneyin."

    override fun updateNow(): String =
        "Şimdi Güncelle"

    override fun updateLater(): String =
        "Sonra"

    override fun updateDownloading(percent: Int): String =
        "İndiriliyor: %$percent"

    override fun updateConfirm(): String =
        "TV'de çıkan kurulum onayında YÜKLE'ye basın. Güncellemeden sonra AynaCast yeniden açılır."

    override fun updatePermission(): String =
        "Açılan ayarda AynaCast için \"Bilinmeyen uygulamaları yükle\" iznini açın, sonra Şimdi Güncelle'ye tekrar basın."

    override fun updateDownloadFailed(): String =
        "Yeni sürüm indirilemedi ya da doğrulanamadı. İnternet bağlantısını denetleyip tekrar deneyin."

    override fun updateSignatureConflict(): String =
        "Yüklü AynaCast farklı bir anahtarla imzalanmış; yeni sürüm üzerine kurulamaz. AynaCast'i kaldırıp yeni sürümü yeniden kurun (ayarlar ve eşleşmiş cihazlar silinir)."

    override fun updateInstallFailed(reason: String): String =
        "Sistem yükleyicisi güncellemeyi kurmadı. $reason"

    override fun autoUpdateTitle(): String =
        "Otomatik Güncelleme Denetimi"

    override fun autoUpdateDesc(): String =
        "Uygulama açıldığında GitHub'da yeni sürüm olup olmadığını sessizce denetler."

    override fun autoUpdateOff(): String =
        "Kapalı"

    override fun autoUpdateDaily(): String =
        "Günlük"

    override fun autoUpdateWeekly(): String =
        "Haftalık"

    override fun autoUpdateBanner(version: String): String =
        "Yeni AynaCast sürümü yayınlandı: v$version"

    override fun aboutStorageTitle(): String =
        "TV Depolama Alanı"

    override fun aboutStorageValue(free: String, total: String, percentUsed: Int): String =
        "$free boş / $total (%$percentUsed dolu)"

    override fun resetSettingsTitle(): String =
        "Ayarları Sıfırla"

    override fun resetSettingsDesc(): String =
        "Dil, tema, PIN zorunluluğu ve servis tercihlerini varsayılana döndürür; eşleşmiş cihazlar silinmez."

    override fun resetSettingsConfirmTitle(): String =
        "Tüm ayarlar sıfırlansın mı?"

    override fun resetSettingsConfirmMessage(): String =
        "Tüm uygulama tercihleri varsayılan değerlerine dönecek. Eşleşmiş cihazlarınız korunacaktır."

    override fun forgetAllConfirmTitle(): String =
        "Tüm eşleşmiş cihazlar unutulsun mu?"

    override fun forgetAllConfirmMessage(): String =
        "Tüm cihazların bir sonraki bağlantıda ekrandaki kodu yeniden girmesi gerekecektir."

    override fun confirm(): String =
        "Onayla"

    override fun cancel(): String =
        "Vazgeç"
}
