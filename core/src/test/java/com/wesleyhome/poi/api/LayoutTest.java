package com.wesleyhome.poi.api;

import org.apache.poi.ss.usermodel.Sheet;
import org.apache.poi.ss.usermodel.Workbook;
import org.apache.poi.ss.util.CellRangeAddress;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.EnumSource;
import org.junit.jupiter.params.provider.ValueSource;

import java.time.LocalDate;
import java.util.List;

import static com.wesleyhome.poi.api.CellNameHelper.convertToCell;
import static com.wesleyhome.poi.api.assertions.WorkbookAssert.saveAndReopen;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatIllegalArgumentException;
import static org.assertj.core.api.Assertions.assertThatIllegalStateException;

class LayoutTest {

    @Test
    void startsAtTheGivenRowAndColumn() {
        Sheet sheet = saveAndReopen(WorkbookGenerator.createSheet().withStartRow(2)
            .nextRow().withStartColumn("B")
            .nextCell().havingValue("first")
            .nextCell().havingValue("second")
            .createWorkbook()).getSheetAt(0);

        assertThat(convertToCell(sheet, "B3").getStringCellValue()).isEqualTo("first");
        assertThat(convertToCell(sheet, "C3").getStringCellValue()).isEqualTo("second");
    }

    @Test
    void refusesToMoveTheStartOnceThereAreCells() {
        SheetGenerator sheet = WorkbookGenerator.createSheet();
        RowGenerator row = sheet.nextRow();
        row.nextCell();

        assertThatIllegalArgumentException().isThrownBy(() -> sheet.withStartRow(5));
        assertThatIllegalArgumentException().isThrownBy(() -> row.withStartColumn(5));
    }

    @ParameterizedTest
    @EnumSource(WorkbookType.class)
    void continuesAfterMergedCells(WorkbookType type) {
        Sheet sheet = saveAndReopen(WorkbookGenerator.createSheet(type)
            .nextCell().havingValue("wide").mergeWithNextXCells(2)
            .nextCell().havingValue("after")
            .createWorkbook()).getSheetAt(0);

        assertThat(sheet.getMergedRegions()).containsExactly(CellRangeAddress.valueOf("A1:C1"));
        assertThat(convertToCell(sheet, "D1").getStringCellValue()).isEqualTo("after");
    }

    @ParameterizedTest
    @EnumSource(WorkbookType.class)
    void refusesMergedCellsThatOverlap(WorkbookType type) {
        SheetGenerator sheet = WorkbookGenerator.createSheet(type, "Data");
        sheet.cell("A2").mergeWithNextXCells(2);
        sheet.cell("C2").mergeWithNextXCells(1);

        assertThatIllegalStateException().isThrownBy(sheet::createWorkbook)
            .withMessageContaining("'Data'").withMessageContaining("C2");
    }

    @Test
    void mergesCellsBesideAndBelowEachOther() {
        SheetGenerator generator = WorkbookGenerator.createSheet();
        generator.cell("A1").mergeWithNextXCells(1);
        generator.cell("C1").mergeWithNextXCells(1);
        generator.cell("A2").mergeWithNextXCells(3);

        assertThat(saveAndReopen(generator.createWorkbook()).getSheetAt(0).getMergedRegions()).containsExactlyInAnyOrder(
            CellRangeAddress.valueOf("A1:B1"), CellRangeAddress.valueOf("C1:D1"), CellRangeAddress.valueOf("A2:D2"));
    }

    @Test
    void generatesRowsAndCellsFromData() {
        Sheet sheet = saveAndReopen(WorkbookGenerator.createSheet()
            .generateRows(List.of(List.of("a", "b"), List.of("c", "d")),
                (row, values) -> row.generateCells(values, CellGenerator::havingValue))
            .createWorkbook()).getSheetAt(0);

        assertThat(sheet.getLastRowNum()).isEqualTo(1);
        assertThat(convertToCell(sheet, "A1").getStringCellValue()).isEqualTo("a");
        assertThat(convertToCell(sheet, "B1").getStringCellValue()).isEqualTo("b");
        assertThat(convertToCell(sheet, "A2").getStringCellValue()).isEqualTo("c");
        assertThat(convertToCell(sheet, "B2").getStringCellValue()).isEqualTo("d");
    }

    @ParameterizedTest
    @EnumSource(WorkbookType.class)
    void sizesAndHidesRowsAndColumns(WorkbookType type) {
        Sheet sheet = saveAndReopen(WorkbookGenerator.createSheet(type)
            .nextRow().height(30)
            .nextCell().havingValue("fixed").cellWidth(25)
            .nextCell().havingValue("hidden").hide()
            .nextCell().havingValue("a value much wider than the default column").autosize()
            .createWorkbook()).getSheetAt(0);

        assertThat(sheet.getRow(0).getHeightInPoints()).isEqualTo(30);
        assertThat(sheet.getColumnWidth(0)).isEqualTo(25 * 256);
        assertThat(sheet.isColumnHidden(1)).isTrue();
        assertThat(sheet.getColumnWidth(2)).isGreaterThan(sheet.getDefaultColumnWidth() * 256);
    }

    @Test
    void sizesAndHidesColumnsOfTheSheet() {
        Sheet sheet = saveAndReopen(WorkbookGenerator.createSheet()
            .autosize(0).hide(1)
            .nextCell().havingValue("a value much wider than the default column")
            .createWorkbook()).getSheetAt(0);

        assertThat(sheet.getColumnWidth(0)).isGreaterThan(sheet.getDefaultColumnWidth() * 256);
        assertThat(sheet.isColumnHidden(1)).isTrue();
    }

    @ParameterizedTest
    @EnumSource(WorkbookType.class)
    void autosizesSeveralColumns(WorkbookType type) {
        String text = "0".repeat(30);
        Sheet sheet = saveAndReopen(WorkbookGenerator.createSheet(type).autosize(0, 2)
            .generateRow(row -> row.generateCells(List.of(text, text, text), CellGenerator::havingValue))
            .createWorkbook()).getSheetAt(0);

        assertThat(sheet.getColumnWidth(0)).isGreaterThan(30 * 256);
        assertThat(sheet.getColumnWidth(1)).isEqualTo(sheet.getDefaultColumnWidth() * 256);
        assertThat(sheet.getColumnWidth(2)).isGreaterThan(30 * 256);
    }

    @ParameterizedTest
    @EnumSource(WorkbookType.class)
    void autosizesEveryColumnWithAValueAndNoWidth(WorkbookType type) {
        String text = "0".repeat(30);
        // Called first, because it is about the cells that the sheet ends up with.
        SheetGenerator generator = WorkbookGenerator.createSheet(type).autosize().autosize(3);
        generator.cell("A1").havingValue(text);
        generator.cell("B1").withBoldFont();
        generator.cell("C1").havingValue(text).cellWidth(5);
        generator.cell("D1").havingValue(text).cellWidth(5);
        generator.cell("E2").havingValue(text + text).mergeWithNextXCells(1);
        Sheet sheet = saveAndReopen(generator.createWorkbook()).getSheetAt(0);

        assertThat(sheet.getColumnWidth(0)).isGreaterThan(30 * 256);
        assertThat(sheet.getColumnWidth(1)).isEqualTo(sheet.getDefaultColumnWidth() * 256);
        assertThat(sheet.getColumnWidth(2)).isEqualTo(5 * 256);
        assertThat(sheet.getColumnWidth(3)).isGreaterThan(30 * 256);
        assertThat(sheet.getColumnWidth(4)).isBetween(30 * 256, 40 * 256);
        assertThat(sheet.getColumnWidth(5)).isEqualTo(sheet.getColumnWidth(4));
        assertThat(sheet.getColumnWidth(6)).isEqualTo(sheet.getDefaultColumnWidth() * 256);
    }

    @Test
    void keepsSheetsInOrderWithSafeNames() {
        WorkbookGenerator generator = WorkbookGenerator.createNewWorkbook();
        List<String> names = List.of("Second/Quarter", "First", "zebra", "Apple", "10", "9", "mango", "Kiwi", "b", "a");
        names.forEach(generator::sheet);

        Workbook workbook = saveAndReopen(generator.createWorkbook());

        assertThat(workbook).extracting(Sheet::getSheetName)
            .containsExactly("Second Quarter", "First", "zebra", "Apple", "10", "9", "mango", "Kiwi", "b", "a");
    }

    @ParameterizedTest
    @CsvSource({
        "Revenue by region and month 2025, Revenue by region and month 2026",
        "a/b, a b",
        "a b, a/b",
        "Data, data",
        "stra\u00DFe, STRASSE",
        "a\u00ADb, ab",
        "a\u200Eb, ab",
        "Price \u20BD, Price \u20BF",
        "\u00E9, e\u0301",
        "\u0130, i",
        "Data/2026, DATA 2026"})
    void refusesTwoNamesThatBecomeTheSame(String first, String second) {
        WorkbookGenerator generator = WorkbookGenerator.createNewWorkbook();
        SheetGenerator sheet = generator.sheet(first);

        assertThatIllegalArgumentException().isThrownBy(() -> generator.sheet(second))
            .withMessageContaining("'" + first + "'").withMessageContaining("'" + second + "'");
        SheetGenerator other = generator.sheet("Other");
        assertThatIllegalArgumentException().isThrownBy(() -> other.withSheetName(second))
            .withMessageContaining("'" + first + "'").withMessageContaining("'" + second + "'");
        assertThat(generator.sheet(first)).isSameAs(sheet);
        assertThat(generator.sheet("Other")).isSameAs(other);
        assertThat(generator.createWorkbook().getNumberOfSheets()).isEqualTo(2);
    }

    @Test
    void takesNamesThatDifferInACurrencyThatExcelKnows() {
        WorkbookGenerator generator = WorkbookGenerator.createNewWorkbook();
        generator.sheet("Price \u20AC");
        generator.sheet("Price \u20B9");

        assertThat(generator.createWorkbook().getNumberOfSheets()).isEqualTo(2);
    }

    @Test
    void takesNamesThatDifferInAnAccent() {
        WorkbookGenerator generator = WorkbookGenerator.createNewWorkbook();
        generator.sheet("Resume");
        generator.sheet("R\u00E9sum\u00E9");

        assertThat(saveAndReopen(generator.createWorkbook())).extracting(Sheet::getSheetName).containsExactly("Resume", "R\u00E9sum\u00E9");
    }

    @Test
    void refusesToRenameASheetToTheNameOfAnother() {
        WorkbookGenerator generator = WorkbookGenerator.createNewWorkbook();
        generator.sheet("One");
        SheetGenerator two = generator.sheet("Two");

        assertThatIllegalArgumentException().isThrownBy(() -> two.withSheetName("One")).withMessageContaining("'One'");
    }

    @ParameterizedTest
    @CsvSource({
        "Second/Quarter, Second Quarter",
        "Revenue by region and month 2025, Revenue by region and month 202",
        "FIRST, FIRST"})
    void renamesASheetToASafeName(String name, String written) {
        WorkbookGenerator generator = WorkbookGenerator.createNewWorkbook();
        SheetGenerator sheet = generator.sheet("First");
        generator.sheet("Last");

        assertThat(sheet.withSheetName(name)).isSameAs(sheet);

        assertThat(sheet).hasToString(written);
        assertThat(generator.sheet(name)).isSameAs(sheet);
        assertThat(saveAndReopen(generator.createWorkbook())).extracting(Sheet::getSheetName).containsExactly(written, "Last");
    }

    @Test
    void freesTheOldNameOfARenamedSheet() {
        WorkbookGenerator generator = WorkbookGenerator.createNewWorkbook();
        SheetGenerator sheet = generator.sheet("First").withSheetName("Second");

        assertThat(generator.sheet("First")).isNotSameAs(sheet);
        assertThat(saveAndReopen(generator.createWorkbook())).extracting(Sheet::getSheetName).containsExactly("Second", "First");
    }

    @ParameterizedTest
    @EnumSource(WorkbookType.class)
    void spreadsTheTextOfMergedCellsOverTheirColumnsWhenAutosizing(WorkbookType type) {
        String text = "0".repeat(90);
        SheetGenerator generator = WorkbookGenerator.createSheet(type);
        generator.nextCell().havingValue(text).mergeWithNextXCells(2).autosize();
        generator.cell("D1").havingValue(text).autosize();
        Sheet sheet = saveAndReopen(generator.createWorkbook()).getSheetAt(0);

        assertThat(sheet.getColumnWidth(0)).isBetween(30 * 256, 40 * 256);
        assertThat(sheet.getColumnWidth(3)).isGreaterThan(90 * 256);
    }

    @Test
    void autosizesColumnsWideEnoughForExcel() {
        Sheet sheet = saveAndReopen(WorkbookGenerator.createSheet()
            .nextCell().havingValue("0".repeat(30)).autosize()
            .nextCell().havingValue(LocalDate.of(2026, 12, 25)).withDateFormat().autosize()
            .nextCell().havingValue("0".repeat(400)).autosize()
            .createWorkbook()).getSheetAt(0);

        // Excel measures widths in digits of the default font.
        assertThat(sheet.getColumnWidth(0)).isBetween(30 * 256, 38 * 256);
        // POI measures 12/25/26, but Excel shows the regional short date, such as 12/25/2026.
        assertThat(sheet.getColumnWidth(1)).isBetween(10 * 256, 14 * 256);
        assertThat(sheet.getColumnWidth(2)).isEqualTo(255 * 256);
    }

    @Test
    void autosizesColumnsATenthWiderThanPoiMeasures() {
        Sheet sheet = saveAndReopen(WorkbookGenerator.createSheet()
            .nextCell().havingValue("0".repeat(100)).autosize()
            .createWorkbook()).getSheetAt(0);
        int width = sheet.getColumnWidth(0);

        sheet.autoSizeColumn(0);

        assertThat(width).isGreaterThanOrEqualTo(sheet.getColumnWidth(0) * 11 / 10);
    }

    @ParameterizedTest
    @CsvSource({
        "EXCEL_BIN, -1, 255", "EXCEL_BIN, 256, 255",
        "EXCEL_OPEN, -1, 16383", "EXCEL_OPEN, 16384, 16383",
        "EXCEL_STREAM, -1, 16383", "EXCEL_STREAM, 16384, 16383"})
    void refusesToHideOrAutosizeAColumnThatDoesNotExist(WorkbookType type, int column, int last) {
        SheetGenerator sheet = WorkbookGenerator.createSheet(type, "Data");
        String columns = " column " + column + " of sheet 'Data': the columns of a sheet of " + type + " are 0 to " + last;

        assertThatIllegalArgumentException().isThrownBy(() -> sheet.hide(column)).withMessage("Cannot hide" + columns);
        assertThatIllegalArgumentException().isThrownBy(() -> sheet.autosize(0, column)).withMessage("Cannot autosize" + columns);

        sheet.cell(0, 0).havingValue("0".repeat(30));
        Sheet written = saveAndReopen(sheet.hide(last).autosize(last).createWorkbook()).getSheetAt(0);
        assertThat(written.isColumnHidden(last)).isTrue();
        assertThat(written.getColumnWidth(0)).isEqualTo(written.getDefaultColumnWidth() * 256);
    }

    @Test
    void refusesToHideAColumnThatDoesNotExistFromAStreamedRow() {
        SheetGenerator sheet = WorkbookGenerator.createSheet(WorkbookType.EXCEL_STREAM, "Data")
            .streamRows(List.of("a"), (row, text) -> row.nextCell().havingValue(text).sheet().hide(-1));

        assertThatIllegalArgumentException().isThrownBy(sheet::createWorkbook).withStackTraceContaining("Cannot hide column -1");
    }

    @ParameterizedTest
    @ValueSource(floats = {-5, -0.1f, 255.1f, 300, Float.NaN, Float.POSITIVE_INFINITY})
    void refusesAWidthThatExcelDoesNotHave(float width) {
        CellGenerator cell = WorkbookGenerator.createSheet("Data").cell("B3");

        assertThatIllegalArgumentException().isThrownBy(() -> cell.cellWidth(width))
            .withMessage("The width " + width + " of cell B3 on sheet 'Data' is not from 0 to 255 characters");
    }

    @ParameterizedTest
    @ValueSource(floats = {-5, -1.1f, -0.1f, Float.NaN, Float.NEGATIVE_INFINITY})
    void refusesAHeightThatExcelDoesNotHave(float height) {
        RowGenerator row = WorkbookGenerator.createSheet("Data").row(2);

        assertThatIllegalArgumentException().isThrownBy(() -> row.height(height))
            .withMessage("The height " + height + " of row 3 on sheet 'Data' is not from 0 to 409.5 points");
    }

    @ParameterizedTest
    @EnumSource(WorkbookType.class)
    void writesTheDefaultHeightAndTheLargestForMore(WorkbookType type) {
        SheetGenerator generator = WorkbookGenerator.createSheet(type);
        generator.cell("A1").havingValue("default").row().height(-1);
        generator.cell("A2").havingValue("large").row().height(500);
        Sheet sheet = saveAndReopen(generator.createWorkbook()).getSheetAt(0);

        assertThat(sheet.getRow(0).getHeightInPoints()).isEqualTo(sheet.getDefaultRowHeightInPoints());
        assertThat(sheet.getRow(1).getHeightInPoints()).isEqualTo(409.5f);
    }

    @ParameterizedTest
    @EnumSource(WorkbookType.class)
    void writesTheSmallestAndLargestWidthAndHeight(WorkbookType type) {
        SheetGenerator generator = WorkbookGenerator.createSheet(type);
        generator.cell("A1").havingValue("large").cellWidth(255).row().height(409.5f);
        generator.cell("B2").havingValue("none").cellWidth(0).row().height(0);
        Sheet sheet = saveAndReopen(generator.createWorkbook()).getSheetAt(0);

        assertThat(sheet.getColumnWidth(0)).isEqualTo(255 * 256);
        assertThat(sheet.getColumnWidth(1)).isZero();
        assertThat(sheet.getRow(0).getHeightInPoints()).isEqualTo(409.5f);
        assertThat(sheet.getRow(1).getHeightInPoints()).isZero();
    }
}
