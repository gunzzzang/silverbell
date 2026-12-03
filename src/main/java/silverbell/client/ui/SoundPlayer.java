package silverbell.client.ui;

import java.io.BufferedInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.util.HashMap;

import javax.sound.sampled.AudioFormat;
import javax.sound.sampled.AudioInputStream;
import javax.sound.sampled.AudioSystem;
import javax.sound.sampled.Clip;
import javax.sound.sampled.LineEvent;
import javax.sound.sampled.LineListener;
import javax.sound.sampled.LineUnavailableException;
import javax.sound.sampled.UnsupportedAudioFileException;

import silverbell.client.net.MessageRouter;
import silverbell.common.AnswerResult;
import silverbell.common.Message;
import silverbell.common.MessageType;

/**
 * 효과음 (#28, H3). 화면 영역 클래스(#7)에는 넣지 않고, 이 클래스 하나가 {@link MessageRouter}에 직접 등록해 소리를 낸다.
 *
 * <pre>
 * QUESTION        출제음 (새 문제)
 * QUEUE           벨 (줄이 늘었을 때만. 퇴장·차례 넘김으로 줄어들 때는 소리 없음)
 * RESULT          정답 / 오답 (오답·시간 초과)
 * COUNTDOWN 3·2·1 카운트다운 (0은 취소라 소리 없음)
 * HINT            힌트 (초성 공개)
 * REVEAL          정답 공개 (그 문제에서 정답이 안 나왔을 때만. 정답 소리와 겹치지 않게)
 * END             결과 (한 판 끝)
 * </pre>
 *
 * 소리 파일은 {@code src/main/resources/sounds/}의 WAV이고, 출처는 README에 적었다.
 * 파일이 없거나 재생에 실패해도(소리 장치가 없는 PC 등) 로그만 남기고 게임은 계속된다.
 */
public class SoundPlayer {

    static final String QUESTION = "question";
    static final String BELL = "bell";
    static final String CORRECT = "correct";
    static final String WRONG = "wrong";
    static final String COUNTDOWN = "countdown";
    static final String HINT = "hint";
    static final String REVEAL = "reveal";
    static final String RESULT = "result";

    private static final String[] NAMES = {QUESTION, BELL, CORRECT, WRONG, COUNTDOWN, HINT, REVEAL, RESULT};

    /** 소리 이름 → 미리 읽어 둔 소리. 재생할 때마다 파일을 다시 읽지 않는다. */
    private final HashMap<String, Sound> sounds = new HashMap<>();
    /** 지금 문제의 벨 줄 길이. 이보다 길어졌을 때만 벨을 울린다. */
    private int queueSize;
    /** 지금 문제에서 정답이 나왔는지. 나왔으면 정답 공개 소리를 내지 않는다. */
    private boolean correctThisRound;

    public SoundPlayer() {
        for (String name : NAMES) {
            load(name);
        }
    }

    /** 받을 메시지를 등록한다. 화면 고치기처럼 EDT에서 불린다({@link MessageRouter}). */
    public void register(MessageRouter router) {
        router.on(MessageType.QUESTION, message -> onQuestion());
        router.on(MessageType.QUEUE, message -> onQueue(message));
        router.on(MessageType.RESULT, message -> onResult(message));
        router.on(MessageType.COUNTDOWN, message -> onCountdown(message));
        router.on(MessageType.HINT, message -> play(HINT));
        router.on(MessageType.REVEAL, message -> onReveal());
        router.on(MessageType.END, message -> play(RESULT));
    }

    void onQuestion() {
        queueSize = 0;
        correctThisRound = false;
        play(QUESTION);
    }

    /** {@code QUEUE|주성;이건} → 줄 길이 2. 빈 줄은 {@code QUEUE|}. */
    void onQueue(Message message) {
        int size = message.body().isEmpty() ? 0 : message.body().split(";").length;
        if (size > queueSize) {
            play(BELL); // 누군가 벨을 눌러 줄이 늘었다
        }
        queueSize = size;
    }

    /** {@code RESULT|이건;정답;2} → 정답 소리, 오답·시간 초과 → 오답 소리 */
    void onResult(Message message) {
        String[] parts = message.values(3);
        if (parts.length < 2) {
            return;
        }
        if (AnswerResult.CORRECT.equals(parts[1])) {
            correctThisRound = true;
            play(CORRECT);
        } else {
            play(WRONG);
        }
    }

    void onCountdown(Message message) {
        if (!"0".equals(message.body())) { // 0은 카운트다운 취소(#19)
            play(COUNTDOWN);
        }
    }

    void onReveal() {
        if (!correctThisRound) {
            play(REVEAL); // 시간이 다 됐거나 모두 틀렸거나 /skip
        }
    }

    /**
     * 그 이름의 소리를 낸다. 소리마다 {@link Clip}을 새로 만들어서, 같은 소리가 연달아 나도 앞 소리가 끊기지 않는다.
     * {@code start()}는 기다리지 않고 바로 돌아오고 재생은 Java Sound가 따로 해서 화면이 멈추지 않는다.
     * 테스트는 이 메서드를 덮어써서 어떤 소리를 냈는지만 기록한다.
     */
    void play(String name) {
        Sound sound = sounds.get(name);
        if (sound == null) {
            return; // 파일이 없으면 소리 없이 계속
        }
        try {
            final Clip clip = AudioSystem.getClip();                             // 소리 하나를 재생할 줄
            clip.open(sound.format, sound.data, 0, sound.data.length);         // 미리 읽어 둔 소리를 담는다
            clip.addLineListener(new LineListener() {
                @Override
                public void update(LineEvent event) {
                    if (event.getType() == LineEvent.Type.STOP) {
                        clip.close(); // 다 재생하면 자원을 돌려준다
                    }
                }
            });
            clip.start();
        } catch (LineUnavailableException | RuntimeException e) { // 소리 장치가 없거나 재생 실패: 게임은 계속
            System.out.println("[효과음] 재생 실패 " + name + ": " + e.getMessage());
        }
    }

    /** {@code /sounds/이름.wav}를 읽어 둔다. 없거나 못 읽으면 그 소리만 빼고 넘어간다. */
    private void load(String name) {
        InputStream in = SoundPlayer.class.getResourceAsStream("/sounds/" + name + ".wav");
        if (in == null) {
            System.out.println("[효과음] 파일 없음: " + name + ".wav");
            return;
        }
        // AudioSystem은 앞부분을 읽었다 되돌리므로(mark/reset) BufferedInputStream으로 감싼다
        try (AudioInputStream audio = AudioSystem.getAudioInputStream(new BufferedInputStream(in))) {
            sounds.put(name, new Sound(audio.getFormat(), audio.readAllBytes()));
        } catch (IOException | UnsupportedAudioFileException e) {
            System.out.println("[효과음] 읽기 실패 " + name + ": " + e.getMessage());
        }
    }

    /** 미리 읽어 둔 소리 하나: 형식과 소리 데이터 */
    private static class Sound {
        final AudioFormat format;
        final byte[] data;

        Sound(AudioFormat format, byte[] data) {
            this.format = format;
            this.data = data;
        }
    }
}
