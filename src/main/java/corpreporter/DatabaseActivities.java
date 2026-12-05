package corpreporter;

import java.io.FileInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.ResultSetMetaData;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;
import java.util.Properties;

/** Reads the three tables of AND5_corpDB over JDBC. Read only. */
public class DatabaseActivities {

    /** The three data sets the web page can show. */
    public enum DataSet {
        CUSTOMERS("Customers", 5, 6,   // filters: Country, City
            "SELECT TOP (1000) customer_id AS [ID], company_name AS [Company], contact_name AS [Contact], "
          + "email AS [E-mail], phone AS [Phone], country AS [Country], city AS [City], "
          + "CONVERT(varchar(19), created_at, 120) AS [Created] "
          + "FROM dbo.customer "
          + "WHERE CONCAT_WS(' ', company_name, contact_name, email, phone, country, city) LIKE ? "
          + "ORDER BY customer_id"),
        PRODUCTS("Products", 3, 6,     // filters: Category, Active
            "SELECT TOP (1000) product_id AS [ID], sku AS [SKU], product_name AS [Product], category AS [Category], "
          + "unit_price AS [Unit price], stock_quantity AS [In stock], "
          + "CASE WHEN is_active = 1 THEN 'Yes' ELSE 'No' END AS [Active] "
          + "FROM dbo.product "
          + "WHERE CONCAT_WS(' ', sku, product_name, category) LIKE ? "
          + "ORDER BY product_id"),
        ORDERS("Orders", 8, 3,         // filters: Status, Country
            "SELECT TOP (1000) o.order_id AS [ID], o.order_number AS [Order], c.company_name AS [Customer], "
          + "c.country AS [Country], p.product_name AS [Product], o.quantity AS [Qty], "
          + "o.unit_price AS [Unit price], o.total_amount AS [Total], o.status AS [Status], "
          + "CONVERT(varchar(10), o.order_date, 120) AS [Date] "
          + "FROM dbo.[order] o "
          + "JOIN dbo.customer c ON c.customer_id = o.customer_id "
          + "JOIN dbo.product p ON p.product_id = o.product_id "
          + "WHERE CONCAT_WS(' ', o.order_number, c.company_name, c.country, p.product_name, o.status) LIKE ? "
          + "ORDER BY o.order_id");

        public final String title;
        /** Column numbers (from 0) of the two filter lists on the left of the page. */
        public final int filterA;
        public final int filterB;
        final String sql;

        DataSet(String title, int filterA, int filterB, String sql) {
            this.title = title;
            this.filterA = filterA;
            this.filterB = filterB;
            this.sql = sql;
        }
    }

    /** Result of one query: column names and rows as text. */
    public static class Result {
        public final List<String> headers = new ArrayList<String>();
        public final List<String[]> rows = new ArrayList<String[]>();
    }

    private final Properties properties = new Properties();

    public DatabaseActivities() {
        try (InputStream in = DatabaseActivities.class.getClassLoader().getResourceAsStream("corpreporter.properties")) {
            if (in == null) {
                throw new IOException("corpreporter.properties not found in classpath");
            }
            properties.load(in);
        } catch (IOException e) {
            Lu.e(e);
        }

        // The password is not in the WAR. Order: 1. file named in AND5_CORPREPORTER_CONFIG, 2. AND5_CORPDB_PASSWORD.
        String externalFile = System.getenv("AND5_CORPREPORTER_CONFIG");
        if (externalFile != null && !externalFile.trim().isEmpty()) {
            try (InputStream in = new FileInputStream(externalFile.trim())) {
                properties.load(in);
            } catch (IOException e) {
                Lu.log("Config file from AND5_CORPREPORTER_CONFIG cannot be read: " + externalFile.trim());
            }
        }
        String envPassword = System.getenv("AND5_CORPDB_PASSWORD");
        if (envPassword != null && !envPassword.isEmpty()) {
            properties.setProperty("dbpassword", envPassword);
        }
    }

    private Connection connect() throws SQLException {
        String password = properties.getProperty("dbpassword");
        if (password == null || password.isEmpty()) {
            throw new SQLException("The database password is not set. Set AND5_CORPDB_PASSWORD or AND5_CORPREPORTER_CONFIG (see README, section Configuration).");
        }
        String url = "jdbc:sqlserver://" + properties.getProperty("servername", "localhost")
                + ":" + properties.getProperty("port", "1433")
                + ";databaseName=" + properties.getProperty("dbname", "AND5_corpDB")
                + ";encrypt=true;trustServerCertificate=true;";
        try {
            Class.forName("com.microsoft.sqlserver.jdbc.SQLServerDriver");
        } catch (ClassNotFoundException e) {
            throw new SQLException("JDBC driver not found", e);
        }
        return DriverManager.getConnection(url, properties.getProperty("dbuser"), password);
    }

    /** Returns rows of the data set. The filter is searched in the text columns. Empty filter = all rows. */
    public Result query(DataSet dataSet, String filter) throws SQLException {
        Result result = new Result();
        String like = "%" + (filter == null ? "" : filter.trim()) + "%";
        try (Connection conn = connect();
             PreparedStatement ps = conn.prepareStatement(dataSet.sql)) {
            ps.setString(1, like);
            try (ResultSet rs = ps.executeQuery()) {
                ResultSetMetaData md = rs.getMetaData();
                int cols = md.getColumnCount();
                for (int i = 1; i <= cols; i++) {
                    result.headers.add(md.getColumnLabel(i));
                }
                while (rs.next()) {
                    String[] row = new String[cols];
                    for (int i = 1; i <= cols; i++) {
                        String v = rs.getString(i);
                        row[i - 1] = v == null ? "" : v;
                    }
                    result.rows.add(row);
                }
            }
        }
        Lu.log("DatabaseActivities.query " + dataSet.title + " filter='" + filter + "' rows=" + result.rows.size());
        return result;
    }
}
