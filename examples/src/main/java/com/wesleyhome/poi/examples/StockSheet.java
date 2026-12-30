package com.wesleyhome.poi.examples;

// skill:start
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
// skill:end
