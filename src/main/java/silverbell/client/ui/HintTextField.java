package silverbell.client.ui;

import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.Insets;
import java.awt.RenderingHints;

import javax.swing.JTextField;

/**
 * 비어 있을 때 안에 연한 안내 글을 보여 주는 입력칸 (#26 시안의 「내 차례가 되면 답을 쓰고 Enter」).
 * 글자를 쓰면 안내 글은 사라진다. 원래 입력칸을 그린 뒤 그 위에 {@code paintComponent}로 안내 글만 더 그린다.
 */
public class HintTextField extends JTextField {

    private final String hint;

    public HintTextField(String hint) {
        this.hint = hint;
    }

    @Override
    protected void paintComponent(Graphics g) {
        super.paintComponent(g); // 원래 입력칸 (바탕·글자·커서)
        if (!getText().isEmpty()) {
            return;
        }
        Graphics2D g2 = (Graphics2D) g.create();
        g2.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON); // 글자 가장자리를 부드럽게
        g2.setFont(getFont());
        g2.setColor(UiTheme.HINT);
        Insets insets = getInsets(); // 테두리·안쪽 여백 바로 안쪽에서 시작
        int baseline = (getHeight() - g2.getFontMetrics().getHeight()) / 2 + g2.getFontMetrics().getAscent(); // 세로 가운데
        g2.drawString(hint, insets.left, baseline);
        g2.dispose();
    }
}
