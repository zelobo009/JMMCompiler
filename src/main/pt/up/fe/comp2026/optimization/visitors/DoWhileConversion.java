package pt.up.fe.comp2026.optimization.visitors;

import pt.up.fe.comp.jmm.ast.AJmmVisitor;
import pt.up.fe.comp.jmm.ast.JmmNode;
import pt.up.fe.comp.jmm.ast.JmmNodeImpl;
import pt.up.fe.comp2026.jmm.ast.JmmAttributes;
import pt.up.fe.comp2026.jmm.ast.JmmKind;

public class DoWhileConversion extends AJmmVisitor<Void, Boolean> {

    private Boolean changes = false;

    @Override
    protected void buildVisitor() {
        addVisit(JmmKind.DO_STMT, this::visitDoStmt);
        setDefaultVisit(this::defaultVisit);
    }

    private Boolean defaultVisit(JmmNode node, Void unused) {
        changes = false;
        for (var child : node.getChildren()) {
            visit(child, null);
        }
        return changes;
    }

    private Boolean visitDoStmt(JmmNode stmt, Void unused) {
        var cond = stmt.getChildren(JmmKind.EXPR).getLast();
        var body = stmt.getChild(0);

        visit(body);

        var bodyFirstExecution = body.copy();

        stmt.removeChild(cond);
        stmt.removeChild(body);

        JmmNode whileNode = new JmmNodeImpl(JmmKind.WHILE_STMT);
        whileNode.add(cond);
        whileNode.add(body);

        JmmNode parent = stmt.getParent();
        int index = stmt.getIndexOfSelf();

        parent.add(bodyFirstExecution, index);
        parent.setChild(whileNode, index + 1);

        changes = true;
        return changes;
    }

    public Boolean hasChanges() {
        return changes;
    }
}