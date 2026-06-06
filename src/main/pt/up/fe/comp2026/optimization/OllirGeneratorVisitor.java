package pt.up.fe.comp2026.optimization;

import pt.up.fe.comp.jmm.analysis.table.MethodSymbol;
import pt.up.fe.comp.jmm.analysis.table.SymbolTable;
import pt.up.fe.comp.jmm.analysis.table.type.JmmType;
import pt.up.fe.comp.jmm.analysis.table.type.impls.JmmArrayType;
import pt.up.fe.comp.jmm.analysis.table.type.impls.JmmPrimitiveType;
import pt.up.fe.comp.jmm.ast.AJmmVisitor;
import pt.up.fe.comp.jmm.ast.JmmNode;
import pt.up.fe.comp.jmm.utils.Attributes;
import pt.up.fe.comp2026.ast.AccessType;
import pt.up.fe.comp2026.ast.NodeUtils;
import pt.up.fe.comp2026.ast.TypeUtils;
import pt.up.fe.comp2026.jmm.ast.JmmAttributes;
import pt.up.fe.comp2026.jmm.ast.JmmKind;
import pt.up.fe.specs.util.utilities.StringLines;

import java.util.List;
import java.util.stream.Collectors;

import static pt.up.fe.comp2026.jmm.ast.JmmKind.*;

/**
 * Generates OLLIR code from JmmNodes that are not expressions.
 */
public class OllirGeneratorVisitor extends AJmmVisitor<Void, String> {

    private static final String SPACE = " ";
    private static final String ASSIGN = ":=";
    private final String END_STMT = ";\n";
    private final String NL = "\n";
    private final String L_BRACKET = " {\n";
    private final String R_BRACKET = "}\n";


    private final SymbolTable table;

    private final TypeUtils types;
    private final OptUtils ollirTypes;


    private final OllirExprGeneratorVisitor exprVisitor;

    private MethodSymbol currentMethod;

    public OllirGeneratorVisitor(SymbolTable table) {
        this.table = table;
        this.types = new TypeUtils(table);
        this.ollirTypes = new OptUtils(types);
        exprVisitor = new OllirExprGeneratorVisitor(table, ollirTypes);
        currentMethod = null;
    }


    @Override
    protected void buildVisitor() {

        addVisit(PROGRAM, this::visitProgram);
        addVisit(PACKAGE_DECL, this::visitPackageDecl);
        addVisit(CLASS_DECL, this::visitClass);
        addVisit(IMPORT_DECL, this::visitImport);
        addVisit(VAR_DECL, this::simpleVarDecl);
        addVisit(PARAM, this::visitParam);
        addVisit(TYPE, this::visitType);
        addVisit(METHOD_DECL, this::visitMethodDecl);
        addVisit(RETURN_STMT, this::visitReturn);
        addVisit(ASSIGN_STMT, this::visitAssignStmt);
        addVisit(ARRAY_ASSIGN_STMT, this::visitArrayAssignStmt);
        addVisit(WHILE_STMT, this::visitWhileStmt);
        addVisit(WRAP_STMT, this::visitWrapStmt);
        addVisit(IF_STMT, this::visitIfStmt);
        addVisit(EXPRESSION_STMT, this::visitExprStmt);
//        setDefaultVisit(this::defaultVisit);
    }

    private String visitImport(JmmNode node, Void unused){
        List<String> importPath = node.getObjectAsList("importPath", String.class);
        String fullPath = String.join(".", importPath);
        return "import " + fullPath + ";\n";
    }

    private String visitIfStmt(JmmNode ifStmt, Void unused){
        var trueLabel = ollirTypes.nextTemp("if_true");
        var exitLabel = ollirTypes.nextTemp("if_exit");

        var code = new StringBuilder();

        var cond = exprVisitor.visit(ifStmt.getChild(0));

        code.append(cond.getComputation());
        code.append("if (").append(cond.getCode()).append(") goto ").append(trueLabel).append(END_STMT);
        if(ifStmt.getChildren(STMT).size() > 1) {
            code.append(visit(ifStmt.getChild(2)));
        }

        code.append("goto ").append(exitLabel).append(END_STMT);
        code.append(trueLabel).append(":\n");
        code.append(visit(ifStmt.getChild(1)));
        code.append(exitLabel).append(":\n");

        return code.toString();
    }

    private String visitWrapStmt(JmmNode jmmNode, Void unused) {
        var stmts = jmmNode.getChildren();

        var code = new StringBuilder();

        for (var stmt : stmts) {
            code.append(visit(stmt));
        }
        return code.toString();
    }


    private String simpleVarDecl(JmmNode varDecl, Void unused) {
        var parent = varDecl.getParent();

        var variable = varDecl.get("name") + ollirTypes.toOllirType(varDecl.getObject("typeNode", JmmNode.class)) + ";";
        if (parent.isInstance(JmmKind.CLASS_DECL)) {
            return ".field " + variable + NL;
        }
        return variable;
    }

    private String visitParam(JmmNode varDecl, Void unused) {
        return ollirTypes.sanitizeId(varDecl.get("name")) + ollirTypes.toOllirType(varDecl.getObject("typeNode", JmmNode.class));
    }

    private String visitType(JmmNode typeNode, Void unused){
        return "";
    }

    private String visitPackageDecl(JmmNode packageDecl, Void unused) {
        return "package " + String.join(".", packageDecl.getObjectAsList("path", String.class)) + ";\n";
    }


    private String visitWhileStmt(JmmNode whileStmt, Void unused){
        String begin = ollirTypes.nextTemp("while_begin");
        String exit = ollirTypes.nextTemp("while_exit");
        String body = ollirTypes.nextTemp("while_body");


        var code = new StringBuilder();

        var cond = exprVisitor.visit(whileStmt.getChild(0));

        code.append(begin).append(":\n");

        code.append(cond.getComputation());

        code.append("if (").append(cond.getCode()).append(") goto ").append(body).append(END_STMT);

        code.append("goto ").append(exit).append(END_STMT);

        code.append(body).append(":\n");

        var bodyStmt = visit(whileStmt.getChild(1));

        code.append(bodyStmt);

        code.append("goto ").append(begin).append(END_STMT);

        code.append(exit).append(":\n");

        return code.toString();

    }

    private String visitArrayAssignStmt(JmmNode node, Void unused){
        var lhs = exprVisitor.visit(node.getChild(0));
        var rhs = exprVisitor.visit(node.getChild(1));

        // code to compute self
        // statement has type of lhs
        var arrayName = node.get("name");


        var method = node.getAncestor(METHOD_DECL);

        method.ifPresent(jmmNode -> currentMethod = table.getMethod(types.getMethodDeclSignature(jmmNode)).get());


        JmmType thisType = types.getExprType(node);
        String typeString = ollirTypes.toOllirType(thisType);
        var varCode = ollirTypes.sanitizeId(arrayName) + ".array" + typeString;

        var code = new StringBuilder();


        if(!(currentMethod.getLocalVariable(arrayName).isPresent() || currentMethod.getParameter(arrayName).isPresent())) {
            // field array - need getfield first, then array store
            var tmp = ollirTypes.nextTemp() + ".array" + typeString;

            // load the array from the field into a temp
            code.append(tmp).append(SPACE).append(ASSIGN).append(".array").append(typeString)
                    .append(SPACE).append("getfield(this, ").append(varCode).append(").array").append(typeString)
                    .append(END_STMT);

            // compute index and rhs
            code.append(lhs.getComputation());
            code.append(rhs.getComputation());

            code.append(ollirTypes.sanitizeId(arrayName)).append(".array").append(typeString)
                    .append("[").append(lhs.getCode()).append("]").append(typeString)
                    .append(ASSIGN).append(typeString).append(SPACE)
                    .append(rhs.getCode()).append(END_STMT);
        }

        else {

            code.append(lhs.getComputation());
            code.append(rhs.getComputation());

            code.append(varCode);
            code.append("[").append(lhs.getCode()).append("]").append(typeString);

            code.append(ASSIGN);
            code.append(typeString);
            code.append(SPACE);
            code.append(rhs.getCode());


            code.append(END_STMT);
        }

        return code.toString();

    }

    private String visitAssignStmt(JmmNode node, Void unused) {


        var rhs = exprVisitor.visit(node.getChild(0));

        // code to compute self
        // statement has type of lhs
        var varName = node.get(JmmAttributes.ASSIGN_STMT.NAME);


        var method = node.getAncestor(METHOD_DECL);

        method.ifPresent(jmmNode -> currentMethod = table.getMethod(types.getMethodDeclSignature(jmmNode)).get());


        JmmType thisType = types.getVarExprType(node);
        String typeString = "";

        if (thisType.isArray()) {
            typeString = ".array" + ollirTypes.toOllirType(thisType.asArray().itemType());
        } else {
            typeString = ollirTypes.toOllirType(thisType);
        }
        var varCode = ollirTypes.sanitizeId(varName) + typeString;


        var code = new StringBuilder();


        if (!(currentMethod.getLocalVariable(varName).isPresent() || currentMethod.getParameter(varName).isPresent())) {
            String rhsCode = rhs.getCode();

            if (rhsCode.startsWith("new(")) {
                var tmp = ollirTypes.nextTemp() + typeString;
                code.append(tmp).append(SPACE).append(ASSIGN).append(typeString).append(SPACE)
                        .append(rhsCode).append(END_STMT);
                rhsCode = tmp;
            }

            code.append(rhs.getComputation());

            code.append("putfield(this, ").append(varCode).append(", ").append(rhsCode).append(")").append(".V").append(END_STMT);
        }

        else {

            var assignment = node.getChild(0);

            code.append(rhs.getComputation());

            code.append(varCode);
            code.append(SPACE);

            code.append(ASSIGN);
            code.append(typeString);
            code.append(SPACE);


            code.append(rhs.getCode());


            code.append(END_STMT);
        }

        return code.toString();
    }

    private String visitExprStmt(JmmNode node, Void unused) {
        var expr = exprVisitor.visit(node.getChild(0));
        return expr.getComputation();
    }

    private String visitReturn(JmmNode node, Void unused) {

        JmmType retType;
        String retString = "";

        if(!node.getChildren().isEmpty()) {
            retType = types.getExprType(node.getChild(0));
            if(retType.isArray()){
                retString = ".array" + ollirTypes.toOllirType(retType.asArray().itemType());
            }
            else {
                retString = ollirTypes.toOllirType(retType);
            }
        }
        else {
            retType = JmmPrimitiveType.VOID;
            return "ret" + ollirTypes.toOllirType(retType) + ";";
        }
        var expr = exprVisitor.visit(node.getChild(0));

        StringBuilder code = new StringBuilder();

        code.append(expr.getComputation());

        var callerCode = expr.getCode();


        code.append("ret");
        code.append(retString);
        code.append(SPACE);

        code.append(callerCode);

        code.append(END_STMT);

        return code.toString();
    }

    private String visitMethodDecl(JmmNode node, Void unused) {

        currentMethod = table.getMethod(TypeUtils.with(table).getMethodDeclSignature(node)).orElseThrow();

        StringBuilder code = new StringBuilder(".method ");

        boolean isPublic = NodeUtils.getBooleanAttribute(node, "isPublic", "false");

        if(!node.getChildren(VISIBILITY).isEmpty()){
           var name = node.getChildren(VISIBILITY).getFirst().get("name");

           code.append(name).append(SPACE);
        }


        if (node.getObject("isStatic", Boolean.class)) {
            code.append("static ");
        }

        // name
        var name = ollirTypes.sanitizeId(node.get("name"));
        code.append(name);

        // params

        var params = node.getChildren(PARAM);
        code.append("(");

        for (int i = 0; i < params.size(); i++){
            var param = params.get(i);
            var paramCode = visit(param);

            if(i == params.size()-1){
                code.append(paramCode);
            }
            else {
                code.append(paramCode).append(",").append(SPACE);
            }
        }
        code.append(")");

        // type
        var retType = ollirTypes.toOllirType(currentMethod.returnType());//table.getReturnType(node.get("name")));
        code.append(retType);
        code.append(L_BRACKET);

        var stmts = node.getChildren(STMT);
        if (!stmts.isEmpty()) {
            // rest of its children stmts
            var stmtsCode = stmts.stream().map(this::visit).collect(Collectors.joining("\n   ", "   ", ""));

            code.append(stmtsCode);
        }

        if (retType.equals(".V")) {
            code.append("\nret.V;\n");
        }

        code.append(R_BRACKET);
        code.append(NL);

        currentMethod = null;

        return code.toString();
    }

    private String visitClass(JmmNode node, Void unused) {

        StringBuilder code = new StringBuilder();

        code.append(NL);
        code.append(table.getClassName());

        var constuctClass = table.getSuper();

        if (constuctClass != null && !constuctClass.isEmpty()) {
            code.append(SPACE).append("extends").append(SPACE).append(constuctClass);
        }

        code.append(L_BRACKET);
        code.append(NL);
        code.append(NL);

        for(var child : node.getChildren(VAR_DECL)) {
            var result = visit(child);
            code.append(result);
        }

        code.append(buildConstructor(node));
        code.append(NL);

        for (var child : node.getChildren(METHOD_DECL)) {
            var result = visit(child);
            code.append(result);
        }

        code.append(R_BRACKET);

        return code.toString();
    }

    private String buildConstructor(JmmNode classNode) {
        var superClass = table.getSuper();
        var superRef = (superClass != null && !superClass.isEmpty()) ? superClass : "java.lang.Object";

        StringBuilder body = new StringBuilder();
        body.append("invokespecial(this.\"").append(superRef).append("\", \"<init>\").V;\n");

        // Emit putfield for every field that has an initializer
        for (var varDecl : classNode.getChildren(VAR_DECL)) {
            if (varDecl.getNumChildren() < 2) continue;

            var initExpr = varDecl.getChild(1);
            var initResult = exprVisitor.visit(initExpr);

            var fieldName = ollirTypes.sanitizeId(varDecl.get("name"));
            var fieldType = ollirTypes.toOllirType(varDecl.getObject("typeNode", JmmNode.class));

            body.append(initResult.getComputation());
            body.append("putfield(this, ")
                    .append(fieldName).append(fieldType)
                    .append(", ")
                    .append(initResult.getCode())
                    .append(").V;\n");
        }

        return ".construct \"<init>\"().V {\n" + body + "}\n";
        }

    private String visitProgram(JmmNode node, Void unused) {

        StringBuilder code = new StringBuilder();

        node.getChildren().stream().map(this::visit).forEach(code::append);

        return code.toString();
    }


    /**
     * Default visitor. Visits every child node and return an empty string.
     *
     * @param node
     * @param unused
     * @return
     */
    private String defaultVisit(JmmNode node, Void unused) {

        for (var child : node.getChildren()) {
            visit(child);
        }

        return "";
    }
}
