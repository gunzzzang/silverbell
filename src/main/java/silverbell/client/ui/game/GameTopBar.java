package silverbell.client.ui.game;

import java.awt.BorderLayout;

import javax.swing.JLabel;
import javax.swing.JPanel;

import silverbell.client.net.MessageRouter;
import silverbell.client.ui.UiTheme;
import silverbell.common.GameConfig;
import silverbell.common.Message;
import silverbell.common.MessageType;

/**
 * 게임 화면 맨 위 줄: 왼쪽 「실버벨」, 오른쪽 「3번째 문제 / 10」 (#26 시안).
 * 문제 영역({@link QuestionPanel}) 칠판 바깥이라 따로 둔다.
 */
class GameTopBar extends JPanel {

    private final JLabel lblProgress = new JLabel(" ");

    GameTopBar() {
        super(new BorderLayout());
        setOpaque(false);

        JLabel lblLogo = new JLabel("실버벨");
        lblLogo.setFont(UiTheme.title(24f));
        lblLogo.setForeground(UiTheme.INK);
        add(lblLogo, BorderLayout.WEST);

        lblProgress.setFont(UiTheme.title(17f));
        lblProgress.setForeground(UiTheme.SUB_TEXT);
        add(lblProgress, BorderLayout.EAST);
    }

    /**
     * 이 영역이 받을 메시지를 등록한다. {@link GameScreen}이 접속 전에 한 번 부른다.
     *
     * <pre>
     * QUESTION   「n번째 문제 / 10」
     * COUNTDOWN  새 판 시작 → 지우기
     * </pre>
     */
    void register(MessageRouter router) {
        router.on(MessageType.QUESTION, message -> showProgress(message));
        router.on(MessageType.COUNTDOWN, message -> lblProgress.setText(" "));
    }

    /** {@code QUESTION|번호;...}의 첫 값이 몇 번째 문제인지 */
    private void showProgress(Message message) {
        String number = message.values(2)[0].strip();
        lblProgress.setText(number + "번째 문제 / " + GameConfig.QUESTIONS_PER_GAME);
    }
}
