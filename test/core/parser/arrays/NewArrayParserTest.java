// java
package core.parser.arrays;

import org.junit.Test;
import pt.up.fe.comp.test.env.JmmTestEnv;

import static core.parser.RulesNames.STATEMENT;

public class NewArrayParserTest extends JmmTestEnv {

    public NewArrayParserTest() {
        super("", "");
    }

    @Test
    public void testArrayAssignment() {
        // Simple array index attribution
        parseSnippet("a[0] = 10;", STATEMENT);
        parseSnippet("a[i + 1] = b[j];", STATEMENT);
    }

    @Test
    public void testInvalidMultiDimensionalArray() {
        // type name=INT('[' ']')?, then test int[][]
        parseSnippetWithErrors("int[][] a;", STATEMENT);
    }
}