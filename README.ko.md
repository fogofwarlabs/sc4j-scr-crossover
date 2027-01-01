<h1 align="center">
  <img src="https://raw.githubusercontent.com/fogofwarlabs/sc4j-scr/main/docs/branding/icon.svg" alt="SC:R Crossover 로고" width="160">
  <br>
  SC:R Crossover
</h1>

<p align="center">SC:R 모드를 복제해 값을 바꾸고 유닛 둘을 더한 별도 모드.</p>

<p align="center">
  <a href="https://github.com/fogofwarlabs/sc4j-scr-crossover/releases"><img src="https://img.shields.io/github/v/release/fogofwarlabs/sc4j-scr-crossover" alt="Release"></a>
  <a href="LICENSE"><img src="https://img.shields.io/badge/license-Apache--2.0-blue" alt="License: Apache-2.0"></a>
</p>

<p align="center"><a href="README.md">English</a> | <b>한국어</b></p>

---

SC:R Crossover는 [SC:R 모드](https://github.com/fogofwarlabs/sc4j-scr)를 별도 SC4J 모드로 복제한 것입니다(모드 id `scr-crossover`, jar `scr-crossover.jar`). 자체 LAN 참가 버전, 바꾼 Terran Marine 값, 추가 유닛 둘이 있습니다: Terran Unity-chan(Barracks에서 훈련)과 Zerg Myriarch(Hive 변태).

게임 데이터는 사용자 본인의 스타크래프트: 리마스터 설치본에서 읽습니다. 설정, 저장 폴더, 로그는 따로 두며, SC:R 모드와 방이나 LAN 게임을 함께하지 않습니다. 스타크래프트: 리마스터 폴더 설정과 런처 그림은 SC:R 모드와 같고, `scr.jar` 없이 실행됩니다.

## 모드 받기

1. [Releases](https://github.com/fogofwarlabs/sc4j-scr-crossover/releases)에서 `scr-crossover.jar`를 받습니다. `scr-crossover.jar.sha256`에 그 SHA-256이 있습니다.
2. jar를 SC4J 설치본의 `mods/`에 넣습니다.
3. 런처를 시작하고 "SC:R Crossover"를 고릅니다. 런처가 스타크래프트: 리마스터 폴더를 찾지 못했으면 설정합니다.
4. 모드가 그 폴더를 읽어도 되는지 물으면 허용합니다. SC:R 모드에 준 권한은 이 모드에 통하지 않습니다.

## 소스에서 빌드

JDK 25가 필요합니다. 명령은 저장소 루트에서 실행합니다(Linux와 macOS에서는 `./gradlew`).

```powershell
git clone --recurse-submodules https://github.com/fogofwarlabs/sc4j-scr-crossover.git
cd sc4j-scr-crossover
.\gradlew.bat build
```

엔진 버전은 `scr/gradle.properties`의 `sc4jVersion`에서 가져옵니다. `../sc4j`(또는 `-Psc4j.engine.dir=<폴더>`)에 엔진 체크아웃이 있으면 Maven Central 대신 그것을 쓰고, `-Psc4j.engine.local=false`로 끕니다.

| 명령 | 하는 일 |
|---|---|
| `.\gradlew.bat jar` | `build/libs/scr-crossover.jar`를 빌드 |
| `.\gradlew.bat test` | 스타크래프트: 리마스터 설치본이 필요 없는 테스트 실행 |
| `.\gradlew.bat integrationTest` | 설치본이 필요한 테스트 실행(`-Psc4j.data=<폴더>`) |
| `..\sc4j\gradlew.bat -p ..\sc4j devInstall` | 엔진 개발용 설치본 `../sc4j/build/dev-install/` 빌드 |
| `.\gradlew.bat installMod` | jar를 그 설치본의 `mods/`에 복사. 엔진 체크아웃이 없으면 `-Psc4j.install=<폴더>`의 `mods/`에 복사 |
| `.\gradlew.bat run` | 그 설치본의 사용자 데이터로 엔진 런타임에서 jar 실행 |
| `..\sc4j\gradlew.bat -p ..\sc4j runDevLauncher` | 개발용 설치본의 런처 열기 |

## 문서

- [SC:R 복제 모드 가이드](docs/scr-crossover.ko.md): SC:R 모드를 복제하고, 바꾸고, 자체 그림을 가진 유닛을 더하고, 복제 모드를 빌드, 설치, 실행합니다. SC:R Crossover가 처음부터 끝까지 예시입니다.

## 그림 라이선스

| 자료 | 라이선스 | 자세히 |
|---|---|---|
| Unity-chan | Unity-chan License 3.0 | [`third-party/unity-chan/`](third-party/unity-chan/) |
| Unity-chan의 소총(Quaternius) | CC0 1.0 | [`third-party/unity-chan/`](third-party/unity-chan/) |
| Myriarch(OSCAR CREATIVO의 DRAGO 3D 모델) | CC BY 4.0 | [`third-party/myriarch/`](third-party/myriarch/) |

jar는 세트마다 `NOTICE.txt`와 `license/`를 `third-party/<set>/` 아래에 담고, 매니페스트의 `license` 줄이 이를 밝힙니다. 이 프레임이 든 jar를 공개할 때는 이를 유지합니다.

## 릴리즈

`develop`에서 `gradle.properties`에 `version=X.Y.Z`를 정하고 `scr`를 `sc4jVersion`이 엔진 릴리즈인 커밋으로 옮깁니다. `develop`에서 `main`으로 ``Release version `X.Y.Z` `` 제목의 풀 리퀘스트를 merge commit으로 병합합니다. `main`에 푸시되면 `scr-crossover.jar`와 `scr-crossover.jar.sha256`이 붙은 GitHub 릴리즈 `vX.Y.Z`가 만들어집니다.

## 라이선스

[Apache License 2.0](LICENSE). 그림 세트는 각자의 라이선스를 따릅니다. 서드파티 자료: [NOTICE](NOTICE).

StarCraft는 Blizzard Entertainment, Inc.의 상표입니다. SC4J는 Blizzard Entertainment와 제휴하거나 승인받지 않았습니다.
