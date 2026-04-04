package core.parser.integration;

import org.junit.Test;
import pt.up.fe.comp.test.env.JmmTestEnv;

public class FullProgramParserTest extends JmmTestEnv {

    public FullProgramParserTest() {
        super("", "");
    }

    @Test
    public void minimalProgramWithMain() {
        setDescription("Parse a minimal program with package, one import and main method");
        parseSnippet("""
                package my.app;
                import util.io;

                class MainApp {
                    public static void main(String[] args) {
                        io.println(1);
                    }
                }
                """);
    }

    @Test
    public void classWithMethodsAndFields() {
        setDescription("Parse a program with multiple fields and methods including parameters");
        parseSnippet("""
                package my.app;
                import util.io;

                class Calculator {
                    int value;

                    public Calculator init(int start) {
                        value = start;
                        return this;
                    }

                    public int add(int x) {
                        value = value + x;
                        return value;
                    }

                    public static void main(String[] args) {
                        Calculator c;
                        c = new Calculator().init(0);
                        io.println(c.add(5));
                    }
                }
                """);
    }

    @Test
    public void invalidTwoPackages() {
        setDescription("Program with two package declarations should fail");
        parseSnippetWithErrors("""
                package a;
                package b;
                class A {}
                """);
    }
}
