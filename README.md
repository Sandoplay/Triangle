## OpenAPI (Swagger) анотації

За основу взято гілку [gprohorov/inno `swagger`](https://github.com/gprohorov/inno/blob/swagger/src/main/java/chnu/edu/inno/controller/ItemController.java).
Анотації описують 5 CRUD-роутів у `controller/ItemController.java`:

| Метод | URL | Відповіді в Swagger |
|---|---|---|
| GET | `/api/v1/items/{id}` | 200, 404 |
| GET | `/api/v1/items` | 200 |
| POST | `/api/v1/items` | 201, 400 (два приклади), 409 |
| PUT | `/api/v1/items/{id}` | 200, 400 (два приклади), 404 |
| DELETE | `/api/v1/items/{id}` | 200, 404 |

Анотації:

- `@Tag` на контролері задає назву й опис групи.
- `@Operation` задає `summary` і `description` для кожного роуту.
- `@ApiResponses` / `@ApiResponse` описують кожен код відповіді. Кожен код має схему `{ meta, data }` (`@Schema` + `@StringToClassMapItem`) і приклад `@ExampleObject`.
- `@Parameter` дає опис і приклад для path-змінної `id`.
- `@io.swagger.v3.oas.annotations.parameters.RequestBody` дає опис і приклад тіла для POST і PUT.
- `@Schema` стоїть на полях `Item` (опис, приклад, `minimum`, `required`). На полях `AuditMetadata` він ставить `READ_ONLY`, бо ці поля заповнює сервер.

Спільні JSON-приклади (404, 400) лежать у константах. Так їх не треба повторювати в кожному роуті.

Swagger UI: http://localhost:8080/swagger-ui/index.html. Для запуску потрібна MongoDB на `localhost:27017`.

```
./mvnw spring-boot:run
```

Скріншоти. Кожен роут виконано через Try it out → Execute:

| | |
|---|---|
| Огляд | [screenshots/0-overview.png](screenshots/0-overview.png) |
| GET by id | [screenshots/1-get-by-id.png](screenshots/1-get-by-id.png) |
| GET all | [screenshots/2-get-all.png](screenshots/2-get-all.png) |
| POST | [screenshots/3-post-create.png](screenshots/3-post-create.png) |
| PUT | [screenshots/4-put-update.png](screenshots/4-put-update.png) |
| DELETE | [screenshots/5-delete.png](screenshots/5-delete.png) |

## Аудит змін даних за допомогою JaVers

За основу взято проєкт [gprohorov/inno](https://github.com/gprohorov/inno/tree/inno-requirements):
Spring Boot 4.1 + MongoDB, CRUD для сутності `Item`.

Стандартний аудит Spring Data (`@CreatedDate`, `@LastModifiedBy` тощо) зберігає лише час створення
і час останньої зміни. Проміжні стани він не зберігає. JaVers зберігає кожну версію об'єкта в MongoDB,
тому його підключено для повної історії змін.

Попередня лабораторна (оптимізація пам'яті) лежить у [SorcerStone/README.md](SorcerStone/README.md).

### Зміни у файлах

| Файл | Що в ньому |
|---|---|
| `pom.xml` | залежність `javers-spring-boot-starter-mongo` 7.11.9 (версія для Spring Boot 4) |
| `config/AuditConfig.java` | `@EnableMongoAuditing`, бін `AuditorAware` (повертає ім'я користувача ОС), `AuthorProvider` (автор комітів JaVers: `ADMIN`), бін `Javers` з `MongoRepository` |
| `model/AuditMetadata.java` | поля `createdDate`, `createdBy`, `lastModifiedDate`, `lastModifiedBy`. `Item` успадковується від цього класу |
| `service/ItemService.java` | `@JaversAuditable` на `createItem` і `updateItem`. `@JaversAuditableDelete(entity = Item.class)` на `deleteItemById`, бо цей метод отримує лише `id` |
| `controller/AuditController.java` | ендпоінти для перегляду історії: Changes, Snapshots і Shadows |
| `exception/` | сервіс кидає помилки (400, 404, 409) як винятки. Обробник перетворює їх у відповідь `ApiResponse` |

Помилки зроблено винятками через JaVers. JaVers записує аргументи методу в аудит, якщо метод
завершився без винятку. Якби сервіс повертав відповідь з кодом 400, некоректний запит теж потрапив би
в історію. Винятки зупиняють запис, тому в аудит потрапляють лише успішні операції.

У тілі PUT-запиту немає `createdDate` і `createdBy`. Тому при оновленні сервіс бере їх з наявного
запису. Без цього вони б обнулилися.

### Ендпоінти

CRUD (`/api/v1/items`):

| Метод | URL | Відповідь |
|---|---|---|
| GET | `/api/v1/items` | 200, усі записи |
| GET | `/api/v1/items/{id}` | 200 або 404 |
| GET | `/api/v1/items/page?page=0&size=5` | сторінка записів |
| POST | `/api/v1/items` | 201; 400, якщо порожня назва або від'ємна кількість; 409, якщо `id` уже існує |
| PUT | `/api/v1/items/{id}` | 200; 400; 404 |
| DELETE | `/api/v1/items/{id}` | 200 або 404 |

Аудит (`/api/v1/audit/items`):

| URL | Що повертає |
|---|---|
| `/api/v1/audit/items` | зміни всіх записів |
| `/api/v1/audit/items/{id}/changes` | зміни одного запису: `InitialValueChange`, `ValueChange`, `TerminalValueChange`, `ObjectRemoved` |
| `/api/v1/audit/items/{id}/snapshots` | знімки з типом `INITIAL`, `UPDATE`, `TERMINAL` |
| `/api/v1/audit/items/{id}/shadows` | повний стан запису після кожного коміту |

### Перевірка

Для одного запису виконано по черзі POST, PUT і DELETE. Між ними виконано POST з порожньою назвою.

1. POST `{"name":"name4","code":"000004","quantity":4}` → 201. Запис отримав `createdBy` і `createdDate`.
2. PUT `{"name":"name4-upd","code":"000004","quantity":10}` → 200. `createdDate` не змінився.
3. POST `{"name":""}` → 400 `"Name must not be empty"`. Цей запит не потрапив в аудит.
4. DELETE → 200.

Результат аудиту для цього запису:

- `/snapshots`: рівно 3 коміти від автора `ADMIN`, `INITIAL` → `UPDATE` → `TERMINAL`.
- `/changes`: `ValueChange` для `name` (`name4` → `name4-upd`) і `quantity` (4 → 10).
  Далі йдуть `TerminalValueChange` для кожного поля і `ObjectRemoved`. Фрагмент:

```json
{
  "changeType": "ValueChange",
  "globalId": { "entity": "chnu.edu.inno.model.Item", "cdoId": "6ae393f2a40b20cf9c2f1272" },
  "commitMetadata": { "author": "ADMIN", "id": 2.00 },
  "property": "name",
  "left": "name4",
  "right": "name4-upd"
}
```

- `/shadows`: стан запису після створення (`name4`, 4) і після оновлення (`name4-upd`, 10).

Changes показують, яке поле змінилося, з якого значення і на яке. Shadows показують увесь об'єкт
у кожен момент. Тому історію одного запису зручніше дивитися через Shadows.

### Запуск

1. Запустити MongoDB (у терміналі від імені адміністратора):

```bash
net start MongoDB
```

2. Запустити застосунок:

```bash
./mvnw spring-boot:run
```

3. Відкрити Swagger: http://localhost:8080/swagger-ui.html

JaVers сам створює в базі `inno` колекції `jv_snapshots` і `jv_head_id`.
