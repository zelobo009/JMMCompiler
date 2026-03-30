package pt.up.fe.comp2026.analysis.passes;

import pt.up.fe.comp.jmm.analysis.table.SymbolTable;
import pt.up.fe.comp.jmm.ast.JmmNode;
import pt.up.fe.comp2026.analysis.AnalysisVisitor;
import pt.up.fe.comp2026.jmm.ast.JmmKind;

public class IfBooleanStmt extends AnalysisVisitor {

    @Override
    protected void buildVisitor(){
        addVisit(JmmKind.IF_STMT, this::visitIfStmt);
    }

    public Void visitIfStmt(JmmNode IfStmt, SymbolTable table){
        var condition = IfStmt.getChildren();



        return null;
    }

}
