# SC:R 복제 모드 가이드

[English](scr-crossover.md) | **한국어**

복제 모드는 SC:R 모드로 만든 자신의 모드입니다. SC:R 모드 소스에서 파일 몇 개를 바꾸고 자기 클래스를 더해 jar 하나로 빌드합니다. SC:R Crossover(이 저장소, 모드 id `scr-crossover`)가 처음부터 끝까지 예시입니다. 처음부터 만드는 모드, 모드 API, 결정성, 네트워크 게임은 [SC4J 모드 제작 가이드](https://github.com/fogofwarlabs/sc4j/blob/main/docs/mod-guide.ko.md)와 [SC4J 엔진 API 정책](https://github.com/fogofwarlabs/sc4j/blob/main/docs/api-policy.ko.md)에 있습니다. SC:R 모드의 확장 지점과 복제 모드용 Gradle 플러그인은 [SC:R 모드의 확장 지점](https://github.com/fogofwarlabs/sc4j-scr/blob/main/docs/extension-points.ko.md)에 있습니다.

복제 모드는:

- SC:R 모드 소스(`scr/scr-data` ... `scr/scr-client`의 `src/main`)를 자신의 변경과 함께 `scr-crossover.jar` 같은 jar 하나로 빌드합니다.
- 자기 모드 id, 설정, 저장 폴더, 로그를 가진 별도 모드이며, SC:R 모드 플레이어와 게임을 함께하지 않습니다([3.2](#32-정체성)).
- 스타크래프트: 리마스터 파일을 담지 않습니다. 게임 데이터는 사용자의 설치본에서 읽습니다. 설치본의 파일을 jar나 저장소에 넣지 않습니다.

필요한 것: 서브모듈 `scr`와 함께 받은 이 저장소, JDK 25, 플레이하려면 스타크래프트: 리마스터 설치본. 명령은 저장소 루트의 PowerShell에서 실행합니다(Linux와 macOS에서는 `./gradlew`).

1. [시작하기](#1-시작하기)
2. [사례](#2-사례)
3. [개념](#3-개념)
4. [참조](#4-참조)

## 1. 시작하기

아래 단계는 SC:R Crossover를 빌드하고 엔진 개발용 설치본의 런처에서 시작합니다.

### 1.1 저장소 받기

```powershell
git clone --recurse-submodules https://github.com/fogofwarlabs/sc4j-scr-crossover.git
cd sc4j-scr-crossover
```

결과: `scr/`에 SC:R 모드가 있는 저장소.

### 1.2 SC:R 모드 복제

`cloneScrMod`는 오버레이를 `overlay.lock`과 대조하고, `scr/mod.properties`의 `modules`에 있는 모듈마다 `scr/<module>/src/main`을 `build/clone/<module>/src/main`에 복사한 뒤, 그 위에 `overlay/`를 복사합니다.

```powershell
.\gradlew.bat cloneScrMod
Select-String -Path build\clone\scr-client\src\main\resources\sc4j-mod.json -Pattern '"id"'
```

결과:

```text
build\clone\scr-client\src\main\resources\sc4j-mod.json:3:  "id": "scr-crossover",
```

### 1.3 빌드

```powershell
.\gradlew.bat jar
.\gradlew.bat test
```

결과: `build/libs/scr-crossover.jar`. `jar`는 먼저 `cloneScrMod`와 `convertArt`를 실행합니다. `test`가 확인하는 것:

- jar와 `scr.jar` 비교: 오버레이 파일, 자체 클래스, 서비스 파일, `third-party/`만 다름.
- 그림 변환.
- 복제 모드와 SC:R 모드 사이의 LAN과 Beacon.Link 참가 거부.
- 한 설치본 안의 두 모드: 스타크래프트: 리마스터 폴더 하나, 따로인 설정, 저장 폴더, 로그.

설치본이 필요한 테스트는 `integrationTest`와 `-Psc4j.data=<폴더>`로 실행합니다.

### 1.4 설치

모드는 jar를 SC4J 설치본의 `mods/`에 넣어 설치합니다. 그곳에 `scr.jar`는 필요 없습니다. 엔진 체크아웃이 `../sc4j`에 있으면:

```powershell
..\sc4j\gradlew.bat -p ..\sc4j devInstall
.\gradlew.bat installMod
```

결과: `../sc4j/build/dev-install/mods/scr-crossover.jar`. 엔진 체크아웃이 없으면 `installMod`는 `-Psc4j.install=<폴더>`의 `mods/`에 복사합니다. 설치본이 없으면 실패합니다.

### 1.5 실행

```powershell
..\sc4j\build\dev-install\launcher\bin\sc4j-launcher.bat --list
```

SC:R 모드도 설치되어 있고 스타크래프트: 리마스터를 찾았을 때의 결과:

```text
Mods in <엔진 체크아웃>\build\dev-install\mods
READY   example              example.jar
READY   scr-crossover        scr-crossover.jar
READY   scr                  scr.jar
```

런처가 스타크래프트: 리마스터를 찾지 못하면 폴더를 설정할 때까지 두 모드 모두 `value.required (gameFolder)`와 함께 `WARNING`입니다.

런처를 열고(`..\sc4j\build\dev-install\launcher\bin\sc4j-launcher.bat` 또는 `..\sc4j\gradlew.bat -p ..\sc4j runDevLauncher`) "SC:R Crossover"를 골라 폴더와 텍스트 언어를 확인하고 시작합니다. 처음 시작할 때 그 폴더를 읽을 권한을 묻고, "항상 허용"을 고르면 대답이 유지됩니다.

## 2. 사례

### 2.1 자신의 복제 모드 시작하기

목표: 자기 모드 id를 가진 복제 모드를 빌드하는 저장소 `my-mod`.

1. 저장소를 만들고 SC:R 모드를 서브모듈 `scr`로 추가합니다.
   ```powershell
   git submodule add https://github.com/fogofwarlabs/sc4j-scr.git scr
   ```
2. SC:R Crossover에서 Gradle 래퍼, `settings.gradle`, `gradle.properties`, `build.gradle`을 복사합니다. `scr/scr-client/src/main/resources/sc4j-mod.json`을 `overlay/scr-client/src/main/resources/`에 복사합니다.
3. `settings.gradle`에서 `rootProject.name`을 `my-mod`로 바꿉니다.
4. `build.gradle`에서 플러그인 `org.fogofwarlabs.sc4j.mod`와 `org.fogofwarlabs.sc4j.scr.patch`는 그대로 두고 `sc4jMod`의 `id`를 자기 모드 id로 바꿉니다. 그림과 테스트 부분은 빼거나 다시 씁니다.
5. `sc4j-mod.json`에 자기 id, 이름, 설명을 씁니다([2.2](#22-모드-정체성-정하기)).
6. 오버레이를 한 번 기록합니다.
   ```powershell
   .\gradlew.bat acceptOverlay
   ```

결과: `overlay.lock`과 `overlay-base/`가 생기고, `.\gradlew.bat jar`가 `build/libs/<모드 id>.jar`를 빌드합니다.

자기 클래스는 자기 패키지에 둡니다(SC:R Crossover: `org.fogofwarlabs.sc4j.scrcrossover`). 복제본은 SC:R 패키지 이름(`org.fogofwarlabs.sc4j.scr...`)을 유지하며, 모드마다 자체 클래스 로더에서 실행됩니다. 자기 클래스는 모드에 열린 것만 쓸 수 있습니다: 파일, 소켓, 권한은 엔진을 거칩니다([모드 제작 가이드](https://github.com/fogofwarlabs/sc4j/blob/main/docs/mod-guide.ko.md)).

### 2.2 모드 정체성 정하기

목표: `overlay/scr-client/src/main/resources/sc4j-mod.json`에 자기 모드 id와 이름.

```json
  "id": "scr-crossover",
  "name": {"en": "SC:R Crossover", "ko": "SC:R Crossover"},
```

- 다른 모드가 쓰지 않는 id를 고릅니다. 소문자와 숫자로 쓰고, 그 사이에 하이픈을 하나씩 둘 수 있습니다. `build.gradle`의 `sc4jMod`의 `id`와 같아야 합니다.
- 모드 id는 설정 파일, 저장 폴더, 로그 폴더의 이름이 되며([4.8](#48-설치본-안의-모드-파일)) 모드 정체성의 일부입니다([3.2](#32-정체성)).
- `entry`와 `settings`는 SC:R 모드의 것을 유지합니다. `version`과 `engine`은 쓰지 않습니다. 모드 플러그인이 씁니다.
- `license` 줄과 각 `description`의 끝에는 그림 표기가 들어갑니다([2.8](#28-그림을-라이선스에-맞게-배포)).

결과: 런처가 jar를 자기 id와 이름으로 보여 줍니다.

### 2.3 LAN 참가 버전 정하기

목표: 복제 모드와 SC:R 모드의 LAN 방이 서로의 플레이어를 거부합니다.

1. `src/mod/java`에 `ScrNetworkExtension`(`org.fogofwarlabs.sc4j.scr.net.extension` 패키지)을 구현하고 `findJoinVersion`에서 버전을 반환합니다(`ScrCrossoverNetworkExtension`).
   ```java
   public static final int JOIN_VERSION = 0xD005;

   @Override
   public @NotNull Integer findJoinVersion() {
       return JOIN_VERSION;
   }
   ```
2. 서비스 파일 `src/mod/resources/META-INF/services/org.fogofwarlabs.sc4j.scr.net.extension.ScrNetworkExtension`에 클래스를 적습니다.
   ```text
   org.fogofwarlabs.sc4j.scrcrossover.ScrCrossoverNetworkExtension
   ```

- 이런 확장이 없으면 복제 모드는 SC:R 모드와 스타크래프트: 리마스터처럼 버전 `5`를 씁니다. LAN 게임에는 모드 id가 없으며, 호스트는 다른 로비 버전의 참가 커맨드를 거부합니다(`LanLobby.JOIN_VERSION`).
- 자신의 16비트 수를 고릅니다. 같은 수를 고른 복제 모드끼리는 서로의 게임을 봅니다.
- 추가 유닛이나 그 값이 바뀔 때마다 바꿉니다. 리플레이와 LAN 게임에는 그 id와 값이 들어 있습니다.

결과: 어느 쪽 모드의 호스트든 다른 모드의 참가자를 버전 거부로 거부합니다.

### 2.4 유닛과 무기 값 바꾸기

목표: Terran Marine은 미네랄 45에 300프레임 동안 훈련하고, Gauss Rifle은 피해 7을 줍니다.

1. `src/mod/java`에 `ScrContentExtension`(`org.fogofwarlabs.sc4j.scr.game.extension` 패키지)을 구현합니다. SC:R Crossover는 기능마다 클래스 하나를 둡니다: `ScrCrossoverUnityChanExtension`, `ScrCrossoverMyriarchExtension`, `ScrCrossoverValueExtension`.
2. `extendGameData(GameData game)`에서 값을 씁니다(`ScrCrossoverValueExtension`).
   ```java
   DatTable units = game.getUnits();

   units.set(UnitsDat.MINERAL_COST, ScrUnitIds.TERRAN_MARINE, MARINE_MINERAL_COST);
   units.set(UnitsDat.BUILD_TIME, ScrUnitIds.TERRAN_MARINE, MARINE_BUILD_TIME);

   game.getWeapons().set(WeaponsDat.DAMAGE_AMOUNT, ScrWeaponIds.GAUSS_RIFLE, GAUSS_RIFLE_DAMAGE);
   ```
3. 서비스 파일 `src/mod/resources/META-INF/services/org.fogofwarlabs.sc4j.scr.game.extension.ScrContentExtension`에 클래스를 한 줄에 하나씩 적습니다. 줄 순서가 호출 순서이고, 추가 유닛 타입의 id도 이 순서로 정해집니다.
   ```text
   org.fogofwarlabs.sc4j.scrcrossover.ScrCrossoverUnityChanExtension
   org.fogofwarlabs.sc4j.scrcrossover.ScrCrossoverMyriarchExtension
   org.fogofwarlabs.sc4j.scrcrossover.ScrCrossoverValueExtension
   ```

SC:R 모드는 jar가 밝힌 `ScrContentExtension`을 모두 호출합니다.

| 메서드 | 시점 | 쓰임 |
|---|---|---|
| `extendInstalledData(GameData installed)` | 설치본 데이터를 불러온 뒤, 거기서 게임을 만들기 전에 한 번 | 추가 유닛 타입, 무기, 그래픽 등록. 게임의 콘텐츠를 만든 뒤에는 `GameData.getAddedUnitTypes()`가 `add`를 `IllegalStateException`으로 거부 |
| `extendGameData(GameData game)` | 게임(라이브, 리플레이, 저장된 게임)마다 한 번, 게임이 설치본 테이블을 복사한 뒤 Use Map Settings 맵이 유닛 설정을 적용하기 전 | 여기서 쓴 값은 데이터 파일을 바꾼 것처럼 동작. 그런 맵 자체의 값이 이를 대신함 |

결과: 복제 모드의 모든 게임에 이 값이 들어갑니다. 다른 값은 모두 설치본의 것입니다.

### 2.5 자체 그래픽을 가진 유닛 추가

목표: Barracks에서 훈련하고 자체 프레임과 인터페이스 그림을 가진 Terran Unity-chan(`ScrCrossoverUnityChanExtension`).

1. `extendInstalledData`에서 `scr-data`의 확장 API로 유닛을 등록합니다. 유닛 타입은 `org.fogofwarlabs.sc4j.scr.content` 패키지에, jar의 그림(`ScrModGraphics`, `ScrModPortrait`, `ScrModSheetFrame`, `ScrModWireframe`)은 `org.fogofwarlabs.sc4j.scr.data.resource`에, `IscriptCode`는 `org.fogofwarlabs.sc4j.scr.data.format.iscript`에 있습니다.
2. 원본 타입에서 시작합니다: `new ScrAddedUnitType.Builder(new UnitType(ID), NAME, ScrUnits.TERRAN_MARINE, units)`. 기반 타입은 하위 유닛이 없는 훈련 유닛이어야 합니다.
3. `setValue`로 값을 정합니다: 체력 50, 미네랄 75, 가스 25, 360프레임, 보급 1.
4. 설치본의 부분을 참조로 씁니다: Terran Ghost의 무기와 그 소리, Terran Medic의 목소리와 죽음 소리, Marine의 요구 조건(`setRequirementType`, Barracks).
5. Terran Goliath의 크기를 씁니다(`ScrCrossoverUnityChanExtension.SIZE_TYPE`): 범위 16/16/15/15와 배치 상자 32 x 32(`setValue`), 스프라이트의 48픽셀 선택 원과 체력 막대 너비 34(`ScrAddedSprite.Builder.setValue`). 원은 스프라이트 위치보다 9픽셀 아래(그림 세트의 지면 오프셋)입니다. 충돌과 경로 탐색은 Goliath의 것이고, 크기 분류는 Marine의 것입니다.
6. 버튼을 더합니다: `setTrainButton(new ScrAddedUnitType.TrainButton(ScrUnits.TERRAN_BARRACKS, 5, 'u', "Train Unity-chan"))`(Barracks 위치 5, 단축키 U). 생산 건물 자신의 버튼이 쓰지 않는 위치를 고릅니다. 그 위치에 원래 버튼이 보이면 추가 버튼은 가려집니다.
7. 그래픽을 등록합니다([2.7](#27-그림-세트-추가), `ScrCrossoverUnitGraphics`). 각 항목은 앞의 것을 참조합니다: 그림자 이미지(`ScrAddedImage`), 스크립트(`IscriptCode`를 쓰는 `ScrAddedScript`), 유닛 이미지, 스프라이트(`ScrAddedSprite`), flingy 항목(`ScrAddedFlingy`, `UnitsDat.FLINGY_TYPE`).
8. jar의 인터페이스 그림을 등록합니다: 초상화(`ScrModPortrait.Builder(files, sdIdle, sdTalking).setHd2(..).setHd(..).setIdleChances(85, 5, 5, 5)`, `graphics.addPortrait`, `UnitsDat.PORTRAIT`), 커맨드 아이콘(`ScrModSheetFrame`, `graphics.addCommandIcon`, `setCommandIcon`), 와이어프레임(`ScrModWireframe`, `graphics.addWireframe`, `setWireframe`). 없으면 `PORTRAIT` 값과 와이어프레임 타입(`setWireframeType`)의 것을 보여 줍니다.
9. 타입을 더합니다: `installed.getAddedUnitTypes().add(unit.build())`가 SC:R id를 반환합니다.

`ScrCrossoverUnitGraphics`가 만드는 스크립트:

- 대기: 먼저 `imgul`로 그림자를 만드는 루프.
- 걷기: 프레임마다 4픽셀.
- 지상과 공중 공격: 첫 동작 프레임에서 무기 자체의 공격(근접은 `attackmelee`, 탄은 `attack`). `ignorerest` 다음에 대기 루프가 옵니다.
- 죽음: 목소리의 죽음 소리, 그다음 마지막 프레임 유지.
- 모든 애니메이션은 루프나 `end`로 끝납니다.
- 프레임은 `ScrModGraphics.Builder(files, grpPath).setHdAnimation(..).setHd2Animation(..)`로 jar에서 가져오고, 프레임 번호, 재생 순서, 대기는 변환된 `animations.json`에서 읽습니다.

결과: Unity-chan은 SC:R id 233, 첫 추가 타입입니다(none id 228과 트리거 그룹 229..232 다음). 게임에서는 Barracks를 지어 U를 누릅니다. 리플레이에는 이 id가 있으므로 같은 jar에서만 재생됩니다.

추가 유닛은:

- 건물이나 하위 유닛을 기반으로 할 수 없습니다.
- 모든 플레이어가 생산할 수 있으며, 저장된 게임, EUD, 맵 유닛 설정이 다루지 않습니다.
- 컴퓨터 플레이어가 만들지 않습니다.
- 자체 무기(`ScrAddedWeapon`)와 요구 조건 스크립트(`ScrRequirementScript`, `setRequirementScript`)를 가질 수 있고, 건물 변태의 결과가 될 수 있습니다([2.6](#26-자체-무기를-가진-건물-변태-추가)).

### 2.6 자체 무기를 가진 건물 변태 추가

목표: Hive가 변태하는 비행 용 Zerg Myriarch와 그 불 뿜기(`ScrCrossoverMyriarchExtension`, Unity-chan 다음에 등록, SC:R id 234).

1. Zerg Guardian(비행, 공중 고도, 목소리, Zerg 비행 유닛 업그레이드)에서 시작하고, 타입을 건물 변태 결과로 표시합니다.
   ```java
   .setTrait(ScrUnitTypeView.TraitColumn.TRAITS, UnitTraitFlags.BUILDING_MORPH_RESULT)
   ```
2. Hive 위치 9, 단축키 M에 변태 버튼을 더합니다.
   ```java
   new ScrAddedUnitType.TrainButton(ScrUnits.ZERG_HIVE, 9, ScrAddedUnitType.ProductionAction.BUILDING_MORPH, 'm', text, Map.of("koKR", koreanText))
   ```
   각 `ScrAddedUnitType.TrainButton.Text`에는 사용 가능 툴팁("Mutate into Myriarch")과 사용 불가 툴팁("Myriarch Requires:", "   Ultralisk Cavern", "   Defiler Mound")이 있습니다.
3. 요구 조건 스크립트를 정합니다.
   ```java
   new ScrRequirementScript.Builder().requireProducer(ScrUnits.ZERG_HIVE).requireNotBusy().requireCompleted(ScrUnits.ZERG_ULTRALISK_CAVERN).requireCompleted(ScrUnits.ZERG_DEFILER_MOUND).build()
   ```
4. 값을 정합니다: 미네랄 400과 가스 400(시작할 때 차감), 2400프레임, 체력 2000, 방어력 3, 보급 8, 시야 10, 범위 30/25/29/24, 배치 상자 64 x 64, 수송 공간 255.
5. 비행에는 Guardian의 flingy 항목(최고 속도 640, 가속도 27, 정지 거리 7585, 회전 속도 20)을, 선택 원과 체력 막대 너비에는 Hive의 것을 씁니다. 원은 이미지 위치보다 16픽셀 아래입니다.
6. Firebat의 Flame Thrower에서 불 뿜기 무기를 등록합니다.
   ```java
   gameData.getAddedUnitTypes().addWeapon(new ScrAddedWeapon.Builder(type, flameThrower, weapons)...)
   ```
   `weapons.dat` id 131을 받고 공중과 지상 대상을 칩니다: 사거리 96, 피해 12 + Zerg 비행 유닛 공격 업그레이드당 1, 재사용 대기 30, 스플래시 반경 24/32/40.
7. 공격을 만듭니다: 동작 프레임에서 `imgoluselo`가 입 위치에 `myriarch/fire` 세트의 오버레이를 만들고, `attkshiftproj`가 앞쪽 32, 72, 112픽셀에 투사체를 발사합니다. 공격은 `gotorepeatattk` 뒤에 대기 루프로 이어지므로 유닛은 계속 떠 있습니다.

결과: 변태가 끝나면 Hive가 Myriarch가 되어 Hive가 서 있던 곳에서 납니다. Larva는 부모를 잃고, 점막은 물러나며, Hive의 보급과 Hive 수량은 사라집니다. 변태를 취소하면 Hive가 돌아오고 4분의 3을 환불합니다.

### 2.7 그림 세트 추가

목표: 유닛이나 오버레이 이미지의 프레임과 인터페이스 그림을 jar에 담습니다.

1. 저장소에 폴더 `third-party/<set>/`를 넣습니다: 베이크된 프레임([2.9](#29-프레임-베이크)), 인터페이스 그림, `NOTICE.txt`, `license/`. 오버레이 이미지(Myriarch의 불 뿜기)는 유닛 폴더 안의, 그림자와 인터페이스 그림이 없는 세트입니다.
2. 이름, SD 캔버스, 지면 오프셋, 그림자 오프셋, 선택 원 오프셋, 베이크 품질을 가진 `ScrCrossoverArtSet` 상수를 더합니다([4.5](#45-그림-세트)).
3. `ArtConverterTest`와 `CloneArtScenario`의 세트 목록에 이름을 더합니다.
4. 세트의 jar 경로(`getMainAnimation(quality)`, `getMainFrames()`, `getCommandIcon(quality)` 등)로 유닛을 등록합니다.
5. 변환하고 확인합니다.
   ```powershell
   .\gradlew.bat convertArt
   Get-ChildItem -Name build\converted-art\third-party\unity-chan\graphics
   ```

결과:

```text
animations.json
main-hd.anim
main-hd2.anim
sd-colors.png
sd-masks.png
shadow-hd.anim
shadow-hd2.anim
```

`jar`는 세트마다 `graphics/`, `interface/`, `portrait/`를 `NOTICE.txt`, `license/`와 함께 `third-party/<set>/` 아래에 묶습니다. 파일 목록은 [4.7](#47-변환된-파일)에 있습니다.

오버레이가 있는 유닛 세트에는 `overlay-offsets.json`이 있습니다. 애니메이션, 프레임, 방향마다 오버레이 기준점(Myriarch의 입)을 이미지 위치로부터의 SD 픽셀로 적은 것입니다. 등록이 이를 `ScrAddedImage.Builder.setOverlayOffsets`에 넘기고, 공격의 `imgoluselo`가 그곳에 오버레이를 만듭니다.

### 2.8 그림을 라이선스에 맞게 배포

목표: 그림 라이선스가 요구하는 표기를 모두 보여 주는 jar.

1. 라이선스가 모드와 파생 이미지의 배포를 허용하는지 확인합니다.
2. 그림을 라이선스 파일, `NOTICE.txt`와 함께 `third-party/<name>/`에 넣습니다. `jar`가 `NOTICE.txt`와 `license/`를 `third-party/<name>/` 아래에 묶습니다.
3. 매니페스트의 `license` 줄과 각 `description`의 끝에 표기를 넣습니다. SC:R Crossover:
   ```json
     "license": "Unity-chan: © Unity Technologies Japan/UCL, Unity-chan License 3.0. Rifle: Quaternius, CC0 1.0. Myriarch: DRAGO by OSCAR CREATIVO, CC BY 4.0.",
   ```
   각 `description`은 "Unity-chan: © Unity Technologies Japan/UCL (Unity-chan License 3.0)."(과 그 한국어 문장)으로 끝납니다.

결과: 런처의 모드 상세 정보가 설명과 `license` 줄을 보여 줍니다. Unity-chan License는 표기를 작품과 함께 보여 줄 것을 요구합니다.

Unity-chan(`third-party/unity-chan/`):

| 파일 | 내용 | jar에 |
|---|---|---|
| `metadata.json` | 베이크된 프레임의 설명([4.6](#46-베이크-프레임-형식)) | 없음 |
| `hd/<animation>/dDD_fFF*.png` | `idle`, `walk`, `attack`, `death`의 베이크된 HD 프레임 | 없음 |
| `NOTICE.txt` | 표기 "(c) Unity Technologies Japan/UCL", 라이선스, 파생 내용, 소총 출처, "not official" | 있음 |
| `license/` | Unity-chan License 3.0(영어와 일본어 PDF, 일본어 우선), 표기 규칙(`03Indication of License_EN_UCL2.02.pdf`), 로고, 소총 메모(`THIRD-PARTY-GUN.txt`)와 CC0 전문 | 있음 |

- 캐릭터 그림은 Unity-chan License 3.0에 따른 (c) Unity Technologies Japan/UCL이며, 프레임이나 이로 만든 jar를 받는 모든 사람에게 적용됩니다. `NOTICE.txt`, `license/`, 매니페스트 표기를 유지하고, 작품을 공식인 것처럼 보이게 하지 않으며, 공개 전에 `license/`의 조항을 읽습니다.
- 소총은 Quaternius의 Ultimate Guns Pack에 있는 AssaultRifle2_1이며 CC0 1.0입니다.

Myriarch(`third-party/myriarch/`):

- OSCAR CREATIVO의 "DRAGO 3D MODEL FREE BY Oscar Creativo"(Sketchfab, CC BY 4.0)를 Fog of War Labs가 자세와 애니메이션을 바꿔 렌더한 것입니다: `idle` 8프레임, `walk` 16, `attack` 10(동작 프레임 4), `death` 10, 지면 위 1.41 m, 방향 17개, 그리고 초상화 클립, 와이어프레임 스트립, 커맨드 아이콘. 불 뿜기(`fire/`, emissive 층이 있는 6프레임)는 Fog of War Labs가 직접 렌더한 것이며 공격 프레임과 함께 유닛 위에 재생됩니다.
- CC BY 4.0은 출처 표시, 라이선스 링크, 변경 사항 표시를 요구하며, 프레임이나 jar를 받는 사람에게도 적용됩니다. `NOTICE.txt`(출처, 변경 사항, "not endorsed")와 `license/CC-BY-4.0.txt`가 jar의 `third-party/myriarch/` 아래에 들어가고, 매니페스트의 `license` 줄이 출처를 밝힙니다. 이 프레임이 든 jar를 공개할 때는 이 셋을 유지합니다.

저장소와 jar에는 렌더한 이미지만 있습니다. Unity-chan이나 DRAGO의 모델, 텍스처, 애니메이션과 스타크래프트: 리마스터 파일은 없습니다.

### 2.9 프레임 베이크

목표: 그림 변환기가 읽는 형식의 자기 유닛 프레임.

3D 모델과 베이크 도구는 저장소에 없으며, 빌드는 체크인된 프레임에서 시작합니다.

1. 애니메이션 `idle`, `walk`, `attack`, `death`를 방향 17개로, HD(SD 픽셀당 4픽셀) 또는 HD2(SD 픽셀당 2픽셀)로 렌더합니다. SC:R Crossover: 미터당 160 또는 80픽셀, 42도 아래를 보는 직교 카메라.
2. 프레임마다 PNG 층을 `<quality>/<animation>/`에 씁니다([4.6](#46-베이크-프레임-형식)).
3. `"format": "sc4j-bake-intermediate 1"`인 `metadata.json`을 씁니다.
4. 품질 폴더 `sd`, `hd2`, `hd`마다 인터페이스 그림을 더합니다.

조명 데이터는 설치된 유닛의 범위 안에 둡니다. SC:R Crossover는 노멀의 기울기를 절반으로, specular를 41 이상으로, 깊이를 약 0.45 아래로 둡니다. 어두운 광택 기본색의 모델(Myriarch)은 `_bright`를 색 프레임을 렌더러의 방향광(`_normal`의 lambert에 AO를 곱한 값, 최소 0.5)으로 나누고 0.88을 곱한 값으로 둡니다. `bright`, `normal`, `specular`, `ao_depth`가 없으면 HD 조명 모드에서 조명 없이 그립니다.

결과: `.\gradlew.bat convertArt`가 세트를 변환합니다.

### 2.10 새 SC:R 모드 버전으로 갱신

목표: 새 SC:R 모드 위에 빌드한 복제 모드.

1. 서브모듈을 옮기고 빌드합니다.
   ```powershell
   git submodule update --remote scr
   .\gradlew.bat build
   ```
2. SC:R 모드가 오버레이 파일 아래의 파일을 바꿨으면 빌드가 멈춥니다.
   ```text
   > The SC:R mod changed scr-client/src/main/resources/sc4j-mod.json after the overlay file was made from it: see overlayDiff, merge the change into the overlay file by hand, then run acceptOverlay.
   ```
3. 변경을 봅니다.
   ```powershell
   .\gradlew.bat overlayDiff
   ```
   SC:R 모드의 변경(이전 기준과 지금 기준 비교)과 자신의 변경(이전 기준과 오버레이 파일 비교)을 unified diff로 출력합니다.
4. 변경을 오버레이 파일에 손으로 병합하거나 자신의 것을 유지합니다.
5. 새 기준을 기록합니다.
   ```powershell
   .\gradlew.bat acceptOverlay
   ```
6. `scr`를 `overlay/`, `overlay.lock`, `overlay-base/`와 함께 커밋합니다.

결과: 새 SC:R 모드에서 빌드가 통과합니다.

오버레이 파일이 잠금에 없거나, 잠금이 없는 오버레이 파일을 가리키거나, 오버레이 파일이 복제한 모듈의 `src/main` 밖에 있어도 빌드가 멈춥니다.

### 2.11 유닛 테스트

목표: 복제 모드의 게임에서 추가 유닛을 확인합니다.

```powershell
.\gradlew.bat integrationTest --tests org.fogofwarlabs.sc4j.scrcrossover.ScrCrossoverUnityChanExtensionTest -Psc4j.data=<폴더>
.\gradlew.bat test --tests org.fogofwarlabs.sc4j.scrcrossover.convert.ArtConverterTest
```

| 테스트 | 확인하는 것 | 설치본 필요 |
|---|---|---|
| `ScrCrossoverUnityChanExtensionTest` | Unity-chan 등록, 복제 모드 두 번의 실행에서 같게 재생되는 리플레이, 걷기, 전투, 죽음, 이 유닛과 싸우는 컴퓨터 플레이어, 걷고 싸우는 중의 모든 커맨드 | 예 |
| `ScrCrossoverMyriarchExtensionTest` | 라이브 게임에서 변태, 비행, 불 뿜기. 복제 모드 둘의 LAN 게임에서 동기화를 유지하는 변태 | 예 |
| `ScrCrossoverArtFilesTest` | 모든 세트의 SD 프레임 | 예 |
| `ArtConverterTest` | 모든 세트의 변환된 파일을 베이크된 프레임, 메타데이터와 대조 | 아니요 |

## 3. 개념

### 3.1 오버레이

`overlay/<module>/src/main/...` 아래 파일은 같은 경로의 복제 파일을 대신하거나 추가됩니다. 복제한 모듈의 `src/main`만 오버레이할 수 있습니다.

SC:R 모드가 오버레이 파일 아래의 파일을 바꿀 때마다 빌드가 멈춥니다([2.10](#210-새-scr-모드-버전으로-갱신)). 다음 순서로 고릅니다.

1. SC:R 모드가 읽는 작은 리소스 대신하기(매니페스트).
2. SC:R 모드의 확장 지점으로 호출되는 `src/mod`의 자기 클래스와 리소스.
3. SC:R 모드 소스 대신하기.

SC:R Crossover는 매니페스트를 대신하고 콘텐츠 확장 셋과 네트워크 확장 하나를 추가합니다. 모든 확장 지점은 [SC:R 모드의 확장 지점](https://github.com/fogofwarlabs/sc4j-scr/blob/main/docs/extension-points.ko.md)에 있습니다.

### 3.2 정체성

런타임은 엔진 API 버전, 모드 id와 버전, jar 내용, 모드가 더한 정체성 데이터(SC:R 모드는 스타크래프트: 리마스터 빌드 버전을 더함)로 모드 정체성을 계산합니다. 정체성이 같은 플레이어끼리만 함께 플레이합니다.

- Beacon.Link: 복제 모드는 SC:R 모드의 방을 보여 주지 않으며, 참가하면 "The host runs another mod."로 거부됩니다.
- LAN: 네트워크 확장의 참가 버전으로 거부됩니다([2.3](#23-lan-참가-버전-정하기)).
- 리플레이와 저장된 게임은 복제 모드의 저장 폴더에 남습니다.

jar를 바꿀 때마다 정체성이 새로 생깁니다. 함께 플레이하려면 정확히 같은 jar가 필요합니다.

### 3.3 SD 프레임은 모드가 읽을 때 만든다

SD 프레임에는 jar에 없는 설치본 타일셋 팔레트의 인덱스가 들어 있습니다. `ScrCrossoverArtFiles`는 읽을 때마다 트루컬러 SD 이미지와 설치본의 타일셋 팔레트로 세트마다 `main.grp`와 `shadow.grp`를 만들고, 바이트를 보관하지 않습니다.

- 알파가 128 이상인 픽셀을 그립니다.
- 팀 마스크가 128 이상인 곳은 밝기에 따라 팀 색 인덱스 8..15가 됩니다.
- 나머지 픽셀은 모든 타일셋 팔레트에서 같은 색인 인덱스 16..247 중 가장 가까운 색이 됩니다.
- 그림자 마스크가 128 이상인 곳은 그림자 픽셀이 됩니다.

같은 설치본은 언제나 같은 프레임을 만듭니다.

## 4. 참조

### 4.1 저장소 구성

| 경로 | 내용 |
|---|---|
| `scr/` | SC:R 모드, [sc4j-scr](https://github.com/fogofwarlabs/sc4j-scr)의 git 서브모듈 |
| `overlay/` | 복제한 소스를 대신하거나 더하는 파일(`overlay/<module>/src/main/...`) |
| `overlay.lock`, `overlay-base/` | 오버레이 파일의 기준인 SC:R 모드 파일 각각의 SHA-256과 복사본 |
| `src/convert` | 그림 변환기(빌드할 때만) |
| `src/mod` | 모드 자체의 클래스와 리소스 |
| `src/test` | 테스트. 빌드한 jar를 읽음 |
| `third-party/` | 추가 유닛의 그림 세트와 라이선스 파일 |

### 4.2 Gradle 태스크

`cloneScrMod`, `overlayDiff`, `acceptOverlay`는 SC:R 모드의 Gradle 플러그인 `org.fogofwarlabs.sc4j.scr.patch`(`scr/build-logic`)에 있습니다.

| 태스크 | 하는 일 |
|---|---|
| `cloneScrMod` | `overlay.lock`을 확인하고, SC:R 모드 모듈마다 `src/main`을 `build/clone`에 복사한 뒤 `overlay/`를 덮어씀. SC:R 소스, 오버레이 파일, 잠금이 바뀌면 다시 실행 |
| `overlayDiff` | SC:R 모드 파일이 바뀐 오버레이 파일마다 SC:R 모드의 변경과 오버레이의 변경을 출력 |
| `acceptOverlay` | 현재 SC:R 모드 파일을 `overlay.lock`과 `overlay-base/`에 기록 |
| `convertArt` | `third-party/`의 그림 세트를 `build/converted-art`로 변환 |
| `jar` | `build/libs/scr-crossover.jar`를 빌드 |
| `test` | 설치본이 필요 없는 테스트 실행 |
| `integrationTest` | 설치본이 필요한 테스트 실행(`-Psc4j.data=<폴더>`) |
| `installMod` | jar를 엔진 체크아웃의 개발용 설치본, 없으면 `-Psc4j.install=<폴더>`의 `mods/`에 복사. 설치본이 없으면 실패 |
| `run` | 그 설치본의 사용자 데이터로 엔진 런타임에서 jar 실행(`--args`로 런타임 옵션 전달) |

### 4.3 빌드 파일

| `build.gradle`의 부분 | 하는 일 |
|---|---|
| 플러그인 `org.fogofwarlabs.sc4j.mod` | 런타임이 제공하는 모드 API와 태스크 `jar`, `installMod`, `run` |
| 플러그인 `org.fogofwarlabs.sc4j.scr.patch` | 소스 세트 `mod`(`src/mod`와 `build/clone`의 복제본), SC:R 모드의 서드파티 라이브러리와 컴파일러 인자, 복제와 오버레이 태스크, `integrationTest`. `engineModule`과 `scrModule`은 엔진과 SC:R 모드의 모듈을 가리킴 |
| 소스 세트 `convert` | 그림 변환기 `ArtConverter`. 빌드할 때만 |
| 태스크 `crossoverClasses` | 그림 변환기와 테스트가 쓰도록 복제본 없이 모드 자체의 클래스만 복사 |
| 태스크 `jar` | `mod`, 변환된 그림, 각 그림 세트의 `NOTICE.txt`와 `license/`를 `build/libs/scr-crossover.jar`로 묶음 |
| 테스트 | `src/test`. 빌드한 jar를 읽음 |

### 4.4 `overlay.lock`

오버레이 파일마다 경로 순서로 `<hash>  <path>` 한 줄이 있고, `#`으로 시작하는 줄은 주석입니다. 해시는 오버레이 파일의 기준인 SC:R 모드 파일의 SHA-256(줄 끝 형식은 세지 않음)이며, SC:R 모드에 없는 파일이면 `added`입니다. `overlay-base/`에는 그 파일들의 복사본이 있습니다. 둘 다 `acceptOverlay`가 씁니다.

SC:R Crossover의 잠금:

```text
<SHA-256 of the SC:R mod's sc4j-mod.json>  scr-client/src/main/resources/sc4j-mod.json
```

### 4.5 그림 세트

| 세트 | 유닛 | SD 캔버스 | 지면 오프셋 | 그림자 오프셋 | 선택 원 오프셋 | 베이크 품질 | 프레임 파일 |
|---|---|---|---|---|---|---|---|
| `unity-chan` | Unity-chan | 128 | 9 | 0 | 9 | HD(미터당 160픽셀) | `main-hd.anim`, `main-hd2.anim`과 그림자의 것 |
| `myriarch` | Myriarch | 252 | 42 | 42 | 16 | HD2(미터당 80픽셀) | `main-hd2.anim`과 그림자의 것. HD도 이것으로 그림 |
| `myriarch/fire` | 불 뿜기(오버레이) | 252 | 0 | - | - | HD2 | `main-hd2.anim` |

- SD 캔버스: 모든 프레임 캔버스의 한 변, SD 픽셀 단위. 최대 255, 4의 배수.
- 지면 오프셋: 이미지 위치에서 프레임 기준점까지 아래로의 SD 픽셀.
- 그림자 오프셋: 이미지 위치에서 그림자 이미지까지 아래로의 SD 픽셀. 공중 유닛은 원본 공중 유닛의 `imgul` 그림자 `0 42`처럼 42.
- 선택 원 오프셋: 이미지 위치에서 선택 원까지 아래로의 SD 픽셀.
- 큰 유닛을 HD2로 베이크하면 프레임 파일이 HD 크기의 4분의 1이 되며, 렌더러는 HD에서도 같은 크기로 그립니다.
- 프레임 파일에는 베이크된 프레임에 `emissive` 층이 있을 때만 그 층이 있습니다.

### 4.6 베이크 프레임 형식

`metadata.json`:

| 필드 | 값 |
|---|---|
| `format` | `"sc4j-bake-intermediate 1"` |
| `quality` | `"hd"` 또는 `"hd2"` |
| `directions` | `{"count": 17}` |
| `animations` | 애니메이션마다 객체 하나, 프레임 세트 순서 |

각 애니메이션에는 `frameCount`, `frameSize` `{"<quality>": [width, height]}`, `pivot` `{"<quality>": [x, y]}`, `playOrder`, `durationMs`(프레임마다 하나), `loop`, `holdLastFrame`, `emissiveFrames`, `actionFrames`가 있습니다. 다른 필드는 무시합니다.

- 기준점은 프레임의 왼쪽 위 모서리에서 본 지면 점입니다. 크기와 기준점은 HD에서 4, HD2에서 2의 배수이며, 한 애니메이션의 모든 프레임과 층에서 같습니다.
- 스크립트는 애니메이션 `idle`, `walk`, `attack`, `death`를 요구하고 첫 동작 프레임에서 공격합니다.

`<quality>/<animation>/`의 PNG, 방향 17개 `DD`(`00` 북, `08` 동, `16` 남, 시계 방향 11.25도 간격. 방향 17..31은 좌우 반전), 프레임 `FF`마다:

| 파일 | 내용 |
|---|---|
| `dDD_fFF.png` | 색(RGBA, straight alpha) |
| `_mask` | 팀 색(255 = 완전) |
| `_shadow` | 알파가 있는 검정 |
| `_bright` | 조명 없는 albedo, HD 조명 모드용 |
| `_normal` | x는 빨강, y는 알파(-1..1을 0..255로), +x 오른쪽, +y 위 |
| `_specular` | RGB 또는 회색 |
| `_ao_depth` | 초록 AO, 알파 높이 |
| `_emissive` | `emissiveFrames`에만 |

읽지 않는 채널은 0이어도 됩니다.

인터페이스 그림, 품질 폴더 `sd`, `hd2`, `hd`마다(변의 길이는 4의 배수):

| 파일 | 내용 | SD | HD2 | HD |
|---|---|---|---|---|
| `portrait/<quality>/Fid00..03.webm`, `Tlk00..02.webm` | 대기와 말하기 클립, WebM VP9, 초당 10프레임 | 60 x 56 | 224 x 240 | 448 x 480 |
| `wireframe/<quality>/wirefram.png` | 정사각형 셀: 0..3 손상 부위 마스크, 4와 5 보호막 윤곽 | 384 x 64 | 1024 x 128 | 2048 x 256 |
| `wireframe/sd/grpwire.png`, `tranwire.png` | 그룹과 수송 와이어프레임 | 192 x 32 | - | - |
| `icon/<quality>/cmdicon.png` | 커맨드 아이콘, 회색 | 32 | 64 | 128 |

### 4.7 변환된 파일

`ArtConverter`(`src/convert/java`)가 세트마다 `build/converted-art/third-party/<set>/`에 씁니다.

| 파일 | 내용 |
|---|---|
| `graphics/main-hd.anim`, `main-hd2.anim` | 방향과 프레임마다 프레임 하나(Unity-chan 425). 층 `diffuse`, `bright`, `teamcolor`, `emissive`, `normal`, `specular`, `ao_depth`, DXT5 |
| `graphics/shadow-hd.anim`, `shadow-hd2.anim` | 그림자 이미지(검정, 베이크된 알파의 두 배) |
| `graphics/sd-colors.png`, `sd-masks.png` | 프레임마다 캔버스 하나인 트루컬러 SD 프레임과 그 팀 색(빨강), 그림자(초록) 마스크 |
| `graphics/animations.json` | 애니메이션마다 첫 프레임 세트, 프레임 수, 재생 순서, 게임 프레임 단위 대기(길이 / 42 ms, 최소 1), 루프, 유지, 동작 프레임 |
| `graphics/overlay-offsets.json` | 오버레이 오프셋. 오프셋이 있는 세트만 |
| `interface/cmdicon-<quality>.dds.grp`, `wirefram-<quality>.dds.grp`, `grpwire-sd.dds.grp`, `tranwire-sd.dds.grp` | 설치된 `cmdicons.dds.grp`, `wirefram.dds.grp` 형식의 DXT5 한 프레임 시트. 버전 워드에 텍스처 배율(1, 2, 4) |
| `portrait/<quality>/` | 클립 그대로 |

- 프레임 파일은 베이크 품질과 그보다 낮은 모든 HD 품질로 씁니다. HD2로 베이크한 세트는 `-hd2` 파일만 받습니다.
- 각 층은 너비 HD 텍셀 2048(HD2는 1024)의 아틀라스이며, 높이가 16384 텍셀을 넘게 되면 너비를 두 배로 합니다.
- `normal`은 빨강과 알파, `ao_depth`는 초록과 알파만 남깁니다.
- `diffuse`와 `bright`의 팀 색 영역은 밝기에 따라 밝은 회색이 됩니다.
- 프레임은 잘라서 세트의 SD 캔버스에 놓고, 지면 점은 유닛 위치보다 지면 오프셋만큼 아래입니다.

### 4.8 설치본 안의 모드 파일

| 경로 | 내용 |
|---|---|
| `userdata/shared-settings.json` | 두 모드가 함께 쓰는 스타크래프트: 리마스터 폴더 설정 `gameFolder`(`"shared": "starcraft-remastered"`) |
| `userdata/permissions.json` | 사용자가 항상 허용한 것. 모드마다 따로이며, 복제 모드는 따로 묻습니다 |
| `userdata/mods/scr-crossover/settings.json` | 텍스트 언어 같은 복제 모드 자체의 실행 전 설정 |
| `userdata/mods/scr-crossover/` | 복제 모드의 저장 폴더 |
| `userdata/logs/scr-crossover/` | 복제 모드의 로그 |

런처는 시스템에서 흔히 쓰는 위치에서 스타크래프트: 리마스터를 찾습니다.
