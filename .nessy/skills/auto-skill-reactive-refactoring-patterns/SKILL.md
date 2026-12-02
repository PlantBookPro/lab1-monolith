---
name: reactive-refactoring-patterns
description: Рефакторинг реактивных антипаттернов: Mono<List<T>> → Flux<T>, DatabaseClient → R2dbcEntityTemplate, синхронных Feign-клиентов → реактивных
source: auto-skill
extracted_at: '2026-11-05T18:57:00.000Z'
---

## Reactive Refactoring Patterns

### 1. Mono<List<T>> / Mono<Set<T>> → Flux<T>

Когда метод возвращает `Mono<List<T>>` или `Mono<Set<T>>` и вызывающий код сразу делает `.collectList()` или `.block()` — это антипаттерн. Реактивный поток должен отдавать элементы по одному.

**Процедура:**

1. **Изменить сервисный слой** — вернуть `Flux<T>` вместо `Mono<List<T>>`:
   ```java
   // Было
   public Mono<List<AssignedCluster>> assignClusters(...) {
       return Mono.fromCallable(() -> clusteringPolicy.cluster(...))
           .map(clusters -> toSnapshots(epochId, clusters))
           .flatMap(snapshots -> Flux.fromIterable(snapshots)
               .flatMap(repository::save)
               .then(Mono.fromSupplier(() -> snapshots.stream()
                   .map(...).toList())));
   }

   // Стало
   public Flux<AssignedCluster> assignClusters(...) {
       return Mono.fromCallable(() -> clusteringPolicy.cluster(...))
           .flatMapMany(monoClusters -> toSnapshots(epochId, monoClusters)
               .flatMap(snapshot -> repository.save(snapshot)
                   .map(s -> new AssignedCluster(...))));
   }
   ```

2. **Изменить контроллер** — вернуть `Flux<T>` вместо `Mono<List<T>>`:
   ```java
   // Было
   public Mono<List<AssignedCluster>> assign(@RequestBody Request req) {
       return service.assignClusters(req.epochId(), req.members());
   }

   // Стало
   public Flux<AssignedCluster> assign(@RequestBody Request req) {
       return service.assignClusters(req.epochId(), req.members());
   }
   ```

3. **Адаптировать downstream-вызывающие коды** — если вызывающий код не реактивный, обернуть через `Blocking.call()`:
   ```java
   return Blocking.call(() -> reactiveClient.method()
       .collectList()
       .block());
   ```

### 2. DatabaseClient → R2dbcEntityTemplate

`DatabaseClient` с raw SQL — низкоуровневый API. `R2dbcEntityTemplate` — более читаемый и декларативный.

**Процедура:**

1. Заменить `DatabaseClient` на `R2dbcEntityTemplate` в конструкторе:
   ```java
   // Было
   private final DatabaseClient databaseClient;

   // Стало
   private final R2dbcEntityTemplate entityTemplate;
   ```

2. Заменить `.sql(...).bind(...)` на методный API:
   ```java
   // Было
   databaseClient.sql("DELETE FROM geo.cluster_member WHERE snapshot_id = :snapshotId")
       .bind("snapshotId", snapshotId)
       .then();

   // Стало
   entityTemplate.delete(ClusterMemberRow.class)
       .where(m -> m.column("snapshot_id").eq(snapshotId))
       .then();
   ```

3. Для INSERT:
   ```java
   // Было
   databaseClient.sql("INSERT INTO ... VALUES (...)")
       .bind(...)
       .then();

   // Стало
   entityTemplate.insert(ClusterMemberRow.class)
       .insert(new ClusterMemberRow(...));
   ```

4. Для SELECT:
   ```java
   // Было
   databaseClient.sql("SELECT ... WHERE ...")
       .bind(...)
       .map((r, md) -> new DTO(r.get(..., ...)))
       .all()
       .collectList();

   // Стало
   entityTemplate.select(ClusterMemberRow.class)
       .from("geo.cluster_member")
       .where("snapshot_id").eq(row.id())
       .orderBy("entry_id")
       .fetch()
       .all()
       .map(r -> new DTO(r.get("user_id", UUID.class), ...))
       .collectList();
   ```

5. Если таблица не мапится на Spring Data entity — создать инлайн-класс с геттерами:
   ```java
   private static final class ClusterMemberRow {
       private final UUID snapshotId;
       private final UUID userId;
       // ...
       static ClusterMemberRow of(UUID snapshotId, UUID userId, ...) {
           return new ClusterMemberRow(snapshotId, userId, ...);
       }
   }
   ```

### 3. Синхронный Feign → реактивный Feign

Когда Feign-клиент возвращает `List<T>` или `Set<T>`, а целевой сервис стал реактивным — обновить клиент на `Flux<T>`.

**Процедура:**

1. **Изменить интерфейс Feign-клиента**:
   ```java
   // Было
   List<AssignedClusterView> assign(@RequestBody AssignmentRequest request);

   // Стало
   Flux<AssignedClusterView> assign(@RequestBody AssignmentRequest request);
   ```

2. **Обновить Fallback** — методы fallback должны возвращать тот же реактивный тип:
   ```java
   @Override
   public Flux<AssignedClusterView> assign(AssignmentRequest request) {
       throw new DependencyUnavailableException("geo-service", null);
   }
   ```

3. **Адаптировать вызывающий код** — если вызывающий код не реактивный:
   ```java
   return Blocking.call(() -> geoClient.assign(request)
       .collectList()
       .block());
   ```

4. **Адаптировать контроллеры-источники** — эндпоинты, которые возвращали `Mono<Set<UUID>>`, теперь возвращают `Flux<UUID>`:
   ```java
   // Было
   public Mono<Set<UUID>> votedEntryIds(...) {
       return Blocking.call(() -> feedDirectory.findVotedEntryIds(...));
   }

   // Стало
   public Flux<UUID> votedEntryIds(...) {
       return Flux.fromIterable(Blocking.call(() ->
           feedDirectory.findVotedEntryIds(...)));
   }
   ```

### 5. Config-repo нейминг

Старый формат: `config-repo/{service}.yml`
Новый формат: `config-repo/{service}/application.yml`

**Процедура:**

```bash
cd config-server/src/main/resources/config-repo
for service in service1 service2 ...; do
    mkdir -p "$service"
    mv "$service.yml" "$service/application.yml"
done
```

### Важные замечания

- **Не трогать JdbcClient `.query()`** — это синхронные JDBC-репозитории, они работают корректно
- **Не трогать R2DBC `ReactiveCrudRepository`** — Spring Data R2DBC генерирует SQL сам, `@Query` там допустим
- **Не трогать `@Query` на `ClusterSnapshotRowRepository`** — это workaround для schema-qualified имен (см. комментарий в коде)
- При замене `Mono<List<T>>` → `Flux<T>` обязательно проверить **все** downstream-вызывающие коды
- Fallback-реализации Feign-клиентов должны возвращать **тот же тип**, что и основной интерфейс
