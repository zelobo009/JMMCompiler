package core.semantics.integration;

import org.junit.Test;
import pt.up.fe.comp.test.env.JmmTestEnv;

public class IntegrationSemanticAnalysisTest extends JmmTestEnv {

    private static final String BASE_PATH = "core/semantics/integration/apps/";
    private static final String RESOURCES_LOCATION = "test";

    public IntegrationSemanticAnalysisTest() {
        super(BASE_PATH, RESOURCES_LOCATION);
    }

    @Test
    public void simpleCalculatorApplicationIsValid() {
        setDescription("Simple application with imports, methods and main correctly typed");
        semantics("SimpleCalculatorApp.jmm", false);
    }
}
