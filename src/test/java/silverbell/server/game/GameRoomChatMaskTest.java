package silverbell.server.game;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import silverbell.common.Message;
import silverbell.common.MessageType;

class GameRoomChatMaskTest {

    private record Delivered(String target, Message message) {
    }

    private static final class RecordingBroadcaster implements Broadcaster {
        final List<Delivered> sent = new ArrayList<>();

        @Override
        public void broadcast(Message message) {
            sent.add(new Delivered(null, message));
        }

        @Override
        public void sendTo(String nickname, Message message) {
            sent.add(new Delivered(nickname, message));
        }

        Message lastChatTo(String receiver) {
            for (int i = sent.size() - 1; i >= 0; i--) {
                Delivered d = sent.get(i);
                if (d.message.type() == MessageType.CHAT
                        && (d.target == null || d.target.equals(receiver))) {
                    return d.message;
                }
            }
            throw new AssertionError(receiver + "에게 전송된 CHAT 메시지가 없습니다.");
        }
    }

    private QuestionDeck deckOf(String... lines) throws IOException {
        QuestionDeck deck = new QuestionDeck();
        String content = String.join("\n", lines);
        deck.loadQuestions(new ByteArrayInputStream(content.getBytes(StandardCharsets.UTF_8)));
        return deck;
    }

    @Test
    @DisplayName("라운드 중 단답형 정답을 채팅으로 입력하면 띄어쓰기나 대소문자가 달라도 다른 사람에게 가려진다")
    void testShortAnswerMaskedDuringRound() throws IOException {
        RecordingBroadcaster out = new RecordingBroadcaster();
        QuestionDeck deck = deckOf("단답형|1|DNS의 풀네임은?||도메인 네임 시스템/DNS");
        GameRoom room = new GameRoom(out, deck);
        room.tryJoin("주성");
        room.tryJoin("이건");
        room.startImmediatelyForTest();

        room.chat("주성", "정답 도메인네임시스템 아닌가?");
        assertEquals(ChatMasker.MASKED_TEXT, out.lastChatTo("이건").values(2)[1]);
        assertEquals("정답 도메인네임시스템 아닌가?", out.lastChatTo("주성").values(2)[1]);

        room.chat("이건", "도 메 인   네 임   시 스 템");
        assertEquals(ChatMasker.MASKED_TEXT, out.lastChatTo("주성").values(2)[1]);
        assertEquals("도 메 인   네 임   시 스 템", out.lastChatTo("이건").values(2)[1]);

        room.chat("주성", "이건 dns 같아");
        assertEquals(ChatMasker.MASKED_TEXT, out.lastChatTo("이건").values(2)[1]);
    }

    @Test
    @DisplayName("4지선다 문제에서는 정답 번호를 채팅으로 입력해도 가려지지 않는다")
    void testMultipleChoiceNotMasked() throws IOException {
        RecordingBroadcaster out = new RecordingBroadcaster();
        QuestionDeck deck = deckOf("4지선다|1|HTTP 기본 포트는?|21;22;80;443|3");
        GameRoom room = new GameRoom(out, deck);
        room.tryJoin("주성");
        room.tryJoin("이건");
        room.startImmediatelyForTest();

        room.chat("주성", "3번 같아");
        assertEquals("3번 같아", out.lastChatTo("이건").values(2)[1]);
    }

    @Test
    @DisplayName("라운드가 끝난 뒤에는 단답형 정답을 채팅으로 입력해도 가려지지 않는다")
    void testNotMaskedAfterRoundFinished() throws IOException {
        RecordingBroadcaster out = new RecordingBroadcaster();
        QuestionDeck deck = deckOf("단답형|1|우리 학교 이름은?||한성대학교/한성대");
        GameRoom room = new GameRoom(out, deck);
        room.tryJoin("주성");
        room.tryJoin("이건");
        room.startImmediatelyForTest();

        room.finishRound();
        room.chat("주성", "아 한성대학교였네");
        assertEquals("아 한성대학교였네", out.lastChatTo("이건").values(2)[1]);
    }

    @Test
    @DisplayName("단답형 문제 5개의 모든 정답 후보를 채팅에 입력해도 다른 사람에게 노출이 0건이다")
    void testFiveQuestionsAllCandidatesZeroExposure() throws IOException {
        QuestionDeck deck = deckOf(
                "단답형|1|문제1||서브넷 마스크/서브넷마스크",
                "단답형|1|문제2||가상 메모리/가상메모리",
                "단답형|2|문제3||교착 상태/데드락",
                "단답형|2|문제4||이진 탐색 트리/BST",
                "단답형|3|문제5||다익스트라/Dijkstra"
        );

        RecordingBroadcaster out = new RecordingBroadcaster();
        GameRoom room = new GameRoom(out, deck);
        room.tryJoin("주성");
        room.tryJoin("이건");
        room.startImmediatelyForTest();

        int exposedCount = 0;
        for (int i = 0; i < 5; i++) {
            if (i > 0) {
                room.finishRound();
                room.startNextQuestion();
            }
            Question current = room.getCurrentQuestion();
            for (String candidate : current.getAnswers()) {
                room.chat("주성", "혹시 " + candidate + "?");
                String deliveredToOther = out.lastChatTo("이건").values(2)[1];
                if (!ChatMasker.MASKED_TEXT.equals(deliveredToOther) || deliveredToOther.contains(candidate)) {
                    exposedCount++;
                }
            }
        }

        assertEquals(0, exposedCount);
        assertTrue(out.sent.stream()
                .filter(d -> "이건".equals(d.target) && d.message.type() == MessageType.CHAT)
                .noneMatch(d -> d.message.values(2)[1].contains("다익스트라")));
    }
}