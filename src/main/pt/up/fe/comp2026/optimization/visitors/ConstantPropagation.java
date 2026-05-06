package pt.up.fe.comp2026.optimization.visitors;

import pt.up.fe.comp.jmm.analysis.table.MethodSymbol;
import pt.up.fe.comp.jmm.analysis.table.Symbol;
import pt.up.fe.comp.jmm.analysis.table.SymbolTable;
import pt.up.fe.comp.jmm.ast.AJmmVisitor;
import pt.up.fe.comp.jmm.ast.JmmNode;
import pt.up.fe.comp2026.ast.TypeUtils;
import pt.up.fe.comp2026.jmm.ast.JmmAttributes;
import pt.up.fe.comp2026.jmm.ast.JmmKind;

import java.util.HashMap;

public class ConstantPropagation extends AJmmVisitor<Void, Boolean> {
    private HashMap<String, JmmNode> variablesMap;

    private Boolean changes = false;

    @Override
    protected void buildVisitor() {
        variablesMap = new HashMap<>();
        addVisit(JmmKind.METHOD_DECL, this::visitMethodDecl);
        addVisit(JmmKind.ASSIGN_STMT, this::visitAssignStmt);
        addVisit(JmmKind.ASSIGN_EXPR, this::visitAssignStmt);
        addVisit(JmmKind.VAR_REF_EXPR, this::visitVarRef);
        addVisit(JmmKind.IF_STMT, this::visitIfStmt);
        addVisit(JmmKind.WHILE_STMT, this::visitWhileStmt);
        addVisit(JmmKind.DO_STMT, this::visitDoStmt);
        addVisit(JmmKind.FOR_STMT, this::visitForStmt);
        addVisit(JmmKind.WRAP_STMT, this::visitWrapStmt);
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


    private Boolean visitMethodDecl(JmmNode method, Void unused) {
        variablesMap.clear();
        for (var child : method.getChildren()) {
            visit(child, null);
        }

        return changes;
    }


    private Boolean visitAssignStmt(JmmNode assignStmt, Void unused) {
        var varName = assignStmt.get("name");

        for (var child : assignStmt.getChildren()) {
            visit(child, null);
        }

        var expr = assignStmt.getChildren().getLast();

        if (expr.hasAttribute("value")) {
            var value = expr.get("value");

            var copied = expr.copy();

            if (!(value.isEmpty())) {

                if (!variablesMap.containsKey(varName)) {
                    variablesMap.put(varName, copied);
                } else {
                    variablesMap.replace(varName, copied);
                }
            }
        }
        else {
            variablesMap.remove(varName);
        }

        return changes;
    }

    private Boolean visitVarRef(JmmNode varRef, Void unused) {

        var varName = varRef.get("name");

        if (variablesMap.containsKey(varName)) {
            varRef.replace(variablesMap.get(varName));
            changes = true;
        }

        return changes;
    }

    private Boolean visitIfStmt(JmmNode ifStmt, Void unused) {
        // e.g. "if (cond)" where cond=true becomes "if (true)"
        visit(ifStmt.getChild(0), null);

        var snapshot = new HashMap<>(variablesMap);

        visit(ifStmt.getChildren(JmmKind.STMT).getFirst(), null);
        var afterIf = new HashMap<>(variablesMap);

        // Visit else-branch (if present) with a fresh copy of the snapshot
        HashMap<String, JmmNode> afterElse = null;
        if (ifStmt.getNumChildren() > 2) {
            variablesMap = new HashMap<>(snapshot);
            visit(ifStmt.getChildren(JmmKind.STMT).getLast(), null);
            afterElse = variablesMap;
        }

        // Restore pre-if state — discard everything assigned inside branches
        variablesMap = snapshot;

        var toRemove = new java.util.HashSet<String>();
        for (var key : variablesMap.keySet()) {
            if (!afterIf.containsKey(key) || !afterIf.get(key).equals(snapshot.get(key)))
                toRemove.add(key);
            else if (afterElse != null)
            {
                if (!afterElse.containsKey(key) || !afterElse.get(key).equals(snapshot.get(key)))
                    toRemove.add(key);
            }
        }
        toRemove.forEach(variablesMap::remove);

        return changes;
    }

    private Boolean visitWhileStmt(JmmNode whileStmt, Void unused) {
        // Visit condition — VarRefs here should be substituted
        visit(whileStmt.getChild(0), null);

        // Snapshot before body — loop body assignments must not propagate out
        var snapshot = new HashMap<>(variablesMap);

        visit(whileStmt.getChildren(JmmKind.STMT).getFirst(), null);

        // Restore pre-while state
        variablesMap = snapshot;

        return changes;
    }

    private Boolean visitDoStmt(JmmNode doStmt, Void unused) {
        // Visit condition — VarRefs here should be substituted
        visit(doStmt.getChild(1), null);

        // Snapshot before body — loop body assignments must not propagate out
        var snapshot = new HashMap<>(variablesMap);

        visit(doStmt.getChildren(JmmKind.STMT).getFirst(), null);

        // Restore pre-while state
        variablesMap = snapshot;

        return changes;
    }

    private Boolean visitForStmt(JmmNode forStmt, Void unused) {

        // Snapshot before body — loop body assignments must not propagate out
        var snapshot = new HashMap<>(variablesMap);

        if (!forStmt.getChildren(JmmKind.STMT).isEmpty())
            visit(forStmt.getChildren(JmmKind.STMT).getFirst(), null);

        // Restore pre-while state
        variablesMap = snapshot;

        return changes;
    }

    private Boolean visitWrapStmt(JmmNode wrapStmt, Void unused) {

        for (var child : wrapStmt.getChildren()) {
            visit(child, null);
        }

        return changes;
    }

}
