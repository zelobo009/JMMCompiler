package pt.up.fe.comp2026.optimization;

import pt.up.fe.comp.jmm.analysis.table.MethodSymbol;
import pt.up.fe.comp.jmm.analysis.table.Signature;
import pt.up.fe.comp.jmm.analysis.table.Symbol;
import pt.up.fe.comp.jmm.analysis.table.SymbolTable;
import pt.up.fe.comp.jmm.analysis.table.reflection.Importer;
import pt.up.fe.comp.jmm.analysis.table.type.JmmType;
import pt.up.fe.comp.jmm.analysis.table.type.impls.JmmArrayType;
import pt.up.fe.comp.jmm.analysis.table.type.impls.JmmClassType;
import pt.up.fe.comp.jmm.analysis.table.type.impls.JmmPrimitiveType;
import pt.up.fe.comp.jmm.ast.AJmmVisitor;
import pt.up.fe.comp.jmm.ast.JmmNode;
import pt.up.fe.comp2026.ast.AccessType;
import pt.up.fe.comp2026.ast.TypeUtils;
import pt.up.fe.comp2026.jmm.ast.JmmAttributes;
import pt.up.fe.comp2026.symboltable.JmmSymbolTable;

import java.awt.*;
import java.sql.SQLOutput;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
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
        addVisit(ARRAY_EXPR, this::visitArrayExpr);
        addVisit(NEW_ARRAY_EXPR, this::visitNewArrayExpr);
        addVisit(NEW_OBJECT_EXPR, this::visitNewObjectExpr);
        addVisit(LENGTH_EXPR, this::visitLength);
        addVisit(METHOD_EXPR, this::visitMethodExpr);
        addVisit(IMPLICIT_THIS_EXPR, this::visitImplicitThisExpr);
        addVisit(NEW_ARRAY_INIT_EXPR, this::visitNewArrayInitExpr);
    }

    private OllirExprResult visitImplicitThisExpr(JmmNode node, Void unused) {
        var type = types.getExprType(node);
        var ollirType = ollirTypes.toOllirType(type);
        var methodName = node.get("name");

        StringBuilder computation = new StringBuilder();
        StringBuilder args = new StringBuilder();

        // Visit all argument children
        for (var argNode : node.getChildren()) {
            var argResult = visit(argNode);
            computation.append(argResult.getComputation());
            args.append(", ").append(argResult.getCode());
        }

        // Caller is always implicitly this.ClassName
        var caller = "this." + table.getClassName();

        String invoke = "invokevirtual(" + caller + ", \"" + methodName + "\"" + args + ")" + ollirType;

        if (ollirType.equals(".V")) {
            computation.append(invoke).append(END_STMT);
            return new OllirExprResult("", computation);
        } else {
            var tmp = ollirTypes.nextTemp() + ollirType;
            computation.append(tmp).append(SPACE).append(ASSIGN).append(ollirType).append(SPACE)
                    .append(invoke).append(END_STMT);
            return new OllirExprResult(tmp, computation);
        }
    }

    private OllirExprResult visitNewArrayInitExpr(JmmNode node, Void unused) {
        var elements = node.getChildren().subList(1, node.getNumChildren());
        var iOllirType = ollirTypes.toOllirType(
                types.getExprType(node).asArray().itemType());
        var arrayOllirType = ".array" + iOllirType;

        StringBuilder computation = new StringBuilder();

        var elementResults = elements.stream()
                .map(this::visit)
                .toList();

        elementResults.forEach(r -> computation.append(r.getComputation()));

        var tmp = ollirTypes.nextTemp() + arrayOllirType;
        computation.append(tmp).append(SPACE).append(ASSIGN).append(arrayOllirType).append(SPACE)
                .append("new(array, ").append(elements.size()).append(".i32)")
                .append(arrayOllirType).append(END_STMT);

        for (int i = 0; i < elementResults.size(); i++) {
            computation.append(tmp)
                    .append("[").append(i).append(".i32]").append(iOllirType)
                    .append(SPACE).append(ASSIGN).append(iOllirType).append(SPACE)
                    .append(elementResults.get(i).getCode())
                    .append(END_STMT);
        }

        return new OllirExprResult(tmp, computation);
    }

    private OllirExprResult visitMethodExpr(JmmNode node, Void unused){
        //TODO: IDKKKK

        var type = types.getExprType(node);

        var lhs = visit(node.getChild(0));

        var ollirType = ollirTypes.toOllirType(type);

        StringBuilder computation = new StringBuilder();
        computation.append(lhs.getComputation());

        var callerCode = lhs.getCode();

        var methodname = node.get("name");

        var importer = Importer.fromThisClassPath();

        StringBuilder args = new StringBuilder();
        var arguments = new ArrayList<JmmType>();

        for (int i = 1; i < node.getNumChildren(); i++) {
            var arg = visit(node.getChild(i));
            var argumentType = types.getExprType(node.getChild(i));
            computation.append(arg.getComputation());

            boolean isThisExpr = THIS_EXPR.check(node.getChild(i));

            if (isThisExpr) {
                if (table.getSuper() != null) {
                    args.append(",this.").append(table.getSuper());
                } else {
                    args.append(",this.\"java.lang.Object\"");
                }
            } else {
                args.append(",").append(arg.getCode());
            }

            arguments.add(argumentType);
        }


        // Determine the wanted method symbol
        var methods = table.getMethods(methodname);
        MethodSymbol wantedMethod = getWantedMethodSymbol(methods, arguments);

        if (wantedMethod == null) {
            for (var importName : table.getImports()) {
                var importFQN = table.getImportedFullyQualifiedName(importName).orElse(importName);
                var importedTable = importer.getSymbolTableOf(importFQN);
                if (importedTable.isPresent()) {
                    wantedMethod = getWantedMethodSymbol(importedTable.get().getMethods(methodname), arguments);
                    if (wantedMethod != null) break;
                }
            }
        }

        if (wantedMethod == null) {
            var allMethods = table.getMethods(methodname);
            if (!allMethods.isEmpty()) wantedMethod = allMethods.getFirst();
        }

        String invokeKind = (wantedMethod != null && wantedMethod.isStatic())
                ? "invokestatic" : "invokevirtual";

        String caller = (wantedMethod != null && wantedMethod.isStatic())
                ? callerCode.contains(".") ? callerCode.substring(0, callerCode.indexOf('.')) : callerCode
                : callerCode;

        String invoke = invokeKind + "(" + caller + ", \"" + methodname + "\"" + args + ")" + ollirType;
        if (ollirType.equals(".V")) {
            return new OllirExprResult("", computation.append(invoke).append(END_STMT));
        } else {
            var nextTemp = ollirTypes.nextTemp() + ollirType;
            computation.append(nextTemp).append(SPACE).append(ASSIGN).append(ollirType).append(SPACE).append(invoke).append(END_STMT);

            return new OllirExprResult(nextTemp, computation);
        }


//        computation.append(invoke);
//        if (ollirType.equals(".V")) {
//            return new OllirExprResult("", computation.append(".V").append(END_STMT));
//        } else {
//            var nextTemp = ollirTypes.nextTemp() + ollirType;
//            return new OllirExprResult(nextTemp, computation.append(ollirType).append(END_STMT));
//        }

    }

    private MethodSymbol getWantedMethodSymbol(List<MethodSymbol> methods, List<JmmType> arguments) {

        for (var method : methods) {
            var params = method.parameters().stream().map(Symbol::type).toList();
            if (params.size() == arguments.size() && params.equals(arguments)) {
                return method;
            }
        }

        for (var method : methods) {
            if (method.parameters().size() == arguments.size()) {
                return method;
            }
        }

        return null;
    }

    private OllirExprResult visitLength(JmmNode node, Void unused){

        String code = ollirTypes.nextTemp() + ".i32";

        StringBuilder computation = new StringBuilder();

        var lCode = visit(node.getChild(0));

        computation.append(lCode.getComputation());

        var callerCode = lCode.getCode();


        computation.append(code).append(SPACE).append(ASSIGN).append(".i32").append(SPACE)
                .append("arraylength(").append(callerCode).append(")").append(".i32").append(END_STMT);

        return new OllirExprResult(code, computation);
    }

    private OllirExprResult visitNewObjectExpr(JmmNode node, Void unused){

        var type = types.getExprType(node);

        var ollirt = ollirTypes.toOllirType(type);

        var nextTemp = ollirTypes.nextTemp() + ollirt;

        //System.out.println(ollirt + " ");

        StringBuilder code = new StringBuilder();

        StringBuilder computation = new StringBuilder();
        StringBuilder args = new StringBuilder();

        for (var argNode : node.getChildren()) {
            var argResult = visit(argNode);
            computation.append(argResult.getComputation());
            args.append(", ").append(argResult.getCode());
        }

        computation.append(nextTemp).append(SPACE).append(ASSIGN).append(ollirt).append(SPACE).append("new(").append(node.get("object")).append(")").append(ollirt).append(END_STMT);

        computation.append("invokespecial(").append(nextTemp).append(", \"<init>\"").append(args).append(")").append(".V").append(END_STMT);

        return new OllirExprResult(nextTemp,computation);
    }

    private OllirExprResult visitNewArrayExpr(JmmNode node, Void unused) {

        var length = node.getChildren(EXPR).getFirst();

        var ollirType = ollirTypes.toOllirType(types.getExprType(node).asArray().itemType());
        var arrayOllirType = ".array" + ollirType;

        var lCode = visit(length);
        StringBuilder computation = new StringBuilder();
        computation.append(lCode.getComputation());

        var tmp = ollirTypes.nextTemp() + arrayOllirType;
        computation.append(tmp).append(SPACE).append(ASSIGN).append(arrayOllirType).append(SPACE)
                .append("new(array, ").append(lCode.getCode()).append(")")
                .append(arrayOllirType).append(END_STMT);

        return new OllirExprResult(tmp, computation);
    }

    private OllirExprResult visitWrapExpr(JmmNode node, Void unused){
        return visit(node.getChild(0));
    }
    private OllirExprResult visitArrayExpr(JmmNode node, Void unused){
        var arrayNode = node.getChild(0);
        var name = ollirTypes.sanitizeId(arrayNode.get("name"));
        String ollirType = ollirTypes.toOllirType(types.getExprType(node));

        var index = node.getChildren(EXPR).getLast();
        var i = visit(index);

        StringBuilder computation = new StringBuilder();
        computation.append(i.getComputation());

        // check if array is a field
        var method = node.getAncestor(METHOD_DECL);
        boolean isField = false;
        if (method.isPresent()) {
            var currentMethodO = table.getMethod(types.getMethodDeclSignature(method.get()));
            if (currentMethodO.isPresent()) {
                var currentMethod = currentMethodO.get();
                isField = currentMethod.getLocalVariable(name).isEmpty()
                        && currentMethod.getParameter(name).isEmpty()
                        && table.getField(name).isPresent();
            }
        }

        String arrayCode;
        if (isField) {
            var arrayType = types.getExprType(arrayNode);
            String arrayOllirType = ".array" + ollirType;
            var arrayTemp = ollirTypes.nextTemp() + arrayOllirType;
            computation.append(arrayTemp).append(SPACE).append(ASSIGN).append(arrayOllirType)
                    .append(SPACE).append("getfield(this, ").append(name).append(arrayOllirType)
                    .append(").").append(arrayOllirType.substring(1)).append(END_STMT);
            arrayCode = arrayTemp;
        } else {
            arrayCode = name + ".array" + ollirType;
        }

        var code = ollirTypes.nextTemp() + ollirType;
        computation.append(code).append(SPACE).append(ASSIGN).append(ollirType).append(SPACE)
                .append(arrayCode).append("[").append(i.getCode()).append("]")
                .append(ollirType).append(END_STMT);

        return new OllirExprResult(code, computation);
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
        StringBuilder code = new StringBuilder();
        if ((Objects.equals(node.get("value"), "true")))
            code.append("1");
        else
            code.append("0");
        code.append(ollirBool);
        return new OllirExprResult(code.toString());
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
        //computation.append(rhs.getComputation());


        JmmType resType = types.getExprType(node);
        String resOllirType = ollirTypes.toOllirType(resType);
        String code = ollirTypes.nextTemp() + resOllirType;

        if(op.equals("&&")){
            var trueLabel = ollirTypes.nextTemp("if_true");
            var exitLabel = ollirTypes.nextTemp("if_exit");
            computation.append("if (").append(lhs.getCode()).append(") goto ").append(trueLabel).append(END_STMT);
            computation.append(code).append(SPACE).append(ASSIGN).append(resOllirType).append(SPACE).append("0").append(resOllirType).append(END_STMT);
            computation.append("goto ").append(exitLabel).append(END_STMT);
            computation.append(trueLabel).append(":\n");

            computation.append(rhs.getComputation());
            computation.append(code).append(SPACE).append(ASSIGN).append(resOllirType).append(SPACE).append(rhs.getCode()).append(END_STMT);
            computation.append(exitLabel).append(":\n");
        } else if (op.equals("||")) {
            var falseLabel = ollirTypes.nextTemp("if_false");
            var exitLabel = ollirTypes.nextTemp("if_exit");

            computation.append("if (").append(lhs.getCode()).append(") goto ").append(falseLabel).append(END_STMT);

            computation.append(rhs.getComputation());
            computation.append(code).append(SPACE).append(ASSIGN).append(resOllirType).append(SPACE).append(rhs.getCode()).append(END_STMT);
            computation.append("goto ").append(exitLabel).append(END_STMT);

            computation.append(falseLabel).append(":\n");
            computation.append(code).append(SPACE).append(ASSIGN).append(resOllirType).append(SPACE).append("1").append(resOllirType).append(END_STMT);
            computation.append(exitLabel).append(":\n");
        }

        else {
            computation.append(rhs.getComputation());

            computation.append(code).append(SPACE)
                    .append(ASSIGN).append(resOllirType).append(SPACE)
                    .append(lhs.getCode()).append(SPACE);

            JmmType type = types.getExprType(node);
            computation.append(op).append(ollirTypes.toOllirType(type)).append(SPACE)
                    .append(rhs.getCode()).append(END_STMT);
        }

        System.out.println(lhs.getCode());
        System.out.println(rhs.getCode());

        return new OllirExprResult(code, computation);
    }

    private OllirExprResult visitUnaryExpr(JmmNode node, Void unused){

        var op = node.get("op");
        var childNode = node.getChild(0);

        var lhs = visit(childNode);

        StringBuilder computation = new StringBuilder();

        computation.append(lhs.getComputation());

        JmmType resType = types.getExprType(node);
        String resOllirType = ollirTypes.toOllirType(resType);
        String code = ollirTypes.nextTemp() + resOllirType;

        boolean isField = false;
        boolean isArray = childNode.isInstance(ARRAY_EXPR);
        var method = childNode.getAncestor(METHOD_DECL);
        if (childNode.isInstance(VAR_REF_EXPR)&& method.isPresent()) {
            String varName = childNode.get("name");
            var currentMethodO = table.getMethod(types.getMethodDeclSignature(method.get()));
            if (currentMethodO.isPresent()) {
                var currentMethod = currentMethodO.get();
                if (currentMethod.getParameter(varName).isEmpty() && currentMethod.getLocalVariable(varName).isEmpty() && table.getField(varName).isPresent()) {
                    isField = true;
                }
            }
        }

        switch (op){
            case "--":
                computation.append(code).append(SPACE).append(ASSIGN).append(resOllirType).append(SPACE)
                        .append(lhs.getCode()).append(SPACE).append("-").append(resOllirType).append(SPACE)
                        .append("1").append(resOllirType).append(END_STMT);
                if (isField) {
                    String fieldId = ollirTypes.sanitizeId(childNode.get("name"));
                    computation.append("putfield(this, ").append(fieldId).append(resOllirType)
                            .append(", ").append(code).append(").V").append(END_STMT);
                }
                else if (isArray) {
                    var arrayNode  = childNode.getChild(0);
                    var indexNode  = childNode.getChild(1);
                    var arrayVisit = visit(arrayNode);
                    var indexVisit = visit(indexNode);
                    computation.append(arrayVisit.getComputation());
                    computation.append(indexVisit.getComputation());

                    computation.append(arrayVisit.getCode()).append("[")
                            .append(indexVisit.getCode()).append("]")
                            .append(resOllirType).append(SPACE).append(ASSIGN).append(resOllirType)
                            .append(SPACE).append(code).append(END_STMT);
                }
                else {
                    computation.append(lhs.getCode()).append(SPACE).append(ASSIGN).append(resOllirType).append(SPACE)
                            .append(code).append(END_STMT);
                }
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

                if (isField) {
                    String fieldId = ollirTypes.sanitizeId(childNode.get("name"));
                    computation.append("putfield(this, ").append(fieldId).append(resOllirType)
                            .append(", ").append(code).append(").V").append(END_STMT);
                }
                else if (isArray) {
                    var arrayNode  = childNode.getChild(0);
                    var indexNode  = childNode.getChild(1);
                    var arrayVisit = visit(arrayNode);
                    var indexVisit = visit(indexNode);
                    computation.append(arrayVisit.getComputation());
                    computation.append(indexVisit.getComputation());

                    computation.append(arrayVisit.getCode()).append("[")
                            .append(indexVisit.getCode()).append("]")
                            .append(resOllirType).append(SPACE).append(ASSIGN).append(resOllirType)
                            .append(SPACE).append(code).append(END_STMT);
                } else {
                    computation.append(lhs.getCode()).append(SPACE).append(ASSIGN).append(resOllirType).append(SPACE)
                            .append(code).append(END_STMT);
                }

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

        if(type.isArray()){
            ollirType = ".array" + ollirTypes.toOllirType(type.asArray().itemType());
        }

        //TODO: verify if its field and do computation

        var method = node.getAncestor(METHOD_DECL);


        if(method.isPresent()) {
            MethodSymbol currentMethod = table.getMethod(types.getMethodDeclSignature(method.get())).get();

            if(currentMethod.getParameter(node.get("name")).isPresent() || currentMethod.getLocalVariable(node.get("name")).isPresent()){
                String code = id + ollirType;
                return new OllirExprResult(code);
            }
            else if(table.getField(node.get("name")).isPresent()){
                StringBuilder computation = new StringBuilder();
                String code = ollirTypes.nextTemp() + ollirType;

                computation.append(code).append(SPACE).append(ASSIGN).append(ollirType).append(SPACE)
                        .append("getfield(this, ").append(id).append(ollirType).append(")")
                        .append(ollirType).append(END_STMT);

                return new OllirExprResult(code,computation);
            }
        }

        String code = id + ollirType;
        return new OllirExprResult(code);

    }


}
