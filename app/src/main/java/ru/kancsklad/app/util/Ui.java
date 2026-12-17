package ru.kancsklad.app.util;

import android.content.Context;
import android.graphics.Color;
import android.graphics.drawable.GradientDrawable;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.TextView;

import ru.kancsklad.app.R;

/** Построение типовых элементов дизайн-системы из кода: карточки, строки «подпись – значение», бейджи, кнопки. */
public final class Ui {

    /** Вид бейджа: зелёный – успех, оранжевый – предупреждение, красный – ошибка, синий – информация. */
    public enum Kind { OK, WARN, ERR, INFO }

    private Ui() {
    }

    public static int dp(Context c, float value) {
        return Math.round(TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_DIP, value, c.getResources().getDisplayMetrics()));
    }

    public static int color(Context c, Kind kind) {
        switch (kind) {
            case OK:
                return c.getColor(R.color.green);
            case WARN:
                return c.getColor(R.color.orange);
            case ERR:
                return c.getColor(R.color.red);
            default:
                return c.getColor(R.color.blue);
        }
    }

    /** Бейдж статуса: текст цвета состояния на фоне того же цвета с прозрачностью 12 %. */
    public static void badge(TextView view, String text, Kind kind) {
        int color = color(view.getContext(), kind);
        GradientDrawable bg = new GradientDrawable();
        bg.setColor(Color.argb(31, Color.red(color), Color.green(color), Color.blue(color)));
        bg.setCornerRadius(dp(view.getContext(), 10));
        view.setBackground(bg);
        view.setTextColor(color);
        view.setText(text);
        view.setVisibility(View.VISIBLE);
    }

    public static TextView badge(Context c, String text, Kind kind) {
        TextView view = new TextView(c);
        view.setTextSize(TypedValue.COMPLEX_UNIT_SP, 12);
        view.setPadding(dp(c, 10), dp(c, 3), dp(c, 10), dp(c, 3));
        badge(view, text, kind);
        return view;
    }

    public static Kind checkStatus(String status) {
        switch (status) {
            case "Закрыт":
                return Kind.OK;
            case "Открыт":
                return Kind.WARN;
            case "Аннулирован":
                return Kind.ERR;
            default:
                return Kind.INFO;
        }
    }

    public static Kind supplyStatus(String status) {
        switch (status) {
            case "Принята":
                return Kind.OK;
            case "Частично принята":
                return Kind.WARN;
            case "Отменена":
                return Kind.ERR;
            default:
                return Kind.INFO;
        }
    }

    /** Белая карточка со скруглёнными углами. */
    public static LinearLayout card(Context c) {
        LinearLayout card = new LinearLayout(c);
        card.setOrientation(LinearLayout.VERTICAL);
        card.setBackgroundResource(R.drawable.bg_card);
        card.setElevation(dp(c, 1));
        int p = dp(c, 16);
        card.setPadding(p, dp(c, 8), p, dp(c, 8));
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT);
        lp.bottomMargin = dp(c, 12);
        card.setLayoutParams(lp);
        return card;
    }

    /** Строка карточки: подпись слева, значение справа. Возвращает TextView значения. */
    public static TextView keyValue(LinearLayout parent, String label, CharSequence value) {
        Context c = parent.getContext();
        LinearLayout row = new LinearLayout(c);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setGravity(Gravity.CENTER_VERTICAL);
        row.setPadding(0, dp(c, 8), 0, dp(c, 8));

        TextView l = new TextView(c);
        l.setText(label);
        l.setTextColor(c.getColor(R.color.text_secondary));
        l.setTextSize(TypedValue.COMPLEX_UNIT_SP, 14);
        row.addView(l, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1));

        TextView v = new TextView(c);
        v.setText(value);
        v.setTextColor(c.getColor(R.color.text));
        v.setTextSize(TypedValue.COMPLEX_UNIT_SP, 14);
        v.setGravity(Gravity.END);
        row.addView(v, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1.4f));

        parent.addView(row);
        return v;
    }

    /** Строка карточки с бейджем вместо значения. */
    public static void keyBadge(LinearLayout parent, String label, String value, Kind kind) {
        TextView v = keyValue(parent, label, "");
        LinearLayout row = (LinearLayout) v.getParent();
        row.removeView(v);
        LinearLayout box = new LinearLayout(parent.getContext());
        box.setGravity(Gravity.END);
        box.addView(badge(parent.getContext(), value, kind));
        row.addView(box, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1.4f));
    }

    public static TextView section(Context c, String text) {
        TextView t = new TextView(c, null, 0, R.style.SectionTitle);
        t.setText(text);
        t.setLayoutParams(new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT));
        LinearLayout.LayoutParams lp = (LinearLayout.LayoutParams) t.getLayoutParams();
        lp.topMargin = dp(c, 8);
        lp.bottomMargin = dp(c, 8);
        return t;
    }

    public static TextView note(Context c, String text, boolean warning) {
        TextView t = new TextView(c, null, 0, warning ? R.style.Warning : R.style.Info);
        t.setText(text);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT);
        lp.bottomMargin = dp(c, 12);
        t.setLayoutParams(lp);
        return t;
    }

    public static Button button(Context c, String text, boolean primary) {
        Button b = new Button(c, null, 0, primary ? R.style.ButtonPrimary : R.style.ButtonSecondary);
        b.setText(text);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, dp(c, 48));
        lp.bottomMargin = dp(c, 8);
        b.setLayoutParams(lp);
        return b;
    }

    /** Поле ввода в стиле макета (белое, рамка #DCE3EA, при фокусе – синяя). */
    public static android.widget.EditText field(Context c, int inputType) {
        android.widget.EditText e = new android.widget.EditText(c);
        e.setBackgroundResource(R.drawable.bg_field);
        e.setPadding(dp(c, 12), 0, dp(c, 12), 0);
        e.setTextSize(TypedValue.COMPLEX_UNIT_SP, 15);
        e.setTextColor(c.getColor(R.color.text));
        e.setSingleLine(true);
        e.setInputType(inputType);
        e.setLayoutParams(new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, dp(c, 48)));
        return e;
    }

    /** Карточка списка (item_row.xml), добавленная в контейнер без ListView – для коротких списков внутри прокрутки. */
    public static View addRow(ViewGroup parent, Row row, View.OnClickListener click) {
        View v = LayoutInflater.from(parent.getContext()).inflate(R.layout.item_row, parent, false);
        RowAdapter.bind(v, row);
        if (click != null) {
            v.setOnClickListener(click);
            v.setForeground(parent.getContext().getDrawable(android.R.drawable.list_selector_background));
        }
        parent.addView(v);
        return v;
    }
}
