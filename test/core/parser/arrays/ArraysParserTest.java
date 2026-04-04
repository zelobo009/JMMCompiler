package core.parser.arrays;

import org.junit.Test;
import pt.up.fe.comp.test.env.JmmTestEnv;

import static core.parser.RulesNames.STATEMENT;
import static core.parser.RulesNames.EXPRESSION;

public class ArraysParserTest extends JmmTestEnv {

    public ArraysParserTest() {
        super("", "");
    }

    // --- New array creation -------------------------------------------------

    @Test
    public void newIntArrayWithLiteralSize() {
        setDescription("Parse creation of an int array with literal size");
        parseSnippet("new int[10]", EXPRESSION);
    }

    @Test
    public void newBooleanArrayWithExpressionSize() {
        setDescription("Parse creation of a boolean array where size is an expression");
        parseSnippet("new boolean[2 + 3]", EXPRESSION);
    }

    // --- Array read ---------------------------------------------------------

    @Test
    public void simpleArrayRead() {
        setDescription("Parse reading from array using an int index");
        parseSnippet("values[0]", EXPRESSION);
    }

    @Test
    public void arrayReadWithComplexIndex() {
        setDescription("Parse reading from array using a complex index expression");
        parseSnippet("matrix[i + 1 * 2]", EXPRESSION);
    }

    // --- Array write --------------------------------------------------------

    @Test
    public void simpleArrayWrite() {
        setDescription("Parse writing an int literal into an array element");
        parseSnippet("values[0] = 1;", STATEMENT);
    }

    @Test
    public void arrayWriteWithExpression() {
        setDescription("Parse writing an expression into an array element");
        parseSnippet("values[i] = a + b * 2;", STATEMENT);
    }

    // --- Error cases --------------------------------------------------------

    @Test
    public void missingIndexInNewArrayShouldFail() {
        setDescription("New array without size expression should not be parsed");
        parseSnippetWithErrors("new int[]", EXPRESSION);
    }

    @Test
    public void malformedArrayAccessShouldFail() {
        setDescription("Array access with malformed brackets should not be parsed");
        parseSnippetWithErrors("values[1 + ]", EXPRESSION);
    }
}
