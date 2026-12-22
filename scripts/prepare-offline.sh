#!/usr/bin/env bash
set -Eeuo pipefail

ROOT="$(cd "$(dirname "${BASH_SOURCE[0]}")/.." && pwd)"
ANDROID_DIR="$ROOT/android"
OFFLINE_HOME="$ROOT/.offline/gradle-home"
OUT_DIR="$ROOT/offline-output"
NAME="WordOffice-offline"

if [[ ! -f "$ANDROID_DIR/gradlew" ]]; then
  echo "ERROR: не найден android/gradlew." >&2
  exit 1
fi
if ! command -v java >/dev/null 2>&1; then
  echo "ERROR: нужен установленный JDK (java не найден)." >&2
  exit 1
fi

mkdir -p "$OFFLINE_HOME" "$OUT_DIR"
chmod +x "$ANDROID_DIR/gradlew"
export GRADLE_USER_HOME="$OFFLINE_HOME"
cd "$ANDROID_DIR"

echo "==> Загружаю Gradle и разрешаю зависимости"
./gradlew --no-daemon --stacktrace :app:assembleDebug :app:testDebugUnitTest

cd "$ROOT"
STAGE="$OUT_DIR/$NAME"
rm -rf "$STAGE"
mkdir -p "$STAGE/project" "$STAGE/gradle-home"

echo "==> Копирую исходники и Gradle cache"
tar -C "$ROOT" \
  --exclude='./.git' \
  --exclude='./.offline' \
  --exclude='./.offline/gradle-home/daemon' \
  --exclude='./offline-output' \
  --exclude='./android/.gradle' \
  --exclude='./android/app/build' \
  --exclude='./android/backdrop/build' \
  -cf - . | tar -C "$STAGE/project" -xf -

cp -a "$OFFLINE_HOME/." "$STAGE/gradle-home/"

SDK_SRC="${ANDROID_HOME:-${ANDROID_SDK_ROOT:-}}"
if [[ -n "$SDK_SRC" && -d "$SDK_SRC" ]]; then
  echo "==> Добавляю Android SDK: $SDK_SRC"
  mkdir -p "$STAGE/android-sdk"
  cp -a "$SDK_SRC/." "$STAGE/android-sdk/"
  printf 'sdk.dir=../android-sdk\n' > "$STAGE/project/android/local.properties"
else
  echo "WARNING: Android SDK не включён — задайте ANDROID_HOME/ANDROID_SDK_ROOT при подготовке."
fi

cat > "$STAGE/BUILD-OFFLINE.txt" <<'EOF'
Офлайн-сборка Word&Office
1. Установите совместимый JDK.
2. Если SDK включён, он находится в android-sdk/. Иначе установите SDK и укажите sdk.dir в project/android/local.properties.
3. Из корня комплекта выполните:
   export GRADLE_USER_HOME="$PWD/gradle-home"
   cd project/android
   ./gradlew --offline :app:assembleDebug
   ./gradlew --offline :app:testDebugUnitTest
EOF

echo "==> Создаю архивы"
tar -C "$OUT_DIR" -czf "$OUT_DIR/$NAME.tar.gz" "$NAME"
if command -v zip >/dev/null 2>&1; then
  (cd "$OUT_DIR" && zip -qr "$NAME.zip" "$NAME")
fi
ls -lh "$OUT_DIR/$NAME.tar.gz" "$OUT_DIR/$NAME.zip" 2>/dev/null || true
echo "Комплект: $STAGE"
