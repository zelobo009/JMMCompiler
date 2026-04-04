package core.parser.statements;

import org.junit.Test;
import pt.up.fe.comp.test.env.JmmTestEnv;

import static core.parser.RulesNames.STATEMENT;

public class ControlFlowParserTest extends JmmTestEnv {

    public ControlFlowParserTest() {
        super("", "");
    }

    @Test
    public void simpleIfElse() {
        setDescription("Parse a simple if/else statement with a comparison expression");
        parseSnippet("if (a < 10) { a = 10; } else { a = 0; }", STATEMENT);
    }

    @Test
    public void whileLoopWithBlock() {
        setDescription("Parse a while loop with a block and assignment inside");
        parseSnippet("while (i < n) { i = i + 1; }", STATEMENT);
    }

    @Test
    public void nestedIfInWhile() {
        setDescription("Parse a nested if statement inside a while loop");
        parseSnippet("while (i < 10) { if (i == 5) { i = i + 2; } }", STATEMENT);
    }

    @Test
    public void returnInsideMethodBody() {
        setDescription("Parse a return statement inside a block");
        parseSnippet("{ int a; a = 3; return a; }", STATEMENT);
    }

    @Test
    public void missingParenthesisInIf() {
        setDescription("If statement missing opening parenthesis should fail");
        parseSnippetWithErrors("if a < 10) { a = 10; }", STATEMENT);
    }

    @Test
    public void missingClosingBraceInWhile() {
        setDescription("While statement missing closing brace should fail");
        parseSnippetWithErrors("while (i < n) { i = i + 1; ", STATEMENT);
    }
}
