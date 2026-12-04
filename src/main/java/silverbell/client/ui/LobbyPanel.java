package silverbell.client.ui;

import java.awt.BorderLayout;
import java.awt.Dimension;
import java.util.function.Consumer;

import javax.swing.BorderFactory;
import javax.swing.DefaultListModel;
import javax.swing.JButton;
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
 */
final class LobbyPanel extends JPanel {

    private final DefaultListModel<String> userListModel = new DefaultListModel<>();
    private final JTextArea chatArea = new JTextArea();
    private final JTextField chatInput = new JTextField();
    private final JButton sendButton = new JButton("전송");
    /** 방장에게는 '게임 시작', 일반 참가자에게는 '준비' / '준비 취소'로 동작 (#19, A3, Q15) */
    private final JButton actionButton = new JButton("준비");

    private final Consumer<Message> messageSender;
    private String myNickname;
    private boolean amIHost = false;

    LobbyPanel(Consumer<Message> messageSender) {
        super(new BorderLayout(8, 8));
        this.messageSender = messageSender;
        setBorder(BorderFactory.createEmptyBorder(10, 10, 10, 10));

        initLayout();
        initEvents();
    }

    private void initLayout() {
        // 좌측: 참가자 목록 + 준비/시작 버튼
        JList<String> userList = new JList<>(userListModel);
        JScrollPane userScroll = new JScrollPane(userList);
        userScroll.setBorder(BorderFactory.createTitledBorder("참가자 목록"));

        actionButton.setEnabled(false); // 방장(HOST)으로 확인되면 활성화

        JPanel westPanel = new JPanel(new BorderLayout(0, 8));
        westPanel.setPreferredSize(new Dimension(220, 0));
        westPanel.add(userScroll, BorderLayout.CENTER);
        westPanel.add(actionButton, BorderLayout.SOUTH);
        add(westPanel, BorderLayout.WEST);

        // 중앙: 채팅 영역
        chatArea.setEditable(false);
        chatArea.setLineWrap(true);
        chatArea.setWrapStyleWord(true);
        JScrollPane chatScroll = new JScrollPane(chatArea);
        chatScroll.setBorder(BorderFactory.createTitledBorder("채팅"));
        add(chatScroll, BorderLayout.CENTER);

        // 하단: 입력창 + 전송 버튼
        JPanel inputPanel = new JPanel(new BorderLayout(6, 0));
        inputPanel.add(chatInput, BorderLayout.CENTER);
        inputPanel.add(sendButton, BorderLayout.EAST);
        add(inputPanel, BorderLayout.SOUTH);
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