package pt.up.fe.comp2026.analysis.passes;

import pt.up.fe.comp.jmm.analysis.table.SymbolTable;
import pt.up.fe.comp.jmm.ast.JmmNode;
import pt.up.fe.comp2026.analysis.AnalysisVisitor;
import pt.up.fe.comp2026.ast.TypeUtils;
import pt.up.fe.comp2026.jmm.ast.JmmAttributes;
import pt.up.fe.comp2026.jmm.ast.JmmKind;

public class AssignmentStmt extends AnalysisVisitor {

    @Override
    protected void buildVisitor(){
        addVisit(JmmKind.ASSIGN_STMT, this::visitAssignStmt);
        //addVisit(JmmKind.ARRAY_ASSIGN_STMT, this::visitArrayAssignStmt);
    }

    public Void visitAssignStmt(JmmNode assignStmt, SymbolTable table){
        var typeutils = new TypeUtils(table);

        var objectType = typeutils.getVarExprType(assignStmt.getChildren().getFirst());

        var exprType = typeutils.getExprType(assignStmt.getChildren(JmmKind.EXPR).getFirst());

        if(!objectType.equals(exprType)){

        }
        return null;
    }
}
