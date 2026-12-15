package silverbell.client.ui;

import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;

import javax.swing.BorderFactory;
import javax.swing.JLabel;
import javax.swing.SwingConstants;

/**
 * 칠판에 살짝 기울여 붙인 노란 스티커 (#26 시안의 「골든벨 문제! 점수 2배」·결과 화면 스티커).
 * 바탕·테두리·그림자는 {@code paintComponent}에서 직접 그리고, 글자는 원래 {@code JLabel}이 그린다.
 */
public class StickerLabel extends JLabel {

    /** 기울기(라디안). 손으로 붙인 느낌만 나게 조금만 */
    private static final double TILT = Math.toRadians(3);
    private static final int SHADOW = 2;

    public StickerLabel(String text) {
        super(text, SwingConstants.CENTER);
        setFont(UiTheme.title(18f));
        setForeground(UiTheme.INK);
        setBorder(BorderFactory.createEmptyBorder(6, 14, 6 + SHADOW, 14 + SHADOW)); // 기울여도 글자가 안 잘리게 여백
    }

    @Override
    protected void paintComponent(Graphics g) {
        Graphics2D g2 = (Graphics2D) g.create();
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON); // 기운 선이 계단처럼 깨지지 않게
        g2.rotate(TILT, getWidth() / 2.0, getHeight() / 2.0); // 가운데를 축으로 살짝 돌린다 (글자도 같이 돈다)

        int w = getWidth() - SHADOW - 4;
        int h = getHeight() - SHADOW - 4;
        g2.setColor(UiTheme.INK);
        g2.fillRect(2 + SHADOW, 2 + SHADOW, w, h);                       // 그림자
        g2.fillRect(2, 2, w, h);                                         // 테두리
        g2.setColor(UiTheme.YELLOW);
        g2.fillRect(2 + UiTheme.BORDER, 2 + UiTheme.BORDER, w - 2 * UiTheme.BORDER, h - 2 * UiTheme.BORDER);

        super.paintComponent(g2); // 글자 (돌린 g2에 그려서 스티커와 같이 기운다)
        g2.dispose();
    }
}
