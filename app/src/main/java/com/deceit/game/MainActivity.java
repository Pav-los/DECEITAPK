package com.deceit.game;

import android.app.Activity;
import android.content.Intent;
import android.graphics.Color;
import android.net.Uri;
import android.os.Bundle;
import android.speech.tts.TextToSpeech;
import android.speech.tts.UtteranceProgressListener;
import android.webkit.JavascriptInterface;
import android.webkit.WebChromeClient;
import android.webkit.WebResourceRequest;
import android.webkit.WebSettings;
import android.webkit.WebView;
import android.webkit.WebViewClient;

import java.util.Locale;

public class MainActivity extends Activity {
    // The game page this app shows. Change it here if the address ever changes.
    private static final String URL = "https://pav-los.github.io/DECEITWEBAPP/";
    private static final String HOST = "pav-los.github.io";

    private WebView web;
    private TextToSpeech tts;
    private volatile boolean ttsReady = false;

    @Override
    protected void onCreate(Bundle state) {
        super.onCreate(state);
        web = new WebView(this);
        web.setBackgroundColor(Color.parseColor("#0f1b2d"));
        setContentView(web);

        WebSettings s = web.getSettings();
        s.setJavaScriptEnabled(true);
        s.setDomStorageEnabled(true);
        s.setMediaPlaybackRequiresUserGesture(false);

        // The narrator's voice: the page calls DeceitTTS.speak(text, lang, id)
        // and gets window.ttsDone(id) back when the sentence has been spoken.
        tts = new TextToSpeech(this, status -> {
            ttsReady = status == TextToSpeech.SUCCESS;
            if (ttsReady) {
                tts.setSpeechRate(0.95f);
                tts.setOnUtteranceProgressListener(new UtteranceProgressListener() {
                    @Override public void onStart(String id) {}
                    @Override public void onDone(String id) { done(id); }
                    @Override public void onError(String id) { done(id); }
                });
            }
        });
        web.addJavascriptInterface(new Voice(), "DeceitTTS");

        web.setWebChromeClient(new WebChromeClient());
        web.setWebViewClient(new WebViewClient() {
            @Override
            public boolean shouldOverrideUrlLoading(WebView view, WebResourceRequest request) {
                Uri u = request.getUrl();
                if (HOST.equals(u.getHost())) return false;
                startActivity(new Intent(Intent.ACTION_VIEW, u));
                return true;
            }
        });

        if (state != null) web.restoreState(state);
        else web.loadUrl(URL);
    }

    private void done(String id) {
        final String safe = id.replaceAll("[^0-9A-Za-z_-]", "");
        web.post(() -> web.evaluateJavascript("window.ttsDone&&window.ttsDone('" + safe + "')", null));
    }

    private class Voice {
        @JavascriptInterface
        public boolean speak(String text, String lang, String id) {
            if (!ttsReady) return false;
            Locale loc;
            switch (lang) {
                case "el": loc = new Locale("el", "GR"); break;
                case "de": loc = Locale.GERMANY; break;
                case "fr": loc = Locale.FRANCE; break;
                case "es": loc = new Locale("es", "ES"); break;
                case "it": loc = Locale.ITALY; break;
                default: loc = Locale.UK;
            }
            int r = tts.setLanguage(loc);
            if (r == TextToSpeech.LANG_MISSING_DATA || r == TextToSpeech.LANG_NOT_SUPPORTED) return false;
            return tts.speak(text, TextToSpeech.QUEUE_FLUSH, null, id) == TextToSpeech.SUCCESS;
        }

        @JavascriptInterface
        public void stop() {
            if (ttsReady) tts.stop();
        }
    }

    @Override
    protected void onSaveInstanceState(Bundle out) {
        super.onSaveInstanceState(out);
        web.saveState(out);
    }

    @Override
    public void onBackPressed() {
        if (web.canGoBack()) web.goBack();
        else super.onBackPressed();
    }

    @Override
    protected void onDestroy() {
        if (tts != null) tts.shutdown();
        super.onDestroy();
    }
}
