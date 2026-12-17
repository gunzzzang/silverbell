package silverbell.client.ui;

import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Dimension;
import java.awt.Font;
import java.util.function.Consumer;

import javax.swing.BorderFactory;
import javax.swing.DefaultListModel;
import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JList;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTextArea;
import javax.swing.JTextField;
import javax.swing.ListCellRenderer;

import silverbell.common.GameConfig;
import silverbell.common.Message;
import silverbell.common.MessageType;

/**
 * 대기실 화면 (S2). 참가자 목록과 채팅 영역을 제공한다.
 *
 * <p>모양(#26): 맨 위 「실버벨 · 대기실 n / 4명」, 왼쪽 참가자 카드(방장 노란 태그, 준비 완료 초록 태그, 남은 자리는 「빈 자리」)와 준비·시작 버튼,
 * 오른쪽 위 작은 칠판에 명령어 안내, 그 아래 채팅 카드, 맨 아래 입력칸.
 */
final class LobbyPanel extends JPanel {

    private static final String TAG_HOST = "방장";
    private static final String TAG_READY = "준비 완료";
    private static final String TAG_WAITING = "대기";

    /** 한 줄 = {닉네임, 태그}. 태그는 「방장」·「준비 완료」·「대기」, 빈 자리는 {"", ""} */
    private final DefaultListModel<String[]> userListModel = new DefaultListModel<>();
    /** 맨 위 「대기실  2 / 4명」 */
    private final JLabel lblCount = new JLabel("대기실");
    private final JTextArea chatArea = new JTextArea();
    private final JTextField chatInput = new JTextField();
    private final JButton sendButton = new ThemeButton("전송", UiTheme.PAPER);
    /** 방장에게는 '게임 시작', 일반 참가자에게는 '준비' / '준비 취소'로 동작 (#19, A3, Q15) */
    private final JButton actionButton = new ThemeButton("준비");

    private final Consumer<Message> messageSender;
    private String myNickname;
    private boolean amIHost = false;

    LobbyPanel(Consumer<Message> messageSender) {
        super(new BorderLayout(8, 8));
        this.messageSender = messageSender;
        setBorder(BorderFactory.createEmptyBorder(16, 16, 16, 16));
        setBackground(UiTheme.BACKGROUND);

        initLayout();
        initEvents();
    }

    private void initLayout() {
        // 좌측: 참가자 목록 + 준비/시작 버튼
        JList<String[]> userList = new JList<>(userListModel);
        userList.setBackground(UiTheme.PAPER);
        userList.setFixedCellHeight(46);
        userList.setFocusable(false);
        userList.setCellRenderer(new PlayerRowRenderer());

        JPanel userCard = new CardPanel(new BorderLayout(0, 8), UiTheme.PAPER);
        userCard.add(createHeader("참가자"), BorderLayout.NORTH);
        userCard.add(createScroll(userList), BorderLayout.CENTER);

        actionButton.setFont(UiTheme.title(24f));
        actionButton.setEnabled(false); // 방장(HOST)으로 확인되면 활성화

        JPanel westPanel = new JPanel(new BorderLayout(0, 12));
        westPanel.setOpaque(false);
        westPanel.setPreferredSize(new Dimension(240, 0));
        westPanel.add(userCard, BorderLayout.CENTER);
        westPanel.add(actionButton, BorderLayout.SOUTH);
        add(westPanel, BorderLayout.WEST);

        // 상단: 「실버벨」 + 「대기실  2 / 4명」 (#26 시안)
        JLabel lblLogo = new JLabel("실버벨");
        lblLogo.setFont(UiTheme.title(24f));
        lblLogo.setForeground(UiTheme.INK);
        lblCount.setFont(UiTheme.title(17f));
        lblCount.setForeground(UiTheme.SUB_TEXT);
        JPanel topBar = new JPanel(new BorderLayout());
        topBar.setOpaque(false);
        topBar.add(lblLogo, BorderLayout.WEST);
        topBar.add(lblCount, BorderLayout.EAST);
        add(topBar, BorderLayout.NORTH);

        // 중앙: 명령어 안내 칠판 + 채팅 영역
        JPanel guideBoard = new CardPanel(new BorderLayout(), UiTheme.WOOD, UiTheme.CHALKBOARD);
        JLabel guideLabel = new JLabel("모두 준비되면 방장이 시작!    /w 닉네임 메시지 (귓속말)    /help (명령어)");
        guideLabel.setFont(UiTheme.chalk(17f)); // 칠판 폭에 세 안내가 잘리지 않고 다 들어가는 크기
        guideLabel.setForeground(UiTheme.CHALK);
        guideBoard.add(guideLabel, BorderLayout.CENTER);

        chatArea.setEditable(false);
        chatArea.setLineWrap(true);
        chatArea.setWrapStyleWord(true);
        chatArea.setFont(UiTheme.body(Font.PLAIN, 15));
        chatArea.setBackground(UiTheme.PAPER);
        chatArea.setForeground(UiTheme.INK);
        JPanel chatCard = new CardPanel(new BorderLayout(0, 8), UiTheme.PAPER);
        chatCard.add(createHeader("채팅"), BorderLayout.NORTH);
        chatCard.add(createScroll(chatArea), BorderLayout.CENTER);

        JPanel centerPanel = new JPanel(new BorderLayout(0, 12));
        centerPanel.setOpaque(false);
        centerPanel.add(guideBoard, BorderLayout.NORTH);
        centerPanel.add(chatCard, BorderLayout.CENTER);
        add(centerPanel, BorderLayout.CENTER);

        // 하단: 입력창 + 전송 버튼
        UiTheme.styleField(chatInput, 15);
        JPanel inputPanel = new JPanel(new BorderLayout(8, 0));
        inputPanel.setOpaque(false);
        inputPanel.add(chatInput, BorderLayout.CENTER);
        inputPanel.add(sendButton, BorderLayout.EAST);
        add(inputPanel, BorderLayout.SOUTH);
    }

    /** 카드 맨 위 제목 */
    private JLabel createHeader(String text) {
        JLabel label = new JLabel(text);
        label.setFont(UiTheme.title(18f));
        label.setForeground(UiTheme.INK);
        return label;
    }

    /** 카드 안에 넣는 스크롤. 테두리를 없애고 바탕을 종이색으로 */
    private JScrollPane createScroll(Component view) {
        JScrollPane scroll = new JScrollPane(view);
        scroll.setBorder(BorderFactory.createEmptyBorder());
        scroll.getViewport().setBackground(UiTheme.PAPER);
        scroll.getVerticalScrollBar().setUI(new ThemeScrollBarUI()); // 기본 파란 스크롤바 대신 테마 색
        return scroll;
    }

    private void initEvents() {
        sendButton.addActionListener(e -> sendChat());
        chatInput.addActionListener(e -> sendChat());
        actionButton.addActionListener(e -> {
            if (amIHost) {
                actionButton.setEnabled(false); // 중복 클릭 방지
                messageSender.accept(Message.of(MessageType.START));
            } else {
                messageSender.accept(Message.of(MessageType.READY));
            }
        });
    }

    void setMyNickname(String nickname) {
        this.myNickname = nickname;
    }

    private void sendChat() {
        String text = chatInput.getText();
        if (text == null || text.isBlank()) {
            return;
        }
        Message message = ChatCommand.toMessage(text); // 명령어면 WHISPER·START·SKIP·QUIT으로 (#25)
        if (message != null) {
            messageSender.accept(message);
        }
        String local = ChatCommand.localLine(text); // /help·귓속말 확인은 내 채팅창에만
        if (local != null) {
            appendLine(local);
        }
        chatInput.setText("");
        chatInput.requestFocusInWindow();
    }

    /** USERS 메시지 수신 시 참가자 목록과 방장 시작 버튼 상태를 갱신한다. */
    void updateUsers(Message message) {
        userListModel.clear();
        String body = message.body();
        if (body.isEmpty()) {
            actionButton.setEnabled(false);
            return;
        }

        String[] tokens = message.values(0);
        int totalPlayers = 0;
        boolean hostFound = false;
        boolean myReady = false;
        boolean allGuestsReady = true;

        for (String token : tokens) {
            String[] parts = token.split(":");
            if (parts.length < 3) {
                continue;
            }
            totalPlayers++;
            String nickname = parts[0];
            boolean isHost = "HOST".equals(parts[1]);
            boolean isReady = "READY".equals(parts[2]);

            if (isHost) {
                userListModel.addElement(new String[]{nickname, TAG_HOST});
            } else {
                userListModel.addElement(new String[]{nickname, isReady ? TAG_READY : TAG_WAITING});
                if (!isReady) {
                    allGuestsReady = false;
                }
            }

            if (nickname.equals(myNickname)) {
                hostFound = isHost;
                myReady = isReady;
            }
        }

        lblCount.setText("대기실  " + totalPlayers + " / " + GameConfig.MAX_PLAYERS + "명");
        for (int i = totalPlayers; i < GameConfig.MAX_PLAYERS; i++) {
            userListModel.addElement(new String[]{"", ""}); // 남은 자리는 「빈 자리」로 (#26 시안)
        }

        this.amIHost = hostFound;
        if (amIHost) {
            actionButton.setText("게임 시작");
            actionButton.setEnabled(totalPlayers >= GameConfig.MIN_PLAYERS && allGuestsReady);
        } else {
            actionButton.setText(myReady ? "준비 취소" : "준비");
            actionButton.setEnabled(true);
        }
    }

    /** CHAT 메시지 수신 시 채팅창에 추가한다. */
    void appendChat(Message message) {
        String[] parts = message.values(2);
        if (parts.length == 2) {
            appendLine(parts[0] + ": " + parts[1]);
        }
    }

    /** SYSTEM 메시지 수신 시 [시스템] 접두어를 붙여 출력한다. */
    void appendSystem(Message message) {
        appendLine("[시스템] " + message.body());
    }

    /** WHISPER 수신 시 「[귓속말] 이건: 안녕」으로 추가한다 (#25). */
    void appendWhisper(Message message) {
        String line = ChatCommand.whisperLine(message);
        if (line != null) {
            appendLine(line);
        }
    }

    void reset() {
        userListModel.clear();
        lblCount.setText("대기실");
        chatArea.setText("");
        chatInput.setText("");
        amIHost = false;
        actionButton.setText("준비");
        actionButton.setEnabled(false);
    }

    private void appendLine(String line) {
        chatArea.append(line + "\n");
        chatArea.setCaretPosition(chatArea.getDocument().getLength());
    }

    /**
     * 참가자 한 줄 그리기: 테두리 있는 칸에 왼쪽 닉네임, 오른쪽 태그(방장 노랑·준비 완료 초록·대기 종이색).
     * 빈 자리는 연한 테두리에 「빈 자리」. 수업 밖 {@code ListCellRenderer} (CLAUDE.md 5절 렌더러 줄).
     */
    private static class PlayerRowRenderer extends JPanel implements ListCellRenderer<String[]> {
        private final JLabel lblName = new JLabel();
        private final JLabel lblTag = new JLabel();

        PlayerRowRenderer() {
            super(new BorderLayout(8, 0));
            setBackground(UiTheme.PAPER);
            lblName.setFont(UiTheme.body(Font.BOLD, 16)); // 닉네임은 사람이 정한 글이라 본문 글꼴 (UiTheme 참고)
            lblTag.setFont(UiTheme.title(14f));
            lblTag.setForeground(UiTheme.INK);
            lblTag.setOpaque(true);
            add(lblName, BorderLayout.CENTER);
            add(lblTag, BorderLayout.EAST);
        }

        @Override
        public Component getListCellRendererComponent(JList<? extends String[]> list, String[] row, int index,
                                                      boolean isSelected, boolean cellHasFocus) {
            boolean empty = row[0].isEmpty();
            lblName.setText(empty ? "빈 자리" : row[0]);
            lblName.setForeground(empty ? UiTheme.FIELD_LINE : UiTheme.INK);
            lblTag.setVisible(!empty);
            lblTag.setText(row[1]);
            lblTag.setBackground(tagColor(row[1]));
            lblTag.setBorder(BorderFactory.createCompoundBorder(
                    BorderFactory.createLineBorder(UiTheme.INK, 2),
                    BorderFactory.createEmptyBorder(1, 8, 0, 8)));
            setBorder(BorderFactory.createCompoundBorder(
                    BorderFactory.createMatteBorder(0, 0, 6, 0, UiTheme.PAPER), // 줄 사이 띄우기
                    BorderFactory.createCompoundBorder(
                            BorderFactory.createLineBorder(empty ? UiTheme.FIELD_LINE : UiTheme.INK, 2),
                            BorderFactory.createEmptyBorder(0, 10, 0, 8))));
            return this;
        }

        private static Color tagColor(String tag) {
            if (TAG_HOST.equals(tag)) {
                return UiTheme.YELLOW;
            }
            if (TAG_READY.equals(tag)) {
                return UiTheme.GREEN_LIGHT;
            }
            return UiTheme.PAPER;
        }
    }
}
