package silverbell.client.ui;

import java.awt.BorderLayout;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.Insets;
import java.io.IOException;
import java.util.concurrent.ExecutionException;
import java.util.function.Consumer;

import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JTextField;
import javax.swing.SwingConstants;
import javax.swing.SwingWorker;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;

import silverbell.client.net.MessageRouter;
import silverbell.client.net.ServerConnection;
import silverbell.common.GameConfig;
import silverbell.common.Message;
import silverbell.common.MessageType;

/**
 * 타이틀 화면 (S1). 서버 주소와 닉네임을 입력받아 접속을 시도한다.
 *
 * <p>모양(#26): 가운데 한 줄로 칠판 로고 → 입력 카드 → 상태 문구. 닉네임 칸과 「입장」을 크게,
 * 서버 주소·포트는 아래에 작게 둔다(UI 명세서 S1).
 */
final class TitlePanel extends JPanel {

    private final JTextField hostField = new JTextField("127.0.0.1", 15);
    private final JTextField portField = new JTextField(String.valueOf(GameConfig.DEFAULT_PORT), 6);
    private final JTextField nicknameField = new JTextField(15);
    private final JButton joinButton = new ThemeButton("입장");
    private final JLabel statusLabel = new JLabel(" ", SwingConstants.CENTER);

    private final MessageRouter router;
    private final Consumer<ServerConnection> onConnected;
    private ServerConnection pendingConnection;

    TitlePanel(MessageRouter router, Consumer<ServerConnection> onConnected) {
        super(new GridBagLayout()); // 하나만 넣으면 화면 가운데에 놓인다
        this.router = router;
        this.onConnected = onConnected;

        initLayout();
        initEvents();
        updateJoinButtonState();
    }

    private void initLayout() {
        setBackground(UiTheme.BACKGROUND);

        JPanel column = new JPanel(new BorderLayout(0, 16)); // 위에서부터 칠판 로고, 입력 카드, 상태 문구
        column.setOpaque(false);
        column.add(createLogoBoard(), BorderLayout.NORTH);
        column.add(createForm(), BorderLayout.CENTER);

        statusLabel.setFont(UiTheme.body(Font.BOLD, 14));
        statusLabel.setForeground(UiTheme.RED);
        column.add(statusLabel, BorderLayout.SOUTH);

        add(column);
    }

    /** 칠판에 탁상벨과 「실버벨」 */
    private JPanel createLogoBoard() {
        JPanel board = new CardPanel(new BorderLayout(0, 4), UiTheme.WOOD, UiTheme.CHALKBOARD);

        JPanel bellRow = new JPanel(new FlowLayout(FlowLayout.CENTER, 0, 0));
        bellRow.setOpaque(false);
        bellRow.add(new DeskBell(110));
        board.add(bellRow, BorderLayout.NORTH);

        JLabel titleLabel = new JLabel("실버벨", SwingConstants.CENTER);
        titleLabel.setFont(UiTheme.title(64f));
        titleLabel.setForeground(UiTheme.CHALK);
        board.add(titleLabel, BorderLayout.CENTER);

        JLabel subLabel = new JLabel("벨 누르고, 맞히고, 골든벨까지!", SwingConstants.CENTER);
        subLabel.setFont(UiTheme.chalk(22f));
        subLabel.setForeground(UiTheme.CHALK_SUB);
        board.add(subLabel, BorderLayout.SOUTH);
        return board;
    }

    /** 닉네임 칸·「입장」을 크게, 서버 주소·포트는 아래 작게 */
    private JPanel createForm() {
        JPanel form = new CardPanel(new GridBagLayout(), UiTheme.PAPER);
        GridBagConstraints gbc = new GridBagConstraints();
        gbc.insets = new Insets(4, 4, 4, 4);
        gbc.fill = GridBagConstraints.HORIZONTAL;

        JLabel nicknameLabel = new JLabel("닉네임");
        nicknameLabel.setFont(UiTheme.title(18f));
        nicknameLabel.setForeground(UiTheme.INK);
        gbc.gridx = 0; gbc.gridy = 0; gbc.gridwidth = 2;
        form.add(nicknameLabel, gbc);

        UiTheme.styleField(nicknameField, 18);
        gbc.gridx = 0; gbc.gridy = 1; gbc.gridwidth = 1; gbc.weightx = 1;
        form.add(nicknameField, gbc);
        gbc.gridx = 1; gbc.weightx = 0;
        form.add(joinButton, gbc);

        JPanel serverRow = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 0));
        serverRow.setOpaque(false);
        serverRow.add(createSmallLabel("서버 주소"));
        UiTheme.styleField(hostField, 13);
        serverRow.add(hostField);
        serverRow.add(createSmallLabel("포트"));
        UiTheme.styleField(portField, 13);
        serverRow.add(portField);
        gbc.gridx = 0; gbc.gridy = 2; gbc.gridwidth = 2;
        gbc.insets = new Insets(10, 0, 0, 0);
        form.add(serverRow, gbc);
        return form;
    }

    private JLabel createSmallLabel(String text) {
        JLabel label = new JLabel(text);
        label.setFont(UiTheme.body(Font.PLAIN, 13));
        label.setForeground(UiTheme.SUB_TEXT);
        return label;
    }

    private void initEvents() {
        DocumentListener validator = new DocumentListener() {
            @Override public void insertUpdate(DocumentEvent e) { updateJoinButtonState(); }
            @Override public void removeUpdate(DocumentEvent e) { updateJoinButtonState(); }
            @Override public void changedUpdate(DocumentEvent e) { updateJoinButtonState(); }
        };
        hostField.getDocument().addDocumentListener(validator);
        portField.getDocument().addDocumentListener(validator);
        nicknameField.getDocument().addDocumentListener(validator);

        joinButton.addActionListener(e -> attemptConnect());
        nicknameField.addActionListener(e -> {
            if (joinButton.isEnabled()) {
                attemptConnect();
            }
        });
    }

    private void updateJoinButtonState() {
        boolean hasBlank = hostField.getText().isBlank()
                || portField.getText().isBlank()
                || nicknameField.getText().isBlank();
        joinButton.setEnabled(!hasBlank);
    }

    private void attemptConnect() {
        String host = hostField.getText().strip();
        String nickname = nicknameField.getText().strip();
        int port;
        try {
            port = Integer.parseInt(portField.getText().strip());
        } catch (NumberFormatException e) {
            showError("포트 번호는 숫자여야 합니다.");
            return;
        }

        joinButton.setEnabled(false);
        statusLabel.setForeground(UiTheme.SUB_TEXT);
        statusLabel.setText("서버에 접속 중...");

        // EDT 밖(SwingWorker)에서 소켓 연결 수행
        new SwingWorker<ServerConnection, Void>() {
            @Override
            protected ServerConnection doInBackground() throws Exception {
                return ServerConnection.connect(host, port, router);
            }

            @Override
            protected void done() {
                try {
                    pendingConnection = get();
                    pendingConnection.send(Message.of(MessageType.JOIN, nickname));
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                    showError("접속이 중단되었습니다.");
                } catch (ExecutionException e) {
                    Throwable cause = e.getCause();
                    String msg = (cause instanceof IOException)
                            ? "서버에 연결할 수 없습니다. 주소와 포트를 확인하세요."
                            : "접속 오류: " + cause.getMessage();
                    showError(msg);
                }
            }
        }.execute();
    }

    /** JOIN_OK 수신 시 MainFrame에서 호출한다. */
    void onJoinSuccess() {
        statusLabel.setText(" ");
        if (pendingConnection != null) {
            onConnected.accept(pendingConnection);
        }
    }

    /** 타이틀 화면으로 돌아왔을 때 이전 닉네임 입력값을 비운다 (#31, U3). */
    public void resetInputs() {
        nicknameField.setText("");
        // 에러 라벨이 있다면 함께 초기화 (예: errorLabel.setText(" ");)
    }

    /** JOIN_FAIL 수신 시 MainFrame에서 호출한다. */
    void onJoinFailed(String reason) {
        if (pendingConnection != null) {
            pendingConnection.close();
            pendingConnection = null;
        }
        showError(reason);
    }

    void showError(String message) {
        statusLabel.setForeground(UiTheme.RED);
        statusLabel.setText(message);
        updateJoinButtonState();
    }

    String getNickname() {
        return nicknameField.getText().strip(); // 실제 필드명에 맞춤
    }
}