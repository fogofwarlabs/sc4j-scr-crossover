# SC:R clone modder guide

**English** | [한국어](scr-crossover.ko.md)

A clone is your own mod made from the SC:R mod: its sources with a few files replaced and your own classes added, built into one jar. SC:R Crossover (this repository, mod id `scr-crossover`) is the example throughout. Mods built from scratch, the mod API, determinism and network games are in the [SC4J mod author guide](https://github.com/fogofwarlabs/sc4j/blob/main/docs/mod-guide.md) and the [SC4J engine API policy](https://github.com/fogofwarlabs/sc4j/blob/main/docs/api-policy.md); the extension points of the SC:R mod and its Gradle plugin for clones are in [Extension points of the SC:R mod](https://github.com/fogofwarlabs/sc4j-scr/blob/main/docs/extension-points.md).

A clone:

- builds the SC:R mod's sources (`src/main` of `scr/scr-data` ... `scr/scr-client`) with your changes into one jar, such as `scr-crossover.jar`;
- is a separate mod with its own mod id, settings, storage and logs, and plays no games with SC:R mod players ([3.2](#32-identity));
- holds no StarCraft: Remastered files: the game data is read from the user's installation. Do not put installation files into your jar or repository.

You need this repository with its submodule `scr`, JDK 25, and a StarCraft: Remastered installation for playing. Commands run in PowerShell from the repository root (`./gradlew` on Linux and macOS).

1. [Getting started](#1-getting-started)
2. [How-to](#2-how-to)
3. [Concepts](#3-concepts)
4. [Reference](#4-reference)

## 1. Getting started

These steps build SC:R Crossover and start it from the launcher of an engine development install.

### 1.1 Get the repository

```powershell
git clone --recurse-submodules https://github.com/fogofwarlabs/sc4j-scr-crossover.git
cd sc4j-scr-crossover
```

Result: the repository with the SC:R mod in `scr/`.

### 1.2 Clone the SC:R mod

`cloneScrMod` checks the overlay against `overlay.lock`, copies `scr/<module>/src/main` of every module in `modules` of `scr/mod.properties` into `build/clone/<module>/src/main`, then copies `overlay/` over it.

```powershell
.\gradlew.bat cloneScrMod
Select-String -Path build\clone\scr-client\src\main\resources\sc4j-mod.json -Pattern '"id"'
```

Result:

```text
build\clone\scr-client\src\main\resources\sc4j-mod.json:3:  "id": "scr-crossover",
```

### 1.3 Build

```powershell
.\gradlew.bat jar
.\gradlew.bat test
```

Result: `build/libs/scr-crossover.jar`. `jar` runs `cloneScrMod` and `convertArt` first. `test` checks:

- the jar against `scr.jar`: only overlay files, own classes, the service files and `third-party/` differ;
- the art conversion;
- LAN and Beacon.Link join refusals between the clone and the SC:R mod;
- both mods in one install: one StarCraft: Remastered folder, separate settings, storage and logs.

Tests that need the installation run with `integrationTest` and `-Psc4j.data=<folder>`.

### 1.4 Install

A mod is installed by putting its jar into `mods/` of an SC4J install; `scr.jar` is not needed there. With the engine checkout at `../sc4j`:

```powershell
..\sc4j\gradlew.bat -p ..\sc4j devInstall
.\gradlew.bat installMod
```

Result: `../sc4j/build/dev-install/mods/scr-crossover.jar`. Without an engine checkout, `installMod` copies into `mods/` of `-Psc4j.install=<folder>`. It fails when the install does not exist.

### 1.5 Run

```powershell
..\sc4j\build\dev-install\launcher\bin\sc4j-launcher.bat --list
```

Result, with the SC:R mod installed too and StarCraft: Remastered found:

```text
Mods in <engine checkout>\build\dev-install\mods
READY   example              example.jar
READY   scr-crossover        scr-crossover.jar
READY   scr                  scr.jar
```

When the launcher does not find StarCraft: Remastered, both mods show `WARNING` with `value.required (gameFolder)` until the folder is set.

Open the launcher (`..\sc4j\build\dev-install\launcher\bin\sc4j-launcher.bat` or `..\sc4j\gradlew.bat -p ..\sc4j runDevLauncher`), choose "SC:R Crossover", check the folder and text language, and start. The first start asks for the permission to read the folder; "Always allow" keeps the answer.

## 2. How-to

### 2.1 Start your own clone

Goal: a repository `my-mod` that builds a clone with its own mod id.

1. Create the repository and add the SC:R mod as submodule `scr`:
   ```powershell
   git submodule add https://github.com/fogofwarlabs/sc4j-scr.git scr
   ```
2. Copy from SC:R Crossover: the Gradle wrapper, `settings.gradle`, `gradle.properties` and `build.gradle`. Copy `scr/scr-client/src/main/resources/sc4j-mod.json` into `overlay/scr-client/src/main/resources/`.
3. In `settings.gradle`, set `rootProject.name` to `my-mod`.
4. In `build.gradle`, keep the plugins `org.fogofwarlabs.sc4j.mod` and `org.fogofwarlabs.sc4j.scr.patch` and set `id` of `sc4jMod` to your mod id. Drop or rewrite the art and test parts.
5. Give your `sc4j-mod.json` your own id, name and description ([2.2](#22-set-the-mod-identity)).
6. Record the overlay once:
   ```powershell
   .\gradlew.bat acceptOverlay
   ```

Result: `overlay.lock` and `overlay-base/` exist, and `.\gradlew.bat jar` builds `build/libs/<mod id>.jar`.

Put your own classes into your own package (SC:R Crossover: `org.fogofwarlabs.sc4j.scrcrossover`). The clone keeps the SC:R package names (`org.fogofwarlabs.sc4j.scr...`); each mod runs in its own class loader. Your classes may use only what is open to mods: files, sockets and permissions go through the engine ([mod author guide](https://github.com/fogofwarlabs/sc4j/blob/main/docs/mod-guide.md)).

### 2.2 Set the mod identity

Goal: a mod id and name of your own, in `overlay/scr-client/src/main/resources/sc4j-mod.json`.

```json
  "id": "scr-crossover",
  "name": {"en": "SC:R Crossover", "ko": "SC:R Crossover"},
```

- Pick an unused id of lower case letters and digits, with single hyphens between them. It must equal `id` of `sc4jMod` in `build.gradle`.
- The mod id names the settings file, the storage folder and the log folder ([4.8](#48-files-of-the-mod-in-an-install)) and is part of the mod identity ([3.2](#32-identity)).
- Keep `entry` and `settings` of the SC:R mod. Leave out `version` and `engine`: the mod plugin writes them.
- The `license` line and the end of each `description` carry the art notation ([2.8](#28-ship-art-under-its-licence)).

Result: the launcher lists the jar under your id and name.

### 2.3 Set the LAN join version

Goal: LAN rooms of your clone and of the SC:R mod refuse each other's players.

1. Implement `ScrNetworkExtension` (package `org.fogofwarlabs.sc4j.scr.net.extension`) in `src/mod/java` and return the version from `findJoinVersion` (`ScrCrossoverNetworkExtension`):
   ```java
   public static final int JOIN_VERSION = 0xD005;

   @Override
   public @NotNull Integer findJoinVersion() {
       return JOIN_VERSION;
   }
   ```
2. Name the class in the service file `src/mod/resources/META-INF/services/org.fogofwarlabs.sc4j.scr.net.extension.ScrNetworkExtension`:
   ```text
   org.fogofwarlabs.sc4j.scrcrossover.ScrCrossoverNetworkExtension
   ```

- Without such an extension the clone uses the version `5`, as the SC:R mod and StarCraft: Remastered do. LAN games carry no mod id; a host refuses a join command with another lobby version (`LanLobby.JOIN_VERSION`).
- Pick your own 16-bit number. Clones with the same number see each other's games.
- Change it whenever the added units or their values change: replays and LAN games hold their ids and values.

Result: a host of either mod refuses a joiner of the other with the version refusal.

### 2.4 Change unit and weapon values

Goal: the Terran Marine costs 45 minerals and trains in 300 frames; the Gauss Rifle deals 7 damage.

1. Implement `ScrContentExtension` (package `org.fogofwarlabs.sc4j.scr.game.extension`) in `src/mod/java`. SC:R Crossover has one class per feature: `ScrCrossoverUnityChanExtension`, `ScrCrossoverMyriarchExtension` and `ScrCrossoverValueExtension`.
2. Write the values in `extendGameData(GameData game)` (`ScrCrossoverValueExtension`):
   ```java
   DatTable units = game.getUnits();

   units.set(UnitsDat.MINERAL_COST, ScrUnitIds.TERRAN_MARINE, MARINE_MINERAL_COST);
   units.set(UnitsDat.BUILD_TIME, ScrUnitIds.TERRAN_MARINE, MARINE_BUILD_TIME);

   game.getWeapons().set(WeaponsDat.DAMAGE_AMOUNT, ScrWeaponIds.GAUSS_RIFLE, GAUSS_RIFLE_DAMAGE);
   ```
3. Name the classes in the service file `src/mod/resources/META-INF/services/org.fogofwarlabs.sc4j.scr.game.extension.ScrContentExtension`, one per line. The order of the lines is the order of the calls and gives the added unit types their ids:
   ```text
   org.fogofwarlabs.sc4j.scrcrossover.ScrCrossoverUnityChanExtension
   org.fogofwarlabs.sc4j.scrcrossover.ScrCrossoverMyriarchExtension
   org.fogofwarlabs.sc4j.scrcrossover.ScrCrossoverValueExtension
   ```

The SC:R mod calls every `ScrContentExtension` the jar names:

| Method | When | Use |
|---|---|---|
| `extendInstalledData(GameData installed)` | once, after the installation's data is loaded, before any game is made from it | register added unit types, weapons and graphics; once the games' content is built, `GameData.getAddedUnitTypes()` refuses `add` with an `IllegalStateException` |
| `extendGameData(GameData game)` | once per game (live, replay or saved game), after the game copies the installed tables, before a Use Map Settings map applies its unit settings | values written here act like changed data files; such a map's own values replace them |

Result: every game of the clone has these values; every other value stays the installation's.

### 2.5 Add a unit with its own graphics

Goal: the Terran Unity-chan, trained at the Barracks, with its own frames and interface art (`ScrCrossoverUnityChanExtension`).

1. Register the unit from `extendInstalledData` with the extension API of `scr-data`: the unit types are in the package `org.fogofwarlabs.sc4j.scr.content`, the art of the jar (`ScrModGraphics`, `ScrModPortrait`, `ScrModSheetFrame`, `ScrModWireframe`) in `org.fogofwarlabs.sc4j.scr.data.resource` and `IscriptCode` in `org.fogofwarlabs.sc4j.scr.data.format.iscript`.
2. Start from a native type: `new ScrAddedUnitType.Builder(new UnitType(ID), NAME, ScrUnits.TERRAN_MARINE, units)`. The base type must be a trained unit without a subunit.
3. Set values with `setValue`: 50 hit points, 75 minerals, 25 gas, 360 frames, 1 supply.
4. Take parts of the installation by reference: the Terran Ghost's weapons and their sound, the Terran Medic's voice and death sound, the Marine's requirement (`setRequirementType`, a Barracks).
5. Take the Terran Goliath's size (`ScrCrossoverUnityChanExtension.SIZE_TYPE`): extents 16/16/15/15 and placement box 32 x 32 (`setValue`); on the sprite the 48 pixel selection circle and health bar width 34 (`ScrAddedSprite.Builder.setValue`), the circle 9 pixels below the sprite position (the art set's ground offset). Collision and pathing are a Goliath's; the size class stays the Marine's.
6. Add the button: `setTrainButton(new ScrAddedUnitType.TrainButton(ScrUnits.TERRAN_BARRACKS, 5, 'u', "Train Unity-chan"))` (Barracks position 5, hotkey U). Pick a position the producer's own buttons do not use: a native button shown at that position hides the added one.
7. Register the graphics ([2.7](#27-add-an-art-set), `ScrCrossoverUnitGraphics`), each entry referring to the one before: shadow image (`ScrAddedImage`), script (`ScrAddedScript` with `IscriptCode`), unit image, sprite (`ScrAddedSprite`) and flingy entry (`ScrAddedFlingy`, named by `UnitsDat.FLINGY_TYPE`).
8. Register the interface art from the jar: portrait (`ScrModPortrait.Builder(files, sdIdle, sdTalking).setHd2(..).setHd(..).setIdleChances(85, 5, 5, 5)`, `graphics.addPortrait`, `UnitsDat.PORTRAIT`), command icon (`ScrModSheetFrame`, `graphics.addCommandIcon`, `setCommandIcon`) and wireframe (`ScrModWireframe`, `graphics.addWireframe`, `setWireframe`). Without them a type shows those of its `PORTRAIT` value and of its wireframe type (`setWireframeType`).
9. Add the type: `installed.getAddedUnitTypes().add(unit.build())` returns its SC:R id.

The script that `ScrCrossoverUnitGraphics` makes:

- idle: a loop that first creates the shadow with `imgul`;
- walk: 4 pixels per frame;
- ground and air attack: at the first action frame, the weapon's own attack (`attackmelee` for melee, `attack` for a bullet); `ignorerest` is followed by the idle loop;
- death: the voice's death sound, then the last frame held;
- every animation ends in a loop or `end`;
- frames come from the jar through `ScrModGraphics.Builder(files, grpPath).setHdAnimation(..).setHd2Animation(..)`; frame numbers, play orders and waits come from the converted `animations.json`.

Result: Unity-chan has the SC:R id 233, the first added type (after the none id 228 and the trigger groups 229..232). In the game, build a Barracks and press U. Replays hold this id, so they play back only with the same jar.

Added units:

- cannot be based on a building or a subunit;
- can be produced by every player and are not addressed by saved games, EUD or map unit settings;
- are never built by computer players;
- can have their own weapon (`ScrAddedWeapon`) and requirement script (`ScrRequirementScript`, `setRequirementScript`), and be a building morph result ([2.6](#26-add-a-building-morph-with-its-own-weapon)).

### 2.6 Add a building morph with its own weapon

Goal: the Zerg Myriarch, a flying dragon a Hive morphs into, with a fire breath (`ScrCrossoverMyriarchExtension`, registered after Unity-chan, SC:R id 234).

1. Start from the Zerg Guardian (flyer, air elevation, voice, Zerg flyer upgrades) and mark the type as building morph result:
   ```java
   .setTrait(ScrUnitTypeView.TraitColumn.TRAITS, UnitTraitFlags.BUILDING_MORPH_RESULT)
   ```
2. Add the morph button at Hive position 9, hotkey M:
   ```java
   new ScrAddedUnitType.TrainButton(ScrUnits.ZERG_HIVE, 9, ScrAddedUnitType.ProductionAction.BUILDING_MORPH, 'm', text, Map.of("koKR", koreanText))
   ```
   Each `ScrAddedUnitType.TrainButton.Text` holds the enabled tooltip ("Mutate into Myriarch") and the disabled one ("Myriarch Requires:", "   Ultralisk Cavern", "   Defiler Mound").
3. Set the requirement script:
   ```java
   new ScrRequirementScript.Builder().requireProducer(ScrUnits.ZERG_HIVE).requireNotBusy().requireCompleted(ScrUnits.ZERG_ULTRALISK_CAVERN).requireCompleted(ScrUnits.ZERG_DEFILER_MOUND).build()
   ```
4. Set the values: 400 minerals and 400 gas (charged at the start), 2400 frames, 2000 hit points, armour 3, 8 supply, sight 10, extents 30/25/29/24, placement box 64 x 64, transport space 255.
5. Take the Guardian's flingy entry for the flight (top speed 640, acceleration 27, halt distance 7585, turn rate 20) and the Hive's selection circle and health bar width; the circle lies 16 pixels below the image position.
6. Register the fire breath weapon from the Firebat's Flame Thrower:
   ```java
   gameData.getAddedUnitTypes().addWeapon(new ScrAddedWeapon.Builder(type, flameThrower, weapons)...)
   ```
   It gets `weapons.dat` id 131 and hits air and ground targets: range 96, damage 12 + 1 per Zerg flyer attack upgrade, cooldown 30, splash radii 24/32/40.
7. Make the attack: at the action frame, `imgoluselo` creates the overlay of the `myriarch/fire` set at the mouth, and `attkshiftproj` launches projectiles 32, 72 and 112 pixels ahead. The attack goes on into the idle loop after `gotorepeatattk`, so the unit keeps hovering.

Result: when the morph completes, the Hive becomes the Myriarch and flies where the Hive stood. Its Larvae lose their parent, its creep recedes, and its supply and Hive count are gone. Cancelling the morph restores the Hive with a 3/4 refund.

### 2.7 Add an art set

Goal: frames and interface art for a unit or an overlay image, packed into the jar.

1. Put the folder `third-party/<set>/` into the repository: baked frames ([2.9](#29-bake-frames)), interface art, `NOTICE.txt` and `license/`. An overlay image (the Myriarch's fire breath) is a set inside its unit's folder, without shadow and interface art.
2. Add a `ScrCrossoverArtSet` constant with its name, SD canvas, ground offset, shadow offset, selection circle offset and baked quality ([4.5](#45-art-sets)).
3. Add its name to the set lists of `ArtConverterTest` and `CloneArtScenario`.
4. Register the unit with the set's jar paths (`getMainAnimation(quality)`, `getMainFrames()`, `getCommandIcon(quality)`, ...).
5. Convert and check:
   ```powershell
   .\gradlew.bat convertArt
   Get-ChildItem -Name build\converted-art\third-party\unity-chan\graphics
   ```

Result:

```text
animations.json
main-hd.anim
main-hd2.anim
sd-colors.png
sd-masks.png
shadow-hd.anim
shadow-hd2.anim
```

`jar` packs `graphics/`, `interface/` and `portrait/` of every set, with its `NOTICE.txt` and `license/`, under `third-party/<set>/`. The files are listed in [4.7](#47-converted-files).

A unit set with an overlay has `overlay-offsets.json`: per animation, frame and direction the overlay root (the Myriarch's mouth) in SD pixels from the image position. The registration passes it to `ScrAddedImage.Builder.setOverlayOffsets`; the attack's `imgoluselo` creates the overlay there.

### 2.8 Ship art under its licence

Goal: a jar that shows every notation its art licences require.

1. Check that the licence allows giving away mods and derived images.
2. Put the art with its licence files and `NOTICE.txt` into `third-party/<name>/`. `jar` packs `NOTICE.txt` and `license/` under `third-party/<name>/`.
3. Put the notation into the manifest's `license` line and the end of each `description`. SC:R Crossover:
   ```json
     "license": "Unity-chan: © Unity Technologies Japan/UCL, Unity-chan License 3.0. Rifle: Quaternius, CC0 1.0. Myriarch: DRAGO by OSCAR CREATIVO, CC BY 4.0.",
   ```
   Each `description` ends with "Unity-chan: © Unity Technologies Japan/UCL (Unity-chan License 3.0)." (and its Korean form).

Result: the launcher's mod details show the description and the `license` line. The Unity-chan License requires the notation to be shown with the work.

Unity-chan (`third-party/unity-chan/`):

| File | Contents | In the jar |
|---|---|---|
| `metadata.json` | description of the baked frames ([4.6](#46-baked-frame-format)) | no |
| `hd/<animation>/dDD_fFF*.png` | baked HD frames of `idle`, `walk`, `attack`, `death` | no |
| `NOTICE.txt` | notation "(c) Unity Technologies Japan/UCL", licence, derivation, rifle origin, "not official" | yes |
| `license/` | Unity-chan License 3.0 (English and Japanese PDF; the Japanese text prevails), notation rules (`03Indication of License_EN_UCL2.02.pdf`), logos, the rifle's notes (`THIRD-PARTY-GUN.txt`) and CC0 text | yes |

- The character art is (c) Unity Technologies Japan/UCL under the Unity-chan License 3.0, which binds everyone who receives the frames or a jar made from them. Keep `NOTICE.txt`, `license/` and the manifest notation, do not present the work as official, and read the terms in `license/` before publishing.
- The rifle is AssaultRifle2_1 of Quaternius's Ultimate Guns Pack, CC0 1.0.

Myriarch (`third-party/myriarch/`):

- Rendered from "DRAGO 3D MODEL FREE BY Oscar Creativo" by OSCAR CREATIVO (Sketchfab, CC BY 4.0), re-posed and animated by Fog of War Labs: `idle` 8 frames, `walk` 16, `attack` 10 (action frame 4), `death` 10, flown 1.41 m above the ground, 17 directions, plus portrait clips, wireframe strips and command icon. The fire breath (`fire/`, 6 frames with an emissive layer) is Fog of War Labs' own render and plays with the attack frames above the unit.
- CC BY 4.0 requires credit, a link to the licence and a note of changes, and passes on to anyone who receives the frames or the jar. `NOTICE.txt` (credit, changes, "not endorsed") and `license/CC-BY-4.0.txt` go into the jar under `third-party/myriarch/`; the manifest's `license` line names the credit. Keep all three when you publish a jar with these frames.

The repository and the jar hold rendered images only: no Unity-chan or DRAGO model, texture or animation, and no StarCraft: Remastered file.

### 2.9 Bake frames

Goal: frames of your own unit in the format the art converter reads.

The 3D models and bake tools are not in the repository; the build starts from the checked-in frames.

1. Render the animations `idle`, `walk`, `attack` and `death` in 17 directions at HD (4 pixels per SD pixel) or HD2 (2 pixels per SD pixel). SC:R Crossover: 160 or 80 pixels per meter, orthographic camera 42 degrees down.
2. Write the PNG layers per frame into `<quality>/<animation>/` ([4.6](#46-baked-frame-format)).
3. Write `metadata.json` with `"format": "sc4j-bake-intermediate 1"`.
4. Add the interface art per quality folder `sd`, `hd2`, `hd`.

Keep lighting data within the installed units' ranges: SC:R Crossover halves the normals' tilt, keeps specular at least 41 and depth below about 0.45. A model with a dark glossy base colour (the Myriarch) gets `_bright` = colour frame divided by the renderer's directional light (lambert of `_normal` times AO, at least 0.5), scaled by 0.88. Without `bright`, `normal`, `specular` and `ao_depth` the unit is drawn unlit in the lit HD mode.

Result: `.\gradlew.bat convertArt` converts the set.

### 2.10 Update to a new SC:R mod version

Goal: the clone built on a newer SC:R mod.

1. Move the submodule and build:
   ```powershell
   git submodule update --remote scr
   .\gradlew.bat build
   ```
2. When the SC:R mod changed a file under an overlay file, the build stops:
   ```text
   > The SC:R mod changed scr-client/src/main/resources/sc4j-mod.json after the overlay file was made from it: see overlayDiff, merge the change into the overlay file by hand, then run acceptOverlay.
   ```
3. Show the changes:
   ```powershell
   .\gradlew.bat overlayDiff
   ```
   It prints the SC:R mod's change (base then against base now) and yours (base then against your overlay file) as unified diffs.
4. Merge the change into your overlay file by hand, or keep yours.
5. Record the new base:
   ```powershell
   .\gradlew.bat acceptOverlay
   ```
6. Commit `scr` with `overlay/`, `overlay.lock` and `overlay-base/`.

Result: the build passes on the new SC:R mod.

The build also stops when an overlay file is not in the lock, when the lock names a missing overlay file, or when an overlay file lies outside `src/main` of a cloned module.

### 2.11 Test a unit

Goal: check an added unit in games of the clone.

```powershell
.\gradlew.bat integrationTest --tests org.fogofwarlabs.sc4j.scrcrossover.ScrCrossoverUnityChanExtensionTest -Psc4j.data=<folder>
.\gradlew.bat test --tests org.fogofwarlabs.sc4j.scrcrossover.convert.ArtConverterTest
```

| Test | Checks | Needs the installation |
|---|---|---|
| `ScrCrossoverUnityChanExtensionTest` | Unity-chan's registration; a replay that plays the same in two runs of the clone; walking, fighting and dying; computer players fighting it; every command while it walks and fights | yes |
| `ScrCrossoverMyriarchExtensionTest` | the morph, the flight and the fire breath in a live game; the morph in a LAN game of two clones that stays in sync | yes |
| `ScrCrossoverArtFilesTest` | the SD frames of every set | yes |
| `ArtConverterTest` | the converted files of every set against its baked frames and metadata | no |

## 3. Concepts

### 3.1 The overlay

A file under `overlay/<module>/src/main/...` replaces the cloned file of the same path, or is added. Only `src/main` of the cloned modules can be overlaid.

Every overlay file stops your build when the SC:R mod changes the file under it ([2.10](#210-update-to-a-new-scr-mod-version)). Prefer, in this order:

1. replacing a small resource the SC:R mod reads (the manifest);
2. your own classes and resources in `src/mod`, called through the SC:R mod's extension points;
3. replacing an SC:R mod source.

SC:R Crossover replaces the manifest and adds three content extensions and a network extension. All extension points: [Extension points of the SC:R mod](https://github.com/fogofwarlabs/sc4j-scr/blob/main/docs/extension-points.md).

### 3.2 Identity

The runtime computes a mod identity from the engine API version, the mod id and version, the jar content and the identity data the mod adds (the SC:R mod adds the StarCraft: Remastered build version). Only players with the same identity play together.

- Beacon.Link: the clone lists no SC:R mod rooms; joining one is refused with "The host runs another mod."
- LAN: refused through the join version of the network extension ([2.3](#23-set-the-lan-join-version)).
- Replays and saved games stay in the clone's storage folder.

Every change to the jar is a new identity: players need exactly the same jar.

### 3.3 SD frames are made when the mod reads them

SD frames hold indices of the installation's tileset palettes, which the jar does not hold. `ScrCrossoverArtFiles` makes `main.grp` and `shadow.grp` of each set on every read, from the true colour SD images and the installed tileset palettes, and keeps no bytes:

- a pixel with alpha 128 or more is drawn;
- where the team mask is 128 or more, it gets a team colour index 8..15 by brightness;
- other pixels get the nearest of the indices 16..247 that hold the same colour in every tileset palette;
- where the shadow mask is 128 or more, a shadow pixel is set.

The same installation always gives the same frames.

## 4. Reference

### 4.1 Repository layout

| Path | Contents |
|---|---|
| `scr/` | the SC:R mod, git submodule of [sc4j-scr](https://github.com/fogofwarlabs/sc4j-scr) |
| `overlay/` | files that replace or add to the cloned sources (`overlay/<module>/src/main/...`) |
| `overlay.lock`, `overlay-base/` | SHA-256 and copy of each SC:R mod file an overlay file is based on |
| `src/convert` | art converter (build time only) |
| `src/mod` | the mod's own classes and resources |
| `src/test` | tests; they read the built jars |
| `third-party/` | art sets of the added units with their licence files |

### 4.2 Gradle tasks

`cloneScrMod`, `overlayDiff` and `acceptOverlay` come from the Gradle plugin `org.fogofwarlabs.sc4j.scr.patch` of the SC:R mod (`scr/build-logic`).

| Task | What it does |
|---|---|
| `cloneScrMod` | checks `overlay.lock`, copies `src/main` of every SC:R mod module into `build/clone`, then `overlay/` over it; reruns when an SC:R source, an overlay file or the lock changes |
| `overlayDiff` | prints, for each overlay file whose SC:R mod file changed, the SC:R mod's change and the overlay's change |
| `acceptOverlay` | records the current SC:R mod files in `overlay.lock` and `overlay-base/` |
| `convertArt` | converts the art sets of `third-party/` into `build/converted-art` |
| `jar` | builds `build/libs/scr-crossover.jar` |
| `test` | runs the tests without the installation |
| `integrationTest` | runs the tests that need the installation (`-Psc4j.data=<folder>`) |
| `installMod` | copies the jar into `mods/` of the engine checkout's development install, else of `-Psc4j.install=<folder>`; fails when the install does not exist |
| `run` | runs the jar in the engine runtime with that install's user data (`--args` passes runtime options) |

### 4.3 The build file

| Part of `build.gradle` | What it does |
|---|---|
| plugin `org.fogofwarlabs.sc4j.mod` | the mod API, which the runtime provides, and the tasks `jar`, `installMod` and `run` |
| plugin `org.fogofwarlabs.sc4j.scr.patch` | the source set `mod` (`src/mod` and the clone in `build/clone`), the third-party libraries and compiler arguments of the SC:R mod, the clone and overlay tasks, and `integrationTest`; `engineModule` and `scrModule` name the modules of the engine and the SC:R mod |
| source set `convert` | the art converter `ArtConverter`; build time only |
| task `crossoverClasses` | copies the mod's own classes without the clone, for the art converter and the tests |
| task `jar` | packs `mod`, the converted art and each art set's `NOTICE.txt` and `license/` into `build/libs/scr-crossover.jar` |
| tests | `src/test`; they read the built jars |

### 4.4 `overlay.lock`

One `<hash>  <path>` line per overlay file, in path order; lines starting with `#` are comments. The hash is the SHA-256 of the SC:R mod file the overlay file is based on, line endings not counted, or `added` for a file the SC:R mod does not have. `overlay-base/` holds copies of those files. `acceptOverlay` writes both.

SC:R Crossover's lock:

```text
<SHA-256 of the SC:R mod's sc4j-mod.json>  scr-client/src/main/resources/sc4j-mod.json
```

### 4.5 Art sets

| Set | Unit | SD canvas | Ground offset | Shadow offset | Selection circle offset | Baked at | Frame files |
|---|---|---|---|---|---|---|---|
| `unity-chan` | Unity-chan | 128 | 9 | 0 | 9 | HD (160 pixels per meter) | `main-hd.anim`, `main-hd2.anim` and the shadow's |
| `myriarch` | Myriarch | 252 | 42 | 42 | 16 | HD2 (80 pixels per meter) | `main-hd2.anim` and the shadow's; HD draws them too |
| `myriarch/fire` | fire breath (overlay) | 252 | 0 | - | - | HD2 | `main-hd2.anim` |

- SD canvas: the side of every frame's canvas in SD pixels, at most 255, a multiple of 4.
- Ground offset: SD pixels from the image position down to the frames' pivot.
- Shadow offset: SD pixels from the image position down to the shadow image; 42 for flyers, as `imgul` shadow `0 42` of the native air units.
- Selection circle offset: SD pixels from the image position down to the selection circle.
- Baking a large unit at HD2 makes its frame files a quarter of the HD size; the renderer draws them at the same size in HD.
- A frame file has the `emissive` layer only when a baked frame has one.

### 4.6 Baked frame format

`metadata.json`:

| Field | Value |
|---|---|
| `format` | `"sc4j-bake-intermediate 1"` |
| `quality` | `"hd"` or `"hd2"` |
| `directions` | `{"count": 17}` |
| `animations` | one object per animation, in frame set order |

Each animation has `frameCount`, `frameSize` `{"<quality>": [width, height]}`, `pivot` `{"<quality>": [x, y]}`, `playOrder`, `durationMs` (one per frame), `loop`, `holdLastFrame`, `emissiveFrames` and `actionFrames`. Other fields are ignored.

- The pivot is the ground point from the frame's top-left corner. Size and pivot are multiples of 4 at HD and of 2 at HD2, the same for all frames and layers of an animation.
- The script expects the animations `idle`, `walk`, `attack` and `death` and attacks at the first action frame.

PNGs in `<quality>/<animation>/`, 17 directions `DD` (`00` north, `08` east, `16` south, clockwise in 11.25 degree steps; directions 17..31 are mirrored), per frame `FF`:

| File | Contents |
|---|---|
| `dDD_fFF.png` | colour (RGBA, straight alpha) |
| `_mask` | team colour (255 = full) |
| `_shadow` | black with alpha |
| `_bright` | unlit albedo, for the lit HD mode |
| `_normal` | x in red, y in alpha (0..255 for -1..1), +x right, +y up |
| `_specular` | RGB or gray |
| `_ao_depth` | AO in green, height in alpha |
| `_emissive` | only for `emissiveFrames` |

Unread channels may be 0.

Interface art, per quality folder `sd`, `hd2`, `hd` (sides are multiples of 4):

| File | Contents | SD | HD2 | HD |
|---|---|---|---|---|
| `portrait/<quality>/Fid00..03.webm`, `Tlk00..02.webm` | idle and talking clips, WebM VP9, 10 fps | 60 x 56 | 224 x 240 | 448 x 480 |
| `wireframe/<quality>/wirefram.png` | square cells: 0..3 damage part masks, 4 and 5 shield outlines | 384 x 64 | 1024 x 128 | 2048 x 256 |
| `wireframe/sd/grpwire.png`, `tranwire.png` | group and transport wireframes | 192 x 32 | - | - |
| `icon/<quality>/cmdicon.png` | command icon, gray | 32 | 64 | 128 |

### 4.7 Converted files

`ArtConverter` (`src/convert/java`) writes each set into `build/converted-art/third-party/<set>/`:

| File | Contents |
|---|---|
| `graphics/main-hd.anim`, `main-hd2.anim` | one frame per direction and frame (Unity-chan 425); layers `diffuse`, `bright`, `teamcolor`, `emissive`, `normal`, `specular`, `ao_depth`, DXT5 |
| `graphics/shadow-hd.anim`, `shadow-hd2.anim` | the shadow image (black, baked alpha doubled) |
| `graphics/sd-colors.png`, `sd-masks.png` | true colour SD frames, one canvas per frame, and their team colour (red) and shadow (green) masks |
| `graphics/animations.json` | per animation first frame set, frame count, play order, waits in game frames (duration / 42 ms, at least 1), loop, hold and action frames |
| `graphics/overlay-offsets.json` | the overlay offsets, for a set that has them |
| `interface/cmdicon-<quality>.dds.grp`, `wirefram-<quality>.dds.grp`, `grpwire-sd.dds.grp`, `tranwire-sd.dds.grp` | one-frame DXT5 sheets in the format of the installed `cmdicons.dds.grp` and `wirefram.dds.grp`, texture scale (1, 2, 4) in the version word |
| `portrait/<quality>/` | the clips, unchanged |

- Frame files are written for the baked quality and every lower HD quality: a set baked at HD2 gets only `-hd2` files.
- Each layer is an atlas 2048 HD texels wide (1024 at HD2), doubled in width whenever it would exceed 16384 texels high.
- `normal` keeps red and alpha, `ao_depth` green and alpha.
- The team colour area of `diffuse` and `bright` becomes light gray by brightness.
- Frames are cropped and placed on the set's SD canvas, the ground point the ground offset below the unit position.

### 4.8 Files of the mod in an install

| Path | Contents |
|---|---|
| `userdata/shared-settings.json` | the StarCraft: Remastered folder setting `gameFolder`, which both mods share (`"shared": "starcraft-remastered"`) |
| `userdata/permissions.json` | what the user always allows, per mod: the clone asks for itself |
| `userdata/mods/scr-crossover/settings.json` | the clone's own pre-run settings, such as the text language |
| `userdata/mods/scr-crossover/` | the clone's storage folder |
| `userdata/logs/scr-crossover/` | the clone's logs |

The launcher looks for StarCraft: Remastered where the system usually has it.
