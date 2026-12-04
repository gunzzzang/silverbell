package silverbell.server.handler;

import silverbell.common.Message;
import silverbell.server.game.GameRoom;

/**
 * 클라이언트 채팅(CHAT) 메시지를 검증하고 게임 방에 전달한다 (B1, B3).
 */
public final class ChatHandler implements MessageHandler {

    private final GameRoom gameRoom;

    public ChatHandler(GameRoom gameRoom) {
        this.gameRoom = gameRoom;
    }

    @Override
    public void handle(String sender, Message message) {
        String rawText = message.body();
        if (rawText == null || rawText.isBlank()) {
            return;
        }
        // Message.of()는 줄바꿈 문자를 허용하지 않으므로 방어적으로 공백 치환
        String sanitized = rawText.replace("\r", " ").replace("\n", " ");
        gameRoom.chat(sender, sanitized);
    }
}