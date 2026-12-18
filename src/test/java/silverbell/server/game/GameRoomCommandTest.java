package silverbell.server.game;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.List;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import silverbell.common.Message;
import silverbell.common.MessageType;

/** 채팅 명령어 {@code /w}·{@code /skip}·{@code /skipall}의 서버 쪽 (#25·#77, B4) */
class GameRoomCommandTest {

    private static final String SHORT_QUESTION = "단답형|2|IP 주소에서 네트워크 부분과 호스트 부분을 나누는 값은?||서브넷 마스크/서브넷마스크\n";

    private FakeBroadcaster broadcaster;
    private GameRoom room;

    @BeforeEach
    void setUp() throws IOException {
        broadcaster = new FakeBroadcaster();
        QuestionDeck deck = new QuestionDeck();
        deck.loadQuestions(new ByteArrayInputStream(SHORT_QUESTION.getBytes(StandardCharsets.UTF_8)));
        room = new GameRoom(broadcaster, deck);
        for (String nickname : new String[] {"방장", "주성", "이건"}) {
            room.tryJoin(nickname); // 첫 사람이 방장
            room.joined(nickname);
        }
        broadcaster.clear();
    }

    @AfterEach
    void tearDown() {
        room.left("방장"); // 남은 타이머 정리를 위해 모두 내보냄
        room.left("주성");
        room.left("이건");
    }

    @Test
    @DisplayName("귓속말은 받는 사람에게만 보낸 사람과 함께 가고 전체에는 가지 않는다")
    void whisperGoesOnlyToTarget() {
        // when
        room.whisper("이건", "주성", "안녕;반가워");

        // then
        assertEquals(List.of(Message.of(MessageType.WHISPER, "이건", "안녕;반가워")), broadcaster.sentTo("주성"));
        assertEquals(List.of(), broadcaster.sentTo("방장"));
        assertEquals(List.of(), broadcaster.broadcasts());
    }

    @Test
    @DisplayName("방에 없는 닉네임에게 귓속말하면 보낸 사람에게만 안내가 간다")
    void whisperToUnknownNotifiesSender() {
        // when
        room.whisper("이건", "민수", "안녕");

        // then
        assertEquals(List.of(new FakeBroadcaster.Sent("이건", Message.of(MessageType.SYSTEM, "민수 님은 방에 없어요"))),
                broadcaster.allSent());
    }

    @Test
    @DisplayName("단답형 문제 중 귓속말에 정답이 들어가면 받는 사람에게는 가려서 보낸다")
    void whisperMasksAnswerDuringShortQuestion() {
        // given
        room.startImmediatelyForTest();
        broadcaster.clear();

        // when
        room.whisper("이건", "주성", "정답은 서브넷마스크");

        // then
        assertEquals(List.of(Message.of(MessageType.WHISPER, "이건", "***")), broadcaster.sentTo("주성"));
    }

    @Test
    @DisplayName("방장이 문제 중에 skip하면 안내 후 정답을 공개한다")
    void hostSkipRevealsAnswer() {
        // given
        room.startImmediatelyForTest();
        broadcaster.clear();

        // when
        room.skip("방장");

        // then
        assertEquals(Message.of(MessageType.SYSTEM, "방장이 문제를 넘겼어요"), broadcaster.broadcasts().get(0));
        assertTrue(broadcaster.broadcasts().contains(Message.of(MessageType.REVEAL, "서브넷 마스크 / 서브넷마스크")));
    }

    @Test
    @DisplayName("방장이 아닌 사람이 skip하면 아무 일도 일어나지 않는다")
    void guestSkipIsIgnored() {
        // given
        room.startImmediatelyForTest();
        broadcaster.clear();

        // when
        room.skip("주성");

        // then
        assertEquals(List.of(), broadcaster.broadcasts());
    }

    @Test
    @DisplayName("문제가 진행 중이 아니면 방장의 skip도 무시된다")
    void skipInLobbyIsIgnored() {
        // when
        room.skip("방장");

        // then
        assertEquals(List.of(), broadcaster.broadcasts());
    }

    @Test
    @DisplayName("방장이 게임 중에 skipall하면 안내 후 지금 점수로 한 판을 끝낸다")
    void hostSkipAllEndsGame() {
        // given
        room.startImmediatelyForTest();
        broadcaster.clear();

        // when
        room.skipAll("방장");

        // then
        List<Message> sent = broadcaster.broadcasts();
        assertEquals(Message.of(MessageType.SYSTEM, "방장이 남은 문제를 모두 넘겼어요"), sent.get(0));
        assertEquals(MessageType.END, sent.get(1).type());
        assertFalse(room.isRoundActive());
    }

    @Test
    @DisplayName("방장이 아닌 사람이 skipall하면 아무 일도 일어나지 않는다")
    void guestSkipAllIsIgnored() {
        // given
        room.startImmediatelyForTest();
        broadcaster.clear();

        // when
        room.skipAll("주성");

        // then
        assertEquals(List.of(), broadcaster.broadcasts());
        assertTrue(room.isRoundActive());
    }

    @Test
    @DisplayName("게임 중이 아니면(대기실) 방장의 skipall도 무시된다")
    void skipAllInLobbyIsIgnored() {
        // when
        room.skipAll("방장");

        // then
        assertEquals(List.of(), broadcaster.broadcasts());
    }
}
