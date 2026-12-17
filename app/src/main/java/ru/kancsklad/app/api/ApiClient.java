package ru.kancsklad.app.api;

import android.content.Context;
import android.os.Handler;
import android.os.Looper;

import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;
import org.json.JSONTokener;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.io.UnsupportedEncodingException;
import java.net.HttpURLConnection;
import java.net.URL;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/**
 * Запросы к серверу REST API.
 * Запрос выполняется в фоновом потоке, результат передаётся в главный поток через Handler.
 * К каждому запросу добавляется заголовок Authorization: Bearer <токен>.
 */
public final class ApiClient {

    public interface Callback<T> {
        void onSuccess(T result);

        void onError(ApiException error);
    }

    private static final ExecutorService EXECUTOR = Executors.newFixedThreadPool(3);
    private static final Handler MAIN = new Handler(Looper.getMainLooper());

    private final Session session;

    public ApiClient(Context context) {
        session = Session.get(context);
    }

    public void getObject(String path, Callback<JSONObject> callback) {
        enqueue("GET", path, null, JSONObject.class, callback);
    }

    public void getArray(String path, Callback<JSONArray> callback) {
        enqueue("GET", path, null, JSONArray.class, callback);
    }

    public void post(String path, JSONObject body, Callback<JSONObject> callback) {
        enqueue("POST", path, body, JSONObject.class, callback);
    }

    public void delete(String path, Callback<JSONObject> callback) {
        enqueue("DELETE", path, null, JSONObject.class, callback);
    }

    /** Кодирует значение параметра запроса (кириллица в поиске). */
    public static String encode(String value) {
        try {
            return URLEncoder.encode(value, "UTF-8");
        } catch (UnsupportedEncodingException e) {
            throw new IllegalStateException(e);
        }
    }

    private <T> void enqueue(String method, String path, JSONObject body, Class<T> type, Callback<T> callback) {
        EXECUTOR.execute(() -> {
            try {
                Object result = execute(method, path, body);
                if (!type.isInstance(result)) {
                    throw new ApiException(0, "Сервер вернул неожиданный ответ");
                }
                T value = type.cast(result);
                MAIN.post(() -> callback.onSuccess(value));
            } catch (ApiException e) {
                MAIN.post(() -> callback.onError(e));
            }
        });
    }

    private Object execute(String method, String path, JSONObject body) throws ApiException {
        HttpURLConnection con = null;
        try {
            URL url = new URL(session.getServerUrl() + path);
            con = (HttpURLConnection) url.openConnection();
            con.setConnectTimeout(10_000);
            con.setReadTimeout(20_000);
            con.setRequestMethod(method);
            con.setRequestProperty("Accept", "application/json");
            String token = session.getToken();
            if (token != null) {
                con.setRequestProperty("Authorization", "Bearer " + token);
            }
            if (body != null) {
                con.setDoOutput(true);
                con.setRequestProperty("Content-Type", "application/json; charset=utf-8");
                try (OutputStream out = con.getOutputStream()) {
                    out.write(body.toString().getBytes(StandardCharsets.UTF_8));
                }
            }

            int code = con.getResponseCode();
            InputStream in = code < 400 ? con.getInputStream() : con.getErrorStream();
            String text = in == null ? "" : read(in);
            if (code >= 400) {
                throw new ApiException(code, errorMessage(code, text));
            }
            return text.isEmpty() ? new JSONObject() : new JSONTokener(text).nextValue();
        } catch (IOException e) {
            throw new ApiException(0, "Нет связи с сервером. Проверьте интернет и адрес сервера в профиле");
        } catch (JSONException e) {
            throw new ApiException(0, "Сервер вернул неверный ответ");
        } finally {
            if (con != null) {
                con.disconnect();
            }
        }
    }

    /** Сервер присылает ошибку в виде {"error": "текст"}. */
    private static String errorMessage(int code, String text) {
        try {
            String message = new JSONObject(text).optString("error", "");
            if (!message.isEmpty()) {
                return message;
            }
        } catch (JSONException ignored) {
            // ответ не JSON: например, страница ошибки вместо ответа сервера
        }
        if (code == 502 || code == 503 || code == 504) {
            return "Сервер недоступен (код " + code + "). Проверьте, что сервер запущен";
        }
        return "Ошибка сервера (код " + code + ")";
    }

    private static String read(InputStream in) throws IOException {
        try (InputStream input = in; ByteArrayOutputStream out = new ByteArrayOutputStream()) {
            byte[] buffer = new byte[8192];
            int n;
            while ((n = input.read(buffer)) > 0) {
                out.write(buffer, 0, n);
            }
            return out.toString(StandardCharsets.UTF_8.name());
        }
    }
}
