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
import pt.up.fe.comp2026.jmm.ast.JmmAttributes;
import pt.up.fe.comp2026.jmm.ast.JmmKind;
import pt.up.fe.comp2026.symboltable.JmmSymbolTable;

public class AssignmentStmt extends AnalysisVisitor {

    @Override
    protected void buildVisitor() {
        addVisit(JmmKind.ASSIGN_STMT, this::visitAssignStmt);
        addVisit(JmmKind.ARRAY_ASSIGN_STMT, this::visitArrayAssignStmt);
    }

    public Void visitAssignStmt(JmmNode assignStmt, SymbolTable table) {
        var typeUtils = new TypeUtils(table);


        var leftType = typeUtils.getVarExprType(assignStmt);
        var rightType = typeUtils.getExprType(assignStmt.getChildren().getLast());

        if (leftType == null || rightType == null) return null;

        if (leftType.isArray() && assignStmt.getChildren().getLast().getKind().equals(JmmKind.ARRAY_EXPR)) {
            leftType = leftType.asArray().itemType();
        }

        //System.out.println("Children of node are: " + assignStmt.getChildren());
        //System.out.println("Retrieving expr type of case: " + assignStmt.getChildren().getLast());

        if (rightType.isArray() && assignStmt.getChildren().getLast().getKind().equals(JmmKind.ARRAY_EXPR)) {
            rightType = rightType.asArray().itemType();
        }
        //System.out.println("Left type is: " + leftType);

        //System.out.println("Right type is: " + rightType);

        if (leftType == null || rightType == null) return null;
        if (leftType.equals(rightType)) return null;

        var currentClass = table.getFullyQualifiedName();
        var superClass = table.getSuperFullyQualifiedName();


        if ((superClass != null) && rightType.equals(JmmClassType.ofInstance(currentClass, false)) && leftType.equals(JmmClassType.ofInstance(superClass, true))) {
            return null;
        }

        if (typeUtils.isAssignable(leftType, rightType)) return null;

        addReport(Report.newError(Stage.SEMANTIC,
                NodeUtils.getLine(assignStmt),
                NodeUtils.getColumn(assignStmt),
                "Cannot assign '" + rightType + "' to variable of type '" + leftType + "'",
                null));


        return null;

    }

    public Void visitArrayAssignStmt(JmmNode assignArrayStmt, SymbolTable table) {
        var typeUtils = new TypeUtils(table);



        var leftType = typeUtils.getVarExprType(assignArrayStmt).asArray().itemType();


        var sizeType = typeUtils.getExprType(assignArrayStmt.getChildren(JmmKind.EXPR).getFirst());

        System.out.println(assignArrayStmt.getChildren());

        if(!sizeType.equals(JmmPrimitiveType.INT)){
            addReport(Report.newError(Stage.SEMANTIC,
                    NodeUtils.getLine(assignArrayStmt),
                    NodeUtils.getColumn(assignArrayStmt),
                    "Array index must be of type 'INT' and not of '" + sizeType + "'.",
                    null));

        }

        var rightType = typeUtils.getExprType(assignArrayStmt.getChildren().getLast());

        System.out.println(leftType + "   " + rightType);

        System.out.println(rightType);


        if (leftType == null || rightType == null) return null;

        //System.out.println("Children of node are: " + assignStmt.getChildren());
        //System.out.println("Retrieving expr type of case: " + assignStmt.getChildren().getLast());

        if (rightType.isArray() && assignArrayStmt.getChildren().getLast().getKind().equals(JmmKind.ARRAY_EXPR)) {
            rightType = rightType.asArray().itemType();
        }
        //System.out.println("Left type is: " + leftType);

        //System.out.println("Right type is: " + rightType);

        if (leftType.equals(rightType)) return null;

        var currentClass = table.getFullyQualifiedName();
        var superClass = table.getSuperFullyQualifiedName();


        if ((superClass != null) && rightType.equals(JmmClassType.ofInstance(currentClass, false)) && leftType.equals(JmmClassType.ofInstance(superClass, true))) {
            return null;
        }

        if (typeUtils.isAssignable(leftType, rightType)) return null;

        addReport(Report.newError(Stage.SEMANTIC,
                NodeUtils.getLine(assignArrayStmt),
                NodeUtils.getColumn(assignArrayStmt),
                "Cannot assign '" + rightType + "' to variable of type '" + leftType + "'",
                null));

        return null;
    }

}
