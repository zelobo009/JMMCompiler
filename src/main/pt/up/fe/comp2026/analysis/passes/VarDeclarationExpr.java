package pt.up.fe.comp2026.analysis.passes;

import pt.up.fe.comp.jmm.analysis.table.SymbolTable;
import pt.up.fe.comp.jmm.ast.JmmNode;
import pt.up.fe.comp.jmm.report.Report;
import pt.up.fe.comp.jmm.report.Stage;
import pt.up.fe.comp2026.analysis.AnalysisVisitor;
import pt.up.fe.comp2026.ast.NodeUtils;
import pt.up.fe.comp2026.ast.TypeUtils;
import pt.up.fe.comp2026.jmm.ast.JmmKind;

public class VarDeclarationExpr extends AnalysisVisitor {

    @Override
    protected void buildVisitor() {
        addVisit(JmmKind.VAR_DECL, this::visitVarDecl);
    }

    public Void visitVarDecl(JmmNode varDecl, SymbolTable table) {
        var typeUtils = new TypeUtils(table);

        if (varDecl.getNumChildren() > 1) {

            var typeNode = varDecl.getChild(0);

            JmmNode exprNode = varDecl.getChild(1);

            var leftType = typeUtils.getJmmType(typeNode);
            var rightType = typeUtils.getExprType(exprNode);

            if (leftType == null || rightType == null) return null;

            if (!typeUtils.isAssignable(leftType, rightType)) {
                var report = Report.newError(Stage.SEMANTIC,
                        NodeUtils.getLine(varDecl),
                        NodeUtils.getColumn(varDecl),
                        "Incompatible types: variable '" + varDecl.get("name") +
                                "' is of type '" + leftType + "' but initialized with '" + rightType + "'",
                        null);
                addReport(report);
            }
        }
        return null;
    }
}