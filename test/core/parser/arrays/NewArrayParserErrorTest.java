package core.parser.arrays;

import core.parser.RulesNames;
import org.junit.Test;
import pt.up.fe.comp.test.env.JmmTestEnv;

import static core.parser.RulesNames.EXPRESSION;
import static core.parser.RulesNames.STATEMENT;


public class NewArrayParserErrorTest extends JmmTestEnv {


    public NewArrayParserErrorTest() {
        super("", "");
    }

    @Test
    public void testNewIntArrayWithoutSize() {
        setDescription("Test that creating a new int array without a size is not parsed");
        parseSnippetWithErrors("new int[]", RulesNames.EXPRESSION);
        parseSnippet("new int[5]", RulesNames.EXPRESSION);
    }

    @Test
    public void testNewWithMalformattedBrackets() {
        setDescription("Test that creating a new int array with malformatted brackets is not parsed");
        parseSnippetWithErrors("new int[5", RulesNames.EXPRESSION);
        parseSnippetWithErrors("new int5]", RulesNames.EXPRESSION);
        parseSnippetWithErrors("new int ()", RulesNames.EXPRESSION);
        parseSnippetWithErrors("new int", RulesNames.EXPRESSION);
        parseSnippet("new int[5]", RulesNames.EXPRESSION);
    }

}
