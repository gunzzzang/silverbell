package silverbell.client.ui.game;

import java.awt.event.ComponentAdapter;
import java.awt.event.ComponentEvent;
import java.awt.event.KeyAdapter;
import java.awt.event.KeyEvent;

import javax.swing.JPanel;
import javax.swing.SwingUtilities;

import silverbell.client.net.MessageRouter;
import silverbell.client.net.MessageSender;
import silverbell.client.ui.UiTheme;

/**
 * 게임 화면(UI 명세서 S4~S9). 영역 패널을 만들어 <b>배치만</b> 하고, 내용은 각 영역 클래스가 맡는다.
 * 두 라인이 같은 파일을 동시에 고치지 않게 영역마다 클래스를 나눴다(#7).
 *
 * <pre>
 * ┌─────────────── 문제 QuestionPanel (A) ───────────────┐
 * │ 문제 n · 유형 · 점수 / 문제 / 힌트 / 시간 바            │
 * ├──────────────────────────────┬───────────────────────┤
 * │ 벨 BellPanel (B)             │ 벨 순서 QueuePanel (B)  │
 * │                              ├───────────────────────┤
 * │ 답 입력 AnswerPanel (B)       │ 점수판 ScorePanel (A)   │
 * │ 보기 1~4 또는 입력칸          │                       │
 * ├──────────────────────────────┴───────────────────────┤
 * │ 채팅 ChatPanel (A)                                     │
 * └──────────────────────────────────────────────────────┘
 * </pre>
 *
 * <p>배치는 UI 명세서 5절 기준(채팅 아래, U1 배치). 수업처럼 {@code setLayout(null)} + {@code setBounds}로 놓되,
 * 창 크기가 바뀔 때마다({@code componentResized}) 960×760 창일 때의 비율대로 다시 계산한다.
 * 창을 화면 반으로 붙이거나 늘려도 영역 비율이 그대로 유지된다.
 *
 * <p><b>키 입력은 이 화면이 받는다</b>(수업 {@code KeyInputExample}·{@code FocusExample} 방식).
 * 채팅 입력칸이 닫혀 있을 때는 이 패널이 포커스를 가지고, 열리면 입력칸이 포커스를 가져가서
 * 스페이스바·숫자키가 글자로 들어간다. 그래서 「입력칸이 닫혀 있을 때만 벨」(PRD B1)이 따로 검사 없이 지켜진다.
 * 입력칸을 닫을 때는 {@link #takeKeyFocus()}로 포커스를 돌려받는다.
 * 영역 안의 버튼은 {@code setFocusable(false)}로 둔다. 버튼이 포커스를 가지면 스페이스바가 그 버튼을 눌러 버린다.
 *
 * <p>배치와 키 연결은 두 라인이 같이 쓰는 부분이라, 고칠 때는 상대에게 먼저 알린다.
 */
public final class GameScreen extends JPanel {

    // 아래 크기는 960×760 창(안쪽 약 944×721)일 때 값. 창 크기가 바뀌면 이 비율대로 늘리고 줄인다
    /** 칠판 틀·여백(#26)까지 들어갈 높이 */
    private static final int QUESTION_HEIGHT = 170;
    /** 벨·답 입력·벨 순서·점수판이 있는 가운데 줄 높이 */
    private static final int MIDDLE_HEIGHT = 324;
    private static final int CHAT_HEIGHT = 135;
    /** 보기 버튼 2×2(높이 48, UI 명세서 5절) + 안내 한 줄이 들어갈 높이 */
    private static final int ANSWER_HEIGHT = 150;
    /** 벨 순서 카드 높이. 시안처럼 점수판보다 작게, 세 줄까지 보이고 넘치면 스크롤 */
    private static final int QUEUE_HEIGHT = 124;
    private static final int SIDE_WIDTH = 240;
    /** 가운데 줄 전체 너비 (안쪽 너비 944 - 바깥 여백 2개) */
    private static final int MIDDLE_WIDTH = 912;
    /** UI 명세서 5절: 패널 바깥 여백 16, 요소 사이 8 (여백은 창 크기와 상관없이 그대로) */
    private static final int OUTER_GAP = 16;
    private static final int INNER_GAP = 8;

    private final GameTopBar topBar = new GameTopBar();
    private final QuestionPanel questionPanel = new QuestionPanel();
    private final BellPanel bellPanel;
    private final AnswerPanel answerPanel;
    private final QueuePanel queuePanel = new QueuePanel();
    private final ScorePanel scorePanel = new ScorePanel();
    private final ChatPanel chatPanel;
    /** 문제 스티커·정답/오답 도장·흔들림을 다른 영역 위에 그리는 층 (#30) */
    private final EffectLayer effectLayer;

    /**
     * 영역을 배치하고, 각 영역이 받을 메시지를 {@code router}에 등록하게 한다.
     * {@code ServerConnection.connect} 전에 만들어야 처음 오는 메시지를 놓치지 않는다.
     *
     * @param sender 벨·채팅·답 입력처럼 서버로 보내는 영역이 쓴다 (#14·#16)
     */
    public GameScreen(MessageRouter router, MessageSender sender) {
        super(null); // 수업처럼 setBounds로 직접 배치 (layoutAreas)
        setBackground(UiTheme.BACKGROUND); // 영역 카드 사이로 보이는 바탕 (#26)

        bellPanel = new BellPanel(sender);
        chatPanel = new ChatPanel(sender, this); // 입력칸을 닫을 때 이 화면에 키 입력을 돌려준다
        answerPanel = new AnswerPanel(sender, this); // 답 입력칸이 꺼질 때 이 화면에 키 입력을 돌려준다
        effectLayer = new EffectLayer(questionPanel, answerPanel);

        add(effectLayer); // 먼저 넣은 컴포넌트가 맨 위에 그려진다 (연출이 모든 영역 위에 보이게)
        add(topBar);
        add(questionPanel);
        add(bellPanel);
        add(answerPanel);
        add(queuePanel);
        add(scorePanel);
        add(chatPanel);
        addComponentListener(new ComponentAdapter() {
            @Override
            public void componentResized(ComponentEvent e) { // 처음 보일 때와 창 크기가 바뀔 때마다
                layoutAreas();
            }
        });

        // 영역마다 자기 메시지 등록. 이후 이슈는 각 영역 클래스의 register 안만 고친다
        topBar.register(router);
        questionPanel.register(router);
        bellPanel.register(router);
        answerPanel.register(router);
        queuePanel.register(router);
        scorePanel.register(router);
        chatPanel.register(router);
        effectLayer.register(router); // 각 영역이 화면을 바꾼 뒤에 연출을 얹는다

        setFocusable(true); // 패널이 키 입력을 받을 수 있게
        enableInputMethods(false); // 한글 입력기가 켜져 있어도 스페이스바·Enter·숫자키가 조합에 먹히지 않고 바로 오게 (채팅 입력칸은 그대로 한글 입력)
        addKeyListener(new KeyAdapter() {
            @Override
            public void keyPressed(KeyEvent e) { // 채팅 입력칸이 닫혀 있을 때만 여기로 온다
                switch (e.getKeyCode()) {
                    case KeyEvent.VK_SPACE:
                        bellPanel.ring();
                        break;
                    case KeyEvent.VK_ENTER:
                        chatPanel.openInput();
                        break;
                    case KeyEvent.VK_1:
                    case KeyEvent.VK_2:
                    case KeyEvent.VK_3:
                    case KeyEvent.VK_4:
                        answerPanel.chooseOption(e.getKeyCode() - KeyEvent.VK_0); // VK_1 - VK_0 = 1
                        break;
                    case KeyEvent.VK_NUMPAD1:
                    case KeyEvent.VK_NUMPAD2:
                    case KeyEvent.VK_NUMPAD3:
                    case KeyEvent.VK_NUMPAD4:
                        answerPanel.chooseOption(e.getKeyCode() - KeyEvent.VK_NUMPAD0); // 오른쪽 숫자 패드도 같게
                        break;
                    default:
                        break;
                }
            }
        });
    }

    /**
     * 연출 층({@link EffectLayer})이 다른 영역과 겹쳐 있다고 Swing에 알린다.
     * {@code true}(기본)면 영역 하나만 다시 그릴 때 그 위의 연출 층을 빼먹어서 연출이 깜빡인다.
     */
    @Override
    public boolean isOptimizedDrawingEnabled() {
        return false;
    }

    /**
     * 지금 화면 크기에 맞춰 영역을 놓는다. 여백은 그대로 두고, 남는 높이·너비를 960×760 창일 때의 비율대로 나눈다.
     *
     * <pre>
     * 위:     「실버벨」 줄(높이 그대로) → 칠판 → 가운데 줄 → 채팅 (높이 170 : 324 : 135)
     * 가운데: 벨·답 입력 | 벨 순서·점수판 (너비는 오른쪽이 240/912)
     * </pre>
     */
    private void layoutAreas() {
        int width = getWidth() - OUTER_GAP * 2;
        int topBarHeight = topBar.getPreferredSize().height;
        int y = OUTER_GAP;
        topBar.setBounds(OUTER_GAP, y, width, topBarHeight);
        y += topBarHeight + INNER_GAP;

        // 세로: 칠판·가운데 줄·채팅이 나눠 가질 높이
        int flexHeight = getHeight() - OUTER_GAP * 2 - topBarHeight - INNER_GAP * 3;
        int totalHeight = QUESTION_HEIGHT + MIDDLE_HEIGHT + CHAT_HEIGHT;
        int questionHeight = flexHeight * QUESTION_HEIGHT / totalHeight;
        int chatHeight = flexHeight * CHAT_HEIGHT / totalHeight;
        int middleHeight = flexHeight - questionHeight - chatHeight; // 나누고 남은 1~2px까지 가운데에
        questionPanel.setBounds(OUTER_GAP, y, width, questionHeight);
        y += questionHeight + INNER_GAP;

        // 가로: 왼쪽(벨·답 입력)과 오른쪽(벨 순서·점수판)
        int sideWidth = width * SIDE_WIDTH / MIDDLE_WIDTH;
        int leftWidth = width - sideWidth - INNER_GAP;
        int sideX = OUTER_GAP + leftWidth + INNER_GAP;
        int answerHeight = middleHeight * ANSWER_HEIGHT / MIDDLE_HEIGHT;
        int bellHeight = middleHeight - answerHeight - INNER_GAP;
        int queueHeight = middleHeight * QUEUE_HEIGHT / MIDDLE_HEIGHT;
        int scoreHeight = middleHeight - queueHeight - INNER_GAP;
        bellPanel.setBounds(OUTER_GAP, y, leftWidth, bellHeight);
        answerPanel.setBounds(OUTER_GAP, y + bellHeight + INNER_GAP, leftWidth, answerHeight);
        queuePanel.setBounds(sideX, y, sideWidth, queueHeight);
        scorePanel.setBounds(sideX, y + queueHeight + INNER_GAP, sideWidth, scoreHeight);
        y += middleHeight + INNER_GAP;

        chatPanel.setBounds(OUTER_GAP, y, width, chatHeight);
        effectLayer.setBounds(0, 0, getWidth(), getHeight()); // 연출 층은 화면 전체를 덮는다
        revalidate(); // 각 영역 안쪽을 새 크기로 다시 배치
        repaint();
    }

    /**
     * 내 닉네임을 영역들에 알려준다. 「내 차례!」·「내 순서」·「(나)」를 고를 때 쓴다. 입장할 때({@code JOIN_OK}) 부른다.
     */
    public void setMyNickname(String nickname) {
        bellPanel.setMyNickname(nickname);
        queuePanel.setMyNickname(nickname);
        answerPanel.setMyNickname(nickname);
        effectLayer.setMyNickname(nickname);
    }

    /**
     * 키 입력을 게임 화면으로 가져온다. 게임 화면으로 바뀔 때와 채팅 입력칸이 닫힐 때 부른다.
     * 화면이 막 바뀐 직후에는 포커스 요청이 실패할 수 있어서 수업 {@code FocusAdapterExample}처럼 {@code invokeLater}로 미룬다.
     */
    public void takeKeyFocus() {
        SwingUtilities.invokeLater(() -> requestFocusInWindow());
    }
}
