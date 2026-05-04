package pt.up.fe.comp2026.optimization.visitors;

import org.w3c.dom.Node;
import pt.up.fe.comp.jmm.ast.AJmmVisitor;
import pt.up.fe.comp.jmm.ast.JmmNode;
import pt.up.fe.comp.jmm.ast.JmmNodeImpl;
import pt.up.fe.comp2026.ast.NodeUtils;
import pt.up.fe.comp2026.jmm.ast.JmmKind;

import static pt.up.fe.comp2026.jmm.ast.JmmKind.EXPR;

public class ConstantFolding extends AJmmVisitor<Void, Boolean> {

    private Boolean changes = false;


    @Override
    protected void buildVisitor() {
        addVisit(JmmKind.METHOD_DECL, this::visitMethodDecl);
        addVisit(JmmKind.BINARY_EXPR, this::visitBinExpr);
        setDefaultVisit(this::defaultVisit);

    }

    private Boolean visitMethodDecl(JmmNode method, Void unused) {
        for (var child : method.getChildren()) {
            visit(child, null);
        }

        return changes;
    }

    private Boolean defaultVisit(JmmNode node, Void unused) {
        for (var child : node.getChildren()) {
            visit(child, null);
        }
        return changes;
    }

    public Boolean hasChanges() {
        return changes;
    }

    private Boolean visitBinExpr(JmmNode expr, Void unused) {

        for (var child : expr.getChildren()) {
            visit(child, unused);
        }

        var left = expr.getChildren(EXPR).getFirst();
        var right = expr.getChildren(EXPR).getLast();
        var op = expr.get("op");

        JmmNode resNode = null;

        if(left.isInstance(JmmKind.INTEGER_LITERAL)&&right.isInstance(JmmKind.INTEGER_LITERAL)) {
            var leftValue = NodeUtils.getIntegerAttribute(left, "value", "0");
            var rightValue = NodeUtils.getIntegerAttribute(right, "value", "0");


            switch (op) {
                case "+", "-", "*", "/", "%" -> {
                    int res = switch (op) {
                        case "+" -> leftValue + rightValue;
                        case "-" -> leftValue - rightValue;
                        case "*" -> leftValue * rightValue;
                        case "/" -> leftValue / rightValue;
                        case "%" -> leftValue % rightValue;
                        default -> throw new IllegalStateException("Unknown operator: " + op);
                    };
                    resNode = left.copy();
                    resNode.put("value", Integer.toString(res));
                }

                case "<", ">", "<=", ">=", "==", "!=" -> {
                    boolean res = switch (op) {
                        case "<"  -> leftValue < rightValue;
                        case ">"  -> leftValue > rightValue;
                        case "<=" -> leftValue <= rightValue;
                        case ">=" -> leftValue >= rightValue;
                        case "==" -> leftValue == rightValue;
                        case "!=" -> leftValue != rightValue;
                        default -> throw new IllegalStateException("Unknown comparison op: " + op);
                    };
                    resNode = new JmmNodeImpl(JmmKind.BOOLEAN_LITERAL);
                    resNode.put("value", Boolean.toString(res));
                }
            }
        }
        else if (left.isInstance(JmmKind.BOOLEAN_LITERAL)&&right.isInstance(JmmKind.BOOLEAN_LITERAL)) {
            var leftValue = Boolean.parseBoolean(left.get("value"));
            var rightValue = Boolean.parseBoolean(right.get("value"));

            boolean res = switch (op) {
                case "&&" -> leftValue && rightValue;
                case "||" -> leftValue || rightValue;
                case "==" -> leftValue == rightValue;
                case "!=" -> leftValue != rightValue;
                default -> throw new IllegalStateException("Unknown boolean op: " + op);
            };
            resNode = new JmmNodeImpl(JmmKind.BOOLEAN_LITERAL);
            resNode.put("value", Boolean.toString(res));
        }

        if (resNode != null) {
            System.out.println("Found a fold, with node: " + resNode);
            expr.replace(resNode);
            changes = true;
        }

        return changes;
    }
}
