package core.semantics;

import org.junit.Test;
import pt.up.fe.comp.test.env.JmmTestEnv;

/**
 * Basic semantic analysis tests using simple .jmm programs. -> Pasta semanticanalysis geral
 */
public class BasicSemanticAnalysisTest extends JmmTestEnv {

    private static final String BASE_PATH = "core/semantics/semanticanalysis/";
    private static final String RESOURCES_LOCATION = "test";

    public BasicSemanticAnalysisTest() {
        super(BASE_PATH, RESOURCES_LOCATION);
    }

    @Test
    public void okAssignmentsAndCalls() {
        setDescription("Well-typed program with assignments and a method call");
        semantics("OkAssignments.jmm", false);
    }

    @Test
    public void typeMismatchInAssignment() {
        setDescription("Assigning a boolean expression to an int variable should give an error");
        semantics("TypeMismatchAssignment.jmm", true);
    }

    @Test
    public void useOfUndeclaredVariable() {
        setDescription("Use of an undeclared variable should give an error");
        semantics("UndeclaredVariableUse.jmm", true);
    }

    @Test
    public void callToUnknownMethod() {
        setDescription("Call to a non-existent method should give an error");
        semantics("UnknownMethodCall.jmm", true);
    }
}
