-- Proje 3: POS harcamaları (tasarım §6.2)
CREATE KEYSPACE IF NOT EXISTS pos
  WITH replication = {'class': 'SimpleStrategy', 'replication_factor': 1};

CREATE TABLE IF NOT EXISTS pos.expenses (
  empno       int,
  date_time   timestamp,
  description text,
  type        text,
  count       int,
  payment     decimal,
  topic       text,
  PRIMARY KEY ((empno), date_time)
) WITH CLUSTERING ORDER BY (date_time DESC);
