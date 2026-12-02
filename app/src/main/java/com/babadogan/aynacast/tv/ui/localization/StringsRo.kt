package com.babadogan.aynacast.tv.ui.localization

import com.babadogan.aynacast.tv.model.AppLanguage
import com.babadogan.aynacast.tv.model.AppThemeMode

/** The Romanian texts. */
internal object StringsRo : AppStrings {

    override fun appName(): String =
        "AynaCast TV - Receptor AirPlay"

    override fun appSubtitle(): String =
        "Transmiteți imaginea și sunetul de pe dispozitivele Apple (iPhone, iPad, Mac) direct pe acest televizor prin AirPlay."

    override fun tabSettings(): String =
        "⚙️ Setări"

    override fun tabAbout(): String =
        "ℹ️ Despre & Informații"

    override fun deviceInfoTitle(): String =
        "Informații despre dispozitiv și rețea"

    override fun deviceInfoPort(): String =
        "Protocol și port: RTSP 7000 • Video TCP 7100 • Audio UDP 7011"

    override fun deviceInfoResolution(): String =
        "Rezoluție: 1080p 60 FPS • Decodor hardware AVC MediaCodec"

    override fun deviceInfoMac(mac: String): String =
        "ID dispozitiv (MAC): $mac"

    override fun serviceStatusActive(): String =
        "Starea serviciului: Activ"

    override fun serviceStatusStopped(): String =
        "Starea serviciului: Oprit"

    override fun statusIdle(deviceName: String): String =
        "Se așteaptă conexiunea. Televizorul este vizibil ca '$deviceName' în rețeaua locală."

    override fun statusConnecting(clientName: String): String =
        "Dispozitiv conectat: $clientName. Se pregătește transmisia..."

    override fun statusPlayingAudio(clientName: String): String =
        "Se redă audio de la $clientName"

    override fun statusConnectedIdle(clientName: String): String =
        "Conectat, nimic în redare: $clientName"

    override fun receiverOffStatus(): String =
        "AirPlay oprit"

    override fun receiverOffDesc(): String =
        "Televizorul este ascuns de dispozitivele Apple și nu acceptă conexiuni."

    override fun stopStreaming(): String =
        "Oprește transmisia"

    override fun receiverStop(): String =
        "Oprește AirPlay"

    override fun receiverStart(): String =
        "Pornește AirPlay"

    override fun statusStreaming(clientName: String): String =
        "Oglindirea ecranului este activă: $clientName"

    override fun statusDisconnected(): String =
        "Sesiunea s-a încheiat. Serviciul din fundal continuă să aștepte conexiuni."

    override fun howToConnectTitle(): String =
        "Cum vă conectați?"

    override fun howToConnectInstructions(deviceName: String): String =
        "1. Asigurați-vă că iPhone-ul sau Mac-ul este conectat la aceeași rețea Wi-Fi ca acest televizor.\n" +
        "2. Deschideți Centrul de control pe dispozitivul Apple.\n" +
        "3. Atingeți pictograma 'Oglindirea ecranului' (Screen Mirroring).\n" +
        "4. Selectați '$deviceName' din listă."

    override fun restartService(): String =
        "Repornește serviciul"

    override fun settingsSectionAppearance(): String =
        "Aspect și temă"

    override fun settingsSectionLanguage(): String =
        "Limba aplicației"

    override fun settingKeepAliveTitle(): String =
        "Serviciu în fundal 24/7"

    override fun settingKeepAliveDesc(): String =
        "Când este activat, serviciul pornește odată cu televizorul și ascultă în fundal. Când este dezactivat, funcționează doar cât timp aplicația este deschisă."

    override fun discoveryRefreshTitle(): String =
        "Reîmprospătează vizibilitatea"

    override fun discoveryRefreshDesc(): String =
        "Wi-Fi-ul unor televizoare ignoră întrebările \"cine este acolo?\" ale iPhone-urilor și Mac-urilor, așa că televizorul apare doar imediat după pornire și dispare când un telefon se reconectează la Wi-Fi. Când este activat, televizorul se anunță la fiecare minut cât timp nu se transmite nimic; o listă de dispozitive deschisă îl poate elimina și readăuga pentru scurt timp."

    override fun discoveryRefreshOn(): String =
        "În fiecare minut (Recomandat)"

    override fun discoveryRefreshOff(): String =
        "Oprit"

    override fun keepAliveEnabled(): String =
        "Activ 24/7 (Recomandat)"

    override fun keepAliveDisabled(): String =
        "Doar cât timp aplicația e deschisă"

    override fun themeName(theme: AppThemeMode): String =
        when (theme) {
            AppThemeMode.SYSTEM -> "Sistem"
            AppThemeMode.DARK -> "Întunecat"
            AppThemeMode.LIGHT -> "Luminos"
        }

    override fun languageName(language: AppLanguage): String =
        when (language) {
            AppLanguage.TR -> "Turcă"
            AppLanguage.EN -> "Engleză"
            AppLanguage.RO -> "Română"
        }

    override fun airplayActiveBadge(): String =
        "AirPlay activ"

    override fun aboutVersion(version: String): String =
        "Versiune: v$version"

    override fun aboutArchitectureTitle(): String =
        "Arhitectură"

    override fun aboutArchitectureDesc(): String =
        "Serviciu daemon în prim-plan + interfață Jetpack Compose for TV deschisă la cerere."

    override fun aboutProtocolsTitle(): String =
        "Protocoale și motoare acceptate"

    override fun aboutProtocolsDesc(): String =
        "Apple AirPlay Mirroring (RTSP 7000), mDNS/DNS-SD (_airplay._tcp, _raop._tcp), decodor hardware MediaCodec AVC H.264, audio AAC-ELD / ALAC, AudioTrack."

    override fun aboutDeveloperTitle(): String =
        "Editor"

    override fun aboutDeveloperDesc(): String =
        "BABADOGAN TECH AND EDU"

    override fun cardReceiverName(): String =
        "NUME AIRPLAY"

    override fun cardVersion(): String =
        "VERSIUNE"

    override fun cardStatus(): String =
        "STARE"

    override fun cardConnection(): String =
        "CONEXIUNE"

    override fun aboutLicenseTitle(): String =
        "Licență"

    override fun aboutLicenseDesc(): String =
        "Licențiat sub GNU General Public License v3.0 (GPL-3.0)."

    override fun viewLicense(): String =
        "Vizualizează licența"

    override fun aboutDisclaimerTitle(): String =
        "Declinarea răspunderii și mărci comerciale"

    override fun aboutDisclaimerDesc(): String =
        "AirPlay, Apple TV, iPhone, iPad și Mac sunt mărci comerciale înregistrate ale Apple Inc., înregistrate în SUA și în alte țări. Acest proiect open source independent nu este afiliat, sponsorizat sau aprobat de Apple Inc. Este dezvoltat exclusiv pentru interoperabilitatea dispozitivelor din rețeaua locală și pentru cercetare și nu decriptează și nu ocolește fluxurile protejate prin DRM."

    override fun showMirroring(): String =
        "Afișează oglindirea"

    override fun serviceStatusStarting(): String =
        "Serviciul pornește sau portul AirPlay (7000) nu este disponibil. Reporniți serviciul dacă este necesar."

    override fun overlayPermissionTitle(): String =
        "Permisiune de deschidere automată"

    override fun overlayPermissionDesc(): String =
        "Android 10 și versiunile ulterioare cer permisiunea \"Afișare peste alte aplicații\" pentru ca ecranul de oglindire să se poată deschide singur cât timp folosiți altă aplicație. Fără ea, pe ecran apare un scurt mesaj și trebuie să deschideți AynaCast TV pentru a vedea oglindirea."

    override fun overlayPermissionLater(): String =
        "Mai târziu"

    override fun toastOpenApp(message: String): String =
        "$message Ecranul nu a putut fi adus în prim-plan deoarece \"Afișare peste alte aplicații\" nu este permisă; deschideți AynaCast TV pentru a-l vedea."

    override fun toastPin(pin: String): String =
        "Cod AirPlay: $pin — introduceți-l pe iPhone, iPad sau Mac. (Ecranul cu codul nu a putut fi adus în prim-plan: permisiunea nu este acordată.)"

    override fun overlayPermissionButton(): String =
        "Acordă permisiunea"

    override fun overlayPermissionUnavailable(): String =
        "Acest televizor nu oferă ecranul de permisiuni. Acordați-o de pe un computer cu: adb shell appops set com.babadogan.aynacast.tv SYSTEM_ALERT_WINDOW allow"

    override fun notificationServiceChannel(): String =
        "Serviciul receptor AirPlay"

    override fun notificationServiceChannelDesc(): String =
        "Ascultă în fundal conexiunile AirPlay primite."

    override fun notificationServiceTitle(): String =
        "Receptor AirPlay activ"

    override fun notificationServiceText(deviceName: String): String =
        "Vizibil ca '$deviceName' (oglindiți de pe dispozitivele Apple)"

    override fun notificationStreamChannel(): String =
        "Oglindirea ecranului"

    override fun notificationStreamTitle(clientName: String): String =
        "$clientName își oglindește ecranul"

    override fun notificationStreamText(): String =
        "Selectați pentru a deschide ecranul de oglindire."

    override fun avSyncTitle(): String =
        "Sincronizare audio/video (marcaje temporale)"

    override fun avSyncDesc(): String =
        "Când este activată, sunetul și imaginea sunt aliniate după marcajele temporale ale expeditorului (UxPlay -vsync); latența crește și cadrele întârziate sunt omise. Când este dezactivată, totul se redă imediat ce sosește: modul cu cea mai mică latență, recomandat pentru oglindirea de pe Mac și pentru televizoarele cu decodare hardware."

    override fun avSyncOff(): String =
        "Oprit – latență minimă (Recomandat)"

    override fun avSyncOn(): String =
        "Pornit – sincronizare după marcaje temporale"

    override fun mirrorStartingTitle(): String =
        "Se pornește oglindirea ecranului"

    override fun mirrorStartingSubtitle(clientName: String): String =
        "$clientName apare pe acest televizor"

    override fun mirrorEndedTitle(): String =
        "Oglindirea ecranului s-a încheiat"

    override fun pinPairedTitle(): String =
        "Asociat"

    override fun pinPairedSubtitle(): String =
        "De acum, acest dispozitiv se va conecta fără cod"

    override fun pinExpiredTitle(): String =
        "Codul a expirat"

    override fun pinWrongCodeTitle(): String =
        "Codul nu se potrivește"

    override fun pinRetrySubtitle(): String =
        "Conectați-vă din nou de pe dispozitivul Apple pentru un cod nou"

    override fun pinLockedTitle(): String =
        "Prea multe coduri greșite"

    // Romanian puts "de" after numbers ending in 00 or 20-99: "5 minute", "20 de minute".
    override fun pinLockedSubtitle(minutes: Int): String {
        fun counted(n: Int, one: String, many: String) =
            if (n == 1) one else if (n % 100 in 1..19) "$n $many" else "$n de $many"
        val wait = if (minutes >= 120) counted((minutes + 59) / 60, "o oră", "ore") else counted(minutes, "un minut", "minute")
        return "Încercați din nou peste $wait"
    }

    override fun pinCancelledTitle(): String =
        "Asocierea a fost anulată"

    override fun castPreparingTitle(): String =
        "Se pregătește videoclipul"

    override fun castPreparingSubtitle(): String =
        "Va fi redat pe acest televizor prin AirPlay"

    override fun castDrmTitle(): String =
        "Acest videoclip este protejat"

    override fun castDrmSubtitle(): String =
        "Videoclipurile protejate la copiere (DRM) din aplicații precum Netflix sau Apple TV+ nu pot fi redate pe acest televizor"

    override fun castFailedTitle(): String =
        "Videoclipul nu a putut fi redat"

    override fun castFailedSubtitle(): String =
        "Verificați conexiunea și încercați din nou de pe dispozitivul Apple"

    override fun castEndedTitle(): String =
        "Redarea s-a încheiat"

    override fun castEndedSubtitle(): String =
        "Se închide conexiunea AirPlay"

    override fun nowPlayingInApp(track: String): String =
        "♪ Se redă: $track"

    override fun showNowPlaying(): String =
        "Afișează ce se redă"

    override fun nowPlayingFrom(clientName: String): String =
        "Se redă de la $clientName prin AirPlay"

    override fun nowPlayingUnknownTitle(): String =
        "Piesă necunoscută"

    override fun nowPlayingPaused(): String =
        "În pauză"

    override fun pinTitle(): String =
        "Cod AirPlay"

    override fun pinInstructions(): String =
        "Introduceți acest cod pe iPhone, iPad sau Mac. Este cerut doar la prima conectare a acestui dispozitiv."

    override fun notificationPinText(pin: String): String =
        "Introduceți acest cod pe iPhone, iPad sau Mac: $pin"

    override fun notificationVideoCastTitle(): String =
        "Videoclip AirPlay pregătit"

    override fun notificationVideoCastText(): String =
        "Selectați pentru redare."

    override fun pinSettingTitle(): String =
        "Cod de conectare (PIN)"

    override fun pinSettingDesc(): String =
        "Când este activat, un dispozitiv Apple nou care se conectează pentru prima dată trebuie să introducă codul din 4 cifre afișat pe televizor; dispozitivele asociate sunt reținute."

    override fun pinOff(): String =
        "Oprit – fără cod"

    override fun pinOn(): String =
        "Pornit – cod la prima conectare"

    override fun pinPairedDevices(count: Int): String =
        "Dispozitive asociate ($count)"

    override fun pairedDevicesDesc(): String =
        "Un dispozitiv eliminat va trebui să introducă din nou un cod la următoarea conectare."

    override fun pinFailedAttempts(count: Int): String =
        "Coduri greșite introduse de la ultima asociere: $count"

    override fun pairedDeviceUnknown(): String =
        "Dispozitiv necunoscut"

    override fun pairedDeviceSince(date: String): String =
        "Asociat: $date"

    override fun pairedDeviceRemove(): String =
        "Elimină"

    override fun pairedDevicesForgetAll(): String =
        "Uită toate"

    override fun close(): String =
        "Închide"

    override fun checkUpdates(): String =
        "Verifică actualizările"

    override fun checkingUpdates(): String =
        "Se verifică actualizările…"

    override fun updateUpToDateTitle(): String =
        "Actualizat"

    override fun updateUpToDate(current: String): String =
        "Nicio versiune nouă: utilizați cea mai recentă versiune AynaCast (v$current)."

    override fun updateAvailableTitle(): String =
        "Versiune nouă disponibilă"

    override fun updateAvailableInstall(latest: String, current: String): String =
        "AynaCast v$latest a fost lansată (instalată: v$current). Se poate descărca și instala acum."

    override fun updateAvailableManual(latest: String, current: String, page: String): String =
        "AynaCast v$latest a fost lansată (instalată: v$current). Descărcați APK-ul pentru acest televizor de la $page."

    override fun updateFailedTitle(): String =
        "Nu s-au putut verifica actualizările"

    override fun updateUnavailable(): String =
        "Nu a fost găsită nicio versiune publicată pe GitHub sau depozitul nu este public."

    override fun updateOffline(): String =
        "GitHub nu a putut fi accesat. Verificați conexiunea la internet a televizorului și încercați din nou."

    override fun updateNow(): String =
        "Actualizează acum"

    override fun updateLater(): String =
        "Mai târziu"

    override fun updateDownloading(percent: Int): String =
        "Se descarcă: $percent%"

    override fun updateConfirm(): String =
        "Apăsați INSTALARE în solicitarea de instalare de pe televizor. AynaCast se redeschide după actualizare."

    override fun updatePermission(): String =
        "În setarea care se deschide, permiteți „Instalare aplicații necunoscute” pentru AynaCast, apoi apăsați din nou Actualizează acum."

    override fun updateDownloadFailed(): String =
        "Noua versiune nu a putut fi descărcată sau verificată. Verificați conexiunea la internet și încercați din nou."

    override fun updateSignatureConflict(): String =
        "AynaCast instalat este semnat cu o altă cheie, deci noua versiune nu se poate instala peste el. Dezinstalați AynaCast, apoi instalați noua versiune (setările și dispozitivele asociate se șterg)."

    override fun updateInstallFailed(reason: String): String =
        "Programul de instalare al sistemului nu a instalat actualizarea. $reason"

    override fun autoUpdateTitle(): String =
        "Verificare automată a actualizărilor"

    override fun autoUpdateDesc(): String =
        "Verifică silențios pe GitHub dacă există o versiune nouă la deschiderea aplicației."

    override fun autoUpdateOff(): String =
        "Oprit"

    override fun autoUpdateDaily(): String =
        "Zilnic"

    override fun autoUpdateWeekly(): String =
        "Săptămânal"

    override fun autoUpdateBanner(version: String): String =
        "Versiune nouă AynaCast disponibilă: v$version"

    override fun aboutStorageTitle(): String =
        "Stocare TV"

    override fun aboutStorageValue(free: String, total: String, percentUsed: Int): String =
        "$free liber / $total ($percentUsed% utilizat)"

    override fun resetSettingsTitle(): String =
        "Resetează setările"

    override fun resetSettingsDesc(): String =
        "Readuce limba, tema, cerința PIN și opțiunile serviciului la valorile implicite; dispozitivele asociate rămân."

    override fun resetSettingsConfirmTitle(): String =
        "Resetați toate setările?"

    override fun resetSettingsConfirmMessage(): String =
        "Toate preferințele aplicației vor reveni la valorile implicite. Dispozitivele asociate vor fi păstrate."

    override fun forgetAllConfirmTitle(): String =
        "Uitați toate dispozitivele asociate?"

    override fun forgetAllConfirmMessage(): String =
        "Fiecare dispozitiv va trebui să introducă din nou codul de pe ecran la următoarea conectare."

    override fun confirm(): String =
        "Confirmă"

    override fun cancel(): String =
        "Anulează"
}
