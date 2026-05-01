package pt.up.fe.comp2026.analysis.passes;

import pt.up.fe.comp.jmm.analysis.table.MethodSymbol;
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

import static pt.up.fe.comp2026.jmm.ast.JmmKind.EXPR;
import static pt.up.fe.comp2026.jmm.ast.JmmKind.METHOD_DECL;


public class ReturnStmt extends AnalysisVisitor {

    private MethodSymbol currentMethod;

    @Override
    protected void buildVisitor() {
        addVisit(JmmKind.METHOD_DECL, this::visitMethodDecl);
        addVisit(JmmKind.RETURN_STMT, this::visitRetStmt);
    }

    private Void visitMethodDecl(JmmNode method, SymbolTable table) {
        TypeUtils utility = new TypeUtils(table);

        if (table.getMethod(utility.getMethodDeclSignature(method)).isPresent()) {
            currentMethod = table.getMethod(utility.getMethodDeclSignature(method)).get();
        }

        if (currentMethod == null) return null;


        if (!currentMethod.returnType().toString().equals("VOID")) {
            var returns = method.getDescendants(JmmKind.RETURN_STMT);
            if (returns.isEmpty()) {
                addReport(Report.newError(Stage.SEMANTIC,
                        NodeUtils.getLine(method), NodeUtils.getColumn(method),
                        "Method '" + currentMethod.name() + "' must return a value.", null));
            }
        }

        return null;
    }

    public Void visitRetStmt(JmmNode retStmt, SymbolTable table) {
        if (currentMethod == null) return null;

        var typeUtils = new TypeUtils(table);
        var expectedType = currentMethod.returnType();

        if (expectedType.toString().equals("VOID")) {
            if(retStmt.getChildren(EXPR).isEmpty()){
                return null;
            }
            var message = String.format("Method '%s' is void and cannot have a return statement.",
                    currentMethod.name());
            addReport(newError(retStmt, message));
            return null;
        }

        JmmNode expr = null;
        if (!retStmt.getChildren(JmmKind.EXPR).isEmpty()) {
            expr = retStmt.getChildren(JmmKind.EXPR).getFirst();
        }

        if (expr == null) {
            var message = "Non-void method must return a value.";
            addReport(newError(retStmt, message));
            return null;
        }
        //System.out.println(expr);
        JmmType actualType = typeUtils.getExprType(expr);

        //System.out.println(actualType);

        if (!actualType.equals(expectedType)) {
            var message = String.format("Expected return type %s but got %s.",
                    expectedType.toString(), actualType.toString());
            addReport(newError(retStmt, message));
        }

        return null;
    }


}
