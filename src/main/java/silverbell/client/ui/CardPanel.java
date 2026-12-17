package silverbell.client.ui;

import java.awt.Color;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.LayoutManager;
import java.awt.RenderingHints;

import javax.swing.BorderFactory;
import javax.swing.JPanel;

/**
 * 종이 카드·칠판 모양 패널 (#26). 진한 테두리와 오른쪽 아래로 밀린 그림자를 직접 그린다
 * (수업 {@code ShootingGame}처럼 {@code paintComponent}를 덮어써서 그리기).
 *
 * <p>틀 색을 주면 그 색으로 두꺼운 틀을 칠하고 안쪽을 한 번 더 칠해서 나무 틀 칠판이 된다.
 * 안쪽 색은 보통 패널처럼 {@code setBackground}로 바꿀 수 있다(답 입력 영역의 내 차례·정답·오답 색, #27).
 * 안에 넣는 컴포넌트는 바탕을 투명({@code setOpaque(false)})하게 하거나 안쪽 색과 같게 둔다.
 */
public class CardPanel extends JPanel {

    /** 칠판 나무 틀 두께 */
    private static final int FRAME = 8;
    /** 테두리(또는 틀)와 안에 넣은 컴포넌트 사이 여백 */
    private static final int PADDING = 10;

    /** 칠판 나무 틀 색. {@code null}이면 틀 없는 종이 카드 */
    private final Color frameColor;

    /** 종이 카드 */
    public CardPanel(LayoutManager layout, Color fillColor) {
        this(layout, null, fillColor);
    }

    /** 틀이 있는 카드 (예: 나무 틀 칠판) */
    public CardPanel(LayoutManager layout, Color frameColor, Color fillColor) {
        super(layout);
        this.frameColor = frameColor;
        setBackground(fillColor);  // 안쪽 색 (paintComponent가 이 색으로 칠한다)
        setOpaque(false); // 둥근 모서리·그림자 바깥은 뒤 화면 바탕이 보이게

        int inset = (frameColor == null ? UiTheme.BORDER : FRAME) + PADDING;
        setBorder(BorderFactory.createEmptyBorder( // 그림자 자리만큼 오른쪽·아래를 더 띄운다
                inset, inset + 4, inset + UiTheme.SHADOW, inset + 4 + UiTheme.SHADOW));
    }

    @Override
    protected void paintComponent(Graphics g) {
        super.paintComponent(g);
        Graphics2D g2 = (Graphics2D) g.create(); // 그리기 설정을 바꿔도 원래 g에 남지 않게 복사본에 그린다
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON); // 둥근 모서리가 계단처럼 깨지지 않게

        int w = getWidth() - UiTheme.SHADOW;
        int h = getHeight() - UiTheme.SHADOW;
        int arc = UiTheme.RADIUS;
        int b = UiTheme.BORDER;

        g2.setColor(UiTheme.INK);
        g2.fillRoundRect(UiTheme.SHADOW, UiTheme.SHADOW, w, h, arc, arc); // 그림자
        g2.fillRoundRect(0, 0, w, h, arc, arc);                           // 테두리 (진하게 칠하고 안쪽을 덮는다)

        g2.setColor(frameColor != null ? frameColor : getBackground());
        g2.fillRoundRect(b, b, w - 2 * b, h - 2 * b, arc - b, arc - b);
        if (frameColor != null) {
            g2.setColor(getBackground());
            g2.fillRect(FRAME, FRAME, w - 2 * FRAME, h - 2 * FRAME); // 틀 안쪽 (칠판 면)
        }
        g2.dispose();
    }
}
