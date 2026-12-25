
package dumbmachine.core;

import java.util.ArrayList;
import java.util.List;

public final class GrammarValidator {

    public enum Status {
        COMPLETE,
        INCOMPLETE,
        INVALID
    }

    public enum ValueType {
        INTEGER,
        DECIMAL,
        BOOLEAN
    }

    public record Result(
            Status status,
            int position,
            String message
    ) {
        public boolean isComplete() {
            return status == Status.COMPLETE;
        }

        public boolean isValidPrefix() {
            return status != Status.INVALID;
        }
    }

    public static Result validate(Grammar grammar) {
        Parser parser = new Parser(grammar);

        try {
            parser.program();

            return new Result(
                    Status.COMPLETE,
                    parser.position,
                    "Complete grammar"
            );

        } catch (ValidationFailure failure) {
            return new Result(
                    failure.status,
                    failure.position,
                    failure.getMessage()
            );
        }
    }

    public static List<Grammar.Element> nextElements(
            Grammar grammar
    ) {
        Result result = validate(grammar);

        if (result.status() != Status.INCOMPLETE) {
            return List.of();
        }

        List<Grammar.Element> possibilities =
                new ArrayList<>();

        for (GrammarToken token : GrammarToken.values()) {

            if (token.requiresOperand()) {

                for (int slot = 0;
                     slot < grammar.getSlotCount();
                     slot++) {

                    Grammar.Element element =
                            new Grammar.Element(token, slot);

                    if (validate(grammar.append(element))
                            .isValidPrefix()) {

                        possibilities.add(element);
                    }
                }

            } else {

                Grammar.Element element =
                        new Grammar.Element(token);

                if (validate(grammar.append(element))
                        .isValidPrefix()) {

                    possibilities.add(element);
                }
            }
        }

        return List.copyOf(possibilities);
    }

    private static final class ValidationFailure
            extends RuntimeException {

        private final Status status;
        private final int position;

        private ValidationFailure(
                Status status,
                int position,
                String message
        ) {
            super(message);

            this.status = status;
            this.position = position;
        }
    }

    private static final class Parser {

        private final Grammar grammar;

        private final List<ValueType> slots =
                new ArrayList<>();

        private int position;

        private Parser(Grammar grammar) {
            this.grammar = grammar;
        }

        private void program() {

            expect(GrammarToken.BEGIN_BLOCK);

            // All slots are declared at function scope.

            while (hasNext()) {
                GrammarToken token = peek();

                if (token == GrammarToken.DECLARE_INTEGER) {
                    take();
                    slots.add(ValueType.INTEGER);

                } else if (
                        token == GrammarToken.DECLARE_DECIMAL
                ) {
                    take();
                    slots.add(ValueType.DECIMAL);

                } else {
                    break;
                }
            }

            boolean returns = blockContents();

            if (!returns) {
                invalid("Function may finish without returning");
            }

            if (hasNext()) {
                invalid("Unexpected data after function");
            }
        }

        private boolean block() {
            expect(GrammarToken.BEGIN_BLOCK);

            return blockContents();
        }

        private boolean blockContents() {

            boolean returns = false;

            while (true) {

                GrammarToken token = peek();

                if (token == GrammarToken.END_BLOCK) {
                    take();
                    return returns;
                }

                if (returns) {
                    invalid("Unreachable statement");
                }

                returns = statement();
            }
        }

        private boolean statement() {

            GrammarToken token = peek();

            return switch (token) {

                case RETURN -> {
                    take();

                    expressionNumeric();

                    yield true;
                }

                case SLEEP -> {
                    take();

                    expressionNumeric();

                    yield false;
                }

                case WHILE -> {
                    take();

                    expressionBoolean();

                    block();

                    // A loop is not guaranteed to execute.

                    yield false;
                }

                case IF -> {
                    take();

                    expressionBoolean();

                    boolean ifReturns = block();

                    boolean elseReturns = false;

                    if (hasNext()
                            && peek() == GrammarToken.ELSE) {

                        take();

                        elseReturns = block();
                    }

                    yield ifReturns && elseReturns;
                }

                case BEGIN_BLOCK -> block();

                default -> throw failure(
                        Status.INVALID,
                        "Expected statement, found " + token
                );
            };
        }

        private ValueType expressionNumeric() {

            if (!canProduceNumeric(peek())) {
                invalid("Expected numerical expression");
            }

            ValueType type = expression();

            if (type == ValueType.BOOLEAN) {
                invalid("Expected numerical value");
            }

            return type;
        }

        private ValueType expressionBoolean() {

            if (!canProduceBoolean(peek())) {
                invalid("Expected Boolean expression");
            }

            ValueType type = expression();

            if (type != ValueType.BOOLEAN) {
                invalid("Expected Boolean value");
            }

            return type;
        }

        private ValueType expression() {

            GrammarToken token = peek();

            return switch (token) {

                case READ_SLOT -> readSlot();

                case ADD,
                     SUBTRACT,
                     MULTIPLY,
                     DIVIDE,
                     MODULO -> {

                    take();

                    ValueType left = expressionNumeric();
                    ValueType right = expressionNumeric();

                    yield promote(left, right);
                }

                case NEGATE -> {
                    take();

                    yield expressionNumeric();
                }

                case FLOOR,
                     CEIL,
                     ROUND,
                     TO_INTEGER -> {

                    take();

                    expressionNumeric();

                    yield ValueType.INTEGER;
                }

                case TO_DECIMAL -> {
                    take();

                    expressionNumeric();

                    yield ValueType.DECIMAL;
                }

                case EQUAL,
                     NOT_EQUAL,
                     LESS_THAN,
                     LESS_THAN_OR_EQUAL,
                     GREATER_THAN,
                     GREATER_THAN_OR_EQUAL -> {

                    take();

                    expressionNumeric();
                    expressionNumeric();

                    yield ValueType.BOOLEAN;
                }

                case AND, OR -> {
                    take();

                    expressionBoolean();
                    expressionBoolean();

                    yield ValueType.BOOLEAN;
                }

                case NOT -> {
                    take();

                    expressionBoolean();

                    yield ValueType.BOOLEAN;
                }

                default -> throw failure(
                        Status.INVALID,
                        "Expected expression, found " + token
                );
            };
        }

        private ValueType readSlot() {

            Grammar.Element element = take();

            int slot = element.operand();

            if (slot < 0 || slot >= slots.size()) {
                invalid("Undeclared slot: " + slot);
            }

            return slots.get(slot);
        }

        private ValueType promote(
                ValueType left,
                ValueType right
        ) {
            if (left == ValueType.DECIMAL
                    || right == ValueType.DECIMAL) {

                return ValueType.DECIMAL;
            }

            return ValueType.INTEGER;
        }

        private boolean canProduceNumeric(
                GrammarToken token
        ) {
            return switch (token) {

                case READ_SLOT,
                     ADD,
                     SUBTRACT,
                     MULTIPLY,
                     DIVIDE,
                     MODULO,
                     NEGATE,
                     FLOOR,
                     CEIL,
                     ROUND,
                     TO_INTEGER,
                     TO_DECIMAL -> true;

                default -> false;
            };
        }

        private boolean canProduceBoolean(
                GrammarToken token
        ) {
            return switch (token) {

                case EQUAL,
                     NOT_EQUAL,
                     LESS_THAN,
                     LESS_THAN_OR_EQUAL,
                     GREATER_THAN,
                     GREATER_THAN_OR_EQUAL,
                     AND,
                     OR,
                     NOT -> true;

                default -> false;
            };
        }

        private boolean hasNext() {
            return position < grammar.size();
        }

        private GrammarToken peek() {

            if (!hasNext()) {
                throw failure(
                        Status.INCOMPLETE,
                        "Expected additional token"
                );
            }

            return grammar.get(position).token();
        }

        private Grammar.Element take() {

            peek();

            return grammar.get(position++);
        }

        private void expect(GrammarToken expected) {

            GrammarToken actual = peek();

            if (actual != expected) {
                invalid(
                        "Expected " + expected
                                + ", found " + actual
                );
            }

            take();
        }

        private void invalid(String message) {
            throw failure(Status.INVALID, message);
        }

        private ValidationFailure failure(
                Status status,
                String message
        ) {
            return new ValidationFailure(
                    status,
                    position,
                    message
            );
        }
    }
}
