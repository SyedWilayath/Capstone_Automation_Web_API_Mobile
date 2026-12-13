package utils;

import com.opencsv.CSVParser;
import com.opencsv.CSVParserBuilder;
import com.opencsv.CSVReader;
import com.opencsv.CSVReaderBuilder;
import com.opencsv.CSVWriter;
import com.opencsv.CSVWriterBuilder;
import com.opencsv.exceptions.CsvException;

import java.io.FileReader;
import java.io.FileWriter;
import java.io.IOException;
import java.io.Reader;
import java.io.Writer;
import java.util.*;

/**
 * Utility class for reading/writing CSV files using OpenCSV 5.x.
 */
public class CSVUtils {

    /**
     * Read CSV file and return List of Maps with headers as keys.
     *
     * @param filePath path to the CSV file
     * @return List of Maps (each Map represents a row)
     */
    public static List<Map<String, String>> readCSV(String filePath) {
        List<Map<String, String>> result = new ArrayList<>();

        try (Reader reader = new FileReader(filePath);
             CSVReader csvReader = new CSVReaderBuilder(reader)
                     .withCSVParser(new CSVParserBuilder().build())
                     .build()) {

            String[] headers = csvReader.readNext();
            if (headers != null) {
                String[] records;
                while ((records = csvReader.readNext()) != null) {
                    Map<String, String> row = new LinkedHashMap<>();
                    for (int i = 0; i < headers.length && i < records.length; i++) {
                        row.put(headers[i].trim(), records[i].trim());
                    }
                    result.add(row);
                }
            }
        } catch (IOException | CsvException e) {
            throw new RuntimeException("Failed to read CSV file: " + filePath, e);
        }

        return result;
    }

    /**
     * Write data to a CSV file.
     *
     * @param filePath path to save the CSV file
     * @param data List of Maps (each Map represents a row)
     * @param headers List of header strings (optional, if null uses keys from first row)
     */
    public static void writeCSV(String filePath, List<Map<String, String>> data, List<String> headers) {
        try (Writer writer = new FileWriter(filePath);
             com.opencsv.ICSVWriter csvWriter = new CSVWriterBuilder(writer)
                     .withQuoteChar(CSVWriter.NO_QUOTE_CHARACTER)
                     .withSeparator(',')
                     .build()) {

            // Determine headers
            List<String> actualHeaders;
            if (headers != null && !headers.isEmpty()) {
                actualHeaders = headers;
            } else if (!data.isEmpty()) {
                actualHeaders = new ArrayList<>(data.get(0).keySet());
            } else {
                throw new IllegalArgumentException("Headers not provided and data is empty");
            }

            // Write header
            csvWriter.writeNext(actualHeaders.toArray(new String[0]));

            // Write data rows
            for (Map<String, String> row : data) {
                List<String> rowData = new ArrayList<>();
                for (String header : actualHeaders) {
                    rowData.add(row.getOrDefault(header, ""));
                }
                csvWriter.writeNext(rowData.toArray(new String[0]));
            }
        } catch (IOException e) {
            throw new RuntimeException("Failed to write CSV file: " + filePath, e);
        }
    }

    /**
     * Write data to a CSV file without specifying headers.
     *
     * @param filePath path to save the CSV file
     * @param data List of Maps (each Map represents a row)
     */
    public static void writeCSV(String filePath, List<Map<String, String>> data) {
        writeCSV(filePath, data, null);
    }

    /**
     * Read CSV file as List of Maps with given headers.
     * Useful when CSV has no header or you want different keys.
     *
     * @param filePath path to the CSV file
     * @param headers List of header strings to use as keys
     * @return List of Maps (each Map represents a row)
     */
    public static List<Map<String, String>> readCSV(String filePath, List<String> headers) {
        List<Map<String, String>> result = new ArrayList<>();

        try (Reader reader = new FileReader(filePath);
             CSVReader csvReader = new CSVReaderBuilder(reader)
                     .withCSVParser(new CSVParserBuilder().build())
                     .build()) {

            String[] records;
            while ((records = csvReader.readNext()) != null) {
                Map<String, String> row = new LinkedHashMap<>();
                for (int i = 0; i < headers.size() && i < records.length; i++) {
                    row.put(headers.get(i).trim(), records[i].trim());
                }
                result.add(row);
            }
        } catch (IOException | CsvException e) {
            throw new RuntimeException("Failed to read CSV file: " + filePath, e);
        }

        return result;
    }

    /**
     * Read CSV file and return List of Strings (each string is a row).
     *
     * @param filePath path to the CSV file
     * @param withHeader whether to include the header row
     * @return List of String arrays
     */
    public static List<String[]> readCSVAsArray(String filePath, boolean withHeader) {
        List<String[]> result = new ArrayList<>();

        try (Reader reader = new FileReader(filePath);
             CSVReader csvReader = new CSVReaderBuilder(reader)
                     .withCSVParser(new CSVParserBuilder().build())
                     .build()) {

            if (withHeader) {
                csvReader.readNext(); // Skip header
            }

            String[] records;
            while ((records = csvReader.readNext()) != null) {
                result.add(records);
            }
        } catch (IOException | CsvException e) {
            throw new RuntimeException("Failed to read CSV file: " + filePath, e);
        }

        return result;
    }

    /**
     * Convert a single Map to CSV row string.
     *
     * @param rowData Map representing one row
     * @param headers List of headers
     * @return CSV formatted string (comma-separated)
     */
    public static String mapToCSVLine(Map<String, String> rowData, List<String> headers) {
        List<String> values = new ArrayList<>();
        for (String header : headers) {
            values.add(rowData.getOrDefault(header, ""));
        }
        return String.join(",", values);
    }

    /**
     * Create a sample CSV file with test data.
     * For testing purposes to generate sample data files.
     *
     * @param filePath path to create
     * @param headers headers for the CSV
     * @param rows list of row data
     */
    public static void createSampleCSV(String filePath, List<String> headers, List<Map<String, String>> rows) {
        writeCSV(filePath, rows, headers);
    }

    /**
     * Append to an existing CSV file.
     *
     * @param filePath path to the CSV file
     * @param rowData Map representing the row to append
     * @param headers headers for the CSV
     */
    public static void appendCSV(String filePath, Map<String, String> rowData, List<String> headers) {
        try (Writer writer = new FileWriter(filePath, true);
             com.opencsv.ICSVWriter csvWriter = new CSVWriterBuilder(writer)
                     .withQuoteChar(CSVWriter.NO_QUOTE_CHARACTER)
                     .withSeparator(',')
                     .build()) {

            List<String> rowDataList = new ArrayList<>();
            for (String header : headers) {
                rowDataList.add(rowData.getOrDefault(header, ""));
            }
            csvWriter.writeNext(rowDataList.toArray(new String[0]));
        } catch (IOException e) {
            throw new RuntimeException("Failed to append to CSV file: " + filePath, e);
        }
    }

    /**
     * Count number of rows in CSV (excluding header).
     *
     * @param filePath path to the CSV file
     * @return number of data rows
     */
    public static int countRows(String filePath) {
        int count = 0;
        try (Reader reader = new FileReader(filePath);
             CSVReader csvReader = new CSVReaderBuilder(reader)
                     .withCSVParser(new CSVParserBuilder().build())
                     .build()) {

            // Skip header if it exists
            String[] header = csvReader.readNext();
            if (header != null) {
                String[] records;
                while ((records = csvReader.readNext()) != null) {
                    count++;
                }
            } else {
                // No header, count all
                String[] records;
                while ((records = csvReader.readNext()) != null) {
                    count++;
                }
            }
        } catch (IOException | CsvException e) {
            throw new RuntimeException("Failed to count CSV rows: " + filePath, e);
        }
        return count;
    }
}