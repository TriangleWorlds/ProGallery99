package com.example.progallery;

import android.net.Uri;
import android.os.Bundle;
import android.util.Base64;
import android.webkit.JavascriptInterface;
import android.webkit.WebChromeClient;
import android.webkit.WebView;
import android.webkit.WebViewClient;
import android.widget.Toast;
import androidx.appcompat.app.AppCompatActivity;
import java.io.ByteArrayOutputStream;
import java.io.InputStream;
import java.util.Locale;

public class ModelViewerActivity extends AppCompatActivity {
    private WebView web;
    private String base64;
    private String extension;

    @Override protected void onCreate(Bundle state) {
        super.onCreate(state);
        getWindow().setStatusBarColor(0xFF17191D);
        getWindow().setNavigationBarColor(0xFF17191D);
        web = new WebView(this);
        web.setBackgroundColor(0xFF17191D);
        web.getSettings().setJavaScriptEnabled(true);
        web.getSettings().setDomStorageEnabled(true);
        web.getSettings().setAllowFileAccess(true);
        web.getSettings().setAllowContentAccess(true);
        web.setWebChromeClient(new WebChromeClient());
        web.addJavascriptInterface(new ModelBridge(), "AndroidModel");
        web.setWebViewClient(new WebViewClient() {
            @Override public void onPageFinished(WebView view, String url) {
                if (base64 != null) {
                    String safe = base64;
                    String ext = extension;
                    web.evaluateJavascript("window.receiveModel('" + safe + "','" + ext + "')", null);
                }
            }
        });
        setContentView(web);
        try {
            readModel(getIntent().getData());
            web.loadUrl("file:///android_asset/model_viewer.html");
        } catch (Exception e) {
            Toast.makeText(this, "Не удалось открыть модель", Toast.LENGTH_LONG).show();
            finish();
        }
    }

    private void readModel(Uri uri) throws Exception {
        if (uri == null) throw new IllegalArgumentException("No model selected");
        String name = queryName(uri).toLowerCase(Locale.ROOT);
        if (name.endsWith(".glb")) extension = "glb";
        else if (name.endsWith(".gltf")) extension = "gltf";
        else if (name.endsWith(".obj")) extension = "obj";
        else throw new IllegalArgumentException("Unsupported format");
        try (InputStream in = getContentResolver().openInputStream(uri);
             ByteArrayOutputStream out = new ByteArrayOutputStream()) {
            if (in == null) throw new IllegalStateException("Cannot read file");
            byte[] buffer = new byte[8192];
            int n, total = 0;
            while ((n = in.read(buffer)) != -1) {
                total += n;
                if (total > 80 * 1024 * 1024) throw new IllegalArgumentException("File is too large (80 MB limit)");
                out.write(buffer, 0, n);
            }
            base64 = Base64.encodeToString(out.toByteArray(), Base64.NO_WRAP);
        }
    }

    private String queryName(Uri uri) {
        String name = uri.getLastPathSegment();
        try (android.database.Cursor c = getContentResolver().query(uri, null, null, null, null)) {
            if (c != null && c.moveToFirst()) {
                int i = c.getColumnIndex(android.provider.OpenableColumns.DISPLAY_NAME);
                if (i >= 0) name = c.getString(i);
            }
        } catch (Exception ignored) {}
        return name == null ? "" : name;
    }

    private class ModelBridge {
        @JavascriptInterface public void showError(String message) {
            runOnUiThread(() -> Toast.makeText(ModelViewerActivity.this, message, Toast.LENGTH_LONG).show());
        }
    }

    @Override public void onBackPressed() {
        if (web != null && web.canGoBack()) web.goBack(); else super.onBackPressed();
    }
    @Override protected void onDestroy() {
        if (web != null) { web.removeJavascriptInterface("AndroidModel"); web.destroy(); }
        super.onDestroy();
    }
}
