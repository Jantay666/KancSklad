# Этап 7. Android-приложение «КанцСклад»

Мобильное приложение на Java для Android. Работает с сервером REST API из этапа 6.

## Параметры
- Язык – Java 17, сборка – Gradle 8.14.3 (wrapper), Android Gradle Plugin 8.13.0.
- minSdk 26 (Android 8.0), targetSdk и compileSdk 35 (Android 15).
- Сторонних библиотек нет: HTTP – `HttpURLConnection`, JSON – `org.json`, PDF – `android.graphics.pdf.PdfDocument`.

## Как открыть и собрать
1. Android Studio → File → Open → выбрать эту папку (`KancSklad`).
2. Дождаться синхронизации Gradle. Если Studio попросит установить Android SDK Platform 35 – согласиться.
3. Run → Run 'app' (эмулятор или телефон) либо Build → Build APK(s).
   Из командной строки: `gradlew.bat assembleDebug`, APK появится в `app\build\outputs\apk\debug\app-debug.apk`.

## Подключение к серверу
Адрес сервера вводится на экране входа (ссылка «Адрес сервера … (изменить)») или в «Профиле».
- эмулятор Android Studio, сервер на том же ПК – `http://10.0.2.2:8080` (по умолчанию);
- телефон – адрес туннеля, например `https://xxxx.ru.tuna.am` (см. README этапа 6).
После ввода адреса приложение проверяет `/api/health` и пишет «Сервер доступен».

Демо-логины: smirnova (Администратор), ivanov (Управляющий магазином), orlov (Менеджер по закупкам),
petrova и sidorov (Продавец), kovaleva (Бухгалтер). Пароль – `Kanc2026!`.

## Структура (`app/src/main/java/ru/kancsklad/app`)
- `api/ApiClient` – запросы к серверу в фоновом потоке, токен в заголовке Authorization, разбор ошибок `{"error": …}`.
- `api/Session` – адрес сервера, токен, данные сотрудника, права роли (какие разделы показывать).
- `api/ApiException` – ошибка запроса с кодом (0 – нет связи, 400, 401, 403).
- `ui/BaseActivity` – шапка, нижняя навигация, индикатор загрузки, диалоги ошибок; при коде 401 – возврат на вход.
- `ui/BaseListActivity` – общий экран-список: ListView, поиск, фильтры-чипы.
- Экраны: `LoginActivity`, `MainActivity`, `ProductsActivity`, `ProductActivity`, `PriceHistoryActivity` (+ `PriceChartView`),
  `SuppliesActivity`, `SupplyActivity`, `ReceiveSupplyActivity`, `ChecksActivity`, `NewCheckActivity`, `PaymentActivity`,
  `SearchListActivity` (сотрудники, поставщики, справочники), `ReportsActivity`, `ReportActivity`,
  `DictionariesActivity`, `AccountsActivity`, `ProfileActivity`.
- `util/RowAdapter`, `Row` – карточки списков; `ChipGroup` – фильтры; `Ui` – элементы дизайн-системы;
  `Format` – суммы и даты; `Json`; `PdfExporter` – экспорт отчёта в PDF (папка «Загрузки»).

## Изменения сервера (этап 6)
Для экранов «Сотрудники», «Поставщики», выбора покупателя, «Справочники» и отчёта «Ожидаемые поступления»
в сервер добавлены методы только для чтения: `GET /api/employees`, `/api/suppliers`, `/api/customers`,
`/api/dictionaries/{name}`, `/api/reports/expected` (класс `ReferenceController`, метод в `ReportController`).
Пересоберите сервер (`mvn package`) или перезапустите его из IntelliJ IDEA.
