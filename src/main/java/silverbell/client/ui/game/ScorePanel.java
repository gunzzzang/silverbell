package silverbell.client.ui.game;

import java.awt.BorderLayout;
import java.awt.Component;
import java.awt.Font;
import java.util.ArrayList;
import java.util.List;

import javax.swing.BorderFactory;
import javax.swing.DefaultListModel;
import javax.swing.JLabel;
import javax.swing.JList;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.ListCellRenderer;
import javax.swing.SwingUtilities;

import silverbell.client.net.MessageRouter;
import silverbell.client.ui.CardPanel;
import silverbell.client.ui.UiTheme;
import silverbell.common.MessageType;

/**
 * 점수판 영역: 플레이어별 점수를 높은 순으로.
 * UI 명세서 S4 게임 화면 오른쪽 아래 (F2 점수판).
 *
 * <p><b>담당: 라인 A</b>. 이 영역은 이 클래스만 고친다. 다른 영역을 고칠 일이 생기면 그 담당과 먼저 이야기한다.
 *
 * <p>모양(#26 시안): 종이 카드({@link CardPanel})에 한 줄씩 「1위 · 닉네임 · 점수」. 1위 점수는 노란 칸, 마이너스 점수는 빨강.
 */
class ScorePanel extends CardPanel {

    /** 한 줄 = {순위, 닉네임, 점수}. 그리는 건 {@link ScoreRowRenderer}가 나눠서 한다 */
    private final DefaultListModel<String[]> scoreListModel = new DefaultListModel<>();
    private final JList<String[]> scoreList = new JList<>(scoreListModel);

    ScorePanel() {
        super(new BorderLayout(0, 6), UiTheme.PAPER);

        JLabel titleLabel = new JLabel("점수판");
        titleLabel.setFont(UiTheme.title(17f));
        titleLabel.setForeground(UiTheme.INK);
        add(titleLabel, BorderLayout.NORTH);

        scoreList.setBackground(UiTheme.PAPER);
        scoreList.setFixedCellHeight(26);
        scoreList.setFocusable(false);
        scoreList.setCellRenderer(new ScoreRowRenderer());

        JScrollPane scroll = new JScrollPane(scoreList);
        scroll.setBorder(BorderFactory.createEmptyBorder());
        scroll.getViewport().setBackground(UiTheme.PAPER);
        add(scroll, BorderLayout.CENTER);
    }

    /**
     * 이 영역이 받을 메시지를 등록한다. {@link GameScreen}이 접속 전에 한 번 부른다.
     *
     * <pre>
     * SCORE  사람별 점수를 높은 순으로 다시 그리기 (#12)
     * </pre>
     */
    void register(MessageRouter router) {
        router.on(MessageType.SCORE, msg -> {
            List<String[]> rows = parseScoreRows(msg.values(0));
            SwingUtilities.invokeLater(() -> updateScores(rows));
        });
    }

    private List<String[]> parseScoreRows(String[] tokens) {
        List<String[]> rows = new ArrayList<>();
        if (tokens == null) {
            return rows;
        }
        int rank = 1;
        for (String token : tokens) {
            int sep = token.lastIndexOf(':');
            if (sep <= 0 || sep == token.length() - 1) {
                continue;
            }
            String nickname = token.substring(0, sep);
            String score = token.substring(sep + 1);
            rows.add(new String[]{rank + "위", nickname, score});
            rank++;
        }
        return rows;
    }

    private void updateScores(List<String[]> rows) {
        scoreListModel.clear();
        for (String[] row : rows) {
            scoreListModel.addElement(row);
        }
    }

    /**
     * 점수판 한 줄 그리기: 왼쪽 순위(Jua), 가운데 닉네임(본문 글꼴), 오른쪽 점수(Jua).
     * 1위 점수는 노란 칸, 마이너스 점수는 빨강. 고르기 표시는 하지 않는다.
     * 수업 밖 {@code ListCellRenderer} (CLAUDE.md 5절 렌더러 줄).
     */
    private static class ScoreRowRenderer extends JPanel implements ListCellRenderer<String[]> {
        private final JLabel lblRank = new JLabel();
        private final JLabel lblName = new JLabel();
        private final JLabel lblScore = new JLabel();

        ScoreRowRenderer() {
            super(new BorderLayout(8, 0));
            setBackground(UiTheme.PAPER);
            lblRank.setFont(UiTheme.title(17f));
            lblName.setFont(UiTheme.body(Font.BOLD, 15)); // 닉네임은 사람이 정한 글이라 본문 글꼴 (UiTheme 참고)
            lblScore.setFont(UiTheme.title(17f));
            lblScore.setBorder(BorderFactory.createEmptyBorder(0, 6, 0, 6));
            add(lblRank, BorderLayout.WEST);
            add(lblName, BorderLayout.CENTER);
            add(lblScore, BorderLayout.EAST);
        }

        @Override
        public Component getListCellRendererComponent(JList<? extends String[]> list, String[] row, int index,
                                                      boolean isSelected, boolean cellHasFocus) {
            boolean first = index == 0;
            boolean negative = row[2].startsWith("-");
            lblRank.setText(row[0]);
            lblRank.setForeground(first ? UiTheme.INK : UiTheme.SUB_TEXT);
            lblName.setText(row[1]);
            lblName.setForeground(UiTheme.INK);
            lblScore.setText(row[2] + "점");
            lblScore.setForeground(negative ? UiTheme.RED : UiTheme.INK);
            lblScore.setOpaque(first); // 1위만 노란 칸
            lblScore.setBackground(UiTheme.YELLOW);
            setBorder(BorderFactory.createCompoundBorder(
                    BorderFactory.createMatteBorder(0, 0, first ? 1 : 0, 0, UiTheme.FIELD_LINE), // 1위 아래 구분선
                    BorderFactory.createEmptyBorder(0, 4, 0, 4)));
            return this;
        }
    }
}
