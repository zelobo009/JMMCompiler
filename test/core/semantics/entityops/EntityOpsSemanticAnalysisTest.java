package core.semantics.entityops;

import org.junit.Test;
import pt.up.fe.comp.test.env.JmmTestEnv;

public class EntityOpsSemanticAnalysisTest extends JmmTestEnv {

    private static final String BASE_PATH = "core/semantics/entityops/semanticanalysis/";
    private static final String RESOURCES_LOCATION = "test";

    public EntityOpsSemanticAnalysisTest() {
        super(BASE_PATH, RESOURCES_LOCATION);
    }

    @Test
    public void arithmeticOperationsWithIntsAreValid() {
        setDescription("Arithmetic operations using int operands should be accepted");
        semantics("ArithmeticOperationsOk.jmm", false);
    }

    @Test
    public void logicalOperationsWithBooleansAreValid() {
        setDescription("Logical operations using boolean operands should be accepted");
        semantics("LogicalOperationsOk.jmm", false);
    }

    @Test
    public void arithmeticWithBooleanOperandIsRejected() {
        setDescription("Using a boolean in an arithmetic expression should fail");
        semantics("InvalidArithmeticTypesFail.jmm", true);
    }

    @Test
    public void logicalWithIntOperandIsRejected() {
        setDescription("Using an int in a logical expression should fail");
        semantics("InvalidLogicalTypesFail.jmm", true);
    }
}
