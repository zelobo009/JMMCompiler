// java
package core.parser.arrays;

import org.junit.Test;
import pt.up.fe.comp.cp1.core.parser.RulesNames;
import pt.up.fe.comp.test.env.JmmTestEnv;

import static core.parser.RulesNames.STATEMENT;
import static pt.up.fe.comp.cp1.core.parser.RulesNames.EXPRESSION;

public class WriteArrayParserTest extends JmmTestEnv {


    public WriteArrayParserTest() {
        super("", "");
    }

    @Test
    public void testWriteToNestedArray() {
        setDescription("Test that writing to an array using another array access as index is correctly parsed");
        parseSnippet("arr[arr[0]] = 50;", STATEMENT);
    }

    @Test
    public void testWriteArrayWithExpressionValue() {
        setDescription("Test that writing to an array with an expression as value is correctly parsed");
        parseSnippet("arr[2] = 3 + 5;", STATEMENT);
    }


    @Test
    public void testWriteArrayWithArrayAccess() {
        setDescription("Test that assigning a new object instantiation to an array element is not correctly parsed");
        parseSnippetWithErrors("objects[0] = arr[1]", STATEMENT);
    }
}
