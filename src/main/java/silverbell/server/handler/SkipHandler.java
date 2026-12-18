package silverbell.server.handler;

import silverbell.common.Message;
import silverbell.common.MessageType;
import silverbell.server.game.GameRoom;

/** {@code SKIP} → 방장이면 지금 문제를 넘긴다 (#25, B4 {@code /skip}). {@code SKIP|all}이면 남은 문제를 모두 넘기고 결과로 (#77, {@code /skipall}). */
public class SkipHandler implements MessageHandler {

    private final GameRoom room;

    public SkipHandler(GameRoom room) {
        this.room = room;
    }

    @Override
    public void handle(String sender, Message message) {
        if (MessageType.SKIP_ALL.equals(message.body())) {
            room.skipAll(sender); // /skipall: 남은 문제를 모두 넘기고 결과로 (#77)
            return;
        }
        room.skip(sender);
    }
}
