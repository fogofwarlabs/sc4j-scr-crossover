<h1 align="center">
  <img src="https://raw.githubusercontent.com/fogofwarlabs/sc4j-scr/main/docs/branding/icon.svg" alt="SC:R Crossover logo" width="160">
  <br>
  SC:R Crossover
</h1>

<p align="center">The SC:R mod cloned into a mod of its own, with changed values and two added units.</p>

<p align="center">
  <a href="https://github.com/fogofwarlabs/sc4j-scr-crossover/releases"><img src="https://img.shields.io/github/v/release/fogofwarlabs/sc4j-scr-crossover" alt="Release"></a>
  <a href="LICENSE"><img src="https://img.shields.io/badge/license-Apache--2.0-blue" alt="License: Apache-2.0"></a>
</p>

<p align="center"><b>English</b> | <a href="README.ko.md">한국어</a></p>

---

SC:R Crossover is a clone of the [SC:R mod](https://github.com/fogofwarlabs/sc4j-scr) as its own SC4J mod (mod id `scr-crossover`, jar `scr-crossover.jar`). It has its own LAN join version, changed Terran Marine values, and two added units: the Terran Unity-chan (trained at the Barracks) and the Zerg Myriarch (a Hive morph).

It reads the game data from the user's own StarCraft: Remastered installation. It keeps its own settings, storage and logs, and plays no rooms or LAN games with the SC:R mod. It shares the StarCraft: Remastered folder setting and the launcher art of the SC:R mod, and runs without `scr.jar`.

## Install

1. Install [SC4J](https://github.com/fogofwarlabs/sc4j).
2. In the launcher, open Mods, choose Install mod and type `fogofwarlabs/sc4j-scr-crossover`.
3. The launcher looks for StarCraft: Remastered where the system usually has it. Otherwise set `StarCraft: Remastered folder` in the mod's settings.
4. At the first start, allow SC:R Crossover to read the StarCraft: Remastered folder. A permission given to the SC:R mod does not count for this one.

## Build from source

Needs JDK 25. Commands run from the repository root (`./gradlew` on Linux and macOS).

```powershell
git clone --recurse-submodules https://github.com/fogofwarlabs/sc4j-scr-crossover.git
cd sc4j-scr-crossover
.\gradlew.bat build
```

The engine version comes from `sc4jVersion` in `scr/gradle.properties`. An engine checkout at `../sc4j` (or `-Psc4j.engine.dir=<folder>`) is used instead of Maven Central; `-Psc4j.engine.local=false` turns that off.

| Command | What it does |
|---|---|
| `.\gradlew.bat jar` | builds `build/libs/scr-crossover.jar` |
| `.\gradlew.bat test` | runs the tests that need no StarCraft: Remastered installation |
| `.\gradlew.bat integrationTest` | runs the tests that need the installation (`-Psc4j.data=<folder>`) |
| `..\sc4j\gradlew.bat -p ..\sc4j devInstall` | builds the engine development install `../sc4j/build/dev-install/` |
| `.\gradlew.bat installMod` | copies the jar into `mods/` of that install, or of `-Psc4j.install=<folder>` without an engine checkout |
| `.\gradlew.bat run` | runs the jar in the engine runtime with that install's user data |
| `..\sc4j\gradlew.bat -p ..\sc4j runDevLauncher` | opens the launcher of the development install |

## Documentation

- [SC:R clone modder guide](docs/scr-crossover.md): clone the SC:R mod, change it, add units with their own art, and build, install and run the clone. SC:R Crossover is the example throughout.

## Art licences

| Material | Licence | Details |
|---|---|---|
| Unity-chan | Unity-chan License 3.0 | [`third-party/unity-chan/`](third-party/unity-chan/) |
| Unity-chan's rifle (Quaternius) | CC0 1.0 | [`third-party/unity-chan/`](third-party/unity-chan/) |
| Myriarch (DRAGO 3D model by OSCAR CREATIVO) | CC BY 4.0 | [`third-party/myriarch/`](third-party/myriarch/) |

The jar carries each set's `NOTICE.txt` and `license/` under `third-party/<set>/`, and the manifest's `license` line names them. Keep them when you publish a jar with these frames.

## Releases

On `develop`, set `version=X.Y.Z` in `gradle.properties` and move `scr` to a commit whose `sc4jVersion` is an engine release. Merge a pull request from `develop` into `main` titled ``Release version `X.Y.Z` `` with a merge commit. The push to `main` creates the GitHub release `vX.Y.Z` with `scr-crossover.jar` and `scr-crossover.jar.sha256`.

## Licence

[Apache License 2.0](LICENSE); the art sets keep their own licences. Third-party material: [NOTICE](NOTICE).

StarCraft is a trademark of Blizzard Entertainment, Inc. SC4J is not affiliated with or endorsed by Blizzard Entertainment.
