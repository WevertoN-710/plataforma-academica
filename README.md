\# Plataforma — Rede Acadêmica Colaborativa



Projeto Integrador II · Ciência da Computação · IFPA Campus Tucuruí

Módulos I (Cooperação científica) e II (Mentoria entre pares)



\## Requisitos

\- Java 21 (Temurin)

\- Node 20+

\- Docker Desktop



\## Como rodar



1\. Banco e servidor de e-mail:

&#x20;  docker compose up -d



2\. API (apps/api), pelo IntelliJ ou:

&#x20;  cd apps/api

&#x20;  ./mvnw spring-boot:run "-Dspring-boot.run.profiles=dev"



&#x20;  No ambiente local, use sempre o perfil dev: ele desliga o atributo Secure do cookie

&#x20;  de sessão, porque o ambiente local usa HTTP. Nunca ative esse perfil em ambiente publicado.



&#x20;  Pelo IntelliJ: menu de execução (ao lado do triângulo verde) > Edit Configurations >

&#x20;  PlataformaApplication > campo Active profiles: dev. Se o campo não existir na sua edição,

&#x20;  preencha Environment variables com SPRING\_PROFILES\_ACTIVE=dev.



&#x20;  Com o jar já gerado:

&#x20;  java -jar target/plataforma-0.0.1-SNAPSHOT.jar --spring.profiles.active=dev



3\. Front (apps/web):

&#x20;  cd apps/web

&#x20;  npm install

&#x20;  npm run dev



\## Endereços

\- Front: http://localhost:5173

\- API: http://localhost:8080

\- Saúde da API: http://localhost:8080/actuator/health

\- Caixa de e-mails de teste: http://localhost:8025

