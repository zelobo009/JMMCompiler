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
    public void simpleInheritanceIsValid() {
        setDescription("Simple inheritance with inherited field should be accepted");
        semantics("SimpleInheritanceOk.jmm", false);
    }

    @Test
    public void inheritanceCycleIsRejected() {
        setDescription("Inheritance cycle between two classes should be rejected");
        semantics("InheritanceCycleFail.jmm", true);
    }

    @Test
    public void duplicateFieldNameIsRejected() {
        setDescription("Two fields with the same name in one class should cause an error");
        semantics("DuplicateFieldNameFail.jmm", true);
    }

    @Test
    public void validImportsAndMainSignature() {
        setDescription("Class with valid import and correct main signature should be accepted");
        semantics("ValidImportsAndMainOk.jmm", false);
    }
}
