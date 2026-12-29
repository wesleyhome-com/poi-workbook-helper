package com.wesleyhome.poi.api.internal;

import com.wesleyhome.poi.api.TotalsRowFunction;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.parallel.ResourceLock;
import org.junit.jupiter.api.parallel.Resources;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import java.util.Locale;

import static org.assertj.core.api.Assertions.assertThat;

class TotalsRowFunctionsTest {

    @Test
    @ResourceLock(Resources.LOCALE)
    void usesAsciiDigitsForTheSubtotalFunctionNumber() {
        Locale original = Locale.getDefault(Locale.Category.FORMAT);
        try {
            Locale.setDefault(Locale.Category.FORMAT, Locale.forLanguageTag("ar-EG"));
            assertThat(TotalsRowFunctions.toFormula(TotalsRowFunction.SUM, "A2:A4")).isEqualTo("SUBTOTAL(109,A2:A4)");
        } finally {
            Locale.setDefault(Locale.Category.FORMAT, original);
        }
    }

    /** The names in the file format, as the specification has them. */
    @ParameterizedTest
    @CsvSource({"NONE, none", "SUM, sum", "MIN, min", "MAX, max", "AVERAGE, average", "COUNT, count", "STD_DEV, stdDev"})
    void translatesToTheFileFormat(TotalsRowFunction function, String name) {
        assertThat(TotalsRowFunctions.toFileFormat(function)).hasToString(name);
    }
}
