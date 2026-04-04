package pt.up.fe.comp2026.analysis.passes;

import pt.up.fe.comp.jmm.analysis.table.SymbolTable;
import pt.up.fe.comp.jmm.analysis.table.type.JmmType;
import pt.up.fe.comp.jmm.analysis.table.type.impls.JmmPrimitiveType;
import pt.up.fe.comp.jmm.ast.JmmNode;
import pt.up.fe.comp.jmm.report.Report;
import pt.up.fe.comp.jmm.report.Stage;
import pt.up.fe.comp2026.analysis.AnalysisVisitor;
import pt.up.fe.comp2026.ast.NodeUtils;
import pt.up.fe.comp2026.ast.TypeUtils;
import pt.up.fe.comp2026.jmm.ast.JmmAttributes;
import pt.up.fe.comp2026.jmm.ast.JmmKind;

import java.util.Set;

public class OperationType extends AnalysisVisitor {

    @Override
    protected void buildVisitor() {
        addVisit(JmmKind.BINARY_EXPR, this::visitBinaryExpr);
        addVisit(JmmKind.UNARY_EXPR, this::visitUnaryExpr);
        addVisit(JmmKind.NEGATION_EXPR, this::visitNegExpr);

    }


    public Void visitBinaryExpr(JmmNode binaryExpr, SymbolTable table) {

        var typeutils = new TypeUtils(table);
        JmmType exprType = typeutils.getExprType(binaryExpr);

        var operator = binaryExpr.get("op");

        var firstType = typeutils.getExprType(binaryExpr.getChildren().getFirst());

        var secondType = typeutils.getExprType(binaryExpr.getChildren().getLast());

        if (!firstType.equals(secondType)) {
            var message = "The two operands must have the same type: " + firstType + "," + secondType;

            addReport(Report.newError(Stage.SEMANTIC, NodeUtils.getLine(binaryExpr),
                    NodeUtils.getColumn(binaryExpr), message, null)
            );
            return null;
        }

        switch (operator) {
            case "+", "-", "*", "/", "%":

                if (!TypeUtils.NUMERIC_TYPES.contains(firstType)) {
                    var message = "The arguments must be numeric";

                    addReport(Report.newError(Stage.SEMANTIC, NodeUtils.getLine(binaryExpr),
                            NodeUtils.getColumn(binaryExpr), message, null)
                    );
                    return null;
                }
                break;

            case ">", "<", ">=", "<=":

                if (!TypeUtils.COMPARABLE_TYPES.contains(firstType)) {
                    var message = "The arguments must be comparable";

                    addReport(Report.newError(Stage.SEMANTIC, NodeUtils.getLine(binaryExpr),
                            NodeUtils.getColumn(binaryExpr), message, null)
                    );
                    return null;
                }

                break;
            case "&&", "||":

                if (!firstType.equals(exprType)) {
                    var message = "First operation argument expected to be bool";

                    addReport(Report.newError(Stage.SEMANTIC, NodeUtils.getLine(binaryExpr),
                            NodeUtils.getColumn(binaryExpr), message, null)
                    );

                    return null;
                }
                if (!secondType.equals(exprType)) {
                    var message = "Second operation argument expected to be bool";

                    addReport(Report.newError(Stage.SEMANTIC, NodeUtils.getLine(binaryExpr),
                            NodeUtils.getColumn(binaryExpr), message, null)
                    );
                    return null;
                }
                break;
            case "==", "!=":
                return null;
            default:
                break;
        }


        return null;

    }

    public Void visitUnaryExpr(JmmNode unaryExpr, SymbolTable table) {

        var typeutils = new TypeUtils(table);
        JmmType exprType = typeutils.getExprType(unaryExpr.getChildren().getFirst());

        if(!TypeUtils.NUMERIC_TYPES.contains(exprType)){
            var message = "Unary operator expects a numeric type. Received following Type:" + exprType;

            addReport(Report.newError(Stage.SEMANTIC, NodeUtils.getLine(unaryExpr),
                    NodeUtils.getColumn(unaryExpr), message, null)
            );
        }

        return null;
    }


    public Void visitNegExpr(JmmNode negExpr, SymbolTable table) {

        var typeutils = new TypeUtils(table);
        JmmType exprType = typeutils.getExprType(negExpr.getChildren().getFirst());

        if(!exprType.equals(JmmPrimitiveType.BOOLEAN)){
            var message = "Negation unary operator expects a boolean type. Received following Type:" + exprType;

            addReport(Report.newError(Stage.SEMANTIC, NodeUtils.getLine(negExpr),
                    NodeUtils.getColumn(negExpr), message, null)
            );
        }
        return null;
    }
}
