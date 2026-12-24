package br.com.sdoaph;

import android.Manifest;
import android.app.*;
import android.content.*;
import android.content.pm.PackageManager;
import android.net.Uri;
import android.os.*;
import android.provider.MediaStore;
import android.webkit.*;
import android.util.Base64;
import android.view.View;
import android.view.WindowInsets;
import android.view.WindowManager;
import android.widget.FrameLayout;
import android.widget.Toast;
import androidx.core.app.ActivityCompat;
import androidx.core.content.ContextCompat;
import java.io.*;
import java.util.*;

public class MainActivity extends Activity {
  static final int REQ_PERM = 44, REQ_FILE = 55;
  WebView web;
  ValueCallback<Uri[]> chooser;
  GeolocationPermissions.Callback pendingGeo;
  String pendingOrigin;
  Uri cameraOutputUri;

  boolean temLocalizacao() {
    return ContextCompat.checkSelfPermission(this, Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED
        || ContextCompat.checkSelfPermission(this, Manifest.permission.ACCESS_COARSE_LOCATION) == PackageManager.PERMISSION_GRANTED;
  }

  @Override public void onCreate(Bundle b) {
    super.onCreate(b);
    // Bloqueia capturas de tela e a miniatura na lista de apps recentes.
    getWindow().setFlags(WindowManager.LayoutParams.FLAG_SECURE, WindowManager.LayoutParams.FLAG_SECURE);
    web = new WebView(this);
    WebSettings s = web.getSettings();
    s.setJavaScriptEnabled(true);
    s.setDomStorageEnabled(true);
    s.setDatabaseEnabled(true);
    s.setAllowFileAccess(false); // os arquivos de android_asset continuam acessíveis
    s.setGeolocationEnabled(true);
    web.addJavascriptInterface(new Bridge(), "SDOTracking");

    web.setWebViewClient(new WebViewClient() {
      @Override public boolean shouldOverrideUrlLoading(WebView v, WebResourceRequest r) {
        Uri u = r.getUrl();
        if (u.toString().startsWith("file:///android_asset/")) return false;
        // Nada externo é carregado dentro do app, pois a página tem acesso à ponte nativa.
        if ("https".equals(u.getScheme())) {
          try { startActivity(new Intent(Intent.ACTION_VIEW, u)); } catch (Exception ignored) {}
        }
        return true;
      }
    });

    web.setWebChromeClient(new WebChromeClient() {
      @Override public void onGeolocationPermissionsShowPrompt(String origin, GeolocationPermissions.Callback cb) {
        if (temLocalizacao()) { cb.invoke(origin, true, false); return; }
        pendingGeo = cb; pendingOrigin = origin;
        requestPermissionsIfNeeded();
      }
      @Override public boolean onShowFileChooser(WebView w, ValueCallback<Uri[]> cb, FileChooserParams p) {
        if (chooser != null) chooser.onReceiveValue(null);
        chooser = cb;
        try {
          boolean pdf = Arrays.toString(p.getAcceptTypes()).contains("pdf");
          Intent pick = new Intent(Intent.ACTION_GET_CONTENT);
          pick.addCategory(Intent.CATEGORY_OPENABLE);
          pick.setType(pdf ? "*/*" : "image/*");
          if (pdf) pick.putExtra(Intent.EXTRA_MIME_TYPES, new String[]{"image/*", "application/pdf"});
          pick.putExtra(Intent.EXTRA_ALLOW_MULTIPLE, p.getMode() == FileChooserParams.MODE_OPEN_MULTIPLE);
          cameraOutputUri = null;
          if (p.isCaptureEnabled() && Build.VERSION.SDK_INT >= 29) {
            new AlertDialog.Builder(MainActivity.this)
              .setItems(new String[]{"Tirar foto", "Galeria"}, (d, n) -> abrir(n == 0 ? null : pick))
              .setOnCancelListener(d -> cancelar()).show();
          } else abrir(pick);
        }
        catch (Exception e) { chooser = null; return false; }
        return true;
      }
    });

    // Android 15 desenha atrás das barras do sistema: reserva o espaço delas e do teclado.
    FrameLayout root = new FrameLayout(this);
    root.addView(web);
    if (Build.VERSION.SDK_INT >= 30) root.setOnApplyWindowInsetsListener((View v, WindowInsets in) -> {
      android.graphics.Insets x = in.getInsets(WindowInsets.Type.systemBars() | WindowInsets.Type.displayCutout() | WindowInsets.Type.ime());
      v.setPadding(x.left, x.top, x.right, x.bottom);
      return WindowInsets.CONSUMED;
    });
    setContentView(root);
    web.loadUrl("file:///android_asset/index.html");
    requestPermissionsIfNeeded();
  }

  void cancelar() { if (chooser != null) chooser.onReceiveValue(null); chooser = null; }

  void abrir(Intent i) {
    try {
      if (i == null) {
        ContentValues cv = new ContentValues();
        cv.put(MediaStore.Images.Media.DISPLAY_NAME, "SDO_APH_" + System.currentTimeMillis() + ".jpg");
        cv.put(MediaStore.Images.Media.MIME_TYPE, "image/jpeg");
        cv.put(MediaStore.Images.Media.RELATIVE_PATH, Environment.DIRECTORY_PICTURES + "/SDO-APH");
        cameraOutputUri = getContentResolver().insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, cv);
        i = new Intent(MediaStore.ACTION_IMAGE_CAPTURE).putExtra(MediaStore.EXTRA_OUTPUT, cameraOutputUri);
        i.setClipData(ClipData.newRawUri("foto", cameraOutputUri));
        i.addFlags(Intent.FLAG_GRANT_WRITE_URI_PERMISSION | Intent.FLAG_GRANT_READ_URI_PERMISSION);
      }
      startActivityForResult(i, REQ_FILE);
    } catch (Exception e) { Toast.makeText(this, "Não foi possível abrir a câmera ou a galeria", Toast.LENGTH_LONG).show(); cancelar(); }
  }

  void requestPermissionsIfNeeded() {
    String[] p = {Manifest.permission.ACCESS_FINE_LOCATION, Manifest.permission.ACCESS_COARSE_LOCATION,
      Manifest.permission.POST_NOTIFICATIONS};
    ActivityCompat.requestPermissions(this, p, REQ_PERM);
  }

  @Override public void onRequestPermissionsResult(int code, String[] perms, int[] res) {
    super.onRequestPermissionsResult(code, perms, res);
    if (code == REQ_PERM && pendingGeo != null) {
      pendingGeo.invoke(pendingOrigin, temLocalizacao(), false);
      pendingGeo = null; pendingOrigin = null;
    }
  }

  @Override protected void onActivityResult(int req, int res, Intent data) {
    if (req == REQ_FILE && chooser != null) {
      Uri[] r = null;
      if (res == RESULT_OK && cameraOutputUri != null && (data == null || data.getData() == null)) {
        r = new Uri[]{cameraOutputUri};
        cameraOutputUri = null;
      } else if (res == RESULT_OK && data != null) {
        ClipData clip = data.getClipData();
        if (clip != null) {
          r = new Uri[clip.getItemCount()];
          for (int i = 0; i < r.length; i++) r[i] = clip.getItemAt(i).getUri();
        } else if (data.getData() != null) r = new Uri[]{data.getData()};
      }
      if (res != RESULT_OK && cameraOutputUri != null) { try { getContentResolver().delete(cameraOutputUri, null, null); } catch (Exception ignored) {} cameraOutputUri = null; }
      chooser.onReceiveValue(r);
      chooser = null;
      return;
    }
    super.onActivityResult(req, res, data);
  }

  class Bridge {
    @JavascriptInterface public void http(String id, String url, String headers, String body) {
      new Thread(() -> {
        int status = 0; byte[] out;
        try {
          java.net.URL u = new java.net.URL(url);
          if (!"https".equals(u.getProtocol()) || !Arrays.asList("generativelanguage.googleapis.com", "overpass-api.de", "overpass.kumi.systems", "overpass.private.coffee").contains(u.getHost()))
            throw new IOException("endereço não permitido");
          java.net.HttpURLConnection c = (java.net.HttpURLConnection) u.openConnection();
          c.setConnectTimeout(15000); c.setReadTimeout(60000); c.setRequestMethod("POST"); c.setDoOutput(true);
          c.setRequestProperty("User-Agent", "SDO-APH/1.4 (Android)");
          org.json.JSONObject h = new org.json.JSONObject(headers);
          for (Iterator<String> k = h.keys(); k.hasNext();) { String n = k.next(); c.setRequestProperty(n, h.getString(n)); }
          try (OutputStream o = c.getOutputStream()) { o.write(body.getBytes("UTF-8")); }
          status = c.getResponseCode();
          ByteArrayOutputStream buf = new ByteArrayOutputStream();
          try (InputStream in = status < 400 ? c.getInputStream() : c.getErrorStream()) {
            byte[] b = new byte[8192]; int n;
            while (in != null && (n = in.read(b)) > 0) buf.write(b, 0, n);
          }
          out = buf.toByteArray();
        } catch (Exception e) { status = 0; out = String.valueOf(e.getMessage()).getBytes(); }
        final String js = "window.__http('" + id.replaceAll("[^0-9]", "") + "'," + status + ",'" + Base64.encodeToString(out, Base64.NO_WRAP) + "')";
        runOnUiThread(() -> web.evaluateJavascript(js, null));
      }).start();
    }
    @JavascriptInterface public String encrypt(String plain) { try{return Crypto.encrypt(plain);}catch(Exception e){return "ERROR:"+e.getMessage();} }
    @JavascriptInterface public String decrypt(String cipher) { try{return Crypto.decrypt(cipher);}catch(Exception e){return "ERROR:"+e.getMessage();} }
    @JavascriptInterface public boolean start(String sessionId) {
      if (!GpsStore.valid(sessionId)) return false;
      if (!temLocalizacao()) { runOnUiThread(() -> requestPermissionsIfNeeded()); return false; }
      GpsStore.deleteOthers(MainActivity.this, sessionId);
      Intent i = new Intent(MainActivity.this, LocationService.class);
      i.putExtra("session_id", sessionId);
      try { ContextCompat.startForegroundService(MainActivity.this, i); return true; }
      catch (Exception e) { return false; }
    }
    @JavascriptInterface public void stop(String sessionId) {
      stopService(new Intent(MainActivity.this, LocationService.class));
      if (GpsStore.valid(sessionId)) GpsStore.delete(MainActivity.this, sessionId);
    }
    @JavascriptInterface public String getPoints(String sessionId, String since) {
      if (!GpsStore.valid(sessionId)) return "[]";
      long t = 0;
      try { t = Long.parseLong(since); } catch (Exception ignored) {}
      return GpsStore.read(MainActivity.this, sessionId, t);
    }
    @JavascriptInterface public String saveFile(String base64, String filename, String mime) {
      try {
        byte[] bytes = android.util.Base64.decode(base64, android.util.Base64.DEFAULT);
        String safe = (filename == null ? "arquivo" : filename).replaceAll("[^A-Za-z0-9._-]", "_");
        String type = mime == null || mime.isEmpty() ? "application/octet-stream" : mime;
        Uri saved;
        if (Build.VERSION.SDK_INT >= 29) {
          ContentValues values = new ContentValues();
          values.put(MediaStore.Downloads.DISPLAY_NAME, safe);
          values.put(MediaStore.Downloads.MIME_TYPE, type);
          values.put(MediaStore.Downloads.RELATIVE_PATH, Environment.DIRECTORY_DOWNLOADS + "/SDO-APH");
          values.put(MediaStore.Downloads.IS_PENDING, 1);
          Uri uri = getContentResolver().insert(MediaStore.Downloads.EXTERNAL_CONTENT_URI, values);
          if (uri == null) throw new IOException("Não foi possível criar o arquivo em Downloads");
          try (OutputStream out = getContentResolver().openOutputStream(uri)) { if (out == null) throw new IOException("Falha ao abrir arquivo"); out.write(bytes); }
          values.clear(); values.put(MediaStore.Downloads.IS_PENDING, 0);
          getContentResolver().update(uri, values, null, null);
          saved = uri;
        } else {
          File dir = new File(getExternalFilesDir(Environment.DIRECTORY_DOWNLOADS), "SDO-APH");
          if (!dir.exists() && !dir.mkdirs()) throw new IOException("Não foi possível criar a pasta");
          File file = new File(dir, safe);
          try (FileOutputStream out = new FileOutputStream(file)) { out.write(bytes); }
          saved = Uri.fromFile(file);
        }
        final String msg = Build.VERSION.SDK_INT >= 29 ? "Arquivo salvo em Downloads/SDO-APH" : "Arquivo salvo na pasta Android/data/br.com.sdoaph/files/Download/SDO-APH";
        runOnUiThread(() -> Toast.makeText(MainActivity.this, msg, Toast.LENGTH_LONG).show());
        return saved.toString();
      } catch (Exception e) {
        return "ERROR:" + (e.getMessage() == null ? "falha ao salvar o arquivo" : e.getMessage());
      }
    }
  }

  @Override public void onBackPressed() {
    if (web != null && web.canGoBack()) web.goBack(); else super.onBackPressed();
  }
}
