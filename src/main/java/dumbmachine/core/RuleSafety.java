
package dumbmachine.core;

import java.util.*;

final class RuleSafety {

    private static final Set<String> FUNCTIONS = Set.of(
            "eq", "neq", "=", "<>", "<", ">", "<=", ">=",
            "+", "-", "*", "/", "div", "mod", "abs", "min", "max",
            "and", "or", "not",
            "str-length", "str-cat", "sym-cat",
            "sub-string", "str-index", "str-compare",
            "lowcase", "upcase",
            "integerp", "numberp", "stringp", "symbolp",
            "length$", "member$", "nth$", "create$"
    );

    private static final Set<String> STATIC_FACETS = Set.of(
            "type", "allowed-values", "allowed-symbols",
            "allowed-strings", "allowed-integers",
            "allowed-floats", "allowed-numbers",
            "range", "cardinality"
    );

    private record Atom(String value, boolean quoted) {}

    private final Map<String, Set<String>> templates = new HashMap<>();

    private RuleSafety() {}

    // Public interface

    static boolean permits(String source) {
        return rejectionReason(source) == null;
    }

    static String rejectionReason(String source) {

        try {
            var safety = new RuleSafety();
            var expressions = parse(source);

            require(!expressions.isEmpty(), "Empty ruleset");

            // Discover vocabulary before inspecting its usage.
            for (Object expression : expressions) {
                var form = list(expression);

                if (head(form).equals("deftemplate")) {
                    safety.discoverTemplate(form);
                }
            }

            for (Object expression : expressions) {
                safety.inspectConstruct(list(expression));
            }

            return null;

        } catch (IllegalArgumentException e) {
            return e.getMessage();
        }
    }

    // Vocabulary discovery

    private void discoverTemplate(List<?> form) {

        require(form.size() >= 2, "Missing template name");

        String name = symbol(form.get(1));
        Set<String> slots = new HashSet<>();

        for (int i = 2; i < form.size(); i++) {

            if (isQuoted(form.get(i))) continue;

            var slot = list(form.get(i));
            String kind = head(slot);

            require(
                    kind.equals("slot") || kind.equals("multislot"),
                    "Unsupported template declaration: " + kind
            );

            require(slot.size() >= 2, "Missing slot name");

            slots.add(symbol(slot.get(1)));
        }

        require(
                !templates.containsKey(name),
                "Duplicate template: " + name
        );

        templates.put(name, slots);
    }

    // Top-level constructs

    private void inspectConstruct(List<?> form) {

        switch (head(form)) {

            case "deftemplate" -> inspectTemplate(form);

            case "deffacts" -> {

                require(form.size() >= 2, "Missing deffacts name");
                symbol(form.get(1));

                for (int i = 2; i < form.size(); i++) {
                    if (!isQuoted(form.get(i))) {
                        inspectFact(list(form.get(i)));
                    }
                }
            }

            case "defrule" -> inspectRule(form);

            default -> reject(
                    "Unsupported construct: " + head(form)
            );
        }
    }

    private void inspectTemplate(List<?> form) {

        for (int i = 2; i < form.size(); i++) {

            if (isQuoted(form.get(i))) continue;

            var slot = list(form.get(i));

            for (int j = 2; j < slot.size(); j++) {

                var facet = list(slot.get(j));
                String name = head(facet);

                if (STATIC_FACETS.contains(name)) {

                    for (int k = 1; k < facet.size(); k++) {
                        require(
                                facet.get(k) instanceof Atom,
                                "Unexpected expression in " + name
                        );
                    }

                } else if (name.equals("default")
                        || name.equals("default-dynamic")) {

                    inspectArguments(facet, 1);

                } else {
                    reject("Unsupported slot facet: " + name);
                }
            }
        }
    }

    // Rules

    private void inspectRule(List<?> form) {

        require(form.size() >= 2, "Missing rule name");
        symbol(form.get(1));

        boolean action = false;

        for (int i = 2; i < form.size(); i++) {

            Object item = form.get(i);

            if (isSymbol(item, "=>")) {
                require(!action, "Duplicate rule separator");
                action = true;
                continue;
            }

            if (action) {

                inspectAction(list(item));

            } else if (item instanceof List<?>) {

                inspectCondition(list(item));

            } else {

                // Rule comments and fact-address bindings:
                // ?fact <- (token ...)
                require(
                        isQuoted(item)
                                || isSymbol(item, "<-")
                                || symbol(item).startsWith("?"),
                        "Unexpected rule condition: " + item
                );
            }
        }

        require(action, "Missing rule separator");
    }

    private void inspectCondition(List<?> form) {

        switch (head(form)) {

            case "test" -> inspectArguments(form, 1);

            case "and", "or", "not",
                 "exists", "forall", "logical" -> {

                for (int i = 1; i < form.size(); i++) {
                    inspectCondition(list(form.get(i)));
                }
            }

            case "declare" -> {

                for (int i = 1; i < form.size(); i++) {

                    var declaration = list(form.get(i));

                    require(
                            head(declaration).equals("salience"),
                            "Unsupported rule declaration"
                    );

                    inspectArguments(declaration, 1);
                }
            }

            default -> inspectFact(form);
        }
    }

    // Facts and patterns

    private void inspectFact(List<?> form) {

        String relation = head(form);
        Set<String> slots = templates.get(relation);

        if (slots == null) {

            // Ordered facts have no declared slots.
            // Their relation names are unrestricted.
            inspectArguments(form, 1);
            return;
        }

        for (int i = 1; i < form.size(); i++) {

            var slot = list(form.get(i));
            String name = head(slot);

            require(
                    slots.contains(name),
                    "Unknown slot " + name + " in " + relation
            );

            inspectArguments(slot, 1);
        }
    }

    // Executable actions

    private void inspectAction(List<?> form) {

        switch (head(form)) {

            case "assert" -> {

                for (int i = 1; i < form.size(); i++) {
                    inspectFact(list(form.get(i)));
                }
            }

            case "retract", "bind" ->
                    inspectArguments(form, 1);

            case "modify", "duplicate" -> {

                require(form.size() >= 2, "Missing fact address");

                inspectExpression(form.get(1));

                for (int i = 2; i < form.size(); i++) {

                    // The head is a slot name, not a function.
                    var slot = list(form.get(i));
                    head(slot);
                    inspectArguments(slot, 1);
                }
            }

            default -> inspectExpression(form);
        }
    }

    private void inspectExpression(Object expression) {

        if (expression instanceof Atom) return;

        var form = list(expression);
        String function = head(form);

        require(
                FUNCTIONS.contains(function),
                "Prohibited or unsupported function: " + function
        );

        inspectArguments(form, 1);
    }

    private void inspectArguments(List<?> form, int start) {

        for (int i = start; i < form.size(); i++) {
            inspectExpression(form.get(i));
        }
    }

    // Nested expression parser

    private static List<Object> parse(String source) {

        require(source.indexOf(0) < 0, "Null character in source");

        List<Object> root = new ArrayList<>();
        Deque<List<Object>> stack = new ArrayDeque<>();

        stack.push(root);

        for (int i = 0; i < source.length();) {

            char c = source.charAt(i);

            if (Character.isWhitespace(c)) {
                i++;
                continue;
            }

            if (c == ';') {

                while (i < source.length()
                        && source.charAt(i) != '\n'
                        && source.charAt(i) != '\r') {
                    i++;
                }

                continue;
            }

            if (c == '(') {

                require(stack.size() < 65, "Excessive nesting");

                List<Object> form = new ArrayList<>();

                stack.peek().add(form);
                stack.push(form);

                i++;
                continue;
            }

            if (c == ')') {

                require(
                        stack.size() > 1,
                        "Unexpected closing parenthesis"
                );

                stack.pop();

                i++;
                continue;
            }

            if (c == '"') {

                StringBuilder value = new StringBuilder();
                boolean closed = false;

                i++;

                while (i < source.length()) {

                    char next = source.charAt(i++);

                    if (next == '\\' && i < source.length()) {

                        value.append(source.charAt(i++));

                    } else if (next == '"') {

                        closed = true;
                        break;

                    } else {

                        value.append(next);
                    }
                }

                require(closed, "Unterminated string");

                stack.peek().add(
                        new Atom(value.toString(), true)
                );

                continue;
            }

            int start = i++;

            while (i < source.length()) {

                char next = source.charAt(i);

                if (Character.isWhitespace(next)
                        || next == '('
                        || next == ')'
                        || next == '"'
                        || next == ';') {
                    break;
                }

                i++;
            }

            stack.peek().add(
                    new Atom(source.substring(start, i), false)
            );
        }

        require(stack.size() == 1, "Unclosed parenthesis");

        return root;
    }

    // Utilities

    private static List<?> list(Object value) {

        if (value instanceof List<?> form) {
            return form;
        }

        throw new IllegalArgumentException(
                "Expected parenthesized expression"
        );
    }

    private static String head(List<?> form) {

        require(!form.isEmpty(), "Empty expression");

        return symbol(form.getFirst());
    }

    private static String symbol(Object value) {

        if (value instanceof Atom atom && !atom.quoted()) {
            return atom.value();
        }

        throw new IllegalArgumentException("Expected symbol");
    }

    private static boolean isQuoted(Object value) {
        return value instanceof Atom atom && atom.quoted();
    }

    private static boolean isSymbol(Object value, String expected) {

        return value instanceof Atom atom
                && !atom.quoted()
                && atom.value().equals(expected);
    }

    private static void require(boolean condition, String message) {

        if (!condition) reject(message);
    }

    private static void reject(String message) {
        throw new IllegalArgumentException(message);
    }
}
