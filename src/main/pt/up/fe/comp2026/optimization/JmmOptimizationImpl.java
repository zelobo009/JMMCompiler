package pt.up.fe.comp2026.optimization;

import org.specs.comp.ollir.*;
import org.specs.comp.ollir.antlr.ErrorReport;
import pt.up.fe.comp.jmm.analysis.JmmSemanticsResult;
import pt.up.fe.comp.jmm.ast.AJmmVisitor;
import pt.up.fe.comp.jmm.ast.NodeAttribute;
import pt.up.fe.comp.jmm.ollir.JmmOptimization;
import pt.up.fe.comp.jmm.ollir.OllirResult;
import pt.up.fe.comp.jmm.report.Report;
import pt.up.fe.comp.jmm.report.Stage;
import pt.up.fe.comp2026.CompilerConfig;
import pt.up.fe.comp2026.jmm.ast.JmmKind;
import pt.up.fe.comp2026.optimization.visitors.*;


import java.util.Collections;

import static pt.up.fe.comp.jmm.report.ReportType.ERROR;

public class JmmOptimizationImpl implements JmmOptimization {

    @Override
    public OllirResult toOllir(JmmSemanticsResult semanticsResult) {

        // Create visitor that will generate the OLLIR code
        var visitor = new OllirGeneratorVisitor(semanticsResult.getSymbolTable());

        // Visit the AST and obtain OLLIR code
        var ollirCode = visitor.visit(semanticsResult.getRootNode());

//        System.out.println("\nOLLIR:\n\n" + ollirCode);

        return new OllirResult(semanticsResult, ollirCode, Collections.emptyList());
    }

    @Override
    public JmmSemanticsResult transformAst(JmmSemanticsResult semanticsResult) {

        var rootNode = semanticsResult.getRootNode();
        boolean changed = false;
        do {
            var doWhile = new DoWhileConversion();
            doWhile.visit(semanticsResult.getRootNode());
            var forWhile = new ForConvertion();
            forWhile.visit(semanticsResult.getRootNode());
            changed = changed || doWhile.hasChanges() || forWhile.hasChanges();
        } while (changed);

        if (CompilerConfig.getOptimize(semanticsResult.config())) {
            rootNode = semanticsResult.getRootNode();
            do {
                var propVisitor = new ConstantPropagation();
                propVisitor.visit(rootNode, null);
                changed = propVisitor.hasChanges();
                var foldVisitor = new ConstantFolding();
                foldVisitor.visit(rootNode, null);
                var elimVisitor = new BranchElimination();
                elimVisitor.visit(rootNode, null);
                changed = changed || foldVisitor.hasChanges() || elimVisitor.hasChanges();
            } while (changed);
        }

        return semanticsResult;
    }

    @Override
    public OllirResult transformOllir(OllirResult ollirResult) {

        if (ollirResult.config().getOrDefault("debug", "false").equals("true")) {
            System.out.println("OLLIR CODE:");
            System.out.println(ollirResult.getOllirCode());
        }

        int regNumber = CompilerConfig.getRegisterAllocation(ollirResult.config());

        //TODO: Do your OLLIR-based optimizations here

        if(regNumber != -1) {
            var classUnit = ollirResult.getOllirClass();
            classUnit.buildCFGs();

            var methods = classUnit.getMethods();

            for (var method : methods) {
                LivenessTable table = new LivenessTable(method);
                System.out.println(table.getLivenessTable());

                method.buildVarTable();

                var graph = new InterferenceGraph(method, table);

                if(regNumber == 0){
                    int i = 1;
                    while (!graph.applyColoring(graph.getNodesByDegree(), i)){
                        i++;
                    }
                }
                else{
                    var possible = graph.applyColoring(graph.getNodesByDegree(), regNumber);
                    if (!possible){
                        throw new RuntimeException("Number of registers is to small");
                    }
                }

                var varTable = method.getVarTable();


                System.out.println(method.getVarTable());

                for (var a : graph.getNodesByDegree()) {
                    Descriptor des = new Descriptor(VarScope.LOCAL,a.getRegister(),varTable.get(a.getVarName()).getVarType());
                    varTable.put(a.getVarName(), des);
                }
                System.out.println(method.getVarTable());
            }
        }

        return ollirResult;
    }

}
