#!/usr/bin/env bash
set -Eeuo pipefail

ROOT="$(cd "$(dirname "${BASH_SOURCE[0]}")/.." && pwd)"
ANDROID_DIR="$ROOT/android"
ENGINE_DIR="$ROOT/engine"
OFFLINE_HOME="$ROOT/.offline/gradle-home"
CARGO_HOME_DIR="${CARGO_HOME:-$HOME/.cargo}"
OUT_DIR="$ROOT/offline-output"
NAME="WordOffice-offline"
ABIS="${WORDOFFICE_ABIS:-arm64-v8a}"

fail() { echo "ERROR: $*" >&2; exit 1; }

[[ -f "$ANDROID_DIR/gradlew" ]] || fail "не найден android/gradlew."
[[ -f "$ENGINE_DIR/Cargo.toml" ]] || fail "не найден engine/Cargo.toml."
command -v java >/dev/null 2>&1 || fail "нужен JDK (java не найден)."
command -v cargo >/dev/null 2>&1 || fail "нужен Rust/Cargo из engine/rust-toolchain.toml."
command -v rustup >/dev/null 2>&1 || echo "WARNING: rustup не найден; проверьте, что установлены все Android Rust targets."

mkdir -p "$OFFLINE_HOME" "$OUT_DIR"
chmod +x "$ANDROID_DIR/gradlew"
export GRADLE_USER_HOME="$OFFLINE_HOME"
export CARGO_HOME="$CARGO_HOME_DIR"
export PATH="$CARGO_HOME/bin:$PATH"

echo "==> Проверяю Rust toolchain и Android targets"
if command -v rustup >/dev/null 2>&1; then
  (cd "$ENGINE_DIR" && rustup show active-toolchain)
  case "$ABIS" in
    arm64-v8a) (cd "$ENGINE_DIR" && rustup target add aarch64-linux-android) ;;
    armeabi-v7a) (cd "$ENGINE_DIR" && rustup target add armv7-linux-androideabi) ;;
    x86_64) (cd "$ENGINE_DIR" && rustup target add x86_64-linux-android) ;;
    x86) (cd "$ENGINE_DIR" && rustup target add i686-linux-android) ;;
    *) fail "неподдерживаемая конфигурация WORDOFFICE_ABIS=$ABIS; укажите один ABI." ;;
  esac
fi

if ! cargo ndk --version >/dev/null 2>&1; then
  echo "==> Устанавливаю cargo-ndk 4.1.2"
  cargo install cargo-ndk --version 4.1.2 --locked
fi

echo "==> Загружаю все Rust crates и Git-зависимости по Cargo.lock"
(cd "$ENGINE_DIR" && cargo fetch --locked)

echo "==> Загружаю Gradle и разрешаю Android-зависимости; собираю и тестирую"
cd "$ANDROID_DIR"
./gradlew --no-daemon --stacktrace :app:assembleDebug :app:testDebugUnitTest "-Partefact.abis=$ABIS"

cd "$ROOT"
STAGE="$OUT_DIR/$NAME"
rm -rf "$STAGE"
mkdir -p "$STAGE/project" "$STAGE/gradle-home" "$STAGE/cargo-home" "$STAGE/artifacts"

echo "==> Копирую исходники, Gradle cache и Cargo cache"
tar -C "$ROOT" \
  --exclude='./.git' \
  --exclude='./.offline' \
  --exclude='./offline-output' \
  --exclude='./android/.gradle' \
  --exclude='./android/app/build' \
  --exclude='./android/backdrop/build' \
  -cf - . | tar -C "$STAGE/project" -xf -

cp -a "$OFFLINE_HOME/." "$STAGE/gradle-home/"
if [[ -d "$CARGO_HOME_DIR" ]]; then
  cp -a "$CARGO_HOME_DIR/." "$STAGE/cargo-home/"
else
  fail "CARGO_HOME не найден после cargo fetch: $CARGO_HOME_DIR"
fi

APK="$ANDROID_DIR/app/build/outputs/apk/debug/app-debug.apk"
[[ -f "$APK" ]] && cp -a "$APK" "$STAGE/artifacts/WordOffice-debug.apk"

SDK_SRC="${ANDROID_HOME:-${ANDROID_SDK_ROOT:-}}"
if [[ -n "$SDK_SRC" && -d "$SDK_SRC" ]]; then
  echo "==> Добавляю Android SDK: $SDK_SRC"
  mkdir -p "$STAGE/android-sdk"
  cp -a "$SDK_SRC/." "$STAGE/android-sdk/"
  # local.properties is in project/android; ../../ reaches the bundle root.
  printf 'sdk.dir=../../android-sdk\n' > "$STAGE/project/android/local.properties"
else
  echo "WARNING: Android SDK не включён — задайте ANDROID_HOME/ANDROID_SDK_ROOT при подготовке."
fi

cat > "$STAGE/BUILD-OFFLINE.txt" <<'EOF'
Word&Office — переносимый комплект разработки

Требования к целевой среде:
- та же ОС/архитектура, на которой комплект был подготовлен (особенно Android SDK и NDK);
- совместимый JDK;
- Rust toolchain из project/engine/rust-toolchain.toml;
- Android SDK/NDK из android-sdk/, если он включён в архив.

Из корня комплекта:
  export GRADLE_USER_HOME="$PWD/gradle-home"
  export CARGO_HOME="$PWD/cargo-home"
  export PATH="$CARGO_HOME/bin:$PATH"
  cd project/android
  ./gradlew --offline :app:assembleDebug -Partefact.abis=arm64-v8a
  ./gradlew --offline :app:testDebugUnitTest -Partefact.abis=arm64-v8a

Если Rust toolchain/targets отсутствуют, их нужно установить до отключения сети.
EOF

cat > "$STAGE/CONTENTS.txt" <<EOF
Prepared: $(date -u +%Y-%m-%dT%H:%M:%SZ)
ABIs: $ABIS
Rust toolchain file: project/engine/rust-toolchain.toml
Gradle cache: gradle-home/
Cargo registry and Git cache: cargo-home/
Android SDK included: $([[ -d "$STAGE/android-sdk" ]] && echo yes || echo no)
Debug APK included: $([[ -f "$STAGE/artifacts/WordOffice-debug.apk" ]] && echo yes || echo no)
EOF

echo "==> Создаю архивы"
tar -C "$OUT_DIR" -czf "$OUT_DIR/$NAME.tar.gz" "$NAME"
if command -v zip >/dev/null 2>&1; then
  (cd "$OUT_DIR" && zip -qr "$NAME.zip" "$NAME")
fi
ls -lh "$OUT_DIR/$NAME.tar.gz" "$OUT_DIR/$NAME.zip" 2>/dev/null || true
echo "Готовый комплект: $STAGE"
