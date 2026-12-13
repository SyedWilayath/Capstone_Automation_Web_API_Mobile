package utils;

import org.apache.poi.ss.usermodel.*;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;

import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.util.*;

/**
 * Utility class for reading/writing Excel files using Apache POI.
 * Supports .xlsx format (XSSFWorkbook).
 */
public class ExcelUtils {
    private Workbook workbook;
    private String filePath;

    /**
     * Create ExcelUtils by loading an existing file.
     *
     * @param filePath path to the Excel file
     */
    public ExcelUtils(String filePath) {
        this.filePath = filePath;
        loadWorkbook();
    }

    /**
     * Create ExcelUtils with a new workbook.
     */
    public ExcelUtils() {
        this.workbook = new XSSFWorkbook();
    }

    /**
     * Load workbook from file.
     */
    private void loadWorkbook() {
        try (InputStream input = new FileInputStream(filePath)) {
            this.workbook = new XSSFWorkbook(input);
        } catch (IOException e) {
            throw new RuntimeException("Failed to load Excel file: " + filePath, e);
        }
    }

    /**
     * Get the number of rows in a sheet (excluding header).
     *
     * @param sheetName name of the sheet
     * @return number of data rows
     */
    public int getRowCount(String sheetName) {
        Sheet sheet = workbook.getSheet(sheetName);
        if (sheet == null) {
            throw new IllegalArgumentException("Sheet not found: " + sheetName);
        }
        return sheet.getPhysicalNumberOfRows() - 1; // Exclude header row
    }

    /**
     * Get the number of columns in a sheet (based on header row).
     *
     * @param sheetName name of the sheet
     * @return number of columns
     */
    public int getColumnCount(String sheetName) {
        Sheet sheet = workbook.getSheet(sheetName);
        if (sheet == null) {
            throw new IllegalArgumentException("Sheet not found: " + sheetName);
        }
        Row headerRow = sheet.getRow(0);
        return headerRow != null ? headerRow.getPhysicalNumberOfCells() : 0;
    }

    /**
     * Get cell data as String by sheet name, row index, and column index.
     *
     * @param sheetName name of the sheet
     * @param rowNum row index (0-based, excluding header)
     * @param colNum column index (0-based)
     * @return cell value as String
     */
    public String getData(String sheetName, int rowNum, int colNum) {
        Sheet sheet = workbook.getSheet(sheetName);
        if (sheet == null) {
            throw new IllegalArgumentException("Sheet not found: " + sheetName);
        }
        Row row = sheet.getRow(rowNum + 1); // +1 for header row
        if (row == null) {
            return "";
        }
        Cell cell = row.getCell(colNum);
        return getCellValueAsString(cell);
    }

    /**
     * Get cell data as String by sheet name, row index, and column name.
     *
     * @param sheetName name of the sheet
     * @param rowNum row index (0-based, excluding header)
     * @param colName column name (header)
     * @return cell value as String
     */
    public String getData(String sheetName, int rowNum, String colName) {
        int colIndex = getColumnIndex(sheetName, colName);
        if (colIndex == -1) {
            throw new IllegalArgumentException("Column not found: " + colName);
        }
        return getData(sheetName, rowNum, colIndex);
    }

    /**
     * Get entire row data as Map with column names as keys.
     *
     * @param sheetName name of the sheet
     * @param rowNum row index (0-based, excluding header)
     * @return Map of column name to cell value
     */
    public Map<String, String> getRowData(String sheetName, int rowNum) {
        Sheet sheet = workbook.getSheet(sheetName);
        if (sheet == null) {
            throw new IllegalArgumentException("Sheet not found: " + sheetName);
        }

        Row headerRow = sheet.getRow(0);
        Row dataRow = sheet.getRow(rowNum + 1);
        if (dataRow == null) {
            return Collections.emptyMap();
        }

        Map<String, String> rowData = new LinkedHashMap<>();
        for (int i = 0; i < headerRow.getPhysicalNumberOfCells(); i++) {
            Cell headerCell = headerRow.getCell(i);
            Cell dataCell = dataRow.getCell(i);
            String key = getCellValueAsString(headerCell);
            String value = getCellValueAsString(dataCell);
            rowData.put(key, value);
        }
        return rowData;
    }

    /**
     * Get all data from a sheet as List of Maps.
     *
     * @param sheetName name of the sheet
     * @return List of Maps, each Map represents a row
     */
    public List<Map<String, String>> getAllData(String sheetName) {
        Sheet sheet = workbook.getSheet(sheetName);
        if (sheet == null) {
            throw new IllegalArgumentException("Sheet not found: " + sheetName);
        }

        List<Map<String, String>> allData = new ArrayList<>();
        Row headerRow = sheet.getRow(0);
        if (headerRow == null) {
            return allData;
        }

        int rowCount = sheet.getPhysicalNumberOfRows();
        for (int i = 1; i < rowCount; i++) { // Start from 1 to skip header
            Row dataRow = sheet.getRow(i);
            if (dataRow == null) continue;

            Map<String, String> rowData = new LinkedHashMap<>();
            for (int j = 0; j < headerRow.getPhysicalNumberOfCells(); j++) {
                Cell headerCell = headerRow.getCell(j);
                Cell dataCell = dataRow.getCell(j);
                String key = getCellValueAsString(headerCell);
                String value = getCellValueAsString(dataCell);
                rowData.put(key, value);
            }
            allData.add(rowData);
        }
        return allData;
    }

    /**
     * Get all sheet names in the workbook.
     *
     * @return List of sheet names
     */
    public List<String> getSheetNames() {
        List<String> names = new ArrayList<>();
        for (int i = 0; i < workbook.getNumberOfSheets(); i++) {
            names.add(workbook.getSheetName(i));
        }
        return names;
    }

    /**
     * Get column index by column name (header).
     *
     * @param sheetName name of the sheet
     * @param colName column name to find
     * @return column index (0-based), or -1 if not found
     */
    public int getColumnIndex(String sheetName, String colName) {
        Sheet sheet = workbook.getSheet(sheetName);
        if (sheet == null) {
            throw new IllegalArgumentException("Sheet not found: " + sheetName);
        }
        Row headerRow = sheet.getRow(0);
        if (headerRow == null) {
            return -1;
        }
        for (int i = 0; i < headerRow.getPhysicalNumberOfCells(); i++) {
            Cell cell = headerRow.getCell(i);
            if (getCellValueAsString(cell).equalsIgnoreCase(colName.trim())) {
                return i;
            }
        }
        return -1;
    }

    /**
     * Write data to a cell.
     *
     * @param sheetName name of the sheet
     * @param rowNum row index (0-based, excluding header)
     * @param colNum column index (0-based)
     * @param value value to write
     */
    public void setData(String sheetName, int rowNum, int colNum, String value) {
        Sheet sheet = workbook.getSheet(sheetName);
        if (sheet == null) {
            sheet = workbook.createSheet(sheetName);
        }

        Row row = sheet.getRow(rowNum + 1);
        if (row == null) {
            row = sheet.createRow(rowNum + 1);
        }

        Cell cell = row.getCell(colNum);
        if (cell == null) {
            cell = row.createCell(colNum);
        }
        cell.setCellValue(value);
    }

    /**
     * Save workbook to the original file path.
     */
    public void save() {
        saveAs(filePath);
    }

    /**
     * Save workbook to a new file path.
     *
     * @param newFilePath path to save the file
     */
    public void saveAs(String newFilePath) {
        try (FileOutputStream output = new FileOutputStream(newFilePath)) {
            workbook.write(output);
        } catch (IOException e) {
            throw new RuntimeException("Failed to save Excel file: " + newFilePath, e);
        }
    }

    /**
     * Close the workbook and release resources.
     */
    public void close() {
        try {
            if (workbook != null) {
                workbook.close();
            }
        } catch (IOException e) {
            throw new RuntimeException("Failed to close workbook", e);
        }
    }

    /**
     * Get cell value as String, handling different cell types.
     */
    private String getCellValueAsString(Cell cell) {
        if (cell == null) {
            return "";
        }
        return switch (cell.getCellType()) {
            case STRING -> cell.getStringCellValue();
            case NUMERIC -> {
                if (DateUtil.isCellDateFormatted(cell)) {
                    yield cell.getDateCellValue().toString();
                } else {
                    // Handle numeric values - avoid scientific notation
                    double value = cell.getNumericCellValue();
                    if (value == (long) value) {
                        yield String.valueOf((long) value);
                    } else {
                        yield String.valueOf(value);
                    }
                }
            }
            case BOOLEAN -> String.valueOf(cell.getBooleanCellValue());
            case FORMULA -> cell.getCellFormula();
            case BLANK -> "";
            case ERROR -> "#ERROR";
            default -> "";
        };
    }

    /**
     * Create a new sheet.
     *
     * @param sheetName name of the new sheet
     */
    public void createSheet(String sheetName) {
        if (workbook.getSheet(sheetName) == null) {
            workbook.createSheet(sheetName);
        }
    }

    /**
     * Write headers to a sheet.
     *
     * @param sheetName name of the sheet
     * @param headers List of header strings
     */
    public void writeHeaders(String sheetName, List<String> headers) {
        Sheet sheet = workbook.getSheet(sheetName);
        if (sheet == null) {
            sheet = workbook.createSheet(sheetName);
        }

        Row headerRow = sheet.getRow(0);
        if (headerRow == null) {
            headerRow = sheet.createRow(0);
        }

        for (int i = 0; i < headers.size(); i++) {
            Cell cell = headerRow.createCell(i);
            cell.setCellValue(headers.get(i));
        }
    }

    /**
     * Write multiple rows of data.
     *
     * @param sheetName name of the sheet
     * @param data List of Maps (each Map is a row)
     */
    public void writeData(String sheetName, List<Map<String, String>> data) {
        Sheet sheet = workbook.getSheet(sheetName);
        if (sheet == null) {
            throw new IllegalArgumentException("Sheet not found: " + sheetName);
        }

        Row headerRow = sheet.getRow(0);
        if (headerRow == null) {
            throw new IllegalStateException("Headers not found. Write headers first.");
        }

        // Build column index map
        Map<String, Integer> colIndexMap = new HashMap<>();
        for (int i = 0; i < headerRow.getPhysicalNumberOfCells(); i++) {
            Cell cell = headerRow.getCell(i);
            colIndexMap.put(getCellValueAsString(cell), i);
        }

        int startRow = sheet.getPhysicalNumberOfRows();
        for (int i = 0; i < data.size(); i++) {
            Row row = sheet.createRow(startRow + i);
            Map<String, String> rowData = data.get(i);

            for (Map.Entry<String, String> entry : rowData.entrySet()) {
                Integer colIndex = colIndexMap.get(entry.getKey());
                if (colIndex != null) {
                    Cell cell = row.createCell(colIndex);
                    cell.setCellValue(entry.getValue());
                }
            }
        }
    }
}