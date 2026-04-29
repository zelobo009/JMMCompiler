package cp2.optimization;

import org.junit.Test;
import org.specs.comp.ollir.ClassUnit;
import org.specs.comp.ollir.Method;
import org.specs.comp.ollir.OperationType;
import org.specs.comp.ollir.inst.BinaryOpInstruction;
import pt.up.fe.comp.test.env.OllirTestEnv;

public class ElimOllirTest extends OllirTestEnv {

    private static final String BASE_PATH = "cp2/optimization/jmm/";
    private static final String RESOURCES_LOCATION = "test";

    public ElimOllirTest() {
        super(BASE_PATH, RESOURCES_LOCATION);
    }

    public ClassUnit toOllir(String resourceName) {
        var ollirResult = jmmToOllir(resourceName);
        var classUnit = ollirResult.getOllirClass();
        assertNotNull("Ollir class unit should not be null", classUnit);
        assertEquals("Class name not what was expected", resourceName.replace(".jmm", ""), classUnit.getClassName());
        return classUnit;
    }

    public Method toOllir(String resourceName, String methodName) {
        var classUnit = toOllir(resourceName);
        var method = classUnit.getMethods().stream().filter(m -> m.getMethodName().equals(methodName)).findFirst();
        assertEquals("Method '" + methodName + "' should exist", true, method.isPresent());
        return method.orElseThrow();
    }

    @Test
    public void testWhileFalse() {
        var method = toOllir("While.jmm", "method");
        assertAtLeast(method, BinaryOpInstruction.class, OperationType.ADD, 1);
    }

    @Test
    public void testDoWhileFalse() {
        var method = toOllir("DoWhile.jmm", "method");
        assertAtLeast(method, BinaryOpInstruction.class, OperationType.ADD, 1);
    }

    @Test
    public void testIfTrue() {
        var method = toOllir("IfTrue.jmm", "method");
        assertAtLeast(method, BinaryOpInstruction.class, OperationType.ADD, 1);
    }

    @Test
    public void testIfFalse() {
        var method = toOllir("IfFalse.jmm", "method");
        assertAtLeast(method, BinaryOpInstruction.class, OperationType.ADD, 1);
    }
}
