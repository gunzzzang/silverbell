package silverbell.client.ui;

import java.awt.BorderLayout;
import java.awt.Component;
import java.awt.Dimension;
import java.awt.Font;
import java.util.function.Consumer;

import javax.swing.BorderFactory;
import javax.swing.DefaultListCellRenderer;
import javax.swing.DefaultListModel;
import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JList;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTextArea;
import javax.swing.JTextField;

import silverbell.common.GameConfig;
import silverbell.common.Message;
import silverbell.common.MessageType;

/**
 * 대기실 화면 (S2). 참가자 목록과 채팅 영역을 제공한다.
 *
 * <p>모양(#26): 왼쪽 참가자 카드(방장은 노란 줄, 준비 완료는 초록 줄)와 준비·시작 버튼,
 * 오른쪽 위 작은 칠판에 명령어 안내, 그 아래 채팅 카드, 맨 아래 입력칸.
 */
final class LobbyPanel extends JPanel {

    private final DefaultListModel<String> userListModel = new DefaultListModel<>();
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
        JList<String> userList = new JList<>(userListModel);
        userList.setFont(UiTheme.body(Font.BOLD, 16)); // 닉네임은 사람이 정한 글이라 맑은 고딕 (UiTheme 참고)
        userList.setBackground(UiTheme.PAPER);
        userList.setFixedCellHeight(40);
        userList.setFocusable(false);
        userList.setCellRenderer(new DefaultListCellRenderer() { // 방장·준비 완료 줄에 색을 칠한다 (고르기 표시는 안 함)
            @Override
            public Component getListCellRendererComponent(JList<?> list, Object value, int index,
                                                          boolean isSelected, boolean cellHasFocus) {
                super.getListCellRendererComponent(list, value, index, false, false);
                String text = String.valueOf(value);
                if (text.startsWith("[방장]")) {
                    setBackground(UiTheme.YELLOW);
                } else if (text.endsWith("[준비 완료]")) {
                    setBackground(UiTheme.GREEN_LIGHT);
                } else {
                    setBackground(UiTheme.PAPER);
                }
                setBorder(BorderFactory.createCompoundBorder(
                        BorderFactory.createMatteBorder(0, 0, 2, 0, UiTheme.PAPER), // 줄 사이 띄우기
                        BorderFactory.createEmptyBorder(0, 10, 0, 10)));
                return this;
            }
        });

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

        // 중앙: 명령어 안내 칠판 + 채팅 영역
        JPanel guideBoard = new CardPanel(new BorderLayout(), UiTheme.WOOD, UiTheme.CHALKBOARD);
        JLabel guideLabel = new JLabel("모두 준비되면 방장이 시작!    /w 닉네임 메시지 (귓속말)    /help (명령어)");
        guideLabel.setFont(UiTheme.chalk(20f));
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
                userListModel.addElement("[방장] " + nickname);
            } else {
                userListModel.addElement(nickname + (isReady ? " [준비 완료]" : " [대기]"));
                if (!isReady) {
                    allGuestsReady = false;
                }
            }

            if (nickname.equals(myNickname)) {
                hostFound = isHost;
                myReady = isReady;
            }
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
}