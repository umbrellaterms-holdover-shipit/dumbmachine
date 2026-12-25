
package dumbmachine.core;

public enum GrammarToken {

    // Structure
    BEGIN_BLOCK,
    END_BLOCK,

    // Variable declarations
    DECLARE_INTEGER,
    DECLARE_DECIMAL,

    // Variable access
    READ_SLOT,

    // Control flow
    IF,
    ELSE,
    WHILE,
    RETURN,
    SLEEP,

    // Arithmetic
    ADD,
    SUBTRACT,
    MULTIPLY,
    DIVIDE,
    MODULO,
    NEGATE,

    // Comparisons
    EQUAL,
    NOT_EQUAL,
    LESS_THAN,
    LESS_THAN_OR_EQUAL,
    GREATER_THAN,
    GREATER_THAN_OR_EQUAL,

    // Boolean operations
    AND,
    OR,
    NOT,

    // Rounding
    FLOOR,
    CEIL,
    ROUND,

    // Numerical conversion
    TO_INTEGER,
    TO_DECIMAL;

    public boolean requiresOperand() {
        return this == READ_SLOT;
    }
}
