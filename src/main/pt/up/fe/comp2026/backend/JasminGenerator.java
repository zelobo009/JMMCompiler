package pt.up.fe.comp2026.backend;

import org.specs.comp.ollir.*;
import org.specs.comp.ollir.inst.*;
import org.specs.comp.ollir.tree.TreeNode;
import org.specs.comp.ollir.type.ArrayType;
import org.specs.comp.ollir.type.BuiltinKind;
import org.specs.comp.ollir.type.BuiltinType;
import pt.up.fe.comp.jmm.ollir.OllirResult;
import pt.up.fe.comp.jmm.report.Report;
import pt.up.fe.comp2026.optimization.OptUtils;
import pt.up.fe.specs.util.SpecsCheck;
import pt.up.fe.specs.util.classmap.FunctionClassMap;
import pt.up.fe.specs.util.exceptions.NotImplementedException;
import pt.up.fe.specs.util.utilities.StringLines;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.stream.Collectors;

/**
 * Generates Jasmin code from an OllirResult.
 * <p>
 * One JasminGenerator instance per OllirResult.
 */
public class JasminGenerator {

    private static final String NL = "\n";
    private static final String TAB = "   ";

    private final OllirResult ollirResult;

    private List<Report> reports;

    private String code;

    private Method currentMethod;

    boolean isInsideAssignment;

    private final JasminUtils types;
    private OptUtils utils;
    private final FunctionClassMap<TreeNode, String> generators;

    public JasminGenerator(OllirResult ollirResult) {
        this.ollirResult = ollirResult;

        reports = new ArrayList<>();
        code = null;
        currentMethod = null;
        isInsideAssignment = false;

        types = new JasminUtils(ollirResult);
        // Initialize everytime we start a method
        utils = null;
        this.generators = new FunctionClassMap<>();
        generators.put(ClassUnit.class, this::generateClassUnit);
        generators.put(Method.class, this::generateMethod);
        generators.put(AssignInstruction.class, this::generateAssign);
        generators.put(SingleOpInstruction.class, this::generateSingleOp);
        generators.put(LiteralElement.class, this::generateLiteral);
        generators.put(Operand.class, this::generateOperand);

        generators.put(ArrayOperand.class, this::generateArrayLoad);
        generators.put(BinaryOpInstruction.class, this::generateBinaryOp);
        generators.put(ReturnInstruction.class, this::generateReturn);
        generators.put(CallInstruction.class, this::generateCall);
        generators.put(PutFieldInstruction.class, this::generatePutField);
        generators.put(GetFieldInstruction.class, this::generateGetField);
        generators.put(GotoInstruction.class, this::generateGoto);
        generators.put(CondBranchInstruction.class, this::generateCondBranch);
        generators.put(NopInstruction.class, node -> "nop" + NL);
    }


    private String apply(TreeNode node) {
        var code = new StringBuilder();

        // Print the corresponding OLLIR code as a comment
        //code.append("; ").append(node).append(NL);
        //System.out.println(node);
        code.append(generators.apply(node));

        return code.toString();
    }

    public List<Report> getReports() {
        return reports;
    }

    public String build() {

        // This way, build is idempotent
        if (code == null) {
            code = apply(ollirResult.getOllirClass());
        }

        return code;
    }


    private String generateClassUnit(ClassUnit classUnit) {

        var code = new StringBuilder();

        // generate class name
        var nameWithPackage = ollirResult.getOllirClass().getClassFullyQualifiedName().replace('.', '/');
        code.append(".class ").append("public ").append(nameWithPackage).append(NL).append(NL);

        var fullSuperClass = "java/lang/Object";

        if(classUnit.getSuperClass() != null) {
            fullSuperClass = types.getSuperClassName(classUnit.getSuperClass());
        }

        code.append(".super ").append(fullSuperClass).append(NL);

        for (var field : classUnit.getFields()){
            code.append(".field '").append(field.getFieldName()).append("' ").append(types.getTypeDescriptor(field.getFieldType())).append(NL);
        }

        // generate a single constructor method
        var defaultConstructor = """
                ;default constructor
                .method public <init>()V
                    aload_0
                    invokespecial %s/<init>()V
                    return
                .end method
                """.formatted(fullSuperClass);
        code.append(defaultConstructor);

        // generate code for all other methods
        for (var method : ollirResult.getOllirClass().getMethods()) {

            // Ignore constructor, since there is always one constructor
            // that receives no arguments, and has been already added
            // previously
            if (method.isConstructMethod()) {
                continue;
            }

            code.append(apply(method));
        }

        return code.toString();
    }

    private String generateMethod(Method method) {
        //System.out.println("STARTING METHOD " + method.getMethodName());
        // set method
        currentMethod = method;

        // Initialize utils, to have fresh labels
        utils = new OptUtils(null);

        var code = new StringBuilder();

        var modifier = types.getModifier(method.getMethodAccessModifier());

        var staticMod = method.isStaticMethod() ? "static " : "";

        var methodName = method.getMethodName();

        var params = method.getParams().stream()
                .map(p -> types.getTypeDescriptor(p.getType()))
                .collect(Collectors.joining());

        var returnType = types.getTypeDescriptor(method.getReturnType());

        code.append("\n.method ").append(modifier)
                .append(staticMod)
                .append(methodName)
                .append("(" + params + ")" + returnType).append(NL);


        var bodyCode = new StringBuilder();
        for (var inst : method.getInstructions()) {
            // Emit labels that point to this instruction
            for (var label : method.getLabels(inst)) {
                bodyCode.append(label).append(":").append(NL);
            }
            var instCode = StringLines.getLines(apply(inst)).stream()
                    .collect(Collectors.joining(NL + TAB, TAB, NL));
            bodyCode.append(instCode);
        }

        // Add limits
        code.append(TAB).append(".limit stack 99").append(NL);
        code.append(TAB).append(".limit locals 99").append(NL);

        code.append(TAB).append(bodyCode);

        code.append(".end method\n");

        currentMethod = null;
        //System.out.println("ENDING METHOD " + method.getMethodName());
        return code.toString();
    }

    private String generateAssign(AssignInstruction assign) {
        isInsideAssignment = true;
        try {
            var code = new StringBuilder();
            var lhs = assign.getDest();

            // ---- Array element store:  arr[i] = expr  ----
            if (lhs instanceof ArrayOperand arrOp) {
                // 1. Push array reference
                var arrDesc = currentMethod.getVarTable().get(arrOp.getName());
                code.append(types.getLoad(arrDesc)).append(NL);

                // 2. Push index
                code.append(apply(arrOp.getIndexOperands().get(0)));

                // 3. Push value
                code.append(apply(assign.getRhs()));

                // 4. Xastore
                var elemType = ((ArrayType) arrDesc.getVarType()).getElementType();
                code.append(types.getArrayElemPrefix(elemType)).append("astore").append(NL);
                return code.toString();
            }

            // ---- Normal variable store ----
            code.append(apply(assign.getRhs()));
            var operand = (Operand) lhs;
            var reg = currentMethod.getVarTable().get(operand.getName());
            code.append(types.getStore(reg)).append(NL);
            return code.toString();

        } finally {
            isInsideAssignment = false;
        }
    }

    private String generateSingleOp(SingleOpInstruction singleOp) {
        return apply(singleOp.getSingleOperand());
    }

    private String generateLiteral(LiteralElement literal) {
«        if (literal.getType() instanceof BuiltinType b
                && (b.getKind() == BuiltinKind.INT32 || b.getKind() == BuiltinKind.BOOLEAN)) {
            try {
                int iv = Integer.parseInt(literal.getLiteral());
                if (iv >= -1 && iv <= 5)           return "iconst_" + iv + NL;
                if (iv >= -128 && iv <= 127)        return "bipush "  + iv + NL;
                if (iv >= -32768 && iv <= 32767)    return "sipush "  + iv + NL;
                return "ldc " + iv + NL;
            } catch (NumberFormatException ignore) {}
        }
        return "ldc " + literal.getLiteral() + NL;
    }

    private String generateOperand(Operand operand) {
        // get register
        var reg = currentMethod.getVarTable().get(operand.getName());

        return types.getLoad(reg) + NL;
    }

    private String generateArrayLoad(ArrayOperand arrOp) {
        var code = new StringBuilder();

        var arrDesc = currentMethod.getVarTable().get(arrOp.getName());
        code.append(types.getLoad(arrDesc)).append(NL);

        code.append(apply(arrOp.getIndexOperands().get(0)));

        var elemType = ((ArrayType) arrDesc.getVarType()).getElementType();
        code.append(types.getArrayElemPrefix(elemType)).append("aload").append(NL);

        return code.toString();
    }


    private String generateBinaryOp(BinaryOpInstruction binaryOp) {

        var code = new StringBuilder();

        // load values on the left and on the right
        code.append(apply(binaryOp.getLeftOperand()));
        code.append(apply(binaryOp.getRightOperand()));


        var typePrefix = types.getTypePrefix(binaryOp.getOperation().getTypeInfo());

        // apply operation
        System.out.println("[TODO: Implement binary operations like shift left, shift right, etc...");

        var opType = binaryOp.getOperation().getOpType();


        if (opType.isConditional())
            return types.cmpTemplate(opType, typePrefix, code, utils);

        var op = switch (binaryOp.getOperation().getOpType()) {
            case ADD -> "add";
            case MUL -> "mul";
            case DIV -> "div";
            case EQ -> "cmp";
            case REM -> "rem";
            case SUB -> "sub";
            default -> throw new NotImplementedException(binaryOp.getOperation().getOpType());
        };

        code.append(typePrefix).append(op).append(NL);

        return code.toString();
    }

    private String generateReturn(ReturnInstruction returnInst) {
        var code = new StringBuilder();

        var returnType = returnInst.getReturnType();

        var typePrefix = types.getTypePrefix(returnType);

        returnInst.getOperand().ifPresent(op -> code.append(apply(op)));

        System.out.println(returnInst.toString());

        code.append(typePrefix).append("return").append(NL);

        return code.toString();
    }

}