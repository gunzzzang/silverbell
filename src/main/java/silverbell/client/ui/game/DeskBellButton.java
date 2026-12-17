package silverbell.client.ui.game;

import java.awt.Graphics;
import java.awt.Graphics2D;

import javax.swing.JButton;

import silverbell.client.ui.DeskBell;

/**
 * 탁상벨 그림 버튼 (#27, #26 시안). 켜져 있으면 은색 벨, 꺼지면(이미 울렸거나 틀렸으면) 회색 벨.
 * 그림은 타이틀 로고와 같은 {@link DeskBell#paint}를 쓰고, 이 클래스는 버튼 모양만 맡는다.
 * 누르기·끄기 같은 동작은 {@link BellPanel}이 정한다.
 */
class DeskBellButton extends JButton {

    /** @param width 벨 그림 너비(px). 높이는 그림 비율대로 */
    DeskBellButton(int width) {
        setContentAreaFilled(false); // 원래 버튼 바탕(사각형)은 그리지 않는다
        setBorderPainted(false);
        setFocusPainted(false);
        setPreferredSize(DeskBell.preferredSize(width));
    }

    @Override
    protected void paintComponent(Graphics g) {
        Graphics2D g2 = (Graphics2D) g.create(); // 그림이 크기 맞춤을 바꾸므로 복사본에 그린다
        DeskBell.paint(g2, getWidth(), getHeight(), isEnabled()); // 꺼지면 회색 (D6 재도전 금지도 이 모양)
        g2.dispose();
    }
}
