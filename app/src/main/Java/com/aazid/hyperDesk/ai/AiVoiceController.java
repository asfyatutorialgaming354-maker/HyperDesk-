package com.aazid.hyperdesk.ai;

import android.Manifest;
import android.content.Context;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.os.Build;
import android.os.Bundle;
import android.speech.RecognitionListener;
import android.speech.RecognizerIntent;
import android.speech.SpeechRecognizer;
import android.speech.tts.TextToSpeech;
import android.speech.tts.UtteranceProgressListener;

import androidx.core.content.ContextCompat;

import java.util.ArrayList;
import java.util.Locale;
import java.util.UUID;

public class AiVoiceController {

    public static final String VOICE_BALANCED = "balanced";
    public static final String VOICE_WARM = "warm";
    public static final String VOICE_CRISP = "crisp";

    public interface Listener {
        void onListeningStarted();
        void onRmsChanged(float rmsDb);
        void onPartialTranscript(String text);
        void onFinalTranscript(String text);
        void onVoiceError(String message);
        void onListeningStopped();
        void onSpeakingStarted();
        void onSpeakingFinished();
    }

    private final Context context;
    private final Listener listener;
    private SpeechRecognizer speechRecognizer;
    private TextToSpeech textToSpeech;
    private boolean ttsReady = false;
    private boolean listening = false;
    private boolean speaking = false;
    private String pendingSpeech = null;
    private String languageCode = "id";
    private String voiceProfile = VOICE_BALANCED;

    public AiVoiceController(Context context, Listener listener) {
        this.context = context.getApplicationContext();
        this.listener = listener;
        initTts();
    }

    private void initTts() {
        try {
            textToSpeech = new TextToSpeech(context, status -> {
                if (status == TextToSpeech.SUCCESS) {
                    ttsReady = true;
                    applyTtsConfiguration();
                    if (pendingSpeech != null && !pendingSpeech.isEmpty()) {
                        String text = pendingSpeech;
                        pendingSpeech = null;
                        speak(text);
                    }
                } else {
                    ttsReady = false;
                }
            });
            textToSpeech.setOnUtteranceProgressListener(new UtteranceProgressListener() {
                @Override
                public void onStart(String utteranceId) {
                    speaking = true;
                    if (listener != null) listener.onSpeakingStarted();
                }

                @Override
                public void onDone(String utteranceId) {
                    speaking = false;
                    if (listener != null) listener.onSpeakingFinished();
                }

                @Override
                public void onError(String utteranceId) {
                    speaking = false;
                    if (listener != null) listener.onSpeakingFinished();
                }
            });
        } catch (Exception ignored) {
            ttsReady = false;
        }
    }

    public void updatePreferences(String languageCode, String voiceProfile) {
        this.languageCode = (languageCode != null && "en".equalsIgnoreCase(languageCode)) ? "en" : "id";
        this.voiceProfile = (voiceProfile != null && !voiceProfile.trim().isEmpty()) ? voiceProfile : VOICE_BALANCED;
        if (ttsReady) {
            applyTtsConfiguration();
        }
    }

    private void applyTtsConfiguration() {
        if (textToSpeech == null || !ttsReady) return;
        Locale target = "en".equalsIgnoreCase(languageCode) ? Locale.US : new Locale("id", "ID");
        try {
            int res = textToSpeech.setLanguage(target);
            if ((res == TextToSpeech.LANG_MISSING_DATA || res == TextToSpeech.LANG_NOT_SUPPORTED)
                    && !"en".equalsIgnoreCase(languageCode)) {
                textToSpeech.setLanguage(Locale.US);
            }
            if (VOICE_WARM.equals(voiceProfile)) {
                textToSpeech.setPitch(0.92f);
                textToSpeech.setSpeechRate(0.95f);
            } else if (VOICE_CRISP.equals(voiceProfile)) {
                textToSpeech.setPitch(1.08f);
                textToSpeech.setSpeechRate(1.08f);
            } else {
                textToSpeech.setPitch(1.0f);
                textToSpeech.setSpeechRate(1.0f);
            }
        } catch (Exception ignored) {
        }
    }

    public boolean hasAudioPermission() {
        return ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO)
                == PackageManager.PERMISSION_GRANTED;
    }

    public boolean isRecognitionAvailable() {
        try {
            return SpeechRecognizer.isRecognitionAvailable(context);
        } catch (Exception e) {
            return false;
        }
    }

    public boolean isListening() {
        return listening;
    }

    public boolean isSpeaking() {
        return speaking;
    }

    public Intent buildFallbackRecognizerIntent(String langCode) {
        Intent intent = new Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH);
        intent.putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM);
        String bcp47 = "en".equalsIgnoreCase(langCode) ? "en-US" : "id-ID";
        intent.putExtra(RecognizerIntent.EXTRA_LANGUAGE, bcp47);
        intent.putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS, true);
        intent.putExtra(RecognizerIntent.EXTRA_PROMPT, "HyperDesk AI");
        return intent;
    }

    public boolean startListening(String langCode) {
        updatePreferences(langCode, voiceProfile);
        if (!hasAudioPermission()) {
            return false;
        }
        stopSpeaking();
        if (!isRecognitionAvailable()) {
            if (listener != null) {
                listener.onVoiceError("Speech recognition service unavailable on this device.");
            }
            return false;
        }
        try {
            if (speechRecognizer != null) {
                speechRecognizer.destroy();
                speechRecognizer = null;
            }
            speechRecognizer = SpeechRecognizer.createSpeechRecognizer(context);
            speechRecognizer.setRecognitionListener(new RecognitionListener() {
                @Override
                public void onReadyForSpeech(Bundle params) {
                    listening = true;
                    if (listener != null) listener.onListeningStarted();
                }

                @Override public void onBeginningOfSpeech() {}

                @Override
                public void onRmsChanged(float rmsdB) {
                    if (listener != null) listener.onRmsChanged(rmsdB);
                }

                @Override public void onBufferReceived(byte[] buffer) {}

                @Override
                public void onEndOfSpeech() {
                    listening = false;
                }

                @Override
                public void onError(int error) {
                    listening = false;
                    if (listener != null) {
                        listener.onListeningStopped();
                        listener.onVoiceError(mapSpeechError(error));
                    }
                }

                @Override
                public void onResults(Bundle results) {
                    listening = false;
                    ArrayList<String> matches = results != null
                            ? results.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION) : null;
                    String text = (matches != null && !matches.isEmpty()) ? matches.get(0) : "";
                    if (listener != null) {
                        listener.onListeningStopped();
                        if (text != null && !text.trim().isEmpty()) {
                            listener.onFinalTranscript(text.trim());
                        }
                    }
                }

                @Override
                public void onPartialResults(Bundle partialResults) {
                    ArrayList<String> matches = partialResults != null
                            ? partialResults.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION) : null;
                    if (matches != null && !matches.isEmpty() && listener != null) {
                        listener.onPartialTranscript(matches.get(0));
                    }
                }

                @Override public void onEvent(int eventType, Bundle params) {}
            });

            Intent intent = new Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH);
            intent.putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM);
            String bcp47 = "en".equalsIgnoreCase(this.languageCode) ? "en-US" : "id-ID";
            intent.putExtra(RecognizerIntent.EXTRA_LANGUAGE, bcp47);
            intent.putExtra(RecognizerIntent.EXTRA_LANGUAGE_PREFERENCE, bcp47);
            intent.putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS, true);
            intent.putExtra(RecognizerIntent.EXTRA_MAX_RESULTS, 1);

            listening = true;
            if (listener != null) listener.onListeningStarted();
            speechRecognizer.startListening(intent);
            return true;
        } catch (Exception e) {
            listening = false;
            if (listener != null) {
                listener.onListeningStopped();
                listener.onVoiceError("Unable to start microphone speech recognizer.");
            }
            return false;
        }
    }

    public void stopListening() {
        listening = false;
        if (speechRecognizer != null) {
            try {
                speechRecognizer.stopListening();
                speechRecognizer.cancel();
            } catch (Exception ignored) {
            }
        }
        if (listener != null) listener.onListeningStopped();
    }

    public void speak(String rawText) {
        if (rawText == null || rawText.trim().isEmpty()) return;
        String clean = sanitizeForSpeech(rawText);
        if (clean.isEmpty()) return;
        if (!ttsReady || textToSpeech == null) {
            pendingSpeech = clean;
            return;
        }
        applyTtsConfiguration();
        String utteranceId = UUID.randomUUID().toString();
        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.LOLLIPOP) {
                textToSpeech.speak(clean, TextToSpeech.QUEUE_FLUSH, null, utteranceId);
            } else {
                java.util.HashMap<String, String> params = new java.util.HashMap<>();
                params.put(TextToSpeech.Engine.KEY_PARAM_UTTERANCE_ID, utteranceId);
                textToSpeech.speak(clean, TextToSpeech.QUEUE_FLUSH, params);
            }
        } catch (Exception ignored) {
        }
    }

    public void stopSpeaking() {
        pendingSpeech = null;
        speaking = false;
        if (textToSpeech != null) {
            try {
                textToSpeech.stop();
            } catch (Exception ignored) {
            }
        }
        if (listener != null) listener.onSpeakingFinished();
    }

    public void release() {
        stopListening();
        stopSpeaking();
        if (speechRecognizer != null) {
            try {
                speechRecognizer.destroy();
            } catch (Exception ignored) {
            }
            speechRecognizer = null;
        }
        if (textToSpeech != null) {
            try {
                textToSpeech.shutdown();
            } catch (Exception ignored) {
            }
            textToSpeech = null;
        }
        ttsReady = false;
    }

    private String sanitizeForSpeech(String text) {
        String clean = text
                .replaceAll("```[\\s\\S]*?```", " code snippet ")
                .replaceAll("[`*_#>-]", " ")
                .replaceAll("\\s+", " ")
                .trim();
        if (clean.length() > 600) {
            clean = clean.substring(0, 600);
        }
        return clean;
    }

    private String mapSpeechError(int code) {
        if (code == SpeechRecognizer.ERROR_AUDIO) return "Audio recording error.";
        if (code == SpeechRecognizer.ERROR_INSUFFICIENT_PERMISSIONS) return "Microphone permission required.";
        if (code == SpeechRecognizer.ERROR_NETWORK || code == SpeechRecognizer.ERROR_NETWORK_TIMEOUT) {
            return "Speech recognition network error.";
        }
        if (code == SpeechRecognizer.ERROR_NO_MATCH) return "No speech detected. Try again.";
        if (code == SpeechRecognizer.ERROR_SPEECH_TIMEOUT) return "Listening timed out.";
        return "Speech recognition error (" + code + ").";
    }
}
