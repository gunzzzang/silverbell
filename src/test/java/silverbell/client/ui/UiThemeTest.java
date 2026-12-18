package silverbell.client.ui;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;

import java.awt.Font;
import java.util.Locale;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/**
 * 화면 글꼴 (#26·#27). Jua·Gaegu에는 없는 글자가 있어서(PR #70 「막혔던 점」),
 * 글꼴 파일을 제대로 읽는지와 Jua로 쓰는 고정 문구에 없는 글자가 없는지 확인한다.
 */
class UiThemeTest {

    @Test
    @DisplayName("resources/fonts의 파일을 읽으면 제목 글꼴은 Jua다")
    void titleFontIsJua() {
        // when
        Font font = UiTheme.title(20f);

        // then: 파일을 못 읽으면 본문 글꼴(Dialog)로 대신해서 이름이 달라진다
        assertEquals("Jua", font.getFamily());
    }

    @Test
    @DisplayName("resources/fonts의 파일을 읽으면 칠판 글꼴은 Gaegu다")
    void chalkFontIsGaegu() {
        // when
        Font font = UiTheme.chalk(20f);

        // then
        assertEquals("Gaegu", font.getFamily(Locale.ENGLISH));
    }

    @Test
    @DisplayName("Jua에는 서버가 보내는 글에 쓰이는 · 와 ○ 가 없다")
    void juaHasNoMiddleDotOrCircle() {
        // given
        Font font = UiTheme.title(20f);

        // then: 그래서 문제·힌트·닉네임은 본문 글꼴로 쓴다 (UiTheme 주석)
        assertFalse(font.canDisplay('·'));
        assertFalse(font.canDisplay('○'));
    }

    @Test
    @DisplayName("벨 영역에서 Jua로 쓰는 안내 문구는 모두 Jua에 있는 글자다")
    void bellGuideTextsFitJua() {
        // given: BellPanel이 Jua로 띄우는 글 (내 순서는 최대 인원 4명까지)
        Font font = UiTheme.title(20f);
        String[] texts = {"벨!", "스페이스바로 벨!", "딩!", "내 순서: 4번", "이 문제는 다시 못 울려요"};

        // then: canDisplayUpTo는 그릴 수 없는 첫 글자 위치, 다 그릴 수 있으면 -1
        for (int i = 0; i < texts.length; i++) {
            assertEquals(-1, font.canDisplayUpTo(texts[i]), texts[i]);
        }
    }

    @Test
    @DisplayName("화면 제목·버튼·태그·스티커로 Jua에 쓰는 문구는 모두 Jua에 있는 글자다")
    void screenTitlesFitJua() {
        // given: 타이틀·대기실·게임·결과 화면의 고정 제목·버튼·태그·스티커 글 (점수·인원은 가장 긴 모양으로)
        Font font = UiTheme.title(20f);
        String[] texts = {"실버벨", "닉네임", "입장", "참가자", "채팅", "준비", "준비 취소", "게임 시작", "전송",
                "대기실  4 / 4명", "방장", "준비 완료", "대기", "10번째 문제 / 10", "골든벨 문제! 점수 2배", "19.7초",
                "점수판", "1위", "-3점", "벨 순서", "답 입력", "최종 순위", "한 판 끝!", "순위", "점수", "대기실로 돌아가기"};

        // then
        for (int i = 0; i < texts.length; i++) {
            assertEquals(-1, font.canDisplayUpTo(texts[i]), texts[i]);
        }
    }
}
