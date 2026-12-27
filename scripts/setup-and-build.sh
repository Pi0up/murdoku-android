#!/usr/bin/env bash
set -euo pipefail

SCRIPT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)"
ROOT_DIR="$(cd "$SCRIPT_DIR/.." && pwd)"
RUST_DIR="$ROOT_DIR/rust"
ANDROID_DIR="$ROOT_DIR/android"

echo "=== 1/6 Vérification de Rust ==="
if ! command -v rustup >/dev/null 2>&1; then
  if [ -f "$HOME/.cargo/env" ]; then
    # shellcheck disable=SC1091
    source "$HOME/.cargo/env"
  fi
fi

if ! command -v rustup >/dev/null 2>&1; then
  echo "Installation de Rust via rustup..."
  curl --proto '=https' --tlsv1.2 -sSf https://sh.rustup.rs | sh -s -- -y
  # shellcheck disable=SC1091
  source "$HOME/.cargo/env"
fi

rustup target add aarch64-linux-android x86_64-linux-android

if ! cargo ndk --version >/dev/null 2>&1; then
  echo "Installation de cargo-ndk..."
  cargo install cargo-ndk
fi

echo "=== 2/6 Vérification du SDK/NDK Android ==="
ANDROID_HOME="${ANDROID_HOME:-${ANDROID_SDK_ROOT:-$HOME/Library/Android/sdk}}"
if [ ! -d "$ANDROID_HOME" ] && [ -d "$HOME/Android/Sdk" ]; then
  ANDROID_HOME="$HOME/Android/Sdk"
fi

if ! command -v android >/dev/null 2>&1; then
  OS="$(uname -s)"
  ARCH="$(uname -m)"
  if [ "$OS" = "Darwin" ] && [ "$ARCH" = "arm64" ]; then
    curl -fsSL https://dl.google.com/android/cli/latest/darwin_arm64/install.sh | bash
  elif [ "$OS" = "Darwin" ]; then
    curl -fsSL https://dl.google.com/android/cli/latest/darwin_x86_64/install.sh | bash
  elif [ "$OS" = "Linux" ]; then
    curl -fsSL https://dl.google.com/android/cli/latest/linux_x86_64/install.sh | bash
  fi
  export PATH="$HOME/.local/bin:$HOME/bin:$PATH"
fi

if [ ! -d "$ANDROID_HOME/platforms/android-35" ] || [ ! -d "$ANDROID_HOME/ndk" ]; then
  if command -v android >/dev/null 2>&1; then
    echo "Installation des paquets Android SDK/NDK minimaux..."
    LATEST_NDK_PKG="$(android sdk list --all | awk '/ndk\/27\./{print $1}' | sort -V | tail -n 1 || true)"
    LATEST_NDK_PKG="${LATEST_NDK_PKG:-ndk/27.2.12479018}"
    android sdk install platforms/android-35 build-tools/35.0.0 platform-tools "$LATEST_NDK_PKG"
    DETECTED_SDK="$(android info 2>/dev/null | awk -F': *' '/SDK/{print $2; exit}' || true)"
    if [ -n "$DETECTED_SDK" ] && [ -d "$DETECTED_SDK" ]; then
      ANDROID_HOME="$DETECTED_SDK"
    fi
  else
    echo "Erreur: SDK/NDK Android introuvable et CLI 'android' non disponible." >&2
    echo "Installez Android Studio ou définissez ANDROID_HOME et ANDROID_NDK_HOME." >&2
    exit 1
  fi
fi

export ANDROID_HOME
if [ -z "${ANDROID_NDK_HOME:-}" ] && [ -d "$ANDROID_HOME/ndk" ]; then
  LATEST_NDK="$(ls -1 "$ANDROID_HOME/ndk" | sort -V | tail -n 1)"
  export ANDROID_NDK_HOME="$ANDROID_HOME/ndk/$LATEST_NDK"
fi

echo "ANDROID_HOME=$ANDROID_HOME"
echo "ANDROID_NDK_HOME=${ANDROID_NDK_HOME:-non défini}"

echo "=== 3/6 Tests du moteur Rust (murdoku-core) ==="
cd "$RUST_DIR"
cargo test --release -p murdoku-core -- --nocapture

echo "=== 4/6 Compilation croisée Rust -> Android (.so) ==="
"$SCRIPT_DIR/build-rust-android.sh"

echo "=== 5/6 Configuration Gradle & local.properties ==="
echo "sdk.dir=$ANDROID_HOME" > "$ANDROID_DIR/local.properties"

cd "$ANDROID_DIR"
if [ ! -f "$ANDROID_DIR/gradlew" ]; then
  if command -v gradle >/dev/null 2>&1; then
    echo "Génération du wrapper Gradle 8.11.1..."
    gradle wrapper --gradle-version 8.11.1
  else
    echo "Erreur: ni ./gradlew ni 'gradle' trouvés." >&2
    echo "Installez Gradle (ex: 'brew install gradle') ou ouvrez le dossier android/ dans Android Studio." >&2
    exit 1
  fi
fi

echo "=== 6/6 Compilation de l'APK debug ==="
./gradlew testDebugUnitTest assembleDebug

APK_PATH="$ANDROID_DIR/app/build/outputs/apk/debug/app-debug.apk"
echo "=== Vérification des bibliothèques natives dans l'APK ==="
unzip -l "$APK_PATH" | grep libmurdoku_jni.so

echo ""
echo "Succès ! APK généré :"
ls -lh "$APK_PATH"
echo "Pour installer sur un téléphone branché : adb install -r \"$APK_PATH\""
