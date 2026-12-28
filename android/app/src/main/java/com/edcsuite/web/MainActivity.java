package com.edcsuite.web;

import android.app.Activity;
import android.content.Intent;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.util.Base64;
import android.view.KeyEvent;
import android.view.ViewGroup;
import android.webkit.ConsoleMessage;
import android.webkit.JavascriptInterface;
import android.webkit.ValueCallback;
import android.webkit.WebChromeClient;
import android.webkit.WebResourceRequest;
import android.webkit.WebResourceResponse;
import android.webkit.WebSettings;
import android.webkit.WebView;
import android.webkit.WebViewClient;
import android.widget.Toast;

import androidx.webkit.WebViewAssetLoader;

import java.io.OutputStream;

/**
 * Thin offline shell around the EDC15P Web suite.
 *
 * The suite is a single self-contained index.html with no network use. It is served
 * from the APK assets over an https:// origin (WebViewAssetLoader) so that the page
 * keeps a normal web origin instead of file://.
 *
 * Two bridges are needed because a phone has no drag-and-drop and no download folder
 * the page may write to:
 *   - <input type="file"> is routed to the Storage Access Framework (onShowFileChooser)
 *   - blob:/data: downloads produced by the page are intercepted in JS, handed to
 *     AndroidFiles.saveFile() and written through ACTION_CREATE_DOCUMENT, so the user
 *     picks the destination. No storage permission is ever required.
 */
public class MainActivity extends Activity {

    private static final String ASSET_HOST = "appassets.androidplatform.net";
    private static final String START_URL =
            "https://" + ASSET_HOST + "/assets/webapp/index.html";

    private static final int REQ_PICK_FILE = 1001;
    private static final int REQ_CREATE_FILE = 1002;

    private WebView web;
    private WebViewAssetLoader assetLoader;

    private ValueCallback<Uri[]> filePathCallback;
    private byte[] pendingSaveBytes;
    private String pendingSaveName;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        assetLoader = new WebViewAssetLoader.Builder()
                .setDomain(ASSET_HOST)
                .addPathHandler("/assets/", new WebViewAssetLoader.AssetsPathHandler(this))
                .build();

        web = new WebView(this);
        web.setLayoutParams(new ViewGroup.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
        setContentView(web);

        WebSettings s = web.getSettings();
        s.setJavaScriptEnabled(true);
        s.setDomStorageEnabled(true);
        s.setAllowFileAccess(false);
        s.setAllowContentAccess(false);
        s.setLoadWithOverviewMode(true);
        s.setUseWideViewPort(true);
        s.setSupportZoom(true);
        s.setBuiltInZoomControls(true);
        s.setDisplayZoomControls(false);
        s.setTextZoom(100);
        s.setCacheMode(WebSettings.LOAD_NO_CACHE);

        web.addJavascriptInterface(new FilesBridge(), "AndroidFiles");

        web.setWebViewClient(new WebViewClient() {
            @Override
            public WebResourceResponse shouldInterceptRequest(WebView view, WebResourceRequest request) {
                return assetLoader.shouldInterceptRequest(request.getUrl());
            }

            @Override
            public boolean shouldOverrideUrlLoading(WebView view, WebResourceRequest request) {
                // Everything the suite needs is local; nothing leaves the app.
                return !ASSET_HOST.equals(request.getUrl().getHost());
            }

            @Override
            public void onPageFinished(WebView view, String url) {
                view.evaluateJavascript(DOWNLOAD_HOOK, null);
            }
        });

        web.setWebChromeClient(new WebChromeClient() {
            @Override
            public boolean onShowFileChooser(WebView view,
                                             ValueCallback<Uri[]> callback,
                                             FileChooserParams params) {
                if (filePathCallback != null) {
                    filePathCallback.onReceiveValue(null);
                }
                filePathCallback = callback;

                Intent pick = new Intent(Intent.ACTION_OPEN_DOCUMENT);
                pick.addCategory(Intent.CATEGORY_OPENABLE);
                // .bin has no reliable MIME mapping on Android, so accept anything.
                pick.setType("*/*");
                try {
                    startActivityForResult(pick, REQ_PICK_FILE);
                    return true;
                } catch (Exception e) {
                    filePathCallback = null;
                    toast("No file manager available");
                    return false;
                }
            }

            @Override
            public boolean onConsoleMessage(ConsoleMessage m) {
                return true;
            }
        });

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.KITKAT) {
            WebView.setWebContentsDebuggingEnabled(false);
        }

        if (savedInstanceState != null) {
            web.restoreState(savedInstanceState);
        } else {
            web.loadUrl(START_URL);
        }
    }

    /** Routes page-generated blob/data downloads to the Storage Access Framework. */
    private static final String DOWNLOAD_HOOK =
            "(function(){" +
            "if(window.__edcDownloadHook)return;window.__edcDownloadHook=true;" +
            "function b64(buf){var b=new Uint8Array(buf),s='',c=0x8000;" +
            "for(var i=0;i<b.length;i+=c){s+=String.fromCharCode.apply(null,b.subarray(i,i+c));}" +
            "return btoa(s);}" +
            "window.addEventListener('click',function(ev){" +
            "var a=ev.target;while(a&&a.tagName!=='A'){a=a.parentElement;}" +
            "if(!a||!a.hasAttribute('download'))return;" +
            "var href=a.getAttribute('href')||'';" +
            "if(href.indexOf('blob:')!==0&&href.indexOf('data:')!==0)return;" +
            "ev.preventDefault();ev.stopPropagation();" +
            "var name=a.getAttribute('download')||'download.bin';" +
            "var x=new XMLHttpRequest();x.open('GET',href,true);x.responseType='arraybuffer';" +
            "x.onload=function(){try{AndroidFiles.saveFile(name,b64(x.response));}" +
            "catch(e){AndroidFiles.toast('Save failed: '+e);}};" +
            "x.onerror=function(){AndroidFiles.toast('Could not read the generated file');};" +
            "x.send();},true);})();";

    private class FilesBridge {
        @JavascriptInterface
        public void saveFile(final String name, final String base64) {
            final byte[] data;
            try {
                data = Base64.decode(base64, Base64.DEFAULT);
            } catch (IllegalArgumentException e) {
                toast("Could not decode the generated file");
                return;
            }
            runOnUiThread(new Runnable() {
                @Override
                public void run() {
                    pendingSaveBytes = data;
                    pendingSaveName = (name == null || name.isEmpty()) ? "download.bin" : name;

                    Intent create = new Intent(Intent.ACTION_CREATE_DOCUMENT);
                    create.addCategory(Intent.CATEGORY_OPENABLE);
                    create.setType("application/octet-stream");
                    create.putExtra(Intent.EXTRA_TITLE, pendingSaveName);
                    try {
                        startActivityForResult(create, REQ_CREATE_FILE);
                    } catch (Exception e) {
                        pendingSaveBytes = null;
                        toast("No file manager available");
                    }
                }
            });
        }

        @JavascriptInterface
        public void toast(final String msg) {
            MainActivity.this.toast(msg);
        }
    }

    @Override
    protected void onActivityResult(int requestCode, int resultCode, Intent data) {
        if (requestCode == REQ_PICK_FILE) {
            if (filePathCallback != null) {
                filePathCallback.onReceiveValue(
                        WebChromeClient.FileChooserParams.parseResult(resultCode, data));
                filePathCallback = null;
            }
            return;
        }

        if (requestCode == REQ_CREATE_FILE) {
            byte[] bytes = pendingSaveBytes;
            String name = pendingSaveName;
            pendingSaveBytes = null;
            pendingSaveName = null;

            if (resultCode != Activity.RESULT_OK || data == null || data.getData() == null) {
                return;
            }
            if (bytes == null) {
                toast("Nothing to write");
                return;
            }
            try (OutputStream out = getContentResolver().openOutputStream(data.getData())) {
                if (out == null) {
                    toast("Could not open the destination");
                    return;
                }
                out.write(bytes);
                out.flush();
                toast("Saved " + name + " (" + bytes.length + " B)");
            } catch (Exception e) {
                toast("Write failed: " + e.getMessage());
            }
            return;
        }

        super.onActivityResult(requestCode, resultCode, data);
    }

    private void toast(final String msg) {
        runOnUiThread(new Runnable() {
            @Override
            public void run() {
                Toast.makeText(MainActivity.this, msg, Toast.LENGTH_LONG).show();
            }
        });
    }

    @Override
    public boolean onKeyDown(int keyCode, KeyEvent event) {
        if (keyCode == KeyEvent.KEYCODE_BACK && web != null && web.canGoBack()) {
            web.goBack();
            return true;
        }
        return super.onKeyDown(keyCode, event);
    }

    @Override
    protected void onSaveInstanceState(Bundle outState) {
        super.onSaveInstanceState(outState);
        if (web != null) {
            web.saveState(outState);
        }
    }

    @Override
    protected void onDestroy() {
        if (web != null) {
            web.destroy();
            web = null;
        }
        super.onDestroy();
    }
}
