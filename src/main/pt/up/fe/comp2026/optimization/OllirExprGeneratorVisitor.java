package pt.up.fe.comp2026.optimization;

import pt.up.fe.comp.jmm.analysis.table.SymbolTable;
import pt.up.fe.comp.jmm.analysis.table.type.JmmType;
import pt.up.fe.comp.jmm.analysis.table.type.impls.JmmArrayType;
import pt.up.fe.comp.jmm.analysis.table.type.impls.JmmClassType;
import pt.up.fe.comp.jmm.analysis.table.type.impls.JmmPrimitiveType;
import pt.up.fe.comp.jmm.ast.AJmmVisitor;
import pt.up.fe.comp.jmm.ast.JmmNode;
import pt.up.fe.comp2026.ast.AccessType;
import pt.up.fe.comp2026.ast.TypeUtils;

import java.awt.*;
import java.util.stream.Collectors;

import static pt.up.fe.comp2026.jmm.ast.JmmKind.*;

/**
 * Generates OLLIR code from JmmNodes that are expressions.
 */
public class OllirExprGeneratorVisitor extends AJmmVisitor<Void, OllirExprResult> {

    private static final String SPACE = " ";
    private static final String ASSIGN = ":=";
    private final String END_STMT = ";\n";

    private final SymbolTable table;

    private final TypeUtils types;
    private final OptUtils ollirTypes;


    public OllirExprGeneratorVisitor(SymbolTable table, OptUtils ollirTypes) {
        this.table = table;
        this.types = new TypeUtils(table);
        this.ollirTypes = ollirTypes; // We need to pass ollirTypes, to ensure labels are unique
    }


    @Override
    protected void buildVisitor() {
        addVisit(VAR_REF_EXPR, this::visitVarRef);
        addVisit(BINARY_EXPR, this::visitBinExpr);
        addVisit(INTEGER_LITERAL, this::visitInteger);
        addVisit(FLOAT_LITERAL, this::visitInteger);
        addVisit(DOUBLE_LITERAL, this::visitInteger);
        addVisit(CHAR_LITERAL, this::visitInteger);
        addVisit(BOOLEAN_LITERAL, this::visitBoolean);
        addVisit(UNARY_EXPR, this::visitUnaryExpr);
        addVisit(WRAP_EXPR, this::visitWrapExpr);
        addVisit(NEGATION_EXPR, this::visitNegExpr);
        addVisit(THIS_EXPR, this::visitThisExpr);
    }

    private OllirExprResult visitWrapExpr(JmmNode node, Void unused){
        return visit(node.getChild(0));
    }

    private OllirExprResult visitThisExpr(JmmNode node, Void unused){
        if(node.getChildren().isEmpty()) {
            StringBuilder code = new StringBuilder();

            return new OllirExprResult("this."+table.getClassName());
        }

        return new OllirExprResult("this");
    }

    private OllirExprResult visitBoolean(JmmNode node, Void unused){
        var boolType = JmmPrimitiveType.BOOLEAN;
        String ollirBool = ollirTypes.toOllirType(boolType);
        String code = node.get("value") + ollirBool;
        return new OllirExprResult(code);
    }



    private OllirExprResult visitInteger(JmmNode node, Void unused) {
        var intType = TypeUtils.intType();
        String ollirIntType = ollirTypes.toOllirType(intType);
        String code = node.get("value") + ollirIntType;
        return new OllirExprResult(code);
    }


    private OllirExprResult visitBinExpr(JmmNode node, Void unused) {
        var op = node.get("op");

        var lhs = visit(node.getChild(0));
        var rhs = visit(node.getChild(1));

        StringBuilder computation = new StringBuilder();

        // code to compute the children
        computation.append(lhs.getComputation());
        computation.append(rhs.getComputation());


        JmmType resType = types.getExprType(node);
        String resOllirType = ollirTypes.toOllirType(resType);
        String code = ollirTypes.nextTemp() + resOllirType;

        if(op.equals("&&") || op.equals("||")){
            var trueLabel = "if_true";
            var exitLabel = "if_exit";
            computation.append("if (").append(lhs.getCode()).append(") goto ").append(trueLabel).append(END_STMT);
            computation.append(code).append(SPACE).append(ASSIGN).append(resOllirType).append(SPACE).append("false").append(resOllirType).append(END_STMT);
            computation.append("goto ").append(exitLabel).append(END_STMT);
            computation.append(trueLabel).append(":\n");
            computation.append(code).append(SPACE).append(ASSIGN).append(resOllirType).append(SPACE).append(rhs.getCode()).append(END_STMT);
            computation.append(exitLabel).append(":\n");
        }
        // code to compute self

        else {
            computation.append(code).append(SPACE)
                    .append(ASSIGN).append(resOllirType).append(SPACE)
                    .append(lhs.getCode()).append(SPACE);

            JmmType type = types.getExprType(node);
            computation.append(op).append(ollirTypes.toOllirType(type)).append(SPACE)
                    .append(rhs.getCode()).append(END_STMT);

        }

        return new OllirExprResult(code, computation);
    }

    private OllirExprResult visitUnaryExpr(JmmNode node, Void unused){

        var op = node.get("op");

        var lhs = visit(node.getChild(0));

        StringBuilder computation = new StringBuilder();

        computation.append(lhs.getComputation());

        JmmType resType = types.getExprType(node);
        String resOllirType = ollirTypes.toOllirType(resType);
        String code = ollirTypes.nextTemp() + resOllirType;

        switch (op){
            case "--":
                computation.append(code).append(SPACE).append(ASSIGN).append(resOllirType).append(SPACE)
                        .append(lhs.getCode()).append(SPACE).append("-").append(resOllirType).append(SPACE)
                        .append("1").append(resOllirType).append(END_STMT);
                break;
            case "-":
                computation.append(code).append(SPACE).append(ASSIGN).append(resOllirType).append(SPACE)
                        .append("0").append(resOllirType).append(SPACE).append("-").append(resOllirType).append(SPACE)
                        .append(lhs.getCode()).append(END_STMT);
                break;
            case "++":
                computation.append(code).append(SPACE).append(ASSIGN).append(resOllirType).append(SPACE)
                        .append(lhs.getCode()).append(SPACE).append("+").append(resOllirType).append(SPACE)
                        .append("1").append(resOllirType).append(END_STMT);

                break;
            case "+":
                computation.append(code).append(SPACE).append(ASSIGN).append(resOllirType).append(SPACE)
                        .append("0").append(resOllirType).append(SPACE).append("+").append(resOllirType).append(SPACE)
                        .append(lhs.getCode()).append(END_STMT);
                break;
            default:
                break;
        }

        return new OllirExprResult(code,computation);
    }

    private OllirExprResult visitNegExpr(JmmNode node, Void unused){
        var exprType = types.getExprType(node);

        var lhs = visit(node.getChild(0));

        StringBuilder computation = new StringBuilder();

        computation.append(lhs.getComputation());

        String code = ollirTypes.nextTemp() + ollirTypes.toOllirType(exprType);

        computation.append(code).append(SPACE).append(ASSIGN).append(ollirTypes.toOllirType(exprType)).append(SPACE).append("!").append(ollirTypes.toOllirType(exprType)).append(SPACE).append(lhs.getCode()).append(END_STMT);

        return new OllirExprResult(code,computation);
    }

    private OllirExprResult visitVarRef(JmmNode node, Void unused) {

        var id = ollirTypes.sanitizeId(node.get("name"));
        JmmType type = types.getExprType(node);
        String ollirType = ollirTypes.toOllirType(type);

        //TODO: verify if its field and do computation
        String code = id + ollirType;

        return new OllirExprResult(code);

    }


}
