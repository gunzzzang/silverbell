package silverbell.client.ui.game;

import java.awt.Color;
import java.awt.Dimension;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;

import javax.swing.JButton;

import silverbell.client.ui.UiTheme;

/**
 * 빨간 큰 원형 벨 버튼 (#27, UI 명세서 5절 「벨 버튼: 빨간색 큰 원형 버튼, 꺼지면 회색」).
 * 원과 그림자는 {@code paintComponent}에서 직접 그리고(수업 {@code ShootingGame} 방식), 글자는 원래 {@code JButton}이 그린다.
 * 누르기·끄기 같은 동작은 {@link BellPanel}이 정하고, 이 클래스는 모양만 맡는다.
 */
class RoundBellButton extends JButton {

    private static final Color BELL_RED = new Color(0xE53935);

    /** @param diameter 원 지름(px). 그림자 자리만큼 버튼이 조금 더 크다 */
    RoundBellButton(String text, int diameter) {
        super(text);
        setFont(UiTheme.title(diameter / 3f));
        setForeground(UiTheme.PAPER);
        setContentAreaFilled(false); // 원래 버튼 바탕(사각형)은 그리지 않는다
        setBorderPainted(false);
        setFocusPainted(false);
        Dimension size = new Dimension(diameter + UiTheme.SHADOW, diameter + UiTheme.SHADOW);
        setPreferredSize(size);
        setMinimumSize(size);
    }

    @Override
    protected void paintComponent(Graphics g) {
        Graphics2D g2 = (Graphics2D) g.create();
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON); // 원 테두리가 계단처럼 깨지지 않게

        int d = Math.min(getWidth(), getHeight()) - UiTheme.SHADOW; // 버튼이 늘어나도 원은 정원으로
        int x = (getWidth() - UiTheme.SHADOW - d) / 2;
        int y = (getHeight() - UiTheme.SHADOW - d) / 2;
        int b = UiTheme.BORDER;

        g2.setColor(UiTheme.INK);
        g2.fillOval(x + UiTheme.SHADOW, y + UiTheme.SHADOW, d, d); // 그림자
        g2.fillOval(x, y, d, d);                                   // 테두리
        g2.setColor(isEnabled() ? BELL_RED : UiTheme.DISABLED);   // 꺼지면 회색 (D6 재도전 금지도 이 색)
        g2.fillOval(x + b, y + b, d - 2 * b, d - 2 * b);
        g2.dispose();

        super.paintComponent(g); // 글자 「벨!」
    }
}
