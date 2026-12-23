package dumbmachine.core;

import java.util.Set;

/**
 * Conservative executable subset for recursively generated CLIPS.
 * No arbitrary functions, external I/O, construct loading or procedural loops.
 * This is not a native-code sandbox.
 */
final class RuleSafety {
    private static final Set<String> CONSTRUCTS = Set.of(
            "deftemplate", "deffacts", "defrule"
    );

    private static final Set<String> HEADS = Set.of(
            "slot", "multislot", "type", "default", "default-dynamic",
            "allowed-values", "allowed-symbols", "allowed-strings",
            "allowed-integers", "range", "cardinality",
            "token", "color", "substitute", "forbidden", "has-color",
            "index", "surface", "length", "value", "position", "replacement",
            "declare", "salience", "test", "not", "and", "or", "exists",
            "logical", "forall", "assert", "retract", "modify", "duplicate",
            "eq", "neq", "=", "<>", "<", ">", "<=", ">=",
            "+", "-", "*", "/", "div", "mod", "abs", "min", "max",
            "str-length", "str-cat", "sym-cat", "sub-string", "str-index",
            "str-compare", "lowcase", "upcase", "integerp", "numberp",
            "stringp", "symbolp", "length$", "member$", "nth$", "create$"
    );

    private RuleSafety() {}

    static boolean permits(String source) {
        if (source.indexOf(0) >= 0) return false;
        int depth = 0;
        boolean hasConstruct = false;
        boolean head = false;

        for (int i = 0; i < source.length();) {
            char c = source.charAt(i);
            if (Character.isWhitespace(c)) {
                i++;
            } else if (c == ';') {
                while (i < source.length() && source.charAt(i) != '\n' && source.charAt(i) != '\r') i++;
            } else if (c == '(') {
                if (head || ++depth > 64) return false;
                head = true;
                i++;
            } else if (c == ')') {
                if (head || --depth < 0) return false;
                i++;
            } else if (c == '"') {
                if (head || depth == 0) return false;
                i++;
                boolean closed = false;
                while (i < source.length()) {
                    char next = source.charAt(i++);
                    if (next == '\\' && i < source.length()) i++;
                    else if (next == '"') {
                        closed = true;
                        break;
                    }
                }
                if (!closed) return false;
            } else {
                int start = i++;
                while (i < source.length()) {
                    char next = source.charAt(i);
                    if (Character.isWhitespace(next) || next == '(' ||
                            next == ')' || next == '"' || next == ';') break;
                    i++;
                }
                String atom = source.substring(start, i);
                if (depth == 0) return false;
                if (head) {
                    if (depth == 1) {
                        if (!CONSTRUCTS.contains(atom)) return false;
                        hasConstruct = true;
                    } else if (!(HEADS.contains(atom) ||
                            atom.matches("theory-[a-zA-Z0-9_-]+"))) {
                        return false;
                    }
                    head = false;
                }
            }
        }
        return hasConstruct && depth == 0 && !head;
    }
}
