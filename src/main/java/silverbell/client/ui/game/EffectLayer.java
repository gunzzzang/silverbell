package silverbell.client.ui.game;

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Font;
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
 * 게임 화면 연출 (#30, UI 명세서 H5). #26 칠판 테마의 스티커·도장 느낌으로 그린다.
 *
 * <pre>
 * 문제 등장  칠판 위에 노란 스티커 「문제 n」이 툭 튀어나왔다 사라짐 (마지막 문제는 「골든벨 문제!」)
 * 정답       답 카드에 초록 도장 「정답! / +n점」이 쾅 찍히고, 카드 테두리 초록 깜빡임 (모두에게. 남이 맞혔으면 「닉네임 +n점」)
 * 오답       내가 틀렸을 때만 빨간 도장 「땡! / -n점」, 카드 테두리 빨강 깜빡임 + 좌우 흔들림
 *            (남이 틀린 건 채팅 [시스템]으로만 알린다. UI 명세서 S7·S8)
 * </pre>
 *
 * <p>게임 화면 전체를 덮는 투명한 층으로, 다른 영역 위에 그리기만 한다. 수업 {@code ShootingGame}처럼
 * {@code javax.swing.Timer} 하나가 {@code actionPerformed}에서 연출을 한 칸씩 진행하고 {@code repaint()}한다.
 * 타이머는 화면 스레드(EDT)에서 짧게 돌고 끝나서, 연출 중에도 벨·채팅이 바로 반응한다.
 * 마우스 리스너가 없고 포커스도 안 받아서 클릭·키 입력은 밑의 영역으로 그대로 간다.
 * 연출이 없어도 게임 진행에는 영향이 없다(UI 명세서 2.3).
 */
class EffectLayer extends JComponent implements ActionListener {

    /** 한 칸 간격(ms). 1초에 약 60번 다시 그린다 */
    private static final int FRAME_MS = 16;

    /** 문제 스티커: 튀어나오는 시간, 전체 시간, 사라지는 시간, 글자 크기, 기울기(라디안) */
    private static final int STICKER_POP_MS = 260;
    private static final int STICKER_MS = 1000;
    private static final int STICKER_FADE_MS = 250;
    private static final float STICKER_FONT_SIZE = 34f;
    private static final double STICKER_TILT = Math.toRadians(-4);

    /** 도장: 찍히는 시간, 전체 시간, 사라지는 시간, 글자 크기, 기울기, 테두리 두께 */
    private static final int STAMP_HIT_MS = 180;
    private static final int STAMP_MS = 1300;
    private static final int STAMP_FADE_MS = 300;
    private static final float STAMP_FONT_SIZE = 46f;
    private static final int POINTS_FONT_SIZE = 22;
    private static final double STAMP_TILT = Math.toRadians(-8);
    private static final float STAMP_LINE = 5f;

    /** 답 카드 테두리 깜빡임: 전체 시간, 한 번 켜졌다 꺼지는 시간 */
    private static final int BLINK_MS = 600;
    private static final int BLINK_PERIOD_MS = 150;

    /** 오답 흔들림: 시간, 좌우로 가장 많이 움직이는 거리(px), 흔드는 횟수 */
    private static final int SHAKE_MS = 450;
    private static final int SHAKE_DISTANCE = 20;
    private static final int SHAKE_TIMES = 4;

    private final JComponent questionArea;
    private final JComponent answerArea;
    private final Timer timer = new Timer(FRAME_MS, this);
    /** 내 닉네임. 오답 도장은 내가 틀렸을 때만 찍는다 */
    private String myNickname = "";

    // 지금 돌고 있는 연출. 시작 시각이 0이면 꺼진 것
    private String stickerText = "";
    private Color stickerColor = UiTheme.YELLOW;
    private long stickerStart;
    private String stampText = "";
    private String pointsText = "";
    private Color stampColor = UiTheme.GREEN;
    private long stampStart;
    private long shakeStart;
    /** 흔들기로 지금 옮겨 둔 거리와, 그렇게 옮긴 뒤의 x. 끝날 때 원래 자리로 되돌릴 때 쓴다 */
    private int shakeOffset;
    private int shakenX;

    /**
     * @param questionArea 문제 스티커를 띄울 영역 (문제 칠판)
     * @param answerArea   도장을 찍고 흔들 영역 (답 입력)
     */
    EffectLayer(JComponent questionArea, JComponent answerArea) {
        this.questionArea = questionArea;
        this.answerArea = answerArea;
        setOpaque(false);    // 밑의 화면이 비쳐 보이게
        setFocusable(false); // 스페이스바·Enter는 원래 영역이 받는다
    }

    /** 내 닉네임을 정한다. {@link GameScreen#setMyNickname}이 부른다 */
    void setMyNickname(String nickname) {
        myNickname = nickname;
    }

    /**
     * 연출을 시작할 메시지를 등록한다. {@link GameScreen}이 접속 전에 한 번 부른다.
     *
     * <pre>
     * QUESTION  문제 스티커
     * RESULT    정답: 초록 「정답!」 도장 / 내 오답·시간 초과: 빨간 「땡!」 도장 + 흔들기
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
            popSticker("골든벨 문제!", UiTheme.YELLOW, System.currentTimeMillis());
        } else {
            popSticker("문제 " + number, UiTheme.YELLOW, System.currentTimeMillis());
        }
    }

    /** {@code RESULT|누가;판정;얻은 점수}. 테스트에서도 바로 부른다 */
    void onResult(Message message) {
        String[] values = message.values(3);
        if (values.length < 3) {
            return;
        }
        String who = values[0].strip();
        String points = values[2].strip();
        boolean mine = who.equals(myNickname);
        long now = System.currentTimeMillis();
        if (AnswerResult.CORRECT.equals(values[1])) {
            stamp("정답!", (mine ? "" : who + " ") + "+" + points + "점", UiTheme.GREEN, now);
        } else if (mine) {
            stamp("땡!", points + "점", UiTheme.RED, now);
            shake(now);
        }
    }

    /** 칠판 위에 스티커를 튀어나오게 한다 */
    void popSticker(String text, Color color, long now) {
        stickerText = text;
        stickerColor = color;
        stickerStart = now;
        play();
    }

    /** 답 카드 가운데에 도장을 찍고, 카드 테두리를 같은 색으로 깜빡인다 */
    void stamp(String text, String points, Color color, long now) {
        stampText = text;
        pointsText = points;
        stampColor = color;
        stampStart = now;
        play();
    }

    /** 답 카드를 좌우로 흔든다 */
    void shake(long now) {
        if (shakeStart == 0) { // 이미 흔드는 중이면 옮겨 둔 거리를 그대로 이어 간다
            shakeOffset = 0;
            shakenX = answerArea.getX();
        }
        shakeStart = now;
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
        if (stickerStart != 0 && now - stickerStart >= STICKER_MS) {
            stickerStart = 0;
        }
        if (stampStart != 0 && now - stampStart >= STAMP_MS) {
            stampStart = 0;
        }
        moveShake(now);
        if (stickerStart == 0 && stampStart == 0 && shakeStart == 0) {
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
        if (stampStart != 0) {
            paintBlink(g2, now - stampStart);
            paintStamp(g2, now - stampStart);
        }
        if (stickerStart != 0) {
            paintSticker(g2, now - stickerStart);
        }
        g2.dispose();
    }

    /**
     * 칠판 윗변 가운데에 걸친 기울어진 노란 스티커(#26 시안의 골든벨 스티커처럼 틀에 걸친다).
     * 처음 260ms 동안 작게 시작해 살짝 크게 튀었다가 제 크기로 돌아오고, 마지막 250ms 동안 흐려진다.
     */
    private void paintSticker(Graphics2D g2, long elapsed) {
        int alpha = fadeOut(elapsed, STICKER_MS, STICKER_FADE_MS);
        Rectangle area = questionArea.getBounds();
        Graphics2D g = (Graphics2D) g2.create();
        g.translate(area.x + area.width / 2.0, area.y + 16); // 칠판 윗변에 걸치게, 스티커 가운데를 축으로
        g.rotate(STICKER_TILT);
        double scale = bounce(elapsed, STICKER_POP_MS);
        g.scale(scale, scale);

        g.setFont(UiTheme.title(STICKER_FONT_SIZE)); // 우리가 정한 글만 나와서 Jua (UiTheme 참고)
        FontMetrics fm = g.getFontMetrics();
        int w = fm.stringWidth(stickerText) + 48;
        int h = fm.getHeight() + 16;
        int x = -w / 2;
        int y = -h / 2;
        g.setColor(withAlpha(UiTheme.INK, alpha));
        g.fillRect(x + 5, y + 5, w, h); // 그림자 (#26 스티커처럼 각진 모양)
        g.setColor(withAlpha(stickerColor, alpha));
        g.fillRect(x, y, w, h);
        g.setStroke(new BasicStroke(3f));
        g.setColor(withAlpha(UiTheme.INK, alpha));
        g.drawRect(x, y, w, h);
        g.drawString(stickerText, -fm.stringWidth(stickerText) / 2, y + 8 + fm.getAscent());
        g.dispose();
    }

    /** 답 카드 테두리를 도장 색으로 두 번 깜빡인다 */
    private void paintBlink(Graphics2D g2, long elapsed) {
        if (elapsed >= BLINK_MS || (elapsed / BLINK_PERIOD_MS) % 2 == 1) {
            return; // 꺼진 순간
        }
        Rectangle area = answerArea.getBounds();
        g2.setColor(stampColor);
        g2.setStroke(new BasicStroke(5f));
        g2.drawRoundRect(area.x, area.y, area.width - 5, area.height - 5, 12, 12); // 카드 그림자 자리는 빼고
    }

    /**
     * 답 카드 가운데에 기울어진 도장: 위에 「정답!」·「땡!」, 아래에 「+n점」.
     * 처음 180ms 동안 두 배 크기에서 제 크기로 쾅 내려찍히고, 마지막 300ms 동안 흐려진다.
     */
    private void paintStamp(Graphics2D g2, long elapsed) {
        int alpha = fadeOut(elapsed, STAMP_MS, STAMP_FADE_MS);
        Rectangle area = answerArea.getBounds();
        double hit = Math.min(1.0, elapsed / (double) STAMP_HIT_MS);
        double scale = 2.0 - hit; // 2배 → 1배

        Graphics2D g = (Graphics2D) g2.create();
        g.translate(area.x + area.width / 2.0, area.y + area.height * 0.6); // 「답 입력」 줄을 피해 조금 아래, 도장 가운데를 축으로
        g.rotate(STAMP_TILT);
        g.scale(scale, scale);
        FontMetrics big = g.getFontMetrics(UiTheme.title(STAMP_FONT_SIZE));
        FontMetrics small = g.getFontMetrics(UiTheme.body(Font.BOLD, POINTS_FONT_SIZE)); // 닉네임이 들어갈 수 있어서 본문 글꼴 (UiTheme 참고)
        int w = Math.max(big.stringWidth(stampText), small.stringWidth(pointsText)) + 48;
        int h = big.getHeight() + small.getHeight() + 8;
        int top = -h / 2;
        g.setColor(withAlpha(UiTheme.PAPER, alpha * 9 / 10)); // 밑의 버튼 글이 비치지 않을 만큼만 바탕
        g.fillRoundRect(-w / 2, top, w, h, 16, 16);
        g.setColor(withAlpha(stampColor, alpha));
        g.setStroke(new BasicStroke(STAMP_LINE));
        g.drawRoundRect(-w / 2, top, w, h, 16, 16);
        g.setFont(big.getFont());
        g.drawString(stampText, -big.stringWidth(stampText) / 2, top + 4 + big.getAscent());
        g.setFont(small.getFont());
        g.drawString(pointsText, -small.stringWidth(pointsText) / 2, top + 4 + big.getHeight() + small.getAscent());
        g.dispose();
    }

    /** 0에서 시작해 {@code popMs} 동안 1.15배까지 튀었다가 1배로 돌아온다. 그 뒤로는 1배 */
    private static double bounce(long elapsed, int popMs) {
        if (elapsed >= popMs) {
            return 1.0;
        }
        double t = elapsed / (double) popMs;
        if (t < 0.7) {
            return 0.3 + (1.15 - 0.3) * (t / 0.7); // 커지면서
        }
        return 1.15 - 0.15 * ((t - 0.7) / 0.3);    // 살짝 돌아온다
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
