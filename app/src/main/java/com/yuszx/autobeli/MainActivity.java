package com.yuszx.autobeli;

import android.app.*;
import android.graphics.Color;
import android.net.Uri;
import android.os.*;
import android.view.WindowManager;
import android.webkit.*;
import android.widget.*;
import org.json.*;
import java.io.InputStream;
import java.util.*;

public class MainActivity extends Activity {
    private WebView web;
    private TextView info;
    private Button kunci;
    private String script = "", path = "", varian = "[]";
    private long target = 0, maks = 0;
    private final Handler handler = new Handler(Looper.getMainLooper());

    private final Runnable cek = new Runnable() {
        @Override public void run() {
            if (target > 0) {
                long s = Math.max(0, (target - System.currentTimeMillis()) / 1000);
                info.setText(String.format(Locale.US, "Target terkunci  %02d:%02d:%02d",
                        s / 3600, s / 60 % 60, s % 60));
            } else {
                web.evaluateJavascript("/flash\\s*sale/i.test(document.body.innerText)",
                    r -> { if (target == 0) info.setText("true".equals(r)
                        ? "⚡ Ada flash sale di halaman ini" : "Buka produk flash sale"); });
            }
            handler.postDelayed(this, 1000);
        }
    };

    @Override
    protected void onCreate(Bundle b) {
        super.onCreate(b);
        getWindow().addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);
        int gelap = Color.rgb(20, 33, 61), oranye = Color.rgb(238, 77, 45);
        int pad = (int) (12 * getResources().getDisplayMetrics().density);

        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setFitsSystemWindows(true);
        root.setBackgroundColor(gelap);
        info = new TextView(this);
        info.setTextColor(Color.WHITE);
        info.setTextSize(16);
        info.setPadding(pad, pad, pad, pad);
        root.addView(info);
        web = new WebView(this);
        root.addView(web, new LinearLayout.LayoutParams(-1, 0, 1));
        kunci = new Button(this);
        kunci.setText("Kunci target");
        kunci.setTextColor(Color.WHITE);
        kunci.setBackgroundColor(oranye);
        root.addView(kunci);
        setContentView(root);

        try (InputStream in = getAssets().open("bot.js")) {
            script = new Scanner(in, "UTF-8").useDelimiter("\\A").next();
        } catch (Exception e) { toast("bot.js gagal dibaca"); }

        web.getSettings().setJavaScriptEnabled(true);
        web.getSettings().setDomStorageEnabled(true);
        web.setWebChromeClient(new WebChromeClient());
        web.setWebViewClient(new WebViewClient() {
            @Override
            public boolean shouldOverrideUrlLoading(WebView v, WebResourceRequest r) {
                return !r.getUrl().toString().startsWith("http");
            }
            @Override
            public void onPageFinished(WebView v, String url) {
                if (target > 0 && "shopee.co.id".equals(Uri.parse(url).getHost()))
                    v.evaluateJavascript("(" + script + ")(" + target + "," + varian + ","
                            + JSONObject.quote(path) + "," + maks + ")", null);
            }
        });
        web.loadUrl("https://shopee.co.id/flash_sale");

        kunci.setOnClickListener(x -> {
            if (target > 0) {
                target = 0;
                kunci.setText("Kunci target");
                web.reload();
                return;
            }
            Uri u = Uri.parse(String.valueOf(web.getUrl()));
            String p = String.valueOf(u.getEncodedPath());
            if (!"shopee.co.id".equals(u.getHost()) || !(p.contains("-i.") || p.startsWith("/product/"))) {
                toast("Buka halaman produknya dulu");
                return;
            }
            EditText var = new EditText(this);
            var.setHint("Hitam, XL (boleh kosong)");
            EditText batas = new EditText(this);
            batas.setHint("Batas total Rp (kosong = pesan manual)");
            batas.setInputType(android.text.InputType.TYPE_CLASS_NUMBER);
            LinearLayout isi = new LinearLayout(this);
            isi.setOrientation(LinearLayout.VERTICAL);
            isi.addView(var);
            isi.addView(batas);
            new AlertDialog.Builder(this).setTitle("Atur target").setView(isi)
                .setNegativeButton("Batal", null)
                .setPositiveButton("Pilih jam", (d, w) -> {
                    String n = batas.getText().toString();
                    maks = n.isEmpty() || n.length() > 12 ? 0 : Long.parseLong(n);
                    pilihJam(p, var.getText().toString());
                })
                .show();
        });
        handler.post(cek);
    }

    private void pilihJam(String p, String teks) {
        Calendar now = Calendar.getInstance();
        new TimePickerDialog(this, (view, h, m) -> {
            Calendar c = Calendar.getInstance();
            c.set(Calendar.HOUR_OF_DAY, h);
            c.set(Calendar.MINUTE, m);
            c.set(Calendar.SECOND, 0);
            c.set(Calendar.MILLISECOND, 0);
            if (c.getTimeInMillis() <= System.currentTimeMillis()) {
                toast("Jam itu sudah lewat");
                return;
            }
            JSONArray a = new JSONArray();
            for (String s : teks.split(","))
                if (!s.trim().isEmpty()) a.put(s.trim());
            varian = a.toString();
            path = p;
            target = c.getTimeInMillis();
            kunci.setText("Batalkan target");
            web.reload();
        }, now.get(Calendar.HOUR_OF_DAY), now.get(Calendar.MINUTE), true).show();
    }

    private void toast(String s) { Toast.makeText(this, s, Toast.LENGTH_LONG).show(); }

    @Override
    protected void onDestroy() {
        handler.removeCallbacks(cek);
        super.onDestroy();
    }

    @Override
    public void onBackPressed() {
        if (web.canGoBack()) web.goBack(); else super.onBackPressed();
    }
}
