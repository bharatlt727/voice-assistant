# Voice Assistant (fully local)

A voice assistant that understands English and Hindi, runs entirely on your own machine, and needs no cloud AI service.

## How it works

Browser mic -> Java (Spring Boot + Vosk speech-to-text) -> n8n workflow -> local LLM (Ollama) -> spoken reply

- Voice in: Vosk offline speech recognition (Java)
- Brain: n8n workflow plus a local Qwen 2.5 model through Ollama
- Voice out: the browser's built-in speech synthesis

## Features

- Memory: "remember ..." saves notes the assistant uses in later replies
- Tasks: "add task ...", "tasks", "done 1" (also works in Hindi)
- Approval levels per action: auto, ask, or never (change with "set policy send auto")
- Owner-away mode: "away on" runs auto actions, queues the rest for approval, blocks money, and logs everything. "summary" or "away off" reports what happened
- Hindi and English replies in the same language the user speaks

## Run it

1. Install Node.js, Java 21+, and Ollama, then run: ollama pull qwen2.5:7b
2. Start n8n: npx n8n. Import n8n-workflow.json (paste it onto an empty canvas) and publish it
3. Download the Vosk models into a models folder here: models/en and models/hi
   (vosk-model-small-en-us-0.15 and vosk-model-small-hi-0.22 from alphacephei.com/vosk/models)
4. Start the app: ./mvnw spring-boot:run
5. Open http://localhost:8080

## Roadmap

- Email reading and drafting with approval
- Whisper for better Hindi accuracy
- Odia support
- Phone access over the local network
