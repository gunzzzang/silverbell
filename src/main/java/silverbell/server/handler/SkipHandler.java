package silverbell.server.handler;

import silverbell.common.Message;
import silverbell.server.game.GameRoom;

/** {@code SKIP} → 방장이면 지금 문제를 넘긴다 (#25, B4 {@code /skip}). */
public class SkipHandler implements MessageHandler {

    private final GameRoom room;

    public SkipHandler(GameRoom room) {
        this.room = room;
    }

    @Override
    public void handle(String sender, Message message) {
        room.skip(sender);
    }
}
