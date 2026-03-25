package core.semantics;

import org.junit.Test;
import pt.up.fe.comp.jmm.analysis.table.Signature;
import pt.up.fe.comp.jmm.analysis.table.type.impls.JmmArrayType;
import pt.up.fe.comp.jmm.analysis.table.type.impls.JmmClassType;
import pt.up.fe.comp.jmm.analysis.table.type.impls.JmmPrimitiveType;
import pt.up.fe.comp.test.env.JmmTestEnv;

import java.util.List;

public class AdditionalSymbolTableTest extends JmmTestEnv {
    private static final String BASE_PATH = "core/semantics/symboltable/";
    private static final String RESOURCES_LOCATION = "test";

    public AdditionalSymbolTableTest() {
        super(BASE_PATH, RESOURCES_LOCATION);
    }

    // ─── 1. Imports ───────────────────────────────────────────────────────────

    /**
     * Tests that all import declarations are recorded in the symbol table.
     * SimpleImports.jmm imports two packages: util.io and util.Math.
     */
    @Test
    public void Imports() {
        var st = symbolTable("SimpleImports.jmm", false).getSymbolTable();
        var imports = st.getImports();
        super.assertTrue("Expected at least 2 imports", imports.size() >= 2);
        super.assertTrue("Expected import containing 'io'",
                imports.stream().anyMatch(i -> i.contains("io")));
        super.assertTrue("Expected import containing 'Math'",
                imports.stream().anyMatch(i -> i.contains("Math")));
    }

    // ─── 2. Superclass ────────────────────────────────────────────────────────

    /**
     * Tests that an 'extends' clause is captured in getSuper().
     * Child.jmm defines: class Child extends Base { ... }
     */
    @Test
    public void SuperClass() {
        var st = symbolTable("Child.jmm", false).getSymbolTable();
        super.assertEquals("Class name should be ${expected}", "Child", st.getClassName());
        super.assertEquals("Super class should be ${expected}", "Base", st.getSuper());
    }

    /**
     * Tests that a class with no 'extends' clause returns null or empty for getSuper().
     */
    @Test
    public void NoSuperClass() {
        var st = symbolTable("Factorial.jmm", false).getSymbolTable();
        super.assertTrue("Expected no superclass for Factorial",
                st.getSuper() == null || st.getSuper().isEmpty());
    }

    // ─── 3. Class fields ──────────────────────────────────────────────────────

    /**
     * Tests that class-level field declarations are present and carry the
     * correct primitive types.
     * ClassFields.jmm declares:
     *   int value;
     *   boolean flag;
     */
    @Test
    public void ClassFields() {
        var st = symbolTable("ClassFields.jmm", false).getSymbolTable();
        var fields = st.getFields();
        super.assertEquals("Number of fields should be ${expected}", 2, fields.size());

        var checkInt  = 0;
        var checkBool = 0;
        for (var f : fields) {
            super.assertTrue("Field type should be int or boolean",
                    f.type().equals(JmmPrimitiveType.INT)
                            || f.type().equals(JmmPrimitiveType.BOOLEAN));
            if (f.type().equals(JmmPrimitiveType.INT))     checkInt++;
            if (f.type().equals(JmmPrimitiveType.BOOLEAN)) checkBool++;
        }
        super.assertEquals("Expected one int field",     1, checkInt);
        super.assertEquals("Expected one boolean field", 1, checkBool);
    }

    /**
     * Tests that a class with no field declarations returns an empty list.
     * Factorial.jmm has no class-level fields.
     */
    @Test
    public void NoFields() {
        var st = symbolTable("Factorial.jmm", false).getSymbolTable();
        var fields = st.getFields();
        super.assertTrue("Expected no class fields in Factorial",
                fields == null || fields.isEmpty());
    }

    // ─── 4. Array type field ──────────────────────────────────────────────────

    /**
     * Tests that an int[] field is stored as a JmmArrayType whose item type is int.
     * ArrayField.jmm declares:
     *   int[] data;
     */
    @Test
    public void FieldArrayType() {
        var st = symbolTable("ArrayField.jmm", false).getSymbolTable();

        var fData = st.getField("data");
        super.assertTrue("Field 'data' should exist", fData.isPresent());

        var dataType = fData.get().type();
        super.assertTrue("'data' should be an array of int",
                dataType.isArray()
                        && dataType.asArray().itemType().equals(JmmPrimitiveType.INT));
    }

    // ─── 5. Return types ──────────────────────────────────────────────────────

    /**
     * Tests that method return types are correctly stored for int, boolean,
     * and int[].
     * ReturnTypes.jmm declares:
     *   public int     getInt()  { ... }
     *   public boolean getBool() { ... }
     *   public int[]   getArr()  { ... }
     */
    @Test
    public void ReturnTypes() {
        var st = symbolTable("ReturnTypes.jmm", false).getSymbolTable();

        var getIntOpt = st.getMethod(Signature.of("getInt", List.of()));
        super.assertTrue("Method getInt() should exist", getIntOpt.isPresent());
        super.assertTrue("getInt() should return int",
                getIntOpt.get().returnType().equals(JmmPrimitiveType.INT));

        var getBoolOpt = st.getMethod(Signature.of("getBool", List.of()));
        super.assertTrue("Method getBool() should exist", getBoolOpt.isPresent());
        super.assertTrue("getBool() should return boolean",
                getBoolOpt.get().returnType().equals(JmmPrimitiveType.BOOLEAN));

        var getArrOpt = st.getMethod(Signature.of("getArr", List.of()));
        super.assertTrue("Method getArr() should exist", getArrOpt.isPresent());
        var arrReturn = getArrOpt.get().returnType();
        super.assertTrue("getArr() should return int[]",
                arrReturn.isArray()
                        && arrReturn.asArray().itemType().equals(JmmPrimitiveType.INT));
    }

    // ─── 6. Method parameters ─────────────────────────────────────────────────

    /**
     * Tests that method parameters are recorded with correct names and types.
     * MethodParams.jmm declares:
     *   public int add(int a, int b) { ... }
     */
    @Test
    public void MethodParameters() {
        var st = symbolTable("MethodParams.jmm", false).getSymbolTable();

        var addOpt = st.getMethod(Signature.of("add",
                List.of(JmmPrimitiveType.INT, JmmPrimitiveType.INT)));
        super.assertTrue("Method add(int,int) should exist", addOpt.isPresent());

        var params = addOpt.get().parameters();
        super.assertEquals("Expected 2 parameters for 'add'", 2, params.size());
        super.assertEquals("First param should be named 'a'",  "a", params.get(0).name());
        super.assertEquals("Second param should be named 'b'", "b", params.get(1).name());
        super.assertTrue("First param should be int",
                params.get(0).type().equals(JmmPrimitiveType.INT));
        super.assertTrue("Second param should be int",
                params.get(1).type().equals(JmmPrimitiveType.INT));
    }

    /**
     * Tests that main's String[] parameter is correctly captured.
     */
    @Test
    public void MainParameter() {
        var st = symbolTable("Factorial.jmm", false).getSymbolTable();

        var stringArrType = JmmArrayType.of(JmmClassType.ofInstance("String", false));
        var mainOpt = st.getMethod(Signature.of("main", List.of(stringArrType)));
        super.assertTrue("main(String[]) should exist", mainOpt.isPresent());

        var params = mainOpt.get().parameters();
        super.assertEquals("main should have exactly 1 parameter", 1, params.size());
        super.assertEquals("main param should be named 'args'", "args", params.get(0).name());
        super.assertTrue("main param should be String[]",
                params.get(0).type().isArray()
                        && params.get(0).type().asArray().itemType().equals(
                        JmmClassType.ofInstance("String", false)));
    }

    // ─── 7. Local variables ───────────────────────────────────────────────────

    /**
     * Tests that local variable declarations inside a method body are captured
     * with the correct types.
     * LocalVars.jmm declares inside compute(int n):
     *   int result;
     *   int temp;
     *   boolean done;
     */
    @Test
    public void LocalVariables() {
        var st = symbolTable("LocalVars.jmm", false).getSymbolTable();

        var computeOpt = st.getMethod(Signature.of("compute", List.of(JmmPrimitiveType.INT)));
        super.assertTrue("Method compute(int) should exist", computeOpt.isPresent());

        var locals = computeOpt.get().localVariables();
        super.assertEquals("Expected 3 local variables in compute()", 3, locals.size());

        var checkInt  = 0;
        var checkBool = 0;
        for (var l : locals) {
            super.assertTrue("Local type should be int or boolean",
                    l.type().equals(JmmPrimitiveType.INT)
                            || l.type().equals(JmmPrimitiveType.BOOLEAN));
            if (l.type().equals(JmmPrimitiveType.INT))     checkInt++;
            if (l.type().equals(JmmPrimitiveType.BOOLEAN)) checkBool++;
        }
        super.assertEquals("Expected 2 int locals",    2, checkInt);
        super.assertEquals("Expected 1 boolean local", 1, checkBool);
    }

    // ─── 8. Multiple methods ──────────────────────────────────────────────────

    /**
     * Tests that all declared methods are present in the symbol table.
     * MultiMethod.jmm declares: foo(), bar(), baz(), and main().
     */
    @Test
    public void MultipleMethods() {
        var st = symbolTable("MultiMethod.jmm", false).getSymbolTable();
        var methods = st.getMethods();
        super.assertEquals("Expected ${expected} methods", 4, methods.size());

        super.assertTrue("Method foo() should exist",
                st.getMethod(Signature.of("foo", List.of())).isPresent());
        super.assertTrue("Method bar() should exist",
                st.getMethod(Signature.of("bar", List.of())).isPresent());
        super.assertTrue("Method baz() should exist",
                st.getMethod(Signature.of("baz", List.of())).isPresent());
    }

    // ─── 9. Object-type parameter ─────────────────────────────────────────────

    /**
     * Tests that a parameter whose type is a user-defined class is stored
     * as a JmmClassType.
     * ObjectParam.jmm declares:
     *   public int run(MyClass obj) { ... }
     */
    @Test
    public void ObjectTypeParameter() {
        var st = symbolTable("ObjectParam.jmm", false).getSymbolTable();

        var myClassType = JmmClassType.ofInstance("MyClass", false);
        var runOpt = st.getMethod(Signature.of("run", List.of(myClassType)));
        super.assertTrue("Method run(MyClass) should exist", runOpt.isPresent());

        var params = runOpt.get().parameters();
        super.assertEquals("Expected 1 parameter for 'run'", 1, params.size());
        super.assertEquals("Parameter should be named 'obj'", "obj", params.get(0).name());
        super.assertTrue("Parameter type should be MyClass",
                params.get(0).type().equals(myClassType));
    }
}