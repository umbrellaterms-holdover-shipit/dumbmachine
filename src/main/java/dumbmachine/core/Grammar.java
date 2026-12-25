
package dumbmachine.core;

import java.nio.ByteBuffer;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Objects;

public final class Grammar {

    public record Element(
            GrammarToken token,
            Integer operand
    ) {
        public Element {
            Objects.requireNonNull(token);

            if (token.requiresOperand()) {
                if (operand == null || operand < 0) {
                    throw new IllegalArgumentException(
                            token + " requires a nonnegative operand"
                    );
                }
            } else if (operand != null) {
                throw new IllegalArgumentException(
                        token + " does not accept an operand"
                );
            }
        }

        public Element(GrammarToken token) {
            this(token, null);
        }

        @Override
        public String toString() {
            return operand == null
                    ? token.name()
                    : token.name() + "(" + operand + ")";
        }
    }

    private final List<Element> elements;
    private final Identity identity;

    public Grammar() {
        this(List.of());
    }

    public Grammar(List<Element> elements) {
        this.elements = List.copyOf(elements);
        this.identity = Identity.hash(toBytes());
    }

    public Grammar(Element... elements) {
        this(Arrays.asList(elements));
    }

    public Grammar append(GrammarToken token) {
        return append(new Element(token));
    }

    public Grammar append(GrammarToken token, int operand) {
        return append(new Element(token, operand));
    }

    public Grammar append(Element element) {
        var next = new ArrayList<>(elements);

        next.add(element);

        return new Grammar(next);
    }

    public Grammar insert(int position, Element element) {
        var next = new ArrayList<>(elements);

        next.add(position, element);

        return new Grammar(next);
    }

    public Grammar replace(int position, Element element) {
        var next = new ArrayList<>(elements);

        next.set(position, element);

        return new Grammar(next);
    }

    public Grammar remove(int position) {
        var next = new ArrayList<>(elements);

        next.remove(position);

        return new Grammar(next);
    }

    public Grammar concatenate(Grammar other) {
        var next = new ArrayList<>(elements);

        next.addAll(other.elements);

        return new Grammar(next);
    }

    public Grammar prefix(int length) {
        return new Grammar(elements.subList(0, length));
    }

    public Element get(int position) {
        return elements.get(position);
    }

    public List<Element> getElements() {
        return elements;
    }

    public Identity getIdentity() {
        return identity;
    }

    public int size() {
        return elements.size();
    }

    public boolean isEmpty() {
        return elements.isEmpty();
    }

    public int getSlotCount() {
        int count = 0;

        for (Element element : elements) {
            switch (element.token()) {
                case DECLARE_INTEGER, DECLARE_DECIMAL -> count++;
                default -> {}
            }
        }

        return count;
    }

    public byte[] toBytes() {
        // Four bytes for the element count.
        // Four bytes for each token.
        // Four additional bytes for each required operand.

        int size = Integer.BYTES;

        for (Element element : elements) {
            size = Math.addExact(size, Integer.BYTES);

            if (element.token().requiresOperand()) {
                size = Math.addExact(size, Integer.BYTES);
            }
        }

        ByteBuffer buffer = ByteBuffer.allocate(size);

        buffer.putInt(elements.size());

        for (Element element : elements) {
            buffer.putInt(element.token().ordinal());

            if (element.token().requiresOperand()) {
                buffer.putInt(element.operand());
            }
        }

        return buffer.array();
    }

    public static Grammar fromBytes(byte[] bytes) {
        ByteBuffer buffer = ByteBuffer.wrap(bytes);

        if (buffer.remaining() < Integer.BYTES) {
            throw new IllegalArgumentException(
                    "Missing grammar length"
            );
        }

        int count = buffer.getInt();

        if (count < 0
                || count > buffer.remaining() / Integer.BYTES) {
            throw new IllegalArgumentException(
                    "Invalid grammar length"
            );
        }

        GrammarToken[] vocabulary = GrammarToken.values();

        List<Element> elements = new ArrayList<>(count);

        for (int i = 0; i < count; i++) {
            if (buffer.remaining() < Integer.BYTES) {
                throw new IllegalArgumentException(
                        "Incomplete token at position " + i
                );
            }

            int ordinal = buffer.getInt();

            if (ordinal < 0 || ordinal >= vocabulary.length) {
                throw new IllegalArgumentException(
                        "Unknown token at position " + i
                );
            }

            GrammarToken token = vocabulary[ordinal];

            if (token.requiresOperand()) {
                if (buffer.remaining() < Integer.BYTES) {
                    throw new IllegalArgumentException(
                            "Missing operand at position " + i
                    );
                }

                elements.add(
                        new Element(token, buffer.getInt())
                );
            } else {
                elements.add(new Element(token));
            }
        }

        if (buffer.hasRemaining()) {
            throw new IllegalArgumentException(
                    "Unexpected trailing grammar data"
            );
        }

        return new Grammar(elements);
    }

    @Override
    public boolean equals(Object other) {
        return other instanceof Grammar grammar
                && elements.equals(grammar.elements);
    }

    @Override
    public int hashCode() {
        return elements.hashCode();
    }

    @Override
    public String toString() {
        var text = new StringBuilder();

        for (int i = 0; i < elements.size(); i++) {
            if (i > 0) {
                text.append('\n');
            }

            text.append(elements.get(i));
        }

        return text.toString();
    }
}
