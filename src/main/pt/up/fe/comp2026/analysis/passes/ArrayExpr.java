package pt.up.fe.comp2026.analysis.passes;

import pt.up.fe.comp.jmm.analysis.table.SymbolTable;
import pt.up.fe.comp.jmm.analysis.table.type.impls.JmmPrimitiveType;
import pt.up.fe.comp.jmm.ast.JmmNode;
import pt.up.fe.comp.jmm.report.Report;
import pt.up.fe.comp.jmm.report.Stage;
import pt.up.fe.comp2026.analysis.AnalysisVisitor;
import pt.up.fe.comp2026.ast.NodeUtils;
import pt.up.fe.comp2026.ast.TypeUtils;
import pt.up.fe.comp2026.jmm.ast.JmmKind;

public class ArrayExpr extends AnalysisVisitor {

    @Override
    protected void buildVisitor() {
        addVisit(JmmKind.ARRAY_EXPR, this::visitArrayExpr);
    }

    public Void visitArrayExpr(JmmNode arrayExpr, SymbolTable table) {

        var typeutils = new TypeUtils(table);
        var sizeType = typeutils.getExprType(arrayExpr.getChildren(JmmKind.EXPR).getLast());

        if(!sizeType.equals(JmmPrimitiveType.INT)){
            addReport(Report.newError(Stage.SEMANTIC,
                    NodeUtils.getLine(arrayExpr),
                    NodeUtils.getColumn(arrayExpr),
                    "Array size must be of type 'INT' and not of '" + sizeType + "'.",
                    null));
        }
        return null;
    }
}
