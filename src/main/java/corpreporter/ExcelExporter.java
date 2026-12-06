package corpreporter;

import org.apache.poi.ss.usermodel.BorderStyle;
import org.apache.poi.ss.usermodel.Cell;
import org.apache.poi.ss.usermodel.CellStyle;
import org.apache.poi.ss.usermodel.DataValidation;
import org.apache.poi.ss.usermodel.DataValidationConstraint;
import org.apache.poi.ss.usermodel.DataValidationHelper;
import org.apache.poi.ss.usermodel.Font;
import org.apache.poi.ss.usermodel.IndexedColors;
import org.apache.poi.ss.usermodel.Name;
import org.apache.poi.ss.usermodel.Row;
import org.apache.poi.ss.usermodel.Sheet;
import org.apache.poi.ss.util.CellRangeAddressList;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.util.Collection;
import java.util.List;
import java.util.TreeSet;

/**
 * Writes an Excel file (.xlsx) with drop-down lists.
 *
 * Sheet 1: the rows (Orders). Some columns have a drop-down list.
 * Sheet 2, 3, ...: one sheet for each drop-down column. It holds the allowed values of that column.
 * A named range points to the values, and the data validation of the column uses the named range.
 * A value that is not in the list is refused (error style STOP).
 */
public final class ExcelExporter {

    private static final int COLUMN_WIDTH_CHARS = 20;

    private ExcelExporter() {
    }

    /** One drop-down column: the column of sheet 1, the name of the list sheet and the allowed values. */
    public static final class DropDown {
        final int column;
        final String listName;
        final Collection<String> values;

        public DropDown(int column, String listName, Collection<String> values) {
            this.column = column;
            this.listName = listName;
            this.values = values;
        }
    }

    /**
     * @param dataSheetName name of sheet 1
     * @param headers       column names of sheet 1
     * @param rows          rows of sheet 1
     * @param numericCols   column numbers (from 0) that are written as numbers
     * @param dropDowns     the columns with a drop-down list; each gets its own list sheet (sheet 2, 3, ...)
     */
    public static byte[] export(String dataSheetName, List<String> headers, List<String[]> rows,
                                int[] numericCols, List<DropDown> dropDowns) throws IOException {
        try (XSSFWorkbook workbook = new XSSFWorkbook()) {
            Font headerFont = workbook.createFont();
            headerFont.setBold(true);
            CellStyle headerStyle = workbook.createCellStyle();
            headerStyle.setBorderBottom(BorderStyle.THICK);
            headerStyle.setBottomBorderColor(IndexedColors.BLACK.getIndex());
            headerStyle.setFont(headerFont);

            // Sheet 1: the data
            Sheet dataSheet = workbook.createSheet(dataSheetName);
            Row headerRow = dataSheet.createRow(0);
            for (int c = 0; c < headers.size(); c++) {
                Cell cell = headerRow.createCell(c);
                cell.setCellStyle(headerStyle);
                cell.setCellValue(headers.get(c));
                dataSheet.setColumnWidth(c, COLUMN_WIDTH_CHARS * 256);
            }
            for (int r = 0; r < rows.size(); r++) {
                Row row = dataSheet.createRow(r + 1);
                String[] cells = rows.get(r);
                for (int c = 0; c < cells.length; c++) {
                    writeCell(row.createCell(c), cells[c], contains(numericCols, c));
                }
            }
            dataSheet.createFreezePane(0, 1);
            int lastRow = Math.max(rows.size(), 1);   // last row of the data validation (row 1 is the first data row)

            // Sheet 2, 3, ...: the values of the drop-down lists
            DataValidationHelper dvHelper = dataSheet.getDataValidationHelper();
            for (DropDown dd : dropDowns) {
                int col = dd.column;
                String listName = dd.listName;
                TreeSet<String> values = new TreeSet<String>();
                for (String v : dd.values) {
                    if (v != null && v.length() > 0) {
                        values.add(v);
                    }
                }
                Sheet listSheet = workbook.createSheet(listName);
                Row listHeader = listSheet.createRow(0);
                Cell listHeaderCell = listHeader.createCell(0);
                listHeaderCell.setCellStyle(headerStyle);
                listHeaderCell.setCellValue(listName);
                listSheet.setColumnWidth(0, COLUMN_WIDTH_CHARS * 256);
                int i = 1;
                for (String value : values) {
                    listSheet.createRow(i++).createCell(0).setCellValue(value);
                }

                // Named range for the values, then the validation of the column uses the name
                String rangeName = "LOV_" + listName.replaceAll("[^A-Za-z0-9_]", "_");
                Name name = workbook.createName();
                name.setNameName(rangeName);
                name.setRefersToFormula("'" + listName + "'!$A$2:$A$" + Math.max(i, 2));

                DataValidationConstraint constraint = dvHelper.createFormulaListConstraint(rangeName);
                CellRangeAddressList area = new CellRangeAddressList(1, lastRow, col, col);
                DataValidation validation = dvHelper.createValidation(constraint, area);
                validation.setSuppressDropDownArrow(true);   // POI: true = the arrow is shown
                validation.setShowErrorBox(true);
                validation.setErrorStyle(DataValidation.ErrorStyle.STOP);
                validation.createErrorBox("Incorrect", "Incorrect value. Choose a value from the list (sheet " + listName + ").");
                dataSheet.addValidationData(validation);
            }

            ByteArrayOutputStream out = new ByteArrayOutputStream();
            workbook.write(out);
            return out.toByteArray();
        }
    }

    private static void writeCell(Cell cell, String value, boolean numeric) {
        if (numeric) {
            try {
                cell.setCellValue(Double.parseDouble(value));
                return;
            } catch (NumberFormatException e) {
                // not a number: write as text
            }
        }
        cell.setCellValue(value);
    }

    private static boolean contains(int[] array, int value) {
        for (int v : array) {
            if (v == value) {
                return true;
            }
        }
        return false;
    }
}
