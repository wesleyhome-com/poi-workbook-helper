# Large files

`WorkbookType.EXCEL_STREAM` alone keeps only the latest rows in POI. The builders still keep theirs, so for a memory that does not grow, also
write the rows with `streamRows`.

<!-- sample: StreamedRowsQuickStart.java -->
```java
import com.wesleyhome.poi.api.SheetGenerator;
import com.wesleyhome.poi.api.WorkbookGenerator;
import com.wesleyhome.poi.api.WorkbookType;

import java.io.IOException;
import java.nio.file.Path;

public class StreamedRowsQuickStart {
    record Order(String name, double amount) {
    }

    static void write(Iterable<Order> orders, Path file) throws IOException {
        SheetGenerator sheet = WorkbookGenerator.createSheet(WorkbookType.EXCEL_STREAM, "Orders");
        sheet.nextRow().nextCell().havingValue("Name").nextCell().havingValue("Amount");
        sheet.autosize()
            .streamRows(orders, (row, order) -> row
                .nextCell().havingValue(order.name())
                .nextCell().withCurrencyFormat().havingValue(order.amount()));
        sheet.writeTo(file);
    }
}
```

- **The function runs later**, while the file is written, and again for each workbook. The data must still be readable then.
- **It writes one row for each item** and cannot change anything else. In Java, it cannot throw checked exceptions.
- **Nothing can go below these rows** on their sheet, except the totals of their table.
- **From a repository**, use `streamRowsFrom(repository::streamAll, ...)`. The function must open a new `Stream` each time, and the library closes it.
- **In a table**, call `startTable()` on the first header, then `streamRows`, then `endTable(...)`. Totals are part of its
  configuration, as in the sample of a sheet cell by cell in the skill.
- **Reports** have `ReportGenerator.createStreamedReport(orders, Order.class)` for an `Iterable`, and
  `createStreamedReportFrom(repository::streamAll, Order.class)` for a `Stream`. A bad record then fails only in `writeTo`.

For some thousand rows, the normal way is simpler and fast enough.
