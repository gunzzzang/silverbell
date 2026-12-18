package silverbell.client.ui;

import java.awt.Color;
import java.awt.Font;
import java.awt.FontFormatException;
import java.io.IOException;
import java.io.InputStream;

import javax.swing.BorderFactory;
import javax.swing.JTextField;

/**
 * 모든 화면이 같이 쓰는 색·글꼴 (#26). 「교실 칠판」 테마: 크림색 바탕에 종이 카드, 나무 틀 칠판, 노란 강조.
 * 색이나 글꼴을 바꿀 때는 이 파일만 고친다. 게임 화면 영역({@code ui.game})에서 쓰는 값만 {@code public}이다.
 *
 * <p>글꼴은 제목·숫자에 Jua, 칠판 손글씨에 Gaegu, 본문에 Swing 기본 글꼴(Dialog, 한글은 맑은 고딕)을 쓴다.
 * Jua·Gaegu는 {@code src/main/resources/fonts/}의 파일을 읽는다(SIL OFL, 출처는 README).
 * 파일을 못 읽으면 본문 글꼴 굵게로 대신하고 게임은 그대로 진행된다.
 *
 * <p><b>Jua·Gaegu는 우리가 정해 쓴 글(제목·버튼·안내)에만 쓴다.</b> 두 글꼴에는 {@code ·}·{@code ○} 같은 기호가 없어서
 * 네모로 나온다(Gaegu는 {@code ★}도 없음). 문제·힌트·닉네임·채팅처럼 서버나 사람이 보내는 글은 {@link #body}로 쓴다.
 */
public final class UiTheme {

    // ── 색 ──────────────────────────────────
    /** 화면 바탕 (크림색) */
    public static final Color BACKGROUND = new Color(0xF1E8D6);
    /** 종이 카드 안쪽 */
    public static final Color PAPER = new Color(0xFFFDF6);
    /** 글자·테두리·그림자 */
    public static final Color INK = new Color(0x2B2B2B);
    /** 보조 글자 (안내 문구) */
    public static final Color SUB_TEXT = new Color(0x6B5D48);
    /** 칠판 나무 틀 */
    public static final Color WOOD = new Color(0x8B5E34);
    public static final Color CHALKBOARD = new Color(0x2F4A3A);
    /** 칠판에 쓴 글씨 */
    public static final Color CHALK = new Color(0xF4F1E6);
    /** 칠판의 작은 글씨 (연한 분필) */
    public static final Color CHALK_SUB = new Color(0xCFE0C8);
    /** 강조 (버튼, 1등, 방장) */
    public static final Color YELLOW = new Color(0xFFD23F);
    static final Color YELLOW_LIGHT = new Color(0xFFF6D1);
    /** 준비 완료, 정답 */
    public static final Color GREEN_LIGHT = new Color(0xBFE3B4);
    /** 정답 번쩍·얻은 점수 (#30) */
    public static final Color GREEN = new Color(0x3E9E4F);
    /** 오류·감점 */
    public static final Color RED = new Color(0xC0392B);
    /** 오답 바탕 (#27) */
    public static final Color RED_LIGHT = new Color(0xF5C4BE);
    /** 입력칸 바탕·테두리 */
    static final Color FIELD = new Color(0xF6F1E6);
    public static final Color FIELD_LINE = new Color(0xB9AE98);
    /** 입력칸 안의 안내 글 (빈 칸일 때) */
    public static final Color HINT = new Color(0x8A7D66);
    /** 점수판 1위 아래 점선 */
    public static final Color DASH = new Color(0xCFC4AE);
    /** 꺼진 버튼 바탕 */
    public static final Color DISABLED = new Color(0xDDD5C4);

    // ── 모양 ─────────────────────────────────
    /** 카드·버튼 테두리 두께 */
    public static final int BORDER = 2;
    /** 오른쪽 아래로 밀린 그림자 거리 */
    public static final int SHADOW = 4;
    /** 모서리 둥글기 */
    static final int RADIUS = 8;

    // ── 글꼴 ─────────────────────────────────
    /**
     * 본문 글꼴. 「맑은 고딕」을 이름으로 직접 쓰면 그 글꼴에 없는 글자(🔔 같은 기호)가 네모로 나와서,
     * Swing 기본 글꼴과 같은 논리 글꼴 Dialog를 쓴다. Dialog는 글자마다 그릴 수 있는 글꼴을 골라 쓴다(한국어 Windows에서 한글은 맑은 고딕).
     */
    private static final String BODY_FONT = Font.DIALOG;
    private static final Font JUA = loadFont("/fonts/Jua-Regular.ttf");
    private static final Font GAEGU = loadFont("/fonts/Gaegu-Bold.ttf");

    private UiTheme() {
    }

    /** 제목·숫자 글꼴 (Jua) */
    public static Font title(float size) {
        return JUA.deriveFont(size);
    }

    /** 칠판 손글씨 글꼴 (Gaegu) */
    static Font chalk(float size) {
        return GAEGU.deriveFont(size);
    }

    /** 본문 글꼴 (Dialog). {@code style}은 {@code Font.PLAIN}·{@code Font.BOLD} */
    public static Font body(int style, int size) {
        return new Font(BODY_FONT, style, size);
    }

    /** 입력칸을 테마 모양(연한 바탕, 얇은 테두리, 안쪽 여백)으로 바꾼다. */
    public static void styleField(JTextField field, int fontSize) {
        field.setFont(body(Font.PLAIN, fontSize));
        field.setBackground(FIELD);
        field.setForeground(INK);
        field.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(FIELD_LINE, BORDER),
                BorderFactory.createEmptyBorder(6, 10, 6, 10)
        ));
    }

    /**
     * 리소스의 글꼴 파일을 읽는다. 수업에는 없는 {@code Font.createFont}를 쓴다:
     * 게임 느낌을 내는 한글 글꼴은 Windows에 기본으로 없어서, 파일을 같이 넣고 읽어야 어느 PC에서나 같게 보인다.
     */
    private static Font loadFont(String path) {
        try (InputStream in = UiTheme.class.getResourceAsStream(path)) { // jar·IDE 어디서 실행해도 같은 경로로 읽는다
            if (in == null) {
                System.out.println("[글꼴] 파일 없음 " + path + ", 본문 글꼴로 대신함");
                return body(Font.BOLD, 12);
            }
            return Font.createFont(Font.TRUETYPE_FONT, in);
        } catch (IOException | FontFormatException e) { // 파일이 깨졌어도 게임은 계속
            System.out.println("[글꼴] 읽기 실패 " + path + ": " + e.getMessage());
            return body(Font.BOLD, 12);
        }
    }
}
