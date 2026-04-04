package core.semantics.calls;

import org.junit.Test;
import pt.up.fe.comp.test.env.JmmTestEnv;

public class CallSemanticAnalysisExtraTest extends JmmTestEnv {

    private static final String BASE_PATH = "core/semantics/calls/semanticanalysis/";
    private static final String RESOURCES_LOCATION = "test";

    public CallSemanticAnalysisExtraTest() {
        super(BASE_PATH, RESOURCES_LOCATION);
    }

    @Test
    public void localMethodCallWithCorrectSignatureIsValid() {
        setDescription("Local method call with correct argument types and count should be accepted");
        semantics("LocalMethodCallsOk.jmm", false);
    }

    @Test
    public void localMethodCallWithWrongArgTypeIsRejected() {
        setDescription("Local method call with wrong argument type should fail");
        semantics("LocalMethodWrongArgTypeFail.jmm", true);
    }

    @Test
    public void localMethodCallWithWrongArgNumberIsRejected() {
        setDescription("Local method call with wrong number of arguments should fail");
        semantics("LocalMethodWrongArgNumberFail.jmm", true);
    }

    @Test
    public void unknownImportedMethodIsRejected() {
        setDescription("Call to non-existent method of imported class should fail");
        semantics("UnknownImportedMethodFail.jmm", true);
    }
}
