package silverbell.client.ui;

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;

import javax.swing.JPanel;

/**
 * 은색 탁상 호출벨 그림 (#26). 「실버벨」 이름에 맞춘 그림으로, 타이틀 화면에 쓰고 벨 영역(#27)에서도 같이 쓴다.
 * 이미지 파일 없이 {@code paintComponent}에서 도형으로 그린다(수업 {@code ShootingGame} 방식).
 *
 * <p>150×124 크기를 기준으로 좌표를 적고, 실제 크기에 맞춰 늘리거나 줄여서 그린다.
 */
public class DeskBell extends JPanel {

    private static final int BASE_WIDTH = 150;
    private static final int BASE_HEIGHT = 124;
    private static final Color SILVER = new Color(0xC7CDD4);
    private static final Color SHINE = new Color(0xF3F5F7);
    private static final Color BUTTON = new Color(0xD93A2F);
    private static final Color STAND = new Color(0x3A3A3A);

    /** 화면에 그릴 너비. 높이는 비율에 맞춰 정한다 */
    public DeskBell(int width) {
        setOpaque(false);
        setPreferredSize(new Dimension(width, width * BASE_HEIGHT / BASE_WIDTH));
    }

    @Override
    protected void paintComponent(Graphics g) {
        super.paintComponent(g);
        Graphics2D g2 = (Graphics2D) g.create();
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON); // 곡선이 계단처럼 깨지지 않게
        g2.scale(getWidth() / (double) BASE_WIDTH, getHeight() / (double) BASE_HEIGHT);           // 150×124 좌표를 실제 크기로 늘리기
        g2.setStroke(new BasicStroke(2.5f));                                                       // 테두리 선 두께

        // 맨 위 누르는 단추와 기둥
        g2.setColor(BUTTON);
        g2.fillRoundRect(62, 8, 26, 12, 6, 6);
        g2.setColor(SILVER);
        g2.fillRect(72, 18, 6, 12);
        g2.setColor(UiTheme.INK);
        g2.drawRoundRect(62, 8, 26, 12, 6, 6);
        g2.drawRect(72, 18, 6, 12);

        // 반구 모양 종 (타원의 위쪽 절반)
        g2.setColor(SILVER);
        g2.fillArc(22, 30, 106, 132, 0, 180);
        g2.setColor(UiTheme.INK);
        g2.drawArc(22, 30, 106, 132, 0, 180);

        // 빛 반사
        g2.setColor(SHINE);
        g2.setStroke(new BasicStroke(7f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        g2.drawArc(40, 44, 70, 104, 110, 55);

        // 받침
        g2.setStroke(new BasicStroke(2.5f));
        g2.setColor(STAND);
        g2.fillRoundRect(10, 96, 130, 16, 6, 6);
        g2.setColor(UiTheme.INK);
        g2.drawRoundRect(10, 96, 130, 16, 6, 6);
        g2.dispose();
    }
}
