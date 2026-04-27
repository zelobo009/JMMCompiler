package pt.up.fe.comp2026.optimization;

import pt.up.fe.comp.jmm.analysis.JmmSemanticsResult;
import pt.up.fe.comp.jmm.ast.AJmmVisitor;
import pt.up.fe.comp.jmm.ast.NodeAttribute;
import pt.up.fe.comp.jmm.ollir.JmmOptimization;
import pt.up.fe.comp.jmm.ollir.OllirResult;
import pt.up.fe.comp2026.CompilerConfig;
import pt.up.fe.comp2026.jmm.ast.JmmKind;
import pt.up.fe.comp2026.optimization.visitors.BranchElimination;
import pt.up.fe.comp2026.optimization.visitors.ConstantFolding;
import pt.up.fe.comp2026.optimization.visitors.ConstantPropagation;


import java.util.Collections;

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

        //if (CompilerConfig.getOptimize(semanticsResult.config())) {
            var rootNode = semanticsResult.getRootNode();
            boolean changed = false;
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
        //}

        return semanticsResult;
    }

    @Override
    public OllirResult transformOllir(OllirResult ollirResult) {

        if (ollirResult.config().getOrDefault("debug", "false").equals("true")) {
            System.out.println("OLLIR CODE:");
            System.out.println(ollirResult.getOllirCode());
        }

        //TODO: Do your OLLIR-based optimizations here

        return ollirResult;
    }

}
