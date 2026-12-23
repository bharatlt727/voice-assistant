package com.example.voice;

import org.springframework.stereotype.Service;
import org.vosk.Model;
import org.vosk.Recognizer;

import javax.sound.sampled.AudioInputStream;
import javax.sound.sampled.AudioSystem;
import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

@Service
public class SpeechService {
    private final Map<String, Model> models = new ConcurrentHashMap<>();
    private static final Pattern TEXT = Pattern.compile("\"text\"\\s*:\\s*\"(.*?)\"");

    private Model model(String lang) {
        String key = "hi".equals(lang) ? "hi" : "en";
        return models.computeIfAbsent(key, k -> {
            try {
                return new Model("models/" + k);
            } catch (IOException e) {
                throw new RuntimeException("Could not load model: " + k, e);
            }
        });
    }

    public String transcribe(byte[] wav, String lang) throws Exception {
        try (AudioInputStream in = AudioSystem.getAudioInputStream(new ByteArrayInputStream(wav));
             Recognizer rec = new Recognizer(model(lang), 16000)) {
            byte[] buf = new byte[4096];
            int n;
            while ((n = in.read(buf)) >= 0) {
                rec.acceptWaveForm(buf, n);
            }
            Matcher m = TEXT.matcher(rec.getFinalResult());
            return m.find() ? m.group(1).trim() : "";
        }
    }
}
