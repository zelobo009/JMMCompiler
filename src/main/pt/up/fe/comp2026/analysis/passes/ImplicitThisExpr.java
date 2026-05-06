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
import pt.up.fe.comp2026.symboltable.JmmSymbolTable;

import java.sql.SQLOutput;

public class ImplicitThisExpr extends AnalysisVisitorWithTable {

    public ImplicitThisExpr(SymbolTable table) {
        super(table);
    }

    @Override
    protected void buildVisitor() {
        addVisit(JmmKind.IMPLICIT_THIS_EXPR, this::visitImplicitThisExpr);
    }

    private Void visitImplicitThisExpr(JmmNode expr, SymbolTable table) {
        var importer = ((JmmSymbolTable) table).getImporter();

        var methodName = expr.get("name");
        var children = expr.getChildren();

        var argTypes = children.stream().map(types::getExprType).toList();

        var methodsWithName = new java.util.ArrayList<>(table.getMethods().stream()
                .filter(m -> m.name().equals(methodName))
                .toList());

        var Sfqn = table.getSuperFullyQualifiedName();

        //collect possible methods from super of current table, even if imported. therefore, collecting all methods with same name.
        var targetTable = table;
        while (Sfqn != null) {
            var superTableOpt = importer.getSymbolTableOf(Sfqn);
            if (superTableOpt.isPresent()) {
                targetTable = superTableOpt.get();
                methodsWithName.addAll(targetTable.getMethods().stream()
                        .filter(m -> m.name().equals(methodName))
                        .toList());
            }
            Sfqn = targetTable.getSuperFullyQualifiedName();
        }

        if (methodsWithName.isEmpty()) {
            addReport(newError(expr, "Method '" + methodName + "' does not exist in class " + table.getFullyQualifiedName()));
            return null;
        }

        var methodsWithCorrectCount = methodsWithName.stream()
                .filter(m -> m.parameters().size() == argTypes.size())
                .toList();

        if (methodsWithCorrectCount.isEmpty()) {
            int expected = methodsWithName.getFirst().parameters().size();
            addReport(newError(expr, String.format(
                    "Method '%s' in class %s expects %d arguments, but %d were provided.",
                    methodName, table.getFullyQualifiedName(), expected, argTypes.size())));
            return null;
        }

        boolean matchFound = false;
        for (var method : methodsWithCorrectCount) {
            var params = method.parameters();
            boolean typesMatch = true;

            for (int i = 0; i < argTypes.size(); i++) {
                var argType = argTypes.get(i);
                var paramType = params.get(i).type();

                if (!types.isAssignable(paramType, argType)) {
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

        return null;
    }

}
