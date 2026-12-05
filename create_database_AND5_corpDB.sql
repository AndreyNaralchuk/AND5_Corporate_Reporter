/*
  create_database_AND5_corpDB.sql
  Target: Microsoft SQL Server (T-SQL). Run with sqlcmd (uses GO and USE).
  1. Creates database AND5_corpDB. Files go to E:\CORP\SQL_DATABASE.
  2. Creates tables dbo.customer, dbo.product, dbo.[order] with relations.
  3. Fills the tables with test data.
  Safe to run again: it creates only what is missing and adds test data only to empty tables.
*/

SET NOCOUNT ON;
SET QUOTED_IDENTIFIER ON;   -- needed for the computed column and the indexes (sqlcmd default is OFF)
GO

-- 1. Database
IF DB_ID(N'AND5_corpDB') IS NULL
BEGIN
    CREATE DATABASE [AND5_corpDB]
    ON PRIMARY
    (
        NAME = N'AND5_corpDB',
        FILENAME = N'E:\CORP\SQL_DATABASE\AND5_corpDB.mdf',
        SIZE = 256MB,
        FILEGROWTH = 128MB
    )
    LOG ON
    (
        NAME = N'AND5_corpDB_log',
        FILENAME = N'E:\CORP\SQL_DATABASE\AND5_corpDB_log.ldf',
        SIZE = 128MB,
        FILEGROWTH = 64MB
    );
    PRINT N'Database AND5_corpDB created in E:\CORP\SQL_DATABASE';
END
ELSE
    PRINT N'Database AND5_corpDB already exists.';
GO

USE [AND5_corpDB];
GO

-- 2. Tables
IF OBJECT_ID(N'dbo.customer', N'U') IS NULL
BEGIN
    CREATE TABLE dbo.customer
    (
        customer_id  int IDENTITY(1,1) NOT NULL,
        company_name nvarchar(100)     NOT NULL,
        contact_name nvarchar(100)     NULL,
        email        nvarchar(150)     NOT NULL,
        phone        nvarchar(30)      NULL,
        country      nvarchar(60)      NOT NULL,
        city         nvarchar(60)      NULL,
        created_at   datetime2(0)      NOT NULL CONSTRAINT DF_customer_created_at DEFAULT (SYSDATETIME()),
        CONSTRAINT PK_customer PRIMARY KEY CLUSTERED (customer_id),
        CONSTRAINT UQ_customer_email UNIQUE (email)
    );
    PRINT N'Table dbo.customer created.';
END
GO

IF OBJECT_ID(N'dbo.product', N'U') IS NULL
BEGIN
    CREATE TABLE dbo.product
    (
        product_id     int IDENTITY(1,1) NOT NULL,
        sku            nvarchar(30)      NOT NULL,
        product_name   nvarchar(150)     NOT NULL,
        category       nvarchar(60)      NOT NULL,
        unit_price     decimal(12,2)     NOT NULL,
        stock_quantity int               NOT NULL CONSTRAINT DF_product_stock DEFAULT (0),
        is_active      bit               NOT NULL CONSTRAINT DF_product_active DEFAULT (1),
        CONSTRAINT PK_product PRIMARY KEY CLUSTERED (product_id),
        CONSTRAINT UQ_product_sku UNIQUE (sku),
        CONSTRAINT CK_product_price CHECK (unit_price >= 0),
        CONSTRAINT CK_product_stock CHECK (stock_quantity >= 0)
    );
    PRINT N'Table dbo.product created.';
END
GO

-- One order line = one customer buys one product. Two foreign keys link the three tables.
IF OBJECT_ID(N'dbo.[order]', N'U') IS NULL
BEGIN
    CREATE TABLE dbo.[order]
    (
        order_id     int IDENTITY(1,1) NOT NULL,
        order_number nvarchar(20)      NOT NULL,
        customer_id  int               NOT NULL,
        product_id   int               NOT NULL,
        quantity     int               NOT NULL,
        unit_price   decimal(12,2)     NOT NULL,   -- price at the time of the order
        total_amount AS (CONVERT(decimal(14,2), quantity * unit_price)) PERSISTED,
        status       nvarchar(20)      NOT NULL CONSTRAINT DF_order_status DEFAULT (N'New'),
        order_date   date              NOT NULL CONSTRAINT DF_order_date DEFAULT (CONVERT(date, SYSDATETIME())),
        CONSTRAINT PK_order PRIMARY KEY CLUSTERED (order_id),
        CONSTRAINT UQ_order_number UNIQUE (order_number),
        CONSTRAINT FK_order_customer FOREIGN KEY (customer_id) REFERENCES dbo.customer (customer_id),
        CONSTRAINT FK_order_product  FOREIGN KEY (product_id)  REFERENCES dbo.product (product_id),
        CONSTRAINT CK_order_quantity CHECK (quantity > 0),
        CONSTRAINT CK_order_status   CHECK (status IN (N'New', N'Paid', N'Shipped', N'Delivered', N'Cancelled'))
    );
    CREATE INDEX IX_order_customer_id ON dbo.[order] (customer_id);
    CREATE INDEX IX_order_product_id  ON dbo.[order] (product_id);
    PRINT N'Table dbo.[order] created.';
END
GO

-- 3. Test data (only into empty tables)
IF NOT EXISTS (SELECT 1 FROM dbo.customer)
BEGIN
    INSERT INTO dbo.customer (company_name, contact_name, email, phone, country, city) VALUES
    (N'Zeitwerk Uhren GmbH',      N'Lukas Brenner',  N'lukas.brenner@zeitwerk-uhren.example',   N'+49 30 555 0101',  N'Germany',     N'Berlin'),
    (N'Horlogerie Beaumont SA',   N'Claire Dubois',  N'claire.dubois@beaumont-horlogerie.example', N'+41 22 555 0102', N'Switzerland', N'Geneva'),
    (N'Tempus Watch Boutique',    N'James Whitfield', N'james.whitfield@tempus-watch.example',  N'+44 20 5550 0103', N'United Kingdom', N'London'),
    (N'Orologi Ferrante S.r.l.',  N'Marco Ferrante', N'marco.ferrante@orologi-ferrante.example', N'+39 02 555 0104', N'Italy',       N'Milan'),
    (N'Nordic Time Retail AB',    N'Elin Sandberg',  N'elin.sandberg@nordictime.example',       N'+46 8 555 0105',   N'Sweden',      N'Stockholm');
END
GO

IF NOT EXISTS (SELECT 1 FROM dbo.product)
BEGIN
    INSERT INTO dbo.product (sku, product_name, category, unit_price, stock_quantity) VALUES
    (N'WCH-AUT-001', N'Classic Automatic 40mm Steel',      N'Wristwatch', 1450.00,  120),
    (N'WCH-CHR-001', N'Chronograph Sport 43mm',            N'Wristwatch', 2250.00,   80),
    (N'WCH-DIV-001', N'Diver 300m Automatic',              N'Wristwatch', 1890.00,   60),
    (N'WCH-LUX-001', N'Tourbillon Limited Edition',        N'Wristwatch', 18500.00,   5),
    (N'PRT-MOV-001', N'Automatic Movement Calibre A-11',   N'Component',   320.00,  400),
    (N'PRT-STR-001', N'Leather Strap 20mm',                N'Accessory',    45.00,  900);
END
GO

IF NOT EXISTS (SELECT 1 FROM dbo.[order])
BEGIN
    INSERT INTO dbo.[order] (order_number, customer_id, product_id, quantity, unit_price, status, order_date)
    SELECT v.order_number, c.customer_id, p.product_id, v.quantity, p.unit_price, v.status, v.order_date
    FROM (VALUES
        (N'ORD-2026-0001', N'lukas.brenner@zeitwerk-uhren.example',      N'WCH-AUT-001', 25, N'Delivered', CONVERT(date, '2026-09-02')),
        (N'ORD-2026-0002', N'lukas.brenner@zeitwerk-uhren.example',      N'PRT-STR-001', 60, N'Paid',      CONVERT(date, '2026-09-15')),
        (N'ORD-2026-0003', N'claire.dubois@beaumont-horlogerie.example', N'WCH-LUX-001',  2, N'Shipped',   CONVERT(date, '2026-10-05')),
        (N'ORD-2026-0004', N'james.whitfield@tempus-watch.example',      N'WCH-CHR-001', 10, N'Paid',      CONVERT(date, '2026-10-21')),
        (N'ORD-2026-0005', N'marco.ferrante@orologi-ferrante.example',   N'WCH-DIV-001', 15, N'New',       CONVERT(date, '2026-11-08')),
        (N'ORD-2026-0006', N'marco.ferrante@orologi-ferrante.example',   N'PRT-MOV-001', 40, N'Cancelled', CONVERT(date, '2026-11-12')),
        (N'ORD-2026-0007', N'elin.sandberg@nordictime.example',          N'WCH-AUT-001', 12, N'New',       CONVERT(date, '2026-11-27')),
        (N'ORD-2026-0008', N'claire.dubois@beaumont-horlogerie.example', N'PRT-MOV-001', 100, N'Delivered', CONVERT(date, '2026-12-01'))
    ) AS v (order_number, email, sku, quantity, status, order_date)
    JOIN dbo.customer c ON c.email = v.email
    JOIN dbo.product  p ON p.sku   = v.sku;
END
GO

-- 100 more orders (ORD-2026-0009 .. ORD-2026-0108). Values are pseudo-random but always the same.
IF NOT EXISTS (SELECT 1 FROM dbo.[order] WHERE order_number = N'ORD-2026-0108')
BEGIN
    ;WITH n AS
    (
        SELECT TOP (100) 8 + ROW_NUMBER() OVER (ORDER BY (SELECT NULL)) AS num
        FROM sys.all_objects a CROSS JOIN sys.all_objects b
    ),
    r AS
    (
        SELECT num,
               ABS(CHECKSUM(num * 7919))       AS r_cust,
               ABS(CHECKSUM(num * 104729))     AS r_prod,
               ABS(CHECKSUM(num * 1299709))    AS r_qty,
               ABS(CHECKSUM(num * 15485863))   AS r_status,
               ABS(CHECKSUM(num * 2038074743)) AS r_date
        FROM n
    ),
    cu AS (SELECT customer_id, ROW_NUMBER() OVER (ORDER BY customer_id) AS rn FROM dbo.customer),
    pr AS (SELECT product_id, sku, unit_price, ROW_NUMBER() OVER (ORDER BY product_id) AS rn FROM dbo.product)
    INSERT INTO dbo.[order] (order_number, customer_id, product_id, quantity, unit_price, status, order_date)
    SELECT N'ORD-2026-' + RIGHT(N'0000' + CAST(r.num AS nvarchar(10)), 4),
           cu.customer_id,
           pr.product_id,
           CASE WHEN pr.sku = N'WCH-LUX-001'  THEN 1 + r.r_qty % 3      -- luxury watch: 1-3
                WHEN pr.sku LIKE N'WCH-%'     THEN 3 + r.r_qty % 28     -- watches: 3-30
                ELSE                               20 + r.r_qty % 181 END, -- parts and straps: 20-200
           pr.unit_price,
           CASE WHEN r.r_status % 100 < 10 THEN N'Cancelled'
                WHEN r.r_status % 100 < 25 THEN N'New'
                WHEN r.r_status % 100 < 45 THEN N'Paid'
                WHEN r.r_status % 100 < 65 THEN N'Shipped'
                ELSE N'Delivered' END,
           DATEADD(DAY, r.r_date % 338, CONVERT(date, '2026-01-01'))
    FROM r
    JOIN cu ON cu.rn = r.r_cust % (SELECT COUNT(*) FROM cu) + 1
    JOIN pr ON pr.rn = r.r_prod % (SELECT COUNT(*) FROM pr) + 1;
END
GO

PRINT N'Done: AND5_corpDB has tables customer, product, order with test data.';
GO
