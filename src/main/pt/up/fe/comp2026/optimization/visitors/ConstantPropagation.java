package pt.up.fe.comp2026.optimization.visitors;

import pt.up.fe.comp.jmm.analysis.table.MethodSymbol;
import pt.up.fe.comp.jmm.analysis.table.Symbol;
import pt.up.fe.comp.jmm.analysis.table.SymbolTable;
import pt.up.fe.comp.jmm.ast.AJmmVisitor;
import pt.up.fe.comp.jmm.ast.JmmNode;
import pt.up.fe.comp2026.ast.TypeUtils;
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
        addVisit(JmmKind.VAR_REF_EXPR, this::visitVarRef);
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



}
