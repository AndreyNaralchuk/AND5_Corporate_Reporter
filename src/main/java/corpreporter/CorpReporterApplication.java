package corpreporter;

import eu.webtoolkit.jwt.AnchorTarget;
import eu.webtoolkit.jwt.Side;
import eu.webtoolkit.jwt.Signal;
import eu.webtoolkit.jwt.TextFormat;
import eu.webtoolkit.jwt.WAnchor;
import eu.webtoolkit.jwt.WApplication;
import eu.webtoolkit.jwt.WBreak;
import eu.webtoolkit.jwt.WContainerWidget;
import eu.webtoolkit.jwt.WEnvironment;
import eu.webtoolkit.jwt.WLength;
import eu.webtoolkit.jwt.WLineEdit;
import eu.webtoolkit.jwt.WLink;
import eu.webtoolkit.jwt.WPushButton;
import eu.webtoolkit.jwt.WStandardItem;
import eu.webtoolkit.jwt.WStandardItemModel;
import eu.webtoolkit.jwt.WTableView;
import eu.webtoolkit.jwt.WText;

import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;
import java.util.TreeSet;

/**
 * One browser session.
 * Left: panel "Filters" (Search and two lists of values). Right: three buttons (Customers, Products, Orders)
 * and the table.
 *
 * Filter logic:
 * - All rows of the data set are read once. The filters work on these rows.
 * - Search: text in any column, case does not matter, works on each key.
 * - Each filter list shows only the values that exist in the rows which pass the OTHER filters.
 * - A click on a value selects it. Then only this value stays in the list.
 * - A click on a bold title (Search or a filter) clears this filter.
 */
public class CorpReporterApplication extends WApplication {

    private final WLineEdit searchEdit = new WLineEdit();
    private final WText searchTitle = new WText("Search");
    private final WText titleA = new WText();
    private final WText titleB = new WText();
    private final WContainerWidget listA = new WContainerWidget();
    private final WContainerWidget listB = new WContainerWidget();
    private final WText status = new WText();
    private final WTableView table = new WTableView();
    private final WStandardItemModel model = new WStandardItemModel(table);
    private final WPushButton[] tabButtons = new WPushButton[DatabaseActivities.DataSet.values().length];

    private DatabaseActivities.DataSet current = DatabaseActivities.DataSet.ORDERS;
    private DatabaseActivities.Result data = new DatabaseActivities.Result();
    private String searchTerm = "";
    private String selectedA = "";
    private String selectedB = "";
    private String error = "";
    private List<String[]> shownRows = new ArrayList<String[]>();   // rows that pass the filters now

    // Export to Excel (only for Orders)
    private static final int[] ORDERS_NUMERIC_COLUMNS = {0, 5, 6, 7};   // ID, Qty, Unit price, Total
    private static final int ORDERS_CUSTOMER_COLUMN = 2;
    private static final int ORDERS_PRODUCT_COLUMN = 4;
    private final WPushButton exportButton = new WPushButton("Export to Excel");
    private final WAnchor downloadAnchor = new WAnchor();

    public CorpReporterApplication(WEnvironment env) {
        super(env);
        setTitle("AND5 Corporate Reporter");
        addStyles();
        setFavicon();

        WContainerWidget root = getRoot();

        // ---- Left: panel Filters ----
        WContainerWidget panel = new WContainerWidget();
        panel.setStyleClass("panel");
        root.addWidget(panel);

        WText panelTitle = new WText("Filters");
        panelTitle.setStyleClass("panelTitle");
        panel.addWidget(panelTitle);

        searchTitle.setTextFormat(TextFormat.PlainText);
        searchTitle.clicked().addListener(this, new Signal.Listener() {
            public void trigger() {
                searchTerm = "";
                searchEdit.setText("");
                rerender();
            }
        });
        panel.addWidget(searchTitle);
        panel.addWidget(new WBreak());

        searchEdit.setStyleClass("searchBox");
        searchEdit.keyWentUp().addListener(this, new Signal.Listener() {
            public void trigger() {
                searchTerm = searchEdit.getText().trim();
                rerender();
            }
        });
        panel.addWidget(searchEdit);

        titleA.setTextFormat(TextFormat.PlainText);
        titleA.clicked().addListener(this, new Signal.Listener() {
            public void trigger() {
                selectedA = "";
                rerender();
            }
        });
        panel.addWidget(titleA);
        panel.addWidget(listA);

        WContainerWidget section = new WContainerWidget();
        section.setStyleClass("servicesSection");
        titleB.setTextFormat(TextFormat.PlainText);
        titleB.clicked().addListener(this, new Signal.Listener() {
            public void trigger() {
                selectedB = "";
                rerender();
            }
        });
        section.addWidget(titleB);
        section.addWidget(listB);
        panel.addWidget(section);

        // ---- Right: buttons, status, table ----
        WContainerWidget content = new WContainerWidget();
        content.setStyleClass("content");
        root.addWidget(content);

        WText heading = new WText("AND5 Corporate Reporter");
        heading.setStyleClass("heading");
        content.addWidget(heading);
        content.addWidget(new WBreak());

        for (final DatabaseActivities.DataSet ds : DatabaseActivities.DataSet.values()) {
            WPushButton b = new WPushButton(ds.title);
            tabButtons[ds.ordinal()] = b;
            b.clicked().addListener(this, new Signal.Listener() {
                public void trigger() {
                    loadDataSet(ds);
                }
            });
            content.addWidget(b);
        }
        exportButton.setMargin(new WLength(20), Side.Left);
        exportButton.clicked().addListener(this, new Signal.Listener() {
            public void trigger() {
                exportToExcel();
            }
        });
        content.addWidget(exportButton);
        downloadAnchor.setMargin(new WLength(10), Side.Left);
        downloadAnchor.setHidden(true);
        content.addWidget(downloadAnchor);
        content.addWidget(new WBreak());
        status.setStyleClass("status");
        content.addWidget(status);
        content.addWidget(new WBreak());

        table.setModel(model);
        table.setSortingEnabled(true);
        table.setWidth(new WLength(100, WLength.Unit.Percentage));   // from the panel Filters to the right edge
        table.setHeight(new WLength(680));
        content.addWidget(table);

        loadDataSet(DatabaseActivities.DataSet.ORDERS);
    }

    /** Icon of the browser tab. JWt 3.2.0 has no favicon method, so the link tag is set with JavaScript. */
    private void setFavicon() {
        String url = new IconResource().generateUrl();
        doJavaScript("(function(){"
                + "var old=document.querySelectorAll('link[rel~=\"icon\"]');"
                + "for(var i=0;i<old.length;i++){old[i].parentNode.removeChild(old[i]);}"
                + "var l=document.createElement('link');l.rel='icon';l.type='image/png';l.href='" + url + "';"
                + "document.getElementsByTagName('head')[0].appendChild(l);"
                + "})();");
    }

    /** Styles of the Filters panel. */
    private void addStyles() {
        getStyleSheet().addRule("body", "font-family: Arial, Helvetica, sans-serif;");
        getStyleSheet().addRule(".panel", "background-color:#eee; color:#000; width:320px; float:left; min-height:640px;");
        getStyleSheet().addRule(".panelTitle", "display:block; background-color:#d7d7cd; font-size:19px; height:27px; padding:0 10px; line-height:24px;");
        getStyleSheet().addRule(".filterLabel", "color:#006487; display:block; font-size:16px; padding-top:12px; padding-bottom:4px; margin-left:10px; cursor:default;");
        getStyleSheet().addRule(".filterLabel.bold", "font-weight:700; cursor:pointer;");
        getStyleSheet().addRule(".filterNameLabel", "color:#006487; display:block; font-size:13px; margin-top:4px; margin-bottom:4px; margin-left:20px; cursor:pointer;");
        getStyleSheet().addRule(".servicesSection", "background-color:#F7F7F7; margin-top:8px; padding-bottom:8px;");
        getStyleSheet().addRule(".searchBox", "margin-left:20px; width:260px;");
        getStyleSheet().addRule(".content", "margin-left:340px; padding-top:6px;");
        getStyleSheet().addRule(".heading", "color:#006487; font-size:21px; display:block; padding:6px 0 10px;");
        getStyleSheet().addRule(".status", "display:block; color:#006487; margin:10px 0 6px;");
    }

    /** Reads all rows of a data set and clears the filters. */
    private void loadDataSet(DatabaseActivities.DataSet ds) {
        current = ds;
        selectedA = "";
        selectedB = "";
        searchTerm = "";
        searchEdit.setText("");
        error = "";
        data = new DatabaseActivities.Result();
        try {
            data = new DatabaseActivities().query(ds, "");
        } catch (SQLException e) {
            Lu.e(e);
            error = "Database error: " + e.getMessage();
        }
        rerender();
    }

    private boolean matchesSearch(String[] row) {
        if (searchTerm.length() == 0) {
            return true;
        }
        StringBuilder sb = new StringBuilder();
        for (String cell : row) {
            sb.append(cell).append('\n');
        }
        return sb.toString().toLowerCase().contains(searchTerm.toLowerCase());
    }

    private static boolean matchesValue(String[] row, int col, String selected) {
        return selected.length() == 0 || row[col].equals(selected);
    }

    /** Rebuilds the two filter lists and the table from the rows that pass the filters. */
    private void rerender() {
        for (int i = 0; i < tabButtons.length; i++) {
            tabButtons[i].setDisabled(i == current.ordinal());
        }

        final int colA = current.filterA;
        final int colB = current.filterB;

        // Titles: bold while the filter is used. A click on a bold title clears it.
        searchTitle.setStyleClass(searchTerm.length() > 0 ? "filterLabel bold" : "filterLabel");
        titleA.setText(data.headers.size() > colA ? data.headers.get(colA) : "");
        titleB.setText(data.headers.size() > colB ? data.headers.get(colB) : "");
        titleA.setStyleClass(selectedA.length() > 0 ? "filterLabel bold" : "filterLabel");
        titleB.setStyleClass(selectedB.length() > 0 ? "filterLabel bold" : "filterLabel");

        // Each list is built from the rows that pass the other filters.
        List<String[]> found = new ArrayList<String[]>();
        for (String[] row : data.rows) {
            if (matchesSearch(row)) {
                found.add(row);
            }
        }
        TreeSet<String> valuesA = new TreeSet<String>();
        TreeSet<String> valuesB = new TreeSet<String>();
        List<String[]> shown = new ArrayList<String[]>();
        for (String[] row : found) {
            boolean okA = matchesValue(row, colA, selectedA);
            boolean okB = matchesValue(row, colB, selectedB);
            if (okB) {
                valuesA.add(row[colA]);
            }
            if (okA) {
                valuesB.add(row[colB]);
            }
            if (okA && okB) {
                shown.add(row);
            }
        }
        fillList(listA, valuesA, selectedA, true);
        fillList(listB, valuesB, selectedB, false);
        shownRows = shown;

        // The export button is only for Orders. An old download link is hidden: the filters changed.
        exportButton.setHidden(current != DatabaseActivities.DataSet.ORDERS);
        exportButton.setDisabled(shown.isEmpty());
        downloadAnchor.setHidden(true);

        // Table
        model.clear();
        for (int r = 0; r < shown.size(); r++) {
            String[] cells = shown.get(r);
            for (int c = 0; c < cells.length; c++) {
                WStandardItem item = new WStandardItem();
                item.setText(cells[c]);
                model.setItem(r, c, item);
            }
        }
        for (int c = 0; c < data.headers.size(); c++) {
            model.setHeaderData(c, data.headers.get(c));
            table.setColumnWidth(c, new WLength(columnWidth(data.headers.get(c))));
        }

        if (error.length() > 0) {
            status.setText(error);
        } else if (data.rows.isEmpty()) {
            status.setText(current.title + ": no rows.");
        } else if (shown.isEmpty()) {
            status.setText(current.title + ": nothing found.");
        } else {
            status.setText(current.title + ": " + shown.size() + " of " + data.rows.size() + " row(s)");
        }
    }

    /** Width of a table column in pixels, by the name of the column. Chosen so that a table fits a 1400 px window. */
    private static int columnWidth(String header) {
        switch (header) {
            case "ID":         return 45;
            case "Qty":        return 50;
            case "Active":     return 60;
            case "In stock":   return 70;
            case "Unit price": return 80;
            case "Status":
            case "Total":
            case "Date":       return 90;
            case "Country":
            case "City":
            case "Category":   return 100;
            case "Order":      return 110;
            case "SKU":        return 110;
            case "Phone":      return 120;
            case "Contact":    return 130;
            case "Created":    return 140;
            case "Customer":   return 170;
            case "Company":    return 190;
            case "Product":    return 200;
            case "E-mail":     return 230;
            default:           return 120;
        }
    }

    /**
     * Makes an Excel file of the orders that are shown now (all filters applied).
     * Sheet 1 has the orders. Status, Country, Customer and Product are drop-down lists;
     * their values are on sheets 2 to 5. Status and Country come from the orders; Customer and Product
     * come from the tables customer and product, so the lists hold all customers and all products.
     * Then the link "Download" appears.
     */
    private void exportToExcel() {
        try {
            DatabaseActivities db = new DatabaseActivities();
            List<String> customers = new ArrayList<String>();
            for (String[] row : db.query(DatabaseActivities.DataSet.CUSTOMERS, "").rows) {
                customers.add(row[1]);   // Company
            }
            List<String> products = new ArrayList<String>();
            for (String[] row : db.query(DatabaseActivities.DataSet.PRODUCTS, "").rows) {
                products.add(row[2]);    // Product
            }
            List<String> statuses = new ArrayList<String>();
            List<String> countries = new ArrayList<String>();
            for (String[] row : data.rows) {
                statuses.add(row[current.filterA]);
                countries.add(row[current.filterB]);
            }
            List<ExcelExporter.DropDown> dropDowns = new ArrayList<ExcelExporter.DropDown>();
            dropDowns.add(new ExcelExporter.DropDown(current.filterA, data.headers.get(current.filterA), statuses));    // Status
            dropDowns.add(new ExcelExporter.DropDown(current.filterB, data.headers.get(current.filterB), countries));   // Country
            dropDowns.add(new ExcelExporter.DropDown(ORDERS_CUSTOMER_COLUMN, data.headers.get(ORDERS_CUSTOMER_COLUMN), customers));
            dropDowns.add(new ExcelExporter.DropDown(ORDERS_PRODUCT_COLUMN, data.headers.get(ORDERS_PRODUCT_COLUMN), products));

            byte[] bytes = ExcelExporter.export(current.title, data.headers, shownRows, ORDERS_NUMERIC_COLUMNS, dropDowns);
            String fileName = "AND5_Orders_" + new java.text.SimpleDateFormat("yyyy-MM-dd_HHmm").format(new java.util.Date()) + ".xlsx";
            XlsxResource resource = new XlsxResource(bytes);
            resource.suggestFileName(fileName);
            downloadAnchor.setLink(new WLink(resource));
            downloadAnchor.setText("Download " + fileName + " (" + shownRows.size() + " orders)");
            downloadAnchor.setTarget(AnchorTarget.TargetThisWindow);
            downloadAnchor.setHidden(false);
            Lu.log("CorpReporterApplication.exportToExcel rows=" + shownRows.size() + " bytes=" + bytes.length);
        } catch (Exception e) {
            Lu.e(e);
            status.setText("Export error: " + e.getMessage());
        }
    }

    private void fillList(WContainerWidget list, TreeSet<String> values, String selected, final boolean isA) {
        list.clear();
        for (final String value : values) {
            // A selected filter shows only its own value.
            if (selected.length() > 0 && !value.equals(selected)) {
                continue;
            }
            WText item = new WText(value.length() == 0 ? "(empty)" : value);
            item.setTextFormat(TextFormat.PlainText);
            item.setStyleClass("filterNameLabel");
            item.clicked().addListener(this, new Signal.Listener() {
                public void trigger() {
                    if (isA) {
                        selectedA = value;
                    } else {
                        selectedB = value;
                    }
                    rerender();
                }
            });
            list.addWidget(item);
        }
    }
}
