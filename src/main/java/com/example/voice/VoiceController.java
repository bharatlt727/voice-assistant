package com.example.voice;

import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;

@RestController
public class VoiceController {
    private static final String AGENT_URL = "http://127.0.0.1:5678/webhook/agent";
    private final SpeechService speech;
    private final HttpClient http = HttpClient.newBuilder().version(HttpClient.Version.HTTP_1_1).build();

    public VoiceController(SpeechService speech) {
        this.speech = speech;
    }

    @PostMapping(value = "/stt", produces = "text/plain;charset=UTF-8")
    public String stt(@RequestParam(defaultValue = "en") String lang, @RequestBody byte[] wav) throws Exception {
        return speech.transcribe(wav, lang);
    }

    @PostMapping("/ask")
    public ResponseEntity<byte[]> ask(@RequestBody byte[] json) throws Exception {
        HttpRequest req = HttpRequest.newBuilder()
                .uri(URI.create(AGENT_URL))
                .timeout(Duration.ofSeconds(180))
                .header("Content-Type", "application/json; charset=utf-8")
                .POST(HttpRequest.BodyPublishers.ofByteArray(json))
                .build();
        HttpResponse<byte[]> res = http.send(req, HttpResponse.BodyHandlers.ofByteArray());
        return ResponseEntity.status(res.statusCode())
                .contentType(MediaType.parseMediaType("application/json;charset=UTF-8"))
                .body(res.body());
    }
}
