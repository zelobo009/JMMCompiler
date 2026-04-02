package pt.up.fe.comp2026.analysis.passes;

import pt.up.fe.comp.jmm.analysis.table.Signature;
import pt.up.fe.comp.jmm.analysis.table.Symbol;
import pt.up.fe.comp.jmm.analysis.table.SymbolTable;
import pt.up.fe.comp.jmm.ast.JmmNode;
import pt.up.fe.comp2026.analysis.AnalysisVisitor;
import pt.up.fe.comp2026.analysis.AnalysisVisitorWithTable;
import pt.up.fe.comp2026.ast.TypeUtils;
import pt.up.fe.comp2026.jmm.ast.JmmKind;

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

        if (targetType.isPrimitive()) {
            addReport(newError(expr, "Cannot call methods on primitive type " + targetType));
            return null;
        }

        if (targetType.isClass()) {
            String fqn = targetType.asClass().fullyQualifiedName();

            var importedTableOpt = this.table.getImportedSymbolTable(fqn);

            if (importedTableOpt.isPresent()) {
                var externalTable = importedTableOpt.get();

                var argTypes = children.stream().skip(1).map(types::getExprType).toList();
                var signature = new Signature(methodName, argTypes);

                if (externalTable.getMethod(signature).isEmpty()) {
                    addReport(newError(expr, "Method '" + methodName + "' not found in " + fqn));
                }
            }
        }

        return null;
    }
}
