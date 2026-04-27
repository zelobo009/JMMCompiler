package pt.up.fe.comp2026.optimization.visitors;

import pt.up.fe.comp.jmm.ast.AJmmVisitor;
import pt.up.fe.comp.jmm.ast.JmmNode;
import pt.up.fe.comp2026.jmm.ast.JmmKind;

public class BranchElimination extends AJmmVisitor<Void, Boolean> {

    private Boolean changes = false;

    @Override
    protected void buildVisitor() {
        addVisit(JmmKind.WHILE_STMT, this::visitWhileStmt);
        addVisit(JmmKind.IF_STMT, this::visitIfStmt);
        addVisit(JmmKind.DO_STMT, this::visitDoStmt);
        setDefaultVisit(this::defaultVisit);
    }

    public Boolean hasChanges() {
        return changes;
    }

    private Boolean defaultVisit(JmmNode node, Void unused) {
        for (var child : node.getChildren()) {
            visit(child, null);
        }
        return changes;
    }

    private Boolean visitWhileStmt(JmmNode stmt, Void unused) {

        var exprs = stmt.getChildren(JmmKind.EXPR);

        if(exprs.getFirst().isInstance(JmmKind.BOOLEAN_LITERAL)) {
            var condition = exprs.getFirst();

            if(condition.get("value").equals("false")) {
                stmt.delete();
                changes = true;
            }
        }
        return changes;
    }

    private Boolean visitIfStmt(JmmNode stmt, Void unused) {

        var exprs = stmt.getChildren(JmmKind.EXPR);

        if(exprs.getFirst().isInstance(JmmKind.BOOLEAN_LITERAL)) {
            var condition = exprs.getFirst();
            var stmts = stmt.getChildren(JmmKind.STMT);
            var ifStmt = stmts.getFirst();

            if (stmts.size() > 1) {
                var elseStmt = stmts.getLast();
                if(condition.get("value").equals("true")) {
                    stmt.replace(ifStmt);
                    changes = true;
                }
                else {
                    stmt.replace(elseStmt);
                    changes = true;
                }
            }
            else {
                if (condition.get("value").equals("true")) {
                    stmt.replace(ifStmt);
                    changes = true;
                } else {
                    stmt.delete();
                    changes = true;
                }
            }
        }

        return changes;
    }

    private Boolean visitDoStmt(JmmNode stmt, Void unused) {

        var exprs = stmt.getChildren(JmmKind.EXPR);

        if(exprs.getFirst().isInstance(JmmKind.BOOLEAN_LITERAL)) {
            var condition = exprs.getFirst();
            var doStmt = stmt.getChildren(JmmKind.STMT).getFirst();

            if(condition.get("value").equals("false")) {
                stmt.replace(doStmt);
                changes = true;
            }
        }

        return changes;
    }
}
