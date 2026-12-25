
package dumbmachine.core;

import java.math.BigInteger;
import java.math.BigDecimal;
import java.math.MathContext;
import java.math.RoundingMode;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicBoolean;

public final class GrammarExecutor {

    public static final MathContext PRECISION =
            new MathContext(34, RoundingMode.HALF_EVEN);

    // Execution resource budget, not numeric precision. BigInteger and
    // DECIMAL128 semantics are unchanged inside the admitted range.
    public static final int DEFAULT_NUMERIC_DIGITS = 4096;
    public static final int MAX_NUMERIC_DIGITS = 65_536;
    public static final Limits DEFAULT_LIMITS =
            new Limits(100_000, 5_000, DEFAULT_NUMERIC_DIGITS);

    public enum Outcome {
        RETURNED,
        OPERATION_LIMIT,
        NUMERIC_LIMIT,
        TIME_LIMIT,
        CANCELLED,
        ERROR
    }

    public record Limits(
            long maxOperations,
            long timeoutMillis,
            int maxNumericDigits
    ) {
        public Limits(long maxOperations, long timeoutMillis) {
            this(maxOperations, timeoutMillis, DEFAULT_NUMERIC_DIGITS);
        }

        public Limits {
            if (maxNumericDigits <= 0 || maxNumericDigits > MAX_NUMERIC_DIGITS) {
                throw new IllegalArgumentException("Numeric digit budget must be 1–" + MAX_NUMERIC_DIGITS);
            }

            if (maxOperations <= 0) {
                throw new IllegalArgumentException(
                        "Operation limit must be positive"
                );
            }

            if (timeoutMillis <= 0
                    || timeoutMillis >
                    Long.MAX_VALUE / 1_000_000L) {

                throw new IllegalArgumentException(
                        "Invalid execution timeout"
                );
            }
        }
    }

    public record Result(
            Outcome outcome,
            Number value,
            long operations,
            long elapsedNanos,
            String message
    ) {

        public boolean succeeded() {
            return outcome == Outcome.RETURNED;
        }

        public double elapsedMillis() {
            return elapsedNanos / 1_000_000.0;
        }
    }

    public static final class Cancellation {

        private final AtomicBoolean cancelled =
                new AtomicBoolean(false);

        public void cancel() {
            cancelled.set(true);
        }

        public boolean isCancelled() {
            return cancelled.get();
        }
    }

    @FunctionalInterface
    public interface SlotSource {
        Number read(int slot);
    }

    @FunctionalInterface
    private interface Expression {
        Object evaluate(Context context)
                throws InterruptedException;
    }

    @FunctionalInterface
    private interface Statement {
        Number execute(Context context)
                throws InterruptedException;
    }

    private static final class ExecutionHalt
            extends RuntimeException {

        private final Outcome outcome;

        private ExecutionHalt(
                Outcome outcome,
                String message
        ) {
            super(message);
            this.outcome = outcome;
        }
    }

    private static final class Context {

        private final SlotSource source;
        private final Limits limits;
        private final Cancellation cancellation;

        private final long started;
        private final long timeoutNanos;

        private long operations;

        private Context(
                SlotSource source,
                Limits limits,
                Cancellation cancellation
        ) {
            this.source = Objects.requireNonNull(source);
            this.limits = Objects.requireNonNull(limits);

            this.cancellation =
                    Objects.requireNonNull(cancellation);

            this.timeoutNanos =
                    TimeUnit.MILLISECONDS.toNanos(
                            limits.timeoutMillis()
                    );

            this.started = System.nanoTime();
        }

        private long elapsedNanos() {
            return System.nanoTime() - started;
        }

        private long remainingNanos() {
            return timeoutNanos - elapsedNanos();
        }

        private void check()
                throws InterruptedException {

            if (Thread.currentThread().isInterrupted()) {
                throw new InterruptedException(
                        "Execution interrupted"
                );
            }

            if (cancellation.isCancelled()) {
                throw new ExecutionHalt(
                        Outcome.CANCELLED,
                        "Execution cancelled"
                );
            }

            if (remainingNanos() <= 0) {
                throw new ExecutionHalt(
                        Outcome.TIME_LIMIT,
                        "Execution time limit reached"
                );
            }
        }

        private void step()
                throws InterruptedException {

            check();

            if (operations >= limits.maxOperations()) {
                throw new ExecutionHalt(
                        Outcome.OPERATION_LIMIT,
                        "Execution operation limit reached"
                );
            }

            operations++;
        }

        private Number read(int slot)
                throws InterruptedException {

            check();

            Number value = Objects.requireNonNull(
                    source.read(slot),
                    "Slot " + slot + " has no value"
            );

            // Decode the wire representation before converting to an integer
            // or decimal. Saturation is a real numeric operand, not a NaN.
            value = Saturation.decode(value);
            checkNumeric(value);
            check();

            return value;
        }

        /**
         * Check operands before any conversion or arithmetic, and results
         * before they can be used by the next expression. In particular,
         * 1E+1000000000 is compact as a decimal but enormous as an integer.
         * A timeout alone cannot interrupt that allocation inside BigDecimal.
         */
        private void checkNumeric(Object value) {
            int digits = limits.maxNumericDigits();
            // A conservative bit-length estimate avoids constructing a large
            // base-ten string. Exact decimal precision is checked separately.
            long bits = (long) Math.ceil(digits * 3.321928094887362);
            boolean tooLarge = false;
            if (value instanceof BigInteger integer) {
                int size = integer.abs().bitLength();
                tooLarge = size > bits || (size == bits
                        && integer.abs().compareTo(BigInteger.TEN.pow(digits)) >= 0);
            } else if (value instanceof BigDecimal decimal) {
                long scale = decimal.scale();
                tooLarge = Math.abs(scale) > digits
                        || decimal.unscaledValue().bitLength() > bits;
                if (!tooLarge) {
                    int precision = decimal.precision();
                    tooLarge = precision > digits || (long) precision - scale > digits;
                }
            }
            if (tooLarge) {
                throw new ExecutionHalt(Outcome.NUMERIC_LIMIT,
                        "Numeric digit/scale budget exceeded (" + digits + ")");
            }
        }

        private void sleep(Number duration)
                throws InterruptedException {

            BigDecimal milliseconds =
                    exactDecimal(duration);

            if (milliseconds.signum() < 0) {
                throw new IllegalArgumentException(
                        "Negative sleep duration"
                );
            }

            // Sleep accepts arbitrary-precision durations.
            // It never sleeps beyond the execution budget.

            BigInteger requestedMillis = milliseconds
                    .setScale(0, RoundingMode.DOWN)
                    .toBigIntegerExact();

            BigInteger remaining = requestedMillis;

            while (remaining.signum() > 0) {

                check();

                long availableNanos = remainingNanos();

                if (availableNanos <= 0) {
                    check();
                }

                long availableMillis = Math.max(
                        1,
                        TimeUnit.NANOSECONDS.toMillis(
                                availableNanos
                        )
                );

                // Short sleep segments allow cooperative
                // cancellation without interrupting the thread.

                long chunk = remaining.min(
                        BigInteger.valueOf(
                                Math.min(25, availableMillis)
                        )
                ).longValueExact();

                Thread.sleep(chunk);

                remaining = remaining.subtract(
                        BigInteger.valueOf(chunk)
                );
            }

            check();
        }

        private Result result(
                Outcome outcome,
                Number value,
                String message
        ) {

            return new Result(
                    outcome,
                    outcome == Outcome.RETURNED ? Saturation.encodeScalar(value) : Saturation.SCALAR,
                    operations,
                    elapsedNanos(),
                    message
            );
        }
    }

    public static final class Program {

        private final Statement body;

        private final List<GrammarValidator.ValueType>
                slotTypes;

        private Program(
                Statement body,
                List<GrammarValidator.ValueType> slotTypes
        ) {
            this.body = body;
            this.slotTypes = List.copyOf(slotTypes);
        }

        public Result execute(
                SlotSource source,
                Limits limits,
                Cancellation cancellation
        ) {

            Context context = new Context(
                    source,
                    limits,
                    cancellation
            );

            try {

                context.check();

                Number result = body.execute(context);

                context.check();

                if (result == null) {
                    return context.result(
                            Outcome.ERROR,
                            null,
                            "Function finished without returning"
                    );
                }

                if (Saturation.exceedsScalarRange(result)) {
                    return context.result(Outcome.NUMERIC_LIMIT, null, "Scalar output exceeds representable range");
                }

                return context.result(
                        Outcome.RETURNED,
                        result,
                        "Function returned"
                );

            } catch (ExecutionHalt halt) {

                return context.result(
                        halt.outcome,
                        null,
                        halt.getMessage()
                );

            } catch (InterruptedException interrupted) {

                Thread.currentThread().interrupt();

                return context.result(
                        Outcome.CANCELLED,
                        null,
                        "Execution interrupted"
                );

            } catch (RuntimeException | StackOverflowError error) {

                String message = error.getMessage();

                return context.result(
                        Outcome.ERROR,
                        null,
                        error.getClass().getSimpleName()
                                + (message == null
                                ? ""
                                : ": " + message)
                );
            }
        }

        public Result execute(
                SlotSource source,
                Limits limits
        ) {
            return execute(
                    source,
                    limits,
                    new Cancellation()
            );
        }

        public Number execute(SlotSource source)
                throws InterruptedException {

            Result result = execute(
                    source,
                    DEFAULT_LIMITS
            );

            if (result.outcome() == Outcome.CANCELLED) {
                throw new InterruptedException(
                        result.message()
                );
            }

            return result.value();
        }

        public int getSlotCount() {
            return slotTypes.size();
        }

        public List<GrammarValidator.ValueType>
        getSlotTypes() {
            return slotTypes;
        }
    }

    public static Program compile(Grammar grammar) {

        GrammarValidator.Result validation =
                GrammarValidator.validate(grammar);

        if (!validation.isComplete()) {
            throw new IllegalArgumentException(
                    validation.status()
                            + " at position "
                            + validation.position()
                            + ": "
                            + validation.message()
            );
        }

        return new Compiler(grammar).compile();
    }

    public static Result execute(
            Grammar grammar,
            SlotSource source,
            Limits limits,
            Cancellation cancellation
    ) {

        return compile(grammar).execute(
                source,
                limits,
                cancellation
        );
    }

    public static Result execute(
            Grammar grammar,
            SlotSource source,
            Limits limits
    ) {

        return compile(grammar).execute(
                source,
                limits
        );
    }

    public static Number execute(
            Grammar grammar,
            SlotSource source
    ) throws InterruptedException {

        return compile(grammar).execute(source);
    }

    private static final class Compiler {

        private final Grammar grammar;

        private final List<GrammarValidator.ValueType>
                slotTypes = new ArrayList<>();

        private int position;

        private Compiler(Grammar grammar) {
            this.grammar = grammar;
        }

        private Program compile() {

            expect(GrammarToken.BEGIN_BLOCK);

            while (position < grammar.size()) {

                GrammarToken token = peek();

                if (token == GrammarToken.DECLARE_INTEGER) {

                    take();

                    slotTypes.add(
                            GrammarValidator.ValueType.INTEGER
                    );

                } else if (
                        token == GrammarToken.DECLARE_DECIMAL
                ) {

                    take();

                    slotTypes.add(
                            GrammarValidator.ValueType.DECIMAL
                    );

                } else {
                    break;
                }
            }

            Statement body = blockContents();

            return new Program(body, slotTypes);
        }

        private Statement block() {

            expect(GrammarToken.BEGIN_BLOCK);

            return blockContents();
        }

        private Statement blockContents() {

            List<Statement> statements = new ArrayList<>();

            while (peek() != GrammarToken.END_BLOCK) {
                statements.add(statement());
            }

            expect(GrammarToken.END_BLOCK);

            return context -> {

                context.check();

                for (Statement statement : statements) {

                    Number result =
                            statement.execute(context);

                    if (result != null) {
                        return result;
                    }
                }

                return null;
            };
        }

        private Statement statement() {

            GrammarToken token = take().token();

            Statement implementation = switch (token) {

                case RETURN -> {

                    Expression value = expression();

                    yield context ->
                            number(value.evaluate(context));
                }

                case SLEEP -> {

                    Expression duration = expression();

                    yield context -> {

                        context.sleep(number(
                                duration.evaluate(context)
                        ));

                        return null;
                    };
                }

                case WHILE -> {

                    Expression condition = expression();
                    Statement body = block();

                    yield context -> {

                        while (true) {

                            // Each loop iteration consumes
                            // an operation, even with an
                            // empty body.

                            context.step();

                            if (!bool(
                                    condition.evaluate(context)
                            )) {
                                break;
                            }

                            Number result =
                                    body.execute(context);

                            if (result != null) {
                                return result;
                            }
                        }

                        return null;
                    };
                }

                case IF -> {

                    Expression condition = expression();

                    Statement ifBody = block();

                    Statement elseBody;

                    if (position < grammar.size()
                            && peek() == GrammarToken.ELSE) {

                        take();

                        elseBody = block();

                    } else {
                        elseBody = context -> null;
                    }

                    yield context -> {

                        if (bool(
                                condition.evaluate(context)
                        )) {
                            return ifBody.execute(context);
                        }

                        return elseBody.execute(context);
                    };
                }

                case BEGIN_BLOCK -> blockContents();

                default -> throw new IllegalStateException(
                        "Unexpected statement: " + token
                );
            };

            return context -> {

                context.step();

                Number result =
                        implementation.execute(context);

                context.check();

                return result;
            };
        }

        private Expression expression() {

            Grammar.Element element = take();

            GrammarToken token = element.token();

            Expression implementation = switch (token) {

                case READ_SLOT -> {

                    int slot = element.operand();

                    GrammarValidator.ValueType type =
                            slotTypes.get(slot);

                    yield context -> {

                        Number value = context.read(slot);

                        if (type ==
                                GrammarValidator.ValueType.INTEGER) {

                            return integer(value);
                        }

                        return decimal(value);
                    };
                }

                case ADD,
                     SUBTRACT,
                     MULTIPLY,
                     DIVIDE,
                     MODULO -> {

                    Expression left = expression();
                    Expression right = expression();

                    yield context -> arithmetic(
                            token,
                            number(left.evaluate(context)),
                            number(right.evaluate(context))
                    );
                }

                case NEGATE -> {

                    Expression value = expression();

                    yield context -> negate(
                            number(value.evaluate(context))
                    );
                }

                case FLOOR,
                     CEIL,
                     ROUND,
                     TO_INTEGER,
                     TO_DECIMAL -> {

                    Expression value = expression();

                    yield context -> convert(
                            token,
                            number(value.evaluate(context))
                    );
                }

                case EQUAL,
                     NOT_EQUAL,
                     LESS_THAN,
                     LESS_THAN_OR_EQUAL,
                     GREATER_THAN,
                     GREATER_THAN_OR_EQUAL -> {

                    Expression left = expression();
                    Expression right = expression();

                    yield context -> compare(
                            token,
                            number(left.evaluate(context)),
                            number(right.evaluate(context))
                    );
                }

                case AND -> {

                    Expression left = expression();
                    Expression right = expression();

                    yield context ->
                            bool(left.evaluate(context))
                                    && bool(right.evaluate(context));
                }

                case OR -> {

                    Expression left = expression();
                    Expression right = expression();

                    yield context ->
                            bool(left.evaluate(context))
                                    || bool(right.evaluate(context));
                }

                case NOT -> {

                    Expression value = expression();

                    yield context ->
                            !bool(value.evaluate(context));
                }

                default -> throw new IllegalStateException(
                        "Unexpected expression: " + token
                );
            };

            return context -> {

                context.step();

                Object result =
                        implementation.evaluate(context);

                context.checkNumeric(result);
                context.check();

                return result;
            };
        }

        private GrammarToken peek() {
            return grammar.get(position).token();
        }

        private Grammar.Element take() {
            return grammar.get(position++);
        }

        private void expect(GrammarToken expected) {

            GrammarToken actual = take().token();

            if (actual != expected) {
                throw new IllegalStateException(
                        "Expected " + expected
                                + ", found " + actual
                );
            }
        }
    }

    private static Number arithmetic(
            GrammarToken operation,
            Number left,
            Number right
    ) {

        if (left instanceof BigInteger a
                && right instanceof BigInteger b) {

            return switch (operation) {

                case ADD -> a.add(b);

                case SUBTRACT -> a.subtract(b);

                case MULTIPLY -> a.multiply(b);

                case DIVIDE -> a.divide(b);

                case MODULO -> a.remainder(b);

                default -> throw new IllegalArgumentException(
                        "Invalid arithmetic operation"
                );
            };
        }

        BigDecimal a = exactDecimal(left);
        BigDecimal b = exactDecimal(right);

        return switch (operation) {

            case ADD -> a.add(b, PRECISION);

            case SUBTRACT -> a.subtract(b, PRECISION);

            case MULTIPLY -> a.multiply(b, PRECISION);

            case DIVIDE -> a.divide(b, PRECISION);

            case MODULO -> a.remainder(b).round(PRECISION);

            default -> throw new IllegalArgumentException(
                    "Invalid arithmetic operation"
            );
        };
    }

    private static Number negate(Number value) {

        if (value instanceof BigInteger integer) {
            return integer.negate();
        }

        return exactDecimal(value).negate(PRECISION);
    }

    private static Number convert(
            GrammarToken operation,
            Number value
    ) {

        if (operation == GrammarToken.TO_DECIMAL) {
            return decimal(value);
        }

        if (value instanceof BigInteger integer) {
            return integer;
        }

        BigDecimal decimal = exactDecimal(value);

        return switch (operation) {

            case FLOOR -> decimal
                    .setScale(0, RoundingMode.FLOOR)
                    .toBigIntegerExact();

            case CEIL -> decimal
                    .setScale(0, RoundingMode.CEILING)
                    .toBigIntegerExact();

            case ROUND -> decimal
                    .add(new BigDecimal("0.5"))
                    .setScale(0, RoundingMode.FLOOR)
                    .toBigIntegerExact();

            case TO_INTEGER -> decimal.toBigInteger();

            default -> throw new IllegalArgumentException(
                    "Invalid conversion operation"
            );
        };
    }

    private static boolean compare(
            GrammarToken operation,
            Number left,
            Number right
    ) {

        int comparison;

        if (left instanceof BigInteger a
                && right instanceof BigInteger b) {

            comparison = a.compareTo(b);

        } else {

            comparison = exactDecimal(left)
                    .compareTo(exactDecimal(right));
        }

        return switch (operation) {

            case EQUAL -> comparison == 0;

            case NOT_EQUAL -> comparison != 0;

            case LESS_THAN -> comparison < 0;

            case LESS_THAN_OR_EQUAL -> comparison <= 0;

            case GREATER_THAN -> comparison > 0;

            case GREATER_THAN_OR_EQUAL -> comparison >= 0;

            default -> throw new IllegalArgumentException(
                    "Invalid comparison operation"
            );
        };
    }

    private static BigInteger integer(Number value) {

        if (value instanceof BigInteger integer) {
            return integer;
        }

        return exactDecimal(value).toBigInteger();
    }

    private static BigDecimal decimal(Number value) {
        return exactDecimal(value).round(PRECISION);
    }

    private static BigDecimal exactDecimal(Number value) {

        if (value instanceof BigDecimal decimal) {
            return decimal;
        }

        if (value instanceof BigInteger integer) {
            return new BigDecimal(integer);
        }

        if (value instanceof Byte
                || value instanceof Short
                || value instanceof Integer
                || value instanceof Long) {

            return BigDecimal.valueOf(value.longValue());
        }

        if (value instanceof Float floating) {

            if (!Float.isFinite(floating)) {
                throw new ArithmeticException(
                        "Non-finite numerical value"
                );
            }

            return new BigDecimal(Float.toString(floating));
        }

        if (value instanceof Double floating) {

            if (!Double.isFinite(floating)) {
                throw new ArithmeticException(
                        "Non-finite numerical value"
                );
            }

            return BigDecimal.valueOf(floating);
        }

        throw new IllegalArgumentException(
                "Unsupported number type: "
                        + value.getClass().getName()
        );
    }

    private static Number number(Object value) {

        if (value instanceof Number number) {
            return number;
        }

        throw new IllegalStateException(
                "Expected numerical value"
        );
    }

    private static boolean bool(Object value) {

        if (value instanceof Boolean bool) {
            return bool;
        }

        throw new IllegalStateException(
                "Expected Boolean value"
        );
    }
}
