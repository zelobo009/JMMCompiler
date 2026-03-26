// java
package core.parser.arrays;

import org.junit.Test;
import pt.up.fe.comp.test.env.JmmTestEnv;

import static core.parser.RulesNames.STATEMENT;

public class ReadArrayParserErrorTest extends  JmmTestEnv{

    public ReadArrayParserErrorTest() {
        super("", "");
    }

    @Test
    public void testReadArrayWithInvalidIndexExpressions() {
        setDescription("Test that reading an array with malformed index expressions is not parsed");
        parseSnippetWithErrors("x = a[];", STATEMENT);
        parseSnippetWithErrors("x = a[i +];", STATEMENT);
        parseSnippetWithErrors("x = a[i j];", STATEMENT);
        parseSnippet("x = a[i + j];", STATEMENT);
    }

    @Test
    public void testReadArrayWithMismatchedDelimiters() {
        setDescription("Test that reading an array with mismatched or wrong delimiters is not parsed");
        parseSnippetWithErrors("x = a{0};", STATEMENT);
        parseSnippetWithErrors("x = a(0);", STATEMENT);
        parseSnippetWithErrors("x = a[b[0];", STATEMENT);
        parseSnippet("x = a[b[0]];", STATEMENT);
    }

    @Test
    public void testReadArrayWithIllegalWhitespace() {
        setDescription("Test that reading an array with illegal structure around brackets is not parsed");
        parseSnippetWithErrors("x = a[0]", STATEMENT);
        parseSnippetWithErrors("x = a[0] b[1];", STATEMENT);
    }
}
