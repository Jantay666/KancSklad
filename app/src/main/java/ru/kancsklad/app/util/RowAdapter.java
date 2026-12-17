package ru.kancsklad.app.util;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.BaseAdapter;
import android.widget.TextView;

import java.util.ArrayList;
import java.util.List;

import ru.kancsklad.app.R;

/** Адаптер ListView: показывает список Row в карточках item_row.xml. Общий для всех списков приложения. */
public class RowAdapter extends BaseAdapter {

    private final List<Row> rows = new ArrayList<>();

    public void setRows(List<Row> data) {
        rows.clear();
        rows.addAll(data);
        notifyDataSetChanged();
    }

    public List<Row> getRows() {
        return rows;
    }

    @Override
    public int getCount() {
        return rows.size();
    }

    @Override
    public Row getItem(int position) {
        return rows.get(position);
    }

    @Override
    public long getItemId(int position) {
        return position;
    }

    @Override
    public View getView(int position, View convertView, ViewGroup parent) {
        View v = convertView != null ? convertView
                : LayoutInflater.from(parent.getContext()).inflate(R.layout.item_row, parent, false);
        bind(v, rows.get(position));
        return v;
    }

    public static void bind(View v, Row row) {
        TextView title = v.findViewById(R.id.row_title);
        TextView subtitle = v.findViewById(R.id.row_subtitle);
        TextView value = v.findViewById(R.id.row_value);
        TextView badge = v.findViewById(R.id.row_badge);

        title.setText(row.title);
        subtitle.setText(row.subtitle);
        subtitle.setVisibility(row.subtitle == null || row.subtitle.isEmpty() ? View.GONE : View.VISIBLE);
        value.setText(row.value);
        value.setVisibility(row.value == null || row.value.isEmpty() ? View.GONE : View.VISIBLE);
        value.setTextColor(row.valueColor != 0 ? row.valueColor : v.getContext().getColor(R.color.text));
        if (row.badge != null) {
            Ui.badge(badge, row.badge, row.badgeKind);
        } else {
            badge.setVisibility(View.GONE);
        }
    }
}
