package silverbell.client.ui.game;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;

import javax.swing.JPanel;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import silverbell.client.ui.UiTheme;

/**
 * 게임 화면 연출 (#30). 연출이 끝나면 화면이 원래대로 돌아오고, 연출이 입력을 가로채지 않는지 확인한다.
 * 타이머를 기다리지 않고 {@code tick(시각)}을 바로 불러 시간을 진행시킨다.
 */
class EffectLayerTest {

    private static final long START = 1_000_000L;
    /** 흔들기(450ms)·확대(1000ms)·번쩍(600ms)·떠오르기(1100ms)가 모두 끝난 시각 */
    private static final long ALL_DONE = START + 2000;

    private final JPanel answerArea = new JPanel();
    private EffectLayer effectLayer;

    @BeforeEach
    void setUp() {
        answerArea.setBounds(16, 400, 600, 150);
        effectLayer = new EffectLayer(new JPanel(), answerArea, new JPanel());
    }

    @AfterEach
    void stopTimer() {
        effectLayer.tick(ALL_DONE); // 남은 연출을 끝내 타이머 스레드를 멈춘다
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
    @DisplayName("확대·번쩍·흔들기·떠오르기를 한꺼번에 시작해도 모두 끝나면 타이머가 멈춘다")
    void timerStopsWhenAllEffectsEnd() {
        // given
        effectLayer.zoom("문제 3", UiTheme.CHALK, START);
        effectLayer.flash(START);
        effectLayer.shake(START);
        effectLayer.floatScore("+2", UiTheme.GREEN, START);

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
}
