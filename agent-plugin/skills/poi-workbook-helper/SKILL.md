---
name: poi-workbook-helper
description: Creates Excel workbooks (.xlsx, .xls) in Java or Kotlin with the library poi-workbook-helper (com.wesleyhome.poi), which builds on Apache POI. Use it when a project has this dependency, when code imports com.wesleyhome.poi, or when the user asks to add Excel exports or reports with it, or to move plain Apache POI code to it.
license: Apache-2.0
---

# poi-workbook-helper

Fluent builders, annotated classes and a Kotlin DSL that write Excel workbooks on top of Apache POI. This skill describes
version 1.0.1. The library **only writes** workbooks. To read one, use POI itself.

## Before you write code

1. Look up which version the project uses. It needs Java 17 or newer. For a newer version than 1.0.1, look at the
   [release notes](https://wesleyhome-com.github.io/poi-workbook-helper/releases/) for what was added.
2. If the dependency is missing and the user wants the library, add `com.wesleyhome.poi:poi-workbook-helper:1.0.1`. For the Kotlin
   DSL, add only `com.wesleyhome.poi:poi-workbook-helper-kotlin:1.0.1`, which brings the other one. It needs Kotlin 2.2 or newer.
3. Do not pin a version of Apache POI. The library brings the one it needs, and does not work with older ones.
4. Do not guess names of methods. If one is not in this skill, look into the sources jar or the
   [API documentation](https://wesleyhome-com.github.io/poi-workbook-helper/api/).

## Choose the way

| The user wants | Use |
| --- | --- |
| A list of objects as a table | A report: `ReportGenerator.createReport(list, Type.class)` |
| Any other layout, in Java | The builders: `WorkbookGenerator.createNewWorkbook()` |
| Any other layout, in Kotlin | The DSL: `workbook { }`, see [kotlin.md](references/kotlin.md) |
| So many rows that memory matters | `WorkbookType.EXCEL_STREAM` with streamed rows, see [large-files.md](references/large-files.md) |
| Something the library does not have, such as charts or pictures | Build the rest with it, then change the POI `Workbook` that `createWorkbook()` returns, and save that one with its own `write(out)`. `writeTo` would create a new one without your changes |

## A report from a record

Without annotations, every component of a record becomes a column. As soon as one has `@ReportColumn`, only those that have
it are columns. The report always has a title, by default the name of the sheet, so its headers are not in row 1. Without a `columnHeader`,
`unitPrice` becomes `UNIT PRICE`.

<!-- sample: OrdersQuickStart.java -->
```java
import com.wesleyhome.poi.api.report.ColumnType;
import com.wesleyhome.poi.api.report.ReportGenerator;
import com.wesleyhome.poi.api.report.annotations.Report;
import com.wesleyhome.poi.api.report.annotations.ReportColumn;

import java.io.IOException;
import java.nio.file.Path;
import java.time.LocalDate;
import java.util.List;

public class OrdersQuickStart {

    @Report(sheetName = "Orders", title = "January orders")
    record Order(
        @ReportColumn int number,
        // ${this} is the value of the column, so this links to https://example.com/search?q=USB%20cable
        @ReportColumn(columnType = ColumnType.URL, urlFormattingText = "https://example.com/search?q=${this}")
        String product,
        @ReportColumn(columnHeader = "Ordered on") LocalDate ordered,
        @ReportColumn(columnType = ColumnType.CURRENCY) double price
    ) {
    }

    public static void main(String[] args) throws IOException {
        write(Path.of("orders.xlsx"));
    }

    static void write(Path file) throws IOException {
        List<Order> orders = List.of(
            new Order(1, "USB cable", LocalDate.of(2026, 1, 5), 12),
            new Order(2, "Keyboard", LocalDate.of(2026, 1, 9), 80),
            new Order(3, "Monitor", LocalDate.of(2026, 1, 12), 249));

        ReportGenerator.createReport(orders, Order.class).writeTo(file);
    }
}
```

- `totalFunction = TotalsRowFunction.SUM` in `@ReportColumn` adds a totals row.
- `numberFormat = "0.00 \"kg\""` takes any number format of Excel.
- `@CalculatedColumn(header = "AMOUNT", formula = "[@QUANTITY]*[@PRICE]")` on the record adds a column that Excel calculates.
  A header with a space needs more brackets: `[@[UNIT PRICE]]`. `columnType`, `numberFormat` and `totalFunction` work here too.
- `urlFormattingText` can use other properties, as in `https://example.com/orders/${id}`. Give the property `id` its own
  `@ReportColumn(display = false)` if it should not be shown.
- `ReportGenerator.into(workbook).applyReport(orders, Order.class)` adds the report to a workbook with other sheets.

## A sheet cell by cell

`nextRow()` and `nextCell()` go forward, so do not count indexes. A table needs at least one row below its headers, so decide
what to write for an empty list. Reports and streamed tables can be empty.

<!-- sample: StockSheet.java -->
```java
import com.wesleyhome.poi.api.CellGenerator;
import com.wesleyhome.poi.api.DefaultTableConfiguration;
import com.wesleyhome.poi.api.PrintSetup;
import com.wesleyhome.poi.api.SheetGenerator;
import com.wesleyhome.poi.api.TableStyle;
import com.wesleyhome.poi.api.TableTotals;
import com.wesleyhome.poi.api.TotalsRowFunction;
import com.wesleyhome.poi.api.Validation;
import com.wesleyhome.poi.api.WorkbookGenerator;

import java.io.IOException;
import java.nio.file.Path;
import java.util.List;

public class StockSheet {

    record Item(String product, int quantity, double price, String status) {
    }

    static void write(List<Item> items, Path file) throws IOException {
        WorkbookGenerator workbook = WorkbookGenerator.createNewWorkbook();

        SheetGenerator stock = workbook.sheet("Stock").autosize()
            .withFrozenRows(2)
            .withPrintSetup(PrintSetup.landscape().fitToWidth().withRepeatedRows("1:2"));
        stock.nextCell().havingValue("Our stock").withBoldFont().withFontSize(16);
        // A table starts at the current cell, so without nextRow() it would replace the title.
        stock.nextRow().startTable()
            .generateCells(List.of("Product", "Quantity", "Price", "Status", "Value"), CellGenerator::havingValue);
        for (Item item : items) {
            stock.nextRow()
                .nextCell().havingValue(item.product())
                .nextCell().havingValue(item.quantity())
                .nextCell().havingValue(item.price()).withNumberFormat("#,##0.00")
                .nextCell().havingValue(item.status())
                .nextCell().withFormula("[@Quantity]*[@Price]").withNumberFormat("#,##0.00");
        }
        // It ends at the current cell, so the last row needs a cell in every column. An empty one has the value null.
        stock.endTable(new DefaultTableConfiguration(TableStyle.TABLE_STYLE_MEDIUM_2).withName("Stock")
            .withTotals(TableTotals.labeled("Total").with("Value", TotalsRowFunction.SUM)));
        // Row 1 has the title and row 2 the headers.
        stock.withValidation("D3:D" + (items.size() + 2), Validation.list("In stock", "Ordered", "Sold out"));

        // Another sheet refers to the table by its name, so no addresses change when rows are added.
        workbook.sheet("Summary").autosize()
            .nextRow().nextCell().havingValue("Value of the stock").withBoldFont()
            .nextCell().withFormula("SUM(Stock[Value])").withNumberFormat("#,##0.00");

        workbook.writeTo(file);
    }
}
```

## From plain POI

| Plain POI | poi-workbook-helper |
| --- | --- |
| `new XSSFWorkbook()` | `WorkbookGenerator.createNewWorkbook()` |
| `new SXSSFWorkbook()` | `WorkbookGenerator.createNewWorkbook(WorkbookType.EXCEL_STREAM)` |
| `new HSSFWorkbook()` | `WorkbookGenerator.createNewWorkbook(WorkbookType.EXCEL_BIN)` |
| `workbook.createSheet("Sales")` | `workbook.sheet("Sales")`, which returns the sheet if there is one with this name already |
| `sheet.createRow(i)`, `row.createCell(j)` | `nextRow()`, `nextCell()`, or `cell("B2")` for one address |
| `cell.setCellValue(value)` | `havingValue(value)`, also for `null`, `LocalDate` and numbers. Dates get a date format by themselves |
| `cell.setCellFormula("SUM(A1:A3)")` | `withFormula("SUM(A1:A3)")`, or `sumOfPreviousXRows(3)` |
| `createCellStyle()` and `createFont()` | `withBoldFont()`, `withNumberFormat("0.00")` and so on at the cell, or a named style |
| The same style on many cells | `generateStyles(styles -> styles.withBoldFont().as("title"))`, then `usingStyle("title")` |
| `sheet.autoSizeColumn(i)` for each column | `sheet.autosize()` once |
| `sheet.addMergedRegion(...)` in one row | `mergeWithNextXCells(2)` for three cells in all. Merging several rows needs POI |
| `sheet.createFreezePane(0, 1)` | `sheet.withFrozenRows(1)` |
| `workbook.write(out)` and closing it | `writeTo(path)` |

While both are in one class, do not import all of `com.wesleyhome.poi.api` and `org.apache.poi.ss.usermodel` with `*`, because both have a
`TableStyle`. When you move code, keep the workbook the same, and compare the old and the new one before you delete the old code.

## Mistakes to avoid

The first three give a wrong file without an error:

- **`startTable()` right after another cell.** The table starts at the current cell and replaces it. Call `nextRow()` first.
- **A short last row in a table.** The table ends at the current cell, so columns without a cell in the last row are not in it. Write
  `havingValue(null)` for a blank.
- **`writeTo` after changes to the POI `Workbook`.** They are not in the file. Save that `Workbook` itself.

- **Merged cells or a missing header in a table.** Each header must be a different text, there must be a row below it, and nothing in a
  table can be merged.
- **Named styles that go on by accident.** After `as("a")`, further styling builds on that style. Call `reset()` before the next style
  that starts from nothing.
- **Text in number formats without quotes.** Write `0.00 "kg"`, not `0.00 kg`.
- **Cents in currencies.** `withCurrencyFormat()` and `ColumnType.CURRENCY` show whole dollars. `withAccountingFormat()` and
  `ColumnType.ACCOUNTING` show cents.
- **`Instant` as a value.** It is written as text. Use `instant.atZone(zone)` for a date.
- **`B2` in a calculated column.** It is the same cell in every row. Refer to the header, as in `[@QUANTITY]`.
- **Unescaped links.** `${this}` in `urlFormattingText` is escaped, unless the address starts with it. Use `${raw:this}` only for a value that contains a path.
- **Tables in `.xls` files.** They are left out without an error. Reports, and formulas that refer to a table, throw.

## Check the result

The library refuses most of what Excel cannot open, with an exception that names the cell or column. Read the message: it says what to
change. Then test the export by reading the file back with POI, as in `WorkbookFactory.create(file)`, and check
the values. Formulas can hold 0 until something calculates them, so call
`workbook.getCreationHelper().createFormulaEvaluator().evaluateAll()` on what you read first. You cannot see how it looks, so tell the user to open it if the look matters.
