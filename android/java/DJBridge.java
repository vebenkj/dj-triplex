package no.vebenkj.djtriplex;

import android.app.Activity;
import android.content.Context;
import android.content.Intent;
import android.media.AudioAttributes;
import android.media.AudioFocusRequest;
import android.media.AudioManager;
import android.media.MediaPlayer;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.speech.tts.TextToSpeech;
import android.speech.tts.UtteranceProgressListener;
import android.util.Base64;
import android.view.WindowManager;
import android.webkit.JavascriptInterface;
import android.webkit.WebView;

import java.io.File;
import java.io.FileOutputStream;
import java.util.Locale;

/**
 * Broen mellom DJ-konsollet (JavaScript) og Android.
 * Stemmen spilles med "midlertidig lydfokus som kan dempes", slik GPS-stemmer gjør.
 * Da senker Android Spotify automatisk mens DJ-en snakker, og skrur opp igjen etterpå.
 */
public class DJBridge {

    private final Activity act;
    private final WebView web;
    private final AudioManager am;
    private final Handler main = new Handler(Looper.getMainLooper());
    private final AudioAttributes attrs;

    private TextToSpeech tts;
    private boolean ttsReady = false;
    private MediaPlayer player;
    private AudioFocusRequest focusReq;

    DJBridge(Activity act, WebView web) {
        this.act = act;
        this.web = web;
        this.am = (AudioManager) act.getSystemService(Context.AUDIO_SERVICE);
        this.attrs = new AudioAttributes.Builder()
                .setUsage(AudioAttributes.USAGE_ASSISTANCE_NAVIGATION_GUIDANCE)
                .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH)
                .build();

        tts = new TextToSpeech(act.getApplicationContext(), status -> {
            if (status != TextToSpeech.SUCCESS) return;
            int r = tts.setLanguage(new Locale("nb", "NO"));
            if (r < 0) r = tts.setLanguage(new Locale("no", "NO"));
            tts.setAudioAttributes(attrs);
            tts.setSpeechRate(1.08f);
            tts.setPitch(1.05f);
            ttsReady = true;
        });
        tts.setOnUtteranceProgressListener(new UtteranceProgressListener() {
            @Override public void onStart(String id) { }
            @Override public void onDone(String id) { finish(id); }
            @Override public void onError(String id) { finish(id); }
            @Override public void onError(String id, int code) { finish(id); }
        });
    }

    private static float clamp(float v) {
        return Math.max(0f, Math.min(1f, v));
    }

    private void focus(boolean on) {
        if (on) {
            if (focusReq != null) return;
            focusReq = new AudioFocusRequest.Builder(AudioManager.AUDIOFOCUS_GAIN_TRANSIENT_MAY_DUCK)
                    .setAudioAttributes(attrs)
                    .setWillPauseWhenDucked(false)
                    .setOnAudioFocusChangeListener(change -> { })
                    .build();
            am.requestAudioFocus(focusReq);
        } else if (focusReq != null) {
            am.abandonAudioFocusRequest(focusReq);
            focusReq = null;
        }
    }

    private void finish(String id) {
        main.post(() -> {
            focus(false);
            String safe = id == null ? "" : id.replaceAll("[^A-Za-z0-9_.-]", "");
            web.evaluateJavascript("window.__djNativeDone && window.__djNativeDone('" + safe + "')", null);
        });
    }

    private void releasePlayer() {
        if (player != null) {
            try { player.release(); } catch (Exception ignored) { }
            player = null;
        }
    }

    @JavascriptInterface
    public boolean isApp() {
        return true;
    }

    /** Leser opp tekst med telefonens norske stemme (reserve når ElevenLabs ikke brukes). */
    @JavascriptInterface
    public void speak(String text, float volume, String id) {
        main.post(() -> {
            if (!ttsReady) { finish(id); return; }
            focus(true);
            Bundle p = new Bundle();
            p.putFloat(TextToSpeech.Engine.KEY_PARAM_VOLUME, clamp(volume));
            if (tts.speak(text, TextToSpeech.QUEUE_FLUSH, p, id) != TextToSpeech.SUCCESS) finish(id);
        });
    }

    /** Spiller en ElevenLabs-replikk (mp3, base64). */
    @JavascriptInterface
    public void playAudio(String b64, float volume, String id) {
        main.post(() -> {
            try {
                releasePlayer();
                byte[] data = Base64.decode(b64, Base64.DEFAULT);
                File f = new File(act.getCacheDir(), "dj-line.mp3");
                try (FileOutputStream out = new FileOutputStream(f)) { out.write(data); }
                MediaPlayer mp = new MediaPlayer();
                player = mp;
                mp.setAudioAttributes(attrs);
                mp.setDataSource(f.getAbsolutePath());
                float v = clamp(volume);
                mp.setVolume(v, v);
                mp.setOnCompletionListener(m -> { releasePlayer(); finish(id); });
                mp.setOnErrorListener((m, what, extra) -> { releasePlayer(); finish(id); return true; });
                mp.prepare();
                focus(true);
                mp.start();
            } catch (Exception e) {
                releasePlayer();
                finish(id);
            }
        });
    }

    @JavascriptInterface
    public void setVoiceVolume(float volume) {
        main.post(() -> { if (player != null) { float v = clamp(volume); player.setVolume(v, v); } });
    }

    @JavascriptInterface
    public void stop() {
        main.post(() -> {
            releasePlayer();
            if (tts != null) tts.stop();
            focus(false);
        });
    }

    /** Når kvelden starter: hold skjermen på og kjør en forgrunnstjeneste, så Android ikke stopper DJ-en. */
    @JavascriptInterface
    public void session(boolean on) {
        main.post(() -> {
            Intent i = new Intent(act, DJService.class);
            if (on) {
                act.getWindow().addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);
                try { act.startForegroundService(i); } catch (Exception ignored) { }
            } else {
                act.getWindow().clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);
                act.stopService(i);
            }
        });
    }

    void shutdown() {
        releasePlayer();
        focus(false);
        if (tts != null) tts.shutdown();
        act.stopService(new Intent(act, DJService.class));
    }
}
