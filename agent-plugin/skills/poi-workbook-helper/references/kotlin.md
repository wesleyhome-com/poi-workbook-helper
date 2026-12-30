# The Kotlin DSL

Module `com.wesleyhome.poi:poi-workbook-helper-kotlin`, for Kotlin 2.2 or newer.

<!-- sample: KotlinQuickStart.kt -->
```kotlin
import com.wesleyhome.poi.api.TableStyle
import com.wesleyhome.poi.kotlin.CellRef
import com.wesleyhome.poi.kotlin.rgb
import com.wesleyhome.poi.kotlin.workbook
import java.nio.file.Path

fun writeSales(file: Path) {
    val sales = mapOf("North" to 1200, "South" to 950, "West" to null)

    workbook {
        val title = style("title") { bold(); fontSize(16); fontColor(rgb("#1F4E79")) }
        val rate: CellRef

        sheet("Rates") {
            row { cell("Euros for a dollar"); rate = cell(0.92) }
        }
        sheet("Sales") {
            row { cell("January sales", title) }
            skipRows()
            table("Sales", TableStyle.TABLE_STYLE_MEDIUM_2) {
                header("Region", "Dollars", "Euros")
                for ((region, amount) in sales) {
                    row {
                        cell(region)
                        val dollars = cell(amount) { currency() }
                        formula("$dollars*$rate") { format("#,##0.00") }
                    }
                }
                totals("Total") { sum("Dollars"); sum("Euros") }
            }
            autosize()
        }
    }.writeTo(file)
}
```

- **Rows count from 1 and columns are letters**, as Excel shows them: `row(from = "C")`, `cell("H1", "Best sale")`, `autosize("A", "B")`.
- **`cell` and `formula` return where the cell is.** Put that into formulas, as `$rate` above, instead of writing addresses by hand. Two of
  them make a range: `formula("SUM(${first..last})")`.
- **A table starts with its `header`**, and `totals` refer to its texts.
- **`report(orders)`** in the `workbook` block adds a report on a data class. Its annotations are those of Java, as in
  `@ReportColumn(numberFormat = "0.0") val weight: Double`. As soon as one property has `@ReportColumn`, only those that have it are columns.
- **`streamRows(orders) { order -> cell(order.name); cell(order.amount) }`** in a `sheet` or `table` block writes many rows.
- **Value classes:** pass the value inside, as in `cell(price.cents)`. Unsigned numbers work in cells. In a data class for a report, use
  a function with `@ReportColumn` that returns the number as another type.
- **`generator`** is the Java API of a workbook, sheet, row or cell, for what the DSL does not have. There, rows and columns count from 0.
