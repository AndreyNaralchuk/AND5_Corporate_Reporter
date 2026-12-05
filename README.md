# AND5_Corporate_Reporter

Full description: [docs/README_FULL.md](docs/README_FULL.md).

![Java](https://img.shields.io/badge/Java-%23ED8B00.svg?style=for-the-badge&logo=openjdk&logoColor=white)
![JWt](https://img.shields.io/badge/JWt%203.2.0-Java%20Web%20Toolkit-%23005B96.svg?style=for-the-badge)
![Maven](https://img.shields.io/badge/Maven-%23C71A36.svg?style=for-the-badge&logo=apachemaven&logoColor=white)
![Tomcat](https://img.shields.io/badge/Tomcat%209-%23F8DC75.svg?style=for-the-badge&logo=apachetomcat&logoColor=black)
![Jetty](https://img.shields.io/badge/Jetty-%23FC390E.svg?style=for-the-badge)
![SQL Server](https://img.shields.io/badge/SQL%20Server-%23CC2927.svg?style=for-the-badge&logo=microsoftsqlserver&logoColor=white)
![T-SQL](https://img.shields.io/badge/T--SQL-%23005FAD.svg?style=for-the-badge)
![Excel](https://img.shields.io/badge/Excel%20%28Apache%20POI%29-%23217346.svg?style=for-the-badge&logo=microsoftexcel&logoColor=white)
![PowerShell](https://img.shields.io/badge/PowerShell-%235391FE.svg?style=for-the-badge&logo=powershell&logoColor=white)
![Windows](https://img.shields.io/badge/Windows-%230078D6.svg?style=for-the-badge&logo=windows&logoColor=white)
![Markdown](https://img.shields.io/badge/markdown-%23000000.svg?style=for-the-badge&logo=markdown&logoColor=white)
![Mermaid](https://img.shields.io/badge/Mermaid-%23FF3670.svg?style=for-the-badge&logo=mermaid&logoColor=white)

<hr>

A web application for corporate reports of a watch manufacturer. The page shows the tables `customer`, `product` and `order` of the SQL Server database `AND5_corpDB`, with a filter panel, a sortable table and an export of the orders to Excel with drop-down lists.

**Status: working.** Built with Maven, runs on Tomcat 9. Open items: no login on the page, and the admin login `infodba` is not created.

## UI example

Open http://localhost:8085/AND5_Corporate_Reporter/. Click `Customers`, `Products` or `Orders`. Use the panel `Filters` on the left. On `Orders`, click `Export to Excel`.

![UI example: Orders page with the panel Filters, the buttons and the table](docs/UI_example_browser.png)

The Excel file from `Export to Excel`: sheet `Orders` with a drop-down list in the column `Customer`, and the list sheets `Status`, `Country`, `Customer` and `Product`.

![UI example: Excel file with the drop-down list of Customer](docs/UI_example_excel.png)

> [!WARNING]
> There is no login on the page. Tomcat port 8085 listens on all network interfaces of the computer, so anyone who can reach the computer on this port sees all data and can download the Excel file. Use the application only on a development computer, or limit the port to `127.0.0.1` (see [Security](docs/README_FULL.md#7-security)).
> The database password is not in the project and not in the WAR. Keep the secret file outside the project and do not put it into git.

## Install

You need SQL Server 2017 or later (TCP/IP port 1433, SQL logins allowed), `sqlcmd`, JDK 11 or later and Apache Maven 3.9. Run in PowerShell, as a user with `sysadmin` rights on the SQL Server:

```powershell
cd f:\DEV_HOME\WEB_Projects\AND5_Corporate_Reporter
sqlcmd -S localhost -E -b -i .\create_database_AND5_corpDB.sql

$env:AND5_APP_PASSWORD = '<choose-a-strong-password>'    # read-only login corp_reporter
sqlcmd -S localhost -E -b -i .\create_app_user.sql
Remove-Item Env:\AND5_APP_PASSWORD
```

The first script creates the database in `E:\CORP\SQL_DATABASE`, 3 tables with relations, and test data (5 customers, 6 products, 108 orders). Change the path in the script if your folder is different. Both scripts are safe to run again.

## Configuration

The password is **not** in `corpreporter.properties`. Give it to the application from the outside. Use one of two ways:

```powershell
# 1. Quick local start: environment variable
$env:AND5_CORPDB_PASSWORD = '<the password of corp_reporter>'

# 2. Server: a secret file outside the project (copy corpreporter.local.properties.example, set dbpassword)
$env:AND5_CORPREPORTER_CONFIG = 'f:\DEV_HOME\WEB_Projects\WEB_SERVER\config\corpreporter.local.properties'
```

Details: [docs/README_FULL.md](docs/README_FULL.md#5-configuration).

## Features

- Three buttons: `Customers`, `Products`, `Orders`. The table has the full width of the page and sorts on a click on a column header.
- Panel `Filters`: `Search` in all columns (on each key) and two value lists for each table. Each list shows only the values of the rows that pass the other filters. A click on a value selects it. A click on a bold title clears the filter.
- `Export to Excel` on `Orders`: sheet 1 has the orders that are shown now. `Status`, `Country`, `Customer` and `Product` are drop-down lists. Their values are on sheets 2 to 5.
- The database login of the page is read only (`db_datareader`). Search text is a prepared-statement parameter.

## Run

```powershell
$env:JAVA_HOME = "E:\Java\JDK_21"
$root = "f:\DEV_HOME\WEB_Projects\WEB_SERVER"

# Build the WAR file and copy it to Tomcat 9
& "$root\apache-maven-3.9.9\bin\mvn.cmd" -f "f:\DEV_HOME\WEB_Projects\AND5_Corporate_Reporter\pom.xml" "-Dmaven.repo.local=$root\m2repo" clean package
Copy-Item "f:\DEV_HOME\WEB_Projects\AND5_Corporate_Reporter\target\AND5_Corporate_Reporter.war" "$root\apache-tomcat-9.0.124\webapps\"

# Start Tomcat. bin\setenv.bat gives it the path of the secret file.
$env:CATALINA_HOME = "$root\apache-tomcat-9.0.124"
& "$env:CATALINA_HOME\bin\startup.bat"
```

Open **http://localhost:8085/AND5_Corporate_Reporter/**. To stop: `& "$env:CATALINA_HOME\bin\shutdown.bat"`.

Without Tomcat: `mvn jetty:run` in the project folder (with `AND5_CORPDB_PASSWORD` set), then open http://localhost:8080/.

| Variable | Purpose |
|---|---|
| `AND5_CORPDB_PASSWORD` | Database password of `corp_reporter` |
| `AND5_CORPREPORTER_CONFIG` | Full path of the local secret file |
| `AND5_APP_PASSWORD` | Password for `create_app_user.sql` |
| `AND5_ADMIN_PASSWORD` | Password for `create_db_admin_user.sql` |

## Tech stack

- Java 11 or later, Maven, WAR.
- JWt 3.2.0 (page built in Java), Tomcat 9 or Jetty 9.4 (`javax.servlet`).
- JDBC with `mssql-jdbc` 12.8.1, Microsoft SQL Server, T-SQL, `sqlcmd`.
- Apache POI 5.2.5 for the Excel file.

## Program structure

Files, database tables, diagrams (modules, page and export, filter logic, data model), tests and status: [docs/README_FULL.md](docs/README_FULL.md#8-repository-layout).

## License

Copyright (C) 2026 Andrey Naralchuk.

GNU General Public License v2.0 only (`GPL-2.0-only`). See [LICENSE](LICENSE).

The GPL allows commercial use. Who gives the application (the WAR file) to others must also give the source code under the GPL. The library JWt 3.2.0 is GPL v2, so the application must be GPL v2 too. Details and open license questions: [License](docs/README_FULL.md#15-license).