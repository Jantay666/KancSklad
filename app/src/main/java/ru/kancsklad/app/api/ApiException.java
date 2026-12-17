package ru.kancsklad.app.api;

/** Ошибка запроса к серверу. code = 0 – нет связи, 401 – нужен вход, 403 – нет прав, 400 – сообщение процедуры БД. */
public class ApiException extends Exception {

    public final int code;

    public ApiException(int code, String message) {
        super(message);
        this.code = code;
    }
}
