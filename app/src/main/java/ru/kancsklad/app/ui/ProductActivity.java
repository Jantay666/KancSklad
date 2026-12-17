package ru.kancsklad.app.ui;

import android.content.Intent;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.net.Uri;
import android.os.Bundle;
import android.util.Base64;
import android.view.Gravity;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;

import org.json.JSONArray;
import org.json.JSONObject;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;

import ru.kancsklad.app.R;
import ru.kancsklad.app.util.Format;
import ru.kancsklad.app.util.Json;
import ru.kancsklad.app.util.Ui;

/**
 * Экран "Карточка товара": фото, реквизиты, цена, остаток; переход к истории цен и изменение цены.
 * Управляющий и администратор могут добавлять, удалять фото и выбирать главное.
 */
public class ProductActivity extends BaseActivity {

    public static final String EXTRA_ID = "id";
    public static final String EXTRA_NAME = "name";
    public static final String EXTRA_REST = "rest";

    private static final int PICK_PHOTO = 1;
    private static final int MAX_SIDE = 1280;

    private int productId;
    private JSONArray photos = new JSONArray();
    private int photoIndex;
    private ImageView photoView;
    private TextView photoInfo;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_scroll);
        productId = getIntent().getIntExtra(EXTRA_ID, 0);
        setHeader(getIntent().getStringExtra(EXTRA_NAME), true);
        load();
    }

    private void load() {
        if (!requireLogin()) {
            return;
        }
        api.getObject("/api/products/" + productId, cb(this::show));
    }

    private void show(JSONObject p) {
        LinearLayout content = content();
        content.removeAllViews();
        double rest = getIntent().getDoubleExtra(EXTRA_REST, 0);
        double min = p.optDouble("min_stock", 0);

        TextView title = Ui.section(this, p.optString("name"));
        title.setTextSize(20);
        content.addView(title);
        content.addView(photoCard());
        loadPhotos();

        LinearLayout card = Ui.card(this);
        Ui.keyValue(card, "Артикул", p.optString("sku"));
        Ui.keyValue(card, "Категория", p.optString("category"));
        Ui.keyValue(card, "Производитель", p.optString("manufacturer"));
        Ui.keyValue(card, "Единица измерения", p.optString("unit"));
        TextView price = Ui.keyValue(card, "Цена продажи", Format.money(p.optDouble("sale_price", 0)));
        price.setTextColor(getColor(R.color.blue));
        price.setTypeface(null, android.graphics.Typeface.BOLD);
        Ui.keyValue(card, "Остаток / мин. запас", Format.number(rest) + " / " + Format.number(min) + " " + p.optString("unit"));
        Ui.keyBadge(card, "Наличие", ProductsActivity.stockLabel(rest, min), ProductsActivity.stockKind(rest, min));
        content.addView(card);

        if (!p.isNull("description")) {
            content.addView(Ui.section(this, "Описание"));
            LinearLayout d = Ui.card(this);
            TextView text = new TextView(this);
            text.setText(p.optString("description"));
            text.setTextColor(getColor(R.color.text));
            text.setPadding(0, Ui.dp(this, 8), 0, Ui.dp(this, 8));
            d.addView(text);
            content.addView(d);
        }

        LinearLayout bar = bottomBar();
        bar.removeAllViews();
        Button history = Ui.button(this, getString(R.string.price_history), !session.canEditPrice());
        history.setOnClickListener(v -> {
            Intent i = new Intent(this, PriceHistoryActivity.class);
            i.putExtra(EXTRA_ID, productId);
            i.putExtra(EXTRA_NAME, p.optString("name"));
            startActivity(i);
        });
        if (session.canEditPrice()) {
            Button edit = Ui.button(this, getString(R.string.change_price), true);
            edit.setOnClickListener(v -> askPrice(p.optDouble("sale_price", 0)));
            bar.addView(edit);
        }
        bar.addView(history);
    }

    /** Новая цена сохраняется процедурой pr_change_price, изменение попадает в историю цен. */
    private void askPrice(double current) {
        askText("Новая цена, ₽", "Цена продажи", Format.plain(current), NUMBER,
                text -> {
                    Double price = parseNumber(text);
                    if (price == null || price < 0) {
                        toast("Введите цену числом");
                        return;
                    }
                    api.post("/api/products/" + productId + "/price", Json.of("price", price), cb(r -> {
                        toast("Цена изменена");
                        load();
                    }));
                });
    }

    // ----------------------------- Фото товара -----------------------------

    private LinearLayout photoCard() {
        LinearLayout card = Ui.card(this);
        photoView = new ImageView(this);
        photoView.setScaleType(ImageView.ScaleType.FIT_CENTER);
        photoView.setBackgroundColor(getColor(R.color.bg));
        photoView.setLayoutParams(new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, Ui.dp(this, 200)));
        photoView.setOnClickListener(v -> showPhoto(photoIndex + 1));
        card.addView(photoView);

        photoInfo = new TextView(this);
        photoInfo.setGravity(Gravity.CENTER);
        photoInfo.setTextColor(getColor(R.color.text_secondary));
        photoInfo.setPadding(0, Ui.dp(this, 8), 0, Ui.dp(this, 8));
        card.addView(photoInfo);

        if (session.canEditPrice()) {
            Button add = Ui.button(this, "Добавить фото", false);
            add.setOnClickListener(v -> pickPhoto());
            card.addView(add);
            Button main = Ui.button(this, "Сделать главным", false);
            main.setOnClickListener(v -> withCurrentPhoto(id ->
                    api.post("/api/photos/" + id + "/main", new JSONObject(), cb(r -> {
                        toast("Главное фото изменено");
                        loadPhotos();
                    }))));
            card.addView(main);
            Button delete = Ui.button(this, "Удалить фото", false);
            delete.setOnClickListener(v -> withCurrentPhoto(id ->
                    confirm("Удалить фото?", "Фото будет удалено из карточки товара", "Удалить",
                            () -> api.delete("/api/photos/" + id, cb(r -> {
                                toast("Фото удалено");
                                loadPhotos();
                            })))));
            card.addView(delete);
        }
        return card;
    }

    /** Список фото без изображений; главное фото приходит первым. */
    private void loadPhotos() {
        api.getArray("/api/products/" + productId + "/photos", cb(list -> {
            photos = list;
            showPhoto(0);
        }));
    }

    /** Показывает фото с номером index; нажатие на фото листает дальше по кругу. */
    private void showPhoto(int index) {
        if (photos.length() == 0) {
            photoView.setImageDrawable(null);
            photoInfo.setText("Фото нет");
            return;
        }
        photoIndex = index % photos.length();
        int id = photos.optJSONObject(photoIndex).optInt("photo_id");
        boolean main = photos.optJSONObject(photoIndex).optBoolean("is_main");
        photoInfo.setText("Фото " + (photoIndex + 1) + " из " + photos.length() + (main ? " (главное)" : ""));
        api.getObject("/api/photos/" + id, cb(p -> {
            byte[] bytes = Base64.decode(p.optString("data"), Base64.DEFAULT);
            photoView.setImageBitmap(BitmapFactory.decodeByteArray(bytes, 0, bytes.length));
        }));
    }

    private void withCurrentPhoto(java.util.function.IntConsumer action) {
        if (photos.length() == 0) {
            toast("У товара нет фото");
            return;
        }
        action.accept(photos.optJSONObject(photoIndex).optInt("photo_id"));
    }

    private void pickPhoto() {
        Intent i = new Intent(Intent.ACTION_GET_CONTENT);
        i.setType("image/*");
        startActivityForResult(Intent.createChooser(i, "Выберите фото"), PICK_PHOTO);
    }

    @Override
    protected void onActivityResult(int requestCode, int resultCode, Intent data) {
        super.onActivityResult(requestCode, resultCode, data);
        if (requestCode != PICK_PHOTO || resultCode != RESULT_OK || data == null || data.getData() == null) {
            return;
        }
        try {
            String base64 = Base64.encodeToString(readScaled(data.getData()), Base64.NO_WRAP);
            JSONObject body = Json.of("fileName", "photo_" + productId + ".jpg",
                    "mimeType", "image/jpeg", "data", base64);
            api.post("/api/products/" + productId + "/photos", body, cb(r -> {
                toast("Фото добавлено");
                loadPhotos();
            }));
        } catch (Exception e) {
            toast("Не удалось прочитать фото");
        }
    }

    /** Уменьшает фото до 1280 пикселей по большей стороне и сжимает в JPEG, чтобы уложиться в 2 МБ. */
    private byte[] readScaled(Uri uri) throws IOException {
        BitmapFactory.Options bounds = new BitmapFactory.Options();
        bounds.inJustDecodeBounds = true;
        try (InputStream in = getContentResolver().openInputStream(uri)) {
            BitmapFactory.decodeStream(in, null, bounds);
        }
        int sample = 1;
        while (Math.max(bounds.outWidth, bounds.outHeight) / (sample * 2) >= MAX_SIDE) {
            sample *= 2;
        }
        BitmapFactory.Options opts = new BitmapFactory.Options();
        opts.inSampleSize = sample;
        Bitmap bitmap;
        try (InputStream in = getContentResolver().openInputStream(uri)) {
            bitmap = BitmapFactory.decodeStream(in, null, opts);
        }
        if (bitmap == null) {
            throw new IOException("not an image");
        }
        float scale = Math.min(1f, (float) MAX_SIDE / Math.max(bitmap.getWidth(), bitmap.getHeight()));
        if (scale < 1f) {
            bitmap = Bitmap.createScaledBitmap(bitmap, Math.round(bitmap.getWidth() * scale),
                    Math.round(bitmap.getHeight() * scale), true);
        }
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        bitmap.compress(Bitmap.CompressFormat.JPEG, 85, out);
        return out.toByteArray();
    }
}
