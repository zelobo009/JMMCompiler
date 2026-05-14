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

    public static final Set<JmmType> NUMERIC_TYPES = Set.of(
            JmmPrimitiveType.INT,
            JmmPrimitiveType.BYTE,
            JmmPrimitiveType.SHORT,
            JmmPrimitiveType.CHAR,
            JmmPrimitiveType.LONG,
            JmmPrimitiveType.FLOAT,
            JmmPrimitiveType.DOUBLE
    );

    public static final Set<JmmType> COMPARABLE_TYPES = Set.of(
            JmmPrimitiveType.INT,
            JmmPrimitiveType.BYTE,
            JmmPrimitiveType.SHORT,
            JmmPrimitiveType.CHAR,
            JmmPrimitiveType.LONG,
            JmmPrimitiveType.FLOAT,
            JmmPrimitiveType.DOUBLE
    );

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

    public static JmmType fromStringForOllir(String type) {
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
        }

        if (type.contains("[]")) {
            return JmmArrayType.of(JmmClassType.ofInstance(type, false));
        }



        //TODO: CHECK IF CLASS IS IMPORTED OR NOT
        return JmmClassType.ofInstance(type, false);

    }

    public static JmmPrimitiveType intType() {
        return JmmPrimitiveType.INT;
    }

    public JmmType convertType(JmmNode typeNode) {
        assert (TYPE.check(typeNode));

        //System.out.println("[TODO] TypeUtils.convertType(): Implement for classes and arrays");
        var name = typeNode.get("name");

        if (typeNode.toString().contains("isArray"))
            name += "[]";
        return fromStringForOllir(name);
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
            case DOUBLE_LITERAL -> JmmPrimitiveType.DOUBLE;
            case FLOAT_LITERAL -> JmmPrimitiveType.FLOAT;
            case CHAR_LITERAL -> JmmPrimitiveType.CHAR;
            case BINARY_EXPR -> getBinExprType(expr);
            case VAR_REF_EXPR -> getVarExprType(expr);
            case BOOLEAN_LITERAL -> JmmPrimitiveType.BOOLEAN;
            case LENGTH_EXPR -> JmmPrimitiveType.INT;
            case THIS_EXPR -> JmmClassType.ofInstance(table.getFullyQualifiedName(), false);
            case NEW_OBJECT_EXPR -> getNewObjectType(expr);
            case NEW_ARRAY_EXPR, NEW_ARRAY_INIT_EXPR -> getNewArrayType(expr);
            case FIELD_ACC_EXPR -> getFieldAccType(expr);
            case METHOD_EXPR -> getMethodExprType(expr);
            case IMPLICIT_THIS_EXPR -> getImplicitThisExprType(expr);
            case ARRAY_EXPR -> getExprType(expr.getChildren(EXPR).getFirst()).asArray().itemType();
//            case UNARY_MINUS_EXPR -> {
//                var inner = getExprType(expr.getChildren().getFirst());
//                if (inner == null || !inner.isPrimitive()) {
//                    // optionally report error here or let a pass handle it
//                    yield null;
//                }
//                yield inner;
//            }
            default -> getExprType(expr.getChildren(EXPR).getFirst());
        };
    }

    public JmmType getImplicitThisExprType(JmmNode methodCall) {
        var methodName = methodCall.get("name");

        var argList = methodCall.getChildren(EXPR);

        var params = argList.stream().map(this::getExprType).toList();

        var methodSig = new Signature(methodName, params);

        var method = table.getMethod(methodSig);
        if (method.isPresent()) {
            return method.get().returnType();
        }

        // walk super chain of the super class
        var superFqn = table.getSuperFullyQualifiedName();
        while (superFqn != null) {
            var superTable = table.getImporter().getSymbolTableOf(superFqn);
            if (superTable.isEmpty()) break;
            var superMethod = superTable.get().getMethod(methodSig);
            if (superMethod.isPresent()) {
                return superMethod.get().returnType();
            }
            superFqn = superTable.get().getSuperFullyQualifiedName();
        }

        return null;
    }

    public JmmType getMethodExprType(JmmNode methodCall) {
        //System.out.println("[DEBUG] METHOD_EXPR name=" + methodCall.get("name") + " children: ");
        /*for (var child : methodCall.getChildren()) {
            System.out.println("  - " + child.getKind());
        }*/

        var methodName = methodCall.get("name");

        var argList = methodCall.getChildren(EXPR);

        var params = argList.stream().skip(1).map(this::getExprType).toList();

        var methodSig = new Signature(methodName, params);

        var objectType = getExprType(methodCall.getChildren(EXPR).getFirst());

        if (objectType.equals(JmmClassType.ofInstance(table.getFullyQualifiedName(), false))) {
            var method = table.getMethod(methodSig);
            if (method.isPresent()) {
                return method.get().returnType();
            }

            // walk super chain of the super class
            var superFqn = table.getSuperFullyQualifiedName();
            while (superFqn != null) {
                var superTable = table.getImporter().getSymbolTableOf(superFqn);
                if (superTable.isEmpty()) break;
                var superMethod = superTable.get().getMethod(methodSig);
                if (superMethod.isPresent()) {
                    return superMethod.get().returnType();
                }
                superFqn = superTable.get().getSuperFullyQualifiedName();
            }

        } else if (objectType.isClass()) {
            var fqn = objectType.asClass().fullyQualifiedName();

            var importedTable = table.getImporter().getSymbolTableOf(fqn);

            if (importedTable.isPresent()) {
                var method = importedTable.get().getMethod(methodSig);
                if (method.isPresent()) {
                    return method.get().returnType();
                }

                // match by name only (arg types may differ due to subtyping)
                var methodByName = importedTable.get().getMethods(methodName);
                if (!methodByName.isEmpty()) {
                    return methodByName.getFirst().returnType();
                }

                // walk super chain of the imported class
                var superFqn = importedTable.get().getSuperFullyQualifiedName();
                while (superFqn != null) {
                    var superTable = table.getImporter().getSymbolTableOf(superFqn);
                    if (superTable.isEmpty()) break;
                    var superMethod = superTable.get().getMethods(methodName);
                    if (!superMethod.isEmpty()) {
                        return superMethod.getFirst().returnType();
                    }
                    superFqn = superTable.get().getSuperFullyQualifiedName();
                }
            }
        }
        return null;
    }


    public JmmType getFieldAccType(JmmNode field) {

        StringBuilder fullName = new StringBuilder(field.get("name"));

        while (field.getParent().isInstance(FIELD_ACC_EXPR)) {
            fullName.insert(0, field.getParent().get("name") + ".");
            field = field.getParent();
        }
        if (field.getParent().isInstance(THIS_EXPR)) {
            fullName.insert(0, table.getFullyQualifiedName() + ".");
        }

        var fqn = table.getFullyQualifiedName();
        String packagePath;

        int lastDot = fqn.lastIndexOf(".");

        if (lastDot != -1) {
            packagePath = fqn.substring(0, lastDot);
        } else {
            packagePath = "";
        }

        Map<String, String> mappedClasses = new HashMap<>();

        for (String fullyQualifiedName : table.getDeclaredClasses()) {
            mappedClasses.put(fullyQualifiedName.substring(fullyQualifiedName.lastIndexOf(".") + 1), fullyQualifiedName);
        }
        var finalName = fullName.toString();


        return TypeUtils.fromString(finalName, false, mappedClasses, packagePath);
    }

    public JmmType getNewArrayType(JmmNode expr) {
        var fqn = table.getFullyQualifiedName();
        String packagePath;

        int lastDot = fqn.lastIndexOf(".");

        if (lastDot != -1) {
            packagePath = fqn.substring(0, lastDot);
        } else {
            packagePath = "";
        }

        Map<String, String> mappedClasses = new HashMap<>();

        for (String fullyQualifiedName : table.getDeclaredClasses()) {
            mappedClasses.put(fullyQualifiedName.substring(fullyQualifiedName.lastIndexOf(".") + 1), fullyQualifiedName);
        }

        return TypeUtils.fromString(expr.getChildren(TYPE).getFirst().get("name"), true, mappedClasses, packagePath);
    }


    public JmmType getNewObjectType(JmmNode expr) {
        var fqn = table.getFullyQualifiedName();
        String packagePath;

        int lastDot = fqn.lastIndexOf(".");

        if (lastDot != -1) {
            packagePath = fqn.substring(0, lastDot);
        } else {
            packagePath = "";
        }

        Map<String, String> mappedClasses = new HashMap<>();

        for (String fullyQualifiedName : table.getImports()) {
            //System.out.println("FullyQualifiedName: " + fullyQualifiedName);
            mappedClasses.put(fullyQualifiedName.substring(fullyQualifiedName.lastIndexOf(".") + 1), fullyQualifiedName);
        }

        mappedClasses.put(table.getClassName(), table.getFullyQualifiedName());

        return TypeUtils.fromString(expr.get("object"), false, mappedClasses, packagePath);
    }

    // In TypeUtils — renamed to match assignment convention: left = target, right = source
    public boolean isAssignable(JmmType leftType, JmmType rightType) {
        if (leftType.equals(rightType)) return true;

        if (leftType.isPrimitive() || rightType.isPrimitive()) return false;

        var rightFqn = rightType.asClass() != null ? rightType.asClass().fullyQualifiedName() : null;
        var leftFqn = leftType.asClass() != null ? leftType.asClass().fullyQualifiedName() : null;
        if (rightFqn == null || leftFqn == null) return false;

        SymbolTable currentTable;
        if (rightFqn.equals(table.getFullyQualifiedName()) || rightFqn.equals(table.getClassName())) {
            currentTable = table;
        } else {
            var tableOpt = table.getImportedSymbolTable(rightFqn);
            if (tableOpt.isEmpty()) {
                tableOpt = table.getImplicitImport(rightFqn);
                if (tableOpt.isEmpty()) return false;
            }
            currentTable = tableOpt.get();
        }

        var superFqn = currentTable.getSuperFullyQualifiedName();
        if (superFqn == null) superFqn = "java.lang.Object";

        while (superFqn != null) {
            if (superFqn.equals(leftFqn)) return true;
            var superTableOpt = table.getImportedSymbolTable(superFqn);
            if (superTableOpt.isEmpty()) return leftType.asClass().isImported();
            superFqn = superTableOpt.get().getSuperFullyQualifiedName();
        }

        return false;
    }

/*
    public boolean isAssignable(JmmType leftType, JmmType rightType) {
        if (!leftType.isClass() || !rightType.isClass()) return false;

        var leftName = leftType.asClass().fullyQualifiedName();
        var rightName = rightType.asClass().fullyQualifiedName();
        var cls = table.getImporter().tryClassOf(rightName).or(() -> table.getImporter().loadImplicit(rightName)); // verifies if class is imported or implicit

        if (cls.isEmpty()) return false;

        Class<?> current = cls.get();
        // checks the inheritance of the subclass (leftSide)
        while (current != null) {
            if (current.getCanonicalName().equals(leftName))
                return true; // checks name, importer loads implicit without full name
            current = current.getSuperclass();

        }

        return false;
    }
*/

    public Signature getMethodDeclSignature(JmmNode methodDecl) {
        // Ensure given node is a MethodDecl
        METHOD_DECL.check(methodDecl);

        // Get name of the method
        var methodName = methodDecl.get("name");
        var imports = table.getImports();
        var fqn = table.getFullyQualifiedName();
        Map<String, String> mappedClasses = new HashMap<>();

        mappedClasses.put(fqn.substring(fqn.lastIndexOf(".") + 1), fqn);

        for (String fullyQualifiedName : imports) {
            mappedClasses.put(fullyQualifiedName.substring(fullyQualifiedName.lastIndexOf(".") + 1), fullyQualifiedName);
        }

        String packagePath;

        int lastDot = fqn.lastIndexOf(".");

        if (lastDot != -1) {
            packagePath = fqn.substring(0, lastDot);
        } else {
            packagePath = "";
        }

        //System.out.println("[TODO] TypeUtils.getMethodDeclSignature(): Supporting only methods with a single parameter that is an int, needs to be expanded");
        var params = methodDecl.getChildren(PARAM).stream().map(param -> TypeUtils.fromString(param.getChildren().getFirst().get(JmmAttributes.TYPE.NAME), param.getChildren(TYPE).toString().contains("isArray"), mappedClasses, packagePath)).toList();

        // Create method signature with method name and types of parameters
        return new Signature(methodName, params);
    }


    public JmmType getBinExprType(JmmNode binaryExpr) {

        // Get operator
        String operator = binaryExpr.get("op");

        var firstType = getExprType(binaryExpr.getChildren(EXPR).getFirst());

        return switch (operator) {
            case "+", "*", "-", "/", "%" -> firstType;
            case ">", "<", "<=", ">=", "||", "&&", "==", "!=" -> JmmPrimitiveType.BOOLEAN;
            default ->
                    throw new RuntimeException("Unknown operator '" + operator + "' of expression '" + binaryExpr + "'");
        };
    }

    public JmmType getJmmType(JmmNode typeNode) {
        SpecsCheck.checkArgument(TYPE.check(typeNode), () -> "Expected node of kind TYPE, got " + typeNode.getKind());

        String typeName = typeNode.get("name");

        boolean isArray = typeNode.getOptional("isArray").map(Boolean::parseBoolean).orElse(false)
                || typeName.contains("[]");

        typeName = typeName.replace("[]", "");

        var fqn = table.getFullyQualifiedName();
        String packagePath = fqn.contains(".") ? fqn.substring(0, fqn.lastIndexOf(".")) : "";

        Map<String, String> mappedClasses = new HashMap<>();
        for (String imp : table.getImports()) {
            mappedClasses.put(imp.substring(imp.lastIndexOf(".") + 1), imp);
        }
        mappedClasses.put(table.getClassName(), table.getFullyQualifiedName());

        return fromString(typeName, isArray, mappedClasses, packagePath);
    }

    public JmmType getVarExprType(JmmNode varRefExpr) {

        var varRefName = varRefExpr.get("name");
        var curNode = varRefExpr.getParent();
        //System.out.println(curNode);

        var inMethod = false;


        while (curNode != null) {
            if (METHOD_DECL.check(curNode)) {
                inMethod = true;
                break;
            }
            curNode = curNode.getParent();
        }

        if (inMethod && table.getMethod(getMethodDeclSignature(curNode)).isPresent()) {
            var method = table.getMethod(getMethodDeclSignature(curNode)).get();


            if (method.getLocalVariable(varRefName).isPresent()) {
                return method.getLocalVariable(varRefName).get().type();
            } else if (method.getParameter(varRefName).isPresent()) {
                return method.getParameter(varRefName).get().type();
            }
        }

        if (table.getField(varRefName).isPresent()) {
            return table.getField(varRefName).get().type();
        }

        for (String importString : table.getImports()) {
            String className = importString.substring(importString.lastIndexOf('.') + 1);
            if (className.equals(varRefName)) {
                return JmmClassType.ofStaticReference(importString, true);
            }
        }

        if (table.getClassName().equals(varRefName))
            return JmmClassType.ofInstance(table.getFullyQualifiedName(), false);

        return null;
    }

    public JmmType getArrayExprType(JmmNode arrayExpr) {

        var fqn = table.getFullyQualifiedName();
        String packagePath;

        int lastDot = fqn.lastIndexOf(".");

        if (lastDot != -1) {
            packagePath = fqn.substring(0, lastDot);
        } else {
            packagePath = "";
        }

        Map<String, String> mappedClasses = new HashMap<>();

        for (String fullyQualifiedName : table.getDeclaredClasses()) {
            mappedClasses.put(fullyQualifiedName.substring(fullyQualifiedName.lastIndexOf(".") + 1), fullyQualifiedName);
        }

        return TypeUtils.fromString(arrayExpr.get("name"), false, mappedClasses, packagePath);
    }
}

