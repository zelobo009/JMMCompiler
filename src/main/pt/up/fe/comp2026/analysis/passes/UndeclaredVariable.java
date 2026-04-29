package pt.up.fe.comp2026.analysis.passes;

import pt.up.fe.comp.jmm.analysis.table.MethodSymbol;
import pt.up.fe.comp.jmm.analysis.table.SymbolTable;
import pt.up.fe.comp.jmm.ast.JmmNode;
import pt.up.fe.comp.jmm.report.Report;
import pt.up.fe.comp.jmm.report.Stage;
import pt.up.fe.comp2026.analysis.AnalysisVisitor;
import pt.up.fe.comp2026.ast.NodeUtils;
import pt.up.fe.comp2026.ast.TypeUtils;
import pt.up.fe.comp2026.jmm.ast.JmmKind;

public class UndeclaredVariable extends AnalysisVisitor {

    private MethodSymbol currentMethod;

    @Override
    protected void buildVisitor() {
        addVisit(JmmKind.METHOD_DECL, this::visitMethodDecl);
        addVisit(JmmKind.VAR_REF_EXPR, this::visitVarRefExpr);
    }

    private Void visitMethodDecl(JmmNode method, SymbolTable table) {
        TypeUtils utility = new TypeUtils(table);
        if (table.getMethod(utility.getMethodDeclSignature(method)).isPresent())
            currentMethod = table.getMethod(utility.getMethodDeclSignature(method)).get();

        return null;
    }

    private Void visitVarRefExpr(JmmNode varRef, SymbolTable table){

        var varRefName = varRef.get("name");
        System.out.println(currentMethod);

        if(currentMethod.getLocalVariable(varRefName).isPresent()){
            return null;
        }
        if(currentMethod.getParameter(varRefName).isPresent()){
            return null;
        }
        if(table.getField(varRefName).isPresent()){
            return null;
        }
        if(table.getImports().stream().anyMatch(impr -> impr.endsWith("." + varRefName) || impr.equals(varRefName))) {
            return null;
        }

        if(table.getClassName().equals(varRefName)) return null;

        var message = String.format("Variable '%s' is not declared.", varRefName);

        addReport(Report.newError(Stage.SEMANTIC, NodeUtils.getLine(varRef),
                NodeUtils.getColumn(varRef), message, null)
        );

        return null;
    }

}
