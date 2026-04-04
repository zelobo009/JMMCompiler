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

public class LengthExpr extends AnalysisVisitor {

    @Override
    protected void buildVisitor() {
        addVisit(JmmKind.LENGTH_EXPR, this::visitLengthExpr);
    }

    public Void visitLengthExpr(JmmNode lengthExpr, SymbolTable table) {

        var typeutils = new TypeUtils(table);
        var objectType = typeutils.getExprType(lengthExpr.getChildren(JmmKind.EXPR).getFirst());

        if(!objectType.isArray()){
            addReport(Report.newError(Stage.SEMANTIC,
                    NodeUtils.getLine(lengthExpr),
                    NodeUtils.getColumn(lengthExpr),
                    "Length can only be used in array types, '" + objectType + "'given.",
                    null));
        }
        return null;
    }
}