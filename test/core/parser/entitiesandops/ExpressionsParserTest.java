package core.parser.entitiesandops;

import org.junit.Test;
import pt.up.fe.comp.test.env.JmmTestEnv;

import static core.parser.RulesNames.EXPRESSION;

public class ExpressionsParserTest extends JmmTestEnv {

    public ExpressionsParserTest() {
        super("", "");
    }

    @Test
    public void arithmeticPrecedence() {
        setDescription("Parse arithmetic expression with precedence and parentheses");
        parseSnippet("1 + 2 * 3 - 4 / 2", EXPRESSION);
        parseSnippet("(1 + 2) * (3 - 4)", EXPRESSION);
    }

    @Test
    public void logicalAndRelational() {
        setDescription("Parse logical and relational operators combined");
        parseSnippet("a < 10 && b != 0 || !flag", EXPRESSION);
    }

    @Test
    public void arrayAccessAndLength() {
        setDescription("Parse array access and length expressions");
        parseSnippet("arr[0]", EXPRESSION);
        parseSnippet("arr.length", EXPRESSION);
    }

    @Test
    public void thisAndNewObject() {
        setDescription("Parse 'this' and object instantiation expressions");
        parseSnippet("this", EXPRESSION);
        parseSnippet("new Foo()", EXPRESSION);
    }

    @Test
    public void invalidDoubleOperator() {
        setDescription("Expression with two operators in a row should fail");
        parseSnippetWithErrors("1 + * 2", EXPRESSION);
    }

    @Test
    public void missingOperandInLogical() {
        setDescription("Logical expression missing right operand should fail");
        parseSnippetWithErrors("a &&", EXPRESSION);
    }
}
