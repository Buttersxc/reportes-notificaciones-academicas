#!/bin/sh
# Producción: permisos del usuario de la aplicación (MYSQL_USER) sobre las dos bases del sistema, para que los
# microservicios no se conecten como root. La imagen de MySQL crea MYSQL_USER y ejecuta este archivo una sola vez,
# al inicializar un volumen de datos vacío (docker-entrypoint-initdb.d), después de crear las bases (01-bases.sql).
set -e
mysql --protocol=socket --socket="${SOCKET:-/var/run/mysqld/mysqld.sock}" -uroot -p"$MYSQL_ROOT_PASSWORD" <<SQL
GRANT ALL PRIVILEGES ON academica_db.* TO '$MYSQL_USER'@'%';
GRANT ALL PRIVILEGES ON notificaciones_db.* TO '$MYSQL_USER'@'%';
SQL
