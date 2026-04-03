package pt.up.fe.comp2026.symboltable;

import pt.up.fe.comp.jmm.analysis.table.MethodSymbol;
import pt.up.fe.comp.jmm.analysis.table.Symbol;
import pt.up.fe.comp.jmm.analysis.table.Visibility;
import pt.up.fe.comp.jmm.analysis.table.reflection.Importer;
import pt.up.fe.comp.jmm.analysis.table.type.impls.JmmPrimitiveType;
import pt.up.fe.comp.jmm.analysis.table.type.JmmType;
import pt.up.fe.comp.jmm.analysis.table.type.impls.JmmArrayType;
import pt.up.fe.comp.jmm.analysis.table.type.impls.JmmClassType;
import pt.up.fe.comp.jmm.ast.JmmNode;
import pt.up.fe.comp.jmm.report.Report;
import pt.up.fe.comp.jmm.report.Stage;
import pt.up.fe.comp.jmm.utils.Attributes;
import pt.up.fe.comp2026.ast.NodeUtils;
import pt.up.fe.comp2026.ast.TypeUtils;
import pt.up.fe.comp2026.jmm.ast.JmmAttributes;
import pt.up.fe.specs.util.SpecsCheck;

import java.util.*;

import static pt.up.fe.comp2026.jmm.ast.JmmKind.*;

public class JmmSymbolTableBuilder {

    private final JmmNode root;
    private final Importer importer;
    public String className;
    private final List<Report> reports;
    private final List<String> imports;
    private final Map<String, String> declaredClasses;
    private String packagePath;
    private List<MethodSymbol> methodsS;

    /**
     * Only build() can create new instances, this ensures that each instance is used only once,
     * and we do not have to worry about "cleaning state".
     */
    private JmmSymbolTableBuilder(JmmNode root) {
        this.root = root;
        reports = new ArrayList<>();
        imports = new ArrayList<>();
        declaredClasses = new HashMap<>();
        packagePath = "";
        this.importer = Importer.fromThisClassPath();
        methodsS = new ArrayList<>();
    }

    private static Report newError(JmmNode node, String message) {
        return Report.newError(
                Stage.SEMANTIC,
                NodeUtils.getLine(node),
                NodeUtils.getColumn(node),
                message,
                null);
    }

    private static Report newWarning(JmmNode node, String message) {
        return Report.newWarn(
                Stage.SEMANTIC,
                NodeUtils.getLine(node),
                NodeUtils.getColumn(node),
                message,
                null
        );
    }

    public static SymbolTableBuilderResult build(JmmNode root) {
        return new JmmSymbolTableBuilder(root).buildInternal();
    }

    private SymbolTableBuilderResult buildInternal() {

        var packageDecl = root.getChildren(PACKAGE_DECL).getFirst();
        var packagePathList = packageDecl.getObjectAsList("path", String.class);
        var packagePath = String.join(".", packagePathList);
        this.packagePath = packagePath;

        var classDecl = root.getObject("classNode", JmmNode.class);
        SpecsCheck.checkArgument(CLASS_DECL.check(classDecl), () -> "Expected a class declaration: " + classDecl);

        buildImports(root);

        this.className = classDecl.get("name");
        var fullyQualifiedName = packagePath + "." + className;
        var extendsName = "";

        String superQualifiedName = null;

        if(classDecl.toString().contains("extending:")) {
            extendsName = classDecl.get(JmmAttributes.CLASS_DECL.EXTENDING);
            var tempName = getResolvedTypeName(extendsName);
            var tempType = TypeUtils.fromString(tempName, false, declaredClasses, packagePath);
            if(!isPossibleType(tempType))
                reports.add(newError(root, "Class " + extendsName + " is not defined."));
            else
                superQualifiedName = declaredClasses.get(extendsName);

        }

        // Check if className is available
        if (declaredClasses.containsKey(className)) {
            reports.add(newError(root, "'" + className + "' is already defined in this compilation unit"));
        }
        declaredClasses.put(className, fullyQualifiedName);


        var methods = buildMethods(classDecl);

        var fields = buildFields(classDecl);

        var symbolTable = new JmmSymbolTable(imports, fullyQualifiedName, superQualifiedName, fields, methods, importer);

        return new SymbolTableBuilderResult(symbolTable, reports);
    }

    private void buildImports(JmmNode root) {

        if (!root.getChildren(IMPORT_DECL).isEmpty()) {
            var hasError = false;

            var importNames = root.getChildren(IMPORT_DECL).stream().map(importDecl -> {
                var importPathList = importDecl.getObjectAsList("importPath", String.class);
                return String.join(".", importPathList);
            }).toList();

            for (var importName : importNames) {

                if (imports.contains(importName))
                {
                    reports.add(newWarning(root, "Duplicate import declaration: " + importName));
                }
                else
                {
                    if (!importer.inClassPath(importName)) {
                        reports.add(newError(root, "Imported class '" + importName + "' does not exist."));
                        continue;
                    }

                    var classname = importName.substring(importName.lastIndexOf('.') + 1);
                    if (declaredClasses.containsKey(classname))
                    {
                        hasError = true;
                        reports.add(newError(root, "Different imports of classes with the same name, has " + classname + " and wants to import: " + importName));
                    }
                    else
                    {
                        imports.add(importName);
                        declaredClasses.put(classname, importName);
                    }
                }
            }

            if (hasError) {
                imports.clear();
                declaredClasses.clear();
            }
        }
    }

    private List<Symbol> buildFields(JmmNode classDecl) {
        //System.out.println(classDecl.getChildren());

        return classDecl.getChildren(VAR_DECL).stream()
                .map(varDecl -> new Symbol(TypeUtils.fromString(varDecl.getChildren().getFirst().get(JmmAttributes.TYPE.NAME), varDecl.getChildren(TYPE).toString().contains("isArray"), declaredClasses, packagePath), varDecl.get(JmmAttributes.VAR_DECL.NAME)))
                .toList();
    }


    private List<MethodSymbol> buildMethods(JmmNode classDecl) {

        return classDecl.getChildren(METHOD_DECL).stream()
                .map(this::buildMethod)
                .toList();

    }

    private MethodSymbol buildMethod(JmmNode method) {
        var methodName = method.get("name");

        var typeName = method.getChildren(TYPE).getFirst().get("name");
        var resolvedType = getResolvedTypeName(typeName);
        var isArray = method.getChildren(TYPE).toString().contains("isArray");
        //System.out.println("[TODO] JmmSymbolTableBuilder.buildMethod(): Assuming return type of method is always int, and always has a single int parameter, needs to be expanded");
        //[TODO] Add isPossibleType to returnType
        var returnType = TypeUtils.fromString(resolvedType, isArray, declaredClasses, packagePath);

        List<Symbol> parameters = List.of();
        //System.out.println(method.getChildren());
        Set<String> localParams = new HashSet<>();
        boolean varsHasErrors = false;

        if (!method.getChildren(PARAM).isEmpty()) {
            parameters = method.getChildren(PARAM).stream().map(varDecl -> {
                String rawName = varDecl.getChildren().getFirst().get(JmmAttributes.TYPE.NAME);
                String resolvedName = getResolvedTypeName(rawName);
                boolean isArrayL = varDecl.getChildren(TYPE).toString().contains("isArray");

                return new Symbol(TypeUtils.fromString(resolvedName, isArrayL, declaredClasses, packagePath),
                        varDecl.get(JmmAttributes.VAR_DECL.NAME));
            }).toList();
            for (int i = 0; i < parameters.size(); i++) {
                String paramName = parameters.get(i).name();
                var paramType = parameters.get(i).type();
                if (!localParams.add(paramName)) {
                    reports.add(newError(method, "'" + paramName + "' is already defined as a parameter in this method"));
                    varsHasErrors = true;
                }
                else if (!isPossibleType(paramType)) {
                    reports.add(newError(method, paramName + " has undefined type " + paramType));
                    varsHasErrors = true;
                }

            }
        }

        if (varsHasErrors)
            parameters = List.of();

        var params = parameters;

        //System.out.println("[TODO] JmmSymbolTableBuilder.buildMethod(): Assuming all VarDecls are ints, needs to be expanded");
        //System.out.println(method.getChildren());

        List<Symbol> localFields = List.of();
        boolean localHasErrors = false;
        Set<String> localVariables = new HashSet<>();

        if(!method.getChildren(VAR_DECL).isEmpty()) {
            localFields = method.getChildren(VAR_DECL).stream()
                    .map(varDecl -> {
                        String rawName = varDecl.getChildren().getFirst().get(JmmAttributes.TYPE.NAME);
                        String resolvedName = getResolvedTypeName(rawName);
                        boolean isArrayL = varDecl.getChildren(TYPE).toString().contains("isArray");

                        return new Symbol(TypeUtils.fromString(resolvedName, isArrayL, declaredClasses, packagePath),
                                varDecl.get(JmmAttributes.VAR_DECL.NAME));
                    }).toList();

            for (int i = 0; i < localFields.size(); i++) {
                String varName = localFields.get(i).name();
                var localType = localFields.get(i).type();
                if (!localVariables.add(varName)) {
                    reports.add(newError(method, "'" + varName + "' is already defined as a variable in this method"));
                    localHasErrors = true;
                }
                else if (!isPossibleType(localType)) {
                    reports.add(newError(method, varName + " has undefined type " + localType));
                    varsHasErrors = true;
                }

            }
        }


        // Check for intersections between local variables and parameters
        for (int i = 0; i < localFields.size(); i++) {
            String varName = localFields.get(i).name();
            var varType = localFields.get(i).type();
            if (localParams.contains(varName)) {
                reports.add(newError(method, "'" + varName + "' is already defined as a parameter in this method"));
                localHasErrors = true;
            }
            else if (!isPossibleType(varType)) {
                reports.add(newError(method, varName + " has undefined type " + varType));
                localHasErrors = true;
            }

        }

        if (localHasErrors)
            localFields = List.of();

        var locals = localFields;


        var visibility = Visibility.PACKAGE_PROTECTED;
        if (!method.getChildren(VISIBILITY).isEmpty())
            visibility =  Visibility.fromString(method.getChildren(VISIBILITY).getFirst().get("name"));

        var isStatic = method.getBoolean(JmmAttributes.METHOD_DECL.IS_STATIC, false);
        var methodSymbol = new MethodSymbol(methodName, returnType, params, locals, isStatic, visibility);

        if(methodsS.contains(methodSymbol)) {
            reports.add(newError(method, "Repeated definition of method: " + methodName));
        }

        methodsS.add(methodSymbol);

        return methodSymbol;
    }

    private boolean isPossibleType(JmmType type) {
        var base = type.isArray() ? type.asArray().itemType() : type;

        if (base.isPrimitive()) {
            return true;
        }

        var simpleName = base.asClass().name();

        return simpleName.contains(".") || declaredClasses.containsKey(simpleName);
    }

    private String getResolvedTypeName(String typeName) {
        if (declaredClasses.containsKey(typeName)) {
            return declaredClasses.get(typeName);
        }

        if (importer.isImplicitImport(typeName)) {
            var implicit = importer.tryImplicitImport(typeName);
            if (implicit.isPresent()) {
                String fqn = implicit.get().getFullyQualifiedName();
                imports.add(fqn);
                declaredClasses.put(typeName, fqn);
                return fqn;
            }
        }

        return typeName;
    }


}
