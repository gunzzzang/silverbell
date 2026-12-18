package silverbell.client.ui;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import silverbell.common.Message;
import silverbell.common.MessageType;

/** 채팅 명령어 가르기 (#25, B4) */
class ChatCommandTest {

    @Test
    @DisplayName("명령어가 아닌 글은 그대로 CHAT으로 보낸다")
    void plainTextIsChat() {
        // when
        Message message = ChatCommand.toMessage("안녕 /w");

        // then
        assertEquals(Message.of(MessageType.CHAT, "안녕 /w"), message);
    }

    @Test
    @DisplayName("/w 닉네임 메시지는 WHISPER로 보내고 내 채팅창에 보낸 귓속말을 남긴다")
    void whisperCommand() {
        // when
        Message message = ChatCommand.toMessage("/w 주성 안녕 반가워");
        String local = ChatCommand.localLine("/w 주성 안녕 반가워");

        // then
        assertEquals(Message.of(MessageType.WHISPER, "주성", "안녕 반가워"), message);
        assertEquals("[귓속말 → 주성] 안녕 반가워", local);
    }

    @Test
    @DisplayName("메시지 없는 /w는 보내지 않고 사용법을 띄운다")
    void whisperWithoutTextShowsUsage() {
        // when
        Message message = ChatCommand.toMessage("/w 주성");
        String local = ChatCommand.localLine("/w 주성");

        // then
        assertNull(message);
        assertEquals(ChatCommand.WHISPER_USAGE, local);
    }

    @Test
    @DisplayName("/start·/skip·/gg는 START·SKIP·QUIT|gg로 보낸다")
    void hostAndQuitCommands() {
        // when
        Message start = ChatCommand.toMessage("/start");
        Message skip = ChatCommand.toMessage("/skip");
        Message gg = ChatCommand.toMessage("/gg");

        // then
        assertEquals(Message.of(MessageType.START), start);
        assertEquals(Message.of(MessageType.SKIP), skip);
        assertEquals(Message.of(MessageType.QUIT, "gg"), gg);
    }

    @Test
    @DisplayName("/skipall은 SKIP|all로 보낸다")
    void skipAllCommand() {
        // when
        Message message = ChatCommand.toMessage("/skipall");

        // then
        assertEquals(Message.of(MessageType.SKIP, MessageType.SKIP_ALL), message);
    }

    @Test
    @DisplayName("/help는 서버로 보내지 않고 내 채팅창에 조작법을 띄운다")
    void helpIsLocalOnly() {
        // when
        Message message = ChatCommand.toMessage("/help");
        String local = ChatCommand.localLine("/help");

        // then
        assertNull(message);
        assertEquals(ChatCommand.HELP, local);
    }

    @Test
    @DisplayName("받은 귓속말은 「[귓속말] 보낸 사람: 내용」으로 보인다")
    void receivedWhisperLine() {
        // when
        String line = ChatCommand.whisperLine(Message.of(MessageType.WHISPER, "이건", "안녕;반가워"));

        // then
        assertEquals("[귓속말] 이건: 안녕;반가워", line);
    }
}
