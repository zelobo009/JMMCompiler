package pt.up.fe.comp2026.backend;

import org.apache.commons.lang3.math.NumberUtils;
import org.specs.comp.ollir.*;
import org.specs.comp.ollir.inst.*;
import org.specs.comp.ollir.tree.TreeNode;
import org.specs.comp.ollir.type.*;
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

    private int stackSize = 0;

    private int maxStackSize = 0;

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
        generators.put(ArrayOperand.class, this::generateArrayLoad);
        generators.put(Operand.class, this::generateOperand);
        generators.put(InvokeVirtualInstruction.class, this::generateInvokeVirtual);
        generators.put(BinaryOpInstruction.class, this::generateBinaryOp);
        generators.put(ReturnInstruction.class, this::generateReturn);
        generators.put(CondBranchInstruction.class, this::generateCondBranch);
        generators.put(GotoInstruction.class, this::generateGoto);
        generators.put(UnaryOpInstruction.class, this::generateUnaryOp);
        generators.put(GetFieldInstruction.class, this::generateGetField);
        generators.put(NewInstruction.class, this::generatorNewInstruction);
        generators.put(ArrayLengthInstruction.class, this::generateArrayLength);
        generators.put(InvokeSpecialInstruction.class, this::generatorInvokeSpecialInstruction);
        generators.put(InvokeStaticInstruction.class, this::generateInvokeStatic);
        generators.put(PutFieldInstruction.class, this::generatePutField);
        //generators.put(CallInstruction.class, this::generateCall);
        //generators.put(NopInstruction.class, node -> "nop" + NL);
    }

    private void updateStack(int change){
        stackSize += change;
        if(stackSize > maxStackSize){
            maxStackSize = stackSize;
        }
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
            var fieldModifier = types.getModifier(field.getFieldAccessModifier());
            if(field.getFieldAccessModifier().equals(AccessModifier.DEFAULT)){
                fieldModifier = types.getModifier(AccessModifier.PUBLIC);
            }
            code.append(".field ").append(fieldModifier).append("'").append(field.getFieldName()).append("' ").append(types.getTypeDescriptor(field.getFieldType())).append(NL);
        }

//        // generate a single constructor method
//        var defaultConstructor = """
//                ;default constructor
//                .method public <init>()V
//                    aload_0
//                    invokespecial %s/<init>()V
//                    return
//                .end method
//                """.formatted(fullSuperClass);
//        code.append(defaultConstructor);

        // generate code for all other methods
        for (var method : ollirResult.getOllirClass().getMethods()) {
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

        if(method.isConstructMethod()){
            code.append(";default constructor");
            method.setMethodAccessModifier(AccessModifier.PUBLIC);
        }

        stackSize = 0;
        maxStackSize = 0;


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
            var hasLabel = !method.getLabels(inst).isEmpty();
            var indent = hasLabel ? TAB + TAB : TAB;

            var instCode = StringLines.getLines(apply(inst)).stream()
                    .collect(Collectors.joining(NL + indent, indent, NL));

            if (hasLabel) {
                var labels = method.getLabels(inst);
                for (var label : labels) {
                    bodyCode.append(TAB).append(label).append(":").append(NL);
                }
            }
            bodyCode.append(instCode);
        }

        var localsDescritpors = method.getVarTable().values();

        var maxLocalReg = localsDescritpors.stream().mapToInt(Descriptor::getVirtualReg).max().orElse(0);

        code.append(TAB).append(".limit stack ").append(maxStackSize).append(NL);
        code.append(TAB).append(".limit locals ").append(maxLocalReg + 1).append(NL);

        code.append(TAB).append(bodyCode);

        if(method.isConstructMethod()){
            code.append(TAB).append("return").append(NL);
        }

        System.out.println("Method:" + currentMethod.getMethodName());
        for (var entry : currentMethod.getVarTable().entrySet()) {
            System.out.println("  " + entry.getKey() + " -> reg=" + entry.getValue().getVirtualReg());
        }


        code.append(".end method\n");

        currentMethod = null;
        //System.out.println("ENDING METHOD " + method.getMethodName());
        return code.toString();
    }

    private String generateInvokeVirtual(InvokeVirtualInstruction invokeVirtualInstruction){

        var code = new StringBuilder();

        code.append(apply(invokeVirtualInstruction.getCaller()));

        var caller = (Operand) invokeVirtualInstruction.getCaller();
        System.out.println("caller getName: " + caller.getName());
        System.out.println("caller type: " + caller.getType());

        for(var arg: invokeVirtualInstruction.getArguments()){
            code.append(apply(arg));
        }
        var literal = (LiteralElement) invokeVirtualInstruction.getMethodName();


        var classType = (ClassType) invokeVirtualInstruction.getCaller().getType();
        var className = types.getSuperClassName(classType.getName());

        code.append("invokevirtual ").append(className).append("/").append(literal.getLiteral().replace(".","/"));


        if(invokeVirtualInstruction.getArguments().isEmpty()){
            code.append("()");
        }
        else {
            code.append("(");
            for (var arg : invokeVirtualInstruction.getArguments()) {
                code.append(types.getTypeDescriptor(arg.getType()));
            }
            code.append(")");
        }

        code.append(types.getTypeDescriptor(invokeVirtualInstruction.getReturnType())).append(NL);

        updateStack((-invokeVirtualInstruction.getArguments().size()));

        if (!isInsideAssignment && !types.getTypeDescriptor(invokeVirtualInstruction.getReturnType()).equals("V")) {
            code.append("pop").append(NL);
            updateStack(-1);
        }

        return code.toString();
    }


    private String generateInvokeStatic(InvokeStaticInstruction invokeStaticInstruction){
        var code = new StringBuilder();

        // code.append(apply(invokeStaticInstruction.getCaller()));

        for(var arg: invokeStaticInstruction.getArguments()){
            code.append(apply(arg));
        }
        var literal = (LiteralElement) invokeStaticInstruction.getMethodName();


        var classType = (ClassType) invokeStaticInstruction.getCaller().getType();
        var className = types.getSuperClassName(classType.getName());

        code.append("invokestatic ").append(className).append("/").append(literal.getLiteral().replace(".","/"));


        if(invokeStaticInstruction.getArguments().isEmpty()){
            code.append("()");
        }
        else {
            code.append("(");
            for (var arg : invokeStaticInstruction.getArguments()) {
                code.append(types.getTypeDescriptor(arg.getType()));
            }
            code.append(")");
        }

        code.append(types.getTypeDescriptor(invokeStaticInstruction.getReturnType())).append(NL);

        updateStack((-invokeStaticInstruction.getArguments().size()) + 1);

        return code.toString();
    }

    private String generatorNewInstruction(NewInstruction instruction) {
        var code = new StringBuilder();
        var callerType = instruction.getCaller().getType();


        if (callerType instanceof ArrayType arrayType) {
            var operands = instruction.getOperands();
            var sizeOperand = operands.size() >= 2 ? operands.get(1) : operands.get(0);
            code.append(apply(sizeOperand));
            code.append("newarray ").append(types.getNewarrayToken(arrayType.getElementType()));
        } else {
            var classType = (ClassType) callerType;
            var className = types.getSuperClassName(classType.getName());
            code.append("new ").append(className);
            updateStack(1);
        }

        code.append(NL);


        return code.toString();
    }

    private String generateArrayLength(ArrayLengthInstruction instruction) {
        var code = new StringBuilder();
        code.append(apply(instruction.getCaller()));
        code.append("arraylength").append(NL);
        return code.toString();
    }

    private String generatorInvokeSpecialInstruction(InvokeSpecialInstruction instruction){
        var code = new StringBuilder();


        for(var ops : instruction.getOperands()) {
            if (ops.toString().contains("<init>")) {
                continue;
            }
            else {
                code.append(apply(ops));
            }
        }

        var classType = (ClassType) instruction.getCaller().getType();
        var className = types.getSuperClassName(classType.getName());

        code.append("invokespecial ").append(className).append("/<init>(");

        for(var params : instruction.getOperands()){
        if (params.toString().contains("<init>") || params.toString().contains("this") || params.equals(instruction.getCaller())){
                continue;
            }
            code.append((types.getTypeDescriptor(params.getType())));
        }
        code.append(")V");

        code.append(NL);
        updateStack(1);

        return code.toString();
    }


    private String generateAssign(AssignInstruction assign) {
        isInsideAssignment = true;
        try {
            var code = new StringBuilder();
            var lhs = assign.getDest();

            // Array element store:  arr[i] = expr
            if (lhs instanceof ArrayOperand arrOp) {
                var arrDesc = currentMethod.getVarTable().get(arrOp.getName());

                if (arrDesc.getScope() == VarScope.FIELD) {
                    var className = ollirResult.getOllirClass().getClassFullyQualifiedName().replace('.', '/');
                    code.append("aload_0").append(NL);
                    updateStack(1);

                    var fieldType = ollirResult.getOllirClass().getFields().stream()
                            .filter(f -> f.getFieldName().equals(arrOp.getName()))
                            .findFirst()
                            .map(Field::getFieldType)
                            .orElseThrow();

                    code.append("getfield ").append(className).append("/")
                            .append(arrOp.getName()).append(" ")
                            .append(types.getTypeDescriptor(fieldType)).append(NL); // use actual field type
                } else {
                    code.append(types.getLoad(arrDesc)).append(NL);
                    updateStack(1);
                }

                code.append(apply(arrOp.getIndexOperands().get(0)));
                code.append(apply(assign.getRhs()));

                Type elemType;
                if (arrDesc.getVarType() instanceof ArrayType arrayType) {
                    elemType = arrayType.getElementType();
                } else {
                    elemType = arrDesc.getVarType();
                }

                code.append(types.getArrayElemPrefix(elemType)).append("astore").append(NL);
                updateStack(-3);
                return code.toString();
            }

            // Normal variable store
            code.append(apply(assign.getRhs()));
            var operand = (Operand) lhs;
            var reg = currentMethod.getVarTable().get(operand.getName());
            code.append(types.getStore(reg)).append(NL);
            updateStack(-1);
            return code.toString();

        } finally {
            isInsideAssignment = false;
        }
    }

    private String generateGetField(GetFieldInstruction getField) {
        StringBuilder code = new StringBuilder();

        var object = getField.getOperands().getFirst();

        var field = getField.getOperands().getLast();

        code.append(generators.apply(object));

        var className = ollirResult.getOllirClass().getClassFullyQualifiedName().replace('.', '/');
        var fieldName = ((Operand) field).getName();
        var descriptor = types.getTypeDescriptor(field.getType());

        code.append("getfield ")
                .append(className).append("/")
                .append(fieldName).append(" ")
                .append(descriptor).append(NL);


        return code.toString();
    }

    private String generatePutField(PutFieldInstruction putField) {
        var code = new StringBuilder();

        var object = putField.getOperands().getFirst();

        var fieldTo = putField.getOperands().get(1);

        var operandFrom = putField.getOperands().getLast();

        code.append(generators.apply(object));
        code.append(generators.apply(operandFrom));

        var className = ollirResult.getOllirClass().getClassFullyQualifiedName().replace('.', '/');
        var fieldName = ((Operand) fieldTo).getName();
        var descriptor = types.getTypeDescriptor(fieldTo.getType());

        code.append("putfield ")
                .append(className).append("/")
                .append(fieldName).append(" ")
                .append(descriptor).append(NL);
        updateStack(-2);

        return code.toString();
    }

    private String generateSingleOp(SingleOpInstruction singleOp) {
        return apply(singleOp.getSingleOperand());
    }

    private String generateCondBranch(CondBranchInstruction condBranch) {
        var code = new StringBuilder();
        var condition = condBranch.getCondition();

        if (condition instanceof UnaryOpInstruction unary
                && unary.getOperation().getOpType() == OperationType.LOGICAL_NOT) {
            code.append(generators.apply(unary.getOperand()));
            code.append("ifeq ").append(condBranch.getLabel()).append(NL);
        } else {
            code.append(generators.apply(condition));
            code.append("ifne ").append(condBranch.getLabel()).append(NL);
        }

        updateStack(-1);

        return code.toString();
    }

    private String generateGoto(GotoInstruction goTo) {
        var code = new StringBuilder();

        code.append("goto ").append(goTo.getLabel()).append(NL);

//        var lastChar = goTo.getLabel().substring(goTo.getLabel().length() - 1);
//        var num = NumberUtils.isCreatable(lastChar) ? lastChar : "";
//
//        code.append("if_true").append(num).append(":").append(NL);

        return code.toString();
    }

    private String generateUnaryOp(UnaryOpInstruction unaryOpInstruction) {

        StringBuilder code = new StringBuilder();

        code.append(generators.apply(unaryOpInstruction.getOperand()));

        switch (unaryOpInstruction.getOperation().getOpType()) {
            case LOGICAL_NOT:
                updateStack(1);
                updateStack(-2);
                code.append("iconst_1").append(NL).append("ixor").append(NL);
                break;
            default:
                code.append("");
                break;
        }
        return code.toString();
    }

    private String generateLiteral(LiteralElement literal) {
        updateStack(1);
        return "ldc " + literal.getLiteral() + NL;
    }

    private String generateArrayLoad(ArrayOperand arrOp) {
        var code = new StringBuilder();
        var arrDesc = currentMethod.getVarTable().get(arrOp.getName());

        if (arrDesc.getScope() == VarScope.FIELD) {
            var className = ollirResult.getOllirClass().getClassFullyQualifiedName().replace('.', '/');
            code.append("aload_0").append(NL);
            updateStack(1);

            // look up field type directly from class fields
            var fieldType = ollirResult.getOllirClass().getFields().stream()
                    .filter(f -> f.getFieldName().equals(arrOp.getName()))
                    .findFirst()
                    .map(Field::getFieldType)
                    .orElseThrow();

            code.append("getfield ").append(className).append("/")
                    .append(arrOp.getName()).append(" ")
                    .append(types.getTypeDescriptor(fieldType)).append(NL); // use actual field type
        } else {
            code.append(types.getLoad(arrDesc)).append(NL);
            updateStack(1);
        }

        code.append(apply(arrOp.getIndexOperands().get(0)));

        Type elemType;
        if (arrDesc.getVarType() instanceof ArrayType arrayType) {
            elemType = arrayType.getElementType();
        } else {
            elemType = arrDesc.getVarType(); // already element type for fields
        }

        code.append(types.getArrayElemPrefix(elemType)).append("aload").append(NL);
        updateStack(-1);
        return code.toString();
    }

    private String generateOperand(Operand operand) {
        updateStack(1);
        if (operand.getName().equals("this")) {
            return "aload_0" + NL;
        }
        var reg = currentMethod.getVarTable().get(operand.getName());

        return types.getLoad(reg) + NL;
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

        updateStack(-1);

        return code.toString();
    }

    private String generateReturn(ReturnInstruction returnInst) {

        var code = new StringBuilder();

        var returnType = returnInst.getReturnType();

        var typePrefix = types.getTypePrefix(returnType);

        returnInst.getOperand().ifPresent(op -> code.append(apply(op)));

        System.out.println(returnInst.toString());

        code.append(typePrefix).append("return").append(NL);

        if(!typePrefix.equals("")){
            updateStack(-1);
        }
        return code.toString();
    }

}