package core.parser.calls;

import core.parser.RulesNames;
import org.junit.Test;
import pt.up.fe.comp.test.env.JmmTestEnv;

import static core.parser.RulesNames.EXPRESSION;
import static core.parser.RulesNames.STATEMENT;

public class CallAdvancedParserTest extends JmmTestEnv {

    public CallAdvancedParserTest() {
        super("", "");
    }


    @Test
    public void testChainedMethodCalls() {
        setDescription("Test that multiple chained method calls are correctly parsed");
        parseSnippet("a.foo().bar().baz()", EXPRESSION);
    }

    @Test
    public void testWrongChainedMethodCalls() {
        setDescription("Test that multiple wrong chained method calls are incorrectly parsed");
        parseSnippetWithErrors("a.foo()..baz()", EXPRESSION);
    }

    @Test
    public void testMethodCallAfterArrayAccess() {
        setDescription("Test that a method call on an array element is correctly parsed");
        parseSnippet("a[i].foo()", EXPRESSION);
    }

    @Test
    public void testWrongMethodCallAfterArrayAccess() {
        setDescription("Test that a wrong method call on an array element is incorrectly parsed");
        parseSnippetWithErrors("a[i].fo)", EXPRESSION);
    }

    @Test
    public void testMethodCallWithComplexArithmeticArgs() {
        setDescription("Test that a method call with complex arithmetic in arguments is correctly parsed");
        parseSnippet("a.foo(1 + 2 * 3 / 2, b[0])", EXPRESSION);
    }

    @Test
    public void testWrongMethodCallWithComplexArithmeticArgs() {
        setDescription("Test that a method call with complex arithmetic in arguments is correctly parsed");
        parseSnippetWithErrors("a.foo(1 + 2 * 3 /, b[0])", EXPRESSION);
    }


    @Test
    public void testMethodCallResultInArrayAccess() {
        setDescription("Test using a method call result as an index for an array access");
        parseSnippet("a[obj.getIndex()]", EXPRESSION);
    }
}