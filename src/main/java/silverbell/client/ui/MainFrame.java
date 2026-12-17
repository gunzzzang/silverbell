package silverbell.client.ui;

import java.awt.CardLayout;
import java.awt.event.WindowAdapter;
import java.awt.event.WindowEvent;

import javax.swing.JFrame;
import javax.swing.JPanel;

import silverbell.client.net.MessageRouter;
import silverbell.client.net.MessageSender;
import silverbell.client.net.ServerConnection;
import silverbell.client.ui.game.GameScreen;
import silverbell.common.Message;
import silverbell.common.MessageType;

/**
 * 게임 창 하나. {@link CardLayout}으로 타이틀·대기실·게임·결과 화면을 겹쳐 두고 하나만 보여준다.
 * 화면마다 창을 새로 띄우지 않아서 위치·크기가 유지되고 전환이 자연스럽다.
 *
 * <p>할 일: 각 화면 패널을 UI 명세서대로 채운다 (#20 결과 화면 → #26·#27 꾸미기).
 * 게임 화면은 {@link GameScreen}이 영역별로 나눠 맡는다(#7).
 */
public final class MainFrame extends JFrame {

    private static final int WIDTH = 960;
    /** 640에서 늘림 (#26): 칠판 틀·카드 여백과 맨 위 「실버벨」 줄이 생겨서 640이면 4명일 때 점수판·벨 순서가 잘린다 */
    private static final int HEIGHT = 760;

    private final CardLayout cards = new CardLayout();
    private final JPanel root = new JPanel(cards);

    /** 모든 화면이 같이 쓰는 메시지 분배기. 화면들이 받을 메시지를 등록한 뒤 이걸로 서버에 접속한다 */
    private final MessageRouter router = new MessageRouter();
    private final TitlePanel titlePanel;
    private final LobbyPanel lobbyPanel;
    private final GameScreen gameScreen = new GameScreen(router, new MessageSender() {
        @Override
        public void send(Message message) { // 게임 화면은 연결을 모르고 이걸로만 보낸다 (#14)
            sendMessage(message);
        }
    });
    private ServerConnection connection;
    /** 지금 보이는 화면 */
    private Screen currentScreen;
    private final ResultPanel resultPanel;

    public MainFrame() {
        super("실버벨");
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setSize(WIDTH, HEIGHT);
        setResizable(false); // 화면은 960×760에 맞춰 그렸다. 창을 늘리거나 줄이면 카드 비율이 깨져서 크기를 고정 (#27)
        setLocationRelativeTo(null);

        titlePanel = new TitlePanel(router, this::onConnected);
        lobbyPanel = new LobbyPanel(this::sendMessage);
        resultPanel = new ResultPanel(
                () -> show(Screen.LOBBY),
                this::exitToTitle
        );

        registerMessageHandlers();

        addScreen(Screen.TITLE, titlePanel);
        addScreen(Screen.LOBBY, lobbyPanel);
        addScreen(Screen.GAME, gameScreen);
        addScreen(Screen.RESULT, resultPanel);

        addWindowListener(new WindowAdapter() {
            @Override
            public void windowClosing(WindowEvent e) {
                closeConnection();
            }
        });

        setContentPane(root);
        show(Screen.TITLE);
    }

    /** 접속 전에 받을 메시지 처리를 모두 등록한다(등록된 콜백은 EDT에서 실행됨). */
    private void registerMessageHandlers() {
        new SoundPlayer().register(router); // 효과음은 영역 클래스가 아니라 이 클래스 하나가 받아서 낸다 (#28)
        router.on(MessageType.JOIN_OK, message -> {
            lobbyPanel.reset();
            lobbyPanel.setMyNickname(titlePanel.getNickname());
            gameScreen.setMyNickname(titlePanel.getNickname());
            titlePanel.onJoinSuccess();
            show(Screen.LOBBY);
        });

        router.on(MessageType.JOIN_FAIL, message -> titlePanel.onJoinFailed(message.body()));

        router.on(MessageType.USERS, lobbyPanel::updateUsers);
        router.on(MessageType.CHAT, lobbyPanel::appendChat);
        router.on(MessageType.SYSTEM, lobbyPanel::appendSystem);
        router.on(MessageType.WHISPER, message -> lobbyPanel.appendWhisper(message)); // #25

        // #11 임시 화면 전환: 첫 QUESTION이 오면 모든 참가자를 게임 화면으로 전환한다 (#19에서 COUNTDOWN으로 교체)
        // 게임 시작 카운트다운이 시작되면 대기실에서 게임 화면으로 전환한다 (#19, A3)
        router.on(MessageType.COUNTDOWN, message -> {
            if ("0".equals(message.body().strip())) {
                show(Screen.LOBBY);
            } else {
                show(Screen.GAME);
            }
        });

        router.whenDisconnected(() -> {
            connection = null;
            show(Screen.TITLE);
            titlePanel.showError("서버와 연결이 끊겼어요"); // 서버가 꺼지면 타이틀로 돌아가 알림 (#22, G2)
        });

        router.on(MessageType.END, message -> {
            resultPanel.updateRankings(message);
            show(Screen.RESULT);
        });
    }

    private void onConnected(ServerConnection conn) {
        this.connection = conn;
    }

    private void sendMessage(Message message) {
        if (connection == null) {
            return;
        }
        connection.send(message);
        if (message.type() == MessageType.QUIT) { // /gg 기권 (#25): 보낸 뒤 연결을 닫고 타이틀로
            connection.close();
            connection = null;
            show(Screen.TITLE);
            titlePanel.showError("기권했어요");
        }
    }

    private void closeConnection() {
        if (connection != null) {
            connection.send(Message.of(MessageType.QUIT)); // 확인 없이 서버에 나간다고 알림 (#22, UI 명세서 2.1 규칙 7). 수업 /exit 대신
            connection.close();
            connection = null;
        }
    }

    /** 보여줄 화면을 바꾼다. EDT에서 불러야 한다. 이미 그 화면이면 아무 일도 하지 않는다. */
    public void show(Screen screen) {
        if (screen == currentScreen) {
            return; // 문제마다 show(GAME)이 불려도, 채팅 치는 중인 입력칸의 포커스를 뺏지 않게 (#14)
        }
        currentScreen = screen;
        cards.show(root, screen.name());
        if (screen == Screen.GAME) {
            gameScreen.takeKeyFocus(); // 스페이스바·Enter를 게임 화면이 바로 받게
        }
    }

    private void addScreen(Screen screen, JPanel panel) {
        root.add(panel, screen.name());
    }

    /** 결과 화면 등에서 「나가기」를 눌렀을 때 서버에 퇴장을 알리고 타이틀 화면으로 돌아간다 (#31, U3). */
    private void exitToTitle() {
        closeConnection();
        titlePanel.resetInputs();
        show(Screen.TITLE);
    }
}