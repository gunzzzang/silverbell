package silverbell.client.ui;

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.geom.Path2D;

import javax.swing.JPanel;

/**
 * 은색 탁상 호출벨 그림 (#26). 「실버벨」 이름에 맞춘 그림으로, 타이틀 로고와 게임 화면 벨 버튼(#27)이 같이 쓴다.
 * 이미지 파일 없이 {@code paintComponent}에서 도형으로 그린다(수업 {@code ShootingGame} 방식).
 *
 * <p>150×124 크기를 기준으로 좌표를 적고, 실제 크기에 맞춰 늘리거나 줄여서 그린다.
 * 그리는 코드는 {@link #paint(Graphics2D, int, int, boolean)} 한 곳에 두고, 이 패널과 벨 버튼이 같이 부른다.
 */
public class DeskBell extends JPanel {

    private static final int BASE_WIDTH = 150;
    private static final int BASE_HEIGHT = 124;
    private static final Color SILVER = new Color(0xC7CDD4);
    private static final Color SHINE = new Color(0xF3F5F7);
    private static final Color BUTTON = new Color(0xD93A2F);
    private static final Color STAND = new Color(0x3A3A3A);
    /** 꺼진 벨(누를 수 없을 때)은 전부 회색 */
    private static final Color OFF_BODY = new Color(0xD6D3CC);
    private static final Color OFF_DARK = new Color(0x9A958B);

    /** 타이틀 로고용 벨 그림. 높이는 비율에 맞춰 정한다 */
    DeskBell(int width) {
        setOpaque(false);
        setPreferredSize(preferredSize(width));
    }

    /** 너비에 맞는 벨 그림 크기 (150:124 비율) */
    public static Dimension preferredSize(int width) {
        return new Dimension(width, width * BASE_HEIGHT / BASE_WIDTH);
    }

    @Override
    protected void paintComponent(Graphics g) {
        super.paintComponent(g);
        Graphics2D g2 = (Graphics2D) g.create();
        paint(g2, getWidth(), getHeight(), true);
        g2.dispose();
    }

    /**
     * {@code width}×{@code height} 크기 안에 탁상벨을 비율 그대로 가운데에 그린다. {@code lit}이 {@code false}면 꺼진 벨이라 회색으로 그린다.
     * 넘겨받은 {@code g2}의 설정(크기 맞춤·선 두께)을 바꾸므로 복사본을 넘긴다.
     */
    public static void paint(Graphics2D g2, int width, int height, boolean lit) {
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON); // 곡선이 계단처럼 깨지지 않게
        double scale = Math.min(width / (double) BASE_WIDTH, height / (double) BASE_HEIGHT);       // 가로·세로 같은 비율 (창이 길어져도 벨이 늘어나지 않게)
        g2.translate((width - BASE_WIDTH * scale) / 2, (height - BASE_HEIGHT * scale) / 2);       // 남는 자리는 양쪽에 똑같이 비워 가운데에
        g2.scale(scale, scale);                                                                    // 150×124 좌표를 실제 크기로
        g2.setStroke(new BasicStroke(2.5f));                                                       // 테두리 선 두께

        // 맨 위 누르는 단추와 기둥
        g2.setColor(lit ? BUTTON : OFF_DARK);
        g2.fillRoundRect(62, 8, 26, 12, 6, 6);
        g2.setColor(lit ? SILVER : OFF_BODY);
        g2.fillRect(72, 18, 6, 12);
        g2.setColor(UiTheme.INK);
        g2.drawRoundRect(62, 8, 26, 12, 6, 6);
        g2.drawRect(72, 18, 6, 12);

        // 둥근 종 (#26 시안 그림과 같은 곡선: 양쪽 아래에서 올라가 위 가운데서 만난다)
        Path2D.Double dome = new Path2D.Double();
        dome.moveTo(22, 96);
        dome.curveTo(22, 52, 46, 30, 75, 30);
        dome.curveTo(104, 30, 128, 52, 128, 96);
        dome.closePath();
        g2.setColor(lit ? SILVER : OFF_BODY);
        g2.fill(dome);
        g2.setColor(UiTheme.INK);
        g2.draw(dome);

        // 빛 반사 (켜진 벨만)
        if (lit) {
            Path2D.Double shine = new Path2D.Double();
            shine.moveTo(42, 84);
            shine.curveTo(42, 58, 56, 44, 72, 40);
            g2.setColor(SHINE);
            g2.setStroke(new BasicStroke(7f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
            g2.draw(shine);
            g2.setStroke(new BasicStroke(2.5f));
        }

        // 받침
        g2.setColor(lit ? STAND : OFF_DARK);
        g2.fillRoundRect(10, 96, 130, 16, 6, 6);
        g2.setColor(UiTheme.INK);
        g2.drawRoundRect(10, 96, 130, 16, 6, 6);
    }
}
