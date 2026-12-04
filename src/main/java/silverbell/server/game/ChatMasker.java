package silverbell.server.game;

import java.util.List;
import java.util.Locale;

/**
 * 라운드 진행 중 단답형 문제의 정답이 채팅에 포함되면 가린다 (#24, B3 정답 가리기·N6 정답 노출 방지).
 */
public final class ChatMasker {

    static final String MASKED_TEXT = "***";

    private ChatMasker() {
    }

    /**
     * 채팅 메시지에 정답 후보 중 하나라도 포함되어 있으면 {@value #MASKED_TEXT}를 반환한다.
     * 띄어쓰기 위치가 달라도 정규화(공백 제거·소문자 변환) 후 포함 여부를 판별한다.
     */
    public static String maskIfContainsAnswer(String message, List<String> answers) {
        if (message == null || answers == null || answers.isEmpty()) {
            return message;
        }

        String normalizedMessage = normalize(message);
        if (normalizedMessage.isEmpty()) {
            return message;
        }

        for (String answer : answers) {
            String normalizedAnswer = normalize(answer);
            if (!normalizedAnswer.isEmpty() && normalizedMessage.contains(normalizedAnswer)) {
                return MASKED_TEXT;
            }
        }
        return message;
    }

    private static String normalize(String text) {
        if (text == null) {
            return "";
        }
        return text.replaceAll("\\s+", "").toLowerCase(Locale.ROOT);
    }
}