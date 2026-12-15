package silverbell.client.ui;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.ArrayList;
import java.util.List;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import silverbell.common.Message;
import silverbell.common.MessageType;

/** 효과음: 어떤 메시지에 어떤 소리를 내는지 (#28). 실제 재생 대신 낸 소리 이름만 기록한다. */
class SoundPlayerTest {

    /** 소리를 내지 않고 이름만 모으는 효과음. 소리 장치가 없는 CI에서도 돈다. */
    private static class RecordingSoundPlayer extends SoundPlayer {
        final List<String> played = new ArrayList<>();

        @Override
        void play(String name) {
            played.add(name);
        }
    }

    private RecordingSoundPlayer player;

    @BeforeEach
    void setUp() {
        player = new RecordingSoundPlayer();
    }

    @Test
    @DisplayName("벨 줄이 늘면 벨 소리를 내고 줄어들면 소리를 내지 않는다")
    void bellOnlyWhenQueueGrows() {
        // given
        player.onQuestion();
        player.played.clear();

        // when
        player.onQueue(Message.of(MessageType.QUEUE, "주성"));
        player.onQueue(Message.of(MessageType.QUEUE, "주성", "이건"));
        player.onQueue(Message.of(MessageType.QUEUE, "이건"));

        // then
        assertEquals(List.of(SoundPlayer.BELL, SoundPlayer.BELL), player.played);
    }

    @Test
    @DisplayName("새 문제가 뜨면 출제음을 내고 벨 줄 길이를 다시 센다")
    void questionResetsQueue() {
        // given
        player.onQueue(Message.of(MessageType.QUEUE, "주성", "이건"));
        player.played.clear();

        // when
        player.onQuestion();
        player.onQueue(Message.of(MessageType.QUEUE, "민수"));

        // then
        assertEquals(List.of(SoundPlayer.QUESTION, SoundPlayer.BELL), player.played);
    }

    @Test
    @DisplayName("정답 판정이면 정답 소리를 낸다")
    void correctResult() {
        // when
        player.onResult(Message.of(MessageType.RESULT, "이건", "정답", "2"));

        // then
        assertEquals(List.of(SoundPlayer.CORRECT), player.played);
    }

    @Test
    @DisplayName("오답과 시간 초과 판정이면 오답 소리를 낸다")
    void wrongAndTimeoutResult() {
        // when
        player.onResult(Message.of(MessageType.RESULT, "주성", "오답", "-1"));
        player.onResult(Message.of(MessageType.RESULT, "이건", "시간 초과", "-1"));

        // then
        assertEquals(List.of(SoundPlayer.WRONG, SoundPlayer.WRONG), player.played);
    }

    @Test
    @DisplayName("카운트다운 3·2·1마다 소리를 내고 취소(0)에는 내지 않는다")
    void countdownExceptCancel() {
        // when
        player.onCountdown(Message.of(MessageType.COUNTDOWN, "3"));
        player.onCountdown(Message.of(MessageType.COUNTDOWN, "0"));

        // then
        assertEquals(List.of(SoundPlayer.COUNTDOWN), player.played);
    }

    @Test
    @DisplayName("정답이 나온 문제의 정답 공개에는 정답 공개 소리를 내지 않는다")
    void noRevealSoundAfterCorrect() {
        // given
        player.onQuestion();
        player.onResult(Message.of(MessageType.RESULT, "이건", "정답", "2"));
        player.played.clear();

        // when
        player.onReveal();

        // then
        assertEquals(List.of(), player.played);
    }

    @Test
    @DisplayName("정답이 안 나온 문제의 정답 공개에는 정답 공개 소리를 낸다")
    void revealSoundWithoutCorrect() {
        // given
        player.onQuestion();
        player.onResult(Message.of(MessageType.RESULT, "주성", "오답", "-1"));
        player.played.clear();

        // when
        player.onReveal();

        // then
        assertEquals(List.of(SoundPlayer.REVEAL), player.played);
    }

    @Test
    @DisplayName("없는 소리를 내라고 해도 예외 없이 넘어간다")
    void missingSoundDoesNotThrow() {
        // given
        SoundPlayer realPlayer = new SoundPlayer();

        // when · then (파일이 없어도 예외 없이 넘어가야 게임이 계속된다)
        assertDoesNotThrow(() -> realPlayer.play("없는소리"));
    }
}
