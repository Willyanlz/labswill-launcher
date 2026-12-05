package com.gathin.tvhome;

import android.app.Activity;
import android.app.DownloadManager;
import android.app.PendingIntent;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.content.pm.PackageInfo;
import android.content.pm.PackageInstaller;
import android.database.Cursor;
import android.graphics.Color;
import android.graphics.drawable.GradientDrawable;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.os.Environment;
import android.os.Handler;
import android.os.Looper;
import android.provider.Settings;
import android.view.Gravity;
import android.view.View;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.ProgressBar;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;
import java.io.File;
import java.io.FileInputStream;
import java.io.OutputStream;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/** TV app catalog and downloads. Android confirms each installation. */
public class AppDownloadActivity extends Activity {
    private static final long MAX_APK = 160L * 1024 * 1024;
    private static final String EXTRA_APP_KEY = "download_key";
    private static final String USER_AGENT = "Mozilla/5.0 (Linux; Android 11) AppleWebKit/537.36 Chrome/131.0.0.0 Safari/537.36";
    private static final ExecutorService IO = Executors.newSingleThreadExecutor();
    private final Handler main = new Handler(Looper.getMainLooper());
    private DownloadManager downloads;
    private TextView status;
    private ProgressBar progress;
    private Button action;
    private boolean visible, checking, installerOpened;
    private long downloadId;
    private File apk;
    private String key, name;
    private final Runnable poll = this::refresh;

    private enum StoreApp {
        UNITV("unitv", "UniTV", "https://abreai.me/unitvfire", "com.global.unitviptv"),
        WILLFLIX("willflix", "Willflix TV", "https://willflix.labswill.com/apptv", "com.willyanlz.willflixtv"),
        EVERYCINE("everycine", "Everycine",
                "https://ota.fsdffv.com/channel-packages/app-9/ec-ows/EC_TV_ec-ows.apk", "com.android.everycine.tv"),
        VELOPLAY("veloplay", "VeloPlay", "https://abre.bio/TYVBL", "com.global.veloplaytv");

        final String key;
        final String name;
        final String url;
        final String packageName;

        StoreApp(String key, String name, String url, String packageName) {
            this.key = key;
            this.name = name;
            this.url = url;
            this.packageName = packageName;
        }

        static StoreApp forKey(String key) {
            for (StoreApp app : values()) {
                if (app.key.equals(key)) return app;
            }
            return null;
        }
    }

    private StoreApp selectedApp;

    private int dp(int value) { return Math.round(value * getResources().getDisplayMetrics().density); }
    @Override public void onCreate(Bundle saved) {
        super.onCreate(saved);
        selectedApp = StoreApp.forKey(getIntent().getStringExtra(EXTRA_APP_KEY));
        if (selectedApp == null) {
            showCatalog();
            return;
        }
        key = selectedApp.key;
        name = selectedApp.name;
        downloads = (DownloadManager) getSystemService(DOWNLOAD_SERVICE);
        File directory = getExternalFilesDir(Environment.DIRECTORY_DOWNLOADS);
        if (directory == null) { Toast.makeText(this, R.string.updater_failed, Toast.LENGTH_LONG).show(); finish(); return; }
        apk = new File(directory, key + ".apk");
        downloadId = getSharedPreferences("app_downloads", MODE_PRIVATE).getLong(key, -1);

        LinearLayout page = new LinearLayout(this);
        page.setOrientation(LinearLayout.VERTICAL); page.setGravity(Gravity.CENTER_VERTICAL);
        page.setPadding(dp(64), dp(24), dp(64), dp(24)); page.setBackgroundColor(0xff090b11);
        TextView title = text(name, 32); page.addView(title);
        TextView explanation = text(getString(R.string.fs_app_download_help), 17);
        LinearLayout.LayoutParams copy = new LinearLayout.LayoutParams(-1, -2); copy.topMargin = dp(16); page.addView(explanation, copy);
        status = text("", 16); LinearLayout.LayoutParams state = new LinearLayout.LayoutParams(-1, -2); state.topMargin = dp(24); page.addView(status, state);
        progress = new ProgressBar(this, null, android.R.attr.progressBarStyleHorizontal); progress.setMax(100);
        LinearLayout.LayoutParams bar = new LinearLayout.LayoutParams(-1, dp(8)); bar.topMargin = dp(16); page.addView(progress, bar);
        action = button(getString(R.string.fs_app_download_retry), v -> begin()); page.addView(action, buttonParams());
        Button back = button(getString(android.R.string.cancel), v -> finish()); page.addView(back, buttonParams());
        setContentView(page); PointerSupport.install(page); UiClickSound.attachFocusSound(page); back.requestFocus();
        if (downloadId < 0) begin();
    }

    private void showCatalog() {
        LinearLayout page = new LinearLayout(this);
        page.setOrientation(LinearLayout.VERTICAL);
        page.setGravity(Gravity.CENTER_VERTICAL);
        page.setPadding(dp(64), dp(24), dp(64), dp(24));
        page.setBackgroundColor(0xff090b11);
        page.addView(text(getString(R.string.fs_labswill_store), 32));

        Button first = null;
        for (StoreApp app : StoreApp.values()) {
            Button entry = button(app.name, v -> startActivity(new Intent(this, AppDownloadActivity.class)
                    .putExtra(EXTRA_APP_KEY, app.key)));
            page.addView(entry, buttonParams());
            if (first == null) first = entry;
        }
        ScrollView scroll = new ScrollView(this);
        scroll.setFillViewport(true);
        scroll.setBackgroundColor(0xff090b11);
        scroll.addView(page);
        setContentView(scroll);
        PointerSupport.install(page);
        UiClickSound.attachFocusSound(page);
        if (first != null) first.requestFocus();
    }
    private TextView text(String value, int size) {
        TextView view = new TextView(this); view.setText(value); view.setTextColor(Color.WHITE); view.setTextSize(size);
        view.setTypeface(UiFont.family(this, "sans-serif-medium", R.string.font_medium)); return view;
    }
    private LinearLayout.LayoutParams buttonParams() {
        LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(dp(320), dp(52)); params.topMargin = dp(16); return params;
    }
    private Button button(String label, View.OnClickListener click) {
        Button button = new Button(this); button.setText(label); button.setAllCaps(false);
        button.setTypeface(UiFont.family(this, "sans-serif-medium", R.string.font_medium));
        button.setOnClickListener(click); button.setOnFocusChangeListener((v, focused) -> style(button, focused)); style(button, false); return button;
    }
    private void style(Button button, boolean focused) {
        GradientDrawable background = new GradientDrawable(); background.setColor(focused ? 0xfffafafa : 0xff242735);
        background.setCornerRadius(dp(12)); button.setBackground(background); button.setTextColor(focused ? Color.BLACK : Color.WHITE);
    }
    @Override public void onResume() { super.onResume(); visible = true; if (status != null) refresh(); }
    @Override public void onPause() { visible = false; main.removeCallbacks(poll); super.onPause(); }
    private void begin() {
        main.removeCallbacks(poll); installerOpened = false;
        if (checking || apk == null) return;
        try {
            getSharedPreferences("app_downloads", MODE_PRIVATE).edit().remove("result_" + key).apply();
            if (downloadId >= 0) downloads.remove(downloadId);
            if (apk.exists() && !apk.delete()) throw new java.io.IOException();
            DownloadManager.Request request = new DownloadManager.Request(Uri.parse(selectedApp.url));
            request.addRequestHeader("User-Agent", USER_AGENT); request.setTitle(name);
            request.setMimeType("application/vnd.android.package-archive");
            request.setNotificationVisibility(DownloadManager.Request.VISIBILITY_VISIBLE_NOTIFY_COMPLETED);
            request.setDestinationInExternalFilesDir(this, Environment.DIRECTORY_DOWNLOADS, key + ".apk");
            downloadId = downloads.enqueue(request);
            getSharedPreferences("app_downloads", MODE_PRIVATE).edit().putLong(key, downloadId).apply();
            action.setVisibility(View.GONE); progress.setVisibility(View.VISIBLE); progress.setIndeterminate(true);
            status.setText(R.string.fs_app_download_running); if (visible) main.post(poll);
        } catch (Exception failure) { fail(); }
    }
    private void refresh() {
        main.removeCallbacks(poll);
        if (!visible || checking) return;
        int result = getSharedPreferences("app_downloads", MODE_PRIVATE).getInt("result_" + key, -1);
        if (result >= 0) {
            progress.setVisibility(View.GONE); action.setVisibility(View.VISIBLE);
            status.setText(result == PackageInstaller.STATUS_SUCCESS ? R.string.fs_app_install_done
                    : result == PackageInstaller.STATUS_FAILURE_BLOCKED ? R.string.fs_app_install_blocked : R.string.fs_app_download_failed);
            action.setText(result == PackageInstaller.STATUS_SUCCESS ? android.R.string.ok : R.string.fs_app_download_retry);
            action.setOnClickListener(v -> { if (result == PackageInstaller.STATUS_SUCCESS) finish(); else begin(); });
            return;
        }
        if (downloadId < 0 || installerOpened) return;
        try (Cursor cursor = downloads.query(new DownloadManager.Query().setFilterById(downloadId))) {
            if (cursor == null || !cursor.moveToFirst()) { fail(); return; }
            long total = cursor.getLong(cursor.getColumnIndexOrThrow(DownloadManager.COLUMN_TOTAL_SIZE_BYTES));
            long bytes = cursor.getLong(cursor.getColumnIndexOrThrow(DownloadManager.COLUMN_BYTES_DOWNLOADED_SO_FAR));
            if (total > MAX_APK || bytes > MAX_APK) { downloads.remove(downloadId); fail(); return; }
            int state = cursor.getInt(cursor.getColumnIndexOrThrow(DownloadManager.COLUMN_STATUS));
            if (state == DownloadManager.STATUS_SUCCESSFUL) { ready(); return; }
            if (state == DownloadManager.STATUS_FAILED) { fail(); return; }
            progress.setIndeterminate(total <= 0); if (total > 0) progress.setProgress((int) (bytes * 100 / total));
            status.setText(total > 0 ? getString(R.string.fs_app_download_percent, (int) (bytes * 100 / total)) : getString(R.string.fs_app_download_running));
            action.setVisibility(View.GONE); main.postDelayed(poll, 1000);
        } catch (Exception failure) { fail(); }
    }
    private void fail() {
        status.setText(R.string.fs_app_download_failed); progress.setVisibility(View.GONE);
        action.setText(R.string.fs_app_download_retry); action.setOnClickListener(v -> begin()); action.setVisibility(View.VISIBLE); action.requestFocus();
    }
    private void ready() {
        progress.setIndeterminate(false); progress.setProgress(100);
        if (Build.VERSION.SDK_INT >= 26 && !getPackageManager().canRequestPackageInstalls()) {
            status.setText(R.string.fs_app_download_permission); action.setText(R.string.fs_app_download_allow);
            action.setOnClickListener(v -> { try { startActivity(new Intent(Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES, Uri.parse("package:" + getPackageName()))); } catch (RuntimeException unavailable) { fail(); } });
            action.setVisibility(View.VISIBLE); action.requestFocus(); return;
        }
        checking = true; status.setText(R.string.fs_app_download_checking);
        IO.execute(() -> {
            try {
                PackageInfo info = getPackageManager().getPackageArchiveInfo(apk.getAbsolutePath(), 0);
                if (info == null || apk.length() < 1024 || apk.length() > MAX_APK
                        || !selectedApp.packageName.equals(info.packageName)) throw new java.io.IOException();
                // Returning to this screen resumes the OS-managed download; no background installer launch.
                main.post(() -> { checking = false; if (!visible || isFinishing()) return; install(info.packageName); });
            } catch (Exception invalid) { main.post(() -> { checking = false; if (visible) fail(); }); }
        });
    }
    private void install(String target) {
        installerOpened = true; action.setText(R.string.fs_app_download_install); action.setVisibility(View.VISIBLE);
        action.setOnClickListener(v -> { installerOpened = false; refresh(); });
        status.setText(R.string.fs_app_download_confirm);
        IO.execute(() -> {
            PackageInstaller installer = getPackageManager().getPackageInstaller(); int id = -1;
            try {
                PackageInstaller.SessionParams params = new PackageInstaller.SessionParams(PackageInstaller.SessionParams.MODE_FULL_INSTALL);
                params.setAppPackageName(target); id = installer.createSession(params);
                try (PackageInstaller.Session session = installer.openSession(id)) {
                    try (FileInputStream input = new FileInputStream(apk);
                         OutputStream output = session.openWrite("download.apk", 0, apk.length())) {
                        byte[] buffer = new byte[32768]; int count; while ((count = input.read(buffer)) != -1) output.write(buffer, 0, count); session.fsync(output);
                    }
                    Intent callback = new Intent(this, InstallResult.class).putExtra(EXTRA_APP_KEY, key);
                    int flags = PendingIntent.FLAG_UPDATE_CURRENT | (Build.VERSION.SDK_INT >= 31 ? PendingIntent.FLAG_MUTABLE : 0);
                    session.commit(PendingIntent.getBroadcast(this, id, callback, flags).getIntentSender());
                }
            } catch (Exception failure) {
                if (id >= 0) try { installer.abandonSession(id); } catch (RuntimeException ignored) { }
                main.post(() -> { installerOpened = false; if (visible) fail(); });
            }
        });
    }
    public static final class InstallResult extends BroadcastReceiver {
        @Override public void onReceive(Context context, Intent intent) {
            int status = intent.getIntExtra(PackageInstaller.EXTRA_STATUS, PackageInstaller.STATUS_FAILURE);
            if (status == PackageInstaller.STATUS_PENDING_USER_ACTION) {
                Intent confirm = intent.getParcelableExtra(Intent.EXTRA_INTENT);
                if (confirm != null) try { context.startActivity(confirm.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)); } catch (RuntimeException ignored) { }
            } else {
                String key = intent.getStringExtra(EXTRA_APP_KEY);
                if (StoreApp.forKey(key) == null) return;
                if (status == PackageInstaller.STATUS_FAILURE_ABORTED) return;
                android.content.SharedPreferences prefs = context.getSharedPreferences("app_downloads", Context.MODE_PRIVATE);
                prefs.edit().putInt("result_" + key, status).apply();
                if (status == PackageInstaller.STATUS_SUCCESS) {
                    long downloadId = prefs.getLong(key, -1);
                    if (downloadId >= 0) try { ((DownloadManager) context.getSystemService(Context.DOWNLOAD_SERVICE)).remove(downloadId); } catch (RuntimeException ignored) { }
                    prefs.edit().remove(key).apply();
                } else Toast.makeText(context, status == PackageInstaller.STATUS_FAILURE_BLOCKED
                        ? R.string.fs_app_install_blocked : R.string.fs_app_download_failed, Toast.LENGTH_LONG).show();
            }
        }
    }
}
