# Saiyan Power (Forge 1.20.1)

## Build the .jar

### Option A: no installs (GitHub)
1. Make a free account at github.com and create a new repository.
2. Upload ALL the files of this folder to it. If the hidden `.github` folder did not upload, use "Add file > Create new file", name it `.github/workflows/build.yml` and paste in the contents from the zip.
3. Open the "Actions" tab -> "Build mod jar" -> wait for the green check.
4. Open the finished run, scroll to "Artifacts", download `saiyanpower-jar`. The .jar is inside.

### Option B: on your PC
1. Install JDK 17 (e.g. Temurin 17) and Gradle 8.1.1 (https://gradle.org/releases/).
2. Open a terminal in this folder and run:  gradle build
3. Your mod is in  build/libs/saiyanpower-1.0.0.jar

## Install
Put the .jar in `.minecraft/mods` with Forge 1.20.1 (47.2.0 or newer). Singleplayer or server (both need the mod).

## Controls (changeable in Options > Controls > Saiyan Power)
U menu | O Super Saiyan on/off | K Kaioken on/off | G Kamehameha | M Ki blasts (hold) | P Genkidama
Double-tap jump to fly once Speed is level 20.
