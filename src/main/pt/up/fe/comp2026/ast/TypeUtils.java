package pt.up.fe.comp2026.ast;

import pt.up.fe.comp.jmm.analysis.table.MethodSymbol;
import pt.up.fe.comp.jmm.analysis.table.Signature;
import pt.up.fe.comp.jmm.analysis.table.Symbol;
import pt.up.fe.comp.jmm.analysis.table.SymbolTable;
import pt.up.fe.comp.jmm.analysis.table.type.impls.JmmPrimitiveType;
import pt.up.fe.comp.jmm.analysis.table.type.JmmType;
import pt.up.fe.comp.jmm.analysis.table.type.impls.JmmArrayType;
import pt.up.fe.comp.jmm.analysis.table.type.impls.JmmClassType;
import pt.up.fe.comp.jmm.ast.JmmNode;
import pt.up.fe.comp2026.jmm.ast.JmmAttributes;
import pt.up.fe.comp2026.jmm.ast.JmmKind;
import pt.up.fe.comp2026.symboltable.JmmSymbolTable;
import pt.up.fe.specs.util.SpecsCheck;
import pt.up.fe.specs.util.exceptions.NotImplementedException;

import java.util.*;

import static pt.up.fe.comp2026.jmm.ast.JmmKind.*;


/**
 * Utility methods regarding types.
 */
public class TypeUtils {


    private final JmmSymbolTable table;

    public TypeUtils(SymbolTable table) {
        this.table = (JmmSymbolTable) table;
    }

    public static TypeUtils with(SymbolTable table) {
        return new TypeUtils(table);
    }

    public static JmmType fromString(String type, boolean isArray, Map<String, String> declaredClasses, String packagePath) {
        if (isArray)
            type += "[]";

        switch (type) {
            case "int[]" -> {
                return JmmArrayType.of(JmmPrimitiveType.INT);
            }
            case "int" -> {
                return JmmPrimitiveType.INT;
            }
            case "void" -> {
                return JmmPrimitiveType.VOID;
            }
            case "boolean[]" -> {
                return JmmArrayType.of(JmmPrimitiveType.BOOLEAN);
            }
            case "boolean" -> {
                return JmmPrimitiveType.BOOLEAN;
            }
            case "float[]" -> {
                return JmmArrayType.of(JmmPrimitiveType.FLOAT);
            }
            case "float" -> {
                return JmmPrimitiveType.FLOAT;
            }
            case "double[]" -> {
                return JmmArrayType.of(JmmPrimitiveType.DOUBLE);
            }
            case "double" -> {
                return JmmPrimitiveType.DOUBLE;
            }
            case "byte[]" -> {
                return JmmArrayType.of(JmmPrimitiveType.BYTE);
            }
            case "byte" -> {
                return JmmPrimitiveType.BYTE;
            }
            case "short[]" -> {
                return JmmArrayType.of(JmmPrimitiveType.SHORT);
            }
            case "short" -> {
                return JmmPrimitiveType.SHORT;
            }
            case "char[]" -> {
                return JmmArrayType.of(JmmPrimitiveType.CHAR);
            }
            case "char" -> {
                return JmmPrimitiveType.CHAR;
            }
            case "long[]" -> {
                return JmmArrayType.of(JmmPrimitiveType.LONG);
            }
            case "long" -> {
                return JmmPrimitiveType.LONG;
            }
        }

        var baseName = type.replace("[]", "");
        var fullyQualifiedName = declaredClasses.getOrDefault(baseName, baseName);

        int lastDot = fullyQualifiedName.lastIndexOf(".");
        boolean isImported;

        if (lastDot == -1) {
            isImported = !packagePath.isEmpty();
        } else {
            String classPackage = fullyQualifiedName.substring(0, lastDot);
            isImported = !packagePath.equals(classPackage);
        }

        if (type.contains("[]")) {
            return JmmArrayType.of(JmmClassType.ofInstance(fullyQualifiedName, isImported));
        }

        return JmmClassType.ofInstance(fullyQualifiedName, isImported);
    }

    public static JmmPrimitiveType intType() {
        return JmmPrimitiveType.INT;
    }

    public JmmType convertType(JmmNode typeNode) {
        assert (TYPE.check(typeNode));

        System.out.println("[TODO] TypeUtils.convertType(): Implement for classes and arrays");
        var name = typeNode.get("name");
        return JmmPrimitiveType.fromString(name).orElseThrow();
    }


    /**
     * Gets the {@link JmmType} of an arbitrary expression.
     *
     * @param expr
     * @return
     */
    public JmmType getExprType(JmmNode expr) {
        return switch (expr.getKind()) {
            case INTEGER_LITERAL -> intType();
            case BINARY_EXPR -> getBinExprType(expr);
            case VAR_REF_EXPR -> getVarExprType(expr);
            case BOOLEAN_LITERAL -> JmmPrimitiveType.BOOLEAN;
            default ->
                    throw new UnsupportedOperationException("Can't compute type for expression kind '" + expr.getKind() + "'");
        };
    }


    public Signature getMethodDeclSignature(JmmNode methodDecl) {
        // Ensure given node is a MethodDecl
        METHOD_DECL.check(methodDecl);

        // Get name of the method
        var methodName = methodDecl.get("name");
        var declaredClasses = table.getDeclaredClasses();
        var fqn = table.getFullyQualifiedName();
        Map<String, String> mappedClasses = new HashMap<>();

        for(String fullyQualifiedName : declaredClasses) {
            mappedClasses.put(fullyQualifiedName.substring(fullyQualifiedName.lastIndexOf(".") + 1), fullyQualifiedName);
        }

        String packagePath;

        int lastDot = fqn.lastIndexOf(".");

        if (lastDot != -1)
        {
            packagePath = fqn.substring(0, lastDot);
        } else {
            packagePath = "";
        }

        //System.out.println("[TODO] TypeUtils.getMethodDeclSignature(): Supporting only methods with a single parameter that is an int, needs to be expanded");
        var params = methodDecl.getChildren(PARAM).stream().map(param -> TypeUtils.fromString(param.getChildren().getFirst().get(JmmAttributes.TYPE.NAME), param.getChildren(TYPE).toString().contains("isArray"), mappedClasses, packagePath)).toList();

        // Create method signature with method name and types of parameters
        return new Signature(methodName, params);
    }


    private JmmType getBinExprType(JmmNode binaryExpr) {

        // Get operator
        String operator = binaryExpr.get("op");

        return switch (operator) {
            case "+", "*" -> intType();
            case ">","<", "||", "&&", "==" -> JmmPrimitiveType.BOOLEAN;
            default ->
                    throw new RuntimeException("Unknown operator '" + operator + "' of expression '" + binaryExpr + "'");
        };
    }

    private JmmType getVarExprType(JmmNode varRefExpr) {


        return TypeUtils.fromString(varRefExpr.getChildren().getFirst().get(JmmAttributes.TYPE.NAME), )
    }

}
