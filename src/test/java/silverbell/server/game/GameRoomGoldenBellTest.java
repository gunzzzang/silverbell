package silverbell.server.game;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.nio.charset.StandardCharsets;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import silverbell.common.GameConfig;
import silverbell.common.Message;
import silverbell.common.MessageType;

/**
 * 마지막 문제(골든벨 문제) 공지 및 2배 점수·감점 규칙 테스트 (#29, H1, Q14).
 */
class GameRoomGoldenBellTest {

    // 셔플되어도 모든 문제가 난이도 3점짜리 단답형 + 정답이 "정답"으로 동일하도록 구성
    private static final String SINGLE_3PT_QUESTION =
            "단답형|3|골든벨 테스트 문제입니다.||정답\n";

    private FakeBroadcaster broadcaster;
    private GameRoom room;

    @BeforeEach
    void setUp() throws IOException {
        broadcaster = new FakeBroadcaster();
        QuestionDeck deck = new QuestionDeck();
        deck.loadQuestions(new ByteArrayInputStream(SINGLE_3PT_QUESTION.getBytes(StandardCharsets.UTF_8)));

        room = new GameRoom(broadcaster, deck);
        room.tryJoin("주성");
        room.joined("주성");
        room.tryJoin("이건");
        room.joined("이건");
    }

    @Test
    @DisplayName("마지막 문제 진입 시 골든벨 공지가 전송되고 정답 시 벨을 울린 순간 점수의 2배를 얻는다")
    void goldenBellAnnouncementAndDoubleScore() {
        room.startImmediatelyForTest();

        // 1 ~ (QUESTIONS_PER_GAME - 1)번 문제까지는 일반 문제
        for (int i = 1; i < GameConfig.QUESTIONS_PER_GAME; i++) {
            assertFalse(room.isGoldenBellQuestion());
            room.finishRound();
            room.startNextQuestion();
        }

        // 마지막 문제 도달
        assertTrue(room.isGoldenBellQuestion());

        // 골든벨 공지 SYSTEM 메시지 전송 확인
        boolean announced = broadcaster.broadcasts().stream()
                .anyMatch(m -> m.type() == MessageType.SYSTEM && m.body().contains("골든벨 문제"));
        assertTrue(announced, "마지막 문제 출제 시 골든벨 안내 메시지가 전송되어야 합니다.");

        // 1차 힌트 공개 후 벨 울리고 정답 (기본 3점 - 힌트 1개 = 2점 -> 골든벨 2배 = 4점)
        room.onHintStageReached(1);
        room.buzz("주성");
        room.answer("주성", "정답");

        int juseongScore = room.getScoreBoard().getRankedScores().stream()
                .filter(e -> e.getKey().equals("주성"))
                .findFirst()
                .orElseThrow()
                .getValue();

        int expected = (3 - 1) * GameConfig.GOLDEN_BELL_MULTIPLIER;
        assertEquals(expected, juseongScore);
    }

    @Test
    @DisplayName("골든벨 문제에서 오답 시 설정된 감점 배수 규칙대로 감점된다")
    void goldenBellPenalty() {
        room.startImmediatelyForTest();

        for (int i = 1; i < GameConfig.QUESTIONS_PER_GAME; i++) {
            room.finishRound();
            room.startNextQuestion();
        }

        assertTrue(room.isGoldenBellQuestion());
        room.buzz("이건");
        room.answer("이건", "틀린답");

        int igeonScore = room.getScoreBoard().getRankedScores().stream()
                .filter(e -> e.getKey().equals("이건"))
                .findFirst()
                .orElseThrow()
                .getValue();

        int expectedPenalty = GameConfig.GOLDEN_BELL_PENALTY_DOUBLE
                ? -(GameConfig.WRONG_PENALTY * GameConfig.GOLDEN_BELL_MULTIPLIER)
                : -GameConfig.WRONG_PENALTY;
        assertEquals(expectedPenalty, igeonScore);
    }
}