package com.samr.engineering;

import android.app.Activity;
import android.os.Bundle;
import android.content.Intent;
import android.net.Uri;
import android.webkit.*;
import android.print.PrintManager;
import android.print.PrintAttributes;
import android.view.View;
import android.widget.Toast;
import java.io.OutputStream;
import java.nio.charset.StandardCharsets;

public class MainActivity extends Activity {
    private WebView web;
    private ValueCallback<Uri[]> fileCallback;
    private String pendingExport;
    private static final int PICK = 10, EXPORT = 11;
    @Override public void onCreate(Bundle state) {
        super.onCreate(state);
        getWindow().setStatusBarColor(0xff072431);
        getWindow().setNavigationBarColor(0xff072431);
        web = new WebView(this);
        setContentView(web);
        WebSettings s = web.getSettings();
        s.setJavaScriptEnabled(true); s.setDomStorageEnabled(true);
        s.setAllowFileAccess(false); s.setAllowContentAccess(true);
        s.setAllowFileAccessFromFileURLs(false); s.setAllowUniversalAccessFromFileURLs(false);
        s.setTextZoom(100);
        // WebView's built-in asset URL is available even with file access disabled.
        web.addJavascriptInterface(new ExportBridge(), "SamrAndroid");
        web.setWebViewClient(new WebViewClient() {
            @Override public boolean shouldOverrideUrlLoading(WebView v, WebResourceRequest r) {
                String u = r.getUrl().toString();
                return !u.startsWith("file:///android_asset/");
            }
        });
        web.setWebChromeClient(new WebChromeClient() {
            @Override public boolean onShowFileChooser(WebView v, ValueCallback<Uri[]> cb, FileChooserParams params) {
                if (fileCallback != null) fileCallback.onReceiveValue(null);
                fileCallback = cb;
                try { startActivityForResult(params.createIntent(), PICK); }
                catch (Exception e) { fileCallback.onReceiveValue(null); fileCallback = null; }
                return true;
            }
        });
        web.setDownloadListener((url, agent, disposition, mime, length) -> {
            Toast.makeText(this, "Use the in-app JSON export", Toast.LENGTH_SHORT).show();
        });
        web.loadUrl("file:///android_asset/index.html");
    }
    public class ExportBridge {
        @JavascriptInterface public void saveJson(String data) {
            runOnUiThread(() -> {
                pendingExport = data;
                Intent i = new Intent(Intent.ACTION_CREATE_DOCUMENT).addCategory(Intent.CATEGORY_OPENABLE)
                    .setType("application/json").putExtra(Intent.EXTRA_TITLE, "SAMR-reports.json");
                try { startActivityForResult(i, EXPORT); } catch (Exception e) { pendingExport = null; }
            });
        }
        @JavascriptInterface public void printPage() {
            runOnUiThread(() -> {
                PrintManager pm = (PrintManager)getSystemService(PRINT_SERVICE);
                pm.print("SAMR", web.createPrintDocumentAdapter("SAMR"), new PrintAttributes.Builder().build());
            });
        }
    }
    @Override protected void onActivityResult(int request, int result, Intent data) {
        super.onActivityResult(request, result, data);
        if (request == PICK && fileCallback != null) {
            fileCallback.onReceiveValue(WebChromeClient.FileChooserParams.parseResult(result, data)); fileCallback = null;
        } else if (request == EXPORT) {
            if (result == RESULT_OK && data != null && data.getData() != null && pendingExport != null) {
                try (OutputStream out = getContentResolver().openOutputStream(data.getData())) {
                    if (out != null) out.write(pendingExport.getBytes(StandardCharsets.UTF_8));
                } catch (Exception e) { Toast.makeText(this, "Export failed", Toast.LENGTH_SHORT).show(); }
            }
            pendingExport = null;
        }
    }
    @Override public void onBackPressed() {
        web.evaluateJavascript("(function(){let d=document.getElementById('samr-drawer');if(d&&d.classList.contains('open')){document.getElementById('samr-drawer-shade').click();return true;}if(location.hash && location.hash!=='#/'){location.hash='#/';return true;}return false;})()", value -> { if (!"true".equals(value)) super.onBackPressed(); });
    }
}
