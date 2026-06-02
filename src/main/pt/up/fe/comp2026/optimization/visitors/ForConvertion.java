package pt.up.fe.comp2026.optimization.visitors;

import pt.up.fe.comp.jmm.ast.AJmmVisitor;
import pt.up.fe.comp.jmm.ast.JmmNode;
import pt.up.fe.comp.jmm.ast.JmmNodeImpl;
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
        changes = false;
        for (var child : node.getChildren()) {
            visit(child, null);
        }
        return changes;
    }

    private Boolean visitForStmt(JmmNode stmt, Void unused) {
        for (var child : new java.util.ArrayList<>(stmt.getChildren())) {
            visit(child, null);
        }

        var assigns = stmt.getChildren(JmmKind.ASSIGN_EXPR);
        var expr = stmt.getChildren(JmmKind.EXPR);

        JmmNode bodyNode = stmt.getChildren().get(stmt.getChildren().size() - 1);

        JmmNode initAssign   = !assigns.isEmpty() ? assigns.get(0) : null;
        JmmNode updateAssign = assigns.size() >= 2 ? assigns.get(1) : null;

        if (bodyNode == updateAssign || bodyNode == initAssign || (!expr.isEmpty() && bodyNode == expr.getLast())) {
            bodyNode = null;
        }

        JmmNode parent = stmt.getParent();

        if(initAssign != null){
            JmmNode assign1 = new JmmNodeImpl(JmmKind.ASSIGN_STMT);

            assign1.put("name",initAssign.get("name"));
            assign1.add(initAssign.getChild(0));

            parent.add(assign1, stmt.getIndexOfSelf());
        }

        JmmNode assign2 = null;
        if(updateAssign != null){
            assign2 = new JmmNodeImpl(JmmKind.ASSIGN_STMT);

            assign2.put("name",updateAssign.get("name"));
            assign2.add(updateAssign.getChild(0));
        }
        JmmNode cond;

        if(expr.isEmpty()){
            cond = new JmmNodeImpl(JmmKind.BOOLEAN_LITERAL);

            cond.put("value", Boolean.toString(true));
        }
        else{
            cond = expr.getLast();
        }

        JmmNode whileNode = new JmmNodeImpl(JmmKind.WHILE_STMT);

        whileNode.add(cond);

        JmmNode wrap = new JmmNodeImpl(JmmKind.WRAP_STMT);
        if(bodyNode != null) {
            if(bodyNode.getKind().equals(JmmKind.WRAP_STMT.toString())) {
                for(var child : new java.util.ArrayList<>(bodyNode.getChildren())) {
                    wrap.add(child);
                }
            } else {
                wrap.add(bodyNode);
            }
        }
        if(assign2 != null) {
            wrap.add(assign2);
        }
        whileNode.add(wrap);

        parent.setChild(whileNode, stmt.getIndexOfSelf());

        changes = true;
        return changes;
    }
}