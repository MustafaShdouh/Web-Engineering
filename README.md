# LabRes

SE432 Laboratory & Resource Reservation System.

## Prerequisites

JDK 21, Maven 3.9+, Apache Tomcat 11.0.x, PostgreSQL 16 or newer.

## Database

Create the user and the two databases once (as the `postgres` superuser):

```bash
psql -U postgres -c "CREATE ROLE labres LOGIN PASSWORD 'labres'"
createdb -U postgres -O labres labres
createdb -U postgres -O labres labres_test
```

Load the schema and the initial data. `schema.sql` drops and recreates everything:

```bash
psql -U labres -h localhost -d labres -f db/schema.sql
psql -U labres -h localhost -d labres -f db/seed.sql
```

The integration tests fill `labres_test` by themselves.

## Environment variables

All of them are optional.

| Name | Default |
|---|---|
| `LRS_DB_URL` | `jdbc:postgresql://localhost:5432/labres` |
| `LRS_DB_USER` | `labres` |
| `LRS_DB_PASSWORD` | `labres` |
| `LRS_UPLOAD_DIR` | `${user.home}/labres-uploads` |
| `LRS_EMAIL_DOMAIN` | `university.edu` |
| `LRS_TEST_DB_URL` | `jdbc:postgresql://localhost:5432/labres_test` |

## Build

```bash
mvn package
```

`mvn verify` also runs the integration tests.

## Deploy to Tomcat 11

Copy the WAR into Tomcat's `webapps` folder and start Tomcat:

```bash
cp target/labres.war $CATALINA_HOME/webapps/
$CATALINA_HOME/bin/startup.sh
```

On Windows copy `target\labres.war` to `%CATALINA_HOME%\webapps` and run `%CATALINA_HOME%\bin\startup.bat`.

Open http://localhost:8080/labres/

## System administrator login

`admin@university.edu` / `ChangeMe!2026`
