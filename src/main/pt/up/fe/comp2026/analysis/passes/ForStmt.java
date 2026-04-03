package pt.up.fe.comp2026.analysis.passes;

import pt.up.fe.comp.jmm.analysis.table.SymbolTable;
import pt.up.fe.comp.jmm.analysis.table.type.impls.JmmClassType;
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
    protected void buildVisitor() {
        addVisit(JmmKind.FOR_STMT, this::visitForStmt);
        addVisit(JmmKind.FOR_ASSIGN, this::visitForAssign);
    }

    public Void visitForStmt(JmmNode forStmt, SymbolTable table) {

        var typeutils = new TypeUtils(table);
        var condition = forStmt.getChildren(JmmKind.EXPR).getFirst();

        var children = forStmt.getChildren();

        if (!typeutils.getExprType(condition).equals(JmmPrimitiveType.BOOLEAN)) {

            var message = "Middle expression condition must be of type bool";

            addReport(Report.newError(Stage.SEMANTIC, NodeUtils.getLine(forStmt),
                    NodeUtils.getColumn(forStmt), message, null)
            );
            return null;
        }


        return null;
    }

    public Void visitForAssign(JmmNode forAssign, SymbolTable table) {
        var typeUtils = new TypeUtils(table);


        var leftType  = typeUtils.getVarExprType(forAssign);
        var rightType = typeUtils.getExprType(forAssign.getChildren().getLast());

        if (leftType == null || rightType == null) return null;

        if(leftType.isArray()){
            leftType =  leftType.asArray().itemType();
        }

        //System.out.println("Children of node are: " + forAssign.getChildren());
        //System.out.println("Retrieving expr type of case: " + forAssign.getChildren().getLast());

        if(rightType.isArray()){
            rightType = rightType.asArray().itemType();
        }
        //System.out.println("Left type is: " + leftType);

        //System.out.println("Right type is: " + rightType);

        if (leftType == null || rightType == null) return null;
        if (leftType.equals(rightType)) return null;

        var currentClass = table.getFullyQualifiedName();
        var superClass   = table.getSuperFullyQualifiedName();


        if( (superClass != null) && rightType.equals(JmmClassType.ofInstance(currentClass, false))  && leftType.equals(JmmClassType.ofInstance(superClass, true))){
            return null;
        }

        if (typeUtils.isAssignable(leftType, rightType)) return null;

        addReport(Report.newError(Stage.SEMANTIC,
                NodeUtils.getLine(forAssign),
                NodeUtils.getColumn(forAssign),
                "Cannot assign '" + rightType + "' to variable of type '" + leftType + "'",
                null));

        return null;
        
    }
}
