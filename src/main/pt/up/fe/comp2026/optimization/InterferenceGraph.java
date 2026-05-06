package pt.up.fe.comp2026.optimization;

import org.specs.comp.ollir.Method;
import org.specs.comp.ollir.Operand;

import java.util.*;

public class InterferenceGraph {

    private int paramRegister;

    private Map<String,GraphNode> nodes = new HashMap<>();

    public InterferenceGraph(Method method, LivenessTable table){

        var varTable = method.getVarTable();

        paramRegister = 0;

        var paramList = new ArrayList<>();
        for ( var param : method.getParams()){
            if(param instanceof Operand op){
                paramList.add(op.getName());
                paramRegister++;
            }
        }

        System.out.println("Number of params: " + paramRegister);

        for(var var : varTable.keySet()){
            if (!var.equals("this") && !(paramList.contains(var))) {
                GraphNode newNode = new GraphNode(var);
                nodes.put(var, newNode);
            }
        }


        for (var inOut : table.getLivenessTable().values()) {
            buildEdgesFromSet(inOut.getFirst());
            buildEdgesFromSet(inOut.getLast());
        }

    }

    public void buildEdgesFromSet(Set<String> set){
        var vars = new ArrayList<>(set);
        for (int i = 0; i < vars.size(); i++) {
            for (int j = i + 1; j < vars.size(); j++) {
                var edge = new HashSet<String>();
                var a = nodes.get(vars.get(i));
                var b = nodes.get(vars.get(j));

                if(a != null && b != null) {
                    a.addNeighbours(b);
                    b.addNeighbours(a);
                }
            }
        }

    }

    public List<GraphNode> getNodesByDegree(){

        var nodeList = new ArrayList<>(nodes.values().stream().toList());

        nodeList.sort(new DegreeSorter());

        return nodeList;
    }

    public static class DegreeSorter implements Comparator<GraphNode> {

        @Override
        public int compare(GraphNode graphNode, GraphNode t1) {
            if(t1.getNeighbours().size() != graphNode.getNeighbours().size()){
                return Integer.compare(graphNode.getNeighbours().size(),t1.getNeighbours().size());

            }
            else {
                return graphNode.getVarName().compareTo(t1.getVarName());
            }

        }
    }

    public Map<String, GraphNode> getNodes() {
        return nodes;
    }

    public boolean applyColoring(List<GraphNode> nodes, int colors){

        for(var n : nodes){

            var occupiedCollors = new HashSet<Integer>();

            int curColor = 1 + paramRegister;

            if(n.getNeighbours().isEmpty()){
                n.setRegister(curColor);
            }
            else{
                for(var neighbour: n.getNeighbours()){

                    if(neighbour.getRegister() == null){
                        continue;
                    }
                    else{
                        occupiedCollors.add(neighbour.getRegister());
                    }
                }

                for(int i = 1 + paramRegister; i <= colors; i++){
                    if(!occupiedCollors.contains(i)){
                        n.setRegister(i);
                        break;
                    }
                }
                if(n.getRegister() == null){
                    return false;
                }

            }

        }

        return true;
    }
}
