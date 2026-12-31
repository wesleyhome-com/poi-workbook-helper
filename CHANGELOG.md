# Changelog

Notable changes to poi-workbook-helper. Each pull request adds its entry under `[Unreleased]`; the
release workflow renames that section to the released version and uses it as the GitHub release
notes, so links need their whole `https://` address. After the first release, each GitHub release also lists its pull requests by label.

Sections, when they have entries: **Upgrade notes** (anything that can break or change an existing
build or workbook, with what to do about it), **Added**, **Changed**, **Fixed**, **Build and docs**. A version can
start with **Highlights**, one to four short bullets that each begin with a bold title.

## [Unreleased]

### Changed

- **Invalid output paths fail before any rows are read** (#46). `writeTo(path)` used to create the entire workbook before
  reporting a missing folder, a directory in place of a file or a read-only file. It now checks the path first and checks
  again when the workbook is ready to save.

### Build and docs

- **A plugin teaches coding agents to use the library** (#77). They used to guess at methods or fall back to plain POI. The skill in it has
  examples that the build runs, the common mistakes, and how to move from plain POI. Install it with
  `npx skills add wesleyhome-com/poi-workbook-helper`, or see the
  [README](https://github.com/wesleyhome-com/poi-workbook-helper/blob/main/README.md#for-coding-agents) for Claude Code.

## [1.0.1] - 2026-12-29

Fixes for wrong values and for files that Excel cannot open. Apart from Kotlin data classes with `@JvmRecord` and unsigned numbers, whose reports are
now refused, workbooks that were correct stay the same.

### Highlights

- **Right results in every language.** Formulas with numbers as arguments no longer depend on the language of the computer.
- **Masked values stay masked.** Reports use the overridden accessors of records with `@ReportColumn`.
- **Earlier, clearer errors.** Columns, widths and heights that Excel does not have are refused where they are set, not in the finished file.

### Fixed

- **Formula arguments use the same digits and decimal point in every locale** (#29). With German settings,
  `withFormula("SUM(A1*%.2f)", 1.5)` used to write `SUM(A1*1,50)`, which adds 50 instead of multiplying by 1.5.
  It now writes `SUM(A1*1.50)`. Table totals also use the digits 0 to 9 for the `SUBTOTAL` function number.
- **Annotated record components are read through their accessors** (#37). If a record overrides the accessor of a component with
  `@ReportColumn`, for example to mask a card number, the report used to show the raw value of the field. It now shows what
  the accessor returns, as it always did for records without any `@ReportColumn`.
- **A report that fails leaves the layout of its sheet as it was** (#40). If an override of `applyStyleAndValueToCell` hid a column and then failed, the
  column stayed hidden, although nothing of a failed report should be left. The same holds for banding, validations, the print setup, frozen rows and
  columns, and `autosize()`.
- **`hide` and `autosize` refuse columns that do not exist** (#30). With a number such as -1, or 300 in an `.xls` file, they used to
  write a file that Excel cannot open. They now throw an `IllegalArgumentException` that names the columns of the sheet.
- **`mergeWithNextXCells` with a negative number no longer loses a value** (#31). `nextCell()` went back to the same cell then, and replaced its
  value. A negative number, for example from `columns.size() - 2`, now merges nothing, as 0 does. For more cells than there are on the right, the method
  itself throws the `IllegalArgumentException` that used to come from `createWorkbook()`, and names the cell.
- **Column widths and row heights that Excel does not have are refused** (#32). `cellWidth(-5)` made a column 250 or more characters wide, `height(-5)`
  gave some other height, and `Float.NaN` hid the column or row. `cellWidth` now throws an `IllegalArgumentException` for anything but 0 to 255, and `height` for `NaN` and
  negative numbers except -1, which stays the default height. Heights over 409.5 are written as 409.5, which is what Excel made of them.
- **`sumOfPreviousXRows` says when there are too few rows above the cell** (#34). It used to fail only in `createWorkbook()`, with a message
  about a formula such as `SUM(A-3:A1)` that nobody wrote. It now throws an `IllegalArgumentException` itself that names the cell and how many rows there are.
- **Kotlin: `cells(path)` writes one cell** (#42). A single `Path` was split into a cell for each of its parts, and an `SQLException` into one for each
  exception that belongs to it. Each is now one value, as for `cell(path)`.
- **A Kotlin data class with `@JvmRecord` and an unsigned number is refused** (#39), as one without `@JvmRecord` always was. Large numbers were written as
  negative ones: 4,000,000,000 became -294,967,296. The report now fails with an `IllegalArgumentException` that names the property, **also if all numbers
  are small**, and for other value classes such as `Duration`. Add `@ReportColumn` to the other properties and to a function that returns the number as another
  type, such as `@ReportColumn fun total() = count.toLong()`.

## [1.0.0] - 2026-12-24

The first release: Excel workbooks with fluent builders, or from records and annotated classes, on top of Apache POI. It
needs Java 17, and the module for Kotlin needs Kotlin 2.2 or newer. The
[README](https://github.com/wesleyhome-com/poi-workbook-helper/blob/main/README.md) has quick starts for all of this.

### Highlights

- **Reports from records and data classes.** One call turns a list of them into a titled Excel table, with a format for each type of value.
- **Totals and calculated columns.** Tables and reports can have totals rows, and columns that Excel calculates.
- **Streaming for very large files.** With `EXCEL_STREAM`, rows and records are read while the file is written, so the memory does not grow with their number.
- **A Kotlin DSL.** Nested blocks describe sheets, rows, tables and reports, in a module of its own.

### Added

#### Sheets and cells

- Builders for workbooks, sheets, rows and cells that follow each other, so that there are no indexes to count. Cells can also be reached
  by address, such as `cell("B2")`.
- Values of all common types. Dates and times look like dates without a format, and links are written with `Link`.
- Formulas. One that cannot be read is reported with the formula, the cell and the sheet when the workbook is created.
- Merged cells, column widths, `autosize()`, hidden columns, and frozen rows and columns.
- Rules for what a user can enter: lists, numbers, dates, text lengths and formulas, with `withValidation`.
- Print setup: paper size, scale, margins, print area, repeated rows and columns, gridlines, header and footer, with `withPrintSetup`.
- Colored stripes for ranges that are not tables, with `withBanding`.

#### Styles

- Named styles that build on each other and can be combined, and styling of single cells on top of them. Cells that look the same share one
  POI style.
- Fonts, borders, alignment, wrapping, and colors as one of the `IndexedColors` or any `RgbColor`.
- Formats for dates, whole numbers, decimals, currency, accounting, fractions, powers of ten and ZIP codes, and any other with
  `withNumberFormat("0.00 \"kg\"")`.

#### Tables

- Excel tables with the built-in styles, from `startTable()` to `endTable(...)`.
- Names for tables, and formulas that refer to them, such as `SUM(Sales[Amount])` and `[@Price]*[@Quantity]`.
- Totals rows with labels, functions and formulas, such as `TableTotals.labeled("Total").with("Amount", TotalsRowFunction.SUM)`.

#### Reports

- `ReportGenerator.createReport(orders, Order.class)` writes a titled table from records, Kotlin data classes or annotated classes. Records and
  data classes need no annotations.
- `@Report` and `@ReportColumn` set the title, description, colors, headers, column order, formats, formatters, links and totals.
- `@CalculatedColumn` adds a column that Excel calculates.
- Several reports in one workbook, also next to other sheets and rows, with `ReportGenerator.into(workbook)`.

#### Files and very large workbooks

- `.xlsx` files, streamed `.xlsx` files, and `.xls` files, which have no tables and no reports.
- `writeTo(path)` creates, saves and closes the workbook, and replaces a file only by a complete one. `createWorkbook()` returns the POI
  `Workbook` for everything else.
- `streamRows` and `createStreamedReport` read their items while the workbook is written and keep none of them. In an
  `EXCEL_STREAM` workbook, the memory then does not grow with the number of rows, except for links and merged cells. Tables, totals rows and calculated columns work there as well.
- Much of what Excel would not open is refused with an exception that says what is wrong and where, such as tables with duplicate headers, overlapping
  tables, and texts or formulas that are too long.

#### Kotlin

- A DSL in a module of its own, `poi-workbook-helper-kotlin`: `workbook { sheet("Sales") { row { cell(42) { bold() } } } }`. It covers
  styles, tables, formulas, printing, reports and streamed rows.

### Build and docs

- Apache POI 6.0.1 is the only dependency of the Java library.
- Runnable [examples](https://github.com/wesleyhome-com/poi-workbook-helper/tree/main/examples/src/main).
- The [API documentation](https://wesleyhome-com.github.io/poi-workbook-helper/api/) of both modules.

[Unreleased]: https://github.com/wesleyhome-com/poi-workbook-helper/compare/v1.0.1...HEAD
[1.0.1]: https://github.com/wesleyhome-com/poi-workbook-helper/compare/v1.0.0...v1.0.1
[1.0.0]: https://github.com/wesleyhome-com/poi-workbook-helper/releases/tag/v1.0.0
