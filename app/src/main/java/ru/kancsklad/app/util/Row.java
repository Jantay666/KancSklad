package ru.kancsklad.app.util;

import org.json.JSONObject;

/** Данные одной карточки списка. */
public class Row {

    public final String title;
    public final String subtitle;
    public final String value;
    public String badge;
    public Ui.Kind badgeKind = Ui.Kind.INFO;
    public int valueColor;
    /** Исходная запись JSON – передаётся в обработчик нажатия. */
    public JSONObject data;

    public Row(String title, String subtitle, String value) {
        this.title = title;
        this.subtitle = subtitle;
        this.value = value;
    }

    public Row badge(String text, Ui.Kind kind) {
        badge = text;
        badgeKind = kind;
        return this;
    }

    public Row data(JSONObject o) {
        data = o;
        return this;
    }

    public Row valueColor(int color) {
        valueColor = color;
        return this;
    }
}
