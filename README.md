# ΔΡΟΜΟΛΟΓΙΟ

Standalone native Android application built with Java and the Android SDK. The app does not request Internet access and stores all application data locally in SQLite.

## Included features

- Create, rename, and delete user-defined folders.
- Create, rename, and delete stores inside folders.
- Record arrivals and departures with local date and time.
- On the first arrival for a store, request GPS permission and save the device's GPS coordinates when a fix is available. Existing store coordinates are never overwritten.
- Record later arrivals without requesting GPS again when the store already has saved coordinates.
- Search records by date and folder.
- Browse stores and open saved coordinates in an installed map application (the map application may require Internet access; the Dromologio app itself does not).
- Delete individual records.
- Export and restore a ZIP backup containing the local SQLite database.

## Offline and location behavior

The app declares location permissions only; it does not declare `INTERNET`. GPS acquisition requires Android location services to be enabled and a usable satellite fix. A first arrival made indoors or where GPS reception is unavailable may be saved without coordinates; the user can try again after enabling GPS or moving to an area with reception.

## Build requirements

- JDK 17
- Gradle 8.7
- Android SDK Platform 35

From this directory, run:

```bash
gradle --no-daemon assembleDebug
```

The debug APK is generated at:

`app/build/outputs/apk/debug/app-debug.apk`

## GitHub Actions

The workflow at `.github/workflows/android-apk.yml` builds the debug APK on pushes to `main` and on manual workflow dispatch. Download the `Dromologio-APK` artifact from the completed run under **Actions**.
