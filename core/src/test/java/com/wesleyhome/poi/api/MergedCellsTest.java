package com.wesleyhome.poi.api;

import com.wesleyhome.poi.api.report.AnnotatedReportConfiguration;
import com.wesleyhome.poi.api.report.ColumnConfiguration;
import com.wesleyhome.poi.api.report.ReportGenerator;
import org.apache.poi.ss.usermodel.BorderStyle;
import org.apache.poi.ss.usermodel.Cell;
import org.apache.poi.ss.usermodel.IndexedColors;
import org.apache.poi.ss.usermodel.Row;
import org.apache.poi.ss.usermodel.Sheet;
import org.apache.poi.ss.util.CellRangeAddress;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.EnumSource;

import java.util.List;
import java.util.function.Consumer;

import static com.wesleyhome.poi.api.assertions.WorkbookAssert.saveAndReopen;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatIllegalArgumentException;
import static org.assertj.core.api.Assertions.assertThatIllegalStateException;

/** Values that nobody could see, because they are under merged cells. */
class MergedCellsTest {
    private static final String HIDDEN = "The value in C2 on sheet 'Data' would be hidden under the merged cells B2:D2, but formulas would still use it. "
        + "Remove it, or merge fewer cells";

    record City(String name, int people) {
    }

    private static void assertRefused(WorkbookType type, String message, Consumer<SheetGenerator> cells) {
        SheetGenerator sheet = WorkbookGenerator.createSheet(type, "Data");
        cells.accept(sheet);
        assertThatIllegalStateException().isThrownBy(sheet::createWorkbook).withMessage(message);
    }

    @ParameterizedTest
    @EnumSource(WorkbookType.class)
    void cannotHideAValueInAnyOrderOfCalls(WorkbookType type) {
        assertRefused(type, HIDDEN, sheet -> {
            sheet.cell("C2").havingValue(7);
            sheet.cell("B2").havingValue("wide").mergeWithNextXCells(2);
        });
        assertRefused(type, HIDDEN, sheet -> {
            sheet.cell("B2").mergeWithNextXCells(2);
            sheet.cell("C2").withFormula("1+1");
        });
    }

    @Test
    void cannotHideAValueInTheLastOfThem() {
        assertRefused(WorkbookType.EXCEL_OPEN, HIDDEN.replace("C2", "D2"), sheet -> {
            sheet.cell("B2").mergeWithNextXCells(2);
            sheet.cell("C2");
            sheet.cell("D2").havingValue(false);
        });
    }

    @ParameterizedTest
    @EnumSource(WorkbookType.class)
    void cannotOverlapEvenWithoutValues(WorkbookType type) {
        assertRefused(type, "The merged cells B2:D2 and D2:E2 on sheet 'Data' overlap. Merge fewer cells", sheet -> {
            sheet.cell("D2").mergeWithNextXCells(1);
            sheet.cell("B2").mergeWithNextXCells(2);
        });
    }

    @ParameterizedTest
    @EnumSource(WorkbookType.class)
    void canHaveBlankAndStyledCellsUnderThem(WorkbookType type) {
        SheetGenerator sheet = WorkbookGenerator.createSheet(type, "Data");
        sheet.cell("A2").havingValue("left");
        sheet.cell("B2").havingValue("wide").withAllBorders(BorderStyle.THIN, IndexedColors.BLACK).mergeWithNextXCells(2);
        sheet.cell("C2").withAllBorders(BorderStyle.THIN, IndexedColors.BLACK);
        sheet.cell("D2").havingValue("gone").havingValue(null);
        sheet.cell("E2").havingValue("right");
        sheet.cell("C3").havingValue("below");

        Row row = saveAndReopen(sheet.createWorkbook()).getSheet("Data").getRow(1);

        assertThat(row.getSheet().getMergedRegions()).extracting(Object::toString).singleElement().asString().contains("B2:D2");
        assertThat(row.getCell(3).getCellStyle().getBorderRight()).isEqualTo(BorderStyle.THIN);
        assertThat(row.getCell(4).getStringCellValue()).isEqualTo("right");
    }

    @Test
    void canHaveAnEmptyTextUnderThem() {
        SheetGenerator sheet = WorkbookGenerator.createSheet("Data");
        sheet.cell("A1").havingValue("wide").mergeWithNextXCells(1).row().cell(1).havingValue("");

        assertThat(saveAndReopen(sheet.createWorkbook()).getSheet("Data").getMergedRegions()).hasSize(1);
    }

    @Test
    void inATableAreRefusedByTheTable() {
        SheetGenerator sheet = WorkbookGenerator.createSheet("Data");
        sheet.cell("A1").havingValue("Name").startTable();
        sheet.cell("B1").havingValue("Score");
        sheet.cell("B2").havingValue(1).endTable(TableStyle.NONE);
        sheet.cell("A2").havingValue("wide").mergeWithNextXCells(1);

        assertThatIllegalArgumentException().isThrownBy(sheet::createWorkbook)
            .withMessage("The table A1:B2 on sheet 'Data' cannot contain the merged cells A2:B2");
    }

    @Test
    void ofAReportCannotHideValuesThatAreAddedLater() {
        WorkbookGenerator workbook = WorkbookGenerator.createNewWorkbook();
        ReportGenerator.into(workbook).applyReport(List.of(new City("Oslo", 700_000)), City.class);
        workbook.sheet("City").cell("B1").havingValue("as of today");

        assertThatIllegalStateException().isThrownBy(workbook::createWorkbook)
            .withMessageContaining("B1 on sheet 'City'").withMessageContaining("A1:B1");
    }

    @Test
    void ofAReportGoBelowValuesThatAreThereAlready() {
        WorkbookGenerator workbook = WorkbookGenerator.createNewWorkbook();
        workbook.sheet("City").cell("B1").havingValue("as of today").cell("B3").havingValue("more");
        ReportGenerator.into(workbook).applyReport(List.of(new City("Oslo", 700_000)), City.class);

        Sheet sheet = saveAndReopen(workbook.createWorkbook()).getSheet("City");

        assertThat(sheet.getRow(0).getCell(1).getStringCellValue()).isEqualTo("as of today");
        assertThat(sheet.getMergedRegions()).extracting(region -> region.formatAsString()).containsExactly("A5:B5");
    }

    @Test
    void inTheRecordsOfAReportAreRefusedByItsTable() {
        ReportGenerator report = ReportGenerator.createReport(List.of(new City("Oslo", 700_000)), new AnnotatedReportConfiguration<>(City.class) {
            @Override
            public CellGenerator applyStyleAndValueToCell(CellGenerator cell, ColumnConfiguration<City> column, Object value) {
                CellGenerator written = super.applyStyleAndValueToCell(cell, column, value);
                return column.getPropertyName().equals("name") ? written.mergeWithNextXCells(1) : written;
            }
        });

        assertThatIllegalArgumentException().isThrownBy(report::createWorkbook)
            .withMessage("The table A3:B4 on sheet 'City' cannot contain the merged cells A4:B4");
    }

    @ParameterizedTest
    @CsvSource({"EXCEL_BIN, 253", "EXCEL_OPEN, 16381", "EXCEL_STREAM, 16381"})
    void refusesANumberOfCellsThatTheSheetDoesNotHave(WorkbookType type, int most) {
        CellGenerator cell = WorkbookGenerator.createSheet(type, "Data").cell("C2").havingValue("first");
        String message = "Cannot merge cell C2 on sheet 'Data' with the next %d cells: there are " + most + " on its right";

        assertThatIllegalArgumentException().isThrownBy(() -> cell.mergeWithNextXCells(most + 1)).withMessage(message, most + 1);
    }

    @ParameterizedTest
    @EnumSource(WorkbookType.class)
    void keepsTheValueOfACellThatIsMergedWithANegativeNumber(WorkbookType type) {
        CellGenerator cell = WorkbookGenerator.createSheet(type, "Data").cell("C2").havingValue("first").mergeWithNextXCells(-1);
        cell.nextCell().havingValue("second").mergeWithNextXCells(-5);

        Row row = saveAndReopen(cell.createWorkbook()).getSheet("Data").getRow(1);

        assertThat(row).extracting(Cell::getStringCellValue).containsExactly("first", "second");
        assertThat(row.getSheet().getMergedRegions()).isEmpty();
    }

    @ParameterizedTest
    @EnumSource(WorkbookType.class)
    void canReachTheLastColumn(WorkbookType type) {
        int last = type == WorkbookType.EXCEL_BIN ? 255 : 16_383;
        SheetGenerator sheet = WorkbookGenerator.createSheet(type, "Data").cell(0, last - 1).mergeWithNextXCells(1).sheet();
        sheet.cell(1, last).mergeWithNextXCells(0);

        assertThat(saveAndReopen(sheet.createWorkbook()).getSheet("Data").getMergedRegions()).singleElement()
            .returns(last, CellRangeAddress::getLastColumn);
    }
}
