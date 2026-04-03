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

public class ForStmt extends AnalysisVisitor {

    @Override
    protected void buildVisitor(){
        addVisit(JmmKind.FOR_STMT, this::visitForStmt);
    }

    public Void visitForStmt(JmmNode forStmt, SymbolTable table){

        var typeutils = new TypeUtils(table);
        var condition = forStmt.getChildren(JmmKind.EXPR).getFirst();

        var children = forStmt.getChildren();

        if(children.getFirst().getKind() != JmmKind.ASSIGN_STMT || children.get(2).getKind() != JmmKind.ASSIGN_STMT){

            var message = "First and last statement must be assignments";

            addReport(Report.newError(Stage.SEMANTIC, NodeUtils.getLine(forStmt),
                    NodeUtils.getColumn(forStmt), message, null)
            );
        }



        if(!typeutils.getExprType(condition).equals(JmmPrimitiveType.BOOLEAN)){

            var message = "Middle expression condition must be of type bool";

            addReport(Report.newError(Stage.SEMANTIC, NodeUtils.getLine(forStmt),
                    NodeUtils.getColumn(forStmt), message, null)
            );
            return null;
        }



        return null;
    }

}
