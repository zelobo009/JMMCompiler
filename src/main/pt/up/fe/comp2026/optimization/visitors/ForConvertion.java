package pt.up.fe.comp2026.optimization.visitors;

import pt.up.fe.comp.jmm.ast.AJmmVisitor;
import pt.up.fe.comp.jmm.ast.JmmNode;
import pt.up.fe.comp2026.jmm.ast.JmmKind;

public class ForConvertion extends AJmmVisitor<Void, Boolean> {

    private Boolean changes = false;

    @Override
    protected void buildVisitor() {
        addVisit(JmmKind.FOR_STMT, this::visitForStmt);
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

    private Boolean visitForStmt(JmmNode stmt, Void unused) {

        var assigns = stmt.getChildren(JmmKind.ASSIGN_EXPR);
        var expr = stmt.getChildren(JmmKind.EXPR);

        JmmNode initAssign   = assigns.size() >= 1 ? assigns.get(0) : null;
        JmmNode updateAssign = assigns.size() >= 2 ? assigns.get(1) : null;


        return changes;
    }
}
