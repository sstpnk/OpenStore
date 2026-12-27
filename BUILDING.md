# Сборка OpenStore

## Инструменты

- JDK 21; переменная `JAVA_HOME` должна указывать на установленный JDK.
- Android SDK Platform 37.1 (`platforms;android-37.1`).
- Android SDK Build Tools 37.0.0.
- `ANDROID_HOME` или `sdk.dir` в локальном файле `local.properties` должны указывать на Android SDK.

Gradle 9.6.1 запускается через wrapper из репозитория. При первой сборке он загрузит необходимые зависимости.

## Подпись release APK

Создайте собственное хранилище ключей и файл `keystore.properties` в корне проекта:

```properties
storeFile=../signing/openstore-release.jks
keyAlias=openstore
storePassword=YOUR_STORE_PASSWORD
keyPassword=YOUR_KEY_PASSWORD
```

Относительный `storeFile` отсчитывается от каталога `app`. В этом примере ключ находится в `signing/openstore-release.jks` относительно корня репозитория.

Файл с паролями и хранилища ключей исключены из Git. Сохраните резервную копию ключа: для обновления уже установленной сборки с тем же идентификатором потребуется та же подпись. Без настроенного ключа release APK не будет подписан для установки.

## Сборка и проверки

В PowerShell из корня проекта:

```powershell
.\gradlew.bat :app:assembleRelease :app:lintRelease :app:testReleaseUnitTest --no-daemon
```

В Linux или macOS:

```sh
./gradlew :app:assembleRelease :app:lintRelease :app:testReleaseUnitTest --no-daemon
```

APK появится в `app/build/outputs/apk/release/app-release.apk`. Перед распространением переименуйте его в `OpenStore-<версия>.apk` и проверьте подпись с помощью `apksigner verify --verbose` из Android Build Tools.

Версия и код версии задаются в `gradle.properties`. При необходимости их можно переопределить параметрами `-PversionName=...` и `-PversionCode=...`.

Unit-тесты выполняются на JVM с Robolectric; это не заменяет проверку системного установщика и управления пультом на физическом устройстве. После изменений интерфейса проверьте телефонный и ТВ-режимы.
