# ShulkerFix Mod — Build Instructions

## What this mod does
- **Fixes 127-stack splitting** when using the 1-9 hotbar swap keys while a Shulker Box GUI is open
- **Adds a dedicated keybind** (default: `` ` `` grave/tilde key) — hover over any item in your inventory while a shulker is open and press it to push the whole stack (including 127-stacks) into the first available shulker slot intact

## Requirements
- Java 8 JDK (NOT Java 11/17/21 — Forge 1.12.2 requires Java 8)
- Internet connection (Gradle downloads Forge dependencies on first build)
- ~5-10 minutes for first-time setup

---

## Step 1 — Install Java 8 JDK

**Windows:**
Download from: https://adoptium.net/temurin/releases/?version=8
Pick: Windows x64, JDK, .msi installer

**Linux/Mac:**
```bash
# Ubuntu/Debian
sudo apt install openjdk-8-jdk

# Mac (with Homebrew)
brew install --cask temurin8
```

Make sure `java -version` says `1.8.x` before continuing.

---

## Step 2 — Download Forge MDK

1. Go to: https://files.minecraftforge.net/net/minecraftforge/forge/index_1.12.2.html
2. Download the **MDK** for version **14.23.5.2860** (recommended)
3. Unzip it somewhere (e.g. `C:\forge-mdk\`)

---

## Step 3 — Set up the mod source

1. Copy the contents of this zip into the Forge MDK folder, **replacing** any existing files
   - Your folder should have: `build.gradle`, `gradle.properties`, `gradlew`, `gradlew.bat`, and `src/`
2. Open a terminal/command prompt in that folder

---

## Step 4 — Build

**Windows:**
```
gradlew.bat build
```

**Linux/Mac:**
```bash
./gradlew build
```

First run will take 5-10 minutes as it downloads Minecraft and Forge.
Subsequent builds are fast (under 30 seconds).

---

## Step 5 — Install

After the build succeeds, find the jar at:
```
build/libs/ShulkerFix-1.0.0.jar
```

Copy it into your Forge 1.12.2 `mods/` folder. Done!

---

## Controls

| Action | Default Key |
|--------|------------|
| Push hovered item into shulker | `` ` `` (grave, left of 1) |
| Hotbar swap into shulker (1-9) | Fixed automatically, no extra key needed |

You can rebind the push key in **Options → Controls → ShulkerFix**.

---

## Notes

- This is a **client-side only** mod — you do NOT need it on the 5b5t server
- It works by using Minecraft's built-in slot-swap packet (`ClickType.SWAP`) which moves stacks without splitting them, bypassing the vanilla stack-size check that was causing 127-stacks to split
- Only affects 127-stacks specifically — normal 64-stacks behave as usual
