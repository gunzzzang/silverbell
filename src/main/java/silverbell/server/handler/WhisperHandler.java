package silverbell.server.handler;

import silverbell.common.Message;
import silverbell.server.game.GameRoom;

/**
 * {@code WHISPER|받는 사람;메시지} → 받는 사람에게만 {@code WHISPER|보낸 사람;메시지} (#25, B4 귓속말).
 * 수업 {@code JavaChatServer}의 {@code /to} case를 핸들러 하나로 옮겼다.
 */
public class WhisperHandler implements MessageHandler {

    private final GameRoom room;

    public WhisperHandler(GameRoom room) {
        this.room = room;
    }

    @Override
    public void handle(String sender, Message message) {
        String[] parts = message.values(2); // 받는 사람;메시지 (메시지에 ;가 있어도 마지막 값에 그대로)
        if (parts.length < 2 || parts[1].isBlank()) {
            return;
        }
        room.whisper(sender, parts[0], parts[1]);
    }
}
