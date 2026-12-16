levantar back y front:
cd ~/Escritorio/IW3_FInal/Docker
docker compose -p iw3 up -d --wait


docker compose -p iw3 ps
Back
cd ~/Escritorio/IW3_FInal/MavenIW3/iw3
mvn spring-boot:run -Pmysqldev,jar-build -Dspring-boot.run.profiles=mysqldev

front
cd ~/Escritorio/IW3_FInal/Frontend/vue-project
npm run dev -- --port 5174 --strictPort

//PARA FABRI:
sudo apt update

sudo apt install -y \
git \
curl \
wget \
ca-certificates \
openjdk-21-jdk \
maven \
apache2-utils \
openssl
--------------------------------------------------------
if ! command -v docker >/dev/null; then
    sudo apt install -y docker.io docker-compose-v2
fi
----------------------------------------------------------
sudo systemctl enable --now docker
----------------------------------------------------------
java -version
mvn -version
git --version
sudo docker --version
sudo docker compose version

-----------------------------------------------------------
curl -fsSL https://raw.githubusercontent.com/nvm-sh/nvm/v0.40.7/install.sh | bash
-----------------------------------------------------------
export NVM_DIR="$HOME/.nvm"
-----------------------------------------------------------
source "$NVM_DIR/nvm.sh"
-----------------------------------------------------------
nvm install 22
-----------------------------------------------------------
nvm use 22
-----------------------------------------------------------
nvm alias default 22
-----------------------------------------------------------
code --install-extension vscjava.vscode-java-pack
-----------------------------------------------------------
code --install-extension vmware.vscode-spring-boot
-----------------------------------------------------------
code --install-extension Vue.volar
-----------------------------------------------------------
code --install-extension ms-azuretools.vscode-docker

-----------------------------------------------------------
mkdir -p ~/.config/iw3

chmod 700 ~/.config/iw3

(
    set -e
    umask 077

    archivo="$HOME/.config/iw3/credenciales.properties"

    if [ ! -e "$archivo" ]; then
        printf 'spring.datasource.password=%s\n' \
        "$(openssl rand -hex 20)" > "$archivo"
    fi

    chmod 600 "$archivo"
)

-----------------------------------------------------------
(
    set -e

    MYSQL_CLAVE=$(sed -n \
    's/^spring.datasource.password=//p' \
    ~/.config/iw3/credenciales.properties)

    test -n "$MYSQL_CLAVE"

    sudo docker volume create iw3_mysql_demo_data

    sudo docker run -d \
      --name iw3_mysql_dev \
      --restart unless-stopped \
      -e MYSQL_RANDOM_ROOT_PASSWORD=yes \
      -e MYSQL_DATABASE=iw3_2025 \
      -e MYSQL_USER=iw3 \
      -e MYSQL_PASSWORD="$MYSQL_CLAVE" \
      -e TZ=America/Argentina/Cordoba \
      -p 127.0.0.1:33406:3306 \
      -v iw3_mysql_demo_data:/var/lib/mysql \
      mysql:8.0.43 \
      --character-set-server=utf8mb4 \
      --collation-server=utf8mb4_0900_ai_ci
)
-----------------------------------------------------------
sudo docker ps
sudo docker exec iw3_mysql_dev sh -c \
'MYSQL_PWD="$MYSQL_PASSWORD" mysql -h127.0.0.1 -u"$MYSQL_USER" "$MYSQL_DATABASE" -e "SELECT DATABASE();"'

-----------------------------------------------------------
cd ~/IW3_FInal/MavenIW3/iw3

export JAVA_HOME=/usr/lib/jvm/java-21-openjdk-amd64

export SPRING_PROFILES_ACTIVE=mysqldev

export SERVER_PORT=8081

export SERVER_ADDRESS=127.0.0.1

export SPRING_DATASOURCE_URL='jdbc:mysql://127.0.0.1:33406/iw3_2025?useSSL=false&allowPublicKeyRetrieval=true'

export SPRING_DATASOURCE_USERNAME=iw3

export SPRING_DATASOURCE_PASSWORD="$(sed -n \
's/^spring.datasource.password=//p' \
~/.config/iw3/credenciales.properties)"

export SPRING_JPA_HIBERNATE_DDL_AUTO=update

export SPRING_JPA_SHOW_SQL=false

export IW3_WEBSOCKET_ORIGEN=http://localhost:5174

-------------------------------------------------------------
read -rp "Ingresá tu Gmail: " IW3_GMAIL

read -rsp "Contraseña de aplicación de Gmail: " IW3_GMAIL_APP_PASSWORD

echo

export IW3_GMAIL

export IW3_GMAIL_APP_PASSWORD="${IW3_GMAIL_APP_PASSWORD// /}"

export IW3_ALARMAS_DESTINATARIOS="$IW3_GMAIL"
-------------------------------------------------------------------
chmod +x mvnw

./mvnw clean compile

./mvnw spring-boot:run
-------------------------------------------------------------------
sudo docker exec iw3_mysql_dev sh -c \
'MYSQL_PWD="$MYSQL_PASSWORD" mysql -u"$MYSQL_USER" "$MYSQL_DATABASE" -e "DESCRIBE users;"'
--------------------------------------------------------------------
(
set -e

sudo -v

echo "Ingresá la contraseña que tendrá el administrador"

registro=$(htpasswd -nBC 10 admin)

hash=${registro#admin:}

[[ ${#hash} == 60 && "$hash" == '$2'* ]]

sudo docker exec -i iw3_mysql_dev sh -c \
'MYSQL_PWD="$MYSQL_PASSWORD" exec mysql -u"$MYSQL_USER" "$MYSQL_DATABASE"' <<SQL

INSERT INTO users (
    username,
    password,
    email,
    rol,
    enabled,
    account_non_expired,
    account_non_locked,
    credentials_non_expired,
    version_cuenta
)
SELECT
    'admin',
    '$hash',
    'admin@example.com',
    'ADMIN',
    1,
    1,
    1,
    1,
    0
WHERE NOT EXISTS (
    SELECT 1
    FROM users
    WHERE rol = 'ADMIN'
       OR username = 'admin'
       OR email = 'admin@example.com'
);

SELECT ROW_COUNT() AS administradores_creados;

SELECT
    id_user,
    username,
    email,
    rol,
    enabled,
    version_cuenta
FROM users;

SQL
)
-----------------------------------------------------------
cd ~/IW3_FInal/Frontend/vue-project

source "$HOME/.nvm/nvm.sh"

nvm use 22

npm ci

npm run dev -- --host localhost --port 5174 --strictPort
BORRAR BACKEND!!!
-----------------------------------------------------------
sudo docker start iw3_mysql_dev
sudo docker ps
-----------------------------------------------------------
sudo docker exec -i iw3_mysql_dev sh -c \
'MYSQL_PWD="$MYSQL_PASSWORD" exec mysql -u"$MYSQL_USER"' <<'SQL'

DROP DATABASE IF EXISTS iw3_2025;

CREATE DATABASE iw3_2025
CHARACTER SET utf8mb4
COLLATE utf8mb4_0900_ai_ci;

USE iw3_2025;

SHOW TABLES;

SQL
---------------------------------------------------
cd MavenIW3/iw3

export JAVA_HOME=/usr/lib/jvm/java-21-openjdk-amd64

export SPRING_PROFILES_ACTIVE=mysqldev

export SERVER_PORT=8081

export SERVER_ADDRESS=127.0.0.1

export SPRING_JPA_HIBERNATE_DDL_AUTO=update

export IW3_WEBSOCKET_ORIGEN=http://localhost:5174
-------------------------------------------------------------------
read -rp "Ingresá tu Gmail: " IW3_GMAIL

read -rsp "Contraseña de aplicación de Gmail: " IW3_GMAIL_APP_PASSWORD

echo

export IW3_GMAIL

export IW3_GMAIL_APP_PASSWORD="${IW3_GMAIL_APP_PASSWORD// /}"

export IW3_ALARMAS_DESTINATARIOS="$IW3_GMAIL"
----------------------------------------------------------------------
chmod +x mvnw

./mvnw clean compile

./mvnw spring-boot:run
--------------------------------------------------------------------
sudo apt install -y apache2-utils
--------------------------------------------------------------------
(
set -e

sudo -v

echo "Ingresá la contraseña del nuevo administrador"

registro=$(htpasswd -nBC 10 admin)

hash=${registro#admin:}

[[ ${#hash} == 60 && "$hash" == '$2'* ]]

sudo docker exec -i iw3_mysql_dev sh -c \
'MYSQL_PWD="$MYSQL_PASSWORD" exec mysql -u"$MYSQL_USER" iw3_2025' <<SQL

INSERT INTO users (
    username,
    password,
    email,
    rol,
    enabled,
    account_non_expired,
    account_non_locked,
    credentials_non_expired,
    version_cuenta
)
SELECT
    'admin',
    '$hash',
    'admin@example.com',
    'ADMIN',
    1,
    1,
    1,
    1,
    0
WHERE NOT EXISTS (
    SELECT 1
    FROM users
    WHERE rol = 'ADMIN'
       OR username = 'admin'
       OR email = 'admin@example.com'
);

SELECT ROW_COUNT() AS administradores_creados;

SELECT
    id_user,
    username,
    email,
    rol,
    enabled,
    version_cuenta
FROM users;

SQL
)

PARA LEVANTAR BACK Y FRONT:
BACKEND:
cd ~/Escritorio/ProyectoWebIII

sudo docker start iw3_mysql_dev

sudo docker ps

cd MavenIW3/iw3

export JAVA_HOME=/usr/lib/jvm/java-21-openjdk-amd64

export SPRING_PROFILES_ACTIVE=mysqldev

export SERVER_PORT=8081

export SERVER_ADDRESS=127.0.0.1

export SPRING_DATASOURCE_URL='jdbc:mysql://127.0.0.1:33406/iw3_2025?useSSL=false&allowPublicKeyRetrieval=true'

export SPRING_DATASOURCE_USERNAME=iw3

export SPRING_DATASOURCE_PASSWORD="$(sed -n \
's/^spring.datasource.password=//p' \
~/.config/iw3/credenciales.properties)"

export SPRING_JPA_HIBERNATE_DDL_AUTO=update

export SPRING_JPA_SHOW_SQL=false

export IW3_WEBSOCKET_ORIGEN=http://localhost:5174

-----------------------------------------------------------
read -rp "Ingresá tu Gmail: " IW3_GMAIL

read -rsp "Contraseña de aplicación de Gmail: " IW3_GMAIL_APP_PASSWORD

echo

export IW3_GMAIL

export IW3_GMAIL_APP_PASSWORD="${IW3_GMAIL_APP_PASSWORD// /}"

export IW3_ALARMAS_DESTINATARIOS="$IW3_GMAIL"
--------------------------------------------------------------
Gmail: francoheredia2011@gmail.com
pass:vkom xukd xkhd lbzr
--------------------------------------------------------------
chmod +x mvnw

./mvnw clean compile

./mvnw spring-boot:run

FRONTED:
cd ~/Escritorio/ProyectoWebIII/Frontend/vue-project

source "$HOME/.nvm/nvm.sh"

nvm use 22

npm run dev -- --host localhost --port 5174 --strictPort