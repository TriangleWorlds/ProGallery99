package com.example.progallery;

import android.Manifest;
import android.content.Intent;
import android.content.SharedPreferences;
import android.content.pm.PackageManager;
import android.database.Cursor;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.provider.MediaStore;
import android.view.Gravity;
import android.view.View;
import android.view.animation.DecelerateInterpolator;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;
import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.ContextCompat;
import androidx.recyclerview.widget.GridLayoutManager;
import androidx.recyclerview.widget.RecyclerView;
import com.bumptech.glide.Glide;
import com.google.android.material.button.MaterialButton;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Locale;

public class MainActivity extends AppCompatActivity {
    private LinearLayout root, cards;
    private RecyclerView grid;
    private TextView title, subtitle, empty;
    private final List<MediaItem> media = new ArrayList<>();
    private ActivityResultLauncher<String[]> permissionLauncher;
    private ActivityResultLauncher<Intent> modelPicker;
    private String currentCategory = "home";
    private int accent = 0xFFBFC3CA;

    @Override protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        getWindow().setStatusBarColor(0xFF111316);
        getWindow().setNavigationBarColor(0xFF111316);
        permissionLauncher = registerForActivityResult(new ActivityResultContracts.RequestMultiplePermissions(), result -> loadMedia());
        modelPicker = registerForActivityResult(new ActivityResultContracts.StartActivityForResult(), result -> {
            if (result.getResultCode() == RESULT_OK && result.getData() != null && result.getData().getData() != null) {
                Uri uri = result.getData().getData();
                String name = queryName(uri).toLowerCase(Locale.ROOT);
                if (!(name.endsWith(".glb") || name.endsWith(".gltf") || name.endsWith(".obj"))) {
                    Toast.makeText(this, isEnglish() ? "Choose a .glb, .gltf or .obj file" : "Выберите файл .glb, .gltf или .obj", Toast.LENGTH_LONG).show();
                    return;
                }
                try { getContentResolver().takePersistableUriPermission(uri, Intent.FLAG_GRANT_READ_URI_PERMISSION); } catch (Exception ignored) {}
                Intent i = new Intent(this, ModelViewerActivity.class);
                i.setData(uri);
                i.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
                startActivity(i);
            }
        });
        showFirstLanguageIfNeeded();
        buildUi();
        requestMediaAccess();
    }

    private boolean isEnglish() { return "en".equals(getSharedPreferences("settings", MODE_PRIVATE).getString("language", "ru")); }
    private String tr(String ru, String en) { return isEnglish() ? en : ru; }

    private void showFirstLanguageIfNeeded() {
        SharedPreferences prefs = getSharedPreferences("settings", MODE_PRIVATE);
        if (!prefs.getBoolean("language_selected", false)) {
            String[] langs = {"Русский (Russian)", "English (Английский)"};
            new MaterialAlertDialogBuilder(this).setTitle("Выберите язык / Choose language")
                .setSingleChoiceItems(langs, 0, (dialog, which) -> {
                    prefs.edit().putString("language", which == 0 ? "ru" : "en").putBoolean("language_selected", true).apply();
                    dialog.dismiss(); buildUi();
                }).setCancelable(false).show();
        }
    }

    private void buildUi() {
        root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setPadding(dp(20), dp(14), dp(20), dp(10));
        root.setBackgroundColor(0xFF111316);
        setContentView(root);

        LinearLayout top = new LinearLayout(this);
        top.setGravity(Gravity.CENTER_VERTICAL);
        title = new TextView(this);
        title.setText(currentCategory.equals("home") ? "ProGallery" : categoryTitle(currentCategory));
        title.setTextColor(0xFFF3F4F6); title.setTextSize(27); title.setTypeface(null, android.graphics.Typeface.BOLD);
        top.addView(title, new LinearLayout.LayoutParams(0, -2, 1));
        MaterialButton settings = new MaterialButton(this, null, com.google.android.material.R.attr.materialButtonOutlinedStyle);
        settings.setText(tr("Настройки", "Settings")); settings.setOnClickListener(v -> showSettings());
        top.addView(settings);
        root.addView(top);

        subtitle = new TextView(this);
        subtitle.setText(currentCategory.equals("home") ? tr("Твоя медиатека — аккуратно и в одном месте", "Your media, neatly in one place") : tr("Последние добавленные файлы сверху", "Recently added items first"));
        subtitle.setTextColor(0xFF9299A3); subtitle.setTextSize(14);
        LinearLayout.LayoutParams subp = new LinearLayout.LayoutParams(-1, -2); subp.topMargin = dp(5); subp.bottomMargin = dp(18); root.addView(subtitle, subp);

        if (currentCategory.equals("home")) buildHome(); else buildCollection();
    }

    private void buildHome() {
        ScrollView scroll = new ScrollView(this); scroll.setFillViewport(true);
        cards = new LinearLayout(this); cards.setOrientation(LinearLayout.VERTICAL); cards.setClipChildren(false); cards.setClipToPadding(false);
        scroll.addView(cards); root.addView(scroll, new LinearLayout.LayoutParams(-1, 0, 1));

        addFolderCard("videos", tr("Видео", "Videos"), tr("Все видеозаписи", "Your video library"), 0xFF252A31);
        addFolderCard("photos", tr("Все фото", "All photos"), tr("Фотографии и изображения", "Photos and images"), 0xFF292D34);
        addFolderCard("screenshots", tr("Снимки экрана", "Screenshots"), tr("Скриншоты с устройства", "Captured screen images"), 0xFF242930);

        MaterialButton model = new MaterialButton(this);
        model.setText(tr("Открыть 3D-модель", "Open 3D model"));
        model.setIconResource(android.R.drawable.ic_menu_view);
        model.setOnClickListener(v -> openModelPicker());
        LinearLayout.LayoutParams mp = new LinearLayout.LayoutParams(-1, dp(52)); mp.topMargin = dp(10); cards.addView(model, mp);
    }

    private void addFolderCard(String category, String label, String hint, int color) {
        FrameLayout card = new FrameLayout(this);
        card.setBackground(new FolderShapeDrawable(color));
        card.setClipToOutline(true);
        LinearLayout.LayoutParams cp = new LinearLayout.LayoutParams(-1, dp(154)); cp.bottomMargin = dp(14);
        cards.addView(card, cp);

        LinearLayout textBox = new LinearLayout(this); textBox.setOrientation(LinearLayout.VERTICAL); textBox.setGravity(Gravity.BOTTOM);
        textBox.setPadding(dp(17), dp(12), dp(12), dp(16));
        FrameLayout.LayoutParams tp = new FrameLayout.LayoutParams(dp(190), -1, Gravity.LEFT | Gravity.BOTTOM);
        card.addView(textBox, tp);
        TextView name = new TextView(this); name.setText(label); name.setTextColor(0xFFF5F6F7); name.setTextSize(20); name.setTypeface(null, android.graphics.Typeface.BOLD);
        textBox.addView(name);
        TextView detail = new TextView(this); detail.setText(hint); detail.setTextColor(0xFFB5BBC4); detail.setTextSize(12);
        LinearLayout.LayoutParams detailParams = new LinearLayout.LayoutParams(-1, -2); detailParams.topMargin = dp(4); textBox.addView(detail, detailParams);

        ImageView preview = new ImageView(this); preview.setScaleType(ImageView.ScaleType.CENTER_CROP); preview.setBackgroundColor(0xFF3A4049); preview.setClipToOutline(true);
        FrameLayout.LayoutParams ip = new FrameLayout.LayoutParams(dp(128), dp(108), Gravity.RIGHT | Gravity.CENTER_VERTICAL); ip.rightMargin = dp(18);
        card.addView(preview, ip);
        MediaItem latest = latestFor(category);
        if (latest != null) Glide.with(this).load(latest.uri).centerCrop().into(preview);
        else {
            preview.setImageResource(category.equals("videos") ? android.R.drawable.ic_media_play : android.R.drawable.ic_menu_gallery);
            preview.setScaleType(ImageView.ScaleType.CENTER_INSIDE); preview.setPadding(dp(35), dp(30), dp(35), dp(30));
        }
        card.setOnClickListener(v -> { currentCategory = category; buildUi(); });
        card.setAlpha(0f); card.setTranslationY(dp(22)); card.setScaleX(.97f); card.setScaleY(.97f);
        card.post(() -> card.animate().alpha(1f).translationY(0).scaleX(1f).scaleY(1f).setDuration(430).setStartDelay(cards.indexOfChild(card) * 105L).setInterpolator(new DecelerateInterpolator()).start());
    }

    private MediaItem latestFor(String category) {
        for (MediaItem item : media) {
            if (category.equals("videos") && item.video) return item;
            if (category.equals("photos") && !item.video) return item;
            if (category.equals("screenshots") && item.screenshot) return item;
        }
        return null;
    }

    private void buildCollection() {
        MaterialButton back = new MaterialButton(this, null, com.google.android.material.R.attr.materialButtonOutlinedStyle);
        back.setText(tr("← Все коллекции", "← Collections")); back.setOnClickListener(v -> { currentCategory = "home"; buildUi(); });
        LinearLayout.LayoutParams bp = new LinearLayout.LayoutParams(-2, dp(44)); bp.bottomMargin = dp(8); root.addView(back, bp);
        empty = new TextView(this); empty.setTextColor(0xFFB5BBC4); empty.setTextSize(14); empty.setGravity(Gravity.CENTER);
        grid = new RecyclerView(this); grid.setLayoutManager(new GridLayoutManager(this, 3)); grid.setClipToPadding(false); grid.setPadding(0, dp(6), 0, dp(8));
        root.addView(grid, new LinearLayout.LayoutParams(-1, 0, 1)); root.addView(empty, new LinearLayout.LayoutParams(-1, dp(42)));
        grid.setAlpha(0f); grid.setTranslationY(dp(12));
        showCollectionItems();
        grid.post(() -> grid.animate().alpha(1f).translationY(0).setDuration(320).setInterpolator(new DecelerateInterpolator()).start());
    }

    private void showCollectionItems() {
        List<MediaItem> filtered = new ArrayList<>();
        for (MediaItem item : media) {
            if (currentCategory.equals("videos") && item.video) filtered.add(item);
            else if (currentCategory.equals("photos") && !item.video) filtered.add(item);
            else if (currentCategory.equals("screenshots") && item.screenshot) filtered.add(item);
        }
        grid.setAdapter(new MediaAdapter(this, filtered));
        empty.setText(filtered.isEmpty() ? tr("Здесь пока нет файлов", "No files in this collection yet") : "");
    }

    private String categoryTitle(String c) {
        if (c.equals("videos")) return tr("Видео", "Videos");
        if (c.equals("screenshots")) return tr("Снимки экрана", "Screenshots");
        return tr("Все фото", "All photos");
    }

    private void requestMediaAccess() {
        if (Build.VERSION.SDK_INT >= 33) {
            List<String> needed = new ArrayList<>();
            if (ContextCompat.checkSelfPermission(this, Manifest.permission.READ_MEDIA_IMAGES) != PackageManager.PERMISSION_GRANTED) needed.add(Manifest.permission.READ_MEDIA_IMAGES);
            if (ContextCompat.checkSelfPermission(this, Manifest.permission.READ_MEDIA_VIDEO) != PackageManager.PERMISSION_GRANTED) needed.add(Manifest.permission.READ_MEDIA_VIDEO);
            if (!needed.isEmpty()) permissionLauncher.launch(needed.toArray(new String[0])); else loadMedia();
        } else if (ContextCompat.checkSelfPermission(this, Manifest.permission.READ_EXTERNAL_STORAGE) != PackageManager.PERMISSION_GRANTED) permissionLauncher.launch(new String[]{Manifest.permission.READ_EXTERNAL_STORAGE});
        else loadMedia();
    }

    private void loadMedia() {
        media.clear();
        readCollection(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, false);
        readCollection(MediaStore.Video.Media.EXTERNAL_CONTENT_URI, true);
        Collections.sort(media, (a, b) -> Long.compare(b.dateAdded, a.dateAdded));
        if (currentCategory.equals("home")) buildUi(); else { buildUi(); }
    }


    private void readCollection(Uri collection, boolean video) {
        String[] projection;
        if (Build.VERSION.SDK_INT >= 29) projection = new String[]{MediaStore.MediaColumns._ID, MediaStore.MediaColumns.DISPLAY_NAME, MediaStore.MediaColumns.RELATIVE_PATH, MediaStore.MediaColumns.DATE_ADDED};
        else projection = new String[]{MediaStore.MediaColumns._ID, MediaStore.MediaColumns.DISPLAY_NAME, MediaStore.MediaColumns.DATE_ADDED};
        String order = MediaStore.MediaColumns.DATE_ADDED + " DESC";
        try (Cursor cursor = getContentResolver().query(collection, projection, null, null, order)) {
            if (cursor == null) return;
            int idCol = cursor.getColumnIndexOrThrow(MediaStore.MediaColumns._ID);
            int nameCol = cursor.getColumnIndexOrThrow(MediaStore.MediaColumns.DISPLAY_NAME);
            int pathCol = cursor.getColumnIndex(MediaStore.MediaColumns.RELATIVE_PATH);
            int dateCol = cursor.getColumnIndex(MediaStore.MediaColumns.DATE_ADDED);
            while (cursor.moveToNext()) {
                long id = cursor.getLong(idCol); String name = cursor.getString(nameCol);
                String path = pathCol >= 0 ? cursor.getString(pathCol) : "";
                boolean screenshot = !video && ((path != null && path.toLowerCase(Locale.ROOT).contains("screenshots")) || (name != null && (name.toLowerCase(Locale.ROOT).contains("screenshot") || name.toLowerCase(Locale.ROOT).contains("снимок экрана"))));
                Uri uri = Uri.withAppendedPath(collection, String.valueOf(id));
                long date = dateCol >= 0 ? cursor.getLong(dateCol) : 0L;
                media.add(new MediaItem(uri, name, video, screenshot, date));
            }
        } catch (Exception e) { Toast.makeText(this, tr("Не удалось прочитать медиатеку", "Could not read media library"), Toast.LENGTH_SHORT).show(); }
    }

    private void openModelPicker() {
        Intent intent = new Intent(Intent.ACTION_OPEN_DOCUMENT);
        intent.addCategory(Intent.CATEGORY_OPENABLE);
        // Do not constrain MIME types: Android providers often mislabel OBJ/GLTF files.
        intent.setType("*/*");
        intent.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION | Intent.FLAG_GRANT_PERSISTABLE_URI_PERMISSION);
        modelPicker.launch(intent);
    }

    private String queryName(Uri uri) {
        String name = uri.getLastPathSegment();
        try (Cursor c = getContentResolver().query(uri, null, null, null, null)) {
            if (c != null && c.moveToFirst()) { int i = c.getColumnIndex(android.provider.OpenableColumns.DISPLAY_NAME); if (i >= 0) name = c.getString(i); }
        } catch (Exception ignored) {}
        return name == null ? "" : name;
    }

    private void showSettings() {
        String[] choices = isEnglish() ? new String[]{"Language: Русский", "Language: English", "Accent: Graphite", "Accent: Silver", "Accent: Blue"} : new String[]{"Язык: Русский", "Язык: English", "Цвет: Графитовый", "Цвет: Серебристый", "Цвет: Синий"};
        new MaterialAlertDialogBuilder(this).setTitle(tr("Настройки", "Settings")).setItems(choices, (d, which) -> {
            SharedPreferences.Editor ed = getSharedPreferences("settings", MODE_PRIVATE).edit();
            if (which <= 1) { ed.putString("language", which == 0 ? "ru" : "en").putBoolean("language_selected", true).apply(); buildUi(); }
            else { int[] colors = {0xFF777D87, 0xFFBFC3CA, 0xFF8EA9D6}; accent = colors[which - 2]; Toast.makeText(this, tr("Цвет акцента выбран", "Accent selected"), Toast.LENGTH_SHORT).show(); }
        }).show();
    }

    private int dp(int value) { return (int)(value * getResources().getDisplayMetrics().density + 0.5f); }
}
