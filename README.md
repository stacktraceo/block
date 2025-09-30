## ppsa-block
### Description
...

### Переменные репликации в StandIn:
* `${SMART_REPLICATION_ETCD_ENABLED}` - Включение StandIn ETCD, false, если не требуется
* `${SMART_REPLICATION_ETCD_CONNECTION_TIMEOUT}` - Таймаут подключения к ETCD, **(Есть значение по-умолчанию)**
* `${SMART_REPLICATION_ETCD_URL}` - Путь до кластера etcd, где хранятся настройки режима работы сервисов Main/StandIn
* `${SMART_REPLICATION_ETCD_CERT}` - Сертификат центра сертификации для доступа к etcd
* `${SMART_REPLICATION_ETCD_CLIENT_KEY}` - Ключ клиентского сертификата для etcd
* `${SMART_REPLICATION_ETCD_CLIENT_CERT}` - Клиентский сертификат для etcd
* `${SMART_REPLICATION_KAFKA_SECURITY_PROTOCOL}` - Протокол подключения StandIn kafka **(Есть значение по-умолчанию)**
* `${SMART_REPLICATION_KAFKA_BOOTSTRAP_SERVER}` - Хост StandIn kafka
* `${SMART_REPLICATION_OWNER}` - Пользователь ПЖ в разрезе сегментов
* `${SMART_REPLICATION_STOP_REPLICATION}` - Остановка репликации StandIn **(Есть значение по-умолчанию)**
* `${SMART_REPLICATION_MAX_ERRORS}` - Максимальное количество ошибок репликации StandIn **(Есть значение по-умолчанию)**
* `${SMART_REPLICATION_ERROR_PERIOD}` - Максимальный период ошибок репликации StandIn **(Есть значение по-умолчанию)**
* `${SMART_REPLICATION_PACKAGES_TO_SCAN}` - Пакеты сканирования сущностей **(Есть значение по-умолчанию)**
* `${SMART_REPLICATION_PARTITIONING_STRATEGY}` - Стратегия распределения векторов изменений по партициям в Kafka **(Есть значение по-умолчанию)**
* `${SMART_REPLICATION_EXCLUDED_TABLES}` - Таблицы, которые необходимо исключить из репликации **(Есть значение по-умолчанию)**
* `${SMART_REPLICATION_CHANGE_PROVIDE_MODE}` - Режим формирования векторов изменений (manual/auto) **(Есть значение по-умолчанию)**
* `${SMART_REPLICATION_QUERY_REPLACER}` - Форматирование sql-запросов **(Есть значение по-умолчанию)**
* `${DB_SCHEMA}` - Схема БД Main **(Есть значение по-умолчанию)**
* `${STANDIN_DB_URL}` - Хост БД StandIn
* `${STANDIN_DB_USERNAME}` - Пользователь БД StandIn
* `${STANDIN_DB_PASSWORD}` - Пароль БД StandIn
* `${STANDIN_SCHEMA}` - Схема БД StandIn **(Есть значение по-умолчанию)**
