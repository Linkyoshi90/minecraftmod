package com.linkyoshi90.harmontide.block;

import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.neoforged.fml.ModList;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.function.Predicate;
import java.util.regex.Pattern;
import java.util.regex.PatternSyntaxException;
import java.util.stream.Stream;

/**
 * A small SQL-like filter for items (2026-12-22, the crafter filter's squares, block/CrafterFilterBlockEntity). A WHERE clause, case
 * doesn't matter, "where" and "item" in front of a field are allowed:
 * <pre>
 *   name like '%cheese%' and (tag = 'c:foods' or mod = 'pamhc2foodcore')
 *   item type = minecraft:bread
 *   source = farmersdelight and not name matches 'pie$'
 * </pre>
 * Fields: {@code name} (the item's name as shown, or its anvil name), {@code id} ("minecraft:bread"), {@code mod} or {@code source} (the mod it
 * comes from: its id "minecraft", or its display name), {@code tag} (its item tags: {@code tag = 'c:foods'} if it's in that tag, {@code tag like}
 * if any of its tags fits) and {@code type} (its id or one of its tags). Operators: {@code =} ({@code ==}), {@code !=} ({@code <>}), {@code like}
 * ({@code %} any run of characters, {@code _} one), {@code matches} (a regular expression, found anywhere), {@code in (a, b, ...)}, each also as
 * {@code not like}, {@code not matches}, {@code not in}; then {@code and}, {@code or}, {@code not} and brackets. {@code any} matches everything.
 * Values go in quotes, or bare when they're one word (pamhc2foodcore:cheeseitem, c:foods). {@link #parse} says what's wrong and where.
 */
public final class ItemQuery {
    /** A query that failed to parse: the message, and where in the text. */
    public static final class Error extends Exception {
        public final int at;

        Error(String message, int at) {
            super(message);
            this.at = at;
        }
    }

    private enum Field { NAME, ID, MOD, TAG, TYPE }

    private record Token(String text, boolean quoted, int at) {
        boolean is(String word) {
            return !this.quoted && this.text.equalsIgnoreCase(word);
        }
    }

    private final List<Token> tokens;
    private int pos;

    private ItemQuery(List<Token> tokens) {
        this.tokens = tokens;
    }

    /** The query as a test of items; empty text matches nothing. */
    public static Predicate<ItemStack> parse(String text) throws Error {
        List<Token> tokens = tokenize(text);
        if (tokens.isEmpty()) return s -> false;
        ItemQuery q = new ItemQuery(tokens);
        if (q.peek().is("where")) q.pos++;
        Predicate<ItemStack> p = q.or();
        if (q.pos < tokens.size()) throw new Error("didn't expect '" + q.peek().text() + "' here", q.peek().at());
        return p;
    }

    /** The query, or one that matches nothing when it doesn't parse. */
    public static Predicate<ItemStack> parseOrNothing(String text) {
        try {
            return parse(text);
        } catch (Error e) {
            return s -> false;
        }
    }

    // --- reading the words ----------------------------------------------------------------------------------------------

    private static List<Token> tokenize(String s) throws Error {
        List<Token> out = new ArrayList<>();
        int i = 0;
        while (i < s.length()) {
            char c = s.charAt(i);
            if (Character.isWhitespace(c)) {
                i++;
            } else if (c == '\'' || c == '"') {
                int end = s.indexOf(c, i + 1);
                if (end < 0) throw new Error("a quote isn't closed", i);
                out.add(new Token(s.substring(i + 1, end), true, i));
                i = end + 1;
            } else if (c == '(' || c == ')' || c == ',') {
                out.add(new Token(String.valueOf(c), false, i));
                i++;
            } else if (c == '=' || c == '!' || c == '<' || c == '>') {
                int start = i;
                while (i < s.length() && "=!<>".indexOf(s.charAt(i)) >= 0) i++;
                String op = s.substring(start, i);
                if (!op.equals("=") && !op.equals("==") && !op.equals("!=") && !op.equals("<>")) throw new Error("unknown operator '" + op + "'", start);
                out.add(new Token(op, false, start));
            } else {
                int start = i;
                while (i < s.length() && !Character.isWhitespace(s.charAt(i)) && "()',\"=!<>".indexOf(s.charAt(i)) < 0) i++;
                out.add(new Token(s.substring(start, i), false, start));
            }
        }
        return out;
    }

    private Token peek() {
        return this.pos < this.tokens.size() ? this.tokens.get(this.pos) : new Token("", false, this.tokens.isEmpty() ? 0 : this.tokens.get(this.tokens.size() - 1).at() + 1);
    }

    private boolean atEnd() {
        return this.pos >= this.tokens.size();
    }

    private Token next(String what) throws Error {
        if (this.atEnd()) throw new Error("expected " + what + " at the end", this.peek().at());
        return this.tokens.get(this.pos++);
    }

    // --- the grammar ----------------------------------------------------------------------------------------------------

    private Predicate<ItemStack> or() throws Error {
        Predicate<ItemStack> p = this.and();
        while (this.peek().is("or")) {
            this.pos++;
            p = p.or(this.and());
        }
        return p;
    }

    private Predicate<ItemStack> and() throws Error {
        Predicate<ItemStack> p = this.not();
        while (this.peek().is("and")) {
            this.pos++;
            p = p.and(this.not());
        }
        return p;
    }

    private Predicate<ItemStack> not() throws Error {
        if (this.peek().is("not")) {
            this.pos++;
            return this.not().negate();
        }
        return this.primary();
    }

    private Predicate<ItemStack> primary() throws Error {
        Token t = this.next("a field (name, id, mod, tag, type)");
        if (t.is("(")) {
            Predicate<ItemStack> p = this.or();
            if (!this.next("')'").is(")")) throw new Error("expected ')'", this.tokens.get(this.pos - 1).at());
            return p;
        }
        if (t.is("any") || t.is("true") || t.is("*")) return s -> true;
        if (t.is("item")) t = this.next("a field after 'item'");
        Field field = switch (t.quoted() ? "" : t.text().toLowerCase(Locale.ROOT)) {
            case "name" -> Field.NAME;
            case "id" -> Field.ID;
            case "mod", "source" -> Field.MOD;
            case "tag", "tags" -> Field.TAG;
            case "type" -> Field.TYPE;
            default -> throw new Error("unknown field '" + t.text() + "' (name, id, mod, tag or type)", t.at());
        };
        boolean negate = false;
        Token op = this.next("an operator (=, !=, like, matches, in)");
        if (op.is("not")) {
            negate = true;
            op = this.next("like, matches or in after 'not'");
            if (!op.is("like") && !op.is("matches") && !op.is("in")) throw new Error("expected like, matches or in after 'not'", op.at());
        }
        Predicate<String> test;
        if (op.is("=") || op.is("==")) {
            test = equalTo(this.value());
        } else if (op.is("!=") || op.is("<>")) {
            test = equalTo(this.value());
            negate = !negate;
        } else if (op.is("like")) {
            Token v = this.valueToken();
            test = like(v.text());
        } else if (op.is("matches")) {
            Token v = this.valueToken();
            try {
                Pattern pattern = Pattern.compile(v.text(), Pattern.CASE_INSENSITIVE);
                test = x -> pattern.matcher(x).find();
            } catch (PatternSyntaxException e) {
                throw new Error("that regular expression is broken: " + e.getDescription(), v.at());
            }
        } else if (op.is("in")) {
            if (!this.next("'('").is("(")) throw new Error("expected '(' after in", this.tokens.get(this.pos - 1).at());
            List<Predicate<String>> any = new ArrayList<>();
            do {
                any.add(equalTo(this.value()));
            } while (this.peek().is(",") && this.pos++ >= 0);
            if (!this.next("')'").is(")")) throw new Error("expected ')' to close the list", this.tokens.get(this.pos - 1).at());
            test = x -> any.stream().anyMatch(p -> p.test(x));
        } else {
            throw new Error("unknown operator '" + op.text() + "' (=, !=, like, matches, in)", op.at());
        }
        Predicate<ItemStack> p = field(field, test);
        return negate ? p.negate() : p;
    }

    private Token valueToken() throws Error {
        Token v = this.next("a value");
        if (!v.quoted() && (v.is("(") || v.is(")") || v.is(",") || v.is("and") || v.is("or"))) throw new Error("expected a value, not '" + v.text() + "'", v.at());
        return v;
    }

    private String value() throws Error {
        return this.valueToken().text();
    }

    // --- matching -------------------------------------------------------------------------------------------------------

    private static Predicate<String> equalTo(String value) {
        String v = value.startsWith("#") ? value.substring(1) : value;
        return x -> x.equalsIgnoreCase(v);
    }

    /** SQL's LIKE: % any run, _ one character, the whole text, case not minded. */
    static Predicate<String> like(String pattern) {
        StringBuilder re = new StringBuilder();
        for (char c : pattern.toCharArray()) {
            if (c == '%') re.append(".*");
            else if (c == '_') re.append('.');
            else re.append(Pattern.quote(String.valueOf(c)));
        }
        Pattern p = Pattern.compile(re.toString(), Pattern.CASE_INSENSITIVE | Pattern.DOTALL);
        return x -> p.matcher(x).matches();
    }

    /** The field's values for an item (several for tags and mods); true if any passes. */
    private static Predicate<ItemStack> field(Field field, Predicate<String> test) {
        return stack -> values(field, stack).anyMatch(test);
    }

    private static Stream<String> values(Field field, ItemStack stack) {
        ResourceLocation id = BuiltInRegistries.ITEM.getKey(stack.getItem());
        return switch (field) {
            case NAME -> Stream.of(stack.getHoverName().getString());
            case ID -> Stream.of(id.toString());
            case MOD -> Stream.of(id.getNamespace(), modName(id.getNamespace()));
            case TAG -> tags(stack);
            case TYPE -> Stream.concat(Stream.of(id.toString()), tags(stack));
        };
    }

    private static Stream<String> tags(ItemStack stack) {
        return stack.getTags().map(t -> t.location().toString());
    }

    private static String modName(String namespace) {
        if (namespace.equals("minecraft")) return "Minecraft";
        return ModList.get() == null ? namespace
                : ModList.get().getModContainerById(namespace).map(c -> c.getModInfo().getDisplayName()).orElse(namespace);
    }
}
