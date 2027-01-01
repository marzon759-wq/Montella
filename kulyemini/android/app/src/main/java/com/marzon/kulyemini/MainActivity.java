package com.marzon.kulyemini;

import android.app.Activity;
import android.content.Context;
import android.os.Build;
import android.os.Bundle;
import android.os.VibrationEffect;
import android.os.Vibrator;
import android.speech.tts.TextToSpeech;
import android.speech.tts.UtteranceProgressListener;
import android.view.View;
import android.view.WindowInsets;
import android.view.WindowInsetsController;
import android.view.WindowManager;
import android.webkit.JavascriptInterface;
import android.webkit.RenderProcessGoneDetail;
import android.webkit.WebResourceRequest;
import android.webkit.WebResourceResponse;
import android.webkit.WebSettings;
import android.webkit.WebView;
import android.webkit.WebViewClient;
import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.util.HashMap;
import java.util.Locale;
import java.util.Map;

/** Oyunu paket içindeki dosyalardan açan tam ekran WebView. İnternet izni yoktur. */
public class MainActivity extends Activity {
  private static final String KOK = "https://oyun.yerel/";
  private WebView web;
  private TextToSpeech tts;
  private volatile boolean sesHazir;

  @Override protected void onCreate(Bundle b) {
    super.onCreate(b);
    getWindow().addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);
    kur();
    tts = new TextToSpeech(this, durum -> {
      if (durum != TextToSpeech.SUCCESS || tts == null) return;
      int r = tts.setLanguage(new Locale("tr", "TR"));
      sesHazir = r >= TextToSpeech.LANG_AVAILABLE;
      tts.setOnUtteranceProgressListener(new UtteranceProgressListener() {
        @Override public void onStart(String id) { }
        @Override public void onDone(String id) { js("window.__ttsDone&&__ttsDone()"); }
        @Override public void onError(String id) { js("window.__ttsDone&&__ttsDone()"); }
      });
    });
    if (Build.VERSION.SDK_INT >= 33) getOnBackInvokedDispatcher().registerOnBackInvokedCallback(0, this::geri);
  }

  private void kur() {
    web = new WebView(this);
    web.setBackgroundColor(0xFF120A08);
    web.setOverScrollMode(View.OVER_SCROLL_NEVER);
    WebSettings s = web.getSettings();
    s.setJavaScriptEnabled(true);
    s.setDomStorageEnabled(true);
    s.setMediaPlaybackRequiresUserGesture(false);
    s.setAllowFileAccess(false);
    s.setAllowContentAccess(false);
    s.setTextZoom(100);
    web.addJavascriptInterface(new Kopru(), "Droid");
    web.setWebViewClient(new WebViewClient() {
      @Override public WebResourceResponse shouldInterceptRequest(WebView v, WebResourceRequest q) { return dosya(q.getUrl().toString()); }
      @Override public boolean shouldOverrideUrlLoading(WebView v, WebResourceRequest q) { return !q.getUrl().toString().startsWith(KOK); }
      @Override public boolean onRenderProcessGone(WebView v, RenderProcessGoneDetail d) { v.destroy(); web = null; kur(); return true; } // kayıttan devam edilir
    });
    setContentView(web);
    tamEkran();
    web.loadUrl(KOK + "index.html");
  }

  private WebResourceResponse dosya(String url) {
    Map<String, String> h = new HashMap<>();
    if (url.startsWith(KOK)) {
      String yol = url.substring(KOK.length()).split("[?#]")[0];
      try { return new WebResourceResponse(tur(yol), yol.matches(".*\\.(html|js|css)") ? "utf-8" : null, 200, "OK", h, getAssets().open("www/" + yol)); } catch (IOException ignored) { }
    }
    return new WebResourceResponse("text/plain", "utf-8", 404, "Yok", h, new ByteArrayInputStream(new byte[0]));
  }

  private static String tur(String y) {
    if (y.endsWith(".html")) return "text/html";
    if (y.endsWith(".js")) return "text/javascript";
    if (y.endsWith(".css")) return "text/css";
    if (y.endsWith(".png")) return "image/png";
    if (y.endsWith(".ogg")) return "audio/ogg";
    if (y.endsWith(".woff2")) return "font/woff2";
    if (y.endsWith(".glb")) return "model/gltf-binary";
    return "application/octet-stream";
  }

  private void js(String k) { runOnUiThread(() -> { if (web != null) web.evaluateJavascript(k, null); }); }
  private void geri() { js("window.__back&&__back()"); }
  @SuppressWarnings("deprecation") @Override public void onBackPressed() { geri(); }

  @SuppressWarnings("deprecation") private void tamEkran() {
    if (Build.VERSION.SDK_INT >= 30) {
      getWindow().setDecorFitsSystemWindows(false);
      WindowInsetsController c = getWindow().getDecorView().getWindowInsetsController();
      if (c != null) { c.hide(WindowInsets.Type.systemBars()); c.setSystemBarsBehavior(WindowInsetsController.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE); }
    } else getWindow().getDecorView().setSystemUiVisibility(View.SYSTEM_UI_FLAG_IMMERSIVE_STICKY | View.SYSTEM_UI_FLAG_FULLSCREEN | View.SYSTEM_UI_FLAG_HIDE_NAVIGATION | View.SYSTEM_UI_FLAG_LAYOUT_STABLE | View.SYSTEM_UI_FLAG_LAYOUT_FULLSCREEN | View.SYSTEM_UI_FLAG_LAYOUT_HIDE_NAVIGATION);
  }
  @Override public void onWindowFocusChanged(boolean f) { super.onWindowFocusChanged(f); if (f) tamEkran(); }
  @Override protected void onPause() { super.onPause(); if (tts != null) tts.stop(); if (web != null) { web.evaluateJavascript("window.__pause&&__pause(true)", null); web.onPause(); } }
  @Override protected void onResume() { super.onResume(); tamEkran(); if (web != null) { web.onResume(); js("window.__pause&&__pause(false)"); } }
  @Override protected void onDestroy() { if (tts != null) tts.shutdown(); if (web != null) { web.destroy(); web = null; } super.onDestroy(); }

  private final class Kopru {
    @JavascriptInterface public boolean speak(String m, float perde, float hiz, float ses) {
      if (!sesHazir || tts == null) return false;
      tts.setPitch(perde); tts.setSpeechRate(hiz);
      Bundle p = new Bundle(); p.putFloat(TextToSpeech.Engine.KEY_PARAM_VOLUME, ses);
      return tts.speak(m, TextToSpeech.QUEUE_FLUSH, p, "s") == TextToSpeech.SUCCESS;
    }
    @JavascriptInterface public void hush() { if (tts != null) tts.stop(); }
    @SuppressWarnings("deprecation") @JavascriptInterface public void vibrate(int ms) {
      Vibrator v = (Vibrator) getSystemService(Context.VIBRATOR_SERVICE); if (v == null || !v.hasVibrator()) return;
      if (Build.VERSION.SDK_INT >= 26) v.vibrate(VibrationEffect.createOneShot(Math.max(1, Math.min(ms, 400)), VibrationEffect.DEFAULT_AMPLITUDE)); else v.vibrate(ms);
    }
    @JavascriptInterface public void quit() { runOnUiThread(MainActivity.this::finish); }
  }
}
