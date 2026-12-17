package ru.kancsklad.app.util;

import android.content.Context;
import android.graphics.drawable.GradientDrawable;
import android.widget.LinearLayout;
import android.widget.TextView;

import java.util.ArrayList;
import java.util.List;

import ru.kancsklad.app.R;

/** Фильтры-«чипы» с выбором одного значения (статус, категория, способ оплаты). */
public class ChipGroup {

    public interface Listener {
        void onSelected(int index, String value);
    }

    private final LinearLayout container;
    private final List<TextView> chips = new ArrayList<>();
    private final List<String> values = new ArrayList<>();
    private int selected = -1;
    private Listener listener;

    public ChipGroup(LinearLayout container) {
        this.container = container;
    }

    public void setListener(Listener listener) {
        this.listener = listener;
    }

    /** label – текст на чипе, value – значение для запроса (null – «Все»). */
    public void add(String label, String value) {
        Context c = container.getContext();
        TextView chip = new TextView(c, null, 0, R.style.Chip);
        chip.setText(label);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(LinearLayout.LayoutParams.WRAP_CONTENT, Ui.dp(c, 36));
        lp.rightMargin = Ui.dp(c, 8);
        chip.setLayoutParams(lp);
        int index = chips.size();
        chip.setOnClickListener(v -> select(index, true));
        chips.add(chip);
        values.add(value);
        container.addView(chip);
        paint(chip, false);
    }

    public void clear() {
        container.removeAllViews();
        chips.clear();
        values.clear();
        selected = -1;
    }

    public void select(int index, boolean notify) {
        selected = index;
        for (int i = 0; i < chips.size(); i++) {
            paint(chips.get(i), i == index);
        }
        if (notify && listener != null) {
            listener.onSelected(index, values.get(index));
        }
    }

    public String selectedValue() {
        return selected < 0 ? null : values.get(selected);
    }

    private void paint(TextView chip, boolean active) {
        Context c = chip.getContext();
        GradientDrawable bg = new GradientDrawable();
        bg.setCornerRadius(Ui.dp(c, 18));
        bg.setColor(c.getColor(active ? R.color.blue : R.color.white));
        if (!active) {
            bg.setStroke(Ui.dp(c, 1), c.getColor(R.color.line));
        }
        chip.setBackground(bg);
        chip.setTextColor(c.getColor(active ? R.color.white : R.color.text));
    }
}
