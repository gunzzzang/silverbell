package silverbell.client.ui.game;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;

import java.awt.Color;
import java.awt.Component;
import java.awt.Container;

import javax.swing.SwingUtilities;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import silverbell.client.net.MessageRouter;
import silverbell.common.Message;

/**
 * 답 입력 영역 (#32 통합 테스트 중 발견). 「한 판 더」로 새 판이 시작될 때 지난 판 판정이 남지 않는지 확인한다.
 * 실제처럼 {@link MessageRouter}로 메시지를 보내고, 화면 고치기가 EDT에서 끝날 때까지 기다린 뒤 카드 바탕색을 본다.
 */
class AnswerPanelTest {

    private final MessageRouter router = new MessageRouter();
    private AnswerPanel answerPanel;
    private Color normalColor;

    @BeforeEach
    void setUp() throws Exception {
        GameScreen screen = new GameScreen(router, message -> { });
        screen.setMyNickname("이건");
        answerPanel = find(screen);
        normalColor = answerPanel.getBackground();
    }

    @Test
    @DisplayName("지난 판 마지막에 내가 틀린 뒤 새 판 카운트다운이 오면 답 카드가 평소 색으로 돌아온다")
    void countdownClearsLastResult() throws Exception {
        // given: 지난 판 마지막 문제에서 오답 → 한 판 끝
        send("QUESTION|10;단답형;2;20000;;;;;마지막 문제?");
        send("QUEUE|이건");
        send("TURN|이건;10000");
        send("RESULT|이건;오답;-2");
        send("REVEAL|정답");
        send("END|1:주성:1;2:이건:0");
        assertNotEquals(normalColor, answerPanel.getBackground()); // 오답 빨강이 남아 있다

        // when: 「한 판 더」로 새 판 카운트다운
        send("COUNTDOWN|3");

        // then
        assertEquals(normalColor, answerPanel.getBackground());
    }

    /** 라우터는 화면 고치기를 EDT로 넘기므로, 빈 일을 하나 기다려 앞의 고치기가 끝나게 한다 */
    private void send(String line) throws Exception {
        router.onMessage(Message.parse(line));
        SwingUtilities.invokeAndWait(() -> { });
    }

    private static AnswerPanel find(Container container) {
        for (Component c : container.getComponents()) {
            if (c instanceof AnswerPanel) {
                return (AnswerPanel) c;
            }
            if (c instanceof Container) {
                AnswerPanel found = find((Container) c);
                if (found != null) {
                    return found;
                }
            }
        }
        return null;
    }
}
