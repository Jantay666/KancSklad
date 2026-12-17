package ru.kancsklad.app.ui;

import android.content.Intent;
import android.os.Bundle;
import android.widget.LinearLayout;
import android.widget.TextView;

import ru.kancsklad.app.R;
import ru.kancsklad.app.util.Row;
import ru.kancsklad.app.util.Ui;

/** Экран «Справочники» (администратор): переход к справочникам и учётным записям. */
public class DictionariesActivity extends BaseActivity {

    private static final String[][] ITEMS = {
            {"categories", "Категории товаров", "Группы товаров для фильтра в каталоге"},
            {"manufacturers", "Производители", "Название и страна производителя"},
            {"units", "Единицы измерения", "шт., упак., набор"},
            {"stores", "Магазины", "Адрес и часы работы"},
            {"positions", "Должности", "Должности сотрудников"},
            {"countries", "Страны", "Страны производителей"},
            {"streets", "Улицы", "Адреса магазинов"},
    };

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_scroll);
        setHeader("Справочники", true);
        if (!requireLogin()) {
            return;
        }
        LinearLayout content = content();
        for (String[] item : ITEMS) {
            Ui.addRow(content, new Row(item[1], item[2], "›"), v -> {
                Intent i = new Intent(this, SearchListActivity.class);
                i.putExtra(SearchListActivity.EXTRA_MODE, SearchListActivity.DICT_PREFIX + item[0]);
                i.putExtra(SearchListActivity.EXTRA_TITLE, item[1]);
                startActivity(i);
            });
        }
        Ui.addRow(content, new Row("Учётные записи", "Создание и блокировка учётных записей", "›"),
                v -> startActivity(new Intent(this, AccountsActivity.class)));
        TextView note = new TextView(this, null, 0, R.style.Label);
        note.setText(R.string.admin_only);
        content.addView(note);
    }
}
