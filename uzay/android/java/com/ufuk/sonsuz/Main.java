package com.ufuk.sonsuz;

import android.app.Activity;
import android.graphics.Color;
import android.os.Build;
import android.os.Bundle;
import android.util.Log;
import android.view.View;
import android.view.WindowManager;
import android.webkit.ConsoleMessage;
import android.webkit.RenderProcessGoneDetail;
import android.webkit.WebChromeClient;
import android.webkit.WebResourceRequest;
import android.webkit.WebResourceResponse;
import android.webkit.WebSettings;
import android.webkit.WebView;
import android.webkit.WebViewClient;
import android.widget.Toast;
import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.util.Collections;

/** Oyunu uygulama içindeki dosyalardan, internetsiz açan tam ekran WebView. */
public class Main extends Activity {
  static final String HOST = "appassets.androidplatform.net";
  WebView web; long lastBack; int crashes;

  @Override protected void onCreate(Bundle b) {
    super.onCreate(b);
    getWindow().addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);
    if (Build.VERSION.SDK_INT >= 28) {
      WindowManager.LayoutParams p = getWindow().getAttributes();
      p.layoutInDisplayCutoutMode = WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_SHORT_EDGES;
      getWindow().setAttributes(p);
    }
    open();
    if (Build.VERSION.SDK_INT >= 33) getOnBackInvokedDispatcher().registerOnBackInvokedCallback(0, this::back);
  }

  void open() {
    web = new WebView(this);
    web.setBackgroundColor(Color.BLACK);
    web.setOverScrollMode(View.OVER_SCROLL_NEVER);
    WebSettings s = web.getSettings();
    s.setJavaScriptEnabled(true); s.setDomStorageEnabled(true); s.setMediaPlaybackRequiresUserGesture(false);
    s.setAllowFileAccess(false); s.setAllowContentAccess(false); s.setTextZoom(100); s.setSupportZoom(false);
    web.setWebChromeClient(new WebChromeClient() {
      @Override public boolean onConsoleMessage(ConsoleMessage m) { Log.i("Ufuk", m.messageLevel() + " " + m.message() + " @" + m.sourceId() + ":" + m.lineNumber()); return true; }
    });
    web.setWebViewClient(new WebViewClient() {
      @Override public WebResourceResponse shouldInterceptRequest(WebView v, WebResourceRequest r) {
        String path = r.getUrl().getPath();
        if (HOST.equals(r.getUrl().getHost()) && path != null) {
          if (path.equals("/")) path = "/index.html";
          try { return new WebResourceResponse(mime(path), path.endsWith(".woff2") ? null : "utf-8", getAssets().open("www" + path)); } catch (IOException e) { /* 404 */ }
        }
        return new WebResourceResponse("text/plain", "utf-8", 404, "Not Found", Collections.<String, String>emptyMap(), new ByteArrayInputStream(new byte[0]));
      }
      @Override public boolean shouldOverrideUrlLoading(WebView v, WebResourceRequest r) { return !HOST.equals(r.getUrl().getHost()); }
      @Override public boolean onRenderProcessGone(WebView v, RenderProcessGoneDetail d) { // bellek bitince yeniden aç, üst üste olursa bırak
        setContentView(new View(Main.this)); v.destroy();
        if (++crashes > 3) { Toast.makeText(Main.this, "Android System WebView çöktü. Play Store’dan güncelleyip yeniden dene.", Toast.LENGTH_LONG).show(); finish(); return true; }
        open(); return true;
      }
    });
    setContentView(web);
    web.loadUrl("https://" + HOST + "/index.html");
    immersive();
  }

  static String mime(String p) {
    if (p.endsWith(".html")) return "text/html";
    if (p.endsWith(".js")) return "text/javascript";
    if (p.endsWith(".css")) return "text/css";
    if (p.endsWith(".woff2")) return "font/woff2";
    return "text/plain";
  }

  @SuppressWarnings("deprecation") void immersive() {
    getWindow().getDecorView().setSystemUiVisibility(View.SYSTEM_UI_FLAG_IMMERSIVE_STICKY | View.SYSTEM_UI_FLAG_FULLSCREEN | View.SYSTEM_UI_FLAG_HIDE_NAVIGATION
      | View.SYSTEM_UI_FLAG_LAYOUT_STABLE | View.SYSTEM_UI_FLAG_LAYOUT_FULLSCREEN | View.SYSTEM_UI_FLAG_LAYOUT_HIDE_NAVIGATION);
  }

  /** Geri: oyunun menüsünü açar/kapatır; art arda iki kez basınca çıkar. */
  void back() {
    long t = System.currentTimeMillis();
    if (t - lastBack < 1500) { finish(); return; }
    lastBack = t;
    web.evaluateJavascript("dispatchEvent(new KeyboardEvent('keydown',{code:'Escape',key:'Escape',bubbles:true}));dispatchEvent(new KeyboardEvent('keyup',{code:'Escape',key:'Escape'}))", null);
    Toast.makeText(this, "Çıkmak için bir daha bas", Toast.LENGTH_SHORT).show();
  }
  @Override public void onBackPressed() { back(); }
  @Override public void onWindowFocusChanged(boolean f) { super.onWindowFocusChanged(f); if (f) immersive(); }
  @Override protected void onPause() { super.onPause(); web.onPause(); web.pauseTimers(); }
  @Override protected void onResume() { super.onResume(); web.resumeTimers(); web.onResume(); immersive(); }
  @Override protected void onDestroy() { web.destroy(); super.onDestroy(); }
}
