package core.semantics.declarations;

import org.junit.Test;
import pt.up.fe.comp.test.env.JmmTestEnv;

public class DeclarationsSemanticAnalysisTest extends JmmTestEnv {

    private static final String BASE_PATH = "core/semantics/declarations/semanticanalysis/";
    private static final String RESOURCES_LOCATION = "test";

    public DeclarationsSemanticAnalysisTest() {
        super(BASE_PATH, RESOURCES_LOCATION);
    }

    @Test
    public void inheritanceCycleIsRejected() {
        setDescription("Inheritance cycle between two classes should be rejected");
        semantics("InheritanceCycleFail.jmm", true);
    }

    @Test
    public void validImportsAndMainSignature() {
        setDescription("Class with valid import and correct main signature should be accepted");
        semantics("ValidImportsAndMainOk.jmm", false);
    }
}
