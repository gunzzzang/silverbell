package silverbell.client.ui;

import java.awt.Color;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;

import javax.swing.BorderFactory;
import javax.swing.JButton;

/**
 * 테마 버튼 (#26): 노란(또는 종이색) 바탕에 진한 테두리와 그림자. 꺼지면 회색 바탕이 된다.
 * 바탕·테두리는 {@code paintComponent}에서 직접 그리고, 글자는 원래 {@code JButton}이 그린다.
 * 기본 버튼은 꺼졌을 때 바탕색이 안 바뀌어서, 「게임 시작」이 꺼진 걸 알아보기 어려웠다.
 * 답 입력 영역의 보기 버튼(#27)에서도 쓰려고 {@code public}으로 둔다.
 */
public class ThemeButton extends JButton {

    private final Color fillColor;

    /** 노란 강조 버튼 */
    public ThemeButton(String text) {
        this(text, UiTheme.YELLOW);
    }

    public ThemeButton(String text, Color fillColor) {
        super(text);
        this.fillColor = fillColor;
        setFont(UiTheme.title(20f));
        setForeground(UiTheme.INK);
        setContentAreaFilled(false); // 원래 버튼 바탕은 그리지 않는다 (아래 paintComponent가 그림)
        setFocusPainted(false);
        setBorder(BorderFactory.createEmptyBorder(8, 18, 8 + UiTheme.SHADOW, 18 + UiTheme.SHADOW)); // 그림자 자리만큼 더 띄운다
    }

    @Override
    protected void paintComponent(Graphics g) {
        Graphics2D g2 = (Graphics2D) g.create();
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON); // 둥근 모서리가 계단처럼 깨지지 않게

        int w = getWidth() - UiTheme.SHADOW;
        int h = getHeight() - UiTheme.SHADOW;
        int arc = UiTheme.RADIUS;
        int b = UiTheme.BORDER;

        g2.setColor(UiTheme.INK);
        g2.fillRoundRect(UiTheme.SHADOW, UiTheme.SHADOW, w, h, arc, arc); // 그림자
        g2.fillRoundRect(0, 0, w, h, arc, arc);                           // 테두리
        g2.setColor(isEnabled() ? fillColor : UiTheme.DISABLED);
        g2.fillRoundRect(b, b, w - 2 * b, h - 2 * b, arc - b, arc - b);   // 바탕
        g2.dispose();

        super.paintComponent(g); // 글자
    }
}
