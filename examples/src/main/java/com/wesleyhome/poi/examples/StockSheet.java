package com.wesleyhome.poi.examples;

// skill:start
import com.wesleyhome.poi.api.CellGenerator;
import com.wesleyhome.poi.api.DefaultTableConfiguration;
import com.wesleyhome.poi.api.PrintSetup;
import com.wesleyhome.poi.api.SheetGenerator;
import com.wesleyhome.poi.api.TableStyle;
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
            .withFrozenRows(1)
            .withPrintSetup(PrintSetup.landscape().fitToWidth().withRepeatedRows("1:1"));
        stock.startTable()
            .generateCells(List.of("Product", "Quantity", "Price", "Status", "Value"), CellGenerator::havingValue);
        for (Item item : items) {
            stock.nextRow()
                .nextCell().havingValue(item.product())
                .nextCell().havingValue(item.quantity())
                .nextCell().havingValue(item.price()).withNumberFormat("#,##0.00")
                .nextCell().havingValue(item.status())
                .nextCell().withFormula("[@Quantity]*[@Price]").withNumberFormat("#,##0.00");
        }
        stock.endTable(new DefaultTableConfiguration(TableStyle.TABLE_STYLE_MEDIUM_2).withName("Stock"));
        // Row 1 has the headers.
        stock.withValidation("D2:D" + (items.size() + 1), Validation.list("In stock", "Ordered", "Sold out"));

        // Another sheet refers to the table by its name, so no addresses change when rows are added.
        workbook.sheet("Summary").autosize()
            .nextRow().nextCell().havingValue("Value of the stock").withBoldFont()
            .nextCell().withFormula("SUM(Stock[Value])").withNumberFormat("#,##0.00");

        workbook.writeTo(file);
    }
}
// skill:end
