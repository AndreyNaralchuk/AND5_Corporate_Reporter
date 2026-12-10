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
        setTitle("Corporate Reporter");
        addStyles();
        setFavicon();

        WContainerWidget root = getRoot();

        // ---- Left: panel Filters ----
        WContainerWidget panel = new WContainerWidget();
        panel.setStyleClass("panel");
        root.addWidget(panel);

        WText brand = new WText("<span class=\"brandMark\">CR</span><span class=\"brandName\">Corporate Reporter</span>");
        brand.setStyleClass("brand");
        panel.addWidget(brand);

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

        WText heading = new WText("Corporate Reporter");
        heading.setStyleClass("heading");
        content.addWidget(heading);
        WText subtitle = new WText("Customers, products and orders");
        subtitle.setStyleClass("subtitle");
        content.addWidget(subtitle);

        WContainerWidget toolbar = new WContainerWidget();
        toolbar.setStyleClass("toolbar");
        content.addWidget(toolbar);

        for (final DatabaseActivities.DataSet ds : DatabaseActivities.DataSet.values()) {
            WPushButton b = new WPushButton(ds.title);
            b.setStyleClass("tabBtn");
            tabButtons[ds.ordinal()] = b;
            b.clicked().addListener(this, new Signal.Listener() {
                public void trigger() {
                    loadDataSet(ds);
                }
            });
            toolbar.addWidget(b);
        }
        exportButton.setStyleClass("exportBtn");
        exportButton.setMargin(new WLength(20), Side.Left);
        exportButton.clicked().addListener(this, new Signal.Listener() {
            public void trigger() {
                exportToExcel();
            }
        });
        toolbar.addWidget(exportButton);
        downloadAnchor.setStyleClass("downloadLink");
        downloadAnchor.setMargin(new WLength(14), Side.Left);
        downloadAnchor.setHidden(true);
        toolbar.addWidget(downloadAnchor);
        status.setStyleClass("status");
        content.addWidget(status);

        table.addStyleClass("dataTable");   // add: setStyleClass would remove the JWt classes Wt-itemview Wt-tableview
        table.setModel(model);
        table.setSortingEnabled(true);
        table.setRowHeight(new WLength(30));
        table.setHeaderHeight(new WLength(36));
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

    /**
     * Page design: one blue palette.
     * Side panel light blue (#D3E3FD) with dark blue text, accent blue (#0B57D0) for active items and the
     * main button, light content area, white table card with a dark blue header and striped rows.
     */
    private void addStyles() {
        final String navy = "#041E49";        // dark blue: text, headings
        final String panelBlue = "#D3E3FD";   // side panel, active tab, status chip
        final String primary = "#0B57D0";     // accent: active filter, Export button, links
        final String primaryDark = "#0842A0"; // hover of the accent, table header
        final String ink = "#1f2a3d";
        final String muted = "#5f6b7d";
        final String font = "'Segoe UI', system-ui, -apple-system, Roboto, Arial, sans-serif";

        // Page
        getStyleSheet().addRule("body", "margin:0; background-color:#f6f8fc; color:" + ink + "; font-family:" + font + ";");

        // Side panel
        getStyleSheet().addRule(".panel", "position:fixed; top:0; left:0; bottom:0; width:280px; overflow-y:auto;"
                + " background-color:" + panelBlue + "; color:" + navy + ";"
                + " box-shadow:1px 0 0 rgba(4,30,73,0.08);");
        getStyleSheet().addRule(".brand", "display:block; padding:22px 22px 18px; border-bottom:1px solid rgba(4,30,73,0.12);");
        getStyleSheet().addRule(".brandMark", "display:inline-block; background-color:" + primary + "; color:#ffffff;"
                + " font-weight:800; font-size:13px; letter-spacing:1px; padding:4px 8px; border-radius:4px; margin-right:10px;");
        getStyleSheet().addRule(".brandName", "color:" + navy + "; font-size:16px; font-weight:700; vertical-align:middle;");
        getStyleSheet().addRule(".panelTitle", "display:block; padding:18px 22px 4px; font-size:11px; font-weight:700;"
                + " letter-spacing:2px; text-transform:uppercase; color:" + primary + ";");
        getStyleSheet().addRule(".filterLabel", "display:block; color:" + navy + "; font-size:14px; font-weight:700;"
                + " padding:14px 22px 6px; cursor:default;");
        getStyleSheet().addRule(".filterLabel.bold", "color:" + primary + "; cursor:pointer; text-decoration:underline;");
        getStyleSheet().addRule(".filterLabel.bold:after", "content:'  \\2715'; font-size:11px;");
        getStyleSheet().addRule(".filterNameLabel", "display:block; color:#1f3a5f; font-size:13px; padding:5px 12px;"
                + " margin:1px 14px 1px 22px; border-radius:4px; cursor:pointer; transition:background-color .15s, color .15s;");
        getStyleSheet().addRule(".filterNameLabel:hover", "background-color:rgba(255,255,255,0.7); color:" + primary + ";");
        getStyleSheet().addRule(".servicesSection", "margin-top:8px; padding-bottom:16px; border-top:1px solid rgba(4,30,73,0.12);");
        getStyleSheet().addRule(".searchBox", "display:block; box-sizing:border-box; width:236px; margin:0 22px; padding:8px 10px;"
                + " background-color:#ffffff; color:" + ink + "; border:1px solid rgba(4,30,73,0.18);"
                + " border-radius:6px; font-size:13px; font-family:" + font + "; outline:none;");
        getStyleSheet().addRule(".searchBox:focus", "border-color:" + primary + "; box-shadow:0 0 0 2px rgba(11,87,208,0.2);");

        // Content area
        getStyleSheet().addRule(".content", "margin-left:280px; padding:26px 32px;");
        getStyleSheet().addRule(".heading", "display:block; color:" + navy + "; font-size:26px; font-weight:700; letter-spacing:-0.3px;");
        getStyleSheet().addRule(".subtitle", "display:block; color:" + muted + "; font-size:13px; margin:4px 0 20px;");
        getStyleSheet().addRule(".toolbar", "display:block; margin-bottom:12px;");

        // Buttons
        getStyleSheet().addRule("button.tabBtn", "font-family:" + font + "; font-size:13px; font-weight:600; color:" + navy + ";"
                + " background-color:#ffffff; border:1px solid #c4d3ee; border-radius:18px; padding:7px 18px; margin-right:6px;"
                + " cursor:pointer; transition:all .15s;");
        getStyleSheet().addRule("button.tabBtn:hover", "background-color:#eef3fd; border-color:" + primary + "; color:" + primary + ";");
        getStyleSheet().addRule("button.tabBtn[disabled]", "background-color:" + panelBlue + "; border-color:" + primary + "; color:" + navy + ";"
                + " font-weight:700; cursor:default;");
        getStyleSheet().addRule("button.exportBtn", "font-family:" + font + "; font-size:13px; font-weight:600; color:#ffffff;"
                + " background-color:" + primary + "; border:1px solid " + primary + "; border-radius:18px; padding:7px 18px;"
                + " cursor:pointer; box-shadow:0 1px 3px rgba(11,87,208,0.35); transition:all .15s;");
        getStyleSheet().addRule("button.exportBtn:hover", "background-color:" + primaryDark + "; border-color:" + primaryDark + ";"
                + " box-shadow:0 2px 6px rgba(11,87,208,0.4);");
        getStyleSheet().addRule("button.exportBtn[disabled]", "opacity:0.45; cursor:default; box-shadow:none;");
        getStyleSheet().addRule("a.downloadLink", "color:" + primary + "; font-size:13px; font-weight:600; text-decoration:none;"
                + " border-bottom:2px solid " + primary + "; padding-bottom:1px;");

        // Status line
        getStyleSheet().addRule(".status", "display:inline-block; color:" + navy + "; background-color:" + panelBlue + "; font-size:12px;"
                + " font-weight:600; padding:4px 12px; border-radius:12px; margin:4px 0 14px;");

        // Table card
        getStyleSheet().addRule(".dataTable", "background:linear-gradient(180deg," + primaryDark + " 0px," + primaryDark + " 36px,#ffffff 36px);"
                + " border-radius:8px; overflow:hidden;"
                + " box-shadow:0 1px 3px rgba(4,30,73,0.12), 0 4px 12px rgba(4,30,73,0.06); font-size:13px; color:" + ink + ";");
        getStyleSheet().addRule(".Wt-itemview.dataTable .Wt-headerdiv, .Wt-itemview.dataTable .Wt-headerdiv .Wt-tv-rowc,"
                + " .Wt-itemview.dataTable th", "background-color:" + primaryDark + " !important;");
        getStyleSheet().addRule(".Wt-itemview.dataTable .Wt-header .Wt-label", "color:#ffffff; font-family:" + font + "; font-size:12px; font-weight:600;"
                + " letter-spacing:0.3px; line-height:36px;");
        getStyleSheet().addRule(".Wt-itemview.dataTable .Wt-tv-sh", "filter:invert(1); opacity:0.7; padding-bottom:0; margin-top:4px;");
        getStyleSheet().addRule(".Wt-itemview.dataTable .Wt-tv-rh:hover", "background-color:" + panelBlue + ";");
        getStyleSheet().addRule("body.Wt-ltr .Wt-tableview.dataTable .Wt-tv-br", "border-right:1px solid rgba(255,255,255,0.12);");
        getStyleSheet().addRule(".Wt-tableview.dataTable .Wt-tv-contents", "background-image:repeating-linear-gradient(180deg,"
                + " #ffffff 0px, #ffffff 30px, #f3f7fe 30px, #f3f7fe 60px) !important;");
        getStyleSheet().addRule("body.Wt-ltr .Wt-tableview.dataTable .Wt-tv-contents .Wt-tv-c", "padding:0 8px;"
                + " border-right:none; border-bottom:1px solid #edf0f5; box-sizing:border-box;");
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
            String fileName = "Orders_" + new java.text.SimpleDateFormat("yyyy-MM-dd_HHmm").format(new java.util.Date()) + ".xlsx";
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
