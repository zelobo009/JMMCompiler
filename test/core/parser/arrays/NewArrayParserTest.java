// java
package core.parser.arrays;

import org.junit.Test;
import pt.up.fe.comp.test.env.JmmTestEnv;

import static core.parser.RulesNames.STATEMENT;
import static pt.up.fe.comp.cp1.core.parser.RulesNames.EXPRESSION;

public class NewArrayParserTest extends JmmTestEnv {
    public NewArrayParserTest() {
        super("", "");
    }

    @Test
    public void testNewBooleanArray() {
        setDescription("Test that creating a new boolean array is correctly parsed");
        parseSnippet("new boolean[20]", EXPRESSION);
    }

    @Test
    public void testNewArrayWithComplexExpression() {
        setDescription("Test that creating a new array with a nested arithmetic expression is correctly parsed");
        parseSnippet("new int[(10 * 2) / 4]", EXPRESSION);
    }

    @Test
    public void testNewArrayWithChainedMethodCalls() {
        setDescription("Test that creating a new array with chained method calls as size is correctly parsed");
        parseSnippet("new int[list.getHelper().getSize()]", EXPRESSION);
    }

    @Test
    public void testNewArrayWithArrayAccess() {
        setDescription("Test that creating a new array using another array's element as size is correctly parsed");
        parseSnippet("new int[oldArray[0]]", EXPRESSION);
    }
}