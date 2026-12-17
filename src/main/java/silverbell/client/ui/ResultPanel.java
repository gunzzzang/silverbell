package silverbell.client.ui;

import java.awt.BorderLayout;
import java.awt.Component;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;

import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.SwingConstants;
import javax.swing.table.DefaultTableCellRenderer;
import javax.swing.table.DefaultTableModel;
import javax.swing.table.JTableHeader;

import silverbell.common.GameConfig;
import silverbell.common.Message;

/**
 * 한 판 종료 후 전원의 최종 순위·닉네임·점수를 보여주는 결과 화면 (#20, F3).
 *
 * <p>모양(#26): 위 칠판에 「최종 순위」와 「게임 끝! 1등 ○○(n점)」(UI 명세서 M13), 가운데 종이 카드에 순위 표(1위 줄은 노랗게),
 * 아래 노란 버튼.
 */
public class ResultPanel extends JPanel {

    private static final int ROW_HEIGHT = 44;

    private final DefaultTableModel tableModel;
    /** 칠판의 「게임 끝! 1등 ○○(n점)」 */
    private final JLabel winnerLabel = new JLabel(" ", SwingConstants.CENTER);
    private final JPanel southPanel = new JPanel(new FlowLayout(FlowLayout.CENTER, 16, 0)); // 버튼 사이 16
    /** 「한 판 더」·「나가기」 두 버튼을 같은 크기로 (#26) */
    private static final Dimension BUTTON_SIZE = new Dimension(180, 52);

    public ResultPanel(Runnable onBackToLobby) {
        setLayout(new BorderLayout(16, 16));
        setBorder(BorderFactory.createEmptyBorder(60, 80, 24, 80));
        setBackground(UiTheme.BACKGROUND);

        JPanel board = new CardPanel(new BorderLayout(0, 4), UiTheme.WOOD, UiTheme.CHALKBOARD);
        JLabel titleLabel = new JLabel("최종 순위", SwingConstants.CENTER);
        titleLabel.setFont(UiTheme.title(44f));
        titleLabel.setForeground(UiTheme.CHALK);
        board.add(titleLabel, BorderLayout.CENTER);
        winnerLabel.setFont(UiTheme.body(Font.BOLD, 20)); // 1등 닉네임이 들어가서 본문 글꼴 (UiTheme 참고)
        winnerLabel.setForeground(UiTheme.CHALK_SUB);
        board.add(winnerLabel, BorderLayout.SOUTH);

        StickerLabel sticker = new StickerLabel("한 판 끝!"); // 칠판 오른쪽 위 스티커 (#26 시안)
        JPanel stickerColumn = new JPanel(new BorderLayout());
        stickerColumn.setOpaque(false);
        stickerColumn.add(sticker, BorderLayout.NORTH);
        board.add(stickerColumn, BorderLayout.EAST);
        board.add(Box.createRigidArea(sticker.getPreferredSize()), BorderLayout.WEST); // 같은 너비를 왼쪽에도 비워 제목이 가운데에 오게
        add(board, BorderLayout.NORTH);

        String[] columns = {"순위", "닉네임", "점수"};
        tableModel = new DefaultTableModel(columns, 0) {
            @Override
            public boolean isCellEditable(int row, int column) {
                return false;
            }
        };

        JTable table = new JTable(tableModel);
        table.setRowHeight(ROW_HEIGHT);
        table.setPreferredScrollableViewportSize(new Dimension(0, ROW_HEIGHT * GameConfig.MAX_PLAYERS)); // 최대 인원만큼만 높이를 잡아 빈 칸이 크게 남지 않게
        table.setFont(UiTheme.body(Font.BOLD, 18)); // 닉네임은 사람이 정한 글이라 본문 글꼴 (UiTheme 참고)
        table.setForeground(UiTheme.INK);
        table.setBackground(UiTheme.PAPER);
        table.setShowVerticalLines(false);
        table.setGridColor(UiTheme.FIELD_LINE);
        table.setFocusable(false);
        table.setRowSelectionAllowed(false);
        table.setDefaultRenderer(Object.class, new DefaultTableCellRenderer() { // 1위 줄만 노랗게 (동점이면 여러 줄)
            @Override
            public Component getTableCellRendererComponent(JTable table, Object value, boolean isSelected,
                                                           boolean hasFocus, int row, int column) {
                super.getTableCellRendererComponent(table, value, false, false, row, column);
                boolean first = "1위".equals(table.getValueAt(row, 0));
                boolean scoreColumn = column == 2;
                setBackground(first ? UiTheme.YELLOW_LIGHT : UiTheme.PAPER);
                setHorizontalAlignment(scoreColumn ? SwingConstants.RIGHT : SwingConstants.LEFT); // 점수는 오른쪽 끝 (시안)
                setForeground(scoreColumn && String.valueOf(value).startsWith("-") ? UiTheme.RED : UiTheme.INK); // 마이너스 점수는 빨강
                setBorder(BorderFactory.createEmptyBorder(0, 12, 0, 12));
                return this;
            }
        });

        JTableHeader header = table.getTableHeader();
        header.setFont(UiTheme.title(16f));
        header.setForeground(UiTheme.SUB_TEXT);
        header.setBackground(UiTheme.PAPER);
        header.setReorderingAllowed(false);

        JScrollPane scroll = new JScrollPane(table);
        scroll.setBorder(BorderFactory.createEmptyBorder());
        scroll.getViewport().setBackground(UiTheme.PAPER);
        scroll.getVerticalScrollBar().setUI(new ThemeScrollBarUI()); // 기본 파란 스크롤바 대신 테마 색
        JPanel tableCard = new CardPanel(new BorderLayout(), UiTheme.PAPER);
        tableCard.add(scroll, BorderLayout.CENTER);
        JPanel tableArea = new JPanel(new BorderLayout(0, 16)); // 표 카드 바로 아래 버튼, 남는 높이는 맨 아래에 비워 둔다 (#26 시안)
        tableArea.setOpaque(false);
        tableArea.add(tableCard, BorderLayout.NORTH);
        add(tableArea, BorderLayout.CENTER);

        JButton lobbyButton = new ThemeButton("대기실로 돌아가기");
        lobbyButton.setFont(UiTheme.title(22f));
        lobbyButton.addActionListener(e -> onBackToLobby.run());

        southPanel.setOpaque(false);
        southPanel.add(lobbyButton);
        tableArea.add(southPanel, BorderLayout.CENTER);
    }

    public ResultPanel(Runnable onBackToLobby, Runnable onExit) {
        this(onBackToLobby);
        JButton againButton = (JButton) southPanel.getComponent(0);
        againButton.setText("한 판 더");
        againButton.setPreferredSize(BUTTON_SIZE);
        JButton exitButton = new ThemeButton("나가기", UiTheme.PAPER); // 「한 판 더」(노랑)와 구분되게 종이색 (#26)
        exitButton.setFont(UiTheme.title(22f));
        exitButton.setPreferredSize(BUTTON_SIZE);
        exitButton.addActionListener(e -> onExit.run());
        southPanel.add(exitButton);
    }

    /**
     * 서버가 보낸 END 메시지(형식: END|1:주성:30;2:이건:20)를 파싱해 표를 갱신한다.
     */
    public void updateRankings(Message message) {
        tableModel.setRowCount(0);
        winnerLabel.setText(" ");
        String body = message.body();
        if (body == null || body.isBlank()) {
            return;
        }

        String[] entries = body.split(";");
        for (String entry : entries) {
            String[] parts = entry.split(":");
            if (parts.length == 3) {
                if (tableModel.getRowCount() == 0) { // 첫 줄이 1등 (UI 명세서 M13)
                    winnerLabel.setText("게임 끝! 1등 " + parts[1] + " (" + parts[2] + "점)");
                }
                tableModel.addRow(new Object[]{
                        parts[0] + "위",
                        parts[1],
                        parts[2] + "점"
                });
            }
        }
    }
}