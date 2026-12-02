#!/usr/bin/env bash
set -euo pipefail

SCRIPT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)"
cd "$SCRIPT_DIR"

if [[ -z "${JAVA_HOME:-}" ]]; then
    if [[ -d "/Library/Java/JavaVirtualMachines/zulu-21.jdk/Contents/Home" ]]; then
        export JAVA_HOME="/Library/Java/JavaVirtualMachines/zulu-21.jdk/Contents/Home"
    fi
fi

if [[ -z "${ANDROID_HOME:-}" ]]; then
    if [[ -d "/Users/berkbabadogan/SDK/Android" ]]; then
        export ANDROID_HOME="/Users/berkbabadogan/SDK/Android"
    elif [[ -d "$HOME/SDK/Android" ]]; then
        export ANDROID_HOME="$HOME/SDK/Android"
    elif [[ -d "$HOME/Library/Android/sdk" ]]; then
        export ANDROID_HOME="$HOME/Library/Android/sdk"
    fi
fi

MODE="${1:-release}"
# Single source of truth: versionName in app/build.gradle.kts
VERSION="$(sed -n 's/.*versionName = "\(.*\)".*/\1/p' app/build.gradle.kts | head -n 1)"
VERSION="${VERSION:-0.0.0}"
DIST_DIR="$SCRIPT_DIR/dist"

# Signing check: installed apps (and their in-app update) only accept a new version signed with the
# same key. release-cert.sha256 holds the expected certificate. A release package whose signature
# cannot be checked or does not match is refused: nothing is copied to dist/.
# AYNACAST_ALLOW_UNVERIFIED_SIGNING=1 is the one way around it, for a local test build that is not
# meant to be published (it may then be signed with the debug key; dist/ gets a marker file).
ALLOW_UNVERIFIED_SIGNING="${AYNACAST_ALLOW_UNVERIFIED_SIGNING:-0}"
SIGNING_UNVERIFIED=0

signing_problem() {
    if [[ "$ALLOW_UNVERIFIED_SIGNING" == "1" ]]; then
        echo "⚠️  $1"
        echo "⚠️  AYNACAST_ALLOW_UNVERIFIED_SIGNING=1: continuing with a test build. DO NOT PUBLISH IT / YAYINLAMAYIN."
        SIGNING_UNVERIFIED=1
        return 0
    fi
    echo "❌ $1" >&2
    echo "❌ Release package refused; dist/ holds no package. / Release paketi reddedildi; dist/ içinde paket yok." >&2
    echo "   For a local test build only: AYNACAST_ALLOW_UNVERIFIED_SIGNING=1 ./package_tv.sh release" >&2
    exit 1
}

check_release_signing() {
    local apk="$1"
    local expected actual apksigner sdk
    expected="$(tr -d '[:space:]' < release-cert.sha256 2>/dev/null || true)"
    sdk="${ANDROID_HOME:-${ANDROID_SDK_ROOT:-$HOME/SDK/Android}}"
    apksigner="$(ls -d "$sdk"/build-tools/*/apksigner 2>/dev/null | sort -V | tail -n 1 || true)"
    if [[ -z "$expected" ]]; then
        signing_problem "Signing not verified: release-cert.sha256 is missing or empty."
        return 0
    fi
    if [[ -z "$apksigner" ]]; then
        signing_problem "Signing not verified: apksigner not found under $sdk/build-tools."
        return 0
    fi
    actual="$("$apksigner" verify --print-certs "$apk" 2>/dev/null | sed -n 's/.*certificate SHA-256 digest: //p' | head -n 1 || true)"
    if [[ "$actual" == "$expected" ]]; then
        echo "🔏 Signing key matches release-cert.sha256 (${actual:0:16}…): $(basename "$apk")"
        return 0
    fi
    cat <<WARN

⚠️⚠️⚠️  SIGNING KEY MISMATCH / İMZA ANAHTARI UYUŞMUYOR  ⚠️⚠️⚠️
   File / Dosya        : $(basename "$apk")
   Expected / Beklenen : $expected
   This APK / Bu APK   : ${actual:-unknown}
   Devices that have the app signed with the expected key CANNOT update to this build, and the
   in-app update fails too. On those devices uninstall the app first, then install this version
   (the app's data and settings are removed).
   Beklenen anahtarla kurulu cihazlar bu sürüme GÜNCELLENEMEZ, uygulama içi güncelleme de çalışmaz.
   O cihazlarda uygulamayı önce kaldırın, sonra bu sürümü yeniden kurun (uygulama verileri silinir).
   To keep the key, build where ~/.signing/babadogan-tv-release.p12 and its Keychain password are set up (README, Release signing).

WARN
    signing_problem "Signing key mismatch: $(basename "$apk")"
}

echo "=========================================================="
echo "    AynaCast TV Paketleme / Derleme Motoru                "
echo "    Hedef Mod: $MODE  |  Versiyon: v$VERSION            "
echo "=========================================================="

case "$MODE" in
    debug)
        echo "📦 Debug APK'lar derleniyor..."
        ./gradlew :app:assembleDebug
        mkdir -p "$DIST_DIR"
        rm -rf "$DIST_DIR"/*
        cp -f app/build/outputs/apk/debug/*.apk "$DIST_DIR/" 2>/dev/null || true
        (cd "$DIST_DIR" && shasum -a 256 *.apk > SHA256SUMS 2>/dev/null || true)
        echo ""
        echo "=========================================================="
        echo "✅ Debug paketleri oluşturuldu ($DIST_DIR):"
        echo "=========================================================="
        ls -lh "$DIST_DIR"
        echo "=========================================================="
        ;;

    release)
        echo "📦 Release APK'lar (Universal, ARM64, ARM7, x64) derleniyor..."
        # An earlier package must not be taken for this one if the build or the signing check fails.
        mkdir -p "$DIST_DIR"
        rm -rf "$DIST_DIR"/*
        # Gradle then fails instead of quietly signing the release with the debug key (app/build.gradle.kts).
        if [[ "$ALLOW_UNVERIFIED_SIGNING" != "1" ]]; then
            export AYNACAST_REQUIRE_RELEASE_SIGNING=1
        fi
        ./gradlew :app:assembleRelease

        shopt -s nullglob
        RELEASE_APKS=(app/build/outputs/apk/release/AynaCastTV-v"${VERSION}"-*-release.apk)
        shopt -u nullglob
        if [[ ${#RELEASE_APKS[@]} -eq 0 ]]; then
            echo "❌ No release APK for v$VERSION in app/build/outputs/apk/release. / Release APK bulunamadı." >&2
            exit 1
        fi
        # Every APK is checked where Gradle left it; dist/ is only filled once all of them passed.
        for apk in "${RELEASE_APKS[@]}"; do
            check_release_signing "$apk"
        done

        cp -f "${RELEASE_APKS[@]}" "$DIST_DIR/"
        (cd "$DIST_DIR" && shasum -a 256 *.apk > SHA256SUMS)
        if [[ "$SIGNING_UNVERIFIED" == "1" ]]; then
            echo "Test build: the signing key was not verified against release-cert.sha256. Do not publish." > "$DIST_DIR/UNVERIFIED-SIGNING.txt"
        fi

        echo ""
        echo "=========================================================="
        if [[ "$SIGNING_UNVERIFIED" == "1" ]]; then
            echo "⚠️  Test paketi (imza doğrulanmadı, YAYINLAMAYIN) ($DIST_DIR):"
        else
            echo "🎉 Paketleme Tamamlandı! Dağıtım Dosyaları ($DIST_DIR):"
        fi
        echo "=========================================================="
        ls -lh "$DIST_DIR"
        echo "=========================================================="
        ;;

    clean)
        ./gradlew clean
        rm -rf "$DIST_DIR"
        echo "Temizlik tamamlandı."
        ;;

    *)
        echo "Kullanım: ./package_tv.sh [release|debug|clean]"
        exit 1
        ;;
esac
