package core.semantics.statements;

import org.junit.Test;
import pt.up.fe.comp.test.env.JmmTestEnv;

public class StatementsSemanticAnalysisTest extends JmmTestEnv {

    private static final String BASE_PATH = "core/semantics/statements/semanticanalysis/";
    private static final String RESOURCES_LOCATION = "test";

    public StatementsSemanticAnalysisTest() {
        super(BASE_PATH, RESOURCES_LOCATION);
    }

    @Test
    public void validIfAndWhileConditions() {
        setDescription("If and while statements with well-typed boolean conditions");
        semantics("IfWhileConditionsOk.jmm", false);
    }

    @Test
    public void ifConditionMustBeBoolean() {
        setDescription("If condition with non-boolean expression should fail");
        semantics("IfConditionNotBooleanFail.jmm", true);
    }

    @Test
    public void returnExpressionMustMatchMethodType() {
        setDescription("Return expression type must match the method return type");
        semantics("ReturnTypeMismatchFail.jmm", true);
    }

    @Test
    public void allPathsOfIntMethodShouldReturn() {
        setDescription("Method returning int without return on all paths should fail");
        semantics("MissingReturnOnPathFail.jmm", true);
    }
}
