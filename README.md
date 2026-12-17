# 실버벨 (Silverbell)

골든벨 방식의 채팅 퀴즈 게임입니다. 네트워크프로그래밍 텀프로젝트로, 팀 실버벨(이건, 김주성)이 만듭니다.

문제가 뜨면 아는 사람이 벨을 울려 답할 기회를 잡고, 벨을 울린 순서대로 답합니다. 앞사람이 틀리면 다음 사람에게 차례가 넘어가고, 정답 판정과 점수는 서버가 관리합니다. 문제 사이에는 자유롭게 채팅합니다.

- 기획: [PRD (요구사항 명세서)](https://app.notion.com/p/408e56ed38a581c08a39e18c3dee1cc5) · [UI 명세서](https://app.notion.com/p/408e56ed38a581c6bf13df9cf63cf41b)
- 작업 규칙: [CONTRIBUTING.md](CONTRIBUTING.md)
- 일정·할 일: [마일스톤](https://github.com/gunzzzang/silverbell/milestones) · [이슈](https://github.com/gunzzzang/silverbell/issues)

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
```

설계 원칙과 코드 규칙은 [CONTRIBUTING.md 「코드 규칙」](CONTRIBUTING.md#코드-규칙)에 있습니다.

## 통신 프로토콜

한 줄에 메시지 하나, `타입|내용` 형식입니다. 값이 여러 개면 `;`로 구분하고, 채팅·문제처럼 사람이 쓴 글은 항상 마지막 값에 둡니다. 전체 목록은 PRD 9절, 코드는 `common/MessageType.java`에 있습니다.

```
CHAT|이건;안녕 ㅋㅋ|;ㅋ        → 닉네임 "이건", 메시지 "안녕 ㅋㅋ|;ㅋ"
```

## 문제 파일 형식

`questions/` 아래 txt 파일, 한 줄에 한 문제입니다.

```
유형|난이도|문제|보기1;보기2;보기3;보기4|정답
4지선다|1|TCP는 몇 계층 프로토콜인가?|물리;데이터링크;네트워크;전송|4
단답형|3|직각삼각형 세 변의 관계를 나타낸 정리는?||피타고라스의 정리/피타고라스 정리
```

- 난이도 1(쉬움)·2(보통)·3(어려움) = 기본 점수
- 단답형은 보기 칸을 비우고, 정답 후보는 `/`로 구분 (첫 번째가 초성 힌트에 쓰임)

## 효과음 출처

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

## 실행 방법

JDK 17 이상이 필요합니다.

**IntelliJ**: 처음 한 번 설정(Ctrl+Alt+S) → 빌드, 실행, 배포 → 빌드 도구 → Gradle에서 「빌드 및 실행」과 「테스트 실행」을 `IntelliJ IDEA`로 바꿉니다(Gradle로 실행하면 실행 창의 한글이 깨지고 콘솔 입력이 불편합니다). 실행 목록에서 `ServerMain`을 먼저 실행하고, `ClientMain`을 여러 번 실행합니다. 실행 설정은 `.run/`에 들어 있고, `ClientMain`·`ConsoleClient`는 여러 개를 동시에 띄우도록 설정돼 있습니다.

**테스트용 콘솔 클라이언트** (`ConsoleClient`): 친 줄을 그대로 서버에 보내고 받은 줄을 찍습니다. 화면 없이 접속을 확인하거나, 가짜 `SCORE`·빈 줄 같은 엉뚱한 메시지를 보내 서버가 무시하는지 볼 때 씁니다.

```
JOIN|이건              입장
CHAT|안녕              채팅
SCORE|이건;999         가짜 점수 (서버가 무시해야 함)
/burst 20 CHAT|동시    번호를 붙여 20줄을 빠르게 보냄
/quit                  종료
```

**터미널** (저장소 루트에서):

```bash
./gradlew runServer                       # 서버 (다른 포트: --args=6000)
./gradlew runClient                       # 클라이언트 (터미널을 여러 개 열어서)
./gradlew -q --console=plain runConsole   # 테스트용 콘솔 클라이언트
./gradlew test                            # 테스트
```

Windows에서는 `./gradlew` 대신 `gradlew.bat`을 씁니다.

## 글꼴 출처

`src/main/resources/fonts/`의 글꼴은 모두 [Google Fonts](https://fonts.google.com/)의 무료 글꼴이고 [SIL Open Font License 1.1](https://openfontlicense.org/)을 따릅니다. 라이선스 전문은 같은 폴더의 `OFL-*.txt`에 있습니다(#26).

| 파일 | 어디에 | 원본 |
| --- | --- | --- |
| `Jua-Regular.ttf` | 제목·버튼·안내 | [Jua](https://fonts.google.com/specimen/Jua) (The Jua Project Authors) |
| `Gaegu-Bold.ttf` | 칠판 손글씨 | [Gaegu](https://fonts.google.com/specimen/Gaegu) (The Gaegu Project Authors) |
