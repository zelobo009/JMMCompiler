package pt.up.fe.comp2026.analysis.passes;

import pt.up.fe.comp.jmm.analysis.table.Signature;
import pt.up.fe.comp.jmm.analysis.table.Symbol;
import pt.up.fe.comp.jmm.analysis.table.SymbolTable;
import pt.up.fe.comp.jmm.analysis.table.reflection.Importer;
import pt.up.fe.comp.jmm.analysis.table.type.JmmType;
import pt.up.fe.comp.jmm.ast.JmmNode;
import pt.up.fe.comp2026.analysis.AnalysisVisitor;
import pt.up.fe.comp2026.analysis.AnalysisVisitorWithTable;
import pt.up.fe.comp2026.ast.TypeUtils;
import pt.up.fe.comp2026.jmm.ast.JmmKind;

import java.sql.SQLOutput;

public class MethodExpr extends AnalysisVisitorWithTable {

    public MethodExpr(SymbolTable table) {
        super(table);
    }

    @Override
    protected void buildVisitor() {
        addVisit(JmmKind.METHOD_EXPR, this::visitMethodExpr);
    }

    private Void visitMethodExpr(JmmNode expr, SymbolTable table) {
        var methodName = expr.get("name");
        var children = expr.getChildren();
        var target = children.getFirst();
        //System.out.println(target);
        var targetType = types.getExprType(target);

        String fqn = targetType.asClass().fullyQualifiedName();

        if (targetType.isPrimitive()) {
            addReport(newError(expr, "Cannot call methods on primitive type " + targetType));
            return null;
        }

        SymbolTable targetTable = null;
        boolean isLocal = fqn.equals(this.table.getClassName()) || fqn.equals(this.table.getFullyQualifiedName());

        if (isLocal) {
            if (target.getKind().toString().equals("THIS_EXPR")) {
                JmmNode current = expr.getParent();
                while (current != null) {
                    if (current.getKind().toString().equals("METHOD_DECL") && "main".equals(current.get("name"))) {
                        addReport(newError(expr, "Cannot use 'this' in a static context."));
                        return null;
                    }
                    current = current.getParent();
                }
            }
            targetTable = this.table;
        } else {
            var importedTableOpt = this.table.getImportedSymbolTable(fqn);
            if (importedTableOpt.isPresent()) {
                targetTable = importedTableOpt.get();
            }
        }

        if (targetTable != null) {

            //System.out.println(externalTable.print());
            var argTypes = children.stream().skip(1).map(types::getExprType).toList();

            var methodsWithName = new java.util.ArrayList<>(targetTable.getMethods().stream()
                    .filter(m -> m.name().equals(methodName))
                    .toList());

            var Sfqn = targetTable.getSuperFullyQualifiedName();

            //collect possible methods from super of current table, even if imported. therefore, collecting all methods with same name.
            while (Sfqn != null) {
                var superTableOpt = this.table.getImportedSymbolTable(Sfqn);
                if (superTableOpt.isPresent()) {
                    targetTable = superTableOpt.get();
                    methodsWithName.addAll(targetTable.getMethods().stream()
                            .filter(m -> m.name().equals(methodName))
                            .toList());
                }
                Sfqn = targetTable.getSuperFullyQualifiedName();

            }

            /*
            if (isLocal && this.table.getSuperFullyQualifiedName() != null) {
                var superTableOpt = this.table.getImportedSymbolTable(this.table.getSuperFullyQualifiedName());
                if (superTableOpt.isPresent()) {
                    targetTable = superTableOpt.get();
                    // Re-run the search on the super table
                    methodsWithName.addAll(targetTable.getMethods().stream()
                            .filter(m -> m.name().equals(methodName))
                            .toList());
                }
            }*/

            if (methodsWithName.isEmpty()) {
                addReport(newError(expr, "Method '" + methodName + "' does not exist in class " + fqn));
                return null;
            }
            //System.out.println(methodName);
            //System.out.println("ALL METH:"+ methodsWithName);

            var methodsWithCorrectCount = methodsWithName.stream()
                    .filter(m -> m.parameters().size() == argTypes.size())
                    .toList();

            if (methodsWithCorrectCount.isEmpty()) {
                int expected = methodsWithName.getFirst().parameters().size();
                System.out.println("FAILED");
                addReport(newError(expr, String.format(
                        "Method '%s' in class %s expects %d arguments, but %d were provided.",
                        methodName, fqn, expected, argTypes.size())));
                return null;
            }

            boolean matchFound = false;
            for (var method : methodsWithCorrectCount) {
                var params = method.parameters();
                boolean typesMatch = true;

                for (int i = 0; i < argTypes.size(); i++) {
                    var argType = argTypes.get(i);
                    var paramType = params.get(i).type();

                    if (!isAssignable(argType, paramType)) {
                        System.out.println("MISMATCH: " + argType + " " + paramType);
                        typesMatch = false;
                        break;
                    }
                }

                if (typesMatch) {
                    matchFound = true;
                    break;
                }
            }

            if (!matchFound) {
                addReport(newError(expr, "Argument types do not match the parameters for method '" + methodName + "'."));
            }

        }

        return null;
    }

    private boolean isAssignable(JmmType argType, JmmType paramType) {
        if (argType.equals(paramType)) return true;

        if (argType.isPrimitive() || paramType.isPrimitive()) return false;

        var argFqn = argType.asClass() != null ? argType.asClass().fullyQualifiedName() : null;
        var paramFqn = paramType.asClass() != null ? paramType.asClass().fullyQualifiedName() : null;
        if (argFqn == null || paramFqn == null) return false;

        SymbolTable currentTable;
        if (argFqn.equals(this.table.getFullyQualifiedName()) || argFqn.equals(this.table.getClassName())) {
            currentTable = this.table;
        } else {
            var tableOpt = this.table.getImportedSymbolTable(argFqn);
            if (tableOpt.isEmpty()) return false;
            currentTable = tableOpt.get();
        }

        var superFqn = currentTable.getSuperFullyQualifiedName();

        if (superFqn == null) superFqn = "java.lang.Object";

        while (superFqn != null) {
            if (superFqn.equals(paramFqn)) return true;

            var superTableOpt = this.table.getImportedSymbolTable(superFqn);
            if (superTableOpt.isEmpty()) return paramType.asClass().isImported();
            superFqn = superTableOpt.get().getSuperFullyQualifiedName();
        }

        return false;
    }
}
