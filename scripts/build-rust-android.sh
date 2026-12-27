#!/usr/bin/env bash
set -euo pipefail

SCRIPT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)"
ROOT_DIR="$(cd "$SCRIPT_DIR/.." && pwd)"
RUST_DIR="$ROOT_DIR/rust"
OUT_DIR="$ROOT_DIR/android/app/src/main/jniLibs"

if [ -f "$HOME/.cargo/env" ]; then
  # shellcheck disable=SC1091
  source "$HOME/.cargo/env"
fi

if [ -z "${ANDROID_NDK_HOME:-}" ]; then
  if [ -d "$HOME/Library/Android/sdk/ndk" ]; then
    LATEST_NDK="$(ls -1 "$HOME/Library/Android/sdk/ndk" | sort -V | tail -n 1)"
    export ANDROID_NDK_HOME="$HOME/Library/Android/sdk/ndk/$LATEST_NDK"
  fi
fi

if [ -z "${ANDROID_NDK_HOME:-}" ] || [ ! -d "$ANDROID_NDK_HOME" ]; then
  echo "Erreur: ANDROID_NDK_HOME introuvable ($ANDROID_NDK_HOME)." >&2
  exit 1
fi

echo "Utilisation de ANDROID_NDK_HOME=$ANDROID_NDK_HOME"
mkdir -p "$OUT_DIR"

cd "$RUST_DIR"
cargo ndk \
  -t arm64-v8a \
  -t x86_64 \
  -o "$OUT_DIR" \
  build --release -p murdoku-jni

echo "Bibliothèques natives générées :"
ls -lh "$OUT_DIR/arm64-v8a/libmurdoku_jni.so" "$OUT_DIR/x86_64/libmurdoku_jni.so"
