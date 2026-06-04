package pt.up.fe.comp2026.backend;

import org.specs.comp.ollir.*;
import org.specs.comp.ollir.type.*;
import pt.up.fe.comp.jmm.analysis.table.reflection.Importer;
import pt.up.fe.comp.jmm.ollir.OllirResult;
import pt.up.fe.comp2026.optimization.OptUtils;
import pt.up.fe.specs.util.exceptions.NotImplementedException;

import java.util.HashMap;
import java.util.Map;

public class JasminUtils {

    private static final String NL = "\n";
    private static final String TAB = "   ";

    private final OllirResult ollirResult;

    private final Map<String, String> fullClassnames;

    private final Importer importer;

    public JasminUtils(OllirResult ollirResult) {
        this.ollirResult = ollirResult;
        this.importer = Importer.fromThisClassPath();
        // Build imports table
        fullClassnames = new HashMap<>();

        // Predefined classnames
        fullClassnames.put("this", ollirResult.getOllirClass().getClassName());
        // This will be get caught as STRING OLLIR element type.
        // And classes cannot be named String, since it is an OLLIR reserved keyword
        //imports.put("String", "java/lang/String");

        var currentClassName = ollirResult.getOllirClass().getClassName();
        var currentClassFullName = ollirResult.getOllirClass().getClassFullyQualifiedName().replace('.', '/');
        fullClassnames.put(currentClassName, currentClassFullName);

        for (var fullImport : ollirResult.getOllirClass().getImports()) {
            var splitted = fullImport.split("\\.");

            // Last element will be the key
            var key = splitted[splitted.length - 1];
            fullClassnames.put(key, fullImport.replace('.', '/'));
        }
    }


    /*
    public String getTypePrefix(Type type) {
        //System.out.println(type.code());
        return switch (type.code()) {
            case "i32", "bool" -> "i";
            case "V" -> "";
            default -> "a";
        };
    }
    */

    public String getTypePrefix(Type type) {
        // Arrays and object references always use 'a'
        if (type instanceof ArrayType) return "a";
        if (type instanceof ClassType)  return "a";

        return switch (type.code()) {
            case "i32", "bool" -> "i";
            case "V"           -> "";
            default            -> "a";
        };
    }

    public String getTypeDescriptor(Type type) {
        if (type instanceof BuiltinType builtinType) {
            return switch (builtinType.getKind()) {
                case INT32 -> "I";
                case BOOLEAN -> "Z";
                case VOID -> "V";
                case STRING ->"Ljava/lang/String;";
                default ->
                        throw new RuntimeException("Not implemented for element type '" + builtinType.getKind() + "'");
            };
        } else if (type instanceof ArrayType arrayType) {
            return "[" + getTypeDescriptor(arrayType.getElementType());

        }

        else if(type instanceof ClassType classType){
            //System.out.println(classType.getName());
            return "L" + getSuperClassName(classType.getName()) + ";";
        }

        throw new RuntimeException("Not implemented for element type '" + type + "'");
    }

    public String getNewarrayToken(Type elementType) {
        if (!(elementType instanceof BuiltinType b)) {
            throw new RuntimeException("newarray only valid for primitives, got: " + elementType);
        }
        return switch (b.getKind()) {
            case INT32   -> "int";
            case BOOLEAN -> "boolean";
            // case FLOAT   -> "float";
            // case LONG    -> "long";
            // case DOUBLE  -> "double";
            default -> throw new NotImplementedException("getNewarrayToken: " + b.getKind());
        };
    }

    public String getArrayElemPrefix(Type elementType) {
        if (elementType instanceof ArrayType || elementType instanceof ClassType) return "a";
        if (elementType instanceof BuiltinType b) {
            return switch (b.getKind()) {
                case INT32   -> "i";
                case BOOLEAN -> "b";
                // case FLOAT   -> "f";
                // case LONG    -> "l";
                // case DOUBLE  -> "d";
                default      -> "i";
            };
        }
        return "a";
    }

    public String getModifier(AccessModifier accessModifier) {
        if (accessModifier == AccessModifier.DEFAULT) return "";
        return accessModifier.name().toLowerCase() + " ";
    }

    public String getLoad(Descriptor reg) {
        if(reg == null){
            return "";
        }
        var prefix = getTypePrefix(reg.getVarType());
        var value = reg.getVirtualReg();

        return prefix + "load " + value;
    }

    public String getStore(Descriptor reg) {
        var prefix = getTypePrefix(reg.getVarType());
        var value = reg.getVirtualReg();

        return prefix + "store " + value;
    }

    public String cmpTemplate(OperationType op, String typePrefix, StringBuilder code, OptUtils utils) {

        code.append("if_").append(typePrefix).append("cmp");

        var instruction = switch (op) {
            case EQ -> "eq";
            case REM -> "rem";
            case SUB -> "sub";
            case GTE -> "ge";
            case GTH -> "gt";
            case LTE -> "le";
            case LTH -> "lt";
            case NEQ -> "ne";
            default -> throw new NotImplementedException(op);
        };

        var trueLabel = utils.nextTemp("trueJasmin");
        var endIf = utils.nextTemp("endIf");

        code.append(instruction).append(" ");

        code.append(trueLabel).append(NL);

        code.append(TAB).append("iconst_0").append(NL);
        code.append(TAB).append("goto ").append(endIf).append(NL);

        code.append(trueLabel).append(":").append(NL).append(TAB).append("iconst_1").append(NL);
        code.append(endIf).append(":").append(NL);
        return code.toString();
    }

    public String getSuperClassName(String superClass){
        if (superClass.equals(ollirResult.getOllirClass().getClassName())) {
            return ollirResult.getOllirClass().getClassFullyQualifiedName().replace(".", "/");
        }

        if(fullClassnames.containsKey(superClass)){
            return fullClassnames.get(superClass);
        }
            if(importer.isImplicitImport(superClass)){
                if(importer.tryImplicitImport(superClass).isPresent()){
                    String classname = importer.tryImplicitImport(superClass).get().getFullyQualifiedName();

                    return classname.replace(".","/");
                }
        }

        return superClass;
    }
}
