package ru.kancsklad.app.ui;

import android.os.Bundle;

import org.json.JSONObject;

import ru.kancsklad.app.api.ApiClient;
import ru.kancsklad.app.util.Row;

/**
 * Простые списки только для чтения: "Список сотрудников" и "Список поставщиков" с поиском,
 * а также справочники (режим dict:&lt;имя&gt;) – категории, производители, единицы, магазины и т. д.
 */
public class SearchListActivity extends BaseListActivity {

    public static final String EXTRA_MODE = "mode";
    public static final String EXTRA_TITLE = "title";
    public static final String EMPLOYEES = "employees";
    public static final String SUPPLIERS = "suppliers";
    public static final String DICT_PREFIX = "dict:";

    private String mode;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        mode = getIntent().getStringExtra(EXTRA_MODE);
        if (mode == null) {
            mode = EMPLOYEES;
        }
        if (EMPLOYEES.equals(mode)) {
            setHeader("Сотрудники", true);
            enableSearch("Поиск по ФИО");
        } else if (SUPPLIERS.equals(mode)) {
            setHeader("Поставщики", true);
            enableSearch("Поиск по названию организации");
        } else {
            setHeader(getIntent().getStringExtra(EXTRA_TITLE), true);
        }
    }

    @Override
    protected String path() {
        String q = query().isEmpty() ? "" : "?search=" + ApiClient.encode(query());
        if (EMPLOYEES.equals(mode)) {
            return "/api/employees" + q;
        }
        if (SUPPLIERS.equals(mode)) {
            return "/api/suppliers" + q;
        }
        return "/api/dictionaries/" + mode.substring(DICT_PREFIX.length());
    }

    @Override
    protected Row toRow(JSONObject o) {
        if (EMPLOYEES.equals(mode)) {
            return new Row(o.optString("full_name"), o.optString("job_title") + " · " + o.optString("store"), null);
        }
        if (SUPPLIERS.equals(mode)) {
            return new Row(o.optString("name"),
                    "ОГРН " + opt(o, "ogrn") + "\n" + opt(o, "contact_person") + " · " + opt(o, "phone"), null);
        }
        return new Row(o.optString("name"), o.isNull("description") ? null : o.optString("description"), null);
    }

    private static String opt(JSONObject o, String key) {
        return o.isNull(key) ? "—" : o.optString(key);
    }
}
