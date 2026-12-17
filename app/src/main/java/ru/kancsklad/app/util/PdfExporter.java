package ru.kancsklad.app.util;

import android.content.ContentResolver;
import android.content.ContentValues;
import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Typeface;
import android.graphics.pdf.PdfDocument;
import android.net.Uri;
import android.os.Build;
import android.os.Environment;
import android.provider.MediaStore;

import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.OutputStream;
import java.util.List;

/**
 * Выгрузка отчёта в PDF средствами Android (PdfDocument), без сторонних библиотек.
 * Android 10 и новее – файл сохраняется в «Загрузки», на старых версиях – в папку приложения.
 */
public final class PdfExporter {

    private static final int PAGE_W = 595;   // A4, точки (1/72 дюйма)
    private static final int PAGE_H = 842;
    private static final int MARGIN = 40;

    private PdfExporter() {
    }

    /** Возвращает Uri (Android 10+) или путь к файлу в виде строки. */
    public static String export(Context context, String fileName, String title, String subtitle, List<Row> rows)
            throws IOException {
        PdfDocument doc = new PdfDocument();
        Paint titlePaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        titlePaint.setTextSize(16);
        titlePaint.setTypeface(Typeface.DEFAULT_BOLD);
        Paint textPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        textPaint.setTextSize(10);
        Paint grayPaint = new Paint(textPaint);
        grayPaint.setColor(0xFF6B7785);
        Paint linePaint = new Paint();
        linePaint.setColor(0xFFDCE3EA);

        int pageNo = 1;
        PdfDocument.Page page = doc.startPage(new PdfDocument.PageInfo.Builder(PAGE_W, PAGE_H, pageNo).create());
        Canvas canvas = page.getCanvas();
        float y = MARGIN + 16;
        canvas.drawText(title, MARGIN, y, titlePaint);
        y += 18;
        if (subtitle != null && !subtitle.isEmpty()) {
            canvas.drawText(subtitle, MARGIN, y, grayPaint);
            y += 20;
        }

        for (Row row : rows) {
            if (y > PAGE_H - MARGIN - 30) {
                doc.finishPage(page);
                page = doc.startPage(new PdfDocument.PageInfo.Builder(PAGE_W, PAGE_H, ++pageNo).create());
                canvas = page.getCanvas();
                y = MARGIN;
            }
            y += 14;
            String left = row.badge != null ? row.title + "  [" + row.badge + "]" : row.title;
            canvas.drawText(left, MARGIN, y, textPaint);
            if (row.value != null) {
                canvas.drawText(row.value, PAGE_W - MARGIN - textPaint.measureText(row.value), y, textPaint);
            }
            if (row.subtitle != null && !row.subtitle.isEmpty()) {
                y += 13;
                canvas.drawText(row.subtitle, MARGIN, y, grayPaint);
            }
            y += 6;
            canvas.drawLine(MARGIN, y, PAGE_W - MARGIN, y, linePaint);
        }
        doc.finishPage(page);

        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                ContentResolver resolver = context.getContentResolver();
                ContentValues values = new ContentValues();
                values.put(MediaStore.Downloads.DISPLAY_NAME, fileName);
                values.put(MediaStore.Downloads.MIME_TYPE, "application/pdf");
                Uri uri = resolver.insert(MediaStore.Downloads.EXTERNAL_CONTENT_URI, values);
                if (uri == null) {
                    throw new IOException("Не удалось создать файл в папке «Загрузки»");
                }
                try (OutputStream out = resolver.openOutputStream(uri)) {
                    doc.writeTo(out);
                }
                return uri.toString();
            } else {
                File dir = context.getExternalFilesDir(Environment.DIRECTORY_DOCUMENTS);
                File file = new File(dir, fileName);
                try (OutputStream out = new FileOutputStream(file)) {
                    doc.writeTo(out);
                }
                return file.getAbsolutePath();
            }
        } finally {
            doc.close();
        }
    }
}
