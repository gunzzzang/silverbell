package silverbell.client.ui;

import java.awt.BorderLayout;
import java.awt.Font;

import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.SwingConstants;
import javax.swing.table.DefaultTableModel;

import silverbell.common.Message;

/**
 * 한 판 종료 후 전원의 최종 순위·닉네임·점수를 보여주는 결과 화면 (#20, F3).
 * 꾸미기는 M4(#26)에서 진행한다.
 */
public class ResultPanel extends JPanel {

    private final DefaultTableModel tableModel;
    private final JPanel southPanel;

    public ResultPanel(Runnable onBackToLobby) {
        setLayout(new BorderLayout(12, 12));
        setBorder(BorderFactory.createEmptyBorder(24, 24, 24, 24));

        JLabel titleLabel = new JLabel("최종 순위", SwingConstants.CENTER);
        titleLabel.setFont(new Font(Font.SANS_SERIF, Font.BOLD, 22));
        add(titleLabel, BorderLayout.NORTH);

        String[] columns = {"순위", "닉네임", "점수"};
        tableModel = new DefaultTableModel(columns, 0) {
            @Override
            public boolean isCellEditable(int row, int column) {
                return false;
            }
        };

        JTable table = new JTable(tableModel);
        table.setRowHeight(28);
        add(new JScrollPane(table), BorderLayout.CENTER);

        JButton lobbyButton = lobbyButton = new JButton("대기실로 돌아가기");
        lobbyButton.addActionListener(e -> onBackToLobby.run());

        southPanel = new JPanel();
        southPanel.add(lobbyButton);
        add(southPanel, BorderLayout.SOUTH);
    }

    public ResultPanel(Runnable onBackToLobby, Runnable onExit) {
        this(onBackToLobby);
        ((JButton) southPanel.getComponent(0)).setText("한 판 더");
        JButton exitButton = new JButton("나가기");
        exitButton.addActionListener(e -> onExit.run());
        southPanel.add(exitButton);
    }

    /**
     * 서버가 보낸 END 메시지(형식: END|1:주성:30;2:이건:20)를 파싱해 표를 갱신한다.
     */
    public void updateRankings(Message message) {
        tableModel.setRowCount(0);
        String body = message.body();
        if (body == null || body.isBlank()) {
            return;
        }

        String[] entries = body.split(";");
        for (String entry : entries) {
            String[] parts = entry.split(":");
            if (parts.length == 3) {
                tableModel.addRow(new Object[]{
                        parts[0] + "위",
                        parts[1],
                        parts[2] + "점"
                });
            }
        }
    }
}