# Word&Office — комплект для продолжения разработки

Этот комплект предназначен для переноса проекта на другое устройство и подготовки к сборке с минимальной зависимостью от сети. Он включает не только Android-исходники, но и Rust-часть приложения, локальные кэши зависимостей и Android SDK (если SDK задан при подготовке).

## Что уже хранится в репозитории
- Полные исходники Android-приложения и Rust engine.
- Vendored-код сторонних компонентов, уже находящийся в `engine/vendor`.
- Зафиксированные версии Rust crates и Git-зависимостей в `engine/Cargo.lock`.
- Gradle Wrapper, Android Gradle Plugin, Kotlin, Compose и version catalog.
- Readium Kotlin Toolkit 3.2.0 и остальные Maven-зависимости, объявленные в Gradle.
- Тесты, ресурсы, документация, лицензии и NOTICE/ATTRIBUTION.

## Подготовка полного локального комплекта

Нужны интернет на этапе подготовки, JDK, Rust toolchain, Android SDK/NDK, `cargo-ndk`, `tar` и свободное место. Из корня репозитория:

```bash
bash scripts/prepare-offline.sh
```

По умолчанию подготавливается ABI `arm64-v8a` (телефон). Для другого одного ABI можно задать `WORDOFFICE_ABIS` перед запуском: `arm64-v8a`, `armeabi-v7a`, `x86_64` или `x86`.

Скрипт:
1. Проверяет Java и Rust toolchain.
2. Устанавливает `cargo-ndk 4.1.2`, если его нет, и добавляет нужный Rust target.
3. Загружает все Rust crates и pinned Git-зависимости из `Cargo.lock`.
4. Выполняет Android debug build и unit tests, чтобы заполнить Gradle cache.
5. Копирует исходники, Gradle cache, Cargo registry/Git cache, Android SDK (если задан) и собранный debug APK.
6. Создаёт `offline-output/WordOffice-offline.tar.gz` и ZIP (если установлен `zip`).

## Сборка из готового комплекта

Распакуйте архив. Установите совместимый JDK и, если он не включён, Android SDK/NDK. Затем из корня комплекта:

```bash
export GRADLE_USER_HOME="$PWD/gradle-home"
export CARGO_HOME="$PWD/cargo-home"
export PATH="$CARGO_HOME/bin:$PATH"
cd project/android
./gradlew --offline :app:assembleDebug -Partefact.abis=arm64-v8a
./gradlew --offline :app:testDebugUnitTest -Partefact.abis=arm64-v8a
```

## Важные ограничения

- Архив ещё не создан автоматически этим коммитом: его создаёт скрипт при запуске в подготовленной среде.
- Android SDK/NDK и Rust toolchain зависят от ОС и архитектуры. Кэш с Linux x86_64 runner не является готовым SDK для Android/Termux ARM64.
- Скрипт копирует установленный SDK и Cargo cache, но не переносит сам JDK и установленный rustup toolchain. На целевом устройстве они должны быть установлены совместимо до офлайн-сборки.
- Readium и другие Maven-библиотеки остаются Gradle dependencies; их артефакты попадают в Gradle cache во время успешного подготовительного build.
- OCR-модели, если они не присутствуют в `engine/assets/models`, не создаются этим скриптом.
- Ключи подписи релизов намеренно не включаются.
- Неиспользуемые донорские репозитории не добавляются автоматически: в проект включается только код, реально используемый как зависимость, либо явно vendored-компонент с сохранением лицензии.
