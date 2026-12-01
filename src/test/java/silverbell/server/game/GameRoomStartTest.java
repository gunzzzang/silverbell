package silverbell.server.game;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import silverbell.common.Message;
import silverbell.common.MessageType;

class GameRoomStartTest {

    private RecordingBroadcaster broadcaster;
    private GameRoom room;

    @BeforeEach
    void setUp() throws IOException {
        broadcaster = new RecordingBroadcaster();
        QuestionDeck deck = new QuestionDeck();
        String sampleData = """
                4지선다|1|TCP와 UDP 중 연결형 프로토콜은?|TCP;UDP;IP;ARP|1
                단답형|2|서브넷을 구분하기 위해 사용하는 마스크는?|없음|서브넷 마스크/서브넷마스크
                """;
        deck.loadQuestions(new ByteArrayInputStream(sampleData.getBytes(StandardCharsets.UTF_8)));
        room = new GameRoom(broadcaster, deck);
    }

    @Test
    @DisplayName("1명만 있을 때는 시작할 수 없다")
    void cannotStartWithOnlyOnePlayer() {
        room.tryJoin("방장");

        assertFalse(room.canStart());
        room.startGame("방장");
        assertFalse(room.isCountingDown());
        assertFalse(room.isRoundActive());
    }

    @Test
    @DisplayName("2명 이상이고 방장 외 모두 준비해야 시작 가능하며, 준비 취소 시 다시 불가능해진다")
    void requiresAllNonHostPlayersReadyAndSupportsCancel() {
        room.tryJoin("방장");
        room.tryJoin("유저1");
        room.tryJoin("유저2");

        assertFalse(room.canStart());

        room.toggleReady("유저1");
        assertFalse(room.canStart());

        room.toggleReady("유저2");
        assertTrue(room.canStart());

        // 준비 취소
        room.toggleReady("유저1");
        assertFalse(room.canStart());
    }

    @Test
    @DisplayName("방장이 아닌 사람의 START나 준비 미완료 상태의 START는 서버가 무시한다")
    void ignoresInvalidStartRequests() {
        room.tryJoin("방장");
        room.tryJoin("유저1");

        // 준비 전 방장 START -> 무시
        room.startGame("방장");
        assertFalse(room.isCountingDown());

        // 준비 완료 후 일반 유저 START -> 무시
        room.toggleReady("유저1");
        room.startGame("유저1");
        assertFalse(room.isCountingDown());
    }

    @Test
    @DisplayName("준비하지 않은 사람이 나가면 남은 인원 기준으로 시작 가능 상태가 재계산된다")
    void recalculatesReadyStateWhenPlayerLeaves() {
        room.tryJoin("방장");
        room.tryJoin("유저1");
        room.tryJoin("유저2");

        room.toggleReady("유저1");
        assertFalse(room.canStart());

        // 준비 안 한 유저2 퇴장 -> 방장 + 유저1(준비 완료)만 남음
        room.left("유저2");
        assertTrue(room.canStart());

        // 방장 퇴장 -> 유저1이 새 방장이 되면서 준비 해제, 혼자 남으므로 시작 불가
        room.left("방장");
        assertFalse(room.canStart());
    }

    @Test
    @DisplayName("조건 충족 후 방장이 START하면 3·2·1 카운트다운 뒤 첫 문제가 출제된다")
    void startGameTriggersCountdownThenFirstQuestion() throws InterruptedException {
        room.tryJoin("방장");
        room.tryJoin("유저1");
        room.toggleReady("유저1");
        broadcaster.clear();

        room.startGame("방장");
        assertTrue(room.isCountingDown());

        // 3초 카운트다운 + 첫 문제 출제 대기 (여유 포함 3.5초)
        Thread.sleep(3500);

        List<String> countdowns = broadcaster.sentMessages.stream()
                .filter(m -> m.type() == MessageType.COUNTDOWN)
                .map(Message::body)
                .toList();
        assertEquals(List.of("3", "2", "1"), countdowns);
        assertTrue(room.isRoundActive());
        assertEquals(1, broadcaster.countOfType(MessageType.QUESTION));
    }

    @Test
    @DisplayName("카운트다운 중 참가자가 나가 최소 인원 미만이 되면 취소되고 COUNTDOWN|0을 보낸다")
    void cancelsCountdownAndSendsZeroWhenPlayersDropBelowMin() {
        room.tryJoin("방장");
        room.tryJoin("유저1");
        room.toggleReady("유저1");
        broadcaster.clear();

        room.startGame("방장");
        assertTrue(room.isCountingDown());

        // 카운트다운 중 유저1 퇴장 -> 1명만 남음
        room.left("유저1");

        assertFalse(room.isCountingDown());
        assertFalse(room.isRoundActive());
        boolean sentZero = broadcaster.sentMessages.stream()
                .anyMatch(m -> m.type() == MessageType.COUNTDOWN && "0".equals(m.body()));
        assertTrue(sentZero);
    }

    private static class RecordingBroadcaster implements Broadcaster {
        private final List<Message> sentMessages = new ArrayList<>();

        @Override
        public void broadcast(Message message) {
            sentMessages.add(message);
        }

        @Override
        public void sendTo(String nickname, Message message) {
            sentMessages.add(message);
        }

        void clear() {
            sentMessages.clear();
        }

        long countOfType(MessageType type) {
            return sentMessages.stream().filter(m -> m.type() == type).count();
        }
    }
}