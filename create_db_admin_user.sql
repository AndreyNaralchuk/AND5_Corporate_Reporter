/*
  create_db_admin_user.sql
  Target: Microsoft SQL Server (T-SQL)
  Creates a login and a user with admin rights (db_owner) for one database.
  Change @DbName and @LoginName in the CONFIG block. Run as sysadmin.
  The password is NOT in this file. Set the environment variable AND5_ADMIN_PASSWORD before you run it:
      $env:AND5_ADMIN_PASSWORD = '<password>'
      sqlcmd -S localhost -E -b -i .\create_db_admin_user.sql
*/

SET NOCOUNT ON;

-- ===== CONFIG =====
DECLARE @DbName    sysname       = N'AND5_corpDB';          -- target database
DECLARE @LoginName sysname       = N'infodba';       -- new login and user name
DECLARE @Password  nvarchar(128) = N'$(AND5_ADMIN_PASSWORD)'; -- from the environment variable AND5_ADMIN_PASSWORD (sqlcmd replaces $(...)); not stored in this file
-- ==================

IF DB_ID(@DbName) IS NULL
BEGIN
    RAISERROR(N'Database %s does not exist.', 16, 1, @DbName);
    RETURN;
END

DECLARE @sql nvarchar(max);

-- 1. Server login
IF NOT EXISTS (SELECT 1 FROM sys.server_principals WHERE name = @LoginName)
BEGIN
    SET @sql = N'CREATE LOGIN ' + QUOTENAME(@LoginName)
             + N' WITH PASSWORD = ' + QUOTENAME(@Password, '''')
             + N', CHECK_POLICY = ON, CHECK_EXPIRATION = OFF;';
    EXEC (@sql);
END

-- 2. Database user + admin rights (db_owner = full control of this database)
SET @sql = N'USE ' + QUOTENAME(@DbName) + N';
IF NOT EXISTS (SELECT 1 FROM sys.database_principals WHERE name = ' + QUOTENAME(@LoginName, '''') + N')
    CREATE USER ' + QUOTENAME(@LoginName) + N' FOR LOGIN ' + QUOTENAME(@LoginName) + N';
ALTER ROLE db_owner ADD MEMBER ' + QUOTENAME(@LoginName) + N';';
EXEC (@sql);

PRINT N'Done: ' + @LoginName + N' is db_owner in ' + @DbName;

/*
  Optional: server-wide admin (all databases). Remove the comment marks to use.
  ALTER SERVER ROLE sysadmin ADD MEMBER [db_admin_user];
*/
