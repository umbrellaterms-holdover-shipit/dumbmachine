package dumbmachine.core;

import org.junit.jupiter.api.Test;
import java.math.BigDecimal;
import java.math.BigInteger;
import java.time.Duration;
import static dumbmachine.core.GrammarToken.*;
import static org.junit.jupiter.api.Assertions.*;

class GrammarNumericLimitTest {
    private static Grammar passthrough() {
        return new Grammar().append(BEGIN_BLOCK).append(DECLARE_INTEGER)
                .append(RETURN).append(READ_SLOT, 0).append(END_BLOCK);
    }

    @Test void hugeCompactExponentRejectedBeforeIntegerAllocation() {
        var program = GrammarExecutor.compile(passthrough());
        for (String value : new String[]{"1E+1000000000", "1E-1000000000"}) {
            var result = assertTimeoutPreemptively(Duration.ofSeconds(2),
                    () -> program.execute(slot -> new BigDecimal(value), GrammarExecutor.DEFAULT_LIMITS));
            assertEquals(GrammarExecutor.Outcome.NUMERIC_LIMIT, result.outcome());
            assertTrue(Saturation.isScalar(result.value()));
            assertEquals(-1L, Double.doubleToRawLongBits(result.value().doubleValue()));
        }
    }

    @Test void intermediateGrowthStopsWithoutClampingOrWrapping() {
        var square = new Grammar().append(BEGIN_BLOCK).append(DECLARE_INTEGER)
                .append(RETURN).append(MULTIPLY).append(READ_SLOT, 0).append(READ_SLOT, 0).append(END_BLOCK);
        var result = GrammarExecutor.execute(square, slot -> new BigInteger("12345678"),
                new GrammarExecutor.Limits(100, 1000, 10));
        assertEquals(GrammarExecutor.Outcome.NUMERIC_LIMIT, result.outcome());
        var sufficient = GrammarExecutor.execute(square, slot -> new BigInteger("12345678"),
                new GrammarExecutor.Limits(100, 1000, 20));
        assertEquals(new BigInteger("152415765279684"), sufficient.value());
    }

    @Test void defaultBudgetKeepsOrdinaryArbitrarySizeIntegersExact() {
        var exact = BigInteger.TEN.pow(300).add(BigInteger.ONE);
        var result = GrammarExecutor.execute(passthrough(), slot -> exact, GrammarExecutor.DEFAULT_LIMITS);
        assertEquals(GrammarExecutor.Outcome.RETURNED, result.outcome());
        assertEquals(exact, result.value());
    }
}
