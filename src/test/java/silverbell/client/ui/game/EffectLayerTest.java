package silverbell.client.ui.game;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import javax.swing.JPanel;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import silverbell.client.ui.UiTheme;
import silverbell.common.Message;

/**
 * 게임 화면 연출 (#30). 연출이 끝나면 화면이 원래대로 돌아오고, 연출이 입력을 가로채지 않는지 확인한다.
 * 타이머를 기다리지 않고 {@code tick(시각)}을 바로 불러 시간을 진행시킨다.
 */
class EffectLayerTest {

    private static final long START = 1_000_000L;
    /** 흔들기(450ms)·스티커(1000ms)·도장(1300ms)이 모두 끝난 시각 */
    private static final long ALL_DONE = START + 2000;

    private final JPanel answerArea = new JPanel();
    private EffectLayer effectLayer;

    @BeforeEach
    void setUp() {
        answerArea.setBounds(16, 400, 600, 150);
        effectLayer = new EffectLayer(new JPanel(), answerArea);
    }

    @AfterEach
    void stopTimer() {
        effectLayer.tick(System.currentTimeMillis() + 10_000); // 남은 연출을 끝내 타이머 스레드를 멈춘다
    }

    @Test
    @DisplayName("오답으로 흔드는 중에는 답 입력 영역이 원래 자리에서 옆으로 움직인다")
    void shakeMovesAnswerArea() {
        // given
        effectLayer.shake(START);

        // when: 한 번 흔드는 주기의 1/4쯤(가장 멀리 간 때)
        effectLayer.tick(START + 28);

        // then
        assertNotEquals(16, answerArea.getX());
        assertEquals(400, answerArea.getY());
    }

    @Test
    @DisplayName("흔들기가 끝나면 답 입력 영역이 원래 자리로 돌아온다")
    void shakeReturnsAnswerAreaToPlace() {
        // given
        effectLayer.shake(START);
        effectLayer.tick(START + 28);

        // when
        effectLayer.tick(ALL_DONE);

        // then
        assertEquals(16, answerArea.getX());
    }

    @Test
    @DisplayName("흔드는 중에 창 크기가 바뀌어 답 입력 영역이 옮겨지면 끝난 뒤 새 자리에 놓인다")
    void shakeEndsAtNewPlaceAfterResize() {
        // given: 흔드는 중에 layoutAreas가 영역을 새 자리에 놓았다
        effectLayer.shake(START);
        effectLayer.tick(START + 28);
        answerArea.setLocation(40, 500);

        // when
        effectLayer.tick(START + 56);
        effectLayer.tick(ALL_DONE);

        // then
        assertEquals(40, answerArea.getX());
        assertEquals(500, answerArea.getY());
    }

    @Test
    @DisplayName("스티커·도장·흔들기를 한꺼번에 시작해도 모두 끝나면 타이머가 멈춘다")
    void timerStopsWhenAllEffectsEnd() {
        // given
        effectLayer.popSticker("문제 3", UiTheme.YELLOW, START);
        effectLayer.stamp("땡!", "-1점", UiTheme.RED, START);
        effectLayer.shake(START);

        // when
        effectLayer.tick(ALL_DONE);

        // then: 연출이 없을 때 화면을 계속 다시 그리지 않는다
        assertFalse(effectLayer.isPlaying());
    }

    @Test
    @DisplayName("연출 층은 마우스 리스너가 없고 포커스를 받지 않아 클릭·키 입력이 밑의 영역으로 간다")
    void effectLayerDoesNotTakeInput() {
        // then: 리스너가 없는 컴포넌트는 Swing이 마우스 이벤트 대상으로 고르지 않는다
        assertEquals(0, effectLayer.getMouseListeners().length);
        assertFalse(effectLayer.isFocusable());
    }

    @Test
    @DisplayName("다른 사람이 틀리면 내 화면에는 도장·흔들기가 나오지 않는다")
    void otherPlayersWrongAnswerShowsNothing() {
        // given
        effectLayer.setMyNickname("이건");

        // when
        effectLayer.onResult(Message.parse("RESULT|주성;오답;-1"));

        // then: 남이 틀린 건 채팅 [시스템]으로만 안다
        assertFalse(effectLayer.isPlaying());
        assertEquals(16, answerArea.getX());
    }

    @Test
    @DisplayName("내가 틀리면 답 입력 영역을 흔든다")
    void myWrongAnswerShakesAnswerArea() {
        // given
        effectLayer.setMyNickname("이건");

        // when: 흔들기 시작 직후(한 번 흔드는 주기의 1/4쯤)
        effectLayer.onResult(Message.parse("RESULT|이건;오답;-1"));
        effectLayer.tick(System.currentTimeMillis() + 28);

        // then
        assertNotEquals(16, answerArea.getX());
    }

    @Test
    @DisplayName("다른 사람이 맞히면 내 화면에도 정답 도장이 나온다")
    void otherPlayersCorrectAnswerShowsStamp() {
        // given
        effectLayer.setMyNickname("이건");

        // when
        effectLayer.onResult(Message.parse("RESULT|주성;정답;2"));

        // then: 정답 공개는 모두에게 (UI 명세서 S9)
        assertTrue(effectLayer.isPlaying());
        assertEquals(16, answerArea.getX());
    }
}
