package silverbell.client.ui;

import java.awt.Dimension;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.Rectangle;
import java.awt.RenderingHints;

import javax.swing.JButton;
import javax.swing.JComponent;
import javax.swing.plaf.basic.BasicScrollBarUI;

/**
 * 채팅창 스크롤바를 테마 색으로 그린다 (#26). 기본(Metal) 스크롤바는 파란 그러데이션이라 종이 카드와 안 어울린다.
 * 바탕은 종이색, 움직이는 막대는 둥근 베이지 막대, 위·아래 화살표 버튼은 없앤다.
 * 수업 밖 {@code BasicScrollBarUI} (CLAUDE.md 5절).
 */
public class ThemeScrollBarUI extends BasicScrollBarUI {

    /** 스크롤바 두께(px) */
    private static final int THICKNESS = 10;

    @Override
    public Dimension getPreferredSize(JComponent c) {
        return new Dimension(THICKNESS, THICKNESS);
    }

    @Override
    protected JButton createDecreaseButton(int orientation) {
        return createZeroButton();
    }

    @Override
    protected JButton createIncreaseButton(int orientation) {
        return createZeroButton();
    }

    /** 화살표 버튼 자리를 없애려고 크기 0인 버튼을 돌려준다 */
    private JButton createZeroButton() {
        JButton button = new JButton();
        button.setPreferredSize(new Dimension(0, 0));
        button.setMinimumSize(new Dimension(0, 0));
        button.setMaximumSize(new Dimension(0, 0));
        return button;
    }

    @Override
    protected void paintTrack(Graphics g, JComponent c, Rectangle trackBounds) {
        g.setColor(UiTheme.PAPER); // 카드 바탕과 같은 색이라 막대만 보인다
        g.fillRect(trackBounds.x, trackBounds.y, trackBounds.width, trackBounds.height);
    }

    @Override
    protected void paintThumb(Graphics g, JComponent c, Rectangle thumbBounds) {
        if (thumbBounds.isEmpty() || !scrollbar.isEnabled()) {
            return;
        }
        Graphics2D g2 = (Graphics2D) g.create();
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON); // 둥근 끝이 계단처럼 깨지지 않게
        g2.setColor(isDragging ? UiTheme.SUB_TEXT : UiTheme.FIELD_LINE); // 끄는 중에는 조금 진하게
        g2.fillRoundRect(thumbBounds.x + 2, thumbBounds.y + 2, thumbBounds.width - 4, thumbBounds.height - 4, 6, 6);
        g2.dispose();
    }
}
