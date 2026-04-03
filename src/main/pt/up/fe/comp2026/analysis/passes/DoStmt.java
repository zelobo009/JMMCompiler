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

public class DoStmt extends AnalysisVisitor {

    @Override
    protected void buildVisitor(){
        addVisit(JmmKind.DO_STMT, this::visitDoStmt);
    }

    public Void visitDoStmt(JmmNode doStmt, SymbolTable table){

        var typeutils = new TypeUtils(table);
        var condition = doStmt.getChildren(JmmKind.EXPR).getLast();

        if(!typeutils.getExprType(condition).equals(JmmPrimitiveType.BOOLEAN)){

            var message = "If statement condition must be of type bool";

            addReport(Report.newError(Stage.SEMANTIC, NodeUtils.getLine(doStmt),
                    NodeUtils.getColumn(doStmt), message, null)
            );
            return null;
        }

        return null;
    }

}