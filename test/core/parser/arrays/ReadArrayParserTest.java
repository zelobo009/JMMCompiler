// java
package core.parser.arrays;

import org.junit.Test;
import pt.up.fe.comp.test.env.JmmTestEnv;

import static core.parser.RulesNames.STATEMENT;
import static pt.up.fe.comp.cp1.core.parser.RulesNames.EXPRESSION;

public class ReadArrayParserTest extends JmmTestEnv {
    public ReadArrayParserTest() {
        super("", "");
    }

    @Test
    public void simpleReadArray() {
        setDescription("Test that reading from an array is correctly parsed");
        parseSnippet("arr[2]", EXPRESSION);
    }

    @Test
    public void readArrayWithVariable() {
        setDescription("Test that reading from an array with a variable is correctly parsed");
        parseSnippet("arr[y]", EXPRESSION);
    }

    @Test
    public void readArrayWithExpression() {
        setDescription("Test that reading from an array with an expression is correctly parsed");
        parseSnippet("arr[(1*2)+1]", EXPRESSION);
    }

    @Test
    public void testNewArrayImmediateAccess() {
        setDescription("Test that accessing an index immediately after instantiation is correctly parsed");
        parseSnippet("(new int[10])[0]", EXPRESSION);
    }

    @Test
    public void testNestedArrayAccess() {
        setDescription("Test that nested array access (e.g., matrix-like) is correctly parsed");
        parseSnippet("arr[arr[0]]", EXPRESSION);
    }
}
