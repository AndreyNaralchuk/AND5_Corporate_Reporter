/*
  create_app_user.sql
  Target: Microsoft SQL Server (T-SQL). Run with sqlcmd after create_database_AND5_corpDB.sql.
  Creates the login and user corp_reporter for the web application.
  Rights: read only (db_datareader) in AND5_corpDB. The Windows password policy stays ON.

  The password is NOT in this file. Set the environment variable AND5_APP_PASSWORD before you run it:
      $env:AND5_APP_PASSWORD = '<password>'
      sqlcmd -S localhost -E -b -i .\create_app_user.sql
  sqlcmd puts the value in place of $(AND5_APP_PASSWORD). If the variable is not set, sqlcmd stops with an error.
  Safe to run again: if the login exists, the script sets the new password (password change).
  Do not use a password with an apostrophe (') in it.
*/
SET NOCOUNT ON;
GO

IF NOT EXISTS (SELECT 1 FROM sys.server_principals WHERE name = N'corp_reporter')
    CREATE LOGIN [corp_reporter] WITH PASSWORD = N'$(AND5_APP_PASSWORD)',
        DEFAULT_DATABASE = [AND5_corpDB], CHECK_POLICY = ON, CHECK_EXPIRATION = OFF;
ELSE
    ALTER LOGIN [corp_reporter] WITH PASSWORD = N'$(AND5_APP_PASSWORD)';
GO

USE [AND5_corpDB];
GO

IF NOT EXISTS (SELECT 1 FROM sys.database_principals WHERE name = N'corp_reporter')
    CREATE USER [corp_reporter] FOR LOGIN [corp_reporter];
GO

ALTER ROLE db_datareader ADD MEMBER [corp_reporter];
GO

PRINT N'Done: corp_reporter has read-only access to AND5_corpDB.';
GO
