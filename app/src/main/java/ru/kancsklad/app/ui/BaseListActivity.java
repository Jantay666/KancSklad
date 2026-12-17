package ru.kancsklad.app.ui;

import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.View;
import android.widget.EditText;
import android.widget.ListView;
import android.widget.TextView;

import org.json.JSONObject;

import java.util.ArrayList;
import java.util.List;

import ru.kancsklad.app.R;
import ru.kancsklad.app.util.ChipGroup;
import ru.kancsklad.app.util.Json;
import ru.kancsklad.app.util.Row;
import ru.kancsklad.app.util.RowAdapter;

/**
 * Общий родитель экранов-списков (товары, поставки, продажи, сотрудники, поставщики, отчёты).
 * Наследник задаёт адрес запроса path() и преобразование записи JSON в карточку toRow().
 * Поиск и фильтры передаются серверу параметрами запроса.
 */
public abstract class BaseListActivity extends BaseActivity {

    protected final RowAdapter adapter = new RowAdapter();
    protected ListView list;
    protected EditText search;
    protected ChipGroup chips;

    private final Handler handler = new Handler(Looper.getMainLooper());
    private final Runnable delayedReload = this::reload;
    private int requestNo;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_list);
        list = findViewById(R.id.list);
        list.setAdapter(adapter);
        list.setOnItemClickListener((parent, view, position, id) -> onRowClick(adapter.getItem(position)));
    }

    @Override
    protected void onResume() {
        super.onResume();
        reload();
    }

    /** Поле поиска: запрос к серверу отправляется через 0,4 с после окончания ввода. */
    protected void enableSearch(String hint) {
        search = findViewById(R.id.search);
        search.setVisibility(View.VISIBLE);
        search.setHint(hint);
        search.addTextChangedListener(new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int start, int count, int after) {
            }

            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) {
            }

            @Override
            public void afterTextChanged(Editable s) {
                handler.removeCallbacks(delayedReload);
                handler.postDelayed(delayedReload, 400);
            }
        });
    }

    protected ChipGroup enableChips() {
        findViewById(R.id.chips_scroll).setVisibility(View.VISIBLE);
        chips = new ChipGroup(findViewById(R.id.chips));
        chips.setListener((index, value) -> reload());
        return chips;
    }

    protected String query() {
        return search == null ? "" : search.getText().toString().trim();
    }

    /** Адрес запроса с параметрами, например /api/products?search=… */
    protected abstract String path();

    protected abstract Row toRow(JSONObject item);

    protected void onRowClick(Row row) {
    }

    /** Вызывается после загрузки: например, для итоговой карточки отчёта. */
    protected void onLoaded(List<JSONObject> items) {
    }

    protected void reload() {
        if (!requireLogin()) {
            return;
        }
        int my = ++requestNo;
        api.getArray(path(), cb(array -> {
            if (my != requestNo) {
                return; // пришёл ответ на устаревший запрос (пользователь продолжил ввод)
            }
            List<JSONObject> items = Json.list(array);
            List<Row> rows = new ArrayList<>();
            for (JSONObject o : items) {
                rows.add(toRow(o).data(o));
            }
            adapter.setRows(rows);
            TextView empty = findViewById(R.id.empty);
            empty.setVisibility(rows.isEmpty() ? View.VISIBLE : View.GONE);
            onLoaded(items);
        }));
    }
}
