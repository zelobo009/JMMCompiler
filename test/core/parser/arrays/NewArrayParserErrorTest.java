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

    @Test
    public void testNewBooleanArrayWithoutSize() {
        setDescription("Test that creating a new boolean array without a size is not parsed");
        parseSnippetWithErrors("new boolean[]", EXPRESSION);
        parseSnippet("new boolean[2]", EXPRESSION);
    }

    @Test
    public void testNewObjectArraySyntax() {
        setDescription("Test parsing of object (identifier) arrays and nesting errors");
        parseSnippet("new MyClass[5]", EXPRESSION);
        parseSnippetWithErrors("new MyClass(5)", EXPRESSION);
    }

    @Test
    public void testInvalidSizeExpressions() {
        setDescription("Test invalid or incomplete expressions inside array index");
        parseSnippetWithErrors("new int[10 + ]", EXPRESSION);
        parseSnippetWithErrors("new int][10]", EXPRESSION);
        parseSnippetWithErrors("new int[[10]]", EXPRESSION);
    }
}


