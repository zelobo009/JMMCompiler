package pt.up.fe.comp2026.optimization;

import org.specs.comp.ollir.*;
import org.specs.comp.ollir.inst.*;
import org.specs.comp.ollir.type.Type;

import java.util.*;

public class LivenessTable {

    private Map<Integer, List<Set<String>>> livenessTable;


    public LivenessTable(Method method){
        livenessTable = new HashMap<Integer, List<Set<String>>>();

        var changes = true;

        while (changes) {
            changes = false;
            System.out.println("Iteration:");
            for (var inst : method.getInstructions().reversed()) {
                if(!livenessTable.containsKey(inst.getId())) {
                    Set<String> in = new HashSet<String>();
                    Set<String> out = new HashSet<String>();

                    List<Set<String>> varSets = new ArrayList<>();
                    varSets.add(in);
                    varSets.add(out);

                    livenessTable.put(inst.getId(), varSets);
                }
                var varSets = livenessTable.get(inst.getId());
                var in  = varSets.getFirst();
                var out = varSets.getLast();

                var outChanged = buildOut(inst, out);
                var inChanged  = buildIn(inst, in);

                changes = changes || outChanged || inChanged;
            }
        }

    }

    public boolean buildOut(Instruction inst , Set<String> out){
        boolean changes = false;

        for (var n : inst.getSuccessorsAsInst()){
            if(livenessTable.containsKey(n.getId())) {
                var nIn = livenessTable.get(n.getId()).getFirst();
                changes = changes || out.addAll(nIn);
            }
        }

        return changes;
    }

    public boolean buildIn(Instruction inst , Set<String> in){
        boolean changes = false;

        var newIn = new HashSet<String>();

        newIn = getUse(inst);

        var out = new HashSet<String>(livenessTable.get(inst.getId()).getLast());

        var def = getDef(inst);

        out.removeAll(def);

        newIn.addAll(out);

        if (!newIn.equals(in)) {
            in.clear();
            in.addAll(newIn);
            return true;
        }
        return false;
    }

    public HashSet<String> getUse(Instruction inst){
        var use = new HashSet<String>();

        switch (inst.getInstType()){

            case ASSIGN:
                var assign = (AssignInstruction) inst;
                use.addAll(getUse(assign.getRhs()));
                break;

            case GETFIELD:
                var get = (GetFieldInstruction) inst;

                use.add(getVarFromElement(get.getObject()));
                break;

            case PUTFIELD:
                var put = (PutFieldInstruction) inst;

                use.add(getVarFromElement(put.getValue()));
                use.add(getVarFromElement(put.getObject()));

            case BINARYOPER:
                var bin = (BinaryOpInstruction) inst;

                use.add(getVarFromElement(bin.getLeftOperand()));

                use.add(getVarFromElement(bin.getRightOperand()));
                break;

            case UNARYOPER:
                var un = (UnaryOpInstruction) inst;

                use.add(getVarFromElement(un.getOperand()));
                break;

            case NOPER:
                var single = (SingleOpInstruction) inst;

                use.add(getVarFromElement(single.getSingleOperand()));
                break;

            case BRANCH:
                var branch = (CondBranchInstruction) inst;

                use.addAll(getUse(branch.getCondition()));
                break;

            case RETURN:

                var ret = (ReturnInstruction) inst;

                if(ret.getOperand().isPresent()){
                    use.add(getVarFromElement(ret.getOperand().get()));
                }
                break;

            case CALL:

                var call = (CallInstruction) inst;

                break;

        }
        use.remove("");
        return use;
    }

    public HashSet<String> getDef(Instruction inst){
        var def = new HashSet<String>();

        if (inst.getInstType() == InstructionType.ASSIGN) {

            if(inst instanceof AssignInstruction assign){
                def.add(getVarFromElement(assign.getDest()));
            }

        }

        return def;
    }

    public String getVarFromElement(Element elem){

        if(elem.isLiteral()){
            return "";
        }

        if (elem instanceof ArrayOperand arr) {
            return arr.getName();
        }

        if(elem instanceof Operand op){
            return op.getName();
        }

        return "";
    }


    public Map<Integer, List<Set<String>>> getLivenessTable() {
        return livenessTable;
    }


}
