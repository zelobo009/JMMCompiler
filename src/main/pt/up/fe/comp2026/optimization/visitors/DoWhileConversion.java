package pt.up.fe.comp2026.optimization.visitors;

import pt.up.fe.comp.jmm.ast.AJmmVisitor;
import pt.up.fe.comp.jmm.ast.JmmNode;
import pt.up.fe.comp.jmm.ast.JmmNodeImpl;
import pt.up.fe.comp2026.jmm.ast.JmmAttributes;
import pt.up.fe.comp2026.jmm.ast.JmmKind;

import java.util.List;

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

    private JmmNode fullyCloneSubtree(JmmNode source) {
        var copy = source.copyDeep(source.getKind());
        for (var child : source.getChildren()) {
            copy.add(fullyCloneSubtree(child));
        }
        return copy;
    }

    private Boolean visitDoStmt(JmmNode stmt, Void unused) {
        var cond = stmt.getChildren(JmmKind.EXPR).getLast();
        var body = stmt.getChild(0);

        visit(body);

        JmmNode blockWrapper = new JmmNodeImpl(JmmKind.WRAP_STMT);

        if (body.getKind().toString().equals(JmmKind.WRAP_STMT.toString())) {
            for (var child : body.getChildren()) {
                blockWrapper.add(fullyCloneSubtree(child));
            }
        } else {
            blockWrapper.add(fullyCloneSubtree(body));
        }

        stmt.removeChild(cond);
        stmt.removeChild(body);

        JmmNode whileNode = new JmmNodeImpl(JmmKind.WHILE_STMT);
        whileNode.add(cond);
        whileNode.add(body);

        blockWrapper.add(whileNode);

        JmmNode parent = stmt.getParent();
        parent.setChild(blockWrapper, stmt.getIndexOfSelf());

        changes = true;
        return changes;
    }

    public Boolean hasChanges() {
        return changes;
    }
}