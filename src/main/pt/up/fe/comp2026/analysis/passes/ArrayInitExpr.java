package pt.up.fe.comp2026.analysis.passes;

import pt.up.fe.comp.jmm.analysis.table.SymbolTable;
import pt.up.fe.comp.jmm.analysis.table.type.impls.JmmPrimitiveType;
import pt.up.fe.comp.jmm.ast.JmmNode;
import pt.up.fe.comp.jmm.report.Report;
import pt.up.fe.comp.jmm.report.Stage;
import pt.up.fe.comp2026.analysis.AnalysisVisitor;
import pt.up.fe.comp2026.ast.NodeUtils;
import pt.up.fe.comp2026.ast.TypeUtils;
import pt.up.fe.comp2026.jmm.ast.JmmKind;
import pt.up.fe.comp2026.symboltable.JmmSymbolTable;

import java.util.HashMap;
import java.util.Map;

public class ArrayInitExpr extends AnalysisVisitor {

    @Override
    protected void buildVisitor() {
        addVisit(JmmKind.NEW_ARRAY_INIT_EXPR, this::visitArrayInitExpr);
        addVisit(JmmKind.NEW_ARRAY_EXPR, this::visitNewArrayExpr);
    }

    public Void visitArrayInitExpr(JmmNode arrayInitExpr, SymbolTable table) {

        var JmmTable = (JmmSymbolTable) table;

        var typeutils = new TypeUtils(table);

        var fqn = table.getFullyQualifiedName();
        String packagePath;

        int lastDot = fqn.lastIndexOf(".");

        if (lastDot != -1) {
            packagePath = fqn.substring(0, lastDot);
        } else {
            packagePath = "";
        }

        Map<String, String> mappedClasses = new HashMap<>();

        for (String fullyQualifiedName : JmmTable.getDeclaredClasses()) {
            mappedClasses.put(fullyQualifiedName.substring(fullyQualifiedName.lastIndexOf(".") + 1), fullyQualifiedName);
        }


        var arrayType = TypeUtils.fromString(arrayInitExpr.getChildren(JmmKind.TYPE).getFirst().get("name"), false, mappedClasses, packagePath);

        var members = arrayInitExpr.getChildren(JmmKind.EXPR);

        for (var member : members) {
            var mType = typeutils.getExprType(member);
            if (!mType.equals(arrayType)) {
                addReport(Report.newError(Stage.SEMANTIC,
                        NodeUtils.getLine(arrayInitExpr),
                        NodeUtils.getColumn(arrayInitExpr),
                        "Cannot initialize array of'" + arrayType + "' with value of type '" + mType + "'",
                        null));
            }
        }

        return null;
    }

    public Void visitNewArrayExpr(JmmNode arrayInitExpr, SymbolTable table) {

        var typeutils = new TypeUtils(table);
        var sizeType = typeutils.getExprType(arrayInitExpr.getChildren(JmmKind.EXPR).getFirst());

        if(!sizeType.equals(JmmPrimitiveType.INT)){
            addReport(Report.newError(Stage.SEMANTIC,
                    NodeUtils.getLine(arrayInitExpr),
                    NodeUtils.getColumn(arrayInitExpr),
                    "Array size must be of type 'INT' and not of '" + sizeType + "'.",
                    null));
        }
        return null;
    }
}
