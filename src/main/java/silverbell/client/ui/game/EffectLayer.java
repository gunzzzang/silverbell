package silverbell.client.ui.game;

import java.awt.Color;
import java.awt.FontMetrics;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.Rectangle;
import java.awt.RenderingHints;
import java.awt.event.ActionEvent;
import java.awt.event.ActionListener;

import javax.swing.JComponent;
import javax.swing.Timer;

import silverbell.client.net.MessageRouter;
import silverbell.client.ui.UiTheme;
import silverbell.common.AnswerResult;
import silverbell.common.GameConfig;
import silverbell.common.Message;
import silverbell.common.MessageType;

/**
 * 게임 화면 연출 (#30, UI 명세서 H5): 문제 등장 확대, 정답 초록 번쩍, 오답 흔들림, 점수 떠오르기.
 * 게임 화면 전체를 덮는 투명한 층으로, 다른 영역 위에 그리기만 한다.
 *
 * <p>수업 {@code ShootingGame}처럼 {@code javax.swing.Timer} 하나가 {@code actionPerformed}에서 연출을 한 칸씩
 * 진행하고 {@code repaint()}한다. 타이머는 화면 스레드(EDT)에서 짧게 돌고 끝나서, 연출 중에도 벨·채팅이 바로 반응한다.
 * 마우스 리스너가 없고 포커스도 안 받아서 클릭·키 입력은 밑의 영역으로 그대로 간다.
 *
 * <p>연출이 없어도 게임 진행에는 영향이 없다(UI 명세서 2.3). 메시지 처리는 각 영역이 하고, 이 층은 보이기만 더한다.
 */
class EffectLayer extends JComponent implements ActionListener {

    /** 한 칸 간격(ms). 1초에 약 60번 다시 그린다 */
    private static final int FRAME_MS = 16;

    /** 「문제 n」 확대: 커지는 시간, 전체 시간, 글자 크기 */
    private static final int ZOOM_GROW_MS = 250;
    private static final int ZOOM_MS = 1000;
    private static final float ZOOM_FONT_SIZE = 64f;
    /** 칠판 나무 틀 두께. 확대하는 동안 틀 안쪽만 칠판색으로 덮는다 */
    private static final int BOARD_FRAME = 14;
    /** 정답 번쩍: 시간, 처음 진하기(0~255) */
    private static final int FLASH_MS = 600;
    private static final int FLASH_ALPHA = 110;
    /** 오답 흔들림: 시간, 좌우로 가장 많이 움직이는 거리(px), 흔드는 횟수 */
    private static final int SHAKE_MS = 450;
    private static final int SHAKE_DISTANCE = 10;
    private static final int SHAKE_TIMES = 4;
    /** 점수 떠오르기: 시간, 올라가는 거리(px), 글자 크기 */
    private static final int FLOAT_MS = 1100;
    private static final int FLOAT_RISE = 50;
    private static final float FLOAT_FONT_SIZE = 40f;

    private final JComponent questionArea;
    private final JComponent answerArea;
    private final JComponent scoreArea;
    private final Timer timer = new Timer(FRAME_MS, this);

    // 지금 돌고 있는 연출. 시작 시각이 0이면 꺼진 것
    private String zoomText = "";
    private Color zoomColor = UiTheme.CHALK;
    private long zoomStart;
    private long flashStart;
    private long shakeStart;
    /** 흔들기로 지금 옮겨 둔 거리와, 그렇게 옮긴 뒤의 x. 끝날 때 원래 자리로 되돌릴 때 쓴다 */
    private int shakeOffset;
    private int shakenX;
    private String floatText = "";
    private Color floatColor = UiTheme.GREEN;
    private long floatStart;

    /**
     * @param questionArea 「문제 n」을 가운데에 띄울 영역 (문제 칠판)
     * @param answerArea   오답일 때 흔들 영역 (답 입력)
     * @param scoreArea    얻은 점수를 띄울 영역 (점수판)
     */
    EffectLayer(JComponent questionArea, JComponent answerArea, JComponent scoreArea) {
        this.questionArea = questionArea;
        this.answerArea = answerArea;
        this.scoreArea = scoreArea;
        setOpaque(false);    // 밑의 화면이 비쳐 보이게
        setFocusable(false); // 스페이스바·Enter는 원래 영역이 받는다
    }

    /**
     * 연출을 시작할 메시지를 등록한다. {@link GameScreen}이 접속 전에 한 번 부른다.
     *
     * <pre>
     * QUESTION  「문제 n」 확대 (마지막 문제는 「골든벨 문제!」)
     * RESULT    정답: 초록 번쩍 + 「+n」 떠오르기 / 오답·시간 초과: 답 입력 흔들기 + 「-n」 떠오르기
     * </pre>
     */
    void register(MessageRouter router) {
        router.on(MessageType.QUESTION, message -> onQuestion(message));
        router.on(MessageType.RESULT, message -> onResult(message));
    }

    /** {@code QUESTION|번호;...}의 첫 값으로 「문제 n」 또는 「골든벨 문제!」 */
    private void onQuestion(Message message) {
        String number = message.values(2)[0].strip();
        if (String.valueOf(GameConfig.QUESTIONS_PER_GAME).equals(number)) {
            zoom("골든벨 문제!", UiTheme.YELLOW, System.currentTimeMillis());
        } else {
            zoom("문제 " + number, UiTheme.CHALK, System.currentTimeMillis());
        }
    }

    /** {@code RESULT|누가;판정;얻은 점수} */
    private void onResult(Message message) {
        String[] values = message.values(3);
        if (values.length < 3) {
            return;
        }
        String points = values[2].strip();
        long now = System.currentTimeMillis();
        if (AnswerResult.CORRECT.equals(values[1])) {
            flash(now);
            floatScore("+" + points, UiTheme.GREEN, now);
        } else {
            shake(now);
            floatScore(points, UiTheme.RED, now);
        }
    }

    /** 문제 칠판 가운데에 큰 글자를 작게 시작해 키웠다가 흐려지게 한다 */
    void zoom(String text, Color color, long now) {
        zoomText = text;
        zoomColor = color;
        zoomStart = now;
        play();
    }

    /** 화면 전체를 초록으로 한 번 번쩍인다 */
    void flash(long now) {
        flashStart = now;
        play();
    }

    /** 답 입력 영역을 좌우로 흔든다 */
    void shake(long now) {
        if (shakeStart == 0) { // 이미 흔드는 중이면 옮겨 둔 거리를 그대로 이어 간다
            shakeOffset = 0;
            shakenX = answerArea.getX();
        }
        shakeStart = now;
        play();
    }

    /** 점수판 위로 글자를 띄워 올린다 */
    void floatScore(String text, Color color, long now) {
        floatText = text;
        floatColor = color;
        floatStart = now;
        play();
    }

    private void play() {
        if (!timer.isRunning()) {
            timer.start(); // actionPerformed가 FRAME_MS마다 EDT에서 불린다
        }
    }

    /** 연출이 하나라도 돌고 있는지 */
    boolean isPlaying() {
        return timer.isRunning();
    }

    @Override
    public void actionPerformed(ActionEvent e) {
        tick(System.currentTimeMillis());
    }

    /**
     * {@code now} 시각에 맞춰 연출을 한 칸 진행한다. 끝난 연출은 끄고, 다 끝나면 타이머를 멈춘다.
     * 시각을 받아서 테스트에서 타이머 없이 바로 확인할 수 있다.
     */
    void tick(long now) {
        if (zoomStart != 0 && now - zoomStart >= ZOOM_MS) {
            zoomStart = 0;
        }
        if (flashStart != 0 && now - flashStart >= FLASH_MS) {
            flashStart = 0;
        }
        if (floatStart != 0 && now - floatStart >= FLOAT_MS) {
            floatStart = 0;
        }
        moveShake(now);
        if (zoomStart == 0 && flashStart == 0 && floatStart == 0 && shakeStart == 0) {
            timer.stop();
        }
        repaint();
    }

    /**
     * 흔들기: 원래 자리에서 좌우로 점점 작게 움직인다. 흔드는 중에 창 크기가 바뀌어
     * {@code layoutAreas}가 영역을 새 자리에 놓았으면(내가 옮긴 x와 다르면) 그 새 자리를 원래 자리로 삼는다.
     */
    private void moveShake(long now) {
        if (shakeStart == 0) {
            return;
        }
        long elapsed = now - shakeStart;
        int offset = 0;
        if (elapsed < SHAKE_MS) {
            double progress = elapsed / (double) SHAKE_MS;
            offset = (int) Math.round(Math.sin(progress * Math.PI * 2 * SHAKE_TIMES) * SHAKE_DISTANCE * (1 - progress));
        } else {
            shakeStart = 0;
        }
        int origin = answerArea.getX() == shakenX ? shakenX - shakeOffset : answerArea.getX();
        answerArea.setLocation(origin + offset, answerArea.getY());
        shakeOffset = offset;
        shakenX = origin + offset;
    }

    @Override
    protected void paintComponent(Graphics g) {
        long now = System.currentTimeMillis();
        Graphics2D g2 = (Graphics2D) g.create();
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);           // 글자·도형 가장자리를 부드럽게
        g2.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
        if (flashStart != 0) {
            float left = 1 - (now - flashStart) / (float) FLASH_MS; // 1 → 0으로 흐려진다
            g2.setColor(withAlpha(UiTheme.GREEN, (int) (FLASH_ALPHA * Math.max(0, left))));
            g2.fillRect(0, 0, getWidth(), getHeight());
        }
        if (zoomStart != 0) {
            paintZoom(g2, now - zoomStart);
        }
        if (floatStart != 0) {
            paintFloat(g2, now - floatStart);
        }
        g2.dispose();
    }

    /** 칠판을 덮고, 처음 250ms 동안 60% → 100% 크기로 커지고, 마지막 300ms 동안 흐려진다 */
    private void paintZoom(Graphics2D g2, long elapsed) {
        float grow = Math.min(1f, elapsed / (float) ZOOM_GROW_MS);
        float size = ZOOM_FONT_SIZE * (0.6f + 0.4f * grow);
        int alpha = fadeOut(elapsed, ZOOM_MS, 300);
        Rectangle area = questionArea.getBounds();
        g2.setColor(withAlpha(UiTheme.CHALKBOARD, alpha)); // 문제 글을 잠깐 덮어 「문제 n」만 보이게
        g2.fillRect(area.x + BOARD_FRAME, area.y + BOARD_FRAME, area.width - BOARD_FRAME * 2, area.height - BOARD_FRAME * 2);
        g2.setFont(UiTheme.title(size)); // 우리가 정한 글만 나와서 Jua (UiTheme 참고)
        FontMetrics fm = g2.getFontMetrics();
        int x = area.x + (area.width - fm.stringWidth(zoomText)) / 2;
        int y = area.y + (area.height - fm.getHeight()) / 2 + fm.getAscent();
        g2.setColor(withAlpha(UiTheme.INK, alpha));
        g2.drawString(zoomText, x + 3, y + 3); // 아래 그림자로 칠판 위에서도 또렷하게
        g2.setColor(withAlpha(zoomColor, alpha));
        g2.drawString(zoomText, x, y);
    }

    /** 점수판 가운데에서 50px 위로 올라가며 흐려진다 */
    private void paintFloat(Graphics2D g2, long elapsed) {
        float progress = Math.min(1f, elapsed / (float) FLOAT_MS);
        int alpha = fadeOut(elapsed, FLOAT_MS, 500);
        Rectangle area = scoreArea.getBounds();
        g2.setFont(UiTheme.title(FLOAT_FONT_SIZE));
        FontMetrics fm = g2.getFontMetrics();
        int x = area.x + (area.width - fm.stringWidth(floatText)) / 2;
        int y = area.y + area.height / 2 - (int) (FLOAT_RISE * progress);
        g2.setColor(withAlpha(UiTheme.INK, alpha));
        g2.drawString(floatText, x + 2, y + 2);
        g2.setColor(withAlpha(floatColor, alpha));
        g2.drawString(floatText, x, y);
    }

    /** 전체 {@code duration} 중 마지막 {@code fadeMs} 동안 255 → 0 */
    private static int fadeOut(long elapsed, int duration, int fadeMs) {
        long left = duration - elapsed;
        if (left >= fadeMs) {
            return 255;
        }
        return (int) Math.max(0, 255 * left / fadeMs);
    }

    private static Color withAlpha(Color color, int alpha) {
        return new Color(color.getRed(), color.getGreen(), color.getBlue(), alpha); // 4번째 값이 진하기(투명도)
    }
}
