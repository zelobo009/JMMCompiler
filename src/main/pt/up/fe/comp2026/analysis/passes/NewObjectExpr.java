package pt.up.fe.comp2026.analysis.passes;

import pt.up.fe.comp.jmm.analysis.table.Symbol;
import pt.up.fe.comp.jmm.analysis.table.SymbolTable;
import pt.up.fe.comp.jmm.ast.JmmNode;
import pt.up.fe.comp.jmm.report.Report;
import pt.up.fe.comp.jmm.report.Stage;
import pt.up.fe.comp2026.analysis.AnalysisVisitorWithTable;
import pt.up.fe.comp2026.ast.NodeUtils;
import pt.up.fe.comp2026.ast.TypeUtils;
import pt.up.fe.comp2026.jmm.ast.JmmKind;
import pt.up.fe.comp2026.symboltable.JmmSymbolTable;

public class NewObjectExpr extends AnalysisVisitorWithTable {

    public NewObjectExpr(SymbolTable table) {
        super(table);
    }

    @Override
    protected void buildVisitor() {
        addVisit(JmmKind.NEW_OBJECT_EXPR, this::visitNewObjectExpr);
    }

    private Void visitNewObjectExpr(JmmNode expr, SymbolTable table) {

        var className = expr.get("object");
        var typeUtils = new TypeUtils(table);
        var importer = ((JmmSymbolTable) table).getImporter();

        SymbolTable targetTable = null;
        if (className.equals(table.getClassName()) || className.equals(table.getFullyQualifiedName())) {
            targetTable = table;
        }
        else {
            var fqn = table.getImports().stream()
                    .filter(imp -> imp.equals(className) || imp.endsWith("." + className))
                    .findFirst()
                    .flatMap(table::getImportedFullyQualifiedName)
                    .orElse(className);

            var symTable = importer.getSymbolTableOf(fqn);
            if (symTable.isEmpty()) {
                symTable = ((JmmSymbolTable) table).getImplicitImport(fqn);

                if (symTable.isEmpty()) {
                    addReport(Report.newError(Stage.SEMANTIC,
                            NodeUtils.getLine(expr), NodeUtils.getColumn(expr),
                            "Cannot instantiate unknown class '" + className + "'", null));
                    return null;
                }
            }

            targetTable = symTable.get();
        }

        var argTypes = expr.getChildren(JmmKind.EXPR).stream()
                .map(typeUtils::getExprType)
                .toList();

        var constructors = targetTable.getMethods("<init>");

        if (constructors.isEmpty() && !argTypes.isEmpty()) {
            addReport(Report.newError(Stage.SEMANTIC,
                    NodeUtils.getLine(expr), NodeUtils.getColumn(expr),
                    "No constructor in '" + className + "' accepts " + argTypes.size() + " argument(s)",
                    null));
            return null;
        }

        boolean matchFound = constructors.stream().anyMatch(ctor -> {
            var params = ctor.parameters().stream().map(Symbol::type).toList();
            if (params.size() != argTypes.size()) return false;
            for (int i = 0; i < params.size(); i++) {
                if (!typeUtils.isAssignable(params.get(i), argTypes.get(i))) return false;
            }
            return true;
        });

        if (!constructors.isEmpty() && !matchFound) {
            addReport(Report.newError(Stage.SEMANTIC,
                    NodeUtils.getLine(expr), NodeUtils.getColumn(expr),
                    "No matching constructor found in '" + className + "' for argument types " + argTypes,
                    null));
        }

        return null;
    }
}
