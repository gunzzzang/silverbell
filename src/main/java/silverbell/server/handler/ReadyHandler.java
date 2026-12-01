package silverbell.server.handler;

import silverbell.common.Message;
import silverbell.server.game.GameRoom;

/**
 * 참가자의 준비/준비 취소({@code READY}) 요청을 방에 전달한다 (#19, Q15).
 */
public class ReadyHandler implements MessageHandler {

    private final GameRoom gameRoom;

    public ReadyHandler(GameRoom gameRoom) {
        this.gameRoom = gameRoom;
    }

    @Override
    public void handle(String sender, Message message) {
        gameRoom.toggleReady(sender);
    }
}