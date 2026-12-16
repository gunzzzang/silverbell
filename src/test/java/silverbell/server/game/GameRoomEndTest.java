package silverbell.server.game;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.List;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import silverbell.common.GameConfig;
import silverbell.common.Message;
import silverbell.common.MessageType;

/**
 * 한 판 종료 조건(정해진 문제 수 소진·혼자 남음)과 최종 순위(END) 산정 규칙 테스트 (#20, F3, Q7).
 */
class GameRoomEndTest {

    private static final String SAMPLE_QUESTIONS = """
            단답형|2|IP 주소에서 네트워크 부분과 호스트 부분을 나누는 값은?||서브넷 마스크/서브넷마스크
            단답형|3|자바에서 스레드 동기화를 보장하는 키워드는?||synchronized
            4지선다|1|TCP는 몇 계층 프로토콜인가?|물리;데이터링크;네트워크;전송|4
            """;
    private static final String[] PLAYERS = {"방장", "주성", "이건"};

    private final FakeBroadcaster broadcaster = new FakeBroadcaster();

    @Test
    @DisplayName("정해진 한 판 문제 수를 다 풀면 다음 문제 대신 END 메시지를 보내고 게임을 종료한다")
    void endsGameWhenConfiguredQuestionsFinished() throws IOException {
        // given
        GameRoom room = startedRoom(SAMPLE_QUESTIONS);
        for (int i = 0; i < GameConfig.QUESTIONS_PER_GAME; i++) {
            assertTrue(room.isRoundActive());
            room.finishRound();
            if (i < GameConfig.QUESTIONS_PER_GAME - 1) {
                room.startNextQuestion();
            }
        }
        broadcaster.clear();

        // when
        room.startNextQuestion();

        // then
        assertFalse(room.isRoundActive());
        assertEquals(List.of(
                Message.of(MessageType.END, "1:방장:0", "1:이건:0", "1:주성:0"),
                Message.of(MessageType.USERS, "방장:HOST:NOT_READY", "주성:GUEST:NOT_READY", "이건:GUEST:NOT_READY")
        ), broadcaster.broadcasts());
    }

    @Test
    @DisplayName("게임 진행 중 참가자가 퇴장해 혼자 남으면 즉시 END 메시지를 보내고 게임을 종료한다")
    void endsGameWhenSinglePlayerRemains() throws IOException {
        // given (난이도 2점짜리 문제 1개만 넣어 셔플되어도 항상 2점을 얻도록 고정)
        String singleQuestion = "단답형|2|IP 주소에서 네트워크 부분과 호스트 부분을 나누는 값은?||서브넷 마스크/서브넷마스크\n";
        GameRoom room = joinedRoom(singleQuestion, "주성", "이건");
        room.startImmediatelyForTest();
        room.buzz("주성");
        room.answer("주성", "서브넷마스크");
        broadcaster.clear();

        // when
        room.left("이건");

        // then
        assertFalse(room.isRoundActive());
        assertTrue(broadcaster.broadcasts().contains(
                Message.of(MessageType.END, "1:주성:2")
        ));
    }

    @Test
    @DisplayName("endGameIfSinglePlayer 호출 시 2명 이상이면 유지되고 1명만 남았을 때 종료된다")
    void endGameIfSinglePlayerChecksPlayerCount() throws IOException {
        // given
        GameRoom room = joinedRoom(SAMPLE_QUESTIONS, "주성", "이건");
        room.startImmediatelyForTest();
        broadcaster.clear();

        // when & then (2명일 때는 무시)
        room.endGameIfSinglePlayer();
        assertTrue(room.isRoundActive());
        assertEquals(List.of(), broadcaster.broadcasts());

        // when & then (1명 퇴장 후 종료)
        room.left("이건");
        assertFalse(room.isRoundActive());
        assertTrue(broadcaster.broadcasts().contains(
                Message.of(MessageType.END, "1:주성:0")
        ));
    }

    @Test
    @DisplayName("동점자는 공동 순위를 부여하고 다음 순위는 건너뛰며 닉네임 오름차순으로 정렬한다")
    void broadcastsTiedRankingsWithStandardCompetitionRanking() throws IOException {
        // given
        GameRoom room = joinedRoom(SAMPLE_QUESTIONS, "다라", "가나", "마바");
        room.startImmediatelyForTest(); // 1. 먼저 게임 시작 (이때 resetScores()가 실행됨)

        ScoreBoard scoreBoard = room.getScoreBoard();
        scoreBoard.addCorrectScore("다라", "2", 0); // 2. 게임 시작 후 점수 부여
        scoreBoard.addCorrectScore("가나", "2", 0);
        scoreBoard.addCorrectScore("마바", "1", 0);
        broadcaster.clear();

        // when
        room.finishGame();

        // then
        assertEquals(List.of(
                Message.of(MessageType.END, "1:가나:2", "1:다라:2", "3:마바:1"),
                Message.of(MessageType.USERS, "다라:HOST:NOT_READY", "가나:GUEST:NOT_READY", "마바:GUEST:NOT_READY")
        ), broadcaster.broadcasts());
    }

    /** 지정한 참가자들이 입장해 점수판에 올라 있고, 문제가 덱에 있는 방. */
    private GameRoom joinedRoom(String questions, String... nicknames) throws IOException {
        QuestionDeck deck = new QuestionDeck();
        deck.loadQuestions(new ByteArrayInputStream(questions.getBytes(StandardCharsets.UTF_8)));
        GameRoom room = new GameRoom(broadcaster, deck);
        for (String nickname : nicknames) {
            room.tryJoin(nickname);
            room.joined(nickname);
        }
        return room;
    }

    /** 기본 참가자 3명이 입장해 첫 문제가 떠 있는 방. */
    private GameRoom startedRoom(String questions) throws IOException {
        GameRoom room = joinedRoom(questions, PLAYERS);
        room.startImmediatelyForTest();
        return room;
    }

    @Test
    @DisplayName("게스트가 준비 후 게임을 시작해 종료하면 대기실 복귀를 위해 모두 NOT_READY인 USERS를 보낸다")
    void broadcastsNotReadyUsersOnGameFinishAfterGuestReady() throws IOException {
        // given
        GameRoom room = joinedRoom(SAMPLE_QUESTIONS, "방장", "주성");
        room.toggleReady("주성"); // 게스트 준비 완료
        assertTrue(room.canStart());

        // 실제 시작 흐름처럼 준비 상태 해제 후 게임 시작
        room.startImmediatelyForTest();
        // startImmediatelyForTest()는 카운트다운을 생략하므로 실제 시작 시와 동일하게 ready 해제 상태 재현
        room.toggleReady("주성"); // 게임 중에는 무시됨
        broadcaster.clear();

        // when
        room.finishGame();

        // then
        assertTrue(broadcaster.broadcasts().contains(
                Message.of(MessageType.USERS, "방장:HOST:NOT_READY", "주성:GUEST:NOT_READY")
        ));
    }
    @Test
    @DisplayName("한 판 종료 후 다시 준비해 2판을 시작하면 이전 판 점수가 0점으로 초기화된다 (#31, H7)")
    void resetsScoresWhenStartingSecondGameAfterFinish() throws IOException {
        // given: 1판 진행 및 득점 후 종료
        String singleQuestion = "단답형|2|IP 주소에서 네트워크 부분과 호스트 부분을 나누는 값은?||서브넷 마스크/서브넷마스크\n";
        GameRoom room = joinedRoom(singleQuestion, "방장", "주성");
        room.startImmediatelyForTest();
        room.buzz("주성");
        room.answer("주성", "서브넷마스크");

        // QUESTIONS_PER_GAME == 1이면 1번 문제가 골든벨 문제(2배)가 되어 4점이 되므로 양수 득점 여부로 확인
        String[] afterAnswerTokens = room.getScoreBoard().toScoreTokens();
        assertTrue(afterAnswerTokens[0].startsWith("주성:") && !afterAnswerTokens[0].equals("주성:0"));

        room.finishGame();
        assertFalse(room.canStart()); // 종료 직후에는 게스트가 NOT_READY라 시작 불가

        // when: 다시 준비 후 2판 시작
        room.toggleReady("주성");
        assertTrue(room.canStart());
        broadcaster.clear();
        room.startImmediatelyForTest();

        // then: 점수 초기화 확인 (동점 시 닉네임 오름차순)
        assertEquals(List.of("방장:0", "주성:0"), List.of(room.getScoreBoard().toScoreTokens()));
    }

    @Test
    @DisplayName("2판 시작 시 문제 덱을 처음부터 다시 섞지 않고 이어서 꺼내 중복을 줄인다 (#31, H7)")
    void continuesDrawingFromQuestionDeckOnSecondGame() throws IOException {
        // given: 한 판 문제 수의 2배만큼 고유 문제를 준비
        int perGame = GameConfig.QUESTIONS_PER_GAME;
        StringBuilder sb = new StringBuilder();
        for (int i = 1; i <= perGame * 2; i++) {
            sb.append("단답형|1|문제").append(i).append("||정답").append(i).append("\n");
        }

        GameRoom room = joinedRoom(sb.toString(), "방장", "주성");
        java.util.Set<String> firstGamePrompts = new java.util.HashSet<>();

        // 1판 진행
        room.startImmediatelyForTest();
        for (int i = 0; i < perGame; i++) {
            firstGamePrompts.add(room.getCurrentQuestion().getPrompt());
            room.finishRound();
            room.startNextQuestion();
        }

        // when: 2판 시작
        room.toggleReady("주성");
        room.startImmediatelyForTest();
        java.util.Set<String> secondGamePrompts = new java.util.HashSet<>();
        for (int i = 0; i < perGame; i++) {
            secondGamePrompts.add(room.getCurrentQuestion().getPrompt());
            room.finishRound();
            room.startNextQuestion();
        }

        // then: 1판과 2판의 출제 문제가 겹치지 않음
        assertEquals(perGame, firstGamePrompts.size());
        assertEquals(perGame, secondGamePrompts.size());
        firstGamePrompts.retainAll(secondGamePrompts);
        assertTrue(firstGamePrompts.isEmpty());
    }
}