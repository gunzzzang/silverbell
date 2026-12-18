# 실버벨 (Silverbell)

골든벨 방식의 채팅 퀴즈 게임입니다. 네트워크프로그래밍 텀프로젝트로, 팀 실버벨(이건, 김주성)이 만듭니다.

문제가 뜨면 아는 사람이 벨을 울려 답할 기회를 잡고, 벨을 울린 순서대로 답합니다. 앞사람이 틀리면 다음 사람에게 차례가 넘어가고, 정답 판정과 점수는 서버가 관리합니다. 문제 사이에는 자유롭게 채팅합니다.

- 기획: [PRD (요구사항 명세서)](https://app.notion.com/p/408e56ed38a581c08a39e18c3dee1cc5) · [UI 명세서](https://app.notion.com/p/408e56ed38a581c6bf13df9cf63cf41b)
- 작업 규칙: [CONTRIBUTING.md](CONTRIBUTING.md)
- 일정·할 일: [마일스톤](https://github.com/gunzzzang/silverbell/milestones) · [이슈](https://github.com/gunzzzang/silverbell/issues)

## 목차

1. [실행 화면](#실행-화면)
2. [실행 방법](#실행-방법)
3. [게임 방법](#게임-방법)
4. [구조](#구조)
5. [통신 프로토콜](#통신-프로토콜)
6. [문제 파일 형식](#문제-파일-형식)
7. [오픈소스·에셋 출처](#오픈소스에셋-출처)

## 실행 화면

서버 1개 + 클라이언트 3개(이건·주성·민수)로 한 판을 끝까지 진행하며 찍은 「이건」의 화면입니다(#34).

| 타이틀 (서버 주소·닉네임 입력) | 대기실 (참가자·준비 상태·채팅) |
| --- | --- |
| ![타이틀](docs/screenshots/01-title.png) | ![대기실](docs/screenshots/02-lobby.png) |
| **벨 순서** · 먼저 울린 사람부터 답변 차례 | **정답** · 점수 반영과 정답 연출 |
| ![벨 순서](docs/screenshots/04-bell-queue.png) | ![정답](docs/screenshots/05-correct.png) |
| **오답** · 감점 후 다음 사람에게 차례 | **초성 힌트** · 단답형, 힌트가 나올수록 점수 감소 |
| ![오답](docs/screenshots/06-wrong.png) | ![초성 힌트](docs/screenshots/07-hint.png) |
| **골든벨 문제** · 마지막 문제는 점수 2배 | **최종 순위** · 한 판 더 / 나가기 |
| ![골든벨 문제](docs/screenshots/08-golden-bell.png) | ![최종 순위](docs/screenshots/09-result.png) |

## 실행 방법

**필요한 것**: JDK 17 이상, 인터넷 연결(처음 한 번 Gradle 8.14.3과 JUnit을 내려받음). Gradle을 따로 설치할 필요는 없습니다(저장소의 `gradlew`가 받아 옴).

### 1. 내려받기

```bash
git clone https://github.com/gunzzzang/silverbell.git
cd silverbell
java -version    # 17 이상인지 확인
```

제출용 ZIP으로 받았다면 압축을 풀고 그 폴더(`build.gradle`이 있는 곳)에서 시작합니다.

### 2-A. IntelliJ로 실행 (권장)

1. File → Open → 저장소 폴더를 엽니다. Gradle 프로젝트로 열리고 오른쪽 아래 동기화가 끝날 때까지 기다립니다.
2. 처음 한 번 설정(Ctrl+Alt+S) → 빌드, 실행, 배포 → 빌드 도구 → Gradle에서 「빌드 및 실행」과 「테스트 실행」을 `IntelliJ IDEA`로 바꿉니다. Gradle로 실행하면 실행 창의 한글이 깨지고 콘솔 입력이 불편합니다.
3. 오른쪽 위 실행 목록에서 `ServerMain`을 먼저 실행합니다. 실행 창에 `[서버] 문제 50개를 불러왔어요.`와 `서버 시작 · 포트 5050`이 찍히면 준비된 것입니다.
4. `ClientMain`을 2~4번 실행합니다. 누를 때마다 창이 하나씩 뜹니다(`.run/`에 여러 개 동시 실행이 설정돼 있음).
5. 각 창에 닉네임(1~10자, 공백·`;`·`|`·`:` 안 됨)을 적고 「입장」을 누릅니다. 서버 주소 `127.0.0.1`, 포트 `5050`은 그대로 둡니다.
6. 대기실에서 방장이 아닌 사람은 「준비」, 모두 준비되면 방장이 「게임 시작」을 누릅니다(2명 이상).

> 실행 목록에 `ServerMain`·`ClientMain`이 안 보이면 Gradle 동기화가 끝났는지 확인합니다. `ClientMain`이 한 번에 하나만 뜨면 Run → Edit Configurations → ClientMain → Modify options → **Allow multiple instances**를 켭니다.

### 2-B. 터미널로 실행

저장소 루트에서 서버 터미널 1개, 클라이언트 터미널을 사람 수만큼 엽니다.

```bash
./gradlew runServer                       # 서버 (다른 포트: ./gradlew runServer --args=6000)
./gradlew runClient                       # 클라이언트 (터미널마다 하나씩)
./gradlew build                           # 컴파일 + 전체 JUnit 테스트 (CI와 같은 명령)
./gradlew test                            # 테스트만
```

Windows에서는 `./gradlew` 대신 `gradlew.bat`을 씁니다(예: `gradlew.bat runServer`). 서버는 `questions/questions.txt`를 읽으므로 저장소 루트에서 실행합니다.

### 다른 PC에서 접속하기

서버 PC의 IP(Windows `ipconfig`, macOS `ipconfig getifaddr en0`)를 클라이언트 타이틀 화면의 「서버 주소」에 적습니다. 같은 네트워크여야 하고, 서버 PC 방화벽에서 TCP 5050 포트를 허용해야 합니다. 서버가 없거나 주소가 틀리면 3초 안에 「서버에 연결할 수 없습니다. 주소와 포트를 확인하세요.」가 뜹니다.

### 테스트용 콘솔 클라이언트 (`ConsoleClient`)

친 줄을 그대로 서버에 보내고 받은 줄을 찍습니다. 화면 없이 접속을 확인하거나, 가짜 `SCORE`·빈 줄 같은 엉뚱한 메시지를 보내 서버가 무시하는지 볼 때 씁니다. IntelliJ 실행 목록의 `ConsoleClient` 또는 `./gradlew -q --console=plain runConsole`로 실행합니다.

```
JOIN|이건              입장
CHAT|안녕              채팅
SCORE|이건;999         가짜 점수 (서버가 무시해야 함)
/burst 20 CHAT|동시    번호를 붙여 20줄을 빠르게 보냄
/quit                  종료
```

### 문제가 생기면

| 증상 | 해결 |
| --- | --- |
| `포트 5050를 열 수 없어요` | 서버가 이미 켜져 있습니다. 켜진 서버를 끄거나 다른 포트로 실행하고, 클라이언트 포트 칸도 같이 바꿉니다. |
| `문제 파일을 찾을 수 없어요` | 저장소 루트가 아닌 곳에서 서버를 실행했습니다. IntelliJ 실행 설정의 Working directory를 저장소 루트로 둡니다. |
| 실행 창의 한글이 `???`로 깨짐 | 2-A의 2번처럼 IntelliJ로 실행하도록 바꿉니다. 터미널이면 UTF-8 터미널에서 실행합니다. |
| 효과음이 안 남 | 소리 장치가 없으면 콘솔에 `[효과음] 재생 실패`만 찍히고 게임은 그대로 진행됩니다. |

## 게임 방법

- **벨**: 문제가 뜨면 벨 그림을 누르거나 스페이스바. 먼저 울린 순서대로 줄을 서고, 맨 앞 사람이 10초 안에 답합니다.
- **답**: 4지선다는 보기 버튼이나 숫자 1~4, 단답형은 입력칸에 쓰고 Enter. 틀리거나 시간이 지나면 다음 사람 차례이고, 틀린 사람은 그 문제에서 다시 벨을 울릴 수 없습니다.
- **점수**: 정답이면 난이도(1~3)만큼, 단답형은 초성 힌트가 하나 나올 때마다 1점씩 줄고(최소 1점), 오답·시간 초과는 −1점. 한 판 10문제이고 마지막 문제(골든벨)는 얻는 점수와 감점이 2배입니다.
- **채팅 명령어**: `/w 닉네임 메시지`(귓속말) · `/gg`(기권) · `/start`(방장, 시작) · `/skip`(방장, 문제 넘기기) · `/skipall`(방장, 남은 문제를 모두 넘기고 바로 결과) · `/help`(도움말). 단답형 문제 중에 채팅·귓속말에 정답을 쓰면 가려집니다.

## 구조

서버 1개 + 클라이언트 2~4개 (TCP 소켓). 서버를 먼저 실행하고 클라이언트가 IP로 접속합니다.

```
src/main/java/silverbell/
  common/          서버·클라이언트 공용 (메시지 형식, 설정 상수)
  server/
    net/           소켓 입출력만 (접속 받기, 클라이언트별 스레드, 보내기)
    game/          게임 규칙만, 소켓을 모름 (방, 벨 대기열, 점수, 문제, 힌트)
    game/answer/   채점 방식 (4지선다, 단답형)
    handler/       메시지 종류별 처리
  client/
    net/           서버 연결 (보내기·받기)
    ui/            화면 (타이틀, 대기실, 게임, 결과)
src/test/java/     JUnit 테스트 (main과 같은 패키지 구조)
questions/         문제 파일
docs/screenshots/  README 실행 화면
class-example/     수업 멀티 채팅 예제 원본 (참고용, 빌드에 포함 안 됨)
```

메시지 하나가 처리되는 순서는 다음과 같습니다.

```
[클라이언트] 화면 입력 → ServerConnection.send ─writeUTF→ [서버] ClientHandler(사람마다 스레드) readUTF
  → Message.parse → MessageDispatcher → ○○Handler → GameRoom(규칙·점수, synchronized)
  → Broadcaster(ClientRegistry) ─writeUTF→ [클라이언트] 받는 스레드 → MessageRouter → invokeLater로 화면 갱신
```

설계 원칙과 코드 규칙은 [CONTRIBUTING.md 「코드 규칙」](CONTRIBUTING.md#코드-규칙)에 있습니다.

## 통신 프로토콜

`DataOutputStream.writeUTF` 한 번에 메시지 하나, `타입|내용` 형식입니다. 값이 여러 개면 `;`로 구분하고, 채팅·문제처럼 사람이 쓴 글은 항상 마지막 값에 둡니다. 전체 목록은 PRD 9절, 코드는 `common/MessageType.java`에 있습니다.

```
CHAT|이건;안녕 ㅋㅋ|;ㅋ        → 닉네임 "이건", 메시지 "안녕 ㅋㅋ|;ㅋ"
```

| 묶음 | 클라이언트 → 서버 | 서버 → 클라이언트 |
| --- | --- | --- |
| 접속·대기실 | `JOIN\|닉네임`, `READY`, `START`(방장), `QUIT` | `JOIN_OK`, `JOIN_FAIL\|사유`, `USERS\|닉:HOST:READY;…`, `COUNTDOWN\|초` |
| 채팅 | `CHAT\|메시지`, `WHISPER\|받는 사람;메시지`, `SKIP`(방장, 지금 문제), `SKIP\|all`(방장, 남은 문제 모두) | `CHAT\|닉;메시지`, `WHISPER\|보낸 사람;메시지`, `SYSTEM\|안내` |
| 문제 | — | `QUESTION\|번호;유형;난이도;제한 시간;보기1~4;문제`, `HINT\|단계;초성;바뀐 점수`, `REVEAL\|정답` |
| 벨·답 | `BUZZ`, `ANSWER\|답` | `QUEUE\|벨 순서`, `TURN\|차례;답변 시간`, `RESULT\|누가;판정;점수` |
| 점수·종료 | — | `SCORE\|닉:점수;…`, `END\|순위:닉:점수;…` |

실제 한 문제의 흐름(#34 재현 때 서버 로그):

```
보냄 전체: QUESTION|1;단답형;3;20000;;;;;식물이 빛에너지를 이용해 … 만들어 내는 작용은?
받음 이건: BUZZ|          → 보냄 전체: SYSTEM|이건 님이 벨을 울렸어요!, QUEUE|이건, TURN|이건;10000
받음 민수: BUZZ|          → 보냄 전체: QUEUE|이건;민수
받음 이건: ANSWER|광합성  → 보냄 전체: RESULT|이건;정답;3, SCORE|이건:3;…, REVEAL|광합성 / 광합성 작용
```

서버는 처리하지 않는 종류(`SCORE` 등)나 형식이 틀린 줄을 받으면 그 줄만 무시하고 연결은 유지합니다. 답은 지금 차례인 사람 것만 채점합니다.

## 문제 파일 형식

`questions/` 아래 txt 파일, 한 줄에 한 문제입니다(지금 50문제).

```
유형|난이도|문제|보기1;보기2;보기3;보기4|정답
4지선다|1|TCP는 몇 계층 프로토콜인가?|물리;데이터링크;네트워크;전송|4
단답형|3|직각삼각형 세 변의 관계를 나타낸 정리는?||피타고라스의 정리/피타고라스 정리
```

- 난이도 1(쉬움)·2(보통)·3(어려움) = 기본 점수
- 단답형은 보기 칸을 비우고, 정답 후보는 `/`로 구분 (첫 번째가 초성 힌트에 쓰임)

## 오픈소스·에셋 출처

### 라이브러리·도구

| 이름 | 어디에 | 라이선스 |
| --- | --- | --- |
| [JUnit 5](https://junit.org/junit5/) 5.11.4 (`junit-jupiter`, `junit-platform-launcher`) | 테스트만 (`src/test`). 실행 파일에는 들어가지 않음 | [Eclipse Public License 2.0](https://www.eclipse.org/legal/epl-2.0/) |
| [Gradle](https://gradle.org/) 8.14.3 (`gradlew`, `gradle/wrapper/`) | 빌드·실행·CI | [Apache License 2.0](https://www.apache.org/licenses/LICENSE-2.0) |
| [GitHub Actions](https://github.com/features/actions) (`actions/checkout`, `actions/setup-java`, `gradle/actions/setup-gradle`) | CI (`.github/workflows/`) | MIT |

게임 코드는 JDK 기본 라이브러리(소켓, Swing, `javax.sound.sampled`)만 씁니다. `class-example/`은 수업 멀티 채팅 예제 원본이고, 우리 코드가 어느 예제를 따랐는지는 [CLAUDE.md 2절](CLAUDE.md#2-우리-파일--수업-예제)에 있습니다.

### 효과음

`src/main/resources/sounds/`의 효과음은 모두 [Mixkit](https://mixkit.co/)의 무료 효과음입니다([Mixkit License](https://mixkit.co/license/#sfxFree)). WAV로 맞추고 앞뒤 무음을 자르고 소리 크기를 맞췄습니다(#28).

| 파일 | 언제 | 원본 (Mixkit) |
| --- | --- | --- |
| `bell.wav` | 벨 (줄이 늘 때) | Achievement bell |
| `correct.wav` | 정답 | Correct answer reward |
| `wrong.wav` | 오답·시간 초과 | Game show wrong answer buzz |
| `countdown.wav` | 카운트다운 3·2·1 | Simple countdown (첫 비프만 잘라 씀) |
| `question.wav` | 새 문제 | Positive notification |
| `hint.wav` | 초성 힌트 | Game magic hint |
| `reveal.wav` | 정답이 안 나온 문제의 정답 공개 | Musical reveal |
| `result.wav` | 한 판 끝 | End of show clapping crowd (4초로 자름) |

### 글꼴

`src/main/resources/fonts/`의 글꼴은 모두 [Google Fonts](https://fonts.google.com/)의 무료 글꼴이고 [SIL Open Font License 1.1](https://openfontlicense.org/)을 따릅니다. 라이선스 전문은 같은 폴더의 `OFL-*.txt`에 있습니다(#26).

| 파일 | 어디에 | 원본 |
| --- | --- | --- |
| `Jua-Regular.ttf` | 제목·버튼·안내 | [Jua](https://fonts.google.com/specimen/Jua) (The Jua Project Authors) |
| `Gaegu-Bold.ttf` | 칠판 손글씨 | [Gaegu](https://fonts.google.com/specimen/Gaegu) (The Gaegu Project Authors) |

### 그 밖의 것

- 화면 그림(칠판, 벨, 스티커, 버튼)은 이미지 파일 없이 `Graphics2D`로 직접 그렸습니다.
- 문제(`questions/`)는 팀이 직접 썼습니다.