package silverbell.client.ui;

import silverbell.common.Message;
import silverbell.common.MessageType;

/**
 * 채팅 명령어를 보낼 메시지로 바꾼다 (#25, B4). 대기실·게임 화면 채팅 입력칸이 보내기 직전에 같이 쓴다.
 *
 * <pre>
 * /w 닉네임 메시지  → WHISPER|닉네임;메시지 (귓속말)
 * /start           → START (방장, #19)
 * /skip            → SKIP  (방장)
 * /skipall         → SKIP|all (방장, 남은 문제를 모두 넘기고 결과로, #77)
 * /gg              → QUIT|gg (기권)
 * /help            → 보내지 않고 내 채팅창에만 조작법
 * 그 밖            → CHAT
 * </pre>
 */
public final class ChatCommand {

    /** {@code /help}를 치면 내 채팅창에 띄우는 조작법 */
    static final String HELP = "[도움말] 스페이스바: 벨 · 숫자 1~4: 보기 고르기 · Enter: 채팅창 열기·보내기, 단답형 답 보내기\n"
            + "[도움말] /w 닉네임 메시지: 귓속말 · /gg: 기권 · /start: 게임 시작(방장) · /skip: 문제 넘기기(방장)"
            + " · /skipall: 바로 결과 보기(방장)";

    /** {@code /w} 형식이 틀렸을 때 */
    static final String WHISPER_USAGE = "[도움말] 귓속말은 /w 닉네임 메시지 로 보내요";

    private ChatCommand() {
    }

    /**
     * 입력한 글을 서버로 보낼 메시지로 바꾼다. 서버로 보내지 않는 것({@code /help}, 형식이 틀린 {@code /w})은 {@code null}.
     */
    public static Message toMessage(String text) {
        String command = text.trim();
        if (command.equals("/start")) {
            return Message.of(MessageType.START);
        }
        if (command.equals("/skip")) {
            return Message.of(MessageType.SKIP);
        }
        if (command.equals("/skipall")) {
            return Message.of(MessageType.SKIP, MessageType.SKIP_ALL);
        }
        if (command.equals("/gg")) {
            return Message.of(MessageType.QUIT, "gg");
        }
        if (command.equals("/help")) {
            return null;
        }
        if (command.equals("/w")) {
            return null;
        }
        if (command.startsWith("/w ")) {
            String[] parts = command.substring(3).trim().split(" ", 2); // 닉네임, 메시지
            if (parts.length < 2 || parts[1].isBlank()) {
                return null;
            }
            return Message.of(MessageType.WHISPER, parts[0], parts[1].trim());
        }
        return Message.of(MessageType.CHAT, text);
    }

    /**
     * 서버로 보내지 않고 내 채팅창에만 띄울 줄. {@code /help}면 조작법, 귓속말이면 「[귓속말 → 주성] 안녕」, 없으면 {@code null}.
     */
    public static String localLine(String text) {
        String command = text.trim();
        if (command.equals("/help")) {
            return HELP;
        }
        if (command.equals("/w") || command.startsWith("/w ")) {
            Message whisper = toMessage(text);
            if (whisper == null) {
                return WHISPER_USAGE;
            }
            String[] parts = whisper.values(2);
            return "[귓속말 → " + parts[0] + "] " + parts[1];
        }
        return null;
    }

    /** 받은 {@code WHISPER|이건;안녕} → 「[귓속말] 이건: 안녕」 */
    public static String whisperLine(Message message) {
        String[] parts = message.values(2);
        if (parts.length < 2) {
            return null;
        }
        return "[귓속말] " + parts[0] + ": " + parts[1];
    }
}
