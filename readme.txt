levantar back y front:
cd ~/Escritorio/IW3_FInal/Docker
docker compose -p iw3 up -d --wait


docker compose -p iw3 ps

cd ~/Escritorio/IW3_FInal/MavenIW3/iw3
mvn spring-boot:run -Pmysqldev,jar-build -Dspring-boot.run.profiles=mysqldev

front
cd ~/Escritorio/IW3_FInal/Frontend/vue-project
npm run dev -- --port 5174 --strictPort