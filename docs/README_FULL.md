# AND5_Corporate_Reporter - full description

Short version: [README.md](../README.md).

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

A web application for corporate reports of a watch manufacturer. The user opens a page in the browser and sees the data of three database tables: `customer` (watch retailers), `product` (watches, movements, straps) and `order`. The page has a filter panel (search and value lists), a sortable table over the full width, and an export of the orders to Excel with drop-down lists.

**Status: working.** The database, the test data and the SQL login `corp_reporter` are created and tested. The WAR file is built with Maven and runs on Tomcat 9 in `f:\DEV_HOME\WEB_Projects\WEB_SERVER` (see [Status](#status)). Open items: no login on the page, and the admin login `infodba` is not created.

The database password is **not** stored in the project or in the WAR file (see [Configuration](#5-configuration) and [Security](#7-security)).

Local address on this computer: http://localhost:8085/AND5_Corporate_Reporter/ (port 8080 is used by another program).

---

## Contents

1. [What the application does](#1-what-the-application-does)
2. [UI example](#2-ui-example)
3. [Tech stack](#3-tech-stack)
4. [Install](#4-install)
5. [Configuration](#5-configuration)
6. [Run](#6-run)
7. [Security](#7-security)
8. [Repository layout](#8-repository-layout)
9. [Database](#9-database)
10. [Excel file](#10-excel-file)
11. [Diagrams](#11-diagrams)
12. [Troubleshooting](#12-troubleshooting)
13. [Admin user](#13-admin-user)
14. [Status](#14-status)
15. [License](#15-license)

---

## 1. What the application does

- Shows the tables `Customers`, `Products` and `Orders` (up to 1000 rows each). Three buttons switch the table.
- Panel `Filters` on the left:
  - `Search`: type a text. The table changes on each key. The search looks in all columns, case does not matter.
  - Two lists of values. They are different for each table: `Customers` has `Country` and `City`, `Products` has `Category` and `Active`, `Orders` has `Status` and `Country`. Click a value to select it. Then only this value stays in the list.
  - Each list shows only the values that exist in the rows which pass the other filters.
  - A **bold** title means the filter is on. Click the bold title to clear this filter.
- The table has the full width from the panel `Filters` to the right edge of the window. A click on a column header sorts the table.
- On `Orders`, `Export to Excel` makes an `.xlsx` file of the orders that are shown now (see [Excel file](#10-excel-file)).
- The icon of the browser tab is `src/main/resources/favicon.png`.

The filter logic is the same as on the `Prompts` page of the `Filters` panel in `AND5_Prompts_Manager`.

---

## 2. UI example

The page of the running application: panel `Filters` on the left, the three buttons and `Export to Excel`, the table over the full width. The tab of the browser has the icon `favicon.png`.

![UI example: Orders page with the panel Filters, the buttons and the table](UI_example_browser.png)

The Excel file from `Export to Excel` (see [Excel file](#10-excel-file)): sheet `Orders` with the drop-down list in the column `Customer`, and the list sheets `Status`, `Country`, `Customer` and `Product` below.

![UI example: Excel file with the drop-down list of Customer](UI_example_excel.png)

---

## 3. Tech stack

| Layer | Solution |
|---|---|
| Language | Java 11 or later |
| Web page | JWt 3.2.0 (Java web toolkit): the page is built in Java, the browser gets HTML |
| Database access | JDBC, Microsoft driver `mssql-jdbc` 12.8.1, prepared statements |
| Database | Microsoft SQL Server 2017 or later, T-SQL, `sqlcmd` (Windows authentication, `-E`) |
| Excel | Apache POI `poi-ooxml` 5.2.5. The old `commons-io` 1.3.2 of JWt is excluded in `pom.xml`: it hides the `commons-io` 2.x that POI needs (error `ClassNotFoundException: UnsynchronizedByteArrayOutputStream`) |
| Server | Tomcat 9 with the WAR file, or Jetty 9.4 (`mvn jetty:run`). Not Tomcat 10: JWt 3.2.0 uses `javax.servlet` |
| Build | Apache Maven 3.9, WAR |
| Configuration | `.properties` file in the WAR (no password) + secret file or environment variable outside the WAR |

---

## 4. Install

You need:

| Program | Version | Check |
|---|---|---|
| Microsoft SQL Server | 2017 or later, TCP/IP on port 1433, SQL Server and Windows authentication mode | `sqlcmd -S localhost -E -Q "SELECT @@VERSION"` |
| `sqlcmd` | any | `sqlcmd -?` |
| JDK | 11 or later | `java -version` |
| Apache Maven | 3.9 or later | `mvn -v` |

Install Maven if `mvn -v` does not work: download the binary zip from https://maven.apache.org/download.cgi, unpack it, add its `bin` folder to `PATH`, and open a new PowerShell window.

### Create the database

Run in PowerShell, as a user with `sysadmin` rights on the SQL Server:

```powershell
cd f:\DEV_HOME\WEB_Projects\AND5_Corporate_Reporter
sqlcmd -S localhost -E -b -i .\create_database_AND5_corpDB.sql

# Choose a strong password (Windows password policy: upper and lower case, digit, symbol; no apostrophe).
# The password is read from the environment variable. It is not in the script and not on the command line.
$env:AND5_APP_PASSWORD = '<choose-a-strong-password>'
sqlcmd -S localhost -E -b -i .\create_app_user.sql
Remove-Item Env:\AND5_APP_PASSWORD
```

The data files go to `E:\CORP\SQL_DATABASE`. Change the path in `create_database_AND5_corpDB.sql` if your folder is different. `create_database_AND5_corpDB.sql` creates only what is missing, so you can run it again. `create_app_user.sql` sets the password again (this is how you change the password).

Then give the same password to the web application: [Configuration](#5-configuration).

---

## 5. Configuration

The file [`src/main/resources/corpreporter.properties`](../src/main/resources/corpreporter.properties) in the WAR has `servername`, `port`, `dbname` and `dbuser`. It has **no password**. The application takes the password from the outside, in this order (a later step replaces an earlier one):

| Step | Source | Use |
|---|---|---|
| 1 | `corpreporter.properties` in the WAR | `servername`, `port`, `dbname`, `dbuser` (no password) |
| 2 | The file named in the environment variable `AND5_CORPREPORTER_CONFIG` | Any key, normally `dbpassword`. Use this on a server |
| 3 | The environment variable `AND5_CORPDB_PASSWORD` | `dbpassword` only. Use this for a quick local start |

If no password is found, the page shows: `Database error: The database password is not set ...`.

**Local secret file** (used on this computer). Copy [`corpreporter.local.properties.example`](../corpreporter.local.properties.example) **outside the project**, remove `.example`, write the password into it, and keep the rights to your own user only:

```powershell
$cfg = "f:\DEV_HOME\WEB_Projects\WEB_SERVER\config\corpreporter.local.properties"   # on this computer
icacls (Split-Path $cfg) /inheritance:r /grant:r "${env:USERDOMAIN}\${env:USERNAME}:(OI)(CI)F" "SYSTEM:(OI)(CI)F" "BUILTIN\Administrators:(OI)(CI)F"
```

Tomcat gets the path from `apache-tomcat-9.0.124\bin\setenv.bat` (a path only, no password):

```bat
set "AND5_CORPREPORTER_CONFIG=f:\DEV_HOME\WEB_Projects\WEB_SERVER\config\corpreporter.local.properties"
```

| Variable | Purpose |
|---|---|
| `AND5_CORPREPORTER_CONFIG` | Full path of the local secret file (read by the web application) |
| `AND5_CORPDB_PASSWORD` | Database password of `corp_reporter` (read by the web application) |
| `AND5_APP_PASSWORD` | Password for `create_app_user.sql` (read by `sqlcmd`) |
| `AND5_ADMIN_PASSWORD` | Password for `create_db_admin_user.sql` (read by `sqlcmd`) |

---

## 6. Run

### Tomcat 9 (used on this computer)

Programs are in `f:\DEV_HOME\WEB_Projects\WEB_SERVER`: `apache-maven-3.9.9` and `apache-tomcat-9.0.124`. The Tomcat HTTP port is **8085** (changed in `conf\server.xml`).

```powershell
$env:JAVA_HOME = "E:\Java\JDK_21"
$root = "f:\DEV_HOME\WEB_Projects\WEB_SERVER"

# 1. Build the WAR file
& "$root\apache-maven-3.9.9\bin\mvn.cmd" -f "f:\DEV_HOME\WEB_Projects\AND5_Corporate_Reporter\pom.xml" "-Dmaven.repo.local=$root\m2repo" clean package

# 2. Copy it to Tomcat
Copy-Item "f:\DEV_HOME\WEB_Projects\AND5_Corporate_Reporter\target\AND5_Corporate_Reporter.war" "$root\apache-tomcat-9.0.124\webapps\"

# 3. Start Tomcat (bin\setenv.bat gives it the path of the secret file, see Configuration)
$env:CATALINA_HOME = "$root\apache-tomcat-9.0.124"
& "$env:CATALINA_HOME\bin\startup.bat"
```

Open **http://localhost:8085/AND5_Corporate_Reporter/** in the browser. To stop Tomcat: `& "$env:CATALINA_HOME\bin\shutdown.bat"`.

### Jetty (without Tomcat)

```powershell
cd f:\DEV_HOME\WEB_Projects\AND5_Corporate_Reporter
$env:AND5_CORPDB_PASSWORD = '<the password of corp_reporter>'   # see Configuration
mvn jetty:run
```

The first start downloads the libraries and takes a few minutes. When the console shows `Started ... @8080`, open **http://localhost:8080/**. To stop the server: press `Ctrl+C`. If port 8080 is busy, change `<port>8080</port>` in `pom.xml`.

### Another Tomcat

```powershell
mvn clean package
```

Result: `target\AND5_Corporate_Reporter.war`. Copy it to the `webapps` folder of Tomcat 9. Set `AND5_CORPREPORTER_CONFIG` for the Tomcat process.

---

## 7. Security

| Topic | State |
|---|---|
| Database password | Not in the project, not in the WAR, not in the logs. It is in the local file `f:\DEV_HOME\WEB_Projects\WEB_SERVER\config\corpreporter.local.properties` (rights: your user, `SYSTEM`, `Administrators`) |
| Rights of the web login | `corp_reporter` is read only (`db_datareader`). The application cannot change data |
| SQL injection | Search text is a prepared-statement parameter. The filters work on rows already in memory |
| Page text | Values in the filter lists and the titles are set as plain text (`TextFormat.PlainText`), not as HTML |
| SQL scripts | No password in the scripts. They read `AND5_APP_PASSWORD` and `AND5_ADMIN_PASSWORD` from the environment |
| Git | `.gitignore` keeps `*.local.properties`, `.env`, `*.pfx`, `*.key`, `target/` out of git |
| Connection to SQL Server | `encrypt=true;trustServerCertificate=true`. The data is encrypted, but the server certificate is not checked. For a real server: install a trusted certificate and set `trustServerCertificate=false` in `DatabaseActivities.java` |
| Page and Excel download | No login on the page. Port 8085 listens on **all** network interfaces of this computer (checked), so anyone who can reach the computer on this port sees all data. To limit it to this computer, set `address="127.0.0.1"` in the `Connector` of `conf\server.xml`, or close the port in the Windows firewall |
| Tomcat | No users in `conf\tomcat-users.xml` (only the commented examples). The `manager` and `host-manager` pages are not usable. Port 8005 (shutdown) listens only on `127.0.0.1` |

**Change the password** (do this if it was shown in a chat, a screen or a file):

```powershell
$env:AND5_APP_PASSWORD = '<new-strong-password>'
sqlcmd -S localhost -E -b -i .\create_app_user.sql        # sets the new password in SQL Server
Remove-Item Env:\AND5_APP_PASSWORD
# write the same password into the line dbpassword=... of the secret file, then restart Tomcat
```

> [!NOTE]
> The first version of this project had the database password in `README.md`, in `corpreporter.properties` and in `create_app_user.sql`. It was replaced by a new random password, and the old one does not work any more (checked: login fails). Old copies of those files in the `backups` folder of the work log still show the old, dead password.

---

## 8. Repository layout

```
AND5_Corporate_Reporter\
├── .gitignore                            build output and secret files
├── LICENSE                               GNU GPL v2.0
├── pom.xml                               Maven project: JWt, JDBC driver, Apache POI, Jetty
├── README.md                             short description
├── corpreporter.local.properties.example example of the local secret file (copy it outside the project)
├── create_database_AND5_corpDB.sql       database, 3 tables, relations, indexes, test data
├── create_app_user.sql                   login corp_reporter (read only); password from AND5_APP_PASSWORD
├── create_db_admin_user.sql              login infodba (db_owner); password from AND5_ADMIN_PASSWORD
├── docs\
│   ├── README_FULL.md                    full description (this file)
│   ├── UI_example_browser.png            screenshot of the page
│   └── UI_example_excel.png              screenshot of the Excel file
├── target\                               build result: AND5_Corporate_Reporter.war (not in git)
└── src\main\
    ├── java\corpreporter\
    │   ├── CorpReporterMain.java         servlet entry point
    │   ├── CorpReporterApplication.java  the page: buttons, panel Filters, table, export button, icon
    │   ├── DatabaseActivities.java       JDBC queries for the three tables, password from the outside
    │   ├── ExcelExporter.java            writes the .xlsx file with drop-down lists (Apache POI)
    │   ├── XlsxResource.java             the .xlsx file for the browser to download
    │   ├── IconResource.java             the icon of the browser tab
    │   └── Lu.java                       log helper
    ├── resources\
    │   ├── corpreporter.properties       connection settings, no password
    │   └── favicon.png                   icon of the browser tab
    └── webapp\WEB-INF\
        └── web.xml                       servlet mapping /*
```

Outside the repository: `f:\DEV_HOME\WEB_Projects\WEB_SERVER\` has Maven, Tomcat, `config\corpreporter.local.properties` (secret) and `m2repo` (Maven cache).

---

## 9. Database

| Item | Value |
|---|---|
| Name | `AND5_corpDB` |
| Data file | `E:\CORP\SQL_DATABASE\AND5_corpDB.mdf` (256 MB, grows 128 MB) |
| Log file | `E:\CORP\SQL_DATABASE\AND5_corpDB_log.ldf` (128 MB, grows 64 MB) |
| Schema | `dbo` |
| Web application login | `corp_reporter`, role `db_datareader` (read only) |

```mermaid
%%{init: {"theme": "base", "themeVariables": {"primaryColor": "#DCFCE7", "primaryTextColor": "#000000", "primaryBorderColor": "#9CA3AF", "lineColor": "#6B7280", "tertiaryColor": "#FEF3C7"}}}%%
erDiagram
    customer ||--o{ order : "places"
    product  ||--o{ order : "is sold in"

    customer {
        int customer_id PK
        nvarchar company_name
        nvarchar contact_name
        nvarchar email UK
        nvarchar phone
        nvarchar country
        nvarchar city
        datetime2 created_at
    }
    product {
        int product_id PK
        nvarchar sku UK
        nvarchar product_name
        nvarchar category
        decimal unit_price
        int stock_quantity
        bit is_active
    }
    order {
        int order_id PK
        nvarchar order_number UK
        int customer_id FK
        int product_id FK
        int quantity
        decimal unit_price
        decimal total_amount
        nvarchar status
        date order_date
    }
```

One customer has many orders. One product is in many orders. One order line is one customer and one product. `order` is a reserved word in SQL: always write it as `dbo.[order]`.

### `dbo.customer`

| Column | Type | Rules | Purpose |
|---|---|---|---|
| `customer_id` | `int` | PK, identity | Customer key |
| `company_name` | `nvarchar(100)` | not null | Company name |
| `contact_name` | `nvarchar(100)` | null | Contact person |
| `email` | `nvarchar(150)` | not null, unique | Contact e-mail |
| `phone` | `nvarchar(30)` | null | Phone |
| `country` | `nvarchar(60)` | not null | Country |
| `city` | `nvarchar(60)` | null | City |
| `created_at` | `datetime2(0)` | default `SYSDATETIME()` | Record creation time |

### `dbo.product`

| Column | Type | Rules | Purpose |
|---|---|---|---|
| `product_id` | `int` | PK, identity | Product key |
| `sku` | `nvarchar(30)` | not null, unique | Article number |
| `product_name` | `nvarchar(150)` | not null | Product name |
| `category` | `nvarchar(60)` | not null | `Wristwatch`, `Component`, `Accessory` |
| `unit_price` | `decimal(12,2)` | not null, `>= 0` | Current price |
| `stock_quantity` | `int` | not null, `>= 0`, default 0 | Items in stock |
| `is_active` | `bit` | not null, default 1 | 1 = on sale |

### `dbo.[order]`

| Column | Type | Rules | Purpose |
|---|---|---|---|
| `order_id` | `int` | PK, identity | Order key |
| `order_number` | `nvarchar(20)` | not null, unique | Number like `ORD-2026-0001` |
| `customer_id` | `int` | not null, FK to `customer` | Who orders |
| `product_id` | `int` | not null, FK to `product` | What is ordered |
| `quantity` | `int` | not null, `> 0` | Number of items |
| `unit_price` | `decimal(12,2)` | not null | Price at the time of the order |
| `total_amount` | `decimal(14,2)` | computed, persisted | `quantity * unit_price` |
| `status` | `nvarchar(20)` | `New`, `Paid`, `Shipped`, `Delivered`, `Cancelled` | Order state |
| `order_date` | `date` | default today | Order date |

### Relations

| Constraint | From | To | Delete rule |
|---|---|---|---|
| `FK_order_customer` | `order.customer_id` | `customer.customer_id` | No action. A customer with orders cannot be deleted |
| `FK_order_product` | `order.product_id` | `product.product_id` | No action. A product with orders cannot be deleted |

Indexes on the foreign keys: `IX_order_customer_id`, `IX_order_product_id`.

### Test data

| Table | Rows |
|---|---:|
| `customer` | 5 |
| `product` | 6 |
| `order` | 108 (8 fixed, 100 generated with the same values every run) |

Example query: orders with customer and product.

```sql
SELECT o.order_number, c.company_name, p.product_name, o.quantity, o.total_amount, o.status
FROM dbo.[order] o
JOIN dbo.customer c ON c.customer_id = o.customer_id
JOIN dbo.product  p ON p.product_id  = o.product_id
ORDER BY o.order_id;
```

### Script details

- `create_database_AND5_corpDB.sql` sets `QUOTED_IDENTIFIER ON`. `sqlcmd` starts with it OFF, and the computed column and the indexes need it ON.
- The database name is `AND5_corpDB`. This server compares names with case, so `AND5_CorpDB` is a different name.
- The application only reads data. It uses a prepared statement for the search text, so the search text cannot change the SQL.

---

## 10. Excel file

On `Orders`, click `Export to Excel`. A link `Download AND5_Orders_<date>.xlsx` appears. Click it to save the file. The file has the orders that are shown now (all filters are applied). If you change a filter, the link goes away: click `Export to Excel` again.

| Sheet | Holds |
|---|---|
| `Orders` | The orders (sheet 1). Numbers are numbers. The header row is fixed |
| `Status` | Sheet 2: all values of `Status` (`Cancelled`, `Delivered`, `New`, `Paid`, `Shipped`) |
| `Country` | Sheet 3: all values of `Country` |
| `Customer` | Sheet 4: all customers (company names) from the table `customer` |
| `Product` | Sheet 5: all products (product names) from the table `product` |

The columns `Status`, `Country`, `Customer` and `Product` on sheet `Orders` are drop-down lists. The values come from the list sheets through the named ranges `LOV_Status`, `LOV_Country`, `LOV_Customer` and `LOV_Product`. The lists hold all values of the database, not only the values of the exported rows. A value that is not in the list is refused (error style `STOP`). To add a new allowed value, add it at the end of the list on the list sheet and extend the named range (`Formulas` → `Name Manager`).

The code: [`ExcelExporter.java`](../src/main/java/corpreporter/ExcelExporter.java) (Apache POI) and [`XlsxResource.java`](../src/main/java/corpreporter/XlsxResource.java) (the download).

Example (the column `Customer` in Microsoft Excel):

![UI example: Excel file with the drop-down list of Customer](UI_example_excel.png)

The logic follows an earlier Excel export of another project: list sheets, named ranges and data validation of type list.

---

## 11. Diagrams

The diagrams use the colors of the documentation style (light colors, one color for one role):

| Role | Color | In the diagrams |
|---|---|---|
| Start, main program | `#FEF3C7` / `rgb(254,243,199)` (light yellow) | The user and the browser |
| Files, extract | `#DCFCE7` / `rgb(220,252,231)` (light green) | SQL Server, the secret file, the rows that are read, the lists and the table that are the result |
| Processing, render | `#FFE4E6` / `rgb(255,228,230)` (light pink) | The web application: page, filter, JDBC code |
| Check, verify | `#F3E8FF` / `rgb(243,232,255)` (light purple) | The Excel file: export and download |

### 1. Modules

```mermaid
flowchart LR
    B[Browser] -->|HTTP 8085| T[Tomcat 9<br/>AND5_Corporate_Reporter.war]
    T -->|JDBC, encrypted| S[(SQL Server<br/>AND5_corpDB)]
    C[Secret file<br/>corpreporter.local.properties] -.->|password, read when a query starts| T
    T -->|.xlsx| B

    classDef start fill:#FEF3C7,stroke:#9CA3AF,color:#000
    classDef files fill:#DCFCE7,stroke:#9CA3AF,color:#000
    classDef proc fill:#FFE4E6,stroke:#9CA3AF,color:#000
    class B start
    class T proc
    class S,C files
```

| Part | Does |
|---|---|
| `CorpReporterMain` | JWt servlet. Creates one `CorpReporterApplication` for each browser session |
| `CorpReporterApplication` | Builds the page. Keeps the rows of the table in memory and does the filtering |
| `DatabaseActivities` | Opens the JDBC connection (password from the outside), reads `customer`, `product`, `order` |
| `ExcelExporter` / `XlsxResource` | Writes the `.xlsx` file and gives it to the browser |
| `IconResource` | Gives the icon of the browser tab |

### 2. Page, filter and export

```mermaid
sequenceDiagram
    box rgb(254,243,199) User PC - browser
        actor U as User
    end
    box rgb(255,228,230) Server - web application
        participant P as Page (JWt)
        participant D as DatabaseActivities
    end
    box rgb(220,252,231) Server - data
        participant S as SQL Server
    end

    rect rgb(220,252,231)
        note right of U: Load the rows
        U->>P: click Orders
        P->>D: query(ORDERS)
        D->>S: SELECT (prepared statement, login corp_reporter)
        S-->>D: rows
        D-->>P: headers and rows
        P-->>U: table and filter lists
    end

    rect rgb(255,228,230)
        note right of U: Filter
        U->>P: type in Search / click a value
        P->>P: filter the rows in memory
        P-->>U: new table and lists
    end

    rect rgb(243,232,255)
        note right of U: Export
        U->>P: Export to Excel
        P->>D: query(CUSTOMERS), query(PRODUCTS)
        D->>S: SELECT
        S-->>D: customers and products
        P-->>U: link to the .xlsx file
    end
```

### 3. Filter logic

```mermaid
flowchart TD
    R[All rows of the table] --> S{Search text?}
    S -->|yes| F1[Keep rows with the text in any column]
    S -->|no| F2[Keep all rows]
    F1 --> A
    F2 --> A
    A[Rows after Search] --> LA[List A: values of rows that pass Search and filter B]
    A --> LB[List B: values of rows that pass Search and filter A]
    A --> T[Table: rows that pass Search, filter A and filter B]

    classDef start fill:#FEF3C7,stroke:#9CA3AF,color:#000
    classDef files fill:#DCFCE7,stroke:#9CA3AF,color:#000
    classDef proc fill:#FFE4E6,stroke:#9CA3AF,color:#000
    class R start
    class S,F1,F2,A proc
    class LA,LB,T files
```

### 4. Data model

See the `erDiagram` in [Database](#9-database).

---

## 12. Troubleshooting

| Message | Reason and action |
|---|---|
| `Login failed for user 'corp_reporter'` | The password in the secret file is not the password in SQL Server. Run `create_app_user.sql` with the password from the secret file, or write the new password into the file. Check that the SQL Server accepts SQL logins (mixed mode) |
| `The database password is not set` | Set `AND5_CORPREPORTER_CONFIG` (file with `dbpassword`) or `AND5_CORPDB_PASSWORD`. For Tomcat: check `bin\setenv.bat` and restart Tomcat. See [Configuration](#5-configuration) |
| `Sqlcmd: Error: ... 'AND5_APP_PASSWORD' ... is not defined` | Set `$env:AND5_APP_PASSWORD` before you run `create_app_user.sql` |
| `The TCP/IP connection to the host localhost, port 1433 has failed` | Enable TCP/IP in SQL Server Configuration Manager. Restart the SQL Server service |
| `Database error` text on the page | Read the console of Tomcat or `mvn jetty:run`. Lines start with `===` |
| `mvn` is not found | Install Maven (see [Install](#4-install)) |
| Port 8080 is busy | Change `<port>8080</port>` in `pom.xml` (Jetty). Tomcat here uses 8085 |
| The page loads, but buttons and filters do nothing (`Wt is not defined` in the browser console) | The servlet mapping in `src/main/webapp/WEB-INF/web.xml` must be `<url-pattern>/*</url-pattern>`. With `/` the JWt scripts are not served |
| `ClassNotFoundException: ...UnsynchronizedByteArrayOutputStream` on export | The old `commons-io` 1.3.2 of JWt hides the new one. Keep the `<exclusion>` in `pom.xml` |

---

## 13. Admin user

`create_db_admin_user.sql` makes the login `infodba` and adds it to `db_owner` in `AND5_corpDB`. The web application does **not** need it. The password is not in the script. Set it in the environment first:

```powershell
$env:AND5_ADMIN_PASSWORD = '<password>'
sqlcmd -S localhost -E -b -i .\create_db_admin_user.sql
Remove-Item Env:\AND5_ADMIN_PASSWORD
```

> [!WARNING]
> The script sets `CHECK_POLICY = ON`. The Windows password policy rejects a weak password such as the short name of the login (error 15118), and then the login is **not created**. The script prints "Done" at the end, also after this error: read the lines above it. Use a complex password, or set `CHECK_POLICY = OFF` in the script. With `CHECK_POLICY = OFF` the login accepts a weak password: use it only on a local development server. Status on this computer: the login `infodba` is **not created** yet.

---

## 14. Status

| Part | State |
|---|---|
| Database, tables, relations, test data (`create_database_AND5_corpDB.sql`) | Done: runs twice without error, 5 / 6 / 108 rows |
| Login `corp_reporter` (`create_app_user.sql`) | Done: read only, password rotated, old password refused |
| Page: three tables, buttons | Done |
| Panel `Filters`: `Search`, two lists per table, bold titles | Done |
| Table over the full width | Done |
| Export to Excel with 4 drop-down lists | Done |
| Icon of the browser tab | Done |
| Password outside the project and the WAR | Done |
| Login `infodba` (`create_db_admin_user.sql`) | Open: the Windows password policy refuses a weak password, decision needed |
| Login on the page | Open |

Tested with a headless Edge browser (real mouse clicks) against Tomcat 9.0.124 on port 8085:

| Test | Result |
|---|---|
| Click `Customers`, `Products`, `Orders` | 5, 6 and 108 rows |
| `Orders`, click `Delivered` | 37 of 108 rows; click the bold title: 108 |
| `Orders`, type `Zeitwerk` | 22 rows; list `Country` shows only `Germany` |
| `Customers`, click `Germany` | 1 row |
| Table size at a window of 1376 px | From the right of the panel `Filters` to the right edge |
| `Export to Excel` after the filter `Cancelled` | 11 orders; the file has 5 sheets, 4 named ranges and 4 validations (checked in the XML of the file) |
| Icon link | One `rel=icon`, HTTP 200, same SHA-256 as the source file |
| Build | `mvn clean package`: exit 0 |
| Password | The WAR has no password; the new password is only in the secret file; the old password is refused by the SQL Server |

Checked by the author on screen (screenshots in [UI example](#2-ui-example)): the page in a normal browser with the icon in the tab, and the exported `.xlsx` file in Microsoft Excel with the working drop-down list of `Customer`.

Not tested: the drop-down lists `Status`, `Country` and `Product` in Microsoft Excel (only the XML of the file was checked), other browsers than Edge and the browser of the screenshot.

### Changes 2026-12-05 (before the license)

- Fix: the servlet mapping `/` → `/*` (buttons did not work, `Wt is not defined`).
- New: panel `Filters` with the logic of `AND5_Prompts_Manager`; table over the full width.
- New: export of the orders to Excel (`Status`, `Country`, `Customer`, `Product` as drop-down lists).
- New: icon of the browser tab.
- Security: the password was removed from the project and the WAR, replaced by a new random password and moved to a protected file outside the project.
- Docs: short and full description.

---

## 15. License

Copyright (C) 2026 Andrey Naralchuk.

GNU General Public License v2.0 only (`GPL-2.0-only`). Full text: [`LICENSE`](../LICENSE). The license of the first version of this project was the AGPL v3 (as in `AND5_Prompts_Manager`). It was changed because of the licenses of the libraries.

| Question | Answer |
|---|---|
| Why `GPL-2.0-only`? | JWt 3.2.0 is GPL v2 (its `pom.xml` says so, without "or later"). The combined application (the WAR file) must then be GPL v2 too. AGPL v3 cannot be combined with GPL v2 only |
| Does the GPL forbid commercial use? | No. Anyone may use, sell and run the application for money. The condition is that who gives the application to others (the WAR file) must give the source code, with the changes, under the GPL |
| Is there a network clause? | No. The GPL v2 asks for the source only when the program is given to others. A site that only runs the program for its users does not have to publish the source (the AGPL closes this gap, but it cannot be used here) |
| Is there a problem left? | Yes. Apache POI is Apache License 2.0. The Free Software Foundation says that Apache License 2.0 is not compatible with GPL v2 (compatible with GPL v3). The Microsoft JDBC driver is MIT: no problem. Check this with a lawyer before you give the WAR file to a customer |
| How to forbid commercial use? | Not possible while JWt is in the WAR file. Buy a commercial license of JWt from its author (Emweb), or replace JWt. Then a non-commercial license (for example `PolyForm-Noncommercial-1.0.0`), or a dual license, can be used |