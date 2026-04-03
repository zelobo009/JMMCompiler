// java
package core.parser.arrays;

import org.junit.Test;
import pt.up.fe.comp.test.env.JmmTestEnv;

import static core.parser.RulesNames.STATEMENT;
import static pt.up.fe.comp.cp1.core.parser.RulesNames.EXPRESSION;


public class WriteArrayParserErrorTest extends JmmTestEnv {


    public WriteArrayParserErrorTest() {
        super("", "");
    }

    @Test
    public void testWriteArrayWitMalformattedBrackets() {
        setDescription("Test that writing to an array with bad brackets is not parsed");
        parseSnippetWithErrors("arr[2=;", STATEMENT);
        parseSnippetWithErrors("arr][2;", STATEMENT);
        parseSnippetWithErrors("arr [2=4[;", STATEMENT);
        parseSnippetWithErrors("arr 2]=4;", STATEMENT);
        parseSnippet("arr[1] = 2;", STATEMENT);
    }

}
