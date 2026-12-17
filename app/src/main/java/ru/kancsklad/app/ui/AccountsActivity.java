package ru.kancsklad.app.ui;

import android.app.AlertDialog;
import android.os.Bundle;
import android.text.InputType;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.Spinner;
import android.widget.TextView;

import org.json.JSONObject;

import java.util.ArrayList;
import java.util.List;

import ru.kancsklad.app.R;
import ru.kancsklad.app.api.Session;
import ru.kancsklad.app.util.Json;
import ru.kancsklad.app.util.Row;
import ru.kancsklad.app.util.Ui;

/**
 * Учётные записи (администратор). Записи не удаляются: при увольнении учётная запись блокируется
 * после диалога подтверждения (pr_lock_account).
 */
public class AccountsActivity extends BaseListActivity {

    private static final String[] ROLES = {Session.SELLER, Session.STORE_MANAGER, Session.PURCHASER,
            Session.ACCOUNTANT, Session.ADMIN};

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setHeader("Учётные записи", true);
        Button add = Ui.button(this, "+ Новая учётная запись", true);
        add.setOnClickListener(v -> createDialog());
        bottomBar().addView(add);
    }

    @Override
    protected String path() {
        return "/api/accounts";
    }

    @Override
    protected Row toRow(JSONObject o) {
        boolean active = o.optBoolean("login_enabled", false);
        return new Row(o.optString("last_name") + " " + o.optString("first_name"),
                o.optString("login") + " · " + roleLabel(o.optString("role")), null)
                .badge(active ? "Активна" : "Заблокирована", active ? Ui.Kind.OK : Ui.Kind.ERR);
    }

    @Override
    protected void onRowClick(Row row) {
        String login = row.data.optString("login");
        if (!row.data.optBoolean("login_enabled", false)) {
            toast("Учётная запись уже заблокирована");
            return;
        }
        confirm("Заблокировать учётную запись?",
                "Сотрудник " + row.title + " (" + login + ") не сможет войти в систему. Открытые сеансы будут завершены.",
                "Заблокировать",
                () -> api.post("/api/accounts/" + login + "/block", null, cb(r -> {
                    toast("Учётная запись заблокирована");
                    reload();
                })));
    }

    /** Новая учётная запись: сотрудник, логин, пароль и роль (pr_create_account). */
    private void createDialog() {
        api.getArray("/api/employees", cb(array -> {
            List<JSONObject> employees = Json.list(array);
            List<String> names = new ArrayList<>();
            for (JSONObject e : employees) {
                names.add(e.optString("full_name") + " – " + e.optString("job_title"));
            }
            LinearLayout box = new LinearLayout(this);
            box.setOrientation(LinearLayout.VERTICAL);
            int p = Ui.dp(this, 20);
            box.setPadding(p, Ui.dp(this, 8), p, 0);

            Spinner employee = new Spinner(this);
            employee.setAdapter(new ArrayAdapter<>(this, android.R.layout.simple_spinner_dropdown_item, names));
            Spinner role = new Spinner(this);
            role.setAdapter(new ArrayAdapter<>(this, android.R.layout.simple_spinner_dropdown_item, ROLES));
            EditText login = new EditText(this);
            login.setHint("Логин (латиница)");
            login.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_FLAG_NO_SUGGESTIONS);
            EditText password = new EditText(this);
            password.setHint("Пароль (не короче 8 символов)");
            password.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_VARIATION_PASSWORD);

            box.addView(caption("Сотрудник"));
            box.addView(employee);
            box.addView(caption("Роль"));
            box.addView(role);
            box.addView(login);
            box.addView(password);

            new AlertDialog.Builder(this)
                    .setTitle("Новая учётная запись")
                    .setView(box)
                    .setPositiveButton("Создать", (d, w) -> {
                        if (employees.isEmpty()) {
                            return;
                        }
                        JSONObject body = Json.of(
                                "employeeId", employees.get(employee.getSelectedItemPosition()).optInt("id"),
                                "login", login.getText().toString().trim().toLowerCase(),
                                "password", password.getText().toString(),
                                "role", ROLES[role.getSelectedItemPosition()]);
                        api.post("/api/accounts", body, cb(r -> {
                            toast("Учётная запись создана");
                            reload();
                        }));
                    })
                    .setNegativeButton(R.string.cancel, null)
                    .show();
        }));
    }

    private TextView caption(String text) {
        TextView t = new TextView(this, null, 0, R.style.Label);
        t.setText(text);
        t.setPadding(0, Ui.dp(this, 12), 0, 0);
        return t;
    }

    /** Название групповой роли PostgreSQL для показа пользователю. */
    private static String roleLabel(String role) {
        switch (role) {
            case "r_admin": return "администратор";
            case "r_manager": return "управляющий";
            case "r_purchaser": return "менеджер по закупкам";
            case "r_seller": return "продавец";
            case "r_accountant": return "бухгалтер";
            default: return role;
        }
    }
}
