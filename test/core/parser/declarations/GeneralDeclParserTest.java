package core.parser.declarations;

import core.parser.RulesNames;
import org.junit.Test;
import pt.up.fe.comp.test.env.JmmTestEnv;

import static core.parser.RulesNames.*;

public class GeneralDeclParserTest extends JmmTestEnv {

    public GeneralDeclParserTest() {
        super("", "");
    }

    @Test
    public void testFullFileStructure() {
        setDescription("Parse a complete file with package, multiple imports and a class");
        parseSnippet("""
            package pt.up.fe.jmm;
            import io.Utils;
            import java.util.List;
            
            class Test {
                int a;
                public static void main(String[] args) {}
            }
            """);
    }

    @Test
    public void testClassWithoutPackage() {
        setDescription("Jmm allows a class without a package declaration");
        parseSnippet("import io; class A {}");
    }

    @Test
    public void testSimpleFields() {
        setDescription("Parse different types of field declarations inside a class");
        parseSnippet("""
            class A {
                int a;
                int[] b;
                boolean c;
                String s;
                MyObj obj;
            }
            """, CLASS);
    }

    @Test
    public void testFieldsWithModifiers() {
        setDescription("Jmm usually only allows fields without modifiers or specific ones");
        parseSnippet("class A { public int a; static boolean b; }", CLASS);
    }

    @Test
    public void testInvalidImportOrder() {
        setDescription("Imports must come before the class declaration");
        parseSnippetWithErrors("class A {} import io;");
    }

    @Test
    public void testInvalidPackageOrder() {
        setDescription("Package must be the first declaration in the file");
        parseSnippetWithErrors("import io; package x; class A {}");
    }

    @Test
    public void testInvalidFieldInitialization() {
        setDescription("In Jmm, fields cannot be initialized during declaration");
        parseSnippetWithErrors("class A { int a = 10; }", CLASS);
        parseSnippet("class A { int a; }", CLASS);
    }

    @Test
    public void testMultipleClassesInFile() {
        setDescription("Jmm usually only allows one class per file");
        parseSnippetWithErrors("class A {} class B {}");
    }

    @Test
    public void testInvalidVarNameKeyword() {
        setDescription("Using keywords as variable names should fail");
        parseSnippetWithErrors("class A { int void; }", CLASS);
    }

    @Test
    public void testMissingSemicolonInField() {
        setDescription("Field declaration missing semicolon");
        parseSnippetWithErrors("class A { int a }", CLASS);
    }
}